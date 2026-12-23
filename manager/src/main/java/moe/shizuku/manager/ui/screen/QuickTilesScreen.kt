package moe.shizuku.manager.ui.screen

import moe.shizuku.manager.service.ShellTileService
import moe.shizuku.manager.shell.ShellTile
import moe.shizuku.manager.ui.component.ProtoIconButton

import moe.shizuku.manager.ui.component.ProtoIcons
import moe.shizuku.manager.ui.theme.LocalDesign
import moe.shizuku.manager.ui.theme.LocalWatch
import moe.shizuku.manager.ui.theme.Design
import moe.shizuku.manager.ui.component.ExpressiveSwitch
import moe.shizuku.manager.ui.component.ProtoBlock
import moe.shizuku.manager.ui.component.ProtoGroup
import moe.shizuku.manager.ui.component.ProtoNote
import moe.shizuku.manager.ui.component.ProtoRow
import moe.shizuku.manager.ui.component.ProtoRowIcon
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import moe.shizuku.manager.ui.component.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import moe.shizuku.manager.R
import moe.shizuku.manager.service.QuickTiles
import moe.shizuku.manager.ui.component.CenteredMessage
import moe.shizuku.manager.ui.component.ScrollToTopButton
import moe.shizuku.manager.ui.component.SegmentedCard
import moe.shizuku.manager.ui.component.SegmentedListItem

/**
 * Which of the app's quick settings tiles the system's tile picker offers.
 *
 * The panel has always listed every tile this app declares. That is right for a phone where the
 * shade is a shortcut to the same switches the app already has, and too much for one where the
 * picker is a wall of rows a user never asked for. Each row is one tile service, on by default,
 * and switching it off disables the component the system lists.
 *
 * A tile that is already in the shade leaves with the component: the panel has nothing left to
 * bind. Turning it back on makes it available in the picker again, but adding it back to the shade
 * is the panel's own edit, which is where the user put it in the first place.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickTilesScreen(
    bottomPadding: Dp,
    onBack: () -> Unit,
    onOpenShellTile: (() -> Unit)? = null,
    onOpenNetworkModeTile: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    var tiles by remember { mutableStateOf<List<QuickTiles.Tile>?>(null) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        tiles = withContext(Dispatchers.IO) { QuickTiles.all(context) }
    }

    // The Shell tile has settings of its own: what a tap does, which the row says in plain words.
    val shellTileClass = ShellTileService::class.java.name
    val shellTarget = remember { ShellTile.target(context) }
    val shellPlain = shellTarget?.let { stringResource(R.string.shell_tile_qs_runs, it.name) }
        ?: stringResource(R.string.shell_tile_qs_opens)
    val settingsLabel = stringResource(R.string.shell_tile_title)
    // The Network mode tile has its own explainer too: what a tap does (next mode, or ask first).
    val nmTileClass = moe.shizuku.manager.service.NetworkModeTileService::class.java.name
    val nmPlain = stringResource(
        if (moe.shizuku.manager.ShizukuSettings.getNetworkModeTileAsk()) R.string.network_mode_tap_ask
        else R.string.network_mode_tap_next
    )
    val nmLabel = stringResource(R.string.network_mode_tile_title)

    // The Private DNS profile tile shares its name with the Private DNS hiding-signal tile: a second line tells them apart.
    val pdnsTileClass = moe.shizuku.manager.service.PrivateDnsTileService::class.java.name
    val pdnsPlain = stringResource(R.string.labs_private_dns_plain)

    /** The settings a tile row opens (if any), with its plain line and gear label; null for a plain switch row. */
    fun extra(tile: QuickTiles.Tile): Triple<(() -> Unit)?, String, String>? = when (tile.component.className) {
        shellTileClass -> onOpenShellTile?.let { Triple(it, shellPlain, settingsLabel) }
        nmTileClass -> onOpenNetworkModeTile?.let { Triple(it, nmPlain, nmLabel) }
        pdnsTileClass -> Triple(null, pdnsPlain, "")
        else -> null
    }

    /** Moves the row with the tap, then writes the component state that is the real record. */
    fun setEnabled(tile: QuickTiles.Tile, enabled: Boolean) {
        tiles = tiles?.map {
            if (it.component == tile.component) it.copy(enabled = enabled) else it
        }
        scope.launch {
            withContext(Dispatchers.IO) { QuickTiles.setEnabled(context, tile, enabled) }
        }
    }

    if (LocalDesign.current == Design.ONEUI && !LocalWatch.current) {
        Column(modifier = Modifier.fillMaxSize()) {
            TopAppBar(
                title = { Text(stringResource(R.string.labs_quick_tiles)) },
                windowInsets = watchTopAppBarInsets(),
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(ProtoIcons.back, contentDescription = null) }
                }
            )
            val list = tiles
            if (list == null) {
                CenteredMessage { LoadingIndicator() }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = bottomPadding)
                ) {
                    item("note") { ProtoBlock { ProtoNote(stringResource(R.string.proto_qstiles_note)) } }
                    item("tiles") {
                        ProtoGroup(rows = list.map { tile ->
                            {
                                val x = extra(tile)
                                ProtoRow(
                                    label = tile.label,
                                    plain = x?.second,
                                    lead = { ProtoRowIcon(ProtoIcons.tile, "tile") },
                                    onClick = x?.first ?: ({ setEnabled(tile, !tile.enabled) })
                                ) {
                                    x?.first?.let { open -> ProtoIconButton(ProtoIcons.settings, x.third, open) }
                                    ExpressiveSwitch(checked = tile.enabled, onCheckedChange = { setEnabled(tile, it) })
                                }
                            }
                        })
                    }
                }
            }
        }
        return
    }

    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text(stringResource(R.string.labs_quick_tiles)) },
            windowInsets = watchTopAppBarInsets(),
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(ProtoIcons.back, contentDescription = null)
                }
            }
        )

        val list = tiles
        if (list == null) {
            CenteredMessage { LoadingIndicator() }
        } else {
            Box(modifier = Modifier.fillMaxSize()) {
                val listState = rememberLazyListState()
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        top = 8.dp,
                        end = 16.dp,
                        bottom = bottomPadding
                    ),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item {
                        Text(
                            text = stringResource(R.string.quick_tiles_summary),
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    items(list, key = { it.component.flattenToString() }) { tile ->
                        SegmentedCard {
                            SegmentedListItem(
                                centerSlots = true,
                                leadingContent = {
                                    if (tile.iconRes != 0) {
                                        Icon(
                                            painterResource(tile.iconRes),
                                            contentDescription = null,
                                            modifier = Modifier.size(40.dp)
                                        )
                                    }
                                },
                                headlineContent = { Text(tile.label) },
                                supportingContent = extra(tile)?.let { x -> { Text(x.second) } },
                                onClick = extra(tile)?.first,
                                switchState = tile.enabled,
                                onSwitchChange = { setEnabled(tile, it) }
                            )
                        }
                    }
                }

                ScrollToTopButton(
                    listState = listState,
                    bottomPadding = bottomPadding,
                    modifier = Modifier.align(Alignment.BottomEnd)
                )
            }
        }
    }
}
