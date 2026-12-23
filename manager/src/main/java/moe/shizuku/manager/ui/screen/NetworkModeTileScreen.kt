package moe.shizuku.manager.ui.screen

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.runtime.LaunchedEffect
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import moe.shizuku.manager.R
import moe.shizuku.manager.ShizukuSettings
import moe.shizuku.manager.manage.NetworkModePrefs
import moe.shizuku.manager.manage.labelRes
import moe.shizuku.manager.ui.component.ProtoAction
import moe.shizuku.manager.ui.component.ProtoBlock
import moe.shizuku.manager.ui.component.ProtoFloatActions
import moe.shizuku.manager.ui.component.protoFloatActionsInset
import moe.shizuku.manager.ui.component.ProtoBtnKind
import moe.shizuku.manager.ui.component.ProtoButton
import moe.shizuku.manager.ui.component.ProtoGroup
import moe.shizuku.manager.ui.component.ProtoIcons
import moe.shizuku.manager.ui.component.ProtoNote
import moe.shizuku.manager.ui.component.ProtoQsMock
import moe.shizuku.manager.ui.component.ProtoRow
import moe.shizuku.manager.ui.component.ProtoRowIcon
import moe.shizuku.manager.ui.component.QsMockTile
import moe.shizuku.manager.ui.component.TopAppBar
import moe.shizuku.manager.ui.theme.Design
import moe.shizuku.manager.ui.theme.LocalDesign
import moe.shizuku.manager.utils.ShizukuStateMachine

/**
 * How the Network mode quick settings tile reads (prototype `nmtile`): a shade drawn from the live
 * state, then one row per face the tile can show. Reading only; the mock tile is not tappable, so
 * nothing on this screen can change the phone's network mode.
 */
@Composable
fun NetworkModeTileScreen(
    bottomPadding: Dp,
    onBack: () -> Unit,
    onOpenSettings: () -> Unit,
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
    var snap by remember { mutableStateOf<NmSnapshot?>(null) }
    LaunchedEffect(version, running) {
        snap = withContext(Dispatchers.IO) { runCatching { NmSnapshot.read(context) }.getOrNull() }
    }
    val ask = remember(version) { ShizukuSettings.getNetworkModeTileAsk() }

    // The tile's face, as NetworkModeTileService draws it.
    val s = snap
    val defaultLabel = stringResource(R.string.tab_network_mode)
    var label = defaultLabel
    var sub = defaultLabel
    var tag = "?"
    var lit = false
    var dim = false
    when {
        !running || (s != null && !s.ready) -> { label = stringResource(R.string.network_mode_tile_shizuku_off); dim = true }
        s == null -> Unit
        !s.hasSims -> { label = stringResource(R.string.network_mode_tile_no_sim); dim = true }
        s.mode == null -> { label = stringResource(R.string.network_mode_tile_set); sub = nmTileSub(context, NetworkModePrefs.target()) }
        else -> {
            label = stringResource(s.mode!!.labelRes()); sub = nmTileSub(context, s.target)
            tag = s.mode!!.iconText; lit = true
        }
    }

    // One UI and Expressive float the settings button over the list (prototype); Bento and Apple keep it at the end.
    val floatActs = design == Design.ONEUI || design == Design.EXPRESSIVE
    val settingsLabel = stringResource(R.string.network_mode_settings)

    Column(Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text(stringResource(R.string.network_mode_tile_title)) },
            windowInsets = watchTopAppBarInsets(),
            navigationIcon = { IconButton(onClick = onBack) { Icon(ProtoIcons.back, contentDescription = null) } }
        )
        val listState = rememberLazyListState()
        Box(Modifier.fillMaxWidth().weight(1f)) {
        LazyColumn(
            Modifier.fillMaxSize(),
            state = listState,
            contentPadding = PaddingValues(
                top = if (design == Design.APPLE) 8.dp else 4.dp,
                bottom = bottomPadding + 16.dp + if (floatActs) protoFloatActionsInset(1) else 0.dp
            )
        ) {
            item("note") {
                ProtoBlock {
                    ProtoNote(stringResource(if (ask) R.string.network_mode_tile_note_ask else R.string.network_mode_tile_note_next))
                }
            }
            item("shade") {
                ProtoQsMock(
                    tiles = listOf(
                        QsMockTile(ProtoIcons.wifi, stringResource(R.string.shell_tile_mock_wifi), stringResource(R.string.shell_tile_mock_connected), on = true),
                        QsMockTile(ProtoIcons.bt, stringResource(R.string.shell_tile_mock_bt), stringResource(R.string.shell_tile_mock_off)),
                        QsMockTile(ProtoIcons.netmode, label, sub, on = lit, target = true, dim = dim, tag = tag),
                        QsMockTile(ProtoIcons.dns, stringResource(R.string.network_mode_tile_mock_dns), stringResource(R.string.network_mode_tile_mock_dns_sub), on = true),
                    ),
                    caption = stringResource(R.string.network_mode_tile_caption)
                )
            }
            item("reads") {
                val rows: List<Pair<String, Triple<androidx.compose.ui.graphics.vector.ImageVector, String, Int>>> = listOf(
                    "netmode" to Triple(ProtoIcons.netmode, stringResource(moe.shizuku.manager.manage.NetworkMode.PREFERRED_5G.labelRes()), R.string.network_mode_reads_mode),
                    "restart" to Triple(ProtoIcons.restart, stringResource(R.string.network_mode_tile_switching), R.string.network_mode_reads_switching),
                    "warn" to Triple(ProtoIcons.warn, stringResource(R.string.network_mode_tile_set), R.string.network_mode_reads_set),
                    "x" to Triple(ProtoIcons.x, stringResource(R.string.network_mode_tile_no_sim), R.string.network_mode_reads_nosim),
                    "stop" to Triple(ProtoIcons.stop, stringResource(R.string.network_mode_tile_shizuku_off), R.string.network_mode_reads_off),
                    "lock" to Triple(ProtoIcons.lock, stringResource(R.string.network_mode_reads_locked_label), R.string.network_mode_reads_locked),
                )
                ProtoGroup(
                    title = stringResource(R.string.network_mode_reads_title),
                    rows = rows.map { (key, t) ->
                        {
                            ProtoRow(
                                label = t.second,
                                plain = stringResource(t.third),
                                lead = { ProtoRowIcon(t.first, key) },
                            )
                        }
                    }
                )
            }
            if (!floatActs) item("settings") {
                ProtoBlock {
                    ProtoButton(
                        label = settingsLabel,
                        onClick = onOpenSettings,
                        modifier = Modifier.fillMaxWidth(),
                        kind = ProtoBtnKind.TONAL,
                        icon = ProtoIcons.settings
                    )
                }
            }
        }
        if (floatActs) ProtoFloatActions(
            actions = listOf(ProtoAction(settingsLabel, ProtoIcons.settings, ProtoBtnKind.TONAL) { onOpenSettings() }),
            bottomPadding = bottomPadding
        )
        ScrollToTopButton(listState, bottomPadding, Modifier.align(Alignment.BottomEnd), extraBottom = if (floatActs) protoFloatActionsInset(1) else 0.dp)
        }
    }
}
