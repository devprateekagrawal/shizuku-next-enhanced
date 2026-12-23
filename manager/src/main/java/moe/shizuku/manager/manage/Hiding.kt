package moe.shizuku.manager.manage

import android.app.ActivityManager
import android.app.ApplicationExitInfo
import android.app.AppOpsManager
import android.app.usage.UsageEvents
import android.os.Build
import android.content.Intent
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.app.usage.UsageStatsManager
import android.content.ContentResolver
import android.os.Process
import android.os.SystemClock
import android.provider.Settings
import android.util.Log
import android.view.inputmethod.InputMethodManager
import androidx.annotation.StringRes
import moe.shizuku.manager.AppConstants
import moe.shizuku.manager.R
import moe.shizuku.manager.ShizukuApplication
import moe.shizuku.manager.ShizukuSettings
import moe.shizuku.manager.accessibility.canonicalAccessibilityId
import moe.shizuku.manager.utils.runShellCommand
import moe.shizuku.manager.start.writeGlobalSetting
import rikka.shizuku.Shizuku
import moe.shizuku.manager.utils.Diag
import moe.shizuku.manager.utils.EnvironmentUtils
import java.util.concurrent.ConcurrentHashMap
import moe.shizuku.manager.utils.ShizukuSystemApis
import moe.shizuku.manager.utils.UserHandleCompat
import java.util.concurrent.atomic.AtomicReference

/**
 * One setting a restrictive app reads, and the value it is unhappy with.
 *
 * [namespace] and [name] are the arguments of `settings put`, and [hidden] is what the app
 * should see instead of the truth. Accessibility is two keys and not one - the switch and the
 * list of what it turns on - so a signal is a list of them and is only hidden when every one of
 * them says so.
 */
data class SettingKey(
    val namespace: String,
    val name: String,
    val hidden: String,
    /**
     * What to write when the setting is hidden and nothing was recorded to put back.
     *
     * Null for the keys where no value can stand in for what the user had: an accessibility
     * service list is theirs and cannot be invented, and a private DNS hostname is theirs too.
     * For those the recorded value is the only way back, which is why it is never thrown away.
     */
    val visible: String? = null
) {
    val id: String get() = "$namespace/$name"
}

/**
 * What a banking app, a payment app or a game looks at to decide this device is not one it will
 * run on.
 *
 * Every one of these is a real setting on the device, and hiding it means really changing it: the
 * shell writes the value and every app that reads it afterwards sees the lie. That is the whole
 * of what can be done without root, and it is worth being plain about the limit. An app that reads
 * its own process can be lied to alone, which is what the Xposed modules do; a setting read
 * through the settings provider is answered for whoever asks, and there is no way from outside
 * the system to answer one caller differently from the next.
 *
 * So a signal is hidden for the device while it is hidden, which is why the lists matter and why
 * the watch exists: hiding is for the length of the app that objects, and no longer.
 */
enum class Signal(
    @StringRes val labelRes: Int,
    val keys: List<SettingKey>
) {
    DEVELOPER_OPTIONS(
        R.string.hiding_signal_developer_options,
        listOf(SettingKey("global", "development_settings_enabled", "0", visible = "1"))
    ),

    USB_DEBUGGING(
        R.string.hiding_signal_usb_debugging,
        listOf(SettingKey("global", "adb_enabled", "0", visible = "1"))
    ),

    WIRELESS_DEBUGGING(
        R.string.hiding_signal_wireless_debugging,
        listOf(SettingKey("global", "adb_wifi_enabled", "0", visible = "1"))
    ),

    ACCESSIBILITY(
        R.string.hiding_signal_accessibility,
        // The list first in both directions. Hiding empties the list and then turns the master
        // switch off; restoring puts the services back and only then turns the switch on. The
        // other order leaves the switch on with nothing to turn on, which the platform answers
        // by turning it back off - and that is a device whose accessibility stays off after the
        // app that was hidden from is closed.
        listOf(
            SettingKey("secure", "enabled_accessibility_services", ""),
            SettingKey("secure", "accessibility_enabled", "0", visible = "1")
        )
    ),

    /**
     * Both keys, because the mode is not the whole answer: a device on a hostname has that
     * hostname written down beside it, and an app that reads settings directly would find it
     * still there while the mode said off. Restoring puts the mode back and the hostname with
     * it, which is the pair the settings screen writes and the pair to write back.
     */
    PRIVATE_DNS(
        R.string.hiding_signal_private_dns,
        listOf(
            SettingKey("global", "private_dns_mode", "off"),
            SettingKey("global", "private_dns_specifier", "")
        )
    ),

    /**
     * The tunnel, which is not a setting anywhere and cannot be written as one.
     *
     * There is no value in the settings provider that says a VPN is up: the state lives in a
     * service, as a live session, and an app reads it from the network it is routed over. So this
     * one is not hidden by writing anything - it is turned off by stopping the client that owns
     * the tunnel and has to be started again, which is why it carries no keys and answers
     * [isHidden] from the platform instead.
     *
     * A tunnel is the device's, so this is the device's VPN going down, not one app being lied to.
     */
    VPN(
        R.string.hiding_signal_vpn,
        emptyList()
    ),

    /**
     * The keyboard in use, when it is one some apps refuse to work with.
     *
     * Carries no keys for the same reason as [VPN]: the value to write depends on a keyboard the
     * user picks, so it is not a fixed lie. Hiding switches `default_input_method` to that safe
     * keyboard and, in the stronger mode, also takes the custom one out of
     * `enabled_input_methods`. See [Hiding.hideKeyboard].
     */
    CUSTOM_KEYBOARD(
        R.string.hiding_signal_custom_keyboard,
        emptyList()
    )
}

/**
 * The settings, what they were before, and the apps that say when to lie.
 *
 * Each signal keeps two things: what its keys said before this app touched them, and the apps it
 * is hidden for. The apps are a rule and not a state - a listed app means "hide this while that
 * app is in front" - and [reconcile] is the whole of the rule: read the app in the foreground,
 * hide the signals that name it, put back the rest.
 *
 * Nothing here trusts a write. Every change is read back and a signal counts as hidden only when
 * the device says it is, which is what lets a list say it did not take instead of showing a state
 * the platform never agreed to. What the values were is remembered per signal and restored
 * exactly, because the point is putting things back: an accessibility list is the user's own
 * services and not something to guess at, and `settings delete` is the only honest way to restore
 * a key that was never set at all.
 */
object Hiding {

    private const val TAG = AppConstants.TAG

    private const val PREF_PREFIX_ORIGINALS = "hiding_originals_"
    private const val PREF_PREFIX_APPS = "hiding_apps_"
    private const val PREF_PAUSED = "hiding_paused"
    private const val PREF_DISABLED = "hiding_disabled_signals"
    private const val PREF_MASTER_SAVED = "hiding_master_saved_signals"
    private const val PREF_HIDDEN_KEYS = "hiding_hidden_keys"
    private const val PREF_HIDDEN_SINCE = "hiding_since"
    private const val PREF_RESTART_ON_OPEN = "hiding_restart_on_open"
    private const val PREF_DROP_COMPUTERS = "hiding_drop_computers"

    /**
     * Per-app recovery grace, in minutes, stored as a set of `package\u001fminutes` entries.
     *
     * One value per package and not per signal: the grace is about the app, not about which
     * setting it objects to, and an app on three lists is one app the user went back and forth
     * from. A set of delimited strings rather than a key each, so the whole thing is one read and
     * clears to nothing when no app has a grace set.
     */
    private const val PREF_GRACE_MINUTES = "hiding_grace_minutes"
    private const val GRACE_SEP = "\u001f"

    /** The last custom grace the user typed, offered again as "last used" on the picker. */
    private const val PREF_GRACE_LAST_CUSTOM = "hiding_grace_last_custom"

    /** The most grace a single app may be given, so a stuck hold still has a ceiling. */
    const val GRACE_MINUTES_MAX = 30

    /** The two fixed choices the grace picker offers before "last used" and "custom". */
    val GRACE_PRESETS = listOf(5, 10)

    /**
     * The grace an app gets when it is first put on a list. The user can still pick Off, 5, 10 or
     * Custom for it afterwards; a value they picked, Off included, is never replaced by this.
     */
    const val GRACE_DEFAULT_MINUTES = 10

    /** Set once the apps listed before the default existed have been given it. */
    private const val PREF_GRACE_DEFAULT_DONE = "hiding_grace_default_done"

    const val ACTION_RESTORE_HIDING = "moe.shizuku.manager.action.RESTORE_HIDING"
    const val ACTION_RESUME_HIDING = "moe.shizuku.manager.action.RESUME_HIDING"

    /** End the recovery grace now and let the server come back - the notification's "Start now". */
    const val ACTION_GRACE_START_NOW = "moe.shizuku.manager.action.GRACE_START_NOW"

    /** Add a minute to the running grace - the notification's "+1 min". */
    const val ACTION_GRACE_EXTEND = "moe.shizuku.manager.action.GRACE_EXTEND"

    private fun originalsPref(signal: Signal) = "$PREF_PREFIX_ORIGINALS${signal.name}"

    private fun appsPref(signal: Signal) = "$PREF_PREFIX_APPS${signal.name}"

    // ---- reading -----------------------------------------------------------------

    /**
     * What a key says now, or null when it was never set.
     *
     * `settings get` prints `null` for a key that is not there and an empty line for one that is
     * there and empty, and [runShellCommand] reports both as nothing. The empty line is what an
     * emptied accessibility list looks like and the null is what a key nobody ever wrote looks
     * like, so they are told apart here rather than two screens up.
     */
    fun readKey(key: SettingKey): String? = runCatching { resolver.getString(key.namespace, key.name) }
        .getOrNull()

    /**
     * The settings provider, reached directly.
     *
     * This is the whole reason the feature survives hiding the connection: the app holds
     * WRITE_SECURE_SETTINGS, so a hide or a restore is one call from this process and does not
     * need the shell at all. Doing it through Shizuku was the first attempt and it failed in the
     * worst possible way - hiding wireless debugging kills the connection Shizuku is running on,
     * which killed the server that was supposed to put it back (measured, twice in four seconds,
     * in the log of 09-30 15:56). The shell is left with the one job an app cannot do itself:
     * saying which app is in the foreground.
     */
    private val resolver: ContentResolver
        get() = ShizukuApplication.application.contentResolver

    private fun ContentResolver.getString(namespace: String, name: String): String? = when (namespace) {
        "global" -> Settings.Global.getString(this, name)
        "secure" -> Settings.Secure.getString(this, name)
        else -> null
    }

    /**
     * Whether the shell can still be asked anything.
     *
     * The watch lives or dies by this, and it is checked before every pass: a server that is gone
     * cannot say which app is in front, and a device left hidden by a watch that stopped watching
     * is the one outcome this feature must never have.
     */
    fun shellAvailable(): Boolean = runCatching { Shizuku.pingBinder() }.getOrDefault(false)

    /**
     * Whether the foreground can be read at all, which is whether the watch can watch.
     *
     * Usage access answers it with nothing running, so the watch survives Shizuku being down and
     * survives hiding the transport Shizuku rides. Without the grant the shell is the only
     * answer, and a watch that cannot see must stand down rather than guess.
     */
    fun canWatch(): Boolean = hasUsageAccess() || shellAvailable()

    /**
     * A signal is hidden only when every one of its keys says so, or when the tunnel is down.
     *
     * Android 17 redacts the three debugging switches to 0 for third-party apps, so a read there
     * cannot tell the lie from the truth. The write this app made is remembered instead - see
     * [markHidden] - because otherwise hiding USB debugging would see the redacted zero, decide
     * it was already hidden, and never write anything at all.
     */
    fun isHidden(signal: Signal): Boolean = when (signal) {
        Signal.VPN -> vpnTakenDown()
        Signal.CUSTOM_KEYBOARD -> keyboardHidden()
        else -> signal.keys.all { key ->
            if (isRedacted(key)) key.id in hiddenKeys() else readKey(key) == key.hidden
        }
    }

    /**
     * Whether [key] is one of the debugging switches Android 17 hides from third-party apps.
     *
     * A raw zero there is not a value: it is what a redacted read looks like, and it says
     * nothing about the switch. See [EnvironmentUtils.isDebugSwitchReadRedacted].
     */
    private fun isRedacted(key: SettingKey): Boolean =
        key.namespace == "global" && EnvironmentUtils.isDebugSwitchReadRedacted(key.name)

    private fun hiddenKeys(): Set<String> =
        ShizukuSettings.getPreferences()
            .getStringSet(PREF_HIDDEN_KEYS, emptySet()).orEmpty().toSet()

    /** Remembers a redacted key this app wrote hidden, or forgets one it has put back. */
    private fun markHidden(key: SettingKey, hidden: Boolean) {
        val keys = hiddenKeys().toMutableSet()
        if (hidden) keys.add(key.id) else keys.remove(key.id)
        ShizukuSettings.getPreferences().edit().putStringSet(PREF_HIDDEN_KEYS, keys).apply()
    }

    /** The apps this signal is hidden for. */
    fun appsFor(signal: Signal): Set<String> =
        ShizukuSettings.getPreferences().getStringSet(appsPref(signal), emptySet()).orEmpty().toSet()

    /** When the settings were first hidden for the app in front, or 0 when nothing is hidden. */
    private fun hiddenSince(): Long =
        ShizukuSettings.getPreferences().getLong(PREF_HIDDEN_SINCE, 0L)

    private fun forgetHiddenSince() {
        ShizukuSettings.getPreferences().edit().remove(PREF_HIDDEN_SINCE).apply()
    }

    /**
     * Whether the user closed [packageName] since [sinceMillis].
     *
     * Needs DUMP, which is one of the two grants the hiding screens set up: without it the
     * platform answers only about this app, and the answer here is quietly empty rather than
     * wrong.
     */
    private fun closedByUserSince(packageName: String, sinceMillis: Long): Boolean =
        userCloseSince(packageName, sinceMillis) != null

    /** When the user last closed [packageName] since [sinceMillis], or null. */
    private fun userCloseSince(packageName: String, sinceMillis: Long): Long? {
        if (sinceMillis == 0L) return null
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return null

        return runCatching {
            val manager = ShizukuApplication.application
                .getSystemService(ActivityManager::class.java) ?: return null
            val exits = manager.getHistoricalProcessExitReasons(packageName, 0, EXIT_RECORDS)
                .filter { info -> info.reason == ApplicationExitInfo.REASON_USER_REQUESTED }
                .map { it.timestamp }
            // A force-stop is recorded as the user's request, and the one a restart makes is not
            // the user leaving - but only that one exit is ours.
            managerStops.latestUserExit(packageName, exits, sinceMillis)
        }.getOrNull()
    }

    /** Enough records to see past an app that was killed for memory and restarted. */
    private const val EXIT_RECORDS = 5

    /** Whether any signal has an app on its list. */
    fun hasAnyApp(): Boolean = Signal.entries.any { appsFor(it).isNotEmpty() }

    /**
     * Whether any list is both switched on and has an app on it - which is when there is
     * something for the watch to do at all.
     *
     * Separate from [hasAnyApp] because a list can be kept while its mode is off: the names of the
     * apps that object are worth keeping, and somebody may want them kept while the hiding itself
     * is turned off for a while. Nothing should be watching in that state, and the notification
     * that says hiding is on should not be there either.
     */
    fun hasWorkToDo(): Boolean =
        Signal.entries.any { isSignalEnabled(it) && appsFor(it).isNotEmpty() }

    /**
     * Whether hiding is doing anything: a mode is switched on, it names an app, and nobody has
     * suspended it.
     *
     * Asked of the rule rather than of the process, and the difference is another feature
     * entirely: the watch also runs for force dark, which hides nothing, and it runs for a list a
     * mode has been switched off around, which hides nothing either. The home screen's notice is
     * about this question and not that one.
     */
    fun isActive(): Boolean = hasWorkToDo() && !isPaused()

    /**
     * Whether a whole mode is switched on.
     *
     * Off is stored rather than on, so that a list that existed before this switch did is on by
     * default and nothing has to be migrated: only somebody who turns a mode off has a record.
     */
    fun isSignalEnabled(signal: Signal): Boolean = signal.name !in disabledSignals()

    fun setSignalEnabled(signal: Signal, enabled: Boolean) {
        val disabled = disabledSignals().toMutableSet()
        if (enabled) disabled.remove(signal.name) else disabled.add(signal.name)
        ShizukuSettings.getPreferences().edit()
            .putStringSet(PREF_DISABLED, disabled)
            .apply()
    }

    /**
     * The Hiding screen's one switch: on while any mode is on.
     *
     * There is no switch of its own underneath, because the modes already are the switches and a
     * second one over them would be a third state to explain. Turning it off turns every mode off
     * and remembers which were on; turning it on brings back exactly those (all of them when
     * nothing was remembered), so one flip off and on again leaves the screen as it was.
     */
    fun isOn(): Boolean = Signal.entries.any { isSignalEnabled(it) }

    fun setOn(on: Boolean) {
        val prefs = ShizukuSettings.getPreferences()
        if (on) {
            val saved = prefs.getStringSet(PREF_MASTER_SAVED, emptySet()).orEmpty()
            val restore = Signal.entries.map { it.name }.filter { saved.isEmpty() || it in saved }
            prefs.edit()
                .putStringSet(PREF_DISABLED, Signal.entries.map { it.name }.filter { it !in restore }.toSet())
                .remove(PREF_MASTER_SAVED)
                .apply()
        } else {
            val enabled = Signal.entries.filter { isSignalEnabled(it) }.map { it.name }.toSet()
            prefs.edit()
                .putStringSet(PREF_MASTER_SAVED, enabled)
                .putStringSet(PREF_DISABLED, Signal.entries.map { it.name }.toSet())
                .apply()
        }
    }

    private fun disabledSignals(): Set<String> =
        ShizukuSettings.getPreferences().getStringSet(PREF_DISABLED, emptySet()).orEmpty().toSet()

    /**
     * Whether hiding is suspended.
     *
     * This is what the notification's Restore leaves behind, and it exists because the list is a
     * rule about an app and not about this moment: a user who asks for their settings back while
     * the app is still open means now, and a watch that put them back within the second would be
     * obeying the rule and ignoring the person.
     */
    fun isPaused(): Boolean = ShizukuSettings.getPreferences().getBoolean(PREF_PAUSED, false)

    fun setPaused(paused: Boolean) {
        ShizukuSettings.getPreferences().edit().putBoolean(PREF_PAUSED, paused).apply()
    }

    /**
     * Whether a listed app is closed and opened again the moment it starts.
     *
     * Off by default, because of what it costs: the app is force-stopped, so whatever it had
     * open is gone. It exists because a hiding list cannot help an app that reads its settings
     * during startup - the list is applied once the app is already in front, which is after its
     * first read - and a process that has already looked has to be replaced to look again.
     *
     * This is the part of what Geto does by launching the app itself and what SU_IMD calls
     * auto-hide, without either's detector: the watch already asks which app is in front, and a
     * restart on the first pass that hides something for a newly opened app is the same answer
     * from a poll.
     */
    fun isRestartOnOpenEnabled(): Boolean =
        ShizukuSettings.getPreferences().getBoolean(PREF_RESTART_ON_OPEN, false)

    fun setRestartOnOpen(enabled: Boolean) {
        ShizukuSettings.getPreferences().edit().putBoolean(PREF_RESTART_ON_OPEN, enabled).apply()
    }

    /**
     * Whether [dropComputerConnections] runs before a listed app opens. On by default: it is what
     * let PayZapp open while a computer was connected, and it only costs Shizuku a restart it was
     * getting anyway from the hide.
     */
    fun isDropComputersEnabled(): Boolean =
        ShizukuSettings.getPreferences().getBoolean(PREF_DROP_COMPUTERS, true)

    fun setDropComputers(enabled: Boolean) {
        ShizukuSettings.getPreferences().edit().putBoolean(PREF_DROP_COMPUTERS, enabled).apply()
    }

    // ---- recovery grace ----------------------------------------------------------

    /**
     * The whole per-app grace table, package to minutes, including apps the user set to Off (0).
     *
     * Off is written down as 0 rather than left out, so "the user chose Off" stays apart from
     * "this app was never given a grace" - only the second gets [GRACE_DEFAULT_MINUTES].
     */
    private fun graceTable(): Map<String, Int> {
        giveDefaultGraceOnce()
        return readGraceTable()
    }

    private fun readGraceTable(): Map<String, Int> =
        ShizukuSettings.getPreferences().getStringSet(PREF_GRACE_MINUTES, emptySet())
            .orEmpty()
            .mapNotNull { entry ->
                val at = entry.indexOf(GRACE_SEP)
                if (at <= 0) return@mapNotNull null
                val pkg = entry.substring(0, at)
                val minutes = entry.substring(at + 1).toIntOrNull() ?: return@mapNotNull null
                pkg to minutes.coerceIn(0, GRACE_MINUTES_MAX)
            }
            .toMap()

    private fun writeGraceTable(entries: Map<String, Int>) {
        ShizukuSettings.getPreferences().edit()
            .putStringSet(
                PREF_GRACE_MINUTES,
                entries.map { (pkg, m) -> "$pkg$GRACE_SEP$m" }.toSet()
            )
            .apply()
    }

    /**
     * One time only: apps that were already listed before the default existed and have no grace
     * get [GRACE_DEFAULT_MINUTES], as if they had just been added. Before this, Off was stored as
     * absence, so an app with no entry is treated as never set.
     */
    private fun giveDefaultGraceOnce() {
        val prefs = ShizukuSettings.getPreferences()
        if (prefs.getBoolean(PREF_GRACE_DEFAULT_DONE, false)) return
        val entries = readGraceTable().toMutableMap()
        appsOnAnyList().forEach { pkg -> entries.putIfAbsent(pkg, GRACE_DEFAULT_MINUTES) }
        writeGraceTable(entries)
        prefs.edit().putBoolean(PREF_GRACE_DEFAULT_DONE, true).apply()
    }

    /** The grace this app is given, in minutes; 0 means the old behaviour of an immediate restore. */
    fun graceMinutesFor(packageName: String): Int = graceTable()[packageName] ?: 0

    fun setGraceMinutesFor(packageName: String, minutes: Int) {
        val entries = graceTable().toMutableMap()
        entries[packageName] = minutes.coerceIn(0, GRACE_MINUTES_MAX)
        writeGraceTable(entries)
    }

    /** A newly listed app gets the default grace, unless the user already picked one for it. */
    private fun giveDefaultGraceIfNew(packageName: String) {
        val entries = graceTable()
        if (packageName !in entries) setGraceMinutesFor(packageName, GRACE_DEFAULT_MINUTES)
    }

    /**
     * The last custom grace the user typed on the picker, or 0 when they have not typed one. Offered
     * again as "last used" so a one-off value need not be retyped for the next app. Never 5 or 10,
     * which are already fixed choices, so the picker does not list the same number twice.
     */
    fun lastCustomGraceMinutes(): Int =
        ShizukuSettings.getPreferences().getInt(PREF_GRACE_LAST_CUSTOM, 0)
            .takeIf { it in 1..GRACE_MINUTES_MAX && it !in GRACE_PRESETS } ?: 0

    fun setLastCustomGraceMinutes(minutes: Int) {
        val clamped = minutes.coerceIn(0, GRACE_MINUTES_MAX)
        ShizukuSettings.getPreferences().edit()
            .putInt(PREF_GRACE_LAST_CUSTOM, clamped)
            .apply()
    }

    /** Every app on any hiding list, which is the set the grace screen offers a minute each. */
    fun appsOnAnyList(): Set<String> =
        Signal.entries.flatMapTo(mutableSetOf()) { appsFor(it) }

    /**
     * Every app on a list whose mode is actually switched on - the set the grace works over. An app
     * that sits only on modes that are turned off is never hidden for, so it must not arm a grace,
     * and, more to the point, must not count as "a listed app came to the front" and end the hold
     * another app is relying on. The grace screen still offers every listed app a minute through
     * [appsOnAnyList]; this narrower set is only for deciding what is genuinely in front.
     */
    private fun appsOnEnabledList(): Set<String> =
        Signal.entries.filter { isSignalEnabled(it) }.flatMapTo(mutableSetOf()) { appsFor(it) }

    private fun graceMillisFor(packageName: String): Long = graceMinutesFor(packageName) * 60_000L

    /**
     * Each listed app's own recovery grace: the package, and the [SystemClock.elapsedRealtime] its
     * hold runs out at. A map, not one slot, so several listed apps open together each keep their
     * own deadline and the longest-lived one governs - opening a short-grace app (a UPI hop to pay)
     * never cuts a long-grace app (RailOne, held through an IRCTC booking) short, and when the short
     * one closes the long one goes on holding until its own deadline. Monotonic on purpose: a wall
     * clock that jumps while an app is open would end a grace early or hold one forever. Pruned on
     * expiry and on user-close, so a stale entry never holds the settings off for an app that is
     * gone. Concurrent because the watch thread writes it while the UI reads it for the notification.
     */
    private val graceDeadlines = ConcurrentHashMap<String, Long>()

    /**
     * Each held app's own session boundary: the wall-clock time it was last genuinely in front -
     * its resume, or when the read was live the moment it was last seen there. A close is judged
     * against the app's own last use, never one mark shared across every held app at once.
     *
     * The grace map spans several apps, and a single shared "hidden since" mark could not tell them
     * apart: a long grace kept that mark alive, so a short-grace app that was closed and gone still
     * read as closed (its exit sat after the mark) - and once the long grace ended and the mark was
     * forgotten, the same app read as never closed and a stale foreground report re-armed its grace.
     * Keyed per app, each boundary survives another app's grace and is only moved forward when its
     * own app is seen in front again, which is the one event - a genuine reopen - that should re-arm.
     * Wall-clock (not elapsedRealtime) so it compares against the exit records, which are wall-clock.
     */
    private val sessionStart = ConcurrentHashMap<String, Long>()

    /**
     * The app's own session boundary for a close check, falling back to the shared hidden-since mark
     * the first time an app is seen - before it has a boundary of its own - which keeps the plain
     * foreground-only path (grace 0, no hold to protect) exactly as it was.
     */
    private fun sessionStartFor(packageName: String): Long =
        sessionStart[packageName] ?: hiddenSince()

    /**
     * Whether the last pass saw a grace's app genuinely in front. A grace clock is kept wound while
     * its app is open, so the deadline alone cannot tell "open" from "held"; this can, and it is
     * what keeps the countdown notification from showing while the app it speaks for is on screen.
     */
    @Volatile
    private var graceActiveInFront = false

    /** The app whose grace runs out last - the one the notification speaks for - or null. */
    private fun primaryGraceApp(): String? =
        graceDeadlines.maxByOrNull { it.value }?.key

    /** Set only by [debugHold]: a debug capture's hold that the watch's passes leave alone. */
    @Volatile
    private var debugPinned = false

    /**
     * Debug captures only (DebugNav): hold [packageName] with [leftMillis] of grace to run, kept
     * through the watch's passes; null ends a hold an earlier capture left.
     */
    fun debugHold(packageName: String?, leftMillis: Long) {
        if (packageName == null) {
            if (debugPinned) { debugPinned = false; endGraceNow() }
            return
        }
        debugPinned = true
        graceDeadlines[packageName] = SystemClock.elapsedRealtime() + leftMillis
        sessionStart[packageName] = System.currentTimeMillis()
        graceActiveInFront = false
    }

    /** Whether a grace is holding the settings off for an app that is not in front right now. */
    fun graceHolding(): Boolean =
        primaryGraceApp() != null && !graceActiveInFront && graceRemainingMillis() > 0L

    /** The app a grace is holding for - the longest-lived one - or null. */
    fun graceAppName(): String? = primaryGraceApp().takeIf { graceHolding() }

    /** How much of the longest grace is left, in milliseconds, or 0 when none is running. */
    fun graceRemainingMillis(): Long {
        val until = graceDeadlines.values.maxOrNull() ?: return 0L
        return (until - SystemClock.elapsedRealtime()).coerceAtLeast(0L)
    }

    /**
     * Adds [minutes] to the running grace the notification speaks for (the longest-lived one),
     * capped so the notification's "+1 min" cannot run away.
     */
    fun extendGraceMillis(minutes: Int) {
        val primary = primaryGraceApp() ?: return
        val ceiling = SystemClock.elapsedRealtime() + GRACE_MINUTES_MAX * 60_000L
        val current = graceDeadlines[primary] ?: return
        graceDeadlines[primary] = (current + minutes * 60_000L).coerceAtMost(ceiling)
    }

    /**
     * Ends every running grace at once, which the notification's "Start Shizuku now" asks for: the
     * next pass then finds nothing held, puts the settings back, and the watch's own recovery asks
     * for the server back.
     */
    fun endGraceNow() {
        if (debugPinned) return
        graceDeadlines.clear()
        sessionStart.clear()
        graceActiveInFront = false
    }

    /**
     * The apps to treat as active this pass, each app's own grace folded in - a set, not one app,
     * so several listed apps open together each keep their own hold and the longest-lived one
     * governs.
     *
     * A listed app genuinely in front winds its own deadline to the full length from now, so its
     * countdown only starts once it leaves. Every app whose deadline has not run out and that the
     * user has not been seen to close stays in the set, which is what holds the settings off across
     * a floating window, a permission dialog, or a hop out to a UPI app and back - and keeps a long
     * grace (RailOne) alive even while a short-grace app (the UPI app) is opened and closed over it.
     *
     * Only an app we actually hide for arms or refreshes a grace. A different package in front - the
     * permission controller behind an in-app dialog, a UPI app RailOne opened to pay, the launcher -
     * is not the app being left for good; it is the very thing a grace is meant to sit through, so
     * it is left out of the set while the held apps stay in it. An app with no grace is dropped from
     * the set at once, the immediate-restore behaviour from before this existed, and without
     * touching any other app's hold.
     */
    private fun activeWithGrace(inFront: String?): Set<String> {
        val now = SystemClock.elapsedRealtime()
        val listedInFront = inFront != null && inFront in appsOnEnabledList()
        if (listedInFront && inFront != null) {
            val millis = graceMillisFor(inFront)
            // Grace > 0 winds this app's own deadline; grace 0 restores just this app, leaving every
            // other held app's deadline untouched (the old single-slot code cleared them all here).
            if (millis > 0L) {
                graceDeadlines[inFront] = now + millis
                // Record this app's own session boundary - its resume, or now for a live read - so a
                // later close is judged against this app's last use, not a mark shared with the
                // others. Only ever moved forward, so a genuine reopen past an earlier exit re-arms.
                val resume = foregroundResumedAt ?: System.currentTimeMillis()
                val previous = sessionStart[inFront]
                if (previous == null || resume > previous) sessionStart[inFront] = resume
            } else {
                graceDeadlines.remove(inFront)
                sessionStart.remove(inFront)
            }
        }
        // Drop every grace that has run out or whose app the user has been seen to close since that
        // app's own last use: that is the moment the app is really gone and the server can come
        // straight back for it. The boundary is kept past the prune, so a stale report that names the
        // closed app again cannot re-arm it while another app's grace still holds.
        if (!debugPinned) graceDeadlines.entries.removeAll { (pkg, until) ->
            until <= now || closedByUserSince(pkg, sessionStartFor(pkg))
        }
        // The held apps, plus the genuine foreground when it is one we hide for even at grace 0.
        val active = HashSet(graceDeadlines.keys)
        if (listedInFront) active.add(inFront!!)
        // The countdown notification is suppressed only while the app it speaks for - the longest
        // grace - is the one on screen; a different held app in front still shows its countdown.
        graceActiveInFront = inFront != null && inFront == primaryGraceApp()
        return active
    }

    // ---- the rule ----------------------------------------------------------------

    /**
     * Whether the platform will say which app is in front.
     *
     * The grant is an AppOp, so it cannot be asked for with a dialog and is not something the
     * app can give itself: it comes from the usage-access page in Settings, or from Shizuku once.
     */
    fun hasUsageAccess(): Boolean = runCatching {
        val appOps = ShizukuApplication.application.getSystemService(AppOpsManager::class.java)
            ?: return false
        // `unsafeCheckOpNoThrow` arrived with Android 10 (API 29); `checkOpNoThrow` is the same
        // question asked the way the older platforms understand it.
        @Suppress("DEPRECATION")
        val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            appOps.unsafeCheckOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                ShizukuApplication.application.packageName
            )
        } else {
            appOps.checkOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                ShizukuApplication.application.packageName
            )
        }
        mode == AppOpsManager.MODE_ALLOWED
    }.getOrDefault(false)

    /**
     * The app in the foreground, or null.
     *
     * Asked of the platform rather than the shell, and that difference is the whole reason
     * hiding a debugging transport can work at all. A shell read is the first thing to die when
     * the setting being hidden is the one carrying the shell - measured: with Shizuku over
     * wireless debugging, hiding wireless debugging killed the server mid-write, so the write
     * that was supposed to put it back never ran. Usage events come from the platform, need
     * nothing running, and are answered while Shizuku is gone.
     *
     * Only the events since the last look are read, and the answer is remembered between calls,
     * for a reason worth stating: an app can be in front for longer than any window one could
     * query, so a query that asked "what came to the front in the last ten minutes" would decide
     * nothing is in front exactly when the user has been sitting in the banking app for eleven.
     *
     * [Foreground from the shell][foregroundFromShell] is kept for a device without the grant,
     * where a watch that cannot see is still better than no watch - and where the transport
     * lists are refused for exactly this reason.
     */
    fun foregroundPackage(): String? {
        if (!hasUsageAccess()) return foregroundFromShell()
        if (!hasOtherUser()) return foregroundFromUsage()

        // Usage events are answered for this app's user only. With a work profile, an app in
        // that profile can be in front while the events name nothing, so the shell is asked:
        // its line names both the package and the user. A failed read falls back to the events.
        return foregroundFromShell() ?: foregroundFromUsage()
    }

    /** Whether another Android user, such as a work profile, holds apps. */
    private fun hasOtherUser(): Boolean =
        ShizukuSystemApis.getUsers().any { it.id != UserHandleCompat.myUserId() }

    /** The Android user of the app in front, as far as the last read could tell. */
    fun foregroundUser(): Int = cachedForegroundUser ?: UserHandleCompat.myUserId()

    /**
     * The activity last resumed and not paused since, as far as the usage events say.
     *
     * The activity and not only the package, because an app moving between its own activities
     * - a splash handing over to its main screen, a translucent security check closing over it -
     * can have the pause of the one it is leaving recorded after the resume of the one it is
     * going to. Compared by package alone, that pause reads as the app leaving, and the watch
     * puts the settings back while the app is still on screen.
     */
    internal data class TopActivity(
        val packageName: String,
        val className: String?,
        /**
         * When this activity was resumed, as a usage-event timestamp, or 0 when not known.
         *
         * Kept so a report can be told apart from a stale one: the top is remembered between
         * passes, so after a restart's force-stop the old top can still name the app until a newer
         * event replaces it. See [openingSeen].
         */
        val resumedAt: Long = 0L
    )

    /**
     * One usage event applied to what is in front.
     *
     * A pause clears the top only when it is the pause of the activity on top: a pause of another
     * activity of the same app is that app changing screens, not leaving. Where either side has no
     * class name the package is all there is to compare, which is the old behaviour.
     */
    internal fun foldForegroundEvent(
        top: TopActivity?,
        eventType: Int,
        packageName: String?,
        className: String?,
        timeStamp: Long = 0L
    ): TopActivity? {
        if (packageName == null) return top
        return when (eventType) {
            UsageEvents.Event.ACTIVITY_RESUMED -> TopActivity(packageName, className, timeStamp)
            // Nothing is in front while an app is on its way out, which is the state a
            // recents swipe and a return to the home screen both pass through.
            UsageEvents.Event.ACTIVITY_PAUSED -> when {
                top == null || top.packageName != packageName -> top
                top.className == null || className == null -> null
                top.className == className -> null
                else -> top
            }

            else -> top
        }
    }

    /**
     * Where the events have been folded up to for good, and what was in front at that point.
     *
     * The platform records usage events on a handler of its own, so an event can become readable
     * a moment after its timestamp. A query that started each time exactly where the last one
     * ended would skip an event that arrived late - its timestamp falls before the new start - and
     * an app whose resume was skipped is an app the watch never sees in front: the hold that
     * opened it runs out and everything is put back while it is on screen. So the last
     * [EVENT_SETTLE_MILLIS] are read again on every pass, from the state before them, and only
     * what is older than that is taken as settled.
     */
    private var settledUntil = 0L
    private var settledTop: TopActivity? = null
    @Volatile
    private var cachedForeground: String? = null
    // The user the cached foreground belongs to. Usage events are the calling user's; the
    // shell's activity line names the user, which is what a work profile app needs.
    @Volatile
    private var cachedForegroundUser: Int? = null

    /**
     * When the app the last foreground read named was resumed, or null when that read was live
     * and has no event behind it (the shell's answer, or nothing in front).
     */
    @Volatile
    private var foregroundResumedAt: Long? = null

    private const val EVENT_SETTLE_MILLIS = 5_000L

    private fun foregroundFromUsage(): String? {
        val manager = ShizukuApplication.application
            .getSystemService(UsageStatsManager::class.java) ?: return cachedForeground

        val now = System.currentTimeMillis()
        // Ten minutes back the first time, only the unsettled window after that.
        val since = if (settledUntil == 0L) now - FIRST_LOOK_BACK_MILLIS else settledUntil
        val events = runCatching { manager.queryEvents(since, now) }.getOrNull()
            ?: return cachedForeground

        val settleBefore = now - EVENT_SETTLE_MILLIS
        val event = UsageEvents.Event()
        var top = settledTop
        var settled = settledTop
        while (events.hasNextEvent()) {
            events.getNextEvent(event)
            top = foldForegroundEvent(
                top, event.eventType, event.packageName, event.className, event.timeStamp
            )
            // Events come in time order, so this is the state at the settle line once the
            // events before it are through.
            if (event.timeStamp < settleBefore) settled = top
        }

        settledUntil = maxOf(since, settleBefore)
        settledTop = settled
        cachedForeground = top?.packageName
        // Usage events are answered for the user this app runs as, so that is the user they
        // describe.
        cachedForegroundUser = UserHandleCompat.myUserId()
        foregroundResumedAt = top?.resumedAt?.takeIf { it > 0L }
        return cachedForeground
    }

    /**
     * The same question asked of the shell, for a device with no usage access.
     *
     * One dumpsys, filtered on the device so only the one line comes back over the binder:
     * measured at about twenty milliseconds, which is what makes a poll every second or so
     * affordable.
     */
    private fun foregroundFromShell(): String? {
        // A live read: there is no event, so nothing to call stale.
        foregroundResumedAt = null
        val line = runShellCommand(
            "dumpsys activity activities 2>/dev/null | " +
                "grep -m1 -E 'topResumedActivity|mResumedActivity'"
        ) ?: return null

        // topResumedActivity=ActivityRecord{91967062 u0 com.example/.MainActivity t429}
        cachedForegroundUser = FOREGROUND_USER.find(line)?.groupValues?.get(1)?.toIntOrNull()
        return FOREGROUND.find(line)?.groupValues?.get(1)
    }

    private const val FIRST_LOOK_BACK_MILLIS = 10 * 60 * 1000L

    private val FOREGROUND = Regex("""\bu\d+\s+([A-Za-z0-9_.]+)/""")
    private val FOREGROUND_USER = Regex("""\bu(\d+)\s+""")

    /**
     * One pass of the rule: the app in front decides.
     *
     * Everything is derived from the foreground each time rather than tracked as state, which is
     * what makes this recoverable: whatever is hidden and should not be is put back on the next
     * pass, including after the process was killed in the middle of a hide.
     */
    fun reconcile(): String? {
        val foreground = foregroundPackage()

        // An app this app just launched counts as in front until it really is: the hiding has to be
        // in place before the app reads the settings, and the app being in front is already too late
        // for that. See [openWithHiding]. Dropped the moment the platform names it, so from there
        // the ordinary rule - hide while it is in front - is what holds it.
        //
        // Only by a report of it coming to the front after the hold was taken. The top is
        // remembered between passes, so right after a restart's force-stop the stopped app can
        // still be named; releasing on that let the next pass see the launch activity in front
        // and put everything back while it was still waiting to reopen the app.
        val hold = openingHold()
        if (hold != null && openingSeen(hold.first, hold.second, foreground, foregroundResumedAt)) {
            releaseOpening(hold)
        }
        val opening = openingPackage()

        var hidingFor: String? = null

        // An app the user closed counts as gone even when the platform still names it the last
        // app to come to the front: a swipe out of recents does not always leave a pause behind
        // it, and the watch would go on hiding for an app that is not there. That is what DUMP
        // is for, and it is the only reason it is asked for.
        //
        // And it stays gone after this hide ends. The pass that put the settings back also reset
        // the time the exit records are compared against, so on the next pass they no longer say
        // the app was closed - and the same stale report hid everything again for an app that was
        // not there. The close is kept until the app is opened again; see [openedAgainSinceClose].
        val closed = closedApp
        if (closed != null && foreground == closed.first &&
            openedAgainSinceClose(closed.first, closed, foregroundResumedAt)
        ) {
            closedApp = null
        }
        // Recovery grace is armed only from an app the platform actually reports in front, never
        // from an opening hold: a reopen that never landed would otherwise refresh the grace on
        // every pass and, once the 15-second hold timed out, keep the settings hidden for the whole
        // grace and block recovery. Before this it could be held for up to the full grace.
        val observedInFront = foreground?.takeIf {
            // Not the app whose opening hold is still pending: right after a restart's force-stop the
            // platform can still name the stopped app in front, and arming the grace from that stale
            // report would, if the reopen then failed, hold the settings off past the 15-second hold.
            // A genuine resume releases the hold above this line, so a real reopen still arms grace.
            it != opening && !closedByUserSince(it, sessionStartFor(it)) && mayActFor(it)
        }
        // The observed app in front, plus - once an app leaves - every app a grace is still holding
        // the settings off for, until each one's grace runs out or the user is seen to close it.
        // A set, so several listed apps open together each keep their own hold at once.
        val graceHeld = activeWithGrace(observedInFront)
        // No app in front at all is not an app leaving. Some apps (Pehchaan's face check, a
        // system dialog over a banking app) leave the platform reporting nothing for a few
        // seconds while they are still on screen; ending the hide there put debugging back on
        // and the app caught it a moment later. So the app last hidden for is held on through a
        // short run of "nothing", unless the user is seen closing it. A real other app or the
        // launcher in front still ends the hide at once.
        val now = SystemClock.elapsedRealtime()
        if (observedInFront != null && observedInFront in graceHeld) {
            lastFrontApp = observedInFront to now
        }
        val front = lastFrontApp
        val nothingHeld = if (foreground == null && front != null &&
            now - front.second < NOTHING_IN_FRONT_HOLD_MS &&
            !closedByUserSince(front.first, sessionStartFor(front.first))
        ) front.first else null
        if (foreground != null && foreground != front?.first) lastFrontApp = null
        val held = if (nothingHeld != null) graceHeld + nothingHeld else graceHeld
        // An app this app just launched still counts as active for the hiding itself until the
        // platform names it, so the hide is in place before the app reads the settings - but the
        // opening hold does not arm a grace above.
        val active = if (opening != null) held + opening else held
        // The app the notification speaks for: the launching app first, then the longest-lived
        // grace, then the plain foreground when it is one we hide for.
        val displayApp = opening ?: primaryGraceApp() ?: observedInFront?.takeIf { it in active }

        Signal.entries.forEach { signal ->
            // A mode somebody switched off is put back and left alone, list and all: turning it
            // off is a statement about now, not about the apps named on it.
            if (!isSignalEnabled(signal)) {
                putBack(signal)
                return@forEach
            }

            val apps = appsFor(signal)
            if (apps.isEmpty()) return@forEach

            // The one thing the watch will not do, whatever a list says: cut the connection it
            // is watching through. A list that names it stays named and is simply not applied.
            if (carriesSession(signal)) {
                putBack(signal)
                return@forEach
            }

            // Hidden if any active app lists this signal - the union, so one app's extra signal
            // stays hidden even while a different held app is the one on screen.
            val wanted = active.any { it in apps }
            when {
                wanted -> {
                    if (!isHidden(signal)) {
                        if (signal in hiddenThisSession && cameBackWarned.add(signal)) {
                            Diag.warn(TAG, "${signal.name} came back on while hidden for $displayApp; hiding it again")
                        }
                        hide(signal)
                    }
                    if (isHidden(signal)) hiddenThisSession.add(signal)
                    // Only a signal that is really hidden names the app, so the notification says
                    // what is true rather than what was asked for.
                    if (isHidden(signal)) hidingFor = displayApp
                }

                // Only signals this app hid are put back; a setting that is already off with no
                // record belongs to the user or to another setting such as "Disable Developer
                // options" and must be left alone.
                else -> putBack(signal)
            }
        }

        // Why a hide ended, said once. The hidden window is the one stretch nobody can watch over
        // adb, so when an app complains that the settings came back while it was open, this line
        // is the only account of what the watch saw at that moment.
        val wasHidingFor = lastHidingFor
        if (wasHidingFor != null && hidingFor == null) {
            val closedAt = userCloseSince(wasHidingFor, hiddenSince())
            if (closedAt != null) {
                val close = wasHidingFor to closedAt
                // Kept here, so the app is neither hidden for nor restarted until it is opened
                // again, and handed to the watch once, so its restart marker goes.
                closedApp = close
                userClose = close
            }
            Diag.info(
                TAG,
                "stopped hiding for $wasHidingFor: foreground=${foreground ?: "nothing"}, " +
                    "opening=${opening ?: "none"}, " +
                    "closedByUser=${closedAt != null}"
            )
        }
        lastHidingFor = hidingFor

        if (hidingFor == null) {
            hiddenThisSession.clear()
            cameBackWarned.clear()
            // Nothing is held, so a grace still counting down is holding nothing off and only
            // keeping the server from coming back. End it here as well as on close and expiry.
            endGraceNow()
            forgetHiddenSince()
            managerStops.clear()
        }
        return hidingFor
    }

    /** The app last seen in front while hidden for, and when, for [NOTHING_IN_FRONT_HOLD_MS]. */
    private var lastFrontApp: Pair<String, Long>? = null

    /** How long a hide is held on while the platform reports no app in front at all. */
    private const val NOTHING_IN_FRONT_HOLD_MS = 15_000L

    /** Signals seen hidden since the hide began, so one that turns back on by itself is noticed. */
    private val hiddenThisSession = mutableSetOf<Signal>()

    /** Signals already reported as coming back on, so the log says it once per hide. */
    private val cameBackWarned = mutableSetOf<Signal>()

    /** The app the last pass hid for, so the pass that lets go can say why. */
    private var lastHidingFor: String? = null

    /** An app the user closed while it was hidden for, and when; taken by the watch. */
    @Volatile
    private var userClose: Pair<String, Long>? = null

    /** The last user close [reconcile] saw end a hide, once. */
    fun takeUserClose(): Pair<String, Long>? = userClose.also { userClose = null }

    /**
     * The last app the user closed while it was hidden for, and when, kept until it is opened
     * again. Unlike [userClose] it is not taken: both the hide and the restart consult it.
     */
    @Volatile
    private var closedApp: Pair<String, Long>? = null

    /**
     * Whether [packageName], named in front by the last foreground read, may be hidden for or
     * restarted: not while it is the app the user closed and has not opened since.
     */
    fun mayActFor(packageName: String): Boolean =
        openedAgainSinceClose(packageName, closedApp, foregroundResumedAt)

    /**
     * Whether [packageName] in front is not the app the user [closed], or has been opened again.
     *
     * A swipe out of recents does not always leave a pause behind, so the closed app can go on
     * being named in front. Hiding for it then hides the settings for an app that is not there,
     * and restarting it reopens an app the user just closed. It is acted for again once it is
     * resumed after the close, or when the read is live ([resumedAt] null) and so cannot be
     * naming an app that has gone.
     */
    internal fun openedAgainSinceClose(
        packageName: String,
        closed: Pair<String, Long>?,
        resumedAt: Long?
    ): Boolean = closed == null || closed.first != packageName ||
        resumedAt == null || resumedAt > closed.second

    /**
     * Whether the foreground report shows the app a hold is waiting for, come to the front after
     * the hold was taken at [openingAt].
     *
     * [foregroundSince] null is a live read with no event behind it, which cannot be stale.
     */
    internal fun openingSeen(
        opening: String,
        openingAt: Long,
        foreground: String?,
        foregroundSince: Long?
    ): Boolean = foreground == opening && (foregroundSince == null || foregroundSince >= openingAt)

    /**
     * What the watch's restart marker becomes after a pass that saw [foreground].
     *
     * Kept while the restarted app is in front, while this app's own launch activity is (it is the
     * step between the stop and the reopen), and while nothing is named. Dropped once another app
     * is in front, which is the user leaving. Kept even when nothing could be hidden: the app is
     * reopened either way, and dropping the marker then had it force-stopped again on every pass.
     */
    internal fun restartMarkerAfter(marker: String?, foreground: String?, self: String): String? =
        when (foreground) {
            null, marker, self -> marker
            else -> null
        }


    // ---- changing ----------------------------------------------------------------

    /**
     * Whether hiding this signal would cut the connection Shizuku itself is running on.
     *
     * The setting hides, and then the server that hid it is gone: the shell is a child of the adb
     * daemon that serves this very toggle, so turning it off kills the shell mid-write, and with
     * it the only thing that could have put the setting back. Measured rather than guessed - with
     * Shizuku started over wireless debugging, hiding it left three writes unwritten and the
     * server dead, the watchdog brought the server back, and the next pass killed it again.
     *
     * Which toggle that is comes from the transport the start actually used, not from the method
     * that was asked for: a wireless start in TCP mode reaches adbd over the classic port, and
     * that port rides on USB debugging. A start without Wi-Fi follows the same rule for the
     * transport it recorded; only when no transport was recorded are both toggles refused, since
     * either could be the one carrying the server.
     */
    fun carriesSession(signal: Signal): Boolean =
        !hasUsageAccess() && carriesSignal(
            signal,
            runningStartMethod(),
            ShizukuSettings.getLastAdbTransport()
        )

    /**
     * The transport rule behind [carriesSession], split out so it can be decided without a device.
     *
     * [method] is how the running server was started and [transport] is the transport its start
     * recorded. A method that did not come over ADB has no toggle to protect. An unknown
     * transport falls back to the method's own toggle, or to both toggles for a start without
     * Wi-Fi, so an older record cannot turn the guard off.
     */
    internal fun carriesSignal(signal: Signal, method: Int, transport: Int): Boolean {
        if (signal != Signal.USB_DEBUGGING && signal != Signal.WIRELESS_DEBUGGING) return false
        if (method != ShizukuSettings.StartMethod.USB &&
            method != ShizukuSettings.StartMethod.WIRELESS &&
            method != ShizukuSettings.StartMethod.WIRELESS_NO_NETWORK
        ) {
            return false
        }
        // A start without Wi-Fi can use either port: the classic one on Android 17, the
        // wireless one on older platforms. The running server only needs the toggle behind
        // the port it actually used, so the recorded transport decides. With no record, both
        // are refused because either one could be the one carrying the server.
        if (method == ShizukuSettings.StartMethod.WIRELESS_NO_NETWORK) {
            return when (transport) {
                ShizukuSettings.ADB_TRANSPORT_TCP -> signal == Signal.USB_DEBUGGING
                ShizukuSettings.ADB_TRANSPORT_TLS -> signal == Signal.WIRELESS_DEBUGGING
                else -> true
            }
        }

        val onClassicPort = when (transport) {
            ShizukuSettings.ADB_TRANSPORT_TCP -> true
            ShizukuSettings.ADB_TRANSPORT_TLS -> false
            // No start of ours recorded a transport: judge it by the method it used.
            else -> method == ShizukuSettings.StartMethod.USB
        }
        return signal == if (onClassicPort) Signal.USB_DEBUGGING else Signal.WIRELESS_DEBUGGING
    }

    /**
     * How the running server was started, falling back to the method configured for the next
     * start when no start of ours recorded one. The running one is what decides whether a
     * transport is ours to cut, and it is not always the configured one.
     */
    private fun runningStartMethod(): Int {
        val running = ShizukuSettings.getRunningStartMethod()
        return if (running >= 0) running else ShizukuSettings.getStartMethod()
    }

    /**
     * Puts one app on or off a signal's list.
     *
     * Membership is a rule, so it is written down whether or not the setting is hidden at this
     * moment: whether it should be hidden is a question only the foreground can answer.
     */
    fun setOnList(signal: Signal, packageName: String, listed: Boolean): Boolean {
        val apps = appsFor(signal).toMutableSet()
        if (listed) apps.add(packageName) else apps.remove(packageName)
        ShizukuSettings.getPreferences().edit().putStringSet(appsPref(signal), apps).apply()
        if (listed) giveDefaultGraceIfNew(packageName)
        // Changing a list is asking for the rule to run, so it also ends a suspension.
        setPaused(false)
        return appsFor(signal).contains(packageName) == listed
    }

    /** Takes an app off every list, which is what the notification's Restore does. */
    fun unlist(packageName: String): Boolean {
        var changed = false
        Signal.entries.forEach { signal ->
            if (setOnList(signal, packageName, false)) changed = true
        }
        return changed
    }

    /**
     * Hides one signal, remembering what each of its keys was first.
     *
     * The originals are written down before the first write and never overwritten, so hiding the
     * same thing twice cannot record the lie as the truth and leave restore with nothing to put
     * back.
     */
    /**
     * Applies the hiding for one app and then opens it, which is the order that works.
     *
     * An app that reads the settings while it starts cannot be helped by a watch that reacts to it
     * being in front - that is after its first read. Measured on a Nothing A065: YONO SBI crashed on
     * every launch with the watch's write landing a second in, and started normally when the same
     * write was made before the launch. So the write comes first, and the app is remembered as
     * coming: without that the watch's next pass would see nothing in front and put it straight
     * back, before the app had even drawn.
     */
    fun openWithHiding(signal: Signal, packageName: String): Boolean {
        // The hold first, so the server dying in the drop is not restarted under the app.
        openingRef.set(packageName to System.currentTimeMillis())
        runCatching { dropComputerConnections(packageName) }
            .onFailure { Diag.warn(TAG, "drop computer connections failed", it) }
        val hidden = hide(signal)

        val intent = ShizukuApplication.appContext.packageManager
            .getLaunchIntentForPackage(packageName)
            ?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (intent == null) {
            // No way to open it: the hiding was asked for and stays, but nothing is coming for the
            // hold to wait on.
            forgetOpening()
            return hidden
        }

        openingRef.set(packageName to System.currentTimeMillis())
        runCatching { ShizukuApplication.appContext.startActivity(intent) }
            .onFailure {
                Diag.warn(TAG, "could not open $packageName with its settings hidden", it)
                forgetOpening()
            }
        return hidden
    }

    /**
     * Whether [packageName] is on a list that is switched on and that the watch will apply.
     *
     * What decides whether an app opened from the launcher is worth restarting: an app no list
     * applies to has nothing to read again.
     */
    fun isListed(packageName: String): Boolean = Signal.entries.any { signal ->
        isSignalEnabled(signal) && packageName in appsFor(signal) && !carriesSession(signal)
    }

    /** Whether the accessibility list names [packageName] and is hidden now. */
    fun isAccessibilityHiddenFor(packageName: String): Boolean =
        isSignalEnabled(Signal.ACCESSIBILITY) &&
            packageName in appsFor(Signal.ACCESSIBILITY) &&
            isHidden(Signal.ACCESSIBILITY)

    /** Whether [packageName] is the app a hide-then-open is waiting for. */
    fun isOpening(packageName: String): Boolean = openingPackage() == packageName

    /**
     * Drops every computer that is connected over adb, before a listed app opens.
     *
     * Some apps (HDFC PayZapp, measured on a OnePlus 13R) refuse to open while a computer holds
     * a live adb connection, even with every debugging setting hidden, and do not mind wireless
     * debugging merely being on. Nothing from here can close one connection: the only way is to
     * stop adbd, which happens when both debugging toggles are off. So both go to 0, this waits
     * for the Shizuku server to go with adbd (it is the sign adbd is down), and both are put back
     * to what the shell read before. Shizuku's server goes down too; the hold the caller has
     * already taken keeps the watchdog from fighting it, and the watch starts it again once the
     * app is closed.
     *
     * Best effort: a computer that was connected can reconnect by itself a few seconds later.
     * Skipped when there is no shell, because then adbd's state cannot be read to put it back.
     */
    fun dropComputerConnections(packageName: String) {
        if (!isDropComputersEnabled()) return
        if (!shellAvailable()) {
            Diag.info(TAG, "drop computer connections: skipped, no shell to read adb state")
            return
        }
        val usb = runShellCommand("settings get global adb_enabled")?.trim()
        val wifi = runShellCommand("settings get global adb_wifi_enabled")?.trim()
        if (usb == null || wifi == null) {
            Diag.info(TAG, "drop computer connections: skipped, adb state unreadable")
            return
        }
        // A toggle this app's list hides anyway is hidden here, through the normal hide, so its
        // original is recorded while it is still on and it stays off. Turning it back on for a
        // moment and hiding it again straight after is what left wireless debugging coming back
        // on by itself while PayZapp was open: the platform was still acting on the "on".
        val hideUsb = willHide(Signal.USB_DEBUGGING, packageName)
        val hideWifi = willHide(Signal.WIRELESS_DEBUGGING, packageName)
        val context = ShizukuApplication.appContext
        val started = SystemClock.elapsedRealtime()
        var off = true
        if (hideWifi) off = runCatching { hide(Signal.WIRELESS_DEBUGGING) }.getOrDefault(false) and off
        else off = context.writeGlobalSetting("adb_wifi_enabled", 0) and off
        if (hideUsb) off = runCatching { hide(Signal.USB_DEBUGGING) }.getOrDefault(false) and off
        else off = context.writeGlobalSetting("adb_enabled", 0) and off
        if (!off) {
            Diag.warn(TAG, "drop computer connections: debugging write refused")
        }
        while (shellAvailable() && SystemClock.elapsedRealtime() - started < DROP_WAIT_MS) {
            SystemClock.sleep(DROP_POLL_MS)
        }
        val down = !shellAvailable()
        val putBack = mutableListOf<String>()
        if ((!hideWifi && wifi == "1") || (!hideUsb && usb == "1")) {
            // Short gap so adbd is really stopped before it is asked to start again.
            SystemClock.sleep(DROP_SETTLE_MS)
            if (!hideWifi && wifi == "1") {
                context.writeGlobalSetting("adb_wifi_enabled", 1); putBack += "wifi"
            }
            if (!hideUsb && usb == "1") {
                context.writeGlobalSetting("adb_enabled", 1); putBack += "usb"
            }
        }
        Diag.info(
            TAG,
            "drop computer connections: adbd ${if (down) "stopped" else "NOT stopped"} " +
                "in ${SystemClock.elapsedRealtime() - started} ms, was usb=$usb wifi=$wifi, " +
                "left hidden ${listOfNotNull("usb".takeIf { hideUsb }, "wifi".takeIf { hideWifi }).ifEmpty { listOf("none") }.joinToString(",")}, " +
                "put back ${putBack.ifEmpty { listOf("none") }.joinToString(",")}"
        )
    }

    /** Whether the hide for [packageName] is going to hide [signal]: the same test [hideAllFor] uses. */
    private fun willHide(signal: Signal, packageName: String): Boolean =
        isSignalEnabled(signal) && packageName in appsFor(signal) && !carriesSession(signal)

    private const val DROP_WAIT_MS = 3_000L
    private const val DROP_POLL_MS = 100L
    private const val DROP_SETTLE_MS = 300L

    /**
     * Hides every signal whose list names [packageName], and takes the hold that keeps them
     * hidden until the platform names the app in front. The first half of a hide-then-open; the
     * caller does the opening.
     */
    fun hideAllFor(packageName: String): Boolean {
        var hidden = false
        Signal.entries.forEach { signal ->
            if (!isSignalEnabled(signal)) return@forEach
            if (packageName !in appsFor(signal)) return@forEach
            if (carriesSession(signal)) return@forEach
            if (runCatching { hide(signal) }.getOrDefault(false)) hidden = true
        }
        openingRef.set(packageName to System.currentTimeMillis())
        return hidden
    }

    /**
     * Restarts [packageName] so it starts again with the hidden values.
     *
     * The app in front has already read the visible settings - it read them while starting,
     * before the watch could see it - and only a new process can read the hidden ones.
     *
     * The order is the whole of this. The old order was hide, then restart through the shell,
     * and it could never work for the transport Shizuku itself runs on: hiding wireless debugging
     * kills adbd, adbd takes the shell with it, and the restart that followed found no shell and
     * was skipped without a word - the app went on with the settings it read first. So the shell
     * does only what must happen while it is alive: it stops the app and opens
     * [HidingLaunchActivity]. That activity is in the foreground, so it may open another app
     * under the platform's background-activity rules, and it writes the settings with this app's
     * own WRITE_SECURE_SETTINGS - no shell needed - before it opens the app again. Whatever
     * happens to the shell after that no longer matters.
     *
     * The same hold [openWithHiding] uses is taken first, so the pass after the kill keeps
     * hiding instead of putting the settings back in the gap before the app is up again.
     */
    fun restartForLaunch(packageName: String): Boolean {
        if (!PACKAGE_NAME.matches(packageName)) {
            Diag.warn(TAG, "not restarting $packageName: not a package name")
            return false
        }
        if (!shellAvailable()) {
            Diag.warn(TAG, "not restarting $packageName: there is no shell to do it with")
            return false
        }

        val launchable = runCatching {
            ShizukuApplication.appContext.packageManager
                .getLaunchIntentForPackage(packageName) != null
        }.getOrDefault(false)
        if (!launchable) {
            Diag.warn(TAG, "not restarting $packageName: it has nothing to launch")
            return false
        }

        openingRef.set(packageName to System.currentTimeMillis())

        // Remembered so the exit this stop leaves behind is not read as the user closing the app.
        // Before the call, so the time cannot be later than the exit record: a stop that took
        // longer than the slack would otherwise have its own exit read as the user's.
        val stopAt = System.currentTimeMillis()
        managerStops.record(packageName, stopAt)
        // No stop, no restart: reopening an app that is still running would only bring the
        // process that already read the settings back to the front. The pass after this one
        // hides for it in the ordinary way. A stop that did not happen leaves no exit, so its
        // record goes too, or it would take the user's own close a moment later.
        if (!PackageTools.forceStop(ShizukuApplication.appContext, packageName)) {
            Diag.warn(TAG, "not restarting $packageName: the force-stop did not succeed")
            managerStops.forget(packageName, stopAt)
            forgetOpening()
            return false
        }

        val self = ShizukuApplication.appContext.packageName
        val trampoline = "$self/${HidingLaunchActivity::class.java.name}"
        val output = runShellCommand(
            "am start -n $trampoline --es ${HidingLaunchActivity.EXTRA_PACKAGE} $packageName"
        )
        // No output is not a failure here: the trampoline may hide the shell's own transport
        // before `am start` has finished answering.
        val started = output == null || !output.contains("Error")

        if (!started) {
            Diag.warn(TAG, "restart of $packageName did not take: $output")
            forgetOpening()
        }
        return started
    }

    /**
     * The stops [restartForLaunch] made in this hiding interval, per app.
     *
     * Per app and not only the last one: a restart of a second listed app in the same interval
     * used to overwrite the first app's stop, and the first app's exit record then read as the
     * user closing it - the settings came back while it was open. Cleared when the interval ends,
     * together with the time it began.
     */
    internal class ManagerStops {
        private val stops = HashMap<String, MutableList<Long>>()

        @Synchronized
        fun record(packageName: String, at: Long) {
            stops.getOrPut(packageName) { mutableListOf() }.add(at)
        }

        /**
         * The exits of [packageName] at [exits] that are not one of our stops, in their order.
         *
         * Each recorded stop accounts for one exit at most, the closest within the slack: a stop
         * leaves exactly one exit record behind, so any other exit near it - the user closing the
         * reopened app a moment later - is still the user's.
         */
        @Synchronized
        fun userExits(packageName: String, exits: List<Long>): List<Long> {
            val unmatched = exits.toMutableList()
            stops[packageName].orEmpty().sorted().forEach { stop ->
                unmatched
                    .filter { kotlin.math.abs(it - stop) <= FORCED_STOP_SLACK_MS }
                    .minByOrNull { kotlin.math.abs(it - stop) }
                    ?.let { unmatched.remove(it) }
            }
            return unmatched
        }

        /**
         * The latest user exit of [packageName] at or after [sinceMillis], or null.
         *
         * Matched against our stops before the time filter, not after: a restart stops the app
         * before the trampoline hides anything, so its exit comes before the hide began. Filtered
         * out first, it was never matched, and the stop left over took the user's own close.
         */
        @Synchronized
        fun latestUserExit(packageName: String, exits: List<Long>, sinceMillis: Long): Long? =
            userExits(packageName, exits).filter { it >= sinceMillis }.maxOrNull()

        /** Drops a stop recorded at [at] that did not happen, so it cannot take a user's exit. */
        @Synchronized
        fun forget(packageName: String, at: Long) {
            stops[packageName]?.remove(at)
        }

        @Synchronized
        fun clear() = stops.clear()
    }

    private val managerStops = ManagerStops()

    /** How far either side of a stop of ours an exit record is taken to be that stop. */
    private const val FORCED_STOP_SLACK_MS = 3_000L

    private val PACKAGE_NAME = Regex("""[A-Za-z][A-Za-z0-9_]*(\.[A-Za-z0-9_]+)+""")

    /**
     * The app a hide-then-open is waiting for, and when it was asked for.
     *
     * Atomic, because it is written from the launch activity's thread and the UI while the watch,
     * the watchdog and the starter read it: a hold is only ever let go of by comparing it with the
     * one that was read, so a newer hold written in between is never lost with it.
     */
    private val openingRef = AtomicReference<Pair<String, Long>?>(null)

    /** How long an app may take to appear before the hold lets go. */
    private const val OPENING_GRACE_MS = 15_000L

    /** The live hold - the app and when it was taken - or null once it has run out. */
    private fun openingHold(): Pair<String, Long>? {
        while (true) {
            val hold = openingRef.get() ?: return null
            if (System.currentTimeMillis() - hold.second <= OPENING_GRACE_MS) return hold
            // Only the hold that ran out; a newer one written meanwhile is read again.
            if (openingRef.compareAndSet(hold, null)) return null
        }
    }

    /** Lets go of [hold], and only of it. */
    private fun releaseOpening(hold: Pair<String, Long>) {
        openingRef.compareAndSet(hold, null)
    }

    private fun openingPackage(): String? = openingHold()?.first

    /**
     * The app a hide-then-open is holding the settings hidden for, or null.
     *
     * Read by whatever would start the server: through the gap between the hide and the next
     * pass of the watch, this hold is the only record that a debugging toggle is being held off.
     */
    fun pendingOpening(): String? = openingPackage()

    private fun forgetOpening() {
        openingRef.set(null)
    }

    fun hide(signal: Signal): Boolean {
        // When the hiding started, which is what the exit records are compared against: an app
        // closed before this was hidden is not news. Set before the VPN branch returns, so an app
        // hidden only for VPN still gives the grace a session timestamp to measure a user-close
        // against - without one the close is never seen and the VPN stays down until the deadline.
        // This wall-clock stamp is separate from the grace's monotonic elapsedRealtime deadline.
        if (hiddenSince() == 0L) {
            ShizukuSettings.getPreferences().edit()
                .putLong(PREF_HIDDEN_SINCE, System.currentTimeMillis())
                .apply()
        }

        if (signal == Signal.VPN) return takeVpnDown()
        if (signal == Signal.CUSTOM_KEYBOARD) return hideKeyboard()
        if (isHidden(signal)) return true

        val saved = originals(signal)
        signal.keys.forEach { key ->
            // A redacted read cannot say what the switch was, so it is not recorded at all:
            // restoring a redacted zero as if it were the truth is what would leave the toggle
            // off afterwards.
            if (isRedacted(key)) return@forEach
            if (!saved.containsKey(key.id)) {
                val current = readKey(key)
                // What the setting says now is only an original if it is not already the lie.
                if (trustworthy(key, current)) saved[key.id] = current
            }
        }
        writeOriginals(signal, saved)

        var applied = true
        signal.keys.forEach { key ->
            if (!writeKey(key, key.hidden)) {
                Diag.warn(TAG, "hiding ${signal.name} would not take: ${key.id}")
                applied = false
            } else if (isRedacted(key)) {
                markHidden(key, true)
            }
        }
        return applied
    }

    /**
     * Puts [signal] back the way it was found.
     *
     * A key that will not go back keeps its recorded value, so that a restore that did not take
     * is offered again rather than forgotten along with the value that would have put it back.
     */
    fun restore(signal: Signal): Boolean {
        if (signal == Signal.VPN) return bringVpnBack()
        if (signal == Signal.CUSTOM_KEYBOARD) return bringKeyboardBack()

        val saved = originals(signal)
        var applied = true

        signal.keys.forEach { key ->
            if (!saved.containsKey(key.id)) {
                // A redacted key is never recorded, so the marker is the only record that it was
                // hidden. Put the switch back into view rather than leaving it off for good.
                if (isRedacted(key) && key.id in hiddenKeys()) {
                    val visible = key.visible
                    if (visible == null || !writeKey(key, visible)) {
                        Diag.warn(TAG, "bringing ${key.id} back would not take")
                        applied = false
                    } else {
                        markHidden(key, false)
                    }
                }
                return@forEach
            }

            val value = saved.remove(key.id)
            // A stored value for a redacted key cannot be what the switch was, so the value that
            // brings it back is used instead of replaying a redacted zero.
            val restoreTo = if (isRedacted(key)) key.visible else value

            if (restoreTo == null) {
                if (isRedacted(key)) return@forEach
                if (!deleteKey(key)) {
                    Diag.warn(TAG, "restoring ${key.id} would not take")
                    applied = false
                    saved[key.id] = value
                } else {
                    markHidden(key, false)
                }
                return@forEach
            }

            if (!isRedacted(key) && !trustworthy(key, value)) {
                // Nothing is written: putting the lie back is not a restore, and the value the
                // setting really had was never recorded, so there is nothing to put back.
                Diag.warn(TAG, "not restoring ${key.id}: the remembered value is the hidden one")
                return@forEach
            }

            if (!writeKey(key, restoreTo, restoring = true)) {
                Diag.warn(TAG, "restoring ${key.id} would not take")
                applied = false
                saved[key.id] = value
            } else {
                markHidden(key, false)
            }
        }

        writeOriginals(signal, saved)
        return applied
    }

    /** Puts everything back, which is what anything that stops hiding does. */
    fun restoreAll(): Boolean = Signal.entries.fold(true) { all, signal -> restore(signal) && all }

    private const val PDNS_MODE_ID = "global/private_dns_mode"
    private const val PDNS_HOST_ID = "global/private_dns_specifier"

    /**
     * The Private DNS this app will put back - mode to hostname - while Hiding holds it off, or
     * null when nothing is held. The Private DNS screen shows this instead of the "off" the
     * hidden app is being shown.
     */
    fun heldPrivateDns(): Pair<String?, String?>? {
        val saved = originals(Signal.PRIVATE_DNS)
        if (saved.isEmpty()) return null
        // A mode not written down was "off" (the hidden value is never recorded); one recorded
        // as unset is Android's default, automatic.
        val mode = if (saved.containsKey(PDNS_MODE_ID)) saved[PDNS_MODE_ID] ?: "opportunistic" else "off"
        return mode to saved[PDNS_HOST_ID]
    }

    /**
     * Changes what Hiding puts back for Private DNS, so a pick made while it holds is the one that
     * comes back when the app closes or its grace ends, and the hidden app never sees it. Returns
     * false when nothing is held, and the caller writes the setting itself.
     */
    fun replaceHeldPrivateDns(mode: String, hostname: String?): Boolean {
        val saved = originals(Signal.PRIVATE_DNS)
        if (saved.isEmpty()) return false
        saved[PDNS_MODE_ID] = mode
        if (!hostname.isNullOrEmpty()) saved[PDNS_HOST_ID] = hostname
        writeOriginals(Signal.PRIVATE_DNS, saved)
        return true
    }

    /** The app Hiding holds Private DNS for: the one in grace, else one on its list; null if none. */
    fun privateDnsHolder(): String? =
        if (heldPrivateDns() == null) null
        else graceAppName() ?: appsFor(Signal.PRIVATE_DNS).firstOrNull()

    /**
     * Puts a signal back only when this app recorded hiding it.
     *
     * Never writes a default visible value for an unrecorded off setting: that overwrote
     * "Disable Developer options" and any debugging switch the user turned off themselves.
     */
    private fun putBack(signal: Signal) {
        if (hasRecord(signal)) restore(signal)
    }

    /**
     * Whether a remembered value can be trusted as an original.
     *
     * A value equal to the hidden one is the lie itself rather than what the setting used to be:
     * the only way to remember it is to read the setting while it was already hidden, which is
     * what a read that failed part way through a hide used to look like. Writing that back is how
     * a device ends up with a setting that is neither what it had nor what was asked of it -
     * measured, once, on the private DNS mode, which came back empty and had to be put right by
     * hand.
     */
    private fun trustworthy(key: SettingKey, value: String?): Boolean = value != key.hidden

    /** Whether this app holds a record (saved originals, VPN client, or redacted marker) for [signal]. */
    private fun hasRecord(signal: Signal): Boolean = when (signal) {
        Signal.VPN -> rememberedVpnClient() != null
        Signal.CUSTOM_KEYBOARD -> keyboardRecorded()
        else -> originals(signal).isNotEmpty() || run {
            val hidden = hiddenKeys()
            signal.keys.any { isRedacted(it) && it.id in hidden }
        }
    }

    /**
     * Whether this app has written a debugging toggle off and not yet put it back.
     *
     * The watch hides first and says who it hides for afterwards, so for a moment the toggle is
     * off with no app named. The server dies in that moment, and a restart taken then turned
     * wireless debugging back on under Pehchaan while the card said "Holding settings".
     */
    fun holdsDebuggingOff(): Boolean =
        hasRecord(Signal.USB_DEBUGGING) || hasRecord(Signal.WIRELESS_DEBUGGING)

    /** Whether a signal is hidden, or a record says it is being hidden right now. */
    fun isHeld(signal: Signal): Boolean = hasRecord(signal) || isHidden(signal)

    // ---- the keyboard ------------------------------------------------------------

    private const val PREF_KBD_SAFE = "hiding_kbd_safe"
    private const val PREF_KBD_MODE = "hiding_kbd_mode"
    private const val PREF_KBD_ORIG_DEFAULT = "hiding_kbd_orig_default"
    private const val PREF_KBD_ORIG_ENABLED = "hiding_kbd_orig_enabled"
    /** The keyboards the stronger mode turned off, so exactly those come back. */
    private const val PREF_KBD_TURNED_OFF = "hiding_kbd_turned_off"

    /** Stored for "the setting was not there", which is not the same as an empty one. */
    private const val KBD_UNSET = "\u0000"

    private val KBD_DEFAULT = SettingKey("secure", "default_input_method", "")
    private val KBD_ENABLED = SettingKey("secure", "enabled_input_methods", "")

    /** How far hiding the keyboard goes. The key is what the prototype calls it. */
    enum class KeyboardMode(val key: String) {
        /** Switch to the safe keyboard while a listed app is open, then back. */
        SWITCH("A"),

        /**
         * Also turn off every keyboard that did not come with the phone, for apps that look at
         * the enabled list too (HDFC PayZapp refuses while any one is on, not only the one in use).
         */
        SWITCH_AND_DISABLE("B");

        companion object {
            fun fromKey(key: String?) = entries.firstOrNull { it.key == key } ?: SWITCH
        }
    }

    /** A keyboard turned on in system settings: its IME id and the name it shows. */
    data class Keyboard(val id: String, val label: String)

    /**
     * The keyboards turned on in system settings, which are the only ones safe to switch to.
     *
     * Asked of the input method service in-process (it needs the `<queries>` entry for
     * `android.view.InputMethod`); the settings list is the fallback, labelled by package.
     */
    fun enabledKeyboards(): List<Keyboard> {
        val app = ShizukuApplication.application
        val listed = runCatching {
            app.getSystemService(InputMethodManager::class.java).enabledInputMethodList
                .map { Keyboard(it.id, it.loadLabel(app.packageManager).toString()) }
        }.getOrDefault(emptyList())
        if (listed.isNotEmpty()) return listed
        return KeyboardIds.ids(readKey(KBD_ENABLED)).map { Keyboard(it, it.substringBefore('/')) }
    }

    /**
     * The turned-on keyboards in the settings format (`id;subtype;subtype:id…`).
     *
     * Android 17 (and apps targeting 36) answer an empty `enabled_input_methods` to an app's
     * read, though the shell still sees the list; on the 13R that made every hide refuse with
     * "the safe keyboard is not turned on". So the input method service is asked instead, which
     * also gives each keyboard's turned-on subtypes (their hash codes are what the setting holds).
     * The settings read is used only when it has something in it.
     */
    private fun enabledList(): String {
        readKey(KBD_ENABLED)?.takeIf { it.isNotBlank() }?.let { return it }
        return runCatching {
            val imm = ShizukuApplication.application.getSystemService(InputMethodManager::class.java)
            imm.enabledInputMethodList.joinToString(":") { imi ->
                (listOf(imi.id) + imm.getEnabledInputMethodSubtypeList(imi, false).map { it.hashCode().toString() })
                    .joinToString(";")
            }
        }.getOrDefault("")
    }

    /**
     * Writes the turned-on list and says whether the service took it. Checked by ids through
     * [enabledList], since the setting may not read back; never writes an empty list.
     */
    private fun writeEnabledList(value: String): Boolean {
        if (KeyboardIds.ids(value).isEmpty()) {
            kbTrace("refused to write an empty keyboard list")
            return false
        }
        val put = runCatching { Settings.Secure.putString(resolver, KBD_ENABLED.name, value) }
            .onFailure { Diag.warn(KB_TAG, "writing enabled_input_methods threw", it) }
            .getOrDefault(false)
        if (!put) return false
        val want = KeyboardIds.ids(value)
        repeat(5) {
            SystemClock.sleep(100)
            val now = KeyboardIds.ids(enabledList())
            if (now.size == want.size && want.all { w -> now.any { KeyboardIds.same(it, w) } }) return true
        }
        kbTrace("enabled list written but the service shows something else")
        return false
    }

    /** The keyboard in use now, or null when none is set. */
    fun currentKeyboard(): String? = readKey(KBD_DEFAULT)?.takeIf { it.isNotBlank() }

    fun chosenSafeKeyboard(): String? =
        ShizukuSettings.getPreferences().getString(PREF_KBD_SAFE, null)

    fun chooseSafeKeyboard(id: String) {
        ShizukuSettings.getPreferences().edit().putString(PREF_KBD_SAFE, id).apply()
    }

    fun keyboardMode(): KeyboardMode =
        KeyboardMode.fromKey(ShizukuSettings.getPreferences().getString(PREF_KBD_MODE, null))

    fun setKeyboardMode(mode: KeyboardMode) {
        ShizukuSettings.getPreferences().edit().putString(PREF_KBD_MODE, mode.key).apply()
    }

    private fun keyboardRecorded(): Boolean =
        ShizukuSettings.getPreferences().contains(PREF_KBD_ORIG_DEFAULT)

    private fun recordedKeyboard(pref: String): String? =
        ShizukuSettings.getPreferences().getString(pref, null)?.takeIf { it != KBD_UNSET }

    /**
     * Hidden means: the safe keyboard is the one in use and, in the stronger mode, the keyboard
     * it replaced is no longer turned on.
     */
    private fun keyboardHidden(): Boolean {
        val safe = chosenSafeKeyboard() ?: return false
        if (!KeyboardIds.same(currentKeyboard(), safe)) return false
        if (keyboardMode() != KeyboardMode.SWITCH_AND_DISABLE) return true
        val custom = recordedKeyboard(PREF_KBD_ORIG_DEFAULT)
        return KeyboardIds.ids(enabledList()).none { mustTurnOff(it, safe, custom) }
    }

    /** Whether the phone itself ships [id]'s app (a system app, updated or not). */
    private fun systemKeyboard(id: String): Boolean = runCatching {
        val info = ShizukuApplication.application.packageManager.getApplicationInfo(id.substringBefore('/'), 0)
        info.flags and android.content.pm.ApplicationInfo.FLAG_SYSTEM != 0
    }.getOrDefault(false)

    /** In the stronger mode: every keyboard but the safe one that is the custom one or not the phone's own. */
    private fun mustTurnOff(id: String, safe: String, custom: String?): Boolean =
        !KeyboardIds.same(id, safe) && (KeyboardIds.same(id, custom) || !systemKeyboard(id))

    /**
     * Switches to the safe keyboard and, in the stronger mode, turns the custom one off.
     *
     * Refuses rather than guesses: with no safe keyboard chosen, or one that is not turned on,
     * there would be nothing to type with. What was there is recorded once, before the first
     * write, and the stronger mode never strips a list that would leave the safe one out.
     */
    fun hideKeyboard(): Boolean {
        kbTrace("hide: start")
        val ok = hideKeyboardSteps()
        kbTrace("hide: ${if (ok) "done" else "FAILED"}")
        return ok
    }

    private fun hideKeyboardSteps(): Boolean {
        val safe = chosenSafeKeyboard()
        if (safe == null) {
            Diag.warn(TAG, "no safe keyboard chosen, so the custom keyboard is left as it is")
            return false
        }
        if (keyboardHidden()) return true

        val enabledNow = enabledList()
        if (!KeyboardIds.contains(enabledNow, safe)) {
            Diag.warn(TAG, "the safe keyboard $safe is not turned on, so it cannot be switched to")
            return false
        }

        val prefs = ShizukuSettings.getPreferences()
        if (!keyboardRecorded()) {
            val current = currentKeyboard()
            // Already on the safe keyboard: nothing to hide and nothing to put back.
            if (current == null || KeyboardIds.same(current, safe)) return true
            prefs.edit()
                .putString(PREF_KBD_ORIG_DEFAULT, current)
                .putString(PREF_KBD_ORIG_ENABLED, enabledNow ?: KBD_UNSET)
                .commit()
        }

        if (!switchKeyboard(safe)) {
            Diag.warn(TAG, "switching to the safe keyboard would not take")
            return false
        }

        if (keyboardMode() == KeyboardMode.SWITCH_AND_DISABLE) {
            val custom = recordedKeyboard(PREF_KBD_ORIG_DEFAULT)
            val list = enabledList()
            val off = KeyboardIds.ids(list).filter { mustTurnOff(it, safe, custom) }
            if (off.isEmpty()) return true
            val stripped = KeyboardIds.keepOnly(list) { id -> off.none { KeyboardIds.same(it, id) } }
            if (!KeyboardIds.contains(stripped, safe)) {
                Diag.warn(TAG, "turning keyboards off would leave no safe keyboard, so they stay on")
                return false
            }
            // Recorded before the write, added to what an earlier pass turned off.
            val before = KeyboardIds.split(prefs.getString(PREF_KBD_TURNED_OFF, null))
            val all = before + off.filter { id -> before.none { KeyboardIds.same(it, id) } }
            prefs.edit().putString(PREF_KBD_TURNED_OFF, KeyboardIds.join(all)).commit()
            if (!writeEnabledList(stripped)) {
                Diag.warn(TAG, "turning the other keyboards off would not take")
                return false
            }
            Diag.info(TAG, "turned off while hidden: ${off.joinToString()}")
        }
        return true
    }

    /**
     * Puts the custom keyboard back: turned on first, then in use, because the platform will not
     * make a keyboard the default while it is off.
     *
     * Only the custom keyboard's own entry goes back into the enabled list, so a keyboard the user
     * turned on or off meanwhile stays that way. And if they picked a third keyboard while this
     * was hidden, that choice stands: only the safe keyboard is switched away from.
     */
    private fun bringKeyboardBack(): Boolean {
        if (!keyboardRecorded()) return true
        kbTrace("restore: start")
        val ok = bringKeyboardBackSteps()
        kbTrace("restore: ${if (ok) "done" else "FAILED"}")
        return ok
    }

    private fun bringKeyboardBackSteps(): Boolean {
        val custom = recordedKeyboard(PREF_KBD_ORIG_DEFAULT)
        val originalList = recordedKeyboard(PREF_KBD_ORIG_ENABLED)

        val forget = {
            ShizukuSettings.getPreferences().edit()
                .remove(PREF_KBD_ORIG_DEFAULT)
                .remove(PREF_KBD_ORIG_ENABLED)
                .remove(PREF_KBD_TURNED_OFF)
                .commit()
            true
        }

        // Every keyboard the stronger mode turned off goes back on (the custom one too, for a
        // record from before this list was kept), each with its own subtypes.
        val turnedOff = KeyboardIds.split(ShizukuSettings.getPreferences().getString(PREF_KBD_TURNED_OFF, null))
        val toRestore = (turnedOff + listOfNotNull(custom)).filter(::keyboardInstalled)
        val enabledNow = enabledList()
        val merged = toRestore.fold(enabledNow) { acc, id -> KeyboardIds.withEntryFrom(acc, originalList, id) }
        if (toRestore.any { !KeyboardIds.contains(enabledNow, it) } && !writeEnabledList(merged)) {
            Diag.warn(TAG, "turning the keyboards back on would not take")
            return false
        }

        if (custom == null) return forget()
        if (!keyboardInstalled(custom)) {
            Diag.warn(TAG, "$custom is no longer installed, so it cannot be put back")
            return forget()
        }

        val current = currentKeyboard()
        val safe = chosenSafeKeyboard()
        val userChoseAnother = current != null && !KeyboardIds.same(current, custom) &&
            (safe == null || !KeyboardIds.same(current, safe))
        if (!userChoseAnother && !KeyboardIds.same(current, custom) && !switchKeyboard(custom)) {
            Diag.warn(TAG, "switching back to $custom would not take")
            return false
        }
        return forget()
    }

    private fun keyboardInstalled(id: String): Boolean = runCatching {
        ShizukuApplication.application.packageManager.getPackageInfo(id.substringBefore('/'), 0)
        true
    }.getOrDefault(false)

    /**
     * Makes [id] the keyboard in use, and says whether the platform kept it.
     *
     * The settings provider first, in-process like every other write here; the input method
     * service listens to that key. Read back after a moment, because the service puts the old
     * value back when it refuses one. The shell's `ime set` is the fallback when it is there.
     */
    private fun switchKeyboard(id: String): Boolean {
        val wrote = writeKey(KBD_DEFAULT, id)
        if (settledOn(id)) {
            kbTrace("switch to $id: settings write kept")
            return true
        }
        val shell = shellAvailable()
        kbTrace("switch to $id: settings write ${if (wrote) "accepted but not kept" else "refused"}; shell ${if (shell) "there, trying ime set" else "not there"}")
        if (!shell) return false
        runShellCommand("ime set $id")
        return settledOn(id).also { kbTrace("switch to $id: ime set ${if (it) "kept" else "not kept"}") }
    }

    /**
     * One "Keyboard" line in the app's own log, which is kept on the phone and needs no adb:
     * what happened, then the state it left (in use, turned on, mode, safe one, foreground app,
     * whether the shell is there). Ids are shortened to their package.
     */
    private fun kbTrace(event: String) {
        runCatching {
            val short = { id: String? -> id?.substringBefore('/') ?: "-" }
            val on = KeyboardIds.ids(enabledList()).joinToString(",") { short(it) }
            val off = KeyboardIds.split(ShizukuSettings.getPreferences().getString(PREF_KBD_TURNED_OFF, null))
                .joinToString(",") { short(it) }
            val fg = runCatching { foregroundPackage() }.getOrNull()
            Diag.info(
                KB_TAG,
                "$event | in use ${short(currentKeyboard())} | on [$on] | turned off by us [$off] | " +
                    "mode ${keyboardMode().key} | safe ${short(chosenSafeKeyboard())} | front ${fg ?: "-"} | " +
                    "shell ${if (shellAvailable()) "yes" else "no"}"
            )
        }
    }

    private const val KB_TAG = "Keyboard"

    private fun settledOn(id: String): Boolean {
        repeat(3) {
            SystemClock.sleep(150)
            if (!KeyboardIds.same(currentKeyboard(), id)) return false
        }
        return true
    }

    // ---- the tunnel --------------------------------------------------------------

    private const val PREF_VPN_CLIENT = "hiding_vpn_client"
    private const val PREF_VPN_CHOSEN = "hiding_vpn_chosen"

    /**
     * Whether a VPN is up, asked of the platform rather than the shell.
     *
     * In-process and free: the tunnel is a network, and a network is something any app holding
     * ACCESS_NETWORK_STATE can see. That is what makes "back to what it was" possible at all -
     * an app that only knows how to force-stop a client can turn a VPN on that was never on.
     */
    fun vpnUp(): Boolean = runCatching {
        val manager = connectivity() ?: return false
        manager.allNetworks
            .mapNotNull { manager.getNetworkCapabilities(it) }
            .any { it.hasTransport(NetworkCapabilities.TRANSPORT_VPN) }
    }.getOrDefault(false)

    private fun connectivity(): ConnectivityManager? =
        ShizukuApplication.application.getSystemService(ConnectivityManager::class.java)

    /**
     * The apps that could be holding a tunnel, which is every app declaring a VpnService.
     *
     * Asked of the package manager rather than guessed from the network: a VPN network does not
     * name its owner in anything a normal app may read, and the field that does is hidden API.
     * VpnService answers to an intent action, so the clients are exactly the packages that
     * declare one - in-process, no permission, and needing the `<queries>` entry in the manifest
     * that package visibility demands.
     */
    fun vpnCandidates(): List<String> = runCatching {
        val manager = ShizukuApplication.application.packageManager
        manager.queryIntentServices(Intent("android.net.VpnService"), 0)
            .map { it.serviceInfo.packageName }
            .distinct()
    }.getOrDefault(emptyList())

    /**
     * The client to act on: the one chosen, or the only one there is.
     *
     * More than one candidate and no choice made means this refuses rather than guesses, because
     * stopping the wrong client is a tunnel taken down that can never be put back - the client
     * that was running is the only thing that knows how to bring it back.
     */
    private fun vpnClientPackage(): String? {
        chosenVpnClient()?.let { return it }

        val candidates = vpnCandidates()
        if (candidates.size == 1) return candidates.first()

        // Deliberately not "the first known client": a known name is not the same as the client
        // behind the tunnel, and stopping one while starting another would leave the device
        // without the VPN it had and with one it did not ask for.

        Diag.warn(TAG, "a VPN is up and ${candidates.size} clients could hold it: $candidates")
        return null
    }

    fun chosenVpnClient(): String? =
        ShizukuSettings.getPreferences().getString(PREF_VPN_CHOSEN, null)

    /** Set once a choice has been made, so a second client cannot be acted on by accident. */
    fun chooseVpnClient(packageName: String) {
        ShizukuSettings.getPreferences().edit().putString(PREF_VPN_CHOSEN, packageName).apply()
    }

    private fun rememberedVpnClient(): String? =
        ShizukuSettings.getPreferences().getString(PREF_VPN_CLIENT, null)

    private fun rememberVpnClient(packageName: String) {
        ShizukuSettings.getPreferences().edit().putString(PREF_VPN_CLIENT, packageName).apply()
    }

    private fun forgetVpnClient() {
        ShizukuSettings.getPreferences().edit().remove(PREF_VPN_CLIENT).apply()
    }

    /** Hidden means: this app took a tunnel down, and it is still down. */
    private fun vpnTakenDown(): Boolean = rememberedVpnClient() != null && !vpnUp()

    /**
     * Takes the tunnel down by stopping the client that owns it.
     *
     * Nothing to do when no VPN is up: the device is not on a tunnel and this app did not take
     * one away, so there is nothing to remember and nothing to put back later.
     */
    fun takeVpnDown(): Boolean {
        if (!vpnUp()) {
            forgetVpnClient()
            return true
        }

        val client = vpnClientPackage()
        if (client == null) {
            Diag.warn(TAG, "a VPN is up and the client behind it was not identified")
            return false
        }

        rememberVpnClient(client)
        runShellCommand("am force-stop $client")
        // Asked, not assumed: the tunnel is gone when the platform says there is no VPN network.
        return !vpnUp()
    }

    /**
     * Asks the same client for the tunnel back, and only if this app took it away.
     *
     * Five clients are known by the commands that start their tunnels, taken from what VPNOnOff
     * sends: a client whose own start action is known is asked directly, and anything else is
     * relaunched and left to reconnect on its own - which some do and some do not, so the record
     * is dropped either way rather than claiming a tunnel that may not be there.
     */
    private fun bringVpnBack(): Boolean {
        val client = rememberedVpnClient() ?: return true

        // Somebody else already brought it back, or it never really went down.
        if (vpnUp()) {
            forgetVpnClient()
            return true
        }

        if (!shellAvailable()) return false

        val command = VPN_START[client]
            ?: "monkey -p $client -c android.intent.category.LAUNCHER 1"
        Diag.info(TAG, "asking $client for the tunnel back")
        runShellCommand(command)
        forgetVpnClient()
        return true
    }

    private val VPN_START = mapOf(
        "com.github.metacubex.clash.meta" to
            "am start -a com.github.metacubex.clash.meta.action.START_CLASH " +
            "-n com.github.metacubex.clash.meta/com.github.kr328.clash.ExternalControlActivity " +
            "--activity-multiple-task --activity-no-history --activity-no-animation " +
            "--activity-exclude-from-recents",
        "com.appshub.bettbox" to
            "am start -a com.appshub.bettbox.action.START " +
            "-n com.appshub.bettbox/com.appshub.bettbox.TempActivity " +
            "--activity-multiple-task --activity-no-history --activity-no-animation " +
            "--activity-exclude-from-recents",
        "com.follow.clash" to
            "am start -a com.follow.clash.action.START -n com.follow.clash/.TempActivity " +
            "--activity-multiple-task --activity-no-history --activity-no-animation " +
            "--activity-exclude-from-recents",
        "com.getsurfboard" to
            "am start -a android.intent.action.VIEW -d surfboard:///start -p com.getsurfboard",
        "com.nebula.clashmi" to
            "cmd deviceidle tempwhitelist -d 10000 com.nebula.clashmi >/dev/null 2>&1; " +
            "am broadcast --user current --receiver-foreground --include-stopped-packages " +
            "-a com.nebula.clashmi.action.CONNECT " +
            "-n com.nebula.clashmi/com.nebula.clashmi.AutomationCommandReceiver"
    )

    private fun originals(signal: Signal): MutableMap<String, String?> =
        ShizukuSettings.getPreferences()
            .getStringSet(originalsPref(signal), emptySet())
            .orEmpty()
            .associate { entry ->
                val split = entry.indexOf('=')
                // No `=` at all is a key that was not set, which is not the same as one that was
                // set to nothing.
                if (split < 0) entry to null else entry.substring(0, split) to entry.substring(split + 1)
            }
            .toMutableMap()

    private fun writeOriginals(signal: Signal, saved: Map<String, String?>) {
        val entries = saved.entries.map { (id, value) -> if (value == null) id else "$id=$value" }
        ShizukuSettings.getPreferences().edit()
            .putStringSet(originalsPref(signal), entries.toSet())
            .apply()
    }

    private const val IDENTIFIER = """[\p{L}_$][\p{L}\p{N}_$]*"""
    private const val QUALIFIED_NAME = "$IDENTIFIER(?:\\.$IDENTIFIER)*"
    private val SERVICE_COMPONENT = Regex("$QUALIFIED_NAME/\\.?$QUALIFIED_NAME")

    private fun serviceIds(value: String): Set<String>? {
        val ids = mutableSetOf<String>()
        for (id in value.split(':')) {
            if (id.isEmpty()) continue
            if (!SERVICE_COMPONENT.matches(id)) return null
            ids.add(canonicalAccessibilityId(id))
        }
        return ids
    }

    /** Android may reorder the restored services and shorten their class names. */
    internal fun restoredServicesMatch(expected: String?, actual: String?): Boolean {
        if (expected == null || actual == null) return expected == actual
        val wanted = serviceIds(expected) ?: return false
        return serviceIds(actual) == wanted
    }

    internal fun restoredShellServicesMatch(expected: String?, output: String?): Boolean {
        if (output == null || !output.startsWith('[') || !output.endsWith("\n]")) return false
        val actual = output.substring(1, output.length - 2).takeUnless { it == "null" }
        return restoredServicesMatch(expected, actual)
    }

    private fun writeKey(key: SettingKey, value: String, restoring: Boolean = false): Boolean = runCatching {
        writeKeyChecked(key, value, restoring)
    }.onFailure {
        if (key == KBD_DEFAULT || key == KBD_ENABLED) Diag.warn(KB_TAG, "writing ${key.name} threw", it)
    }.getOrDefault(false)

    private fun writeKeyChecked(key: SettingKey, value: String, restoring: Boolean = false): Boolean = run {
        val put = when (key.namespace) {
            "global" -> Settings.Global.putString(resolver, key.name, value)
            "secure" -> Settings.Secure.putString(resolver, key.name, value)
            else -> false
        }
        when {
            !put -> false
            // Android 17 will not read a redacted debug switch back, so the accepted write is the
            // only evidence there is; a read there answers 0 whatever was written.
            isRedacted(key) -> true
            // Read back, always: a write the provider accepted is not the same as a setting the
            // platform is using, and the switches have to be able to say which happened.
            // A restored accessibility list can come back reordered or with short class
            // names, so it is compared as a set of services, not as text.
            restoring && key.id == "secure/enabled_accessibility_services" ->
                restoredServicesMatch(value, readKey(key))
            else -> readKey(key) == value
        }
    }

    /**
     * Removes a key rather than setting it to nothing, which is the only way back to a key that
     * was never there: an empty string is a value somebody chose.
     */
    private fun deleteKey(key: SettingKey): Boolean = runCatching {
        val put = when (key.namespace) {
            "global" -> Settings.Global.putString(resolver, key.name, null)
            "secure" -> Settings.Secure.putString(resolver, key.name, null)
            else -> false
        }
        when {
            !put -> false
            isRedacted(key) -> true
            else -> readKey(key) == null
        }
    }.getOrDefault(false)
}
