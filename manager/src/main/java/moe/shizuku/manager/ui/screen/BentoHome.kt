package moe.shizuku.manager.ui.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import moe.shizuku.manager.R
import moe.shizuku.manager.ui.theme.LocalDesignColors

/*
 * The Bento design's home: the same state and the same actions as the list home, laid out as a
 * board of tiles. Every tile here stands for something the list home has too; nothing is shown
 * twice and nothing is left out.
 */

/** One tile of the board. A [wide] tile takes the whole row; the others go two to a row. */
internal class BentoTileSpec(
    val icon: ImageVector,
    val title: String,
    val body: String,
    val accent: Color,
    val soft: Color,
    val enabled: Boolean = true,
    val wide: Boolean = false,
    val trailing: String? = null,
    val onClick: () -> Unit
)

/** The big status tile: a coloured dot, what is happening in a heading, and the actions. */
@Composable
internal fun BentoStatusTile(
    running: Boolean,
    method: String,
    actions: @Composable () -> Unit
) {
    val colors = LocalDesignColors.current
    val state = if (running) colors.good else colors.bad
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .background(state, CircleShape)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    stringResource(if (running) R.string.home_bento_state_running else R.string.home_bento_state_stopped),
                    color = state,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
                Spacer(Modifier.weight(1f))
                BentoChip(method)
            }
            Spacer(Modifier.height(12.dp))
            Text(
                stringResource(
                    if (running) R.string.home_bento_running_title else R.string.home_bento_stopped_title
                ),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.ExtraBold
            )
            Spacer(Modifier.height(4.dp))
            Text(
                stringResource(
                    if (running) R.string.home_bento_running_body else R.string.home_bento_stopped_body
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(14.dp))
            actions()
        }
    }
}

/** A small monospace label, the way the board marks a technical value. */
@Composable
internal fun BentoChip(text: String) {
    Text(
        text,
        modifier = Modifier
            .background(LocalDesignColors.current.techBackground, RoundedCornerShape(8.dp))
            .padding(horizontal = 8.dp, vertical = 3.dp),
        fontFamily = FontFamily.Monospace,
        fontSize = 12.sp,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1
    )
}

/** A section heading on the board, with an optional line under it. */
@Composable
internal fun BentoHeading(title: String, summary: String? = null) {
    Column(modifier = Modifier.padding(start = 4.dp, top = 8.dp)) {
        Text(
            title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.ExtraBold
        )
        if (summary != null) {
            Text(
                summary,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/** Tiles two to a row, a wide tile alone on its row; the two in a row share one height. */
@Composable
internal fun BentoTileGrid(tiles: List<BentoTileSpec>) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        val rows = mutableListOf<List<BentoTileSpec>>()
        var pending: BentoTileSpec? = null
        for (tile in tiles) {
            if (tile.wide) {
                pending?.let { rows += listOf(it) }
                pending = null
                rows += listOf(tile)
            } else if (pending == null) {
                pending = tile
            } else {
                rows += listOf(pending, tile)
                pending = null
            }
        }
        pending?.let { rows += listOf(it) }

        for (row in rows) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                for (tile in row) {
                    BentoTile(tile, Modifier.weight(1f).fillMaxHeight())
                }
                // A lone half tile keeps its half, so it lines up with the pairs above it.
                if (row.size == 1 && !row[0].wide) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun BentoTile(tile: BentoTileSpec, modifier: Modifier) {
    Surface(
        onClick = tile.onClick,
        enabled = tile.enabled,
        modifier = modifier.alpha(if (tile.enabled) 1f else 0.5f),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .background(tile.soft, RoundedCornerShape(13.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(tile.icon, contentDescription = null, tint = tile.accent, modifier = Modifier.size(22.dp))
                }
                Spacer(Modifier.weight(1f))
                tile.trailing?.let {
                    Text(
                        it,
                        color = tile.accent,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        maxLines = 1
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            Text(
                tile.title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            Text(
                tile.body,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = if (tile.wide) 3 else 4,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/** "This device": the device rows as a label-and-value list on one tile. */
@Composable
internal fun BentoDeviceTile(rows: List<Pair<String, String>>) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                stringResource(R.string.home_bento_device),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold
            )
            for ((label, value) in rows) {
                Column {
                    Text(
                        label,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(value, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}
