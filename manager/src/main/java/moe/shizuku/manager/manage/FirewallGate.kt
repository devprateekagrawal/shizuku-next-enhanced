package moe.shizuku.manager.manage

import android.content.Context

/**
 * The whole firewall list as one switch, the same rule [AutoStartGate] keeps for autostart: on puts
 * every kept app's block back, off lets each one onto the network again and keeps the list for when
 * it goes back on.
 *
 * Moved out of the firewall screen so the switch on Home works the same list the same way. Off only
 * reads as off once every app was actually let back on (issue #101); one the platform would not let
 * go of leaves the gate on, and the caller is told.
 */
object FirewallGate {

    /** The key the gate's own record is kept under, which is the feature's name. */
    private const val KEY = "FIREWALL"

    fun isOn(): Boolean = BlockedGates.isEnabled(KEY)

    /**
     * Arms or disarms the list, answering whether it ended up in the state that was asked for.
     *
     * Called off the main thread: every app on the list is one shell call.
     */
    fun setOn(context: Context, on: Boolean): Boolean {
        if (on) {
            BlockedGates.kept(KEY).forEach { app ->
                PackageTools.setNetworkBlocked(context, app, true)
            }
            BlockedGates.setEnabled(KEY, true)
            return true
        }

        val current = PackageTools.readFirewallBlockedInstalled(context)
        val stayed = current.filterNot { app -> PackageTools.setNetworkBlocked(context, app, false) }
        return if (stayed.isEmpty()) {
            BlockedGates.setKept(KEY, current)
            BlockedGates.setEnabled(KEY, false)
            true
        } else {
            BlockedGates.setEnabled(KEY, true)
            false
        }
    }
}
