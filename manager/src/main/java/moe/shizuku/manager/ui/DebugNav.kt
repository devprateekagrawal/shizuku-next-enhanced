package moe.shizuku.manager.ui

import android.content.Intent
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import moe.shizuku.manager.BuildConfig
import moe.shizuku.manager.ShizukuSettings
import moe.shizuku.manager.ui.theme.Design
import moe.shizuku.manager.ui.theme.ThemeState

/**
 * Debug builds only: opens a screen in a given design and theme from adb, so the screens can be
 * captured by a script and compared with the prototypes without tapping through the app.
 *
 *   adb shell am start -f 0x20000000 -n moe.shizuku.privileged.api/moe.shizuku.manager.MainActivity \
 *     --es dbg 1 --es design apple --es theme dark --ei tab 1 --es detail FIREWALL
 *
 * `tab` is the page index (0 Home ...), `detail` a [Detail] name or "none". `pkg` with
 * `detail APP_OPS` opens that app's detail page (`10:PKG` opens its work copy).
 *
 * Work profile captures on a phone without one: `--es wp on` (or `paused`) adds a fake work
 * copy of three user apps to every list while Shizuku runs; `--es wpprof work|personal` sets the
 * Profile filter, `--es wpauto busy|fail|old|result` an Autostart state, `--ez wpfdfail true` the
 * force dark write failure, `--ez wpuninstall true` the work detail's uninstall confirm.
 * `--es wp off` removes the seed.
 */
object DebugNav {
    data class Request(val tab: Int?, val detail: Detail?, val clearDetail: Boolean, val nonce: Long, val pkg: String? = null)

    var request by mutableStateOf<Request?>(null)
        private set

    /** `--ei setup N`: show the setup wizard on page N (captures of rows 79-81). */
    var setupPage by mutableStateOf<Int?>(null)

    /** `--es sub X`: a page inside a screen (modrepo: Find modules; logview: newest saved recording). */
    var sub by mutableStateOf<String?>(null)

    /** `--es adbport STATE`: Keep the ADB port seeded with a fake state (feature #6, see AdbPortScreen). */
    var adbPort by mutableStateOf<String?>(null)

    /**
     * `--es nowifi STATE`: Start without Wi-Fi seeded with a fake state (feature #8, see NoWifiStartScreen).
     * Page states: nowifi, off, enable, nowss, perm, starting, fallback, ok, rejected, gaveup, a17, displace, old.
     * Home states: home-starting, home-fallback, home-fail. Nothing real runs while a seed shows.
     */
    var noWifi by mutableStateOf<String?>(null)
    /** `--es installer STATE`: App installer / uninstaller seeded with a fake state (feature #7). */
    var installer by mutableStateOf<String?>(null)

    /** `--ez alerts true`: show every Home alert (row 44 captures). */
    var alerts by mutableStateOf(false)

    fun handle(intent: Intent?) {
        if (!BuildConfig.DEBUG || intent == null || intent.getStringExtra("dbg") == null) return
        intent.getStringExtra("design")?.let { Design.save(Design.fromKey(it)) }
        intent.getStringExtra("theme")?.let {
            val mode = when (it) {
                "dark" -> AppCompatDelegate.MODE_NIGHT_YES
                "light" -> AppCompatDelegate.MODE_NIGHT_NO
                else -> AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM
            }
            if (ShizukuSettings.getNightMode() != mode) {
                ShizukuSettings.getPreferences().edit()
                    .putInt(ShizukuSettings.Keys.KEY_NIGHT_MODE, mode).apply()
                AppCompatDelegate.setDefaultNightMode(mode)
            }
        }
        sub = intent.getStringExtra("sub")
        adbPort = intent.getStringExtra("adbport")
        noWifi = intent.getStringExtra("nowifi")
        installer = intent.getStringExtra("installer")
        alerts = intent.getBooleanExtra("alerts", false)
        when (intent.getStringExtra("wp")) {
            null -> Unit
            "off" -> moe.shizuku.manager.manage.WorkProfiles.seed = null
            else -> moe.shizuku.manager.manage.WorkProfiles.seed = moe.shizuku.manager.manage.WorkProfiles.Seed(
                paused = intent.getStringExtra("wp") == "paused",
                profile = intent.getStringExtra("wpprof"),
                autostart = intent.getStringExtra("wpauto"),
                forceDarkFail = intent.getBooleanExtra("wpfdfail", false),
                uninstall = intent.getBooleanExtra("wpuninstall", false),
            )
        }
        // `--es hold PKG`: hold PKG as if it just left the screen, 6:41 of its grace left (row 6).
        moe.shizuku.manager.manage.Hiding.debugHold(intent.getStringExtra("hold"), 401_000L)
        setupPage = if (intent.hasExtra("setup")) intent.getIntExtra("setup", 0) else null
        val tab = if (intent.hasExtra("tab")) intent.getIntExtra("tab", 0) else null
        val name = intent.getStringExtra("detail")
        val detail = Detail.entries.firstOrNull { it.name == name }
        request = Request(tab, detail, name == "none" || (tab != null && detail == null), System.nanoTime(), intent.getStringExtra("pkg"))
        ThemeState.refresh()
        intent.removeExtra("dbg")
    }
}
