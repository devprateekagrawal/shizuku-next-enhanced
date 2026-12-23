package moe.shizuku.manager.ui.screen

import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import moe.shizuku.manager.R
import moe.shizuku.manager.ui.component.ExpressiveSwitch
import moe.shizuku.manager.ui.theme.LocalDesignColors

/*
 * The Bento design's home, laid out as the prototype's board of tiles: radius 24, padding 16,
 * 10 between tiles, a 34dp icon box. Plain words only: no code chips beside a sentence. Code is
 * shown only where the code is the content (the version label, the fingerprint).
 */

internal val BentoTileShape = RoundedCornerShape(24.dp)
private val BentoButtonShape = RoundedCornerShape(14.dp)
internal val BentoGap = 10.dp

/** The tile surface every board tile shares. */
@Composable
internal fun BentoCard(
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.surfaceContainer,
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val inner: @Composable () -> Unit = {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp), content = content)
    }
    if (onClick != null) {
        Surface(onClick = onClick, modifier = modifier, shape = BentoTileShape, color = color, contentColor = contentColor, content = inner)
    } else {
        Surface(modifier = modifier, shape = BentoTileShape, color = color, contentColor = contentColor, content = inner)
    }
}

/** The 34dp rounded icon box at the top of a tile. */
@Composable
internal fun BentoIconBox(icon: ImageVector, tint: Color, background: Color) {
    Box(
        modifier = Modifier
            .size(34.dp)
            .background(background, RoundedCornerShape(11.dp)),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(19.dp))
    }
}

@Composable
private fun BentoTitle(text: String, modifier: Modifier = Modifier) {
    Text(text, modifier = modifier, fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.Bold)
}

@Composable
private fun BentoSmall(text: String, color: Color = MaterialTheme.colorScheme.onSurfaceVariant) {
    Text(text, fontSize = 12.5.sp, lineHeight = 17.sp, color = color)
}

/** The board's button: 14dp corners, bold label; [small] is the tile-sized one. */
@Composable
private fun BentoButton(
    text: String,
    onClick: () -> Unit,
    container: Color,
    content: Color,
    modifier: Modifier = Modifier,
    small: Boolean = false,
    enabled: Boolean = true,
    icon: ImageVector? = null,
    loading: Boolean = false
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.defaultMinSize(minHeight = if (small) 32.dp else 42.dp),
        shape = BentoButtonShape,
        contentPadding = if (small) PaddingValues(horizontal = 14.dp, vertical = 6.dp) else PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = container,
            contentColor = content,
            disabledContainerColor = container.copy(alpha = container.alpha * 0.45f),
            disabledContentColor = content.copy(alpha = 0.45f)
        )
    ) {
        if (loading) {
            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = content)
            Spacer(Modifier.width(8.dp))
        } else if (icon != null) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
        }
        // One line, as the frame's `white-space: nowrap`. A wider system font would cut the end
        // off ("Start Shizuku now" lost "now"), so the label steps down a little instead.
        val size = if (small) 13.sp else 14.sp
        Text(
            text,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            softWrap = false,
            autoSize = TextAutoSize.StepBased(minFontSize = 11.sp, maxFontSize = size, stepSize = 0.5.sp)
        )
    }
}

/** A monospace value, for code that is the content itself (the version label, the fingerprint). */
@Composable
internal fun BentoCode(text: String, onColor: Boolean = false, modifier: Modifier = Modifier) {
    Text(
        text,
        modifier = modifier
            .background(
                if (onColor) Color.White.copy(alpha = 0.18f) else LocalDesignColors.current.techBackground,
                RoundedCornerShape(5.dp)
            )
            .padding(horizontal = 6.dp, vertical = 1.5.dp),
        fontFamily = FontFamily.Monospace,
        fontSize = 11.5.sp,
        lineHeight = 15.5.sp,
        fontWeight = FontWeight.Medium,
        color = if (onColor) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
        // Wraps like the prototype's chip (version on line one, API on line two).
        maxLines = 2,
        overflow = TextOverflow.Ellipsis
    )
}

/**
 * The status tile: green while Shizuku runs, a plain card while it is stopped. Stopped it offers
 * one start with the configured method; running it offers Restart and Stop. While a start is in
 * flight the start shows its progress and Stop sits beside it, so a start that hangs can be
 * called off.
 */
@Composable
internal fun BentoStatusTile(
    running: Boolean,
    starting: Boolean,
    version: String,
    startLabel: String,
    onStart: () -> Unit,
    onRestart: () -> Unit,
    onStop: () -> Unit,
    /** A start without Wi-Fi in flight (feature #8): its state word, title, line and button label. */
    noWifi: BentoNoWifi? = null,
) {
    val scheme = MaterialTheme.colorScheme
    val dark = LocalDesignColors.current.techBackground.luminanceIsDark()
    val nw = noWifi?.takeIf { starting && !running }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = BentoTileShape,
        color = scheme.surfaceContainer,
        contentColor = if (running) Color.White else scheme.onSurface
    ) {
        Column(
            modifier = Modifier
                .then(
                    if (running) Modifier.background(Brush.linearGradient(listOf(Color(0xFF16A36F), Color(0xFF0E7F57))))
                    else Modifier
                )
                .padding(16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(17.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (running) {
                        Box(Modifier.size(17.dp).background(Color(0x40B9FFD9), CircleShape))
                    }
                    Box(Modifier.size(9.dp).background(if (running) Color(0xFFB9FFD9) else scheme.outline, CircleShape))
                }
                Spacer(Modifier.width(4.dp))
                Text(
                    (nw?.state ?: stringResource(if (running) R.string.home_bento_state_running else R.string.home_bento_state_stopped)).uppercase(),
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    letterSpacing = 0.6.sp
                )
                Spacer(Modifier.weight(1f))
                BentoCode(version, onColor = running)
            }
            Spacer(Modifier.height(10.dp))
            Text(
                nw?.title ?: stringResource(if (running) R.string.home_bento_running_title else R.string.home_bento_stopped_title),
                fontSize = 24.sp,
                lineHeight = 30.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-0.4).sp
            )
            Spacer(Modifier.height(2.dp))
            Text(
                nw?.body ?: stringResource(if (running) R.string.home_bento_running_body else R.string.home_bento_stopped_body),
                fontSize = 14.sp,
                lineHeight = 20.sp,
                modifier = Modifier.alpha(0.9f)
            )
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (running) {
                    BentoButton(
                        text = stringResource(R.string.action_restart),
                        onClick = onRestart,
                        container = Color.White.copy(alpha = 0.2f),
                        content = Color.White,
                        icon = Icons.Rounded.Refresh,
                        modifier = Modifier.weight(1f)
                    )
                    BentoButton(
                        text = stringResource(R.string.action_stop),
                        onClick = onStop,
                        container = if (dark) Color.Black.copy(alpha = 0.35f) else Color.White,
                        content = if (dark) Color(0xFFFFB4AB) else Color(0xFFC62828),
                        icon = Icons.Rounded.Stop,
                        modifier = Modifier.weight(1f)
                    )
                } else {
                    BentoButton(
                        text = nw?.button ?: startLabel,
                        onClick = onStart,
                        enabled = !starting,
                        loading = starting,
                        container = scheme.primary,
                        content = Color.White,
                        icon = Icons.Rounded.PlayArrow,
                        modifier = Modifier.weight(1f)
                    )
                    if (starting) {
                        // The prototype's tonal X that calls the start off, as in every design.
                        val cancelLabel = stringResource(R.string.home_oneui_cancel_start)
                        Box(
                            Modifier.size(42.dp).clip(BentoButtonShape)
                                .background(scheme.primary.copy(alpha = if (dark) 0.2f else 0.12f))
                                .clickable(onClickLabel = cancelLabel, onClick = onStop),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = cancelLabel, tint = scheme.primary, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }
}

/** What the status tile says while a start without Wi-Fi runs (feature #8). */
internal class BentoNoWifi(val state: String, val title: String, val body: String, val button: String)

private fun Color.luminanceIsDark(): Boolean = (0.299f * red + 0.587f * green + 0.114f * blue) < 0.5f

/** A section heading on the board, with an optional line under it. */
@Composable
internal fun BentoHeading(title: String, summary: String? = null) {
    Column(
        modifier = Modifier.padding(start = 4.dp, end = 4.dp, top = 10.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(title, fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.ExtraBold)
        if (summary != null) {
            Text(
                summary,
                fontSize = 12.5.sp,
                lineHeight = 17.sp,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/** Two tiles side by side, sharing one height. */
@Composable
internal fun BentoPair(left: @Composable (Modifier) -> Unit, right: @Composable (Modifier) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(BentoGap)
    ) {
        left(Modifier.weight(1f).fillMaxHeight())
        right(Modifier.weight(1f).fillMaxHeight())
    }
}

/** The dashed note: an info mark and one plain sentence. */
@Composable
internal fun BentoNote(text: String) {
    val line = MaterialTheme.colorScheme.outline
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .drawBehind {
                val w = 1.5.dp.toPx()
                drawRoundRect(
                    color = line,
                    topLeft = Offset(w / 2, w / 2),
                    size = androidx.compose.ui.geometry.Size(size.width - w, size.height - w),
                    cornerRadius = CornerRadius(24.dp.toPx() - w / 2),
                    style = Stroke(width = w, pathEffect = PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 4.dp.toPx())))
                )
            }
            .padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            Icons.Outlined.Info,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp)
        )
        Text(text, fontSize = 13.sp, lineHeight = 18.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** One way to start: icon, name, the trade in one sentence, and its Start button. */
@Composable
internal fun BentoStartTile(
    icon: ImageVector,
    title: String,
    body: String,
    button: String,
    primary: Boolean,
    available: Boolean,
    buttonEnabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    /** A small pill after the title: "No Wi-Fi first" while Start without Wi-Fi is on. */
    badge: String? = null,
) {
    val scheme = MaterialTheme.colorScheme
    BentoCard(modifier = modifier.alpha(if (available) 1f else 0.62f)) {
        BentoIconBox(icon, scheme.primary, scheme.primaryContainer)
        Spacer(Modifier.height(4.dp))
        BentoTitle(title)
        if (badge != null) moe.shizuku.manager.ui.component.ProtoBadge(badge)
        BentoSmall(body)
        Spacer(Modifier.height(6.dp))
        BentoButton(
            text = button,
            onClick = onClick,
            enabled = available && buttonEnabled,
            small = true,
            container = if (primary) scheme.primary else scheme.primaryContainer,
            content = if (primary) Color.White else scheme.primary
        )
    }
}

/** A tile that opens something: icon, name, sentence, and "Open ›" at its foot. */
@Composable
internal fun BentoOpenTile(
    icon: ImageVector,
    title: String,
    body: String,
    action: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    BentoCard(modifier = modifier, onClick = onClick) {
        BentoIconBox(icon, scheme.primary, scheme.primaryContainer)
        Spacer(Modifier.height(4.dp))
        BentoTitle(title)
        BentoSmall(body)
        Spacer(Modifier.weight(1f))
        Text(
            action,
            modifier = Modifier.padding(top = 10.dp),
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            color = scheme.primary
        )
    }
}

/** A full-width tile that opens a page: icon, title with its value, and one sentence (the kept ADB port). */
@Composable
internal fun BentoLinkTile(
    icon: ImageVector,
    title: String,
    body: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    BentoCard(modifier = modifier.fillMaxWidth(), onClick = onClick) {
        BentoIconBox(icon, scheme.primary, scheme.primaryContainer)
        Spacer(Modifier.height(4.dp))
        BentoTitle(title)
        BentoSmall(body)
    }
}

/** A quick switch: the feature's colour, its switch in the corner, and how many apps it holds. */
@Composable
internal fun BentoQuickTile(
    icon: ImageVector,
    title: String,
    body: String,
    accent: Color,
    soft: Color,
    checked: Boolean,
    switchEnabled: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    BentoCard(modifier = modifier, onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            BentoIconBox(icon, accent, soft)
            Spacer(Modifier.weight(1f))
            ExpressiveSwitch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                enabled = switchEnabled,
                colors = androidx.compose.material3.SwitchDefaults.colors(
                    checkedTrackColor = accent,
                    checkedThumbColor = Color.White,
                    checkedBorderColor = accent
                )
            )
        }
        Spacer(Modifier.height(6.dp))
        BentoTitle(title)
        BentoSmall(body)
    }
}

/** One allowed app, as a letter in a coloured circle. */
internal class BentoAvatar(val letter: String, val color: Color)

private val AvatarColors = listOf(
    Color(0xFF8D6E63), Color(0xFF2E9E5B), Color(0xFF4F5BD5), Color(0xFF14A098), Color(0xFF5B6575)
)

internal fun bentoAvatarColor(index: Int): Color = AvatarColors[index % AvatarColors.size]

/** "Allowed apps": how many may use Shizuku, and their letters. */
@Composable
internal fun BentoAppsTile(count: Int?, avatars: List<BentoAvatar>, onClick: () -> Unit, icon: ImageVector) {
    val scheme = MaterialTheme.colorScheme
    val card = scheme.surfaceContainer
    BentoCard(modifier = Modifier.fillMaxWidth(), onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            BentoIconBox(icon, scheme.primary, scheme.primaryContainer)
            BentoTitle(stringResource(R.string.home_bento_allowed_apps), Modifier.weight(1f))
            Text(
                "${count ?: "–"} ›",
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = scheme.primary
            )
        }
        BentoSmall(
            if (count == null) stringResource(R.string.home_bento_allowed_unknown)
            else androidx.compose.ui.res.pluralStringResource(R.plurals.home_bento_allowed_count, count, count)
        )
        if (avatars.isNotEmpty()) {
            Row(modifier = Modifier.padding(top = 8.dp)) {
                avatars.take(8).forEachIndexed { i, a ->
                    Box(
                        modifier = Modifier
                            .offset(x = (-6 * i).dp)
                            .size(30.dp)
                            .background(card, CircleShape)
                            .padding(2.dp)
                            .background(a.color, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(a.letter, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                    }
                }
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
    hiddenSettings: Int,
    listedApps: Int,
    onOpen: () -> Unit,
    onStartNow: () -> Unit,
    onExtend: () -> Unit
) {
    val live = graceApp != null && remainingMillis > 0L
    val progress = if (live && totalMillis > 0L) (remainingMillis.toFloat() / totalMillis).coerceIn(0f, 1f) else 0f
    val soft = Color.White.copy(alpha = 0.82f)
    BentoCard(modifier = Modifier.fillMaxWidth(), color = accent, contentColor = Color.White, onClick = onOpen) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            BentoIconBox(Icons.Rounded.VisibilityOff, Color.White, Color.White.copy(alpha = 0.18f))
            BentoTitle(stringResource(R.string.home_bento_hiding), Modifier.weight(1f))
            Text(
                stringResource(if (on) R.string.home_bento_on_open else R.string.home_bento_off_open),
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp
            )
        }
        Row(
            modifier = Modifier.padding(top = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(modifier = Modifier.size(96.dp), contentAlignment = Alignment.Center) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    // The prototype's ring: r 19 of a 44 box, stroke 5 of 44.
                    val unit = size.width / 44f
                    val r = 19f * unit
                    val stroke = 5f * unit
                    val topLeft = Offset(center.x - r, center.y - r)
                    val arc = androidx.compose.ui.geometry.Size(2 * r, 2 * r)
                    drawArc(Color.White.copy(alpha = 0.2f), 0f, 360f, false, topLeft, arc, style = Stroke(stroke))
                    if (progress > 0f) {
                        drawArc(Color.White, -90f, 360f * progress, false, topLeft, arc, style = Stroke(stroke, cap = StrokeCap.Round))
                    }
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        if (live) countdown(remainingMillis) else "—",
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp,
                        lineHeight = 20.sp
                    )
                    Text(
                        stringResource(if (live) R.string.home_bento_grace_left else R.string.home_bento_grace_idle),
                        fontSize = 11.sp,
                        color = soft
                    )
                }
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                BentoTitle(
                    when {
                        live -> stringResource(R.string.hiding_grace_notification_title, graceApp!!)
                        on -> stringResource(R.string.home_bento_hiding_on)
                        else -> stringResource(R.string.home_bento_hiding_off_title)
                    }
                )
                BentoSmall(
                    when {
                        live -> stringResource(R.string.hiding_grace_notification_text)
                        on -> stringResource(R.string.home_bento_hiding_idle_body)
                        else -> stringResource(R.string.home_bento_hiding_off)
                    },
                    color = soft
                )
            }
        }
        if (live) {
            Row(modifier = Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BentoButton(
                    stringResource(R.string.hiding_grace_start_now), onStartNow,
                    Color.White.copy(alpha = 0.18f), Color.White, Modifier.weight(1f)
                )
                BentoButton(
                    stringResource(R.string.hiding_grace_extend), onExtend,
                    Color.White.copy(alpha = 0.18f), Color.White, Modifier.weight(1f)
                )
            }
        }
        Text(
            stringResource(R.string.home_bento_hidden_count, hiddenSettings, listedApps),
            modifier = Modifier.padding(top = 6.dp),
            fontSize = 12.sp,
            color = soft
        )
    }
}

/** One value of the device tile. */
internal class BentoDeviceValue(val label: String, val value: String, val note: String? = null, val code: Boolean = false)

/** "This device": two columns of label and value; a code value (the fingerprint) takes a whole row. */
@Composable
internal fun BentoDeviceTile(icon: ImageVector, values: List<BentoDeviceValue>) {
    val scheme = MaterialTheme.colorScheme
    BentoCard(modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            BentoIconBox(icon, scheme.primary, scheme.primaryContainer)
            BentoTitle(stringResource(R.string.home_bento_device))
        }
        Column(modifier = Modifier.padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            val halves = values.filter { !it.code }.chunked(2)
            for (row in halves) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    for (v in row) BentoDeviceCell(v, Modifier.weight(1f))
                    if (row.size == 1) Spacer(Modifier.weight(1f))
                }
            }
            for (v in values.filter { it.code }) BentoDeviceCell(v, Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun BentoDeviceCell(v: BentoDeviceValue, modifier: Modifier) {
    Column(modifier = modifier) {
        Text(v.label, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(2.dp))
        if (v.code) {
            BentoCode(v.value)
        } else {
            Text(v.value, fontSize = 14.sp, lineHeight = 19.sp, fontWeight = FontWeight.Bold)
            v.note?.let { BentoSmall(it) }
        }
    }
}

/** A row in the "Pair & other methods" sheet: icon, title, sentence, whole row tappable. */
@Composable
internal fun BentoSheetRow(icon: ImageVector, title: String, body: String, enabled: Boolean = true, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (enabled) 1f else 0.5f)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        BentoIconBox(icon, scheme.primary, scheme.primaryContainer)
        Column(Modifier.weight(1f)) {
            BentoTitle(title)
            BentoSmall(body)
        }
    }
}
