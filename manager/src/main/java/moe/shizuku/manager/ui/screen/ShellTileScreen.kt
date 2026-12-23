package moe.shizuku.manager.ui.screen

import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.ui.Alignment
import moe.shizuku.manager.ui.component.ScrollToTopButton
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import moe.shizuku.manager.R
import moe.shizuku.manager.ShizukuSettings
import moe.shizuku.manager.shell.ShellBookmarks
import moe.shizuku.manager.shell.ShellTile
import moe.shizuku.manager.ui.component.ExpressiveSwitch
import moe.shizuku.manager.ui.component.ProtoAction
import moe.shizuku.manager.ui.component.ProtoBlock
import moe.shizuku.manager.ui.component.ProtoBtnKind
import moe.shizuku.manager.ui.component.ProtoButton
import moe.shizuku.manager.ui.component.ProtoEmpty
import moe.shizuku.manager.ui.component.ProtoFloatActions
import moe.shizuku.manager.ui.component.ProtoGroup
import moe.shizuku.manager.ui.component.ProtoGroupFoot
import moe.shizuku.manager.ui.component.ProtoIcons
import moe.shizuku.manager.ui.component.ProtoNote
import moe.shizuku.manager.ui.component.ProtoQsMock
import moe.shizuku.manager.ui.component.ProtoRow
import moe.shizuku.manager.ui.component.ProtoRowIcon
import moe.shizuku.manager.ui.component.ProtoValue
import moe.shizuku.manager.ui.component.QsMockTile
import moe.shizuku.manager.ui.component.TopAppBar
import moe.shizuku.manager.ui.component.protoFloatActionsInset
import moe.shizuku.manager.ui.theme.Design
import moe.shizuku.manager.ui.theme.LocalDesign
import moe.shizuku.manager.utils.ShizukuStateMachine

/**
 * What a tap on the Shell quick settings tile does.
 *
 * Upstream's tile (7608a953) opens the app on the Shell, and that stays the default. Ours can run
 * one saved bookmark instead, asking first and showing the output unless those are turned off.
 * The shade at the top is drawn from the live state, so it reads what the real tile reads now.
 */
@Composable
fun ShellTileScreen(
    bottomPadding: Dp,
    onBack: () -> Unit,
    onOpenShell: () -> Unit,
    onOpenQuickTiles: () -> Unit,
) {
    val context = LocalContext.current
    val design = LocalDesign.current

    var version by remember { mutableIntStateOf(0) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { version++ }
    var running by remember { mutableStateOf(ShizukuStateMachine.isRunning()) }
    DisposableEffect(Unit) {
        val listener: (ShizukuStateMachine.State) -> Unit = { running = it == ShizukuStateMachine.State.RUNNING }
        ShizukuStateMachine.addListener(listener)
        onDispose { ShizukuStateMachine.removeListener(listener) }
    }
    val run by ShellTile.run.collectAsState()

    val bookmarks = remember(version) { ShellBookmarks.load(context).sortedByDescending { it.addedAt } }
    var mode by remember(version) { mutableStateOf(ShellTile.mode(context)) }
    var bookmarkId by remember(version) { mutableStateOf(ShellTile.bookmarkId(context)) }
    var ask by remember(version) { mutableStateOf(ShellTile.ask(context)) }
    var output by remember(version) { mutableStateOf(ShellTile.showOutput(context)) }
    val secure = remember(version) { ShizukuSettings.getSecureQuickTiles() }

    val runMode = mode == ShellTile.Mode.RUN
    val target = if (runMode) bookmarks.firstOrNull { it.id == bookmarkId } else null
    val gone = runMode && target == null
    val none = bookmarks.isEmpty()

    fun toast(text: String) = Toast.makeText(context, text, Toast.LENGTH_SHORT).show()
    val saveFirst = stringResource(R.string.shell_tile_save_first)

    fun pickMode(m: ShellTile.Mode) {
        if (m == ShellTile.Mode.RUN && none) { toast(saveFirst); return }
        if (m == ShellTile.Mode.RUN && target == null) {
            // Run a bookmark with none picked: the newest one, so the tile never runs nothing.
            val first = bookmarks.first()
            ShellTile.setBookmark(context, first.id); bookmarkId = first.id
        } else ShellTile.setMode(context, m)
        mode = m
    }

    // A tap on the mock does what a tap on the real tile does.
    fun tapTile() {
        val b = target ?: return onOpenShell()
        if (!ShellTile.needsDialog(context, b)) {
            val app = context.applicationContext
            ShellTile.start(context, b) { done ->
                Toast.makeText(app, app.getString(R.string.shell_tile_toast, done.bookmark.name, done.exitCode), Toast.LENGTH_SHORT).show()
            }
            return
        }
        context.startActivity(Intent(context, ShellTileActivity::class.java))
    }

    // The tile as the shade shows it now.
    val tileLabel: String
    val tileSub: String
    val lit: Boolean
    val dim: Boolean
    when {
        target == null -> { tileLabel = stringResource(R.string.tab_shell); tileSub = stringResource(R.string.shell_tile_face_open); lit = false; dim = false }
        !running -> { tileLabel = target.name; tileSub = stringResource(R.string.shell_tile_face_stopped); lit = false; dim = true }
        run is ShellTile.Run.Running && run?.bookmark?.id == target.id -> { tileLabel = target.name; tileSub = stringResource(R.string.shell_tile_face_running); lit = true; dim = false }
        run is ShellTile.Run.Done && run?.bookmark?.id == target.id -> {
            val d = run as ShellTile.Run.Done
            tileLabel = target.name
            tileSub = stringResource(if (d.ok) R.string.shell_tile_face_done else R.string.shell_tile_face_failed, d.exitCode)
            lit = false; dim = false
        }
        else -> { tileLabel = target.name; tileSub = stringResource(R.string.shell_tile_face_ready); lit = false; dim = false }
    }

    Column(Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text(stringResource(R.string.shell_tile_title)) },
            windowInsets = watchTopAppBarInsets(),
            navigationIcon = { IconButton(onClick = onBack) { Icon(ProtoIcons.back, contentDescription = null) } }
        )
        // One UI and Expressive lift the two actions out of the list (`.ou-acts` / `.mx-fab`).
        val floatActs = design == Design.ONEUI || design == Design.EXPRESSIVE
        val listState = rememberLazyListState()
        Box(Modifier.fillMaxWidth().weight(1f)) {
            LazyColumn(
                Modifier.fillMaxSize(),
                state = listState,
                contentPadding = PaddingValues(
                    top = if (design == Design.APPLE) 8.dp else 4.dp,
                    bottom = bottomPadding + 16.dp + if (floatActs) protoFloatActionsInset(2) else 0.dp
                )
            ) {
                item("shade") {
                    ProtoQsMock(
                        tiles = listOf(
                            QsMockTile(ProtoIcons.wifi, stringResource(R.string.shell_tile_mock_wifi), stringResource(R.string.shell_tile_mock_connected), on = true),
                            QsMockTile(ProtoIcons.bt, stringResource(R.string.shell_tile_mock_bt), stringResource(R.string.shell_tile_mock_off)),
                            QsMockTile(ProtoIcons.terminal, tileLabel, tileSub, on = lit, target = true, dim = dim, onClick = ::tapTile),
                            QsMockTile(ProtoIcons.shield, stringResource(R.string.tab_hiding), stringResource(R.string.state_on), on = true),
                        ),
                        caption = stringResource(if (target != null && !running) R.string.shell_tile_mock_caption_stopped else R.string.shell_tile_mock_caption)
                    )
                }
                if (target != null && !running) item("stopped") {
                    ProtoBlock {
                        ProtoNote(
                            stringResource(R.string.shell_tile_stopped_note), title = stringResource(R.string.shell_tile_stopped_title),
                            icon = ProtoIcons.stop
                        )
                    }
                }
                if (gone && !none) item("gone") {
                    ProtoBlock {
                        ProtoNote(
                            stringResource(R.string.shell_tile_gone_plain), title = stringResource(R.string.shell_tile_gone_title),
                            icon = ProtoIcons.warn
                        )
                    }
                }
                item("mode") {
                    ProtoGroup(
                        title = stringResource(R.string.shell_tile_mode_title),
                        rows = listOf(
                            {
                                ProtoRow(
                                    label = stringResource(R.string.shell_tile_mode_open),
                                    plain = stringResource(R.string.shell_tile_mode_open_plain),
                                    lead = { PdRadio(!runMode) },
                                    onClick = { pickMode(ShellTile.Mode.OPEN) }
                                )
                            },
                            {
                                ProtoRow(
                                    label = stringResource(R.string.shell_tile_mode_run),
                                    plain = stringResource(if (none) R.string.shell_tile_mode_run_none else R.string.shell_tile_mode_run_plain),
                                    lead = { PdRadio(runMode) },
                                    onClick = { pickMode(ShellTile.Mode.RUN) },
                                    labelColor = if (none) androidx.compose.material3.MaterialTheme.colorScheme.onSurface.copy(alpha = .5f) else null
                                )
                            },
                        )
                    )
                }
                if (runMode) item("bookmarks") {
                    val picked = stringResource(R.string.shell_tile_picked, "%s")
                    ProtoGroup(
                        title = stringResource(R.string.shell_tile_bm_title),
                        plain = stringResource(R.string.shell_tile_bm_plain),
                        rows = if (none) listOf({ ProtoEmpty(stringResource(R.string.shell_tile_bm_empty)) })
                        else bookmarks.map { b ->
                            {
                                ProtoRow(
                                    label = b.name, plain = b.command,
                                    lead = { PdRadio(b.id == bookmarkId) },
                                    onClick = {
                                        ShellTile.setBookmark(context, b.id); bookmarkId = b.id; mode = ShellTile.Mode.RUN
                                        toast(picked.replace("%s", b.name))
                                    }
                                )
                            }
                        }
                    )
                }
                if (none) item("empty") {
                    ProtoBlock {
                        ProtoNote(
                            stringResource(R.string.shell_tile_empty_plain),
                            actions = {
                                ProtoButton(stringResource(R.string.shell_tile_open_shell_btn), onOpenShell, kind = ProtoBtnKind.TONAL, icon = ProtoIcons.terminal, small = true)
                            }
                        )
                    }
                }
                if (runMode) item("running") {
                    ProtoGroup(
                        title = stringResource(R.string.shell_tile_running_group),
                        rows = listOf(
                            {
                                ProtoRow(
                                    label = stringResource(R.string.shell_tile_ask), plain = stringResource(R.string.shell_tile_ask_plain),
                                    onClick = { ask = !ask; ShellTile.setAsk(context, ask) }
                                ) { ExpressiveSwitch(checked = ask, onCheckedChange = { ask = it; ShellTile.setAsk(context, it) }) }
                            },
                            {
                                ProtoRow(
                                    label = stringResource(R.string.shell_tile_output), plain = stringResource(R.string.shell_tile_output_plain),
                                    onClick = { output = !output; ShellTile.setShowOutput(context, output) }
                                ) { ExpressiveSwitch(checked = output, onCheckedChange = { output = it; ShellTile.setShowOutput(context, it) }) }
                            },
                            {
                                ProtoRow(
                                    label = stringResource(R.string.shell_tile_limit), plain = stringResource(R.string.shell_tile_limit_plain)
                                ) { ProtoValue(stringResource(R.string.shell_tile_limit_value, (ShellTile.TIME_LIMIT_MS / 1000).toInt())) }
                            },
                        )
                    )
                }
                item("reads") {
                    val rows: List<Triple<androidx.compose.ui.graphics.vector.ImageVector, String, Pair<Int, Int>>> = if (runMode) listOf(
                        Triple(ProtoIcons.terminal, "terminal", R.string.shell_tile_face_ready to R.string.shell_tile_reads_ready),
                        Triple(ProtoIcons.refresh, "refresh", R.string.shell_tile_face_running to R.string.shell_tile_reads_running),
                        Triple(ProtoIcons.check, "check", R.string.shell_tile_reads_done_label to R.string.shell_tile_reads_done),
                        Triple(ProtoIcons.warn, "warn", R.string.shell_tile_reads_failed_label to R.string.shell_tile_reads_failed),
                        Triple(ProtoIcons.stop, "stop", R.string.shell_tile_face_stopped to R.string.shell_tile_reads_stopped),
                        Triple(ProtoIcons.lock, "lock", R.string.shell_tile_reads_locked_label to if (secure) R.string.shell_tile_reads_locked_secure else R.string.shell_tile_reads_locked_open),
                    ) else listOf(
                        Triple(ProtoIcons.terminal, "terminal", R.string.shell_tile_face_open to R.string.shell_tile_reads_open),
                        Triple(ProtoIcons.lock, "lock", R.string.shell_tile_reads_locked_label to R.string.shell_tile_reads_open_locked),
                    )
                    ProtoGroup(
                        title = stringResource(R.string.shell_tile_reads_title),
                        rows = rows.map { (icon, name, text) ->
                            {
                                ProtoRow(
                                    label = stringResource(text.first),
                                    plain = stringResource(text.second),
                                    lead = { ProtoRowIcon(icon, name) }
                                )
                            }
                        }
                    )
                }
                if (!floatActs) item("actions") {
                    ProtoBlock {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ProtoButton(stringResource(R.string.shell_tile_manage), onOpenShell, Modifier.weight(1f), kind = ProtoBtnKind.TONAL, icon = ProtoIcons.terminal)
                            ProtoButton(stringResource(R.string.labs_quick_tiles), onOpenQuickTiles, Modifier.weight(1f), kind = ProtoBtnKind.TONAL, icon = ProtoIcons.tile)
                        }
                    }
                }
                item("foot") { ProtoGroupFoot(stringResource(R.string.shell_tile_foot)) }
            }
            if (floatActs) ProtoFloatActions(
                actions = listOf(
                    ProtoAction(stringResource(R.string.shell_tile_manage), ProtoIcons.terminal, ProtoBtnKind.TONAL) { onOpenShell() },
                    ProtoAction(stringResource(R.string.labs_quick_tiles), ProtoIcons.tile, ProtoBtnKind.TONAL) { onOpenQuickTiles() },
                ),
                bottomPadding = bottomPadding
            )
            ScrollToTopButton(listState, bottomPadding, Modifier.align(Alignment.BottomEnd), extraBottom = if (floatActs) protoFloatActionsInset(2) else 0.dp)
        }
    }
}
