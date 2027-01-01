package moe.shizuku.manager.ui.component

import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.layout.heightIn
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.layout.layout
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import moe.shizuku.manager.ui.theme.Design
import moe.shizuku.manager.ui.theme.LocalDesign

/*
 * More of the prototype's shared pieces (core.js / frame.css): the stopped banner, header tool
 * buttons, chips, the selection bar and the menu sheet that a header Filter or More button opens.
 */

@Composable
private fun dark() = MaterialTheme.colorScheme.background.luminance() < 0.5f

/** `--warn` of each design's stylesheet. */
@Composable
fun protoWarn(): Color {
    val d = dark()
    return when (LocalDesign.current) {
        Design.BENTO -> if (d) Color(0xFFFFB347) else Color(0xFFB85C00)
        Design.APPLE -> if (d) Color(0xFFFF9F0A) else Color(0xFFC93400)
        Design.ONEUI -> if (d) Color(0xFFFFB35C) else Color(0xFFB35A00)
        Design.EXPRESSIVE -> if (d) Color(0xFFF7BD48) else Color(0xFF7D5700)
    }
}

/** Space under the stopped banner: Apple's `.note.stopnote` sets `margin:0 16px`, so the next block follows at once. */
@Composable
fun protoStopNoteBottom(): Dp = if (LocalDesign.current == Design.APPLE) 0.dp else ProtoSpace.gap()

/** `.note.stopnote`: "Shizuku is stopped", on every screen that needs the service. */
@Composable
fun ProtoStopNote(
    title: String,
    text: String,
    startLabel: String,
    onStart: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    val design = LocalDesign.current
    val warn = protoWarn()
    val (shape, pad) = when (design) {
        // CSS draws the 1.5px border outside the padding; Compose draws it inside, so add it.
        Design.BENTO -> RoundedCornerShape(20.dp) to PaddingValues(15.5.dp, 13.5.dp)
        Design.APPLE -> RoundedCornerShape(12.dp) to PaddingValues(16.dp, 12.dp)
        Design.ONEUI -> RoundedCornerShape(22.dp) to PaddingValues(21.5.dp, 17.5.dp)
        Design.EXPRESSIVE -> RoundedCornerShape(20.dp) to PaddingValues(17.5.dp, 15.5.dp)
    }
    val border = when (design) {
        Design.APPLE -> Modifier
        else -> Modifier.border(BorderStroke(1.5.dp, warn), shape)
    }
    val textSize = when (design) { Design.BENTO, Design.APPLE -> 13.sp; else -> 14.sp }
    Row(
        // `--card`: Expressive's light card is white, not the tonal container.
        modifier.fillMaxWidth()
            .background(if (design == Design.EXPRESSIVE && cs.background.luminance() >= .5f) cs.surfaceContainerLowest else cs.surfaceContainer, shape)
            .then(border).padding(pad),
        horizontalArrangement = Arrangement.spacedBy(if (design == Design.BENTO || design == Design.APPLE) 10.dp else 12.dp)
    ) {
        // `.note.tone-warn > svg`: the square is the warning colour in every design, Apple light included.
        Icon(ProtoIcons.stop, null, Modifier.padding(top = 1.dp).size(if (design == Design.APPLE) 17.dp else if (design == Design.BENTO) 18.dp else 20.dp), tint = warn)
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold, color = cs.onSurface, lineHeight = if (design == Design.EXPRESSIVE) (14.5f * 1.333f).sp else TextUnit.Unspecified)  // Expressive banner was 4.7dp tall
            Spacer(Modifier.height(2.dp))
            // One UI's `.note` text is the main label colour at the browser's normal line height.
            val oneUi = design == Design.ONEUI
            Text(text, fontSize = textSize, lineHeight = textSize * (if (oneUi) 1.333f else 1.4f), color = if (oneUi) cs.onSurface else cs.onSurfaceVariant)
            Row(Modifier.padding(top = 10.dp)) {
                ProtoButton(startLabel, onStart, kind = ProtoBtnKind.PRIMARY, icon = ProtoIcons.play, small = true, minHeight = if (design == Design.BENTO) 34.dp else null)
            }
        }
    }
}

/** A header tool button (`.bn-ib`, `.ap-ib`, `.ou-ib`, `.mx-ib`). */
@Composable
fun ProtoToolButton(icon: ImageVector, label: String, onClick: () -> Unit, active: Boolean = false) {
    val cs = MaterialTheme.colorScheme
    val design = LocalDesign.current
    val (size, shape, bg, fg) = when (design) {
        Design.BENTO -> Quad(40.dp, RoundedCornerShape(14.dp) as Shape, cs.surfaceContainer, cs.onSurface)
        Design.APPLE -> Quad(36.dp, CircleShape, Color.Transparent, cs.primary)
        Design.ONEUI -> Quad(44.dp, CircleShape, Color.Transparent, cs.onSurface)
        Design.EXPRESSIVE -> Quad(48.dp, CircleShape, Color.Transparent, cs.onSurface)
    }
    val iconSize = if (design == Design.APPLE) 22.dp else 24.dp
    Box(
        Modifier.size(size).clip(shape).background(bg).clickable(onClick = onClick).semantics { contentDescription = label },
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, null, Modifier.size(iconSize), tint = if (active) cs.primary else fg)
    }
}

private data class Quad<A, B, C, D>(val a: A, val b: B, val c: C, val d: D)

/** `.chip` / `.chip.on` */
@Composable
fun ProtoChip(label: String, on: Boolean, onClick: () -> Unit, enabled: Boolean = true) {
    val cs = MaterialTheme.colorScheme
    val design = LocalDesign.current
    val dc = moe.shizuku.manager.ui.theme.LocalDesignColors.current
    val shape: Shape = if (design == Design.EXPRESSIVE) RoundedCornerShape(8.dp) else RoundedCornerShape(99.dp)
    val (bg, fg, border) = when (design) {
        Design.BENTO -> Triple(if (on) cs.primary else dc.techBackground, if (on) Color.White else cs.onSurface, null)
        Design.APPLE -> Triple(if (on) cs.primary else cs.surfaceVariant, if (on) Color.White else cs.onSurface, null)
        Design.ONEUI -> Triple(if (on) cs.primary else Color.Transparent, if (on) Color.White else cs.onSurface, if (on) null else BorderStroke(1.5.dp, cs.outlineVariant))
        Design.EXPRESSIVE -> Triple(if (on) cs.secondaryContainer else Color.Transparent, if (on) cs.onSecondaryContainer else cs.onSurfaceVariant, if (on) null else BorderStroke(1.dp, cs.outlineVariant))
    }
    val (size, weight, pad) = when (design) {
        // CSS draws the chip border outside the padding (Apple's is transparent), so it is added here.
        Design.BENTO -> Triple(13.sp, FontWeight.Bold, PaddingValues(12.dp, 6.dp))
        Design.APPLE -> Triple(14.sp, FontWeight.Medium, PaddingValues(13.dp, 7.dp))
        Design.ONEUI -> Triple(14.sp, FontWeight.Medium, PaddingValues(15.5.dp, 8.5.dp))
        Design.EXPRESSIVE -> Triple(14.sp, FontWeight.Medium, PaddingValues(13.dp, 7.dp))
    }
    val a = if (enabled) 1f else .38f
    Text(
        (if (design == Design.EXPRESSIVE && on) "✓ " else "") + label,
        fontSize = size, lineHeight = size * 1.4f, fontWeight = weight, color = fg.copy(alpha = fg.alpha * a),
        modifier = Modifier
            .clip(shape)
            .background(bg.copy(alpha = bg.alpha * a))
            .then(if (border != null) Modifier.border(border, shape) else Modifier)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(pad)
    )
}

/** `.selbar`: "N selected" and the batch buttons, while a multi-select pass is on. */
@Composable
fun ProtoSelBar(count: String, modifier: Modifier = Modifier, buttons: @Composable () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val design = LocalDesign.current
    val box = when (design) {
        Design.BENTO -> Modifier.background(cs.surfaceContainer, RoundedCornerShape(20.dp)).padding(12.dp, 10.dp)
        Design.APPLE -> Modifier.padding(horizontal = 16.dp)
        Design.ONEUI -> Modifier.background(cs.surfaceContainer, RoundedCornerShape(22.dp)).padding(14.dp, 10.dp)
        Design.EXPRESSIVE -> Modifier.background(cs.surfaceContainer, RoundedCornerShape(20.dp)).padding(14.dp, 10.dp)
    }
    @OptIn(ExperimentalLayoutApi::class)
    FlowRow(
        modifier.fillMaxWidth().then(box),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.Center,
    ) {
        Text(count, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = cs.onSurface, modifier = Modifier.weight(1f).align(Alignment.CenterVertically))
        buttons()
    }
}

/** A section of a menu sheet (`.msec`): optional uppercase heading, then its content. */
@Composable
fun ProtoMenuSection(title: String? = null, top: Dp = 12.dp, content: @Composable ColumnScope.() -> Unit) {
    val cs = MaterialTheme.colorScheme
    Column(Modifier.fillMaxWidth().padding(top = top)) {
        if (title != null) Text(
            // `.mh`: 12.5px at the body's 1.4 line height, 2px margin, then the chips' 6px.
            title.uppercase(), fontSize = 12.5.sp, lineHeight = 17.5.sp, fontWeight = FontWeight.SemiBold, color = cs.onSurfaceVariant,
            letterSpacing = 0.4.sp, modifier = Modifier.padding(bottom = 8.dp)
        )
        content()
    }
}

/** `.msec .rows`: Apple puts a menu's rows on a grouped card; the others leave them bare. */
@Composable
fun ProtoMenuRows(content: @Composable ColumnScope.() -> Unit) {
    val mod = if (LocalDesign.current == Design.APPLE)
        Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(MaterialTheme.colorScheme.background).padding(horizontal = 12.dp)
    else Modifier.fillMaxWidth()
    Column(mod, content = content)
}

/**
 * `.row+.row:before` inside a menu sheet: the line above a row that follows another row. Insets
 * per design from each design's css; Expressive draws none.
 */
@Composable
fun Modifier.protoMenuSep(show: Boolean): Modifier {
    if (!show) return this
    val sep = MaterialTheme.colorScheme.outlineVariant
    val (start, end, thick) = when (LocalDesign.current) {
        Design.BENTO -> Triple(62.dp, 16.dp, 1.dp)
        Design.APPLE -> Triple(16.dp, 0.dp, 0.5.dp)
        Design.ONEUI -> Triple(24.dp, 24.dp, 1.dp)
        Design.EXPRESSIVE -> return this
    }
    return drawBehind {
        drawRect(sep, topLeft = Offset(start.toPx(), 0f), size = Size(size.width - start.toPx() - end.toPx(), thick.toPx()))
    }
}

/** `.sheet .btn` min-height per design: Apple menu 44, Expressive 52, the others the plain button. */
@Composable
fun protoSheetButtonHeight(): Dp? = when (LocalDesign.current) {
    Design.APPLE -> 44.dp
    Design.EXPRESSIVE -> 52.dp
    else -> null
}

/** The bulk sheet is a plain `.sheet` (not `.menu`): Apple `.sheet .btn` is 50 tall. */
@Composable
fun protoBulkButtonHeight(): Dp? = if (LocalDesign.current == Design.APPLE) 50.dp else protoSheetButtonHeight()

/** Chips in a wrapping row (`.chips`). */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProtoChips(content: @Composable () -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) { content() }
}

/** `.sheet.menu`: what a header Filter or More button opens. Ends with a Done button. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProtoMenuSheet(
    title: String,
    onDismiss: () -> Unit,
    plain: String? = null,
    /** Null: no Done button (a sheet closed by its X or a swipe). */
    doneLabel: String?,
    /** Content description of a round X at the title's end; null: no X. */
    closeLabel: String? = null,
    // The bulk sheet's Cancel is the last button of one `.sheet-a` stack (gap 8), not a second one.
    doneInStack: Boolean = false,
    /** Apple/Expressive bulk sheet matched to the prototype on 2026-12-22: same sizes as One UI's. */
    protoBody: Boolean = false,
    /** Title and [plain] at the page's own text size in every design; the Done button keeps its size. */
    bodyText: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val design = LocalDesign.current
    val d = dark()
    // One UI matched to the prototype on 2026-12-12 (h3 and `.sp` at the 1.4 body line height,
    // `.sp` at the 16px body size); the other designs keep their values until their own pass.
    val oneUi = design == Design.ONEUI || protoBody || bodyText
    // `.sheet h3` and `.sp` inherit `.phone` font-size and letter-spacing (Bento 15px; Apple 17px, -.2px).
    val bodySp = when (design) { Design.BENTO -> 15f; Design.APPLE -> 17f; else -> 16f }
    val track = if ((protoBody || bodyText) && design == Design.APPLE) (-0.2).sp else TextUnit.Unspecified
    val state = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val (shape, outer, bg) = when (design) {
        Design.BENTO -> Triple(RoundedCornerShape(28.dp) as Shape, PaddingValues(8.dp), cs.surfaceContainer)
        Design.APPLE -> Triple(RoundedCornerShape(12.dp, 12.dp, 0.dp, 0.dp), PaddingValues(0.dp), cs.surfaceContainer)
        Design.ONEUI -> Triple(RoundedCornerShape(26.dp), PaddingValues(10.dp), cs.surfaceContainer)
        Design.EXPRESSIVE -> Triple(RoundedCornerShape(28.dp, 28.dp, 0.dp, 0.dp), PaddingValues(0.dp), if (d) cs.surfaceContainer else cs.surfaceContainerLow)
    }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = state,
        containerColor = Color.Transparent,
        contentColor = cs.onSurface,
        tonalElevation = 0.dp,
        shape = RoundedCornerShape(0.dp),
        dragHandle = null,
        scrimColor = Color.Black.copy(alpha = .35f),
        // The prototype's sheet sits over the home-indicator area (bottom 8/10/0); its own
        // bottom padding keeps Done clear of the gesture bar.
        contentWindowInsets = { WindowInsets(0) },
    ) {
        val navBottom = with(LocalDensity.current) { WindowInsets.navigationBars.getBottom(this).toDp() }
        val base = if (design == Design.ONEUI) 20.dp else 34.dp
        // `.sheet.menu{max-height:82%}`: a long list (DNS presets) scrolls inside, the scrim stays visible above.
        val maxH = (LocalConfiguration.current.screenHeightDp * 0.82f).dp
        Column(
            Modifier
                .padding(outer)
                .heightIn(max = maxH)
                .fillMaxWidth()
                .clip(shape)
                .background(bg)
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, top = 10.dp, bottom = maxOf(base, navBottom))
        ) {
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                Box(Modifier.width(36.dp).height(5.dp).clip(RoundedCornerShape(3.dp)).background(cs.onSurfaceVariant.copy(alpha = .6f * .6f)))
            }
            Spacer(Modifier.height(8.dp))
            // Existing sheets (no X) keep their title exactly as before; only an X sheet wraps it in a Row.
            if (closeLabel == null) Text(
                title, fontSize = 18.sp, lineHeight = if (oneUi) 25.2.sp else TextUnit.Unspecified, fontWeight = FontWeight.Bold,
                letterSpacing = track, color = cs.onSurface, modifier = Modifier.padding(top = if (oneUi) 0.dp else 6.dp, bottom = 4.dp)
            ) else Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    title, fontSize = 18.sp, lineHeight = if (oneUi) 25.2.sp else TextUnit.Unspecified, fontWeight = FontWeight.Bold,
                    color = cs.onSurface, modifier = Modifier.weight(1f).padding(top = if (oneUi) 0.dp else 6.dp, bottom = 4.dp)
                )
                Box(
                    Modifier.size(32.dp).clip(CircleShape).background(cs.surfaceVariant)
                        .clickable(onClick = onDismiss).semantics { contentDescription = closeLabel },
                    contentAlignment = Alignment.Center
                ) { Icon(ProtoIcons.x, null, Modifier.size(16.dp), tint = cs.onSurfaceVariant) }
            }
            if (plain != null) Text(
                plain, fontSize = if (oneUi) bodySp.sp else 14.sp, lineHeight = if (oneUi) (bodySp * 1.4f).sp else 19.sp,
                letterSpacing = track, color = cs.onSurfaceVariant, modifier = Modifier.padding(bottom = if (oneUi) 0.dp else 4.dp)
            )
            content()
            if (doneLabel != null) Column(Modifier.fillMaxWidth().padding(top = if (doneInStack && oneUi) 8.dp else 16.dp)) {
                ProtoButton(doneLabel, onDismiss, Modifier.fillMaxWidth(), kind = ProtoBtnKind.TEXT, minHeight = if (protoBody) protoBulkButtonHeight() else protoSheetButtonHeight(), sheet = true)
            }
        }
    }
}

/** A clickable inline link in a row's plain line (`.proclink`). */
@Composable
fun ProtoLink(text: String, onClick: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val design = LocalDesign.current
    // The prototype's `.proclink` sits in the row's plain line (`.rp`): same size and line height.
    val size = when (design) { Design.BENTO, Design.APPLE -> 13.sp; Design.ONEUI -> 13.5.sp; Design.EXPRESSIVE -> 14.sp }
    Text(
        text,
        fontSize = size,
        lineHeight = size * (if (design == Design.APPLE) 1.35f else 1.4f),
        color = cs.onSurfaceVariant,
        modifier = Modifier.padding(top = 2.dp).clip(RoundedCornerShape(6.dp)).clickable(onClick = onClick)
    )
}

/**
 * One UI's confirm dialog (`.dialog` + `.dlg-a` in oneui.css): a card held 14 dp above the bottom
 * and 10 dp from the sides, radius 26, h3 at 20 sp, body at 14 sp, and two equal text buttons
 * split by a 1 dp line. The confirm button is red when [danger].
 */
@Composable
fun ProtoAlert(
    title: String,
    text: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    dismissLabel: String,
    onDismiss: () -> Unit,
    danger: Boolean = false,
    /** Off greys the confirm button, e.g. while a typed value is out of range. */
    confirmEnabled: Boolean = true,
    /** Anything between the body and the buttons, e.g. the Custom grace number field. */
    content: (@Composable ColumnScope.() -> Unit)? = null,
) {
    val cs = MaterialTheme.colorScheme
    androidx.compose.ui.window.Dialog(
        onDismissRequest = onDismiss,
        properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false),
    ) {
        val navBottom = with(LocalDensity.current) { WindowInsets.navigationBars.getBottom(this).toDp() }
        Box(
            Modifier.fillMaxWidth().fillMaxHeight().clickable(
                interactionSource = null, indication = null, onClick = onDismiss
            ),
            contentAlignment = Alignment.BottomCenter
        ) {
            Column(
                Modifier
                    .padding(start = 10.dp, end = 10.dp, bottom = 14.dp + navBottom)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(26.dp))
                    .background(cs.surfaceContainer)
                    .clickable(interactionSource = null, indication = null) {}
                    .padding(start = 24.dp, end = 24.dp, top = 24.dp, bottom = 10.dp)
            ) {
                Text(title, fontSize = 20.sp, lineHeight = 28.sp, fontWeight = FontWeight.Bold, color = cs.onSurface, modifier = Modifier.padding(bottom = 6.dp))
                Text(text, fontSize = 14.sp, lineHeight = 19.6.sp, color = cs.onSurfaceVariant)
                content?.invoke(this)
                Row(
                    Modifier.padding(top = 16.dp).layout { m, c ->
                        // `.dlg-a` margin 0 -12px: the buttons reach 12 dp into the card's side padding.
                        val p = 12.dp.roundToPx()
                        val pl = m.measure(c.copy(minWidth = c.maxWidth + 2 * p, maxWidth = c.maxWidth + 2 * p))
                        layout(c.maxWidth, pl.height) { pl.place(-p, 0) }
                    }.height(IntrinsicSize.Min),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ProtoButton(dismissLabel, onDismiss, Modifier.weight(1f), kind = ProtoBtnKind.TEXT)
                    Box(Modifier.width(1.dp).height(34.dp).background(cs.outlineVariant))
                    ProtoButton(confirmLabel, onConfirm, Modifier.weight(1f), kind = ProtoBtnKind.TEXT, danger = danger, enabled = confirmEnabled)
                }
            }
        }
    }
}
