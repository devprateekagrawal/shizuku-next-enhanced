package moe.shizuku.manager.ui.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import moe.shizuku.manager.ui.theme.Design
import moe.shizuku.manager.ui.theme.LocalDesign
import moe.shizuku.manager.ui.theme.LocalDesignColors

/*
 * The prototype's shared blocks (prototypes/engine/core.js `B.*` and `row()`), drawn per design
 * from that design's stylesheet (bento.css, apple.css, oneui.css, expressive.css). One place per
 * block, so a screen built from these looks like the prototype in all four designs at once.
 */

@Composable
private fun isDark() = MaterialTheme.colorScheme.background.luminance() < 0.5f

/** The prototype's `.body>section` margins: horizontal inset and the gap below each block. */
object ProtoSpace {
    @Composable
    fun side(): Dp = when (LocalDesign.current) {
        Design.BENTO -> 14.dp
        Design.ONEUI -> 12.dp
        else -> 16.dp
    }

    @Composable
    fun gap(): Dp = when (LocalDesign.current) {
        Design.BENTO -> 12.dp
        Design.APPLE -> 24.dp
        Design.ONEUI -> 14.dp
        Design.EXPRESSIVE -> 16.dp
    }
}

/** A block with the prototype's side margins and bottom gap. */
@Composable
fun ProtoBlock(modifier: Modifier = Modifier, bottom: Dp = ProtoSpace.gap(), content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier
            .fillMaxWidth()
            .padding(start = ProtoSpace.side(), end = ProtoSpace.side(), bottom = bottom),
        content = content
    )
}

/* ---------- note: `.note` ---------- */

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun ProtoNote(
    text: String,
    modifier: Modifier = Modifier,
    title: String? = null,
    icon: ImageVector = ProtoIcons.info,
    /** `.note.tone-warn`: the leading icon in the design's warn colour. */
    iconTint: Color? = null,
    actions: (@Composable RowScope.() -> Unit)? = null,
) {
    val cs = MaterialTheme.colorScheme
    val design = LocalDesign.current
    val shape: Shape
    val pad: PaddingValues
    val textSize: TextUnit
    val textColor: Color
    val iconColor: Color
    val iconSize: Dp
    var box = Modifier.fillMaxWidth()
    when (design) {
        Design.BENTO -> {
            // 14/12 plus the 1.5 border, which CSS draws outside the padding and this draws inside.
            shape = RoundedCornerShape(20.dp); pad = PaddingValues(15.5.dp, 13.5.dp)
            textSize = 13.sp; textColor = cs.onSurfaceVariant; iconColor = cs.onSurfaceVariant; iconSize = 18.dp
            val dash = cs.outline
            box = box.drawBehind {
                val w = 1.5.dp.toPx()
                drawRoundRect(
                    color = dash,
                    topLeft = Offset(w / 2, w / 2),
                    size = size.copy(width = size.width - w, height = size.height - w),
                    cornerRadius = CornerRadius(20.dp.toPx()),
                    style = Stroke(width = w, pathEffect = PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 4.dp.toPx())))
                )
            }
        }
        Design.APPLE -> {
            shape = RoundedCornerShape(0.dp); pad = PaddingValues(horizontal = 16.dp)
            textSize = 13.sp; textColor = cs.onSurfaceVariant; iconColor = cs.onSurfaceVariant; iconSize = 17.dp
        }
        Design.ONEUI -> {
            shape = RoundedCornerShape(22.dp); pad = PaddingValues(20.dp, 16.dp)
            textSize = 14.sp; textColor = cs.onSurface; iconColor = cs.primary; iconSize = 20.dp
            box = box.background(cs.primaryContainer, shape)
        }
        Design.EXPRESSIVE -> {
            shape = RoundedCornerShape(20.dp); pad = PaddingValues(16.dp, 14.dp)
            textSize = 14.sp; textColor = cs.onSurfaceVariant; iconColor = cs.primary; iconSize = 20.dp
            box = box.background(cs.surfaceContainer, shape)
        }
    }
    Row(modifier.then(box).padding(pad), horizontalArrangement = Arrangement.spacedBy(if (design == Design.BENTO || design == Design.APPLE) 10.dp else 12.dp)) {
        Icon(icon, null, Modifier.padding(top = 1.dp).size(iconSize), tint = iconTint ?: iconColor)
        Column(Modifier.weight(1f)) {
            if (title != null) {
                Text(title, fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold, color = cs.onSurface)
                Spacer(Modifier.height(2.dp))
            }
            Text(text, fontSize = textSize, lineHeight = textSize * 1.4f, color = textColor)
            if (actions != null) {
                // Wraps like the CSS `.note-a` flex-wrap: a third button goes to the next line.
                FlowRow(
                    Modifier.padding(top = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    content = actions
                )
            }
        }
    }
}

/* ---------- search: `.search` ---------- */

@Composable
fun ProtoSearch(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    /** The page's search box, which the One UI / Expressive header Search focuses. */
    pageSearch: Boolean = true,
    /** A fill other than the design's own, for a box drawn on a sheet of that same colour. */
    container: Color? = null,
) {
    val cs = MaterialTheme.colorScheme
    val (bg0, shape, pad) = when (LocalDesign.current) {
        Design.BENTO -> Triple(cs.surfaceContainer, RoundedCornerShape(16.dp), PaddingValues(14.dp, 11.dp))
        Design.APPLE -> Triple(appleFill(), RoundedCornerShape(10.dp), PaddingValues(10.dp, 8.dp))
        Design.ONEUI -> Triple(cs.surfaceContainer, RoundedCornerShape(99.dp), PaddingValues(20.dp, 12.dp))
        Design.EXPRESSIVE -> Triple(cs.surfaceContainerHigh, RoundedCornerShape(28.dp), PaddingValues(18.dp, 13.dp))
    }
    val bg = container ?: bg0
    val size = if (LocalDesign.current == Design.APPLE) 17.sp else 16.sp
    Row(
        modifier.fillMaxWidth().background(bg, shape).padding(pad),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(ProtoIcons.search, null, Modifier.size(18.dp), tint = cs.onSurfaceVariant)
        // The prototype's `<input>` line box (font line plus the browser's input padding), measured
        // from the captures: the row was about 3 dp short of the prototype's box.
        val line = when (LocalDesign.current) {
            Design.APPLE -> 26.dp
            Design.EXPRESSIVE -> 0.dp
            else -> 25.dp
        }
        Box(Modifier.weight(1f).heightIn(min = line), contentAlignment = Alignment.CenterStart) {
            if (value.isEmpty()) Text(placeholder, fontSize = size, color = cs.onSurfaceVariant, maxLines = 1)
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                textStyle = TextStyle(fontSize = size, color = cs.onSurface),
                cursorBrush = SolidColor(cs.primary),
                modifier = Modifier.fillMaxWidth().let { if (pageSearch) it.pageSearchTarget() else it }
            )
        }
    }
}

/* ---------- segmented control: `.seg` ---------- */

@Composable
fun <T> ProtoSeg(
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    /** On its own page block it sits in `.segwrap` (One UI: `padding:6px 12px 0`); inside a row it doesn't. */
    segWrap: Boolean = true,
) {
    val cs = MaterialTheme.colorScheme
    val design = LocalDesign.current
    val dark = isDark()
    val wrap = if (segWrap && design == Design.ONEUI) Modifier.padding(start = 12.dp, end = 12.dp, top = 6.dp) else Modifier
    // Inside a card row (`.row.col .seg`) Bento's track is techbg and One UI's is the page colour,
    // so the segment still reads as a track on the white card.
    val inRow = !segWrap
    val container = wrap then when (design) {
        Design.BENTO -> Modifier.background(if (inRow) LocalDesignColors.current.techBackground else cs.surfaceContainer, RoundedCornerShape(16.dp)).padding(4.dp)
        Design.APPLE -> Modifier.background(appleFill(), RoundedCornerShape(9.dp)).padding(2.dp)
        Design.ONEUI -> Modifier.background(if (inRow) cs.background else cs.surfaceContainer, RoundedCornerShape(99.dp)).padding(4.dp)
        Design.EXPRESSIVE -> Modifier
    }
    // Each button's side padding (the `.seg button` padding); FlexEqualRow adds it and gives it up
    // first when the labels don't fit (the phone's font runs wider than the prototype's).
    val sidePad = when (design) { Design.ONEUI -> 10.dp; else -> 8.dp }
    FlexEqualRow(modifier.fillMaxWidth().then(container), gap = 2.dp, sidePad = sidePad) {
        options.forEachIndexed { i, (v, label) ->
            val on = v == selected
            val first = i == 0
            val last = i == options.lastIndex
            val shape: Shape
            val bg: Color
            val fg: Color
            val weight: FontWeight
            val size: TextUnit
            val pad: PaddingValues
            var extra: Modifier = Modifier
            when (design) {
                Design.BENTO -> {
                    shape = RoundedCornerShape(12.dp); pad = PaddingValues(8.dp, 9.dp); size = 13.sp
                    bg = if (on) cs.primaryContainer else Color.Transparent
                    fg = if (on) cs.primary else cs.onSurfaceVariant; weight = FontWeight.Bold
                }
                Design.APPLE -> {
                    shape = RoundedCornerShape(7.dp); pad = PaddingValues(8.dp, 6.dp); size = 13.sp
                    bg = if (on) (if (dark) Color(0xFF636366) else Color.White) else Color.Transparent
                    fg = cs.onSurface; weight = if (on) FontWeight.SemiBold else FontWeight.Medium
                    if (on) extra = Modifier.shadow(3.dp, shape, ambientColor = Color.Black.copy(.12f), spotColor = Color.Black.copy(.12f))
                }
                Design.ONEUI -> {
                    shape = RoundedCornerShape(99.dp); pad = PaddingValues(10.dp, 9.dp); size = 14.sp
                    bg = if (on) cs.secondaryContainer else Color.Transparent
                    fg = if (on) cs.onSurface else cs.onSurfaceVariant; weight = if (on) FontWeight.Bold else FontWeight.Medium
                }
                Design.EXPRESSIVE -> {
                    shape = when {
                        on -> RoundedCornerShape(20.dp)
                        first -> RoundedCornerShape(20.dp, 8.dp, 8.dp, 20.dp)
                        last -> RoundedCornerShape(8.dp, 20.dp, 20.dp, 8.dp)
                        else -> RoundedCornerShape(8.dp)
                    }
                    pad = PaddingValues(8.dp, 10.dp); size = 14.sp
                    bg = if (on) cs.primary else cs.secondaryContainer
                    fg = if (on) cs.onPrimary else cs.onSecondaryContainer; weight = FontWeight.Medium
                }
            }
            Box(
                Modifier
                    .then(extra)
                    .clip(shape)
                    .background(bg)
                    .clickable(enabled = enabled) { onSelect(v) }
                    .padding(vertical = pad.calculateTopPadding()),
                contentAlignment = Alignment.Center
            ) {
                // The browser's `line-height: normal` for this face is about 1.33 em; Compose's
                // default line was taller, which made the whole track about 4 dp too tall.
                Text(label, fontSize = size, fontWeight = weight, color = fg, maxLines = 1, textAlign = TextAlign.Center, lineHeight = size * 1.333f)
            }
        }
    }
}

/**
 * CSS `flex:1` with `white-space:nowrap` (the prototype's `.seg button`): every child gets an equal
 * share, but none gets narrower than its own content; the others split what is left.
 */
@Composable
private fun FlexEqualRow(modifier: Modifier, gap: Dp, sidePad: Dp = 0.dp, content: @Composable () -> Unit) {
    Layout(content, modifier) { measurables, c ->
        val n = measurables.size
        if (n == 0) return@Layout layout(c.minWidth, c.minHeight) {}
        val gapPx = gap.roundToPx()
        val padPx = sidePad.roundToPx() * 2
        val total = (c.maxWidth - gapPx * (n - 1)).coerceAtLeast(0)
        val texts = measurables.map { it.maxIntrinsicWidth(c.maxHeight) }
        val mins = texts.map { it + padPx }
        val widths = IntArray(n)
        val fixed = BooleanArray(n)
        var left = total
        var free = n
        while (true) {
            val share = if (free > 0) left / free else 0
            var changed = false
            for (i in 0 until n) if (!fixed[i] && mins[i] > share) {
                fixed[i] = true; widths[i] = mins[i]; left -= mins[i]; free--; changed = true
            }
            if (!changed || free == 0) break
        }
        if (free > 0) {
            val share = left.coerceAtLeast(0) / free
            for (i in 0 until n) if (!fixed[i]) widths[i] = share
        } else if (left < 0) {
            val textSum = texts.sum()
            if (textSum <= total) {
                // Labels fit without all their padding: share what's left as padding.
                val each = (total - textSum) / n
                for (i in 0 until n) widths[i] = texts[i] + each
            } else {
                // Not even the labels fit: shrink each in proportion (text then ellipsizes).
                for (i in 0 until n) widths[i] = (texts[i].toLong() * total / textSum).toInt()
            }
        }
        val placeables = measurables.mapIndexed { i, m -> m.measure(Constraints.fixedWidth(widths[i]).copy(minHeight = 0, maxHeight = c.maxHeight)) }
        val h = (placeables.maxOf { it.height }).coerceAtLeast(c.minHeight)
        layout(c.maxWidth, h) {
            var x = 0
            placeables.forEach { p -> p.placeRelative(x, (h - p.height) / 2); x += p.width + gapPx }
        }
    }
}

/** Apple's `--fill`: rgba(118,118,128,.24) dark / .12 light, see-through over the page. */
@Composable
internal fun appleFill(): Color = Color(0xFF767680).copy(alpha = if (isDark()) .24f else .12f)

/* ---------- grouped list: `.grp` / `.rows` / `.row` ---------- */

/** One group: header and explanation above, rows in the design's container, footer below. */
@Composable
fun ProtoGroup(
    modifier: Modifier = Modifier,
    title: String? = null,
    plain: String? = null,
    foot: String? = null,
    rows: List<@Composable () -> Unit>,
    /** Where the separator starts: past a leading icon or avatar, or at the text. */
    leadInset: Boolean = true,
) {
    val cs = MaterialTheme.colorScheme
    val design = LocalDesign.current
    val dark = isDark()
    Column(modifier.fillMaxWidth().padding(start = ProtoSpace.side(), end = ProtoSpace.side(), bottom = ProtoSpace.gap())) {
        if (title != null) ProtoGroupHeader(title, withPlain = plain != null)
        if (plain != null) {
            val (size, side) = when (design) {
                Design.BENTO -> 12.5.sp to 4.dp
                Design.APPLE -> 13.sp to 16.dp
                Design.ONEUI -> 13.5.sp to 24.dp
                Design.EXPRESSIVE -> 14.sp to 8.dp
            }
            // `.gp`: normal line height, not Material's 24sp body line; bottom margin 8 (Bento,
            // Apple) or 10px (One UI, Expressive).
            val bento = design == Design.BENTO
            Text(
                plain, fontSize = size, color = cs.onSurfaceVariant,
                lineHeight = size * (if (bento) 1.39f else 1.333f),  // Bento measured 52px pitch at 12.5px
                modifier = Modifier.padding(start = side, end = side, bottom = if (design == Design.ONEUI || design == Design.EXPRESSIVE) 10.dp else 8.dp)
            )
        }
        if (design == Design.EXPRESSIVE) {
            val rowBg = if (dark) cs.surfaceContainer else cs.surfaceContainerLow
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                rows.forEachIndexed { i, r ->
                    val top = if (i == 0) 24.dp else 4.dp
                    val bottom = if (i == rows.lastIndex) 24.dp else 4.dp
                    Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(top, top, bottom, bottom)).background(rowBg)) { r() }
                }
            }
        } else {
            val (shape, vpad) = when (design) {
                Design.BENTO -> RoundedCornerShape(24.dp) to 4.dp
                Design.APPLE -> RoundedCornerShape(10.dp) to 0.dp
                else -> RoundedCornerShape(26.dp) to 6.dp
            }
            val (start, end, thick) = when (design) {
                Design.BENTO -> Triple(if (leadInset) 62.dp else 16.dp, 16.dp, 1.dp)
                Design.APPLE -> Triple(if (leadInset) 60.dp else 16.dp, 0.dp, 0.5.dp)
                else -> Triple(24.dp, 24.dp, 1.dp)
            }
            val sep = cs.outlineVariant
            Column(Modifier.fillMaxWidth().clip(shape).background(cs.surfaceContainer).padding(vertical = vpad)) {
                rows.forEachIndexed { i, r ->
                    Box(
                        Modifier.fillMaxWidth().drawBehind {
                            if (i > 0) drawRect(sep, topLeft = Offset(start.toPx(), 0f), size = size.copy(width = size.width - start.toPx() - end.toPx(), height = thick.toPx()))
                        }
                    ) { r() }
                }
            }
        }
        if (foot != null) {
            val side = when (design) { Design.BENTO -> 4.dp; Design.APPLE -> 16.dp; Design.ONEUI -> 24.dp; Design.EXPRESSIVE -> 8.dp }
            Text(foot, fontSize = if (design == Design.BENTO) 12.5.sp else 13.sp, color = cs.onSurfaceVariant, modifier = Modifier.padding(start = side, end = side, top = 8.dp))
        }
    }
}

@Composable
fun ProtoGroupHeader(title: String, modifier: Modifier = Modifier, withPlain: Boolean = false) {
    val cs = MaterialTheme.colorScheme
    // `.gh` sets no line-height, so it's the browser's normal (~1.33 em), not Material's 24sp body
    // line. A `.gp` under it pulls itself up with a negative top margin (Apple -3, others -4px).
    when (LocalDesign.current) {
        Design.BENTO -> Text(title, fontSize = 15.sp, lineHeight = (15 * 1.333f).sp, fontWeight = FontWeight.ExtraBold, color = cs.onSurface, modifier = modifier.padding(start = 4.dp, end = 4.dp, top = 4.dp, bottom = if (withPlain) 4.dp else 6.dp))
        Design.APPLE -> Text(title.uppercase(), fontSize = 13.sp, lineHeight = (13 * 1.333f).sp, color = cs.onSurfaceVariant, modifier = modifier.padding(start = 16.dp, end = 16.dp, bottom = if (withPlain) 4.dp else 7.dp))
        Design.ONEUI -> Text(title, fontSize = 14.sp, lineHeight = (14 * 1.333f).sp, fontWeight = FontWeight.Bold, color = cs.onSurfaceVariant, modifier = modifier.padding(start = 24.dp, end = 24.dp, top = 8.dp, bottom = if (withPlain) 4.dp else 8.dp))
        Design.EXPRESSIVE -> Text(title, fontSize = 14.sp, lineHeight = (14 * 1.333f).sp, fontWeight = FontWeight.SemiBold, color = cs.primary, modifier = modifier.padding(start = 8.dp, end = 8.dp, top = 6.dp, bottom = if (withPlain) 4.dp else 8.dp))
    }
}

/** A row's text sizes per design. */
private data class RowType(val label: TextUnit, val labelWeight: FontWeight, val plain: TextUnit, val pad: PaddingValues, val minH: Dp)

@Composable
private fun rowType(): RowType = when (LocalDesign.current) {
    Design.BENTO -> RowType(15.sp, FontWeight.Bold, 13.sp, PaddingValues(16.dp, 12.dp), 58.dp)
    Design.APPLE -> RowType(17.sp, FontWeight.Normal, 13.sp, PaddingValues(16.dp, 11.dp), 44.dp)
    Design.ONEUI -> RowType(17.sp, FontWeight.Medium, 13.5.sp, PaddingValues(24.dp, 14.dp), 62.dp)
    Design.EXPRESSIVE -> RowType(16.sp, FontWeight.Medium, 14.sp, PaddingValues(16.dp, 14.dp), 64.dp)
}

/** `.row`: leading icon or avatar, label (+ badge), one plain line, trailing control. */
@OptIn(ExperimentalFoundationApi::class, androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun ProtoRow(
    label: String,
    modifier: Modifier = Modifier,
    plain: String? = null,
    lead: (@Composable () -> Unit)? = null,
    badge: String? = null,
    /** A glyph before the badge text (the work profile's briefcase). */
    badgeIcon: ImageVector? = null,
    below: (@Composable () -> Unit)? = null,
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
    /** `.row.sel`: a row picked in a multi-select pass. */
    selected: Boolean = false,
    /** Overrides the design's row padding (`.row.sub` and sheet rows are tighter). */
    padding: PaddingValues? = null,
    /** Caps the plain line (long catalog descriptions); unlimited by default. */
    plainMaxLines: Int = Int.MAX_VALUE,
    /** `.dangerrow .rl`: the label in red. */
    labelColor: Color? = null,
    /** Caps the label (a long package name ends with "�" instead of breaking mid-word). */
    labelMaxLines: Int = Int.MAX_VALUE,
    /** `.f7warn .rp`: the plain line in another colour (red for a blocker). */
    plainColor: Color? = null,
    /** `.f7hi .rl`: a heavier label for the option the page points at. */
    labelWeight: FontWeight? = null,
    trailing: (@Composable RowScope.() -> Unit)? = null,
) {
    val cs = MaterialTheme.colorScheme
    val t = rowType()
    val click = when {
        onClick != null || onLongClick != null -> Modifier.combinedClickable(onClick = onClick ?: {}, onLongClick = onLongClick)
        else -> Modifier
    }
    val sel = if (selected) Modifier.background(cs.primary.copy(alpha = .12f)) else Modifier
    Row(
        modifier.fillMaxWidth().then(sel).then(click).heightIn(min = if (padding != null) 0.dp else t.minH).padding(padding ?: t.pad),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (lead != null) Box(Modifier.align(Alignment.Top)) { lead() }
        Column(Modifier.weight(1f)) {
            // FlowRow: a long label pushes the badge to its own line instead of squeezing it to one letter wide.
            androidx.compose.foundation.layout.FlowRow(
                itemVerticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(label, fontSize = t.label, fontWeight = labelWeight ?: t.labelWeight, color = labelColor ?: cs.onSurface, lineHeight = t.label * 1.3f, maxLines = labelMaxLines, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                if (badge != null) ProtoBadge(badge, badgeIcon)
            }
            if (plain != null) Text(plain, fontSize = t.plain, lineHeight = t.plain * 1.4f, color = plainColor ?: cs.onSurfaceVariant, maxLines = plainMaxLines, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis, modifier = Modifier.padding(top = 2.dp))
            below?.invoke()
        }
        if (trailing != null) Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), content = trailing)
    }
}

@Composable
fun ProtoBadge(text: String, icon: ImageVector? = null) {
    val cs = MaterialTheme.colorScheme
    if (icon == null) Text(
        text, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = cs.onSurfaceVariant,
        modifier = Modifier.background(cs.surfaceVariant, RoundedCornerShape(99.dp)).padding(horizontal = 7.dp, vertical = 1.dp)
    ) else Row(
        Modifier.background(cs.surfaceVariant, RoundedCornerShape(99.dp)).padding(horizontal = 7.dp, vertical = 1.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // `.badge .wpb`: an 11px glyph, 3px before the text.
        Icon(icon, null, Modifier.padding(end = 3.dp).size(11.dp), tint = cs.onSurfaceVariant)
        Text(text, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = cs.onSurfaceVariant)
    }
}

/** `.chev` */
@Composable
fun ProtoChevron() {
    Icon(ProtoIcons.chev, null, Modifier.size(16.dp), tint = MaterialTheme.colorScheme.outline)
}

/** `.rv`: a value at the end of a row. [maxLines] 1 ends a long value with "…" (only the kernel row sets it). */
@Composable
fun ProtoValue(text: String, maxLines: Int = Int.MAX_VALUE) {
    val cs = MaterialTheme.colorScheme
    val ov = androidx.compose.ui.text.style.TextOverflow.Ellipsis
    when (LocalDesign.current) {
        Design.BENTO -> Text(text, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = cs.primary, maxLines = maxLines, overflow = ov)
        Design.APPLE -> Text(text, fontSize = 17.sp, color = cs.onSurfaceVariant, maxLines = maxLines, overflow = ov)
        Design.ONEUI -> Text(text, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = cs.onPrimaryContainer, maxLines = maxLines, overflow = ov)
        Design.EXPRESSIVE -> Text(text, fontSize = 14.sp, color = cs.onSurfaceVariant, maxLines = maxLines, overflow = ov)
    }
}

/** Apple's coloured row icons (`.ri-*` in apple.css), by prototype icon name. */
private fun appleIconColor(name: String): Color = when (name) {
    "wifi", "a11y", "download" -> Color(0xFF007AFF)
    "usb", "bolt", "shield" -> Color(0xFF34C759)
    "key", "restart", "perm" -> Color(0xFFFF9500)
    "hiding", "vpn" -> Color(0xFF5856D6)
    "apps" -> Color(0xFFFF2D55)
    "dns" -> Color(0xFF32ADE6)
    "grace" -> Color(0xFFFF9F0A)
    "power" -> Color(0xFFFF3B30)
    "modules" -> Color(0xFFAF52DE)
    "terminal" -> Color(0xFF3A3A3C)
    else -> Color(0xFF8E8E93)
}

/** `.ri`: the leading icon of a row. [name] is the prototype's icon name (for Apple's colours). */
@Composable
fun ProtoRowIcon(icon: ImageVector, name: String = "", /** `.dangerrow .ri`: the glyph in red. */ tint: Color? = null) {
    val cs = MaterialTheme.colorScheme
    when (LocalDesign.current) {
        Design.BENTO -> {
            val hiding = name == "hiding" || name == "grace" || name == "restart"
            val dc = moe.shizuku.manager.ui.theme.LocalDesignColors.current
            Box(Modifier.size(34.dp).background(if (hiding) dc.hideSoft else cs.primaryContainer, RoundedCornerShape(11.dp)), contentAlignment = Alignment.Center) {
                Icon(icon, null, Modifier.size(19.dp), tint = tint ?: if (hiding) dc.hide else cs.primary)
            }
        }
        Design.APPLE -> Box(Modifier.padding(top = 1.dp).size(29.dp).background(if (tint != null) Color(0xFFFF3B30) else appleIconColor(name), RoundedCornerShape(7.dp)), contentAlignment = Alignment.Center) {
            Icon(icon, null, Modifier.size(18.dp), tint = Color.White)
        }
        Design.ONEUI -> Box(Modifier.size(38.dp).background(cs.primaryContainer, CircleShape), contentAlignment = Alignment.Center) {
            Icon(icon, null, Modifier.size(20.dp), tint = tint ?: cs.primary)
        }
        Design.EXPRESSIVE -> {
            val (bg, fg, shape) = when (name) {
                "hiding", "grace" -> Triple(cs.primaryContainer, cs.onPrimaryContainer, CircleShape)
                "wifi", "usb" -> Triple(cs.tertiaryContainer, cs.onTertiaryContainer, RoundedCornerShape(12.dp, 20.dp, 12.dp, 20.dp))
                else -> Triple(cs.secondaryContainer, cs.onSecondaryContainer, RoundedCornerShape(14.dp))
            }
            Box(Modifier.size(40.dp).background(bg, shape), contentAlignment = Alignment.Center) {
                Icon(icon, null, Modifier.size(22.dp), tint = tint ?: fg)
            }
        }
    }
}

/** The `.av` size of the current design, for an app icon drawn inside [ProtoAvatar]. */
@Composable
fun protoAvatarSize(): Dp = when (LocalDesign.current) {
    Design.BENTO -> 34.dp
    Design.APPLE -> 30.dp
    Design.ONEUI -> 38.dp
    Design.EXPRESSIVE -> 40.dp
}

/** `.av`: an app's avatar. [content] is the app icon; without it a letter on [color]. */
@Composable
fun ProtoAvatar(letter: String, color: Color, content: (@Composable () -> Unit)? = null) {
    val (size, shape) = when (LocalDesign.current) {
        Design.BENTO -> 34.dp to CircleShape
        Design.APPLE -> 30.dp to RoundedCornerShape(7.dp)
        Design.ONEUI -> 38.dp to RoundedCornerShape(13.dp)
        Design.EXPRESSIVE -> 40.dp to CircleShape
    }
    Box(Modifier.size(size).clip(shape).background(if (content == null) color else Color.Transparent), contentAlignment = Alignment.Center) {
        if (content != null) content()
        else Text(letter.take(1).uppercase(), color = Color.White, fontWeight = FontWeight.Bold, fontSize = if (size < 34.dp) 14.sp else 15.sp)
    }
}

/* ---------- hero: `.hero` ---------- */

enum class ProtoTone { OK, OFF, WARN }

/**
 * The big feature card. [accent] is the feature's colour (Bento paints the card with it:
 * Hiding indigo, Firewall orange, Autostart teal); the other designs follow their stylesheet.
 */
@Composable
fun ProtoHero(
    icon: ImageVector,
    title: String,
    plain: String,
    modifier: Modifier = Modifier,
    tone: ProtoTone = ProtoTone.OK,
    accent: Color = MaterialTheme.colorScheme.primary,
    control: (@Composable () -> Unit)? = null,
    actions: (@Composable RowScope.() -> Unit)? = null,
    /** A line under [plain] in the hero's text colour, e.g. Private DNS's hostname (`.pdhost`). */
    extra: (@Composable (color: Color) -> Unit)? = null,
) {
    val cs = MaterialTheme.colorScheme
    val design = LocalDesign.current
    val dark = isDark()
    val off = tone == ProtoTone.OFF
    val bg: Color
    val fg: Color
    val plainColor: Color
    val shape: Shape
    val pad: PaddingValues
    val titleSize: TextUnit
    val titleWeight: FontWeight
    val plainSize: TextUnit
    when (design) {
        Design.BENTO -> {
            bg = if (off) cs.surfaceContainer else accent; fg = if (off) cs.onSurface else Color.White
            plainColor = fg.copy(alpha = .9f); shape = RoundedCornerShape(24.dp); pad = PaddingValues(18.dp)
            titleSize = 24.sp; titleWeight = FontWeight.ExtraBold; plainSize = 14.sp
        }
        Design.APPLE -> {
            bg = cs.surfaceContainer; fg = cs.onSurface; plainColor = cs.onSurfaceVariant
            shape = RoundedCornerShape(14.dp); pad = PaddingValues(16.dp)
            titleSize = 22.sp; titleWeight = FontWeight.Bold; plainSize = 15.sp
        }
        Design.ONEUI -> {
            bg = cs.surfaceContainer; fg = cs.onSurface; plainColor = cs.onSurfaceVariant
            shape = RoundedCornerShape(26.dp); pad = PaddingValues(24.dp, 22.dp)
            titleSize = 24.sp; titleWeight = FontWeight.Bold; plainSize = 15.sp
        }
        Design.EXPRESSIVE -> {
            bg = when (tone) { ProtoTone.OFF -> cs.surfaceContainerHigh; ProtoTone.WARN -> cs.tertiaryContainer; else -> cs.primaryContainer }
            fg = when (tone) { ProtoTone.OFF -> cs.onSurface; ProtoTone.WARN -> cs.onTertiaryContainer; else -> cs.onPrimaryContainer }
            plainColor = fg.copy(alpha = .85f); shape = RoundedCornerShape(32.dp); pad = PaddingValues(22.dp)
            titleSize = 28.sp; titleWeight = FontWeight.Medium; plainSize = 15.sp
        }
    }
    Column(modifier.fillMaxWidth().background(bg, shape).padding(pad)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            HeroIcon(icon, tone, accent, dark)
            Spacer(Modifier.weight(1f))
            if (control != null && design == Design.APPLE) {
                // `.hero-top` is 44px high (the icon); the switch's 48dp touch box must not make
                // the row taller, and the inline `.hero-ctl` span sits it ~1.5px above centre.
                Box(Modifier.height(44.dp), contentAlignment = Alignment.Center) {
                    Box(Modifier.wrapContentSize(unbounded = true).offset(y = (-1.5).dp)) { control() }
                }
            } else if (control != null && design != Design.ONEUI) control()
        }
        Text(
            title, fontSize = titleSize, fontWeight = titleWeight, color = fg,
            // One UI's `.hero-t` has no line-height, so the browser's `normal` (~1.33em) applies:
            // with 1.2 the card came out ~4dp shorter than the prototype.
            lineHeight = titleSize * (when (design) { Design.ONEUI -> 1.333f; Design.EXPRESSIVE -> 1.4f; else -> 1.2f }),  // Expressive inherits the page's 1.4
            // Apple: the inline `.hero-ctl` makes `.hero-top` ~4dp taller than the icon.
            modifier = Modifier.padding(top = when (design) { Design.ONEUI -> 14.dp; Design.EXPRESSIVE -> 16.dp; Design.APPLE -> if (control != null) 16.dp else 12.dp; else -> 12.dp }, bottom = if (design == Design.ONEUI || design == Design.EXPRESSIVE) 4.dp else 2.dp)
        )
        Text(plain, fontSize = plainSize, lineHeight = plainSize * 1.4f, color = plainColor)
        if (extra != null) extra(fg)
        if (actions != null) {
            Row(Modifier.fillMaxWidth().padding(top = if (design == Design.APPLE) 14.dp else 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), content = actions)
        }
    }
}

@Composable
private fun HeroIcon(icon: ImageVector, tone: ProtoTone, accent: Color, dark: Boolean) {
    val cs = MaterialTheme.colorScheme
    val off = tone == ProtoTone.OFF
    when (LocalDesign.current) {
        Design.BENTO -> Box(Modifier.size(42.dp).background(if (off) cs.surfaceVariant else Color.White.copy(.2f), RoundedCornerShape(14.dp)), contentAlignment = Alignment.Center) {
            Icon(icon, null, Modifier.size(22.dp), tint = if (off) cs.onSurfaceVariant else Color.White)
        }
        Design.APPLE -> {
            val c = when (tone) { ProtoTone.OFF -> Color(0xFF8E8E93); ProtoTone.WARN -> Color(0xFFFF9500); else -> Color(if (dark) 0xFF30D158 else 0xFF34C759) }
            Box(Modifier.size(44.dp).background(c, RoundedCornerShape(12.dp)), contentAlignment = Alignment.Center) {
                Icon(icon, null, Modifier.size(26.dp), tint = Color.White)
            }
        }
        Design.ONEUI -> {
            val (bg, fg) = when (tone) {
                ProtoTone.OK -> Color(if (dark) 0xFF10301C else 0xFFE3F6EA) to moe.shizuku.manager.ui.theme.LocalDesignColors.current.good
                ProtoTone.OFF -> cs.secondaryContainer to cs.onSurfaceVariant
                ProtoTone.WARN -> cs.primaryContainer to cs.primary
            }
            Box(Modifier.size(52.dp).background(bg, CircleShape), contentAlignment = Alignment.Center) {
                Icon(icon, null, Modifier.size(28.dp), tint = fg)
            }
        }
        Design.EXPRESSIVE -> Box(
            Modifier.size(60.dp).clip(CookieShape).background(if (off) cs.outline else cs.primary),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, null, Modifier.size(28.dp), tint = if (off) cs.background else cs.onPrimary)
        }
    }
}

/** The 12-scallop "cookie" from expressive.css (`.hero-ic` clip-path), scaled to the box. */
private val CookieShape: Shape = androidx.compose.foundation.shape.GenericShape { size, _ ->
    val pts = floatArrayOf(
        30f, 0f, 36.7f, 4.6f, 44.8f, 4.2f, 48.4f, 11.5f, 55.7f, 15.1f, 55.3f, 23.2f, 60f, 30f,
        55.4f, 36.7f, 55.8f, 44.8f, 48.5f, 48.4f, 44.9f, 55.7f, 36.8f, 55.3f, 30f, 60f,
        23.3f, 55.4f, 15.2f, 55.8f, 11.6f, 48.5f, 4.3f, 44.9f, 4.7f, 36.8f, 0f, 30f,
        4.6f, 23.3f, 4.2f, 15.2f, 11.5f, 11.6f, 15.1f, 4.3f, 23.2f, 4.7f
    )
    val sx = size.width / 60f
    val sy = size.height / 60f
    moveTo(pts[0] * sx, pts[1] * sy)
    var i = 2
    while (i < pts.size) { lineTo(pts[i] * sx, pts[i + 1] * sy); i += 2 }
    close()
}

/* ---------- Labs tiles: `.tiles` / `.tile` ---------- */

data class ProtoTileItem(
    val icon: ImageVector,
    val name: String,
    val plain: String,
    /** The app's own "this feature is doing something" dot, on the icon's corner. */
    val active: Boolean = false,
    val key: String = name,
    /** Put before the tile's clickable: on a TV, where the focus lands coming back. */
    val focus: Modifier = Modifier,
    val onClick: () -> Unit,
)

@Composable
fun ProtoTiles(items: List<ProtoTileItem>, modifier: Modifier = Modifier) {
    val design = LocalDesign.current
    val gap = if (design == Design.EXPRESSIVE) 8.dp else 10.dp
    Column(modifier.fillMaxWidth().padding(start = ProtoSpace.side(), end = ProtoSpace.side(), bottom = ProtoSpace.gap()), verticalArrangement = Arrangement.spacedBy(gap)) {
        var i = 0
        while (i < items.size) {
            // Bento: the first tile spans both columns (the Hiding tile).
            if (design == Design.BENTO && i == 0) {
                ProtoTile(items[0], 0, Modifier.fillMaxWidth())
                i += 1
                continue
            }
            Row(horizontalArrangement = Arrangement.spacedBy(gap), modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max)) {
                ProtoTile(items[i], i, Modifier.weight(1f).fillMaxHeight())
                if (i + 1 < items.size) ProtoTile(items[i + 1], i + 1, Modifier.weight(1f).fillMaxHeight())
                else Spacer(Modifier.weight(1f))
            }
            i += 2
        }
    }
}

@Composable
private fun ProtoTile(item: ProtoTileItem, index: Int, modifier: Modifier) {
    val cs = MaterialTheme.colorScheme
    val dc = moe.shizuku.manager.ui.theme.LocalDesignColors.current
    val design = LocalDesign.current
    val dark = isDark()
    val n = index + 1 // CSS nth-child is 1-based
    val shape: Shape
    val bg: Color
    val pad: Dp
    var titleColor = cs.onSurface
    var smallColor = cs.onSurfaceVariant
    when (design) {
        Design.BENTO -> {
            shape = RoundedCornerShape(24.dp); pad = 16.dp
            bg = if (n == 1) dc.hide else cs.surfaceContainer
            if (n == 1) { titleColor = Color.White; smallColor = Color.White.copy(.85f) }
        }
        Design.APPLE -> { shape = RoundedCornerShape(14.dp); pad = 14.dp; bg = cs.surfaceContainer }
        Design.ONEUI -> { shape = RoundedCornerShape(26.dp); pad = 18.dp; bg = cs.surfaceContainer }
        Design.EXPRESSIVE -> {
            shape = when (n % 3) { 1 -> RoundedCornerShape(28.dp, 28.dp, 28.dp, 8.dp); 2 -> RoundedCornerShape(8.dp, 28.dp, 28.dp, 28.dp); else -> RoundedCornerShape(24.dp) }
            pad = 16.dp; bg = if (dark) cs.surfaceContainer else cs.surfaceContainerLow
        }
    }
    Column(
        modifier.then(item.focus).clip(shape).background(bg).clickable(onClick = item.onClick).padding(pad),
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Box {
            TileIcon(item.icon, n)
            if (item.active) Box(
                Modifier.align(Alignment.BottomEnd).padding(bottom = 6.dp).size(10.dp)
                    .background(Color(0xFF34C759), CircleShape)
                    .border(1.5.dp, bg, CircleShape)
            )
        }
        // The prototype's tile is a <button>, so its title has the font's "normal" line height.
        val titleLh = when (design) { Design.APPLE -> 19.sp; Design.ONEUI -> 20.sp; else -> 21.sp }
        Text(item.name, fontSize = 15.sp, lineHeight = titleLh, fontWeight = FontWeight.Bold, color = titleColor)
        Text(item.plain, fontSize = 12.5.sp, lineHeight = 16.25.sp, color = smallColor)
    }
}

@Composable
private fun TileIcon(icon: ImageVector, n: Int) {
    val cs = MaterialTheme.colorScheme
    val dc = moe.shizuku.manager.ui.theme.LocalDesignColors.current
    val (size, shape, colors) = when (LocalDesign.current) {
        Design.BENTO -> Triple(34.dp, RoundedCornerShape(11.dp) as Shape, when (n) {
            1 -> Color.White.copy(.2f) to Color.White
            2 -> dc.firewallSoft to dc.firewall
            3 -> dc.autostartSoft to dc.autostart
            else -> cs.primaryContainer to cs.primary
        })
        Design.APPLE -> Triple(32.dp, RoundedCornerShape(8.dp) as Shape, when (n % 4) {
            2 -> Color(0xFFFF9500) to Color.White
            3 -> Color(0xFF5856D6) to Color.White
            0 -> Color(0xFF34C759) to Color.White
            else -> cs.primary to Color.White
        })
        Design.ONEUI -> Triple(40.dp, CircleShape as Shape, cs.primaryContainer to cs.primary)
        Design.EXPRESSIVE -> when (n % 3) {
            2 -> Triple(44.dp, RoundedCornerShape(14.dp) as Shape, cs.tertiaryContainer to cs.onTertiaryContainer)
            0 -> Triple(44.dp, RoundedCornerShape(12.dp, 22.dp, 12.dp, 22.dp) as Shape, cs.secondaryContainer to cs.onSecondaryContainer)
            else -> Triple(44.dp, CircleShape as Shape, cs.primaryContainer to cs.onPrimaryContainer)
        }
    }
    val iconSize = when (LocalDesign.current) { Design.APPLE -> 19.dp; Design.BENTO -> 19.dp; Design.ONEUI -> 22.dp; Design.EXPRESSIVE -> 22.dp }
    Box(
        Modifier.padding(bottom = if (LocalDesign.current == Design.EXPRESSIVE) 8.dp else 6.dp).size(size).background(colors.first, shape),
        contentAlignment = Alignment.Center
    ) { Icon(icon, null, Modifier.size(iconSize), tint = colors.second) }
}

/* ---------- buttons: `.btn` ---------- */

enum class ProtoBtnKind { TONAL, PRIMARY, DANGER, TEXT }

@Composable
fun ProtoButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    kind: ProtoBtnKind = ProtoBtnKind.TONAL,
    icon: ImageVector? = null,
    small: Boolean = false,
    /** A larger minimum height, e.g. Bento's `.note .btn{min-height:34px}`. */
    minHeight: Dp? = null,
    enabled: Boolean = true,
    /** Bento/Expressive buttons on a coloured hero use a translucent white fill. */
    onColor: Boolean = false,
    /** `.btn.danger` on a text button: red text. */
    danger: Boolean = false,
    /** Inside a sheet (`.sheet .btn`): Apple 17px text; [minHeight] then also holds for text buttons. */
    sheet: Boolean = false,
    /** An icon colour of its own, e.g. `.note.stopnote svg{color:var(--warn)}` on the Start button. */
    iconTint: Color? = null,
    /** `<i class="spin">`: a turning ring in place of the icon, for work still running (Starting via...). */
    spinner: Boolean = false,
) {
    val cs = MaterialTheme.colorScheme
    val design = LocalDesign.current
    val (shape, minH, padH, size0, weight0) = when (design) {
        Design.BENTO -> BtnSpec(RoundedCornerShape(14.dp), if (small) 32.dp else 42.dp, if (small) 14.dp else 16.dp, if (small) 13.sp else 14.sp, FontWeight.Bold)
        Design.APPLE -> BtnSpec(RoundedCornerShape(99.dp), if (small) 30.dp else 44.dp, if (small) 15.dp else 20.dp, 15.sp, if (small) FontWeight.SemiBold else FontWeight.SemiBold)
        Design.ONEUI -> BtnSpec(RoundedCornerShape(99.dp), if (small) 36.dp else 46.dp, if (small) 16.dp else 22.dp, if (small) 14.sp else 15.sp, FontWeight.SemiBold)
        Design.EXPRESSIVE -> BtnSpec(RoundedCornerShape(99.dp), if (small) 36.dp else 40.dp, if (small) 16.dp else 20.dp, 14.sp, FontWeight.Medium)
    }
    // Apple `.btn.text` is regular weight; `.sheet .btn` is 17px.
    val size = if (sheet && design == Design.APPLE) 17.sp else size0
    val weight = if (kind == ProtoBtnKind.TEXT && design == Design.APPLE) FontWeight.Normal else weight0
    val (bg, fg) = when {
        kind == ProtoBtnKind.TEXT -> Color.Transparent to (if (danger) cs.error else if (design == Design.ONEUI) cs.onPrimaryContainer else cs.primary)
        onColor && design == Design.BENTO -> (if (kind == ProtoBtnKind.DANGER) Color.Black.copy(.35f) else Color.White.copy(.2f)) to (if (kind == ProtoBtnKind.DANGER) Color(0xFFFFB4AB) else Color.White)
        kind == ProtoBtnKind.PRIMARY -> cs.primary to cs.onPrimary
        kind == ProtoBtnKind.DANGER -> when (design) {
            Design.EXPRESSIVE -> cs.errorContainer to cs.onErrorContainer
            Design.ONEUI -> cs.secondaryContainer to cs.error
            else -> cs.error.copy(alpha = .12f) to cs.error
        }
        else -> when (design) {
            Design.BENTO -> cs.primaryContainer to cs.primary
            Design.APPLE -> cs.primary.copy(alpha = if (isDark()) .2f else .12f) to cs.primary
            Design.ONEUI -> cs.secondaryContainer to cs.onSurface
            Design.EXPRESSIVE -> cs.secondaryContainer to cs.onSecondaryContainer
        }
    }
    Row(
        modifier
            .heightIn(min = if (kind == ProtoBtnKind.TEXT) (if (sheet) minHeight ?: 0.dp else 0.dp) else maxOf(minH, minHeight ?: 0.dp))
            // `.btn.disabled{opacity:.4}`: the whole button fades, fill included.
            .alpha(if (enabled) 1f else .4f)
            .clip(shape)
            .background(bg)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = if (kind == ProtoBtnKind.TEXT) 8.dp else padH, vertical = if (kind == ProtoBtnKind.TEXT) 6.dp else 0.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)
    ) {
        val a = 1f
        if (spinner) androidx.compose.material3.CircularProgressIndicator(Modifier.size(15.dp), color = fg, strokeWidth = 2.dp)
        else if (icon != null) Icon(icon, null, Modifier.size(17.dp), tint = (iconTint ?: fg).let { it.copy(alpha = it.alpha * a) })
        // One line, never cut at a word: a long label on a narrow phone (ColorOS wide font) steps down
        // in size first, then ends in an ellipsis. "Manage bookmarks" used to show as "Manage".
        Text(
            label, fontWeight = weight, color = fg.copy(alpha = fg.alpha * a), maxLines = 1, softWrap = false,
            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
            style = androidx.compose.ui.text.TextStyle(fontSize = size),
            autoSize = androidx.compose.foundation.text.TextAutoSize.StepBased(minFontSize = 11.sp, maxFontSize = size, stepSize = 0.5.sp)
        )
    }
}

private data class BtnSpec(val shape: Shape, val minH: Dp, val padH: Dp, val size: TextUnit, val weight: FontWeight)

/* ---------- "N blocked · Bulk actions" line ---------- */

@Composable
fun ProtoCountLine(text: String, action: String?, onAction: () -> Unit, modifier: Modifier = Modifier) {
    val cs = MaterialTheme.colorScheme
    // Apple's `.btn.text.sm` is a 15pt regular link with 6/8 padding (`.segr` gap 2); the others stay small.
    val apple = LocalDesign.current == Design.APPLE
    // `.segr` sits in `.segwrap`: One UI's wrap is padded 12px, Apple's isn't padded at all.
    val start = when (LocalDesign.current) { Design.ONEUI -> 12.dp; Design.APPLE, Design.EXPRESSIVE -> 0.dp; else -> 4.dp }
    Row(modifier.fillMaxWidth().padding(horizontal = start).padding(top = if (LocalDesign.current == Design.EXPRESSIVE) 2.dp else 0.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(if (apple) 2.dp else 10.dp)) {
        Text(text, fontSize = 12.5.sp, color = cs.onSurfaceVariant)
        if (action != null) Text(
            action, fontSize = if (apple) 15.sp else 12.5.sp,
            fontWeight = if (apple) FontWeight.Normal else FontWeight.SemiBold,
            color = if (LocalDesign.current == Design.ONEUI) cs.onPrimaryContainer else cs.primary,
            modifier = Modifier.clip(RoundedCornerShape(6.dp)).clickable(onClick = onAction)
                .padding(horizontal = if (apple) 8.dp else 2.dp, vertical = when { apple -> 6.dp; LocalDesign.current == Design.ONEUI -> 5.5.dp; else -> 4.dp })  // One UI's `.btn.sm` is taller: list card was 3dp high
        )
    }
}
