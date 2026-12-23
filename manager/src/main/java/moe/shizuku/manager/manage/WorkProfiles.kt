package moe.shizuku.manager.manage

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import android.os.Build
import android.os.UserHandle
import android.os.UserManager
import moe.shizuku.manager.BuildConfig
import moe.shizuku.manager.utils.ShizukuStateMachine
import moe.shizuku.manager.utils.ShizukuSystemApis
import moe.shizuku.manager.utils.UserHandleCompat

/**
 * The other Android users on this phone (a work profile, a cloned-apps space) as the lists see
 * them: which users there are, whether one is paused, and whether a row is a work copy.
 *
 * Only readable while Shizuku runs: without it Android shows this app its own user only.
 */
object WorkProfiles {

    /**
     * Debug builds only: pretend a work profile exists, so its states can be captured on a phone
     * that has none. Set from `--es wp on|paused` by [moe.shizuku.manager.ui.DebugNav].
     */
    data class Seed(
        val paused: Boolean = false,
        /** `--es wpprof work|personal`: open the lists with this Profile filter. */
        val profile: String? = null,
        /** `--es wpauto busy|fail|old|result`: an Autostart state to show. */
        val autostart: String? = null,
        /** `--ez wpfdfail true`: show the force dark write-failed message. */
        val forceDarkFail: Boolean = false,
        /** `--ez wpuninstall true`: open the work detail's uninstall confirm. */
        val uninstall: Boolean = false,
    )

    /** The seed's work user: user 10, the id Android gives the first work profile. */
    const val SEED_USER = 10

    @Volatile
    var seed: Seed? = null
        set(value) {
            field = if (BuildConfig.DEBUG) value else null
        }

    fun isWork(userId: Int): Boolean = userId != UserHandleCompat.myUserId()

    fun isWork(pi: PackageInfo): Boolean = isWork(userOf(pi))

    fun userOf(pi: PackageInfo): Int = FirewallKey.userIdOf(pi.firewallKey())

    /** The users other than this app's own, or empty when there are none or Shizuku is not running. */
    fun otherUsers(): List<Int> {
        if (!ShizukuStateMachine.isRunning()) return emptyList()
        if (seed != null) return listOf(SEED_USER)
        val me = UserHandleCompat.myUserId()
        return runCatching { ShizukuSystemApis.getUsers().map { it.id }.filter { it != me } }
            .getOrDefault(emptyList())
    }

    /**
     * Whether [userId]'s apps are paused ("Work apps" off in quick settings). Android keeps a
     * paused profile's apps installed but stops them and refuses to start them.
     */
    fun isPaused(context: Context, userId: Int): Boolean {
        seed?.let { return it.paused }
        if (!isWork(userId)) return false
        return runCatching {
            val um = context.getSystemService(UserManager::class.java) ?: return false
            val handle = UserHandle.getUserHandleForUid(userId * UserHandleCompat.PER_USER_RANGE)
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.N && um.isQuietModeEnabled(handle)
        }.getOrDefault(false)
    }

    /** True when any other user's apps are paused. */
    fun anyPaused(context: Context): Boolean = otherUsers().any { isPaused(context, it) }

    /**
     * Debug seed: adds a work copy of the first few user apps to a list read from the shell, so
     * every list shows work rows. The copies carry a uid in [SEED_USER]; writes to them fail on a
     * phone without that user, which is fine for captures.
     */
    internal fun withSeed(list: List<PackageInfo>, removed: Boolean = true): List<PackageInfo> {
        if (seed == null || list.isEmpty()) return list
        val picks = list.filter {
            val ai = it.applicationInfo ?: return@filter false
            (ai.flags and ApplicationInfo.FLAG_SYSTEM) == 0 && !isWork(UserHandleCompat.getUserId(ai.uid))
        }.take(3)
        val copies = picks.map { src ->
            PackageInfo().apply {
                packageName = src.packageName
                versionName = src.versionName
                @Suppress("DEPRECATION")
                versionCode = src.versionCode
                firstInstallTime = src.firstInstallTime
                lastUpdateTime = src.lastUpdateTime
                activities = src.activities
                requestedPermissions = src.requestedPermissions
                requestedPermissionsFlags = src.requestedPermissionsFlags
                applicationInfo = ApplicationInfo(src.applicationInfo).apply {
                    uid = SEED_USER * UserHandleCompat.PER_USER_RANGE + UserHandleCompat.getAppId(uid)
                }
            }
        }
        // One more app shown as removed from the work profile only (App ops "Restore").
        val removedRow = if (!removed) null else list.firstOrNull { it.applicationInfo != null && it !in picks && (it.applicationInfo!!.flags and ApplicationInfo.FLAG_SYSTEM) == 0 }
            ?.let { src -> RemovedPackageInfo(SEED_USER).apply { packageName = src.packageName; versionName = src.versionName } }
        return list + copies + listOfNotNull(removedRow)
    }

    /** Debug seed: the seeded work copies count as launchable when their personal copy is. */
    internal fun seedLaunchable(launchable: Set<String>): Set<String> {
        if (seed == null) return launchable
        return launchable + launchable.filter { ':' !in it }.map { FirewallKey.of(SEED_USER, it) }
    }
}
