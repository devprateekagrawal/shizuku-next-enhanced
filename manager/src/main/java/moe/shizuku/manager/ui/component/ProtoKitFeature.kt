package moe.shizuku.manager.ui.component

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import moe.shizuku.manager.ui.theme.Design
import moe.shizuku.manager.ui.theme.LocalDesign
import moe.shizuku.manager.ui.theme.LocalDesignColors

/*
 * The feature screens' extra blocks (Hiding, Firewall, Autostart, a hiding signal): One UI's On
 * bar, the hiding notification card, the warning line under a row, and the actions that float
 * at the bottom in One UI (`.ou-acts`) and Expressive (`.mx-fab`).
 */

/** `.ou-master`: One UI's big On/Off bar above a feature's hero. Nothing in the other designs. */
@Composable
fun ProtoMasterBar(on: Boolean, label: String, onToggle: (Boolean) -> Unit, enabled: Boolean = true, modifier: Modifier = Modifier) {
    if (LocalDesign.current != Design.ONEUI) return
    val cs = MaterialTheme.colorScheme
    Row(
        modifier
            .fillMaxWidth()
            .padding(start = ProtoSpace.side(), end = ProtoSpace.side(), bottom = ProtoSpace.gap())
            .clip(RoundedCornerShape(26.dp))
            .background(if (on) cs.primary else cs.surfaceContainer)
            .clickable(enabled = enabled) { onToggle(!on) }
            .padding(horizontal = 24.dp, vertical = 18.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = if (on) Color.White else cs.onSurface, modifier = Modifier.weight(1f))
        ExpressiveSwitch(checked = on, onCheckedChange = null, enabled = enabled, onAccent = on)
    }
}

/** `.warnline`: a warning under a row's plain line. */
@Composable
fun ProtoWarnLine(text: String) {
    val warn = protoWarn()
    Row(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.Top) {
        Icon(ProtoIcons.warn, null, Modifier.padding(top = 1.dp).size(15.dp), tint = warn)
        Text(text, fontSize = 12.5.sp, lineHeight = 17.sp, color = warn)
    }
}

/**
 * `.notif`: the hiding notification as it shows in the shade. Idle ([remainingMillis] null): its
 * title and line. Holding: the countdown, a ring and a bar, and the notification's two actions.
 */
@Composable
fun ProtoNotifCard(
    channel: String,
    title: String,
    text: String,
    modifier: Modifier = Modifier,
    remainingMillis: Long? = null,
    totalMillis: Long = 0L,
    nowLabel: String = "now",
    actions: List<Pair<String, () -> Unit>> = emptyList(),
    actionsEnabled: Boolean = true,
    /** The channel icon when it is not the hiding shield/timer (Start without Wi-Fi: bolt). */
    headIcon: ImageVector? = null,
    /** Idle card with a progress bar and [actions] (Start without Wi-Fi's start notification). */
    progress: Float? = null,
) {
    val cs = MaterialTheme.colorScheme
    val design = LocalDesign.current
    val (bg, radius) = when (design) {
        Design.BENTO -> cs.surfaceContainer to 24.dp
        Design.APPLE -> cs.surfaceContainer to 20.dp
        Design.ONEUI -> cs.surfaceContainer to 26.dp
        Design.EXPRESSIVE -> cs.surfaceContainerHigh to 28.dp
    }
    val (padH, padT) = when (design) {
        Design.ONEUI -> 22.dp to 16.dp
        Design.EXPRESSIVE -> 18.dp to 16.dp
        else -> 16.dp to 14.dp
    }
    val (titleSize, titleWeight) = when (design) {
        Design.APPLE -> 15.sp to FontWeight.SemiBold
        Design.ONEUI -> 16.sp to FontWeight.Bold
        Design.EXPRESSIVE -> 16.sp to FontWeight.Medium
        Design.BENTO -> 15.sp to FontWeight.Bold
    }
    val accent = if (design == Design.ONEUI) cs.primary else cs.primary
    val live = remainingMillis != null
    Column(modifier.fillMaxWidth().clip(RoundedCornerShape(radius)).background(bg).padding(start = padH, end = padH, top = padT, bottom = 8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(headIcon ?: if (live) ProtoIcons.grace else ProtoIcons.shield, null, Modifier.size(15.dp), tint = cs.onSurfaceVariant)
            Text(channel, fontSize = 12.sp, color = cs.onSurfaceVariant, modifier = Modifier.weight(1f))
            Text(
                if (live) countdown(remainingMillis!!) else nowLabel,
                fontSize = 13.sp, fontWeight = FontWeight.SemiBold, fontFamily = FontFamily.Monospace, color = accent
            )
        }
        if (!live) {
            Text(title, fontSize = titleSize, fontWeight = titleWeight, color = cs.onSurface, modifier = Modifier.padding(top = 6.dp))
            Text(text, fontSize = 13.sp, lineHeight = 18.sp, color = cs.onSurfaceVariant, modifier = Modifier.padding(top = 2.dp, bottom = 6.dp))
            if (progress == null) return@Column
            Box(Modifier.padding(top = 4.dp).fillMaxWidth().height(3.dp).clip(RoundedCornerShape(2.dp)).background(cs.surfaceVariant)) {
                Box(Modifier.fillMaxWidth(progress.coerceIn(0f, 1f)).height(3.dp).background(accent))
            }
            if (actions.isNotEmpty()) Row(Modifier.fillMaxWidth().padding(top = 4.dp).offset(x = 8.dp), horizontalArrangement = Arrangement.End) {
                actions.forEach { (label, onClick) -> ProtoButton(label, onClick, kind = ProtoBtnKind.TEXT, enabled = actionsEnabled) }
            }
            return@Column
        }
        val pct = if (totalMillis > 0) (remainingMillis!!.toFloat() / totalMillis).coerceIn(0f, 1f) else 0f
        Row(Modifier.padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(Modifier.weight(1f)) {
                Text(title, fontSize = titleSize, fontWeight = titleWeight, color = cs.onSurface)
                Text(text, fontSize = 13.sp, lineHeight = 18.sp, color = cs.onSurfaceVariant, modifier = Modifier.padding(top = 2.dp))
            }
            val ring: Dp = if (design == Design.EXPRESSIVE) 48.dp else 44.dp
            val strokeW: Dp = if (design == Design.EXPRESSIVE) 5.dp else 4.dp
            val track = if (design == Design.EXPRESSIVE) cs.primaryContainer else cs.surfaceVariant
            Canvas(Modifier.size(ring).rotate(-90f)) {
                val sw = strokeW.toPx()
                val r = size.minDimension / 2f * (19f / 22f)
                val tl = Offset(center.x - r, center.y - r)
                drawCircle(track, radius = r, style = Stroke(sw))
                drawArc(accent, 0f, 360f * pct, false, topLeft = tl, size = Size(r * 2, r * 2), style = Stroke(sw, cap = StrokeCap.Round))
            }
        }
        Box(Modifier.padding(top = 10.dp).fillMaxWidth().height(3.dp).clip(RoundedCornerShape(2.dp)).background(cs.surfaceVariant)) {
            Box(Modifier.fillMaxWidth(pct).height(3.dp).background(accent))
        }
        if (actions.isNotEmpty()) Row(Modifier.padding(top = 4.dp).offset(x = (-8).dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            actions.forEach { (label, onClick) -> ProtoButton(label, onClick, kind = ProtoBtnKind.TEXT, enabled = actionsEnabled) }
        }
    }
}

private fun countdown(ms: Long): String {
    val s = (ms.coerceAtLeast(0) / 1000).toInt()
    return "%d:%02d".format(s / 60, s % 60)
}

/** One floating action: the hero's actions as One UI and Expressive move them to the bottom. */
data class ProtoAction(
    val label: String,
    val icon: ImageVector?,
    val kind: ProtoBtnKind = ProtoBtnKind.TONAL,
    val enabled: Boolean = true,
    /** `.btn` with no `tonal`: the quiet grey pill fill instead of the card colour (Log's Stop). */
    val filled: Boolean = false,
    /** `<i class="spin">`: a turning ring in place of the icon, for work still running (Starting via...). */
    val spinner: Boolean = false,
    /** `.ou-acts .btn.round`: an icon-only 52dp circle (the cancel X); [label] is what TalkBack reads. */
    val round: Boolean = false,
    /** The icon's own colour when it is not the label's (the cancel X's red). */
    val iconTint: Color? = null,
    val onClick: () -> Unit,
)

/** Room the floating actions take at the bottom of the list, so the last row can scroll clear. */
@Composable
fun protoFloatActionsInset(count: Int): Dp = if (count == 0) 0.dp else when (LocalDesign.current) {
    Design.ONEUI -> 86.dp
    Design.EXPRESSIVE -> 24.dp + 64.dp * count + 16.dp
    else -> 0.dp
}

/**
 * `.ou-foot .ou-acts` (One UI: a row of equal buttons over a fade at the bottom) and `.mx-fab`
 * (Expressive: a stack of extended FABs at the bottom right, the first the large one). Bento and
 * Apple keep the actions in the hero, so this draws nothing there.
 */
@Composable
fun BoxScope.ProtoFloatActions(actions: List<ProtoAction>, bottomPadding: Dp) {
    if (actions.isEmpty()) return
    val cs = MaterialTheme.colorScheme
    when (LocalDesign.current) {
        Design.ONEUI -> {
            val page = cs.background
            val pill = LocalDesignColors.current.pill
            Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth()) {
                Spacer(Modifier.fillMaxWidth().height(16.dp).background(Brush.verticalGradient(listOf(page.copy(alpha = 0f), page))))
                // `.ou-acts .btn{flex:1}`: equal shares, but no button narrower than its label
                // (flex items keep min-width:auto), so "Pull newest" takes its width first.
                FlexOneRow(
                    Modifier.fillMaxWidth().background(page).padding(start = 12.dp, end = 12.dp, bottom = bottomPadding + 12.dp), // phone had the bar 6dp above the prototype's
                    gap = 8.dp,
                    fixedSize = actions.map { it.round }
                ) {
                    actions.forEach { a ->
                        val (bg, fg) = when (a.kind) {
                            ProtoBtnKind.PRIMARY -> cs.primary to cs.onPrimary
                            // `.btn.text`: no fill, accent label (the wizard's Skip).
                            ProtoBtnKind.TEXT -> Color.Transparent to cs.primary
                            ProtoBtnKind.DANGER -> (if (a.filled) pill else cs.surfaceContainer) to cs.error
                            else -> (if (a.filled) pill else cs.surfaceContainer) to cs.onSurface
                        }
                        val alpha = if (a.enabled) 1f else .38f
                        if (a.round) {
                            // `.ou-acts .btn.round`: a 52dp card-coloured circle with the soft
                            // tonal shadow, holding only its icon.
                            Box(
                                Modifier.size(52.dp)
                                    .shadow(1.5.dp, CircleShape, ambientColor = Color.Black.copy(alpha = .35f), spotColor = Color.Black.copy(alpha = .35f))
                                    .clip(CircleShape).background(bg)
                                    .clickable(enabled = a.enabled, onClickLabel = a.label, onClick = a.onClick)
                                    .semantics { contentDescription = a.label; role = Role.Button },
                                contentAlignment = Alignment.Center
                            ) {
                                if (a.icon != null) Icon(a.icon, null, Modifier.size(22.dp), tint = (a.iconTint ?: fg).copy(alpha = alpha))
                            }
                            return@forEach
                        }
                        Row(
                            Modifier.heightIn(min = 52.dp)
                                // .ou-acts .btn.tonal: 0 1px 3px rgba(0,0,0,.06) -> a soft shadow on every card-coloured button (Stop, Clear too).
                                .then(if (a.kind != ProtoBtnKind.PRIMARY && a.kind != ProtoBtnKind.TEXT && !a.filled && a.enabled) Modifier.shadow(1.5.dp, RoundedCornerShape(99.dp), ambientColor = Color.Black.copy(alpha = .35f), spotColor = Color.Black.copy(alpha = .35f)) else Modifier)
                                .clip(RoundedCornerShape(99.dp)).background(bg.copy(alpha = bg.alpha * alpha))
                                .clickable(enabled = a.enabled, onClick = a.onClick).padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)
                        ) {
                            // `.btn.disabled{opacity:.4}` fades the whole button onto the page, so the
                            // label is mixed with the page, not with its own faded fill.
                            val ink = if (a.enabled) fg else fg.copy(alpha = alpha).compositeOver(page)
                            if (a.spinner) CircularProgressIndicator(Modifier.size(15.dp), color = ink, strokeWidth = 2.dp)
                            else if (a.icon != null) Icon(a.icon, null, Modifier.size(17.dp), tint = ink)
                            // A wide system font (ColorOS, OneUI Sans) can need more than the row has:
                            // the label then steps down to 13sp instead of running off the screen.
                            Text(
                                a.label, fontWeight = FontWeight.SemiBold, color = ink, maxLines = 1, softWrap = false,
                                autoSize = androidx.compose.foundation.text.TextAutoSize.StepBased(minFontSize = 13.sp, maxFontSize = 16.sp, stepSize = 0.5.sp)
                            )
                        }
                    }
                }
            }
        }
        Design.EXPRESSIVE -> {
            // column-reverse: the first action is the bottom, large one.
            Column(
                Modifier.align(Alignment.BottomEnd).padding(end = 16.dp, bottom = bottomPadding + 24.dp),
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                actions.asReversed().forEachIndexed { ri, a ->
                    val first = ri == actions.lastIndex
                    val (bg, fg) = when {
                        a.kind == ProtoBtnKind.DANGER -> cs.errorContainer to cs.onErrorContainer
                        first && a.kind == ProtoBtnKind.PRIMARY -> cs.primary to cs.onPrimary
                        first -> cs.primaryContainer to cs.onPrimaryContainer
                        else -> cs.secondaryContainer to cs.onSecondaryContainer
                    }
                    val shape = RoundedCornerShape(if (first) 22.dp else 18.dp)
                    val alpha = if (a.enabled) 1f else .38f
                    Row(
                        Modifier.heightIn(min = if (first) 64.dp else 56.dp)
                            .then(if (a.enabled) Modifier.shadow(4.dp, shape) else Modifier)
                            .clip(shape)
                            // A disabled FAB is the faded colour laid on the page, not see-through:
                            // list text scrolling under it must not show through the label.
                            .background(if (a.enabled) bg else bg.copy(alpha = bg.alpha * alpha).compositeOver(cs.background))
                            .clickable(enabled = a.enabled, onClick = a.onClick)
                            .padding(horizontal = if (first) 26.dp else 22.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (a.icon != null) Icon(a.icon, null, Modifier.size(20.dp), tint = fg.copy(alpha = alpha))
                        Text(a.label, fontSize = 16.sp, fontWeight = FontWeight.Medium, color = fg.copy(alpha = alpha), maxLines = 1)
                    }
                }
            }
        }
        else -> Unit
    }
}


/** CSS `flex:1` children: equal widths, except one whose content needs more keeps that width. */
@Composable
private fun FlexOneRow(modifier: Modifier, gap: Dp, fixedSize: List<Boolean> = emptyList(), content: @Composable () -> Unit) {
    androidx.compose.ui.layout.Layout(content, modifier) { ms, c ->
        val g = gap.roundToPx()
        val total = c.maxWidth - g * (ms.size - 1).coerceAtLeast(0)
        val need = ms.map { it.maxIntrinsicWidth(c.maxHeight) }
        val widths = IntArray(ms.size)
        val fixed = BooleanArray(ms.size)
        var left = total
        var free = ms.size
        // `flex:0 0 52px` children (the round cancel X) keep their own width; the rest share.
        ms.indices.filter { fixedSize.getOrElse(it) { false } }.forEach { fixed[it] = true; widths[it] = need[it]; left -= need[it]; free-- }
        while (free > 0) {
            val share = left / free
            val grow = ms.indices.filter { !fixed[it] && need[it] > share }
            if (grow.isEmpty()) {
                ms.indices.filter { !fixed[it] }.forEach { widths[it] = share }
                break
            }
            grow.forEach { fixed[it] = true; widths[it] = need[it]; left -= need[it]; free-- }
        }
        // Labels wider than the row together (a wide system font): every flexible button gives
        // back the same share of its width, so none runs off the screen.
        val over = widths.sum() + g * (ms.size - 1).coerceAtLeast(0) - c.maxWidth
        if (over > 0) {
            val flex = ms.indices.filter { !fixedSize.getOrElse(it) { false } }
            val sum = flex.sumOf { widths[it] }.coerceAtLeast(1)
            flex.forEach { widths[it] -= (over.toLong() * widths[it] / sum).toInt() + 1 }
        }
        val ps = ms.mapIndexed { i, m -> m.measure(c.copy(minWidth = widths[i], maxWidth = widths[i].coerceAtLeast(0))) }
        val h = ps.maxOfOrNull { it.height } ?: 0
        layout(c.maxWidth, h) {
            var x = 0
            ps.forEach { p -> p.place(x, (h - p.height) / 2); x += p.width + g }
        }
    }
}
