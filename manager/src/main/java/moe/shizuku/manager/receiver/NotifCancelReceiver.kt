package moe.shizuku.manager.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import moe.shizuku.manager.start.cancelStart

class NotifCancelReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        // The same cancel Home's X makes: the watchdog must not bring back a start somebody
        // just called off, and the progress it showed has to end with it.
        cancelStart(context, "cancelled from the notification")
    }
}
