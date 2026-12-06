package moe.shizuku.manager.ui.screen

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import moe.shizuku.manager.R
import moe.shizuku.manager.ui.component.ExpressiveSwitch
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
    /** The real name behind the tile, in the small monospace chip under its sentence. */
    val tech: String? = null,
    /** A quick on/off for the whole feature, drawn in the tile's corner; null for no switch. */
    val toggle: Boolean? = null,
    val toggleEnabled: Boolean = true,
    val onToggle: (Boolean) -> Unit = {},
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
        fontSize = 11.sp,
        lineHeight = 15.sp,
        color = if (onColor) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
        // A long name wraps rather than being cut: the chip is there to be read.
        maxLines = 3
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
                if (tile.toggle != null) {
                    ExpressiveSwitch(
                        checked = tile.toggle,
                        onCheckedChange = tile.onToggle,
                        enabled = tile.toggleEnabled
                    )
                }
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
            tile.tech?.let {
                Spacer(Modifier.height(8.dp))
                BentoChip(it, onColor = tile.filled)
            }
        }
    }
}

/** m:ss, the way the countdown reads in the ring and in the notification. */
private fun countdown(millis: Long): String {
    val s = (millis.coerceAtLeast(0L) + 999L) / 1000L
    return "${s / 60}:${(s % 60).toString().padStart(2, '0')}"
}

/**
 * The Hiding tile: the feature's indigo, and a ring that empties as a recovery grace runs out. Idle
 * it says what it is watching; while a grace holds the settings off for an app that has left the
 * screen it counts down, with the notification's two ways to cut it short.
 */
@Composable
internal fun BentoHidingTile(
    on: Boolean,
    graceApp: String?,
    remainingMillis: Long,
    totalMillis: Long,
    accent: Color,
    onOpen: () -> Unit,
    onStartNow: () -> Unit,
    onExtend: () -> Unit
) {
    val live = graceApp != null && remainingMillis > 0L
    val progress = if (live && totalMillis > 0L) {
        (remainingMillis.toFloat() / totalMillis).coerceIn(0f, 1f)
    } else {
        0f
    }
    val soft = Color.White.copy(alpha = 0.82f)
    Surface(
        onClick = onOpen,
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = accent,
        contentColor = Color.White
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .background(Color.White.copy(alpha = 0.18f), RoundedCornerShape(13.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.VisibilityOff, contentDescription = null, modifier = Modifier.size(22.dp))
                }
                Spacer(Modifier.width(10.dp))
                Text(
                    stringResource(R.string.home_bento_hiding),
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.weight(1f))
                Text(
                    stringResource(if (on) R.string.home_bento_on_open else R.string.home_bento_off_open),
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp
                )
            }
            Spacer(Modifier.height(14.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(modifier = Modifier.size(96.dp), contentAlignment = Alignment.Center) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val width = 8.dp.toPx()
                        val inset = width / 2
                        val arcSize = androidx.compose.ui.geometry.Size(size.width - width, size.height - width)
                        val topLeft = androidx.compose.ui.geometry.Offset(inset, inset)
                        drawArc(
                            color = Color.White.copy(alpha = 0.2f),
                            startAngle = 0f,
                            sweepAngle = 360f,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width)
                        )
                        if (progress > 0f) {
                            drawArc(
                                color = Color.White,
                                startAngle = -90f,
                                sweepAngle = 360f * progress,
                                useCenter = false,
                                topLeft = topLeft,
                                size = arcSize,
                                style = Stroke(width, cap = StrokeCap.Round)
                            )
                        }
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            if (live) countdown(remainingMillis) else "\u2014",
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp
                        )
                        Text(
                            stringResource(if (live) R.string.home_bento_grace_left else R.string.home_bento_grace_idle),
                            fontSize = 11.sp,
                            color = soft
                        )
                    }
                }
                Spacer(Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        when {
                            live -> stringResource(R.string.hiding_grace_notification_title, graceApp!!)
                            on -> stringResource(R.string.home_bento_hiding_on)
                            else -> stringResource(R.string.home_bento_hiding_off_title)
                        },
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        lineHeight = 20.sp
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        when {
                            live -> stringResource(R.string.hiding_grace_notification_text)
                            on -> stringResource(R.string.home_bento_hiding_idle_body)
                            else -> stringResource(R.string.home_bento_hiding_off)
                        },
                        fontSize = 12.5.sp,
                        lineHeight = 17.sp,
                        color = soft
                    )
                    Spacer(Modifier.height(8.dp))
                    BentoChip(
                        when {
                            live -> "hiding_grace_minutes \u00b7 ${(totalMillis + 59_999L) / 60_000L}"
                            on -> "HidingWatchService \u00b7 watching"
                            else -> "HidingWatchService \u00b7 off"
                        },
                        onColor = true
                    )
                }
            }
            if (live) {
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = Color.White.copy(alpha = 0.2f),
                        contentColor = Color.White
                    )
                    FilledTonalButton(onClick = onStartNow, colors = colors, modifier = Modifier.weight(1f)) {
                        Text(stringResource(R.string.hiding_grace_start_now), maxLines = 1)
                    }
                    FilledTonalButton(onClick = onExtend, colors = colors) {
                        Text(stringResource(R.string.hiding_grace_extend), maxLines = 1)
                    }
                }
            }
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
