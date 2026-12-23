package moe.shizuku.manager.start

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import moe.shizuku.manager.ShizukuSettings
import moe.shizuku.manager.receiver.ShizukuReceiverStarter.WorkerState

/** Where a start without Wi-Fi stands, as the Start without Wi-Fi page and Home show it. */
enum class NoWifiPhase { IDLE, STARTING, FALLBACK, OK, REJECTED, GAVE_UP }

/**
 * One start without Wi-Fi: its phase, which of the [StartRetryRule.FORCED_ATTEMPTS] tries is
 * running, which of the three steps it has reached, and when it began (the page's log starts there).
 */
data class NoWifiLive(
    val phase: NoWifiPhase = NoWifiPhase.IDLE,
    val attempt: Int = 1,
    val step: Int = 1,
    val since: Long = 0L,
    /** The hotspot took the Wi-Fi client down on this phone, so Wi-Fi was off for a moment. */
    val displaced: Boolean = false,
) {
    val busy: Boolean get() = phase == NoWifiPhase.STARTING || phase == NoWifiPhase.FALLBACK
}

/**
 * The arithmetic of [NoWifiStart], kept free of Android so it can be tested on its own. Nothing here
 * starts, stops or writes anything: it only follows what the worker reports.
 */
internal object NoWifiReducer {

    /** [state] from the worker of a start; [noWifi] when that start tries without Wi-Fi first. */
    fun onWorkerState(
        cur: NoWifiLive,
        state: WorkerState,
        noWifi: Boolean,
        forceNormal: Boolean,
        attempt: Int,
        classicPort: Boolean,
        now: Long,
    ): NoWifiLive {
        if (state == WorkerState.STOPPED) return if (cur.busy) NoWifiLive() else cur
        // A start that never tried without Wi-Fi is not this page's business.
        if (!noWifi && !forceNormal) return cur
        val since = if (cur.busy) cur.since else now
        if (forceNormal) {
            return NoWifiLive(NoWifiPhase.FALLBACK, StartRetryRule.FORCED_ATTEMPTS, 3, since)
        }
        val n = attempt.coerceIn(1, StartRetryRule.FORCED_ATTEMPTS)
        val mapped = when (state) {
            WorkerState.CONNECTING -> if (classicPort) 2 else 3
            else -> 1
        }
        // The port search reports itself again while it runs; a step once reached stays reached
        // within the same try. A wait for the next try starts the steps again.
        val sameTry = cur.phase == NoWifiPhase.STARTING && cur.attempt == n
        val step = when {
            state == WorkerState.AWAITING_RETRY -> 1
            sameTry -> maxOf(cur.step, mapped)
            else -> mapped
        }
        return NoWifiLive(NoWifiPhase.STARTING, n, step, since)
    }

    /** The private hotspot is about to open: step 2 of the hotspot route. */
    fun onHotspot(cur: NoWifiLive): NoWifiLive =
        if (cur.phase == NoWifiPhase.STARTING) cur.copy(step = maxOf(cur.step, 2)) else cur

    /** The worker's request ended with no retry left. */
    fun onEnd(cur: NoWifiLive, success: Boolean, pairingRejected: Boolean, displaced: Boolean): NoWifiLive {
        if (!cur.busy) return cur
        return when {
            success -> cur.copy(phase = NoWifiPhase.OK, step = 3, displaced = displaced)
            pairingRejected -> cur.copy(phase = NoWifiPhase.REJECTED)
            else -> cur.copy(phase = NoWifiPhase.GAVE_UP)
        }
    }

    /** Dismiss on Home, or a new look at the page: an outcome is shown until then. */
    fun dismiss(cur: NoWifiLive): NoWifiLive = if (cur.busy) cur else NoWifiLive()
}

/** The live state of the current start without Wi-Fi, for this process. */
object NoWifiStart {
    private val _live = MutableStateFlow(NoWifiLive())
    val live: StateFlow<NoWifiLive> = _live.asStateFlow()

    fun onWorkerState(state: WorkerState, noWifi: Boolean, forceNormal: Boolean, attempt: Int) {
        val classic = moe.shizuku.manager.utils.EnvironmentUtils.isAdbWifiOverhauled()
        _live.update { NoWifiReducer.onWorkerState(it, state, noWifi, forceNormal, attempt, classic, System.currentTimeMillis()) }
    }

    fun onHotspot() = _live.update(NoWifiReducer::onHotspot)

    fun onEnd(success: Boolean, pairingRejected: Boolean, displaced: Boolean) =
        _live.update { NoWifiReducer.onEnd(it, success, pairingRejected, displaced) }

    /** Stop or Cancel: nothing is running any more. */
    fun reset() { _live.value = NoWifiLive() }

    fun dismiss() = _live.update(NoWifiReducer::dismiss)

    /** Debug seeds only: show a state without running anything. */
    fun seed(live: NoWifiLive) { _live.value = live }
}

/**
 * Turns Start without Wi-Fi on or off (upstream ab2f18ff `setNoWifiStart`). On, it also turns off
 * Wait for Wi-Fi and Disable wireless debugging, and turns on TCP mode where the classic port is the
 * only way ([classicPortFallback]: Android 17, a radio that drops Wi-Fi for a hotspot, or SELinux not
 * enforced). The saved start method is left alone: this is an option of Wireless debugging.
 */
fun setNoWifiStart(checked: Boolean, classicPortFallback: Boolean) {
    val editor = ShizukuSettings.getPreferences().edit()
        .putBoolean(ShizukuSettings.Keys.KEY_FORCE_WIRELESS_DEBUGGING, checked)
    if (checked) {
        editor.putBoolean(ShizukuSettings.Keys.KEY_WAIT_FOR_WIFI, false)
        editor.putBoolean(ShizukuSettings.Keys.KEY_AUTO_DISABLE_WIRELESS_DEBUGGING, false)
        if (classicPortFallback) editor.putBoolean(ShizukuSettings.Keys.KEY_TCP_MODE, true)
    }
    editor.apply()
}
