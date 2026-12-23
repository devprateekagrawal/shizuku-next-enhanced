package moe.shizuku.manager.start

import moe.shizuku.manager.receiver.ShizukuReceiverStarter.WorkerState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

/** What the Start without Wi-Fi page and Home show for each report of the start worker. */
class NoWifiReducerTest {

    private fun on(
        cur: NoWifiLive,
        state: WorkerState,
        noWifi: Boolean = true,
        forceNormal: Boolean = false,
        attempt: Int = 1,
        classicPort: Boolean = false,
        now: Long = 1000L,
    ) = NoWifiReducer.onWorkerState(cur, state, noWifi, forceNormal, attempt, classicPort, now)

    @Test
    fun `a start that never tries without Wi-Fi is ignored`() {
        val idle = NoWifiLive()
        assertSame(idle, on(idle, WorkerState.CONNECTING, noWifi = false))
    }

    @Test
    fun `steps follow the worker and never go back within one try`() {
        var live = on(NoWifiLive(), WorkerState.FORCING_WIRELESS, now = 500L)
        assertEquals(NoWifiPhase.STARTING, live.phase)
        assertEquals(1, live.step)
        assertEquals(500L, live.since)
        live = NoWifiReducer.onHotspot(live)
        assertEquals(2, live.step)
        live = on(live, WorkerState.CONNECTING, now = 900L)
        assertEquals(3, live.step)
        live = on(live, WorkerState.FORCING_WIRELESS, now = 950L)
        assertEquals(3, live.step)
        // The log keeps its start.
        assertEquals(500L, live.since)
    }

    @Test
    fun `the classic port route has two steps`() {
        val live = on(NoWifiLive(), WorkerState.CONNECTING, classicPort = true)
        assertEquals(2, live.step)
    }

    @Test
    fun `a wait for the next try starts the steps again`() {
        var live = on(NoWifiLive(), WorkerState.CONNECTING)
        live = on(live, WorkerState.AWAITING_RETRY, attempt = 2)
        assertEquals(2, live.attempt)
        assertEquals(1, live.step)
    }

    @Test
    fun `attempts stay within the forced limit`() {
        val live = on(NoWifiLive(), WorkerState.CONNECTING, attempt = 9)
        assertEquals(StartRetryRule.FORCED_ATTEMPTS, live.attempt)
    }

    @Test
    fun `forced normal start after the last try waits for Wi-Fi`() {
        val live = on(on(NoWifiLive(), WorkerState.CONNECTING), WorkerState.AWAITING_WIFI, forceNormal = true)
        assertEquals(NoWifiPhase.FALLBACK, live.phase)
        assertTrue(live.busy)
    }

    @Test
    fun `stopped clears a busy start but keeps an outcome`() {
        val busy = on(NoWifiLive(), WorkerState.CONNECTING)
        assertEquals(NoWifiLive(), on(busy, WorkerState.STOPPED))
        val failed = NoWifiReducer.onEnd(busy, success = false, pairingRejected = false, displaced = false)
        assertSame(failed, on(failed, WorkerState.STOPPED))
    }

    @Test
    fun `the end of a start sets its outcome`() {
        val busy = on(NoWifiLive(), WorkerState.CONNECTING)
        val ok = NoWifiReducer.onEnd(busy, success = true, pairingRejected = false, displaced = true)
        assertEquals(NoWifiPhase.OK, ok.phase)
        assertTrue(ok.displaced)
        assertEquals(NoWifiPhase.REJECTED, NoWifiReducer.onEnd(busy, false, true, false).phase)
        assertEquals(NoWifiPhase.GAVE_UP, NoWifiReducer.onEnd(busy, false, false, false).phase)
        // Nothing in flight: an end report changes nothing.
        assertSame(ok, NoWifiReducer.onEnd(ok, false, false, false))
    }

    @Test
    fun `dismiss clears an outcome but never a start in flight`() {
        val busy = on(NoWifiLive(), WorkerState.CONNECTING)
        assertSame(busy, NoWifiReducer.dismiss(busy))
        val gaveUp = NoWifiReducer.onEnd(busy, false, false, false)
        assertFalse(NoWifiReducer.dismiss(gaveUp).busy)
        assertEquals(NoWifiPhase.IDLE, NoWifiReducer.dismiss(gaveUp).phase)
    }
}
