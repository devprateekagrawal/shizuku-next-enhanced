package moe.shizuku.manager.authorization

import android.content.Context
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import moe.shizuku.manager.manage.firewallKey

/**
 * The Apps list as it was last read from the server, kept for while the server is stopped.
 *
 * Which apps are Shizuku clients, and which of them are allowed, is only known to the server. With
 * it stopped the Apps tab would be empty, so the last answer is kept here and shown with the
 * switches greyed out ("Your lists and settings are kept"). Nothing here is ever written back.
 */
object AppsSnapshot {

    private const val PREFS = "apps_snapshot"
    private const val KEY = "apps"

    /** Saves the list the server just gave: every client app, and whether each is allowed. */
    fun save(context: Context, apps: List<PackageInfo>, allowed: Set<String>) {
        val rows = apps.mapNotNull { pi ->
            val uid = pi.applicationInfo?.uid ?: return@mapNotNull null
            // [allowed] is keyed by user too ("10:pkg" for a work copy); a restore reads this
            // app's own user only, where the key is the bare package name.
            "${pi.packageName}|$uid|${if (pi.firewallKey() in allowed) 1 else 0}"
        }.toSet()
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putStringSet(KEY, rows).apply()
    }

    /** The saved apps that are still installed, and the names of the ones that were allowed. */
    fun load(context: Context): Pair<List<PackageInfo>, Set<String>> {
        val rows = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getStringSet(KEY, emptySet()).orEmpty()
        val pm = context.packageManager
        val apps = mutableListOf<PackageInfo>()
        val allowed = mutableSetOf<String>()
        for (row in rows) {
            val parts = row.split('|')
            if (parts.size != 3) continue
            val pi = runCatching { pm.getPackageInfo(parts[0], PackageManager.GET_META_DATA) }.getOrNull() ?: continue
            apps += pi
            if (parts[2] == "1") allowed += pi.packageName
        }
        return apps to allowed
    }
}
