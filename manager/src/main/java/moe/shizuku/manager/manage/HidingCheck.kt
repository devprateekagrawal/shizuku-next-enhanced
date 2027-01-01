package moe.shizuku.manager.manage

import android.accessibilityservice.AccessibilityServiceInfo
import android.content.Context
import android.os.SystemClock
import android.view.accessibility.AccessibilityManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import moe.shizuku.manager.AppConstants
import moe.shizuku.manager.ShizukuApplication
import moe.shizuku.manager.ShizukuSettings
import moe.shizuku.manager.receiver.ShizukuReceiverStarter
import moe.shizuku.manager.service.HidingWatchService
import moe.shizuku.manager.utils.Diag
import moe.shizuku.manager.utils.runShellCommand
import org.json.JSONObject

/**
 * Hiding check: hides what Hiding would hide for one app, reads every setting back the way an
 * ordinary app reads it, and puts everything back. The app itself is never opened.
 *
 * It uses [Hiding]'s own hide and restore, so a test that is cut short leaves the same records a
 * hide does, and everything that already puts those back (the watch, the next start) still does.
 *
 * Two things keep it and the watch apart. [passLock] is held for the whole test, so the watch
 * makes no pass that would put the settings back halfway. And [holdingFor] names the app while
 * settings are off, so neither the watchdog nor a start writes debugging back on under the test.
 */
object HidingCheck {

    private const val TAG = AppConstants.TAG

    private const val PREF_RESULTS = "hiding_check_results"
    private const val PREF_RUNNING = "hiding_check_running"
    private const val PREF_FAILED = "hiding_check_failed"

    /** What the app reads for one setting, and for the visible ones why. */
    enum class Kind(val seen: Boolean) {
        /** Hidden. */
        OK(false),

        /** Already off on this phone, so there was nothing to hide. */
        NONE(false),

        /** Android itself answers "off" to every app. */
        SYS(false),

        /** The app is not on this setting's list. */
        LIST(true),

        /** The setting's switch is off on the Hiding page. */
        SIGNAL_OFF(true),

        /** Shizuku runs over it and has no usage access, so Hiding leaves it on. */
        SESSION(true),

        /** More than one VPN app, and none chosen. */
        VPN_CHOICE(true),

        /** No safe keyboard to switch to. */
        KEYBOARD_CHOICE(true),

        /** It was hidden, and read as on all the same. */
        CAME_BACK(true)
    }

    /**
     * One finished test. [phone] is what each setting was before it: "on", "off", a number of
     * services, a DNS host or a keyboard's name. [setup] is what the lists said then.
     */
    data class Result(
        val at: Long,
        val kinds: Map<Signal, Kind>,
        val phone: Map<Signal, String>,
        val safeKeyboard: String?,
        val setup: String
    ) {
        val seen: List<Signal> get() = Signal.entries.filter { kinds[it]?.seen == true }
    }

    enum class Phase { HIDING, READING, RESTORING }

    data class Run(
        val packageName: String,
        val phase: Phase,
        val reading: Signal? = null,
        val done: Map<Signal, Kind> = emptyMap()
    )

    sealed interface Blocker {
        data object Off : Blocker
        data object Paused : Blocker
        data class Held(val packageName: String) : Blocker
    }

    /** Held by the test for its whole length and by the watch for each pass. */
    internal val passLock = Mutex()

    private val _run = MutableStateFlow<Run?>(null)
    val run: StateFlow<Run?> = _run

    /** Settings the last test could not put back. */
    private val _notBack = MutableStateFlow<List<Signal>>(emptyList())
    val notBack: StateFlow<List<Signal>> = _notBack

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile
    private var job: Job? = null

    @Volatile
    private var held: Pair<String, Long>? = null

    /** The app a test holds settings off for right now. Lapses by itself, so no start is blocked for good. */
    fun holdingFor(): String? =
        held?.takeIf { SystemClock.elapsedRealtime() - it.second < HOLD_LIMIT_MS }?.first

    // ---- the rule ------------------------------------------------------------------

    /**
     * Why [Signal] would stay visible whatever the phone does, or null when Hiding would hide it.
     * In the order the user can do something about them.
     */
    internal fun setupReason(
        listed: Boolean,
        enabled: Boolean,
        carriesSession: Boolean,
        vpnUnclear: Boolean,
        noSafeKeyboard: Boolean
    ): Kind? = when {
        !listed -> Kind.LIST
        !enabled -> Kind.SIGNAL_OFF
        carriesSession -> Kind.SESSION
        vpnUnclear -> Kind.VPN_CHOICE
        noSafeKeyboard -> Kind.KEYBOARD_CHOICE
        else -> null
    }

    /** The answer known before anything is hidden, or null when only the test can tell. */
    internal fun knownBefore(phoneOn: Boolean, redacted: Boolean, reason: Kind?): Kind? = when {
        !phoneOn -> Kind.NONE
        redacted -> Kind.SYS
        else -> reason
    }

    /** What stands in the way of hiding [signal] for [packageName] as the lists are now. */
    fun reasonNow(signal: Signal, packageName: String): Kind? = setupReason(
        listed = packageName in Hiding.appsFor(signal),
        enabled = Hiding.isSignalEnabled(signal),
        carriesSession = Hiding.carriesSession(signal),
        vpnUnclear = signal == Signal.VPN && Hiding.chosenVpnClient() == null && Hiding.vpnCandidates().size > 1,
        noSafeKeyboard = signal == Signal.CUSTOM_KEYBOARD && !safeKeyboardReady()
    )

    private fun safeKeyboardReady(): Boolean {
        val safe = Hiding.chosenSafeKeyboard() ?: return false
        return Hiding.enabledKeyboards().any { KeyboardIds.same(it.id, safe) }
    }

    /** Everything a result depends on besides the phone, so a later change can be noticed. */
    fun setupNow(packageName: String): String = Signal.entries.joinToString(";") { signal ->
        // The lists themselves and not [reasonNow], which also depends on how Shizuku was started.
        val state = if (packageName !in Hiding.appsFor(signal)) "unlisted" else if (Hiding.isSignalEnabled(signal)) "on" else "off"
        "${signal.name}=$state"
    } +
        ";vpn=${Hiding.chosenVpnClient() ?: Hiding.vpnCandidates().singleOrNull().orEmpty()}" +
        ";kbd=${if (safeKeyboardReady()) Hiding.chosenSafeKeyboard() else ""}/${Hiding.keyboardMode().key}"

    /**
     * What [tested], visible in the last test, is as the lists are [now]: the reason to show, or
     * null when whatever stood in the way is gone and only a new test can tell.
     */
    internal fun since(tested: Kind, now: Kind?, usageAccess: Boolean): Kind? = when {
        // Nothing on a list explains this one, so only another test can.
        tested == Kind.CAME_BACK -> tested
        // Without usage access it only looks settled, because Shizuku runs another way just now.
        tested == Kind.SESSION && now == null && !usageAccess -> tested
        else -> now
    }

    /** The settings visible in [result] that still are, each with its reason as of now. */
    fun stillSeen(result: Result, packageName: String): Map<Signal, Kind> {
        val usageAccess = HidingGrants.usageAccess()
        return result.seen.mapNotNull { signal ->
            since(result.kinds.getValue(signal), reasonNow(signal, packageName), usageAccess)?.let { signal to it }
        }.toMap()
    }

    /** Whether something [result] depends on was changed after it. */
    fun changedSince(result: Result, packageName: String): Boolean =
        result.setup != setupNow(packageName) || stillSeen(result, packageName).size != result.seen.size

    fun blocker(): Blocker? = when {
        !Hiding.isOn() -> Blocker.Off
        Hiding.isPaused() -> Blocker.Paused
        else -> (HidingWatchService.holdingFor() ?: Hiding.graceAppName())
            ?.takeIf { _run.value == null }
            ?.let { Blocker.Held(it) }
    }

    // ---- running -------------------------------------------------------------------

    /** Starts a test, unless one is running or something stands in the way. */
    fun start(packageName: String): Boolean {
        synchronized(this) {
            if (job?.isActive == true) return false
            if (!Hiding.shellAvailable() || blocker() != null) return false
            _run.value = Run(packageName, Phase.HIDING)
            forgetFailed(packageName)
            job = scope.launch { passLock.withLock { test(packageName) } }
                // Not a `finally` inside: a test stopped before its first step never gets there.
                .also { it.invokeOnCompletion { _run.value = null } }
            return true
        }
    }

    /** Ends the test early and returns once the settings are back. True when one was stopped. */
    suspend fun stop(): Boolean {
        val running = job?.takeIf { it.isActive } ?: return false
        running.cancel()
        running.join()
        return true
    }

    /** Ends the test because its page is gone. Nothing waits for it; the settings still go back. */
    fun cancel() {
        if (_run.value?.phase != Phase.RESTORING) job?.cancel()
    }

    private suspend fun test(packageName: String) {
        // An app opened while this waited for the watch's pass to end.
        if (HidingWatchService.holdingFor() != null) return
        prefs().edit().putString(PREF_RUNNING, packageName).commit()
        held = packageName to SystemClock.elapsedRealtime()

        val touched = mutableListOf<Signal>()
        var result: Result? = null
        var failed = false
        val startedAt = SystemClock.elapsedRealtime()
        try {
            HidingGrants.ensure()
            // What an earlier test could not put back would be read as "already off" here.
            Signal.entries.filter { Hiding.hasRecord(it) }.forEach { Hiding.restore(it) }

            val phone = Signal.entries.associateWith { phoneValue(it) }
            val known = Signal.entries.associateWith { signal ->
                knownBefore(
                    phoneOn = phone[signal] != OFF,
                    redacted = Hiding.isRedactedForApps(signal),
                    reason = reasonNow(signal, packageName)
                )
            }
            val setup = setupNow(packageName)
            val safe = safeKeyboardLabel()

            // The VPN is stopped through the shell, which the debugging switches take away.
            val order = listOf(Signal.VPN, Signal.CUSTOM_KEYBOARD) +
                Signal.entries.filter { it != Signal.VPN && it != Signal.CUSTOM_KEYBOARD }
            order.filter { known[it] == null }.forEach { signal ->
                currentCoroutineContext().ensureActive()
                touched += signal
                if (!runCatching { Hiding.hide(signal) }.getOrDefault(false)) {
                    Diag.warn(TAG, "hiding check: ${signal.name} would not hide")
                }
            }
            if (touched.isNotEmpty()) {
                // Long enough for a phone that turns a setting back on to have done it.
                delay(SETTLE_MS)
                if (Signal.ACCESSIBILITY in touched) waitForServicesToGo()
            }

            val done = LinkedHashMap<Signal, Kind>()
            Signal.entries.forEach { signal ->
                _run.value = Run(packageName, Phase.READING, signal, done.toMap())
                delay(READ_MS)
                done[signal] = known[signal] ?: if (readsHidden(signal)) Kind.OK else Kind.CAME_BACK
            }
            result = Result(System.currentTimeMillis(), done, phone, safe, setup)
            _run.value = Run(packageName, Phase.RESTORING, null, done)
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Throwable) {
            Diag.warn(TAG, "hiding check failed", e)
            failed = true
        } finally {
            withContext(NonCancellable) {
                _run.value = Run(packageName, Phase.RESTORING, null, _run.value?.done.orEmpty())
                val left = runCatching { putBack(touched) }
                    .onFailure { Diag.warn(TAG, "hiding check: putting back failed", it) }
                    .getOrDefault(touched.filter { Hiding.hasRecord(it) })
                held = null
                _notBack.value = left
                if (Signal.entries.none { Hiding.hasRecord(it) }) Hiding.forgetHiddenSince()
                result?.let { save(packageName, it) }
                prefs().edit().remove(PREF_RUNNING).apply {
                    if (failed) putString(PREF_FAILED, packageName)
                }.commit()
                Diag.info(
                    TAG,
                    "hiding check for $packageName: " +
                        (result?.kinds?.entries?.joinToString(" ") { "${it.key.name}=${it.value.name}" }
                            ?: if (failed) "failed" else "stopped") +
                        " | not back: ${left.ifEmpty { listOf("none") }.joinToString(",")}" +
                        " | ${SystemClock.elapsedRealtime() - startedAt} ms"
                )
            }
        }
    }

    /**
     * Puts [touched] back and returns what would not go. The settings need no shell, so they go
     * first; the VPN app is started through it, so it waits until Shizuku is back.
     */
    private suspend fun putBack(touched: List<Signal>): List<Signal> {
        touched.filter { it != Signal.VPN }.asReversed().forEach { signal ->
            for (attempt in 1..RESTORE_TRIES) {
                if (Hiding.restore(signal)) break
                delay(RESTORE_WAIT_MS)
            }
        }
        // From here a start may have the debugging switches again.
        held = null

        if (touched.isEmpty()) return emptyList()
        if (!Hiding.shellAvailable()) askForTheServer()
        val waiting = touched.filter { Hiding.hasRecord(it) }
        if (waiting.isNotEmpty() && waitForTheServer()) waiting.forEach { Hiding.restore(it) }
        return touched.filter { Hiding.hasRecord(it) }
    }

    private fun askForTheServer() {
        if (ShizukuSettings.getManuallyStopped()) return
        runCatching {
            ShizukuReceiverStarter.start(ShizukuApplication.application, forceStart = true, reason = "hiding-check")
        }.onFailure { Diag.warn(TAG, "hiding check: asking for a start failed", it) }
    }

    private suspend fun waitForTheServer(): Boolean {
        val deadline = SystemClock.elapsedRealtime() + SERVER_WAIT_MS
        while (SystemClock.elapsedRealtime() < deadline) {
            if (Hiding.shellAvailable()) return true
            delay(POLL_MS)
        }
        return false
    }

    /** "Put it back": another try at what the last test left off. True when all of it is back. */
    suspend fun retryPutBack(): Boolean = withContext(Dispatchers.IO) {
        passLock.withLock {
            if (HidingWatchService.holdingFor() != null) return@withLock false
            val left = _notBack.value.filter { Hiding.hasRecord(it) }.filterNot { signal ->
                Hiding.restore(signal) && !Hiding.hasRecord(signal)
            }
            _notBack.value = left
            left.isEmpty()
        }
    }

    /** Drops what has gone back since, which the watch may have done by itself. */
    fun refreshNotBack() {
        if (_run.value == null) _notBack.value = _notBack.value.filter { Hiding.hasRecord(it) }
    }

    /**
     * Called when the process starts. A mark still there means the last one died during a test:
     * the settings go back from the same records a hide leaves, and the page says it did not finish.
     */
    fun recover() {
        val packageName = prefs().getString(PREF_RUNNING, null) ?: return
        if (job?.isActive == true) return
        scope.launch {
            passLock.withLock {
                if (_run.value != null) return@withLock
                Diag.warn(TAG, "a hiding check for $packageName did not finish; putting everything back")
                Hiding.restoreAll()
                _notBack.value = Signal.entries.filter { Hiding.hasRecord(it) }
                prefs().edit().remove(PREF_RUNNING).putString(PREF_FAILED, packageName).commit()
            }
        }
    }

    fun didNotFinish(packageName: String): Boolean = prefs().getString(PREF_FAILED, null) == packageName

    private fun forgetFailed(packageName: String) {
        if (didNotFinish(packageName)) prefs().edit().remove(PREF_FAILED).apply()
    }

    // ---- reading -------------------------------------------------------------------

    const val ON = "on"
    const val OFF = "off"
    const val AUTOMATIC = "automatic"

    private fun phoneValue(signal: Signal): String = when (signal) {
        Signal.VPN -> if (Hiding.vpnUp()) ON else OFF
        Signal.CUSTOM_KEYBOARD -> Hiding.customKeyboard()
            ?.let { id -> Hiding.enabledKeyboards().firstOrNull { KeyboardIds.same(it.id, id) }?.label ?: id.substringBefore('/') }
            ?: OFF
        Signal.ACCESSIBILITY -> serviceCount(Hiding.readKey(signal.keys[0]))
        Signal.PRIVATE_DNS -> dnsValue(Hiding.readKey(signal.keys[0]), Hiding.readKey(signal.keys[1]))
        else -> {
            val key = signal.keys[0]
            // The app's own read is always "off" here, so the shell is asked; without an answer
            // it counts as on, as it does everywhere else in the app.
            val value = if (Hiding.isRedactedForApps(signal)) runShellCommand("settings get global ${key.name}") ?: "1"
            else Hiding.readKey(key)
            if (value == "1") ON else OFF
        }
    }

    internal fun serviceCount(services: String?): String {
        val count = services.orEmpty().split(':').count { it.isNotBlank() }
        return if (count == 0) OFF else count.toString()
    }

    internal fun dnsValue(mode: String?, host: String?): String = when (mode) {
        "off" -> OFF
        "hostname" -> host?.takeIf { it.isNotBlank() } ?: ON
        else -> AUTOMATIC
    }

    private fun safeKeyboardLabel(): String? = Hiding.chosenSafeKeyboard()?.let { safe ->
        Hiding.enabledKeyboards().firstOrNull { KeyboardIds.same(it.id, safe) }?.label
    }

    /** Whether an ordinary app finds [signal] off at this moment. */
    private fun readsHidden(signal: Signal): Boolean = when (signal) {
        Signal.VPN -> !Hiding.vpnUp()
        // Apps ask the accessibility manager as well, and it answers from what is really running.
        Signal.ACCESSIBILITY -> Hiding.isHidden(signal) && servicesGone()
        else -> Hiding.isHidden(signal)
    }

    private fun servicesGone(): Boolean = runCatching {
        val manager = ShizukuApplication.application.getSystemService(Context.ACCESSIBILITY_SERVICE) as AccessibilityManager
        manager.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK).isEmpty()
    }.getOrDefault(true)

    private suspend fun waitForServicesToGo() {
        val deadline = SystemClock.elapsedRealtime() + SERVICES_WAIT_MS
        while (!servicesGone() && SystemClock.elapsedRealtime() < deadline) delay(100)
    }

    // ---- results -------------------------------------------------------------------

    fun results(): Map<String, Result> = decode(prefs().getString(PREF_RESULTS, null))

    private fun save(packageName: String, result: Result) {
        prefs().edit().putString(PREF_RESULTS, encode(results() + (packageName to result))).apply()
    }

    internal fun encode(results: Map<String, Result>): String = JSONObject().apply {
        results.forEach { (pkg, r) ->
            put(pkg, JSONObject().apply {
                put("at", r.at)
                put("setup", r.setup)
                r.safeKeyboard?.let { put("safe", it) }
                put("kinds", JSONObject().apply { r.kinds.forEach { (s, k) -> put(s.name, k.name) } })
                put("phone", JSONObject().apply { r.phone.forEach { (s, v) -> put(s.name, v) } })
            })
        }
    }.toString()

    /** Anything that cannot be read is left out: the app then counts as not tested. */
    internal fun decode(text: String?): Map<String, Result> {
        val all = runCatching { JSONObject(text ?: return emptyMap()) }.getOrNull() ?: return emptyMap()
        val out = LinkedHashMap<String, Result>()
        for (pkg in all.keys()) {
            runCatching {
                val o = all.getJSONObject(pkg)
                val kinds = o.getJSONObject("kinds")
                val phone = o.getJSONObject("phone")
                out[pkg] = Result(
                    at = o.getLong("at"),
                    kinds = Signal.entries.associateWith { Kind.valueOf(kinds.getString(it.name)) },
                    phone = Signal.entries.associateWith { phone.getString(it.name) },
                    safeKeyboard = o.optString("safe").ifEmpty { null },
                    setup = o.getString("setup")
                )
            }
        }
        return out
    }

    private fun prefs() = ShizukuSettings.getPreferences()

    private const val SETTLE_MS = 1_500L
    private const val READ_MS = 500L
    private const val POLL_MS = 500L
    private const val RESTORE_TRIES = 3
    private const val RESTORE_WAIT_MS = 400L
    private const val SERVICES_WAIT_MS = 3_000L
    private const val SERVER_WAIT_MS = 45_000L
    private const val HOLD_LIMIT_MS = 60_000L
}
