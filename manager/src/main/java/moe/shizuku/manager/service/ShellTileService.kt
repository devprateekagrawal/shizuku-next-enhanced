package moe.shizuku.manager.service

import android.app.KeyguardManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.drawable.Icon
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import android.widget.Toast
import moe.shizuku.manager.AppConstants
import moe.shizuku.manager.MainActivity
import moe.shizuku.manager.R
import moe.shizuku.manager.ShizukuSettings
import moe.shizuku.manager.shell.ShellTile
import moe.shizuku.manager.ui.screen.ShellTileActivity

/**
 * The Shell in the shade.
 *
 * Upstream (Shizuku-Next 7608a953): a tap opens the app on the Shell. A click may not start an
 * activity directly on current releases, so the launch goes through [startActivityAndCollapse]
 * with a pending intent, and the extra tells the app which screen to open.
 *
 * Ours adds "Run a bookmark": the label is the bookmark's name and a tap runs it, asking first
 * unless that is turned off. The confirm, the running command and its output are our themed
 * dialogs in [ShellTileActivity]; with the output off and nothing to ask, the command runs from
 * here and a toast says how it ended.
 */
class ShellTileService : TileService() {

    override fun onStartListening() {
        super.onStartListening()
        draw()
    }

    override fun onTileAdded() {
        super.onTileAdded()
        draw()
    }

    override fun onStopListening() {
        // A result is shown until the shade closes after it has been seen.
        if (ShellTile.run.value is ShellTile.Run.Done) {
            if (ShellTile.resultSeen) ShellTile.clearResult(this) else ShellTile.resultSeen = true
        }
        super.onStopListening()
    }

    override fun onClick() {
        super.onClick()
        val bookmark = ShellTile.target(this)
        if (bookmark == null) {
            openShell()
            return
        }
        // Secure quick tiles on: the phone is unlocked first, then the command runs.
        if (ShizukuSettings.getSecureQuickTiles() && keyguardLocked()) {
            unlockAndRun { runBookmark() }
            return
        }
        runBookmark()
    }

    private fun runBookmark() {
        val bookmark = ShellTile.target(this) ?: return openShell()
        val needsDialog = ShellTile.needsDialog(this, bookmark)
        if (!needsDialog) {
            val app = applicationContext
            ShellTile.start(this, bookmark) { done ->
                Toast.makeText(app, app.getString(R.string.shell_tile_toast, done.bookmark.name, done.exitCode), Toast.LENGTH_SHORT).show()
            }
            return
        }
        launch(Intent(this, ShellTileActivity::class.java))
    }

    private fun draw() {
        val tile = qsTile ?: return
        val bookmark = ShellTile.target(this)
        val label: String
        val subtitle: String
        val state: Int
        val icon: Int
        val run = ShellTile.run.value?.takeIf { bookmark != null && it.bookmark.id == bookmark.id }
        when {
            bookmark == null -> {
                label = getString(R.string.tab_shell); subtitle = getString(R.string.shell_tile_face_open)
                state = Tile.STATE_INACTIVE; icon = R.drawable.ic_tile_shell
            }
            ShizukuSettings.getSecureQuickTiles() && keyguardLocked() -> {
                label = bookmark.name; subtitle = getString(R.string.shell_tile_face_locked)
                state = Tile.STATE_INACTIVE; icon = R.drawable.ic_tile_shell
            }
            run is ShellTile.Run.Running -> {
                label = bookmark.name; subtitle = getString(R.string.shell_tile_face_running)
                state = Tile.STATE_ACTIVE; icon = R.drawable.ic_tile_shell
            }
            run is ShellTile.Run.Done -> {
                label = bookmark.name
                subtitle = getString(if (run.ok) R.string.shell_tile_face_done else R.string.shell_tile_face_failed, run.exitCode)
                state = Tile.STATE_INACTIVE; icon = R.drawable.ic_tile_shell
            }
            // Not STATE_UNAVAILABLE: the system drops taps on an unavailable tile, and a tap here
            // offers to start Shizuku.
            !ShellTile.shizukuUp() -> {
                label = bookmark.name; subtitle = getString(R.string.shell_tile_face_stopped)
                state = Tile.STATE_INACTIVE; icon = R.drawable.ic_tile_shell
            }
            else -> {
                label = bookmark.name; subtitle = getString(R.string.shell_tile_face_ready)
                state = Tile.STATE_INACTIVE; icon = R.drawable.ic_tile_shell
            }
        }
        tile.state = state
        tile.label = label
        tile.icon = Icon.createWithResource(this, icon)
        tile.contentDescription = getString(R.string.tab_shell)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) tile.subtitle = subtitle
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) tile.stateDescription = subtitle
        tile.updateTile()
    }

    private fun keyguardLocked(): Boolean =
        (getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager)?.isKeyguardLocked == true

    private fun openShell() {
        launch(
            Intent(this, MainActivity::class.java)
                .putExtra(AppConstants.EXTRA_OPEN_SHELL, true)
        )
    }

    private fun launch(intent: Intent) {
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startActivityAndCollapse(
                PendingIntent.getActivity(
                    this,
                    intent.component?.className.hashCode(),
                    intent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
            )
        } else {
            @Suppress("DEPRECATION")
            startActivityAndCollapse(intent)
        }
    }
}
