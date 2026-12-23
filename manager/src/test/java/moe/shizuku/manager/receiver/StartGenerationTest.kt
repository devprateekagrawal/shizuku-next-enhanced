package moe.shizuku.manager.receiver

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * A start request is matched by its generation, so the late result of a superseded request
 * (a port search or a starter that finished after a newer start) is never taken as current.
 */
class StartGenerationTest {

    @Test
    fun `a new request supersedes the previous one`() {
        val first = ShizukuReceiverStarter.beginRequest()
        assertTrue(ShizukuReceiverStarter.isCurrentRequest(first))
        val second = ShizukuReceiverStarter.beginRequest()
        assertTrue(second > first)
        assertFalse(ShizukuReceiverStarter.isCurrentRequest(first))
        assertTrue(ShizukuReceiverStarter.isCurrentRequest(second))
    }

    @Test
    fun `a late starter report for an old request is ignored`() {
        val old = ShizukuReceiverStarter.beginRequest()
        val current = ShizukuReceiverStarter.beginRequest()
        // Neither call may throw or make the old request current again.
        ShizukuReceiverStarter.onAdbStarterSent(old)
        ShizukuReceiverStarter.onAdbServerPid(old, 4242)
        assertFalse(ShizukuReceiverStarter.isCurrentRequest(old))
        assertTrue(ShizukuReceiverStarter.isCurrentRequest(current))
    }
}
