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
import androidx.compose.ui.graphics.Brush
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
    val filled: Boolean = false,
    val onClick: () -> Unit
)

/** The big status tile: a coloured dot, what is happening in a heading, and the actions. */
@Composable
internal fun BentoStatusTile(
    running: Boolean,
    method: String,
    actions: @Composable () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val content = if (running) Color.White else scheme.onSurface
    val secondary = if (running) Color.White.copy(alpha = 0.9f) else scheme.onSurfaceVariant
    val dot = if (running) Color(0xFFB9FFD9) else scheme.outline
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = scheme.surfaceContainer,
        contentColor = content
    ) {
        Column(
            modifier = Modifier
                .then(
                    if (running) {
                        Modifier.background(
                            Brush.linearGradient(listOf(Color(0xFF16A36F), Color(0xFF0E7F57)))
                        )
                    } else {
                        Modifier
                    }
                )
                .padding(18.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .background(dot, CircleShape)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    stringResource(if (running) R.string.home_bento_state_running else R.string.home_bento_state_stopped)
                        .uppercase(),
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    letterSpacing = 0.6.sp
                )
                Spacer(Modifier.weight(1f))
                BentoChip(method, onColor = running)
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
                color = secondary
            )
            Spacer(Modifier.height(14.dp))
            actions()
        }
    }
}

/** A small monospace label, the way the board marks a technical value. */
@Composable
internal fun BentoChip(text: String, onColor: Boolean = false) {
    Text(
        text,
        modifier = Modifier
            .background(
                if (onColor) Color.White.copy(alpha = 0.18f) else LocalDesignColors.current.techBackground,
                RoundedCornerShape(8.dp)
            )
            .padding(horizontal = 8.dp, vertical = 3.dp),
        fontFamily = FontFamily.Monospace,
        fontSize = 12.sp,
        color = if (onColor) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1
    )
}

/** A section heading on the board, with an optional line under it. */
@Composable
internal fun BentoHeading(title: String, summary: String? = null) {
    Column(modifier = Modifier.padding(start = 4.dp, top = 8.dp)) {
        Text(
            title,
            fontSize = 17.sp,
            lineHeight = 22.sp,
            fontWeight = FontWeight.ExtraBold
        )
        if (summary != null) {
            Text(
                summary,
                fontSize = 13.sp,
                lineHeight = 18.sp,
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
        color = if (tile.filled) tile.accent else MaterialTheme.colorScheme.surfaceContainer,
        contentColor = if (tile.filled) Color.White else MaterialTheme.colorScheme.onSurface
    ) {
        val accent = if (tile.filled) Color.White else tile.accent
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .background(
                            if (tile.filled) Color.White.copy(alpha = 0.18f) else tile.soft,
                            RoundedCornerShape(13.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(tile.icon, contentDescription = null, tint = accent, modifier = Modifier.size(22.dp))
                }
                Spacer(Modifier.weight(1f))
                tile.trailing?.let {
                    Text(
                        it,
                        color = accent,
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
                color = if (tile.filled) Color.White.copy(alpha = 0.82f) else MaterialTheme.colorScheme.onSurfaceVariant,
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
