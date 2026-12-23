package moe.shizuku.manager.ui.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import moe.shizuku.manager.ui.component.ProtoBtnKind
import moe.shizuku.manager.ui.component.ProtoButton
import moe.shizuku.manager.ui.component.ProtoIcons
import moe.shizuku.manager.ui.theme.Design
import moe.shizuku.manager.ui.theme.LocalDesign

/*
 * Private DNS pieces the shared ProtoKit has no match for, drawn from the prototype's frame.css
 * (`.radio`, `.dialog.form`, `.fin`, `.fhint/.ferr/.fok`, `.fbtns`, `.pdprev`, `.pdhost`) and each
 * design's `.dialog` / `.dlg-a` rules.
 */

/** `.radio`: a 20 dp ring, accent ring + 10 dp dot when on. Apple: an accent check, nothing when off. */
@Composable
internal fun PdRadio(on: Boolean) {
    val cs = MaterialTheme.colorScheme
    if (LocalDesign.current == Design.APPLE) {
        Box(Modifier.padding(top = 2.dp).size(22.dp, 20.dp), contentAlignment = Alignment.Center) {
            if (on) Icon(ProtoIcons.check, null, Modifier.size(20.dp), tint = cs.primary)
        }
        return
    }
    Box(
        Modifier.padding(top = 2.dp).size(20.dp).border(2.dp, if (on) cs.primary else cs.outline, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        if (on) Box(Modifier.size(10.dp).background(cs.primary, CircleShape))
    }
}

/** `.pdhost`: the hostname in the hero, mono 600 12.5 in the hero's text colour. */
@Composable
internal fun PdHostLine(host: String, color: Color) {
    Text(
        host, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.SemiBold, fontSize = 12.5.sp,
        lineHeight = 17.5.sp, color = color, modifier = Modifier.padding(top = 6.dp)
    )
}

/** `.fin`: a label (12.5 / 600) over a 1 dp outlined field, radius 12, 15 sp text. */
@Composable
internal fun PdField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    hostname: Boolean = false,
    maxLength: Int = Int.MAX_VALUE,
    /** A number field (the kept ADB port): the number pad, and only digits are taken. */
    digits: Boolean = false,
) {
    val cs = MaterialTheme.colorScheme
    var focused by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth().padding(top = 12.dp)) {
        Text(label, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = cs.onSurfaceVariant, modifier = Modifier.padding(bottom = 5.dp))
        BasicTextField(
            value = value,
            onValueChange = { onValueChange((if (digits) it.filter(Char::isDigit) else it).take(maxLength)) },
            singleLine = true,
            textStyle = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.Medium, color = cs.onSurface),
            cursorBrush = SolidColor(cs.primary),
            keyboardOptions = if (hostname) KeyboardOptions(
                capitalization = KeyboardCapitalization.None, autoCorrectEnabled = false, keyboardType = KeyboardType.Uri
            ) else if (digits) KeyboardOptions(keyboardType = KeyboardType.Number) else KeyboardOptions.Default,
            modifier = Modifier.fillMaxWidth().onFocusChanged { focused = it.isFocused },
            decorationBox = { inner ->
                Box(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                        .border(if (focused) 2.dp else 1.dp, if (focused) cs.primary else cs.outlineVariant, RoundedCornerShape(12.dp))
                        .padding(horizontal = 12.dp, vertical = 11.dp)
                ) {
                    if (value.isEmpty()) Text(placeholder, fontSize = 15.sp, fontWeight = FontWeight.Medium, color = cs.onSurfaceVariant.copy(alpha = .6f))
                    inner()
                }
            }
        )
    }
}

enum class PdLine { HINT, ERROR, OK }

/** `.fhint` / `.ferr` / `.fok`: a 12.5 sp line under a field; ok is green with a check. */
@Composable
internal fun PdHint(text: String, kind: PdLine = PdLine.HINT) {
    val cs = MaterialTheme.colorScheme
    val color = when (kind) {
        PdLine.HINT -> cs.onSurfaceVariant
        PdLine.ERROR -> cs.error
        PdLine.OK -> Color(0xFF1E8E3E)
    }
    Row(Modifier.padding(start = 2.dp, end = 2.dp, top = 6.dp), horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
        if (kind == PdLine.OK) Icon(ProtoIcons.check, null, Modifier.size(16.dp), tint = color)
        Text(text, fontSize = 12.5.sp, lineHeight = 17.5.sp, color = color)
    }
}

/** `.pdprev`: the NextDNS hostname this phone will use, on a fill box. */
@Composable
internal fun PdPreview(label: String, host: String) {
    val cs = MaterialTheme.colorScheme
    Column(
        Modifier.fillMaxWidth().padding(top = 14.dp).clip(RoundedCornerShape(12.dp))
            .background(cs.onSurface.copy(alpha = .06f)).padding(horizontal = 12.dp, vertical = 11.dp)
    ) {
        Text(label, fontSize = 12.sp, color = cs.onSurfaceVariant)
        Text(host, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, lineHeight = 18.2.sp, color = cs.onSurface, modifier = Modifier.padding(top = 2.dp))
    }
}

/** `.fbtns`: small tonal buttons that wrap, gap 8, 12 above. */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
internal fun PdFormButtons(content: @Composable () -> Unit) {
    androidx.compose.foundation.layout.FlowRow(
        Modifier.fillMaxWidth().padding(top = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) { content() }
}

/**
 * `.dialog.form`: centred card 28 dp from the sides (Bento radius 28 pad 20, Expressive radius 28
 * pad 24 with a 24 sp regular title, Apple 300 wide radius 14 with a centred title and split
 * 44 dp buttons), One UI a bottom card (10 / 14 dp, radius 26) with split text buttons.
 * [confirmLabel] null: one Cancel button only (the picker).
 */
@Composable
internal fun PdDialog(
    title: String,
    onDismiss: () -> Unit,
    dismissLabel: String,
    confirmLabel: String? = null,
    confirmEnabled: Boolean = true,
    confirmDanger: Boolean = false,
    onConfirm: () -> Unit = {},
    /** Replaces Cancel / confirm with these, in order (the Shell tile's Copy · Open in Shell · Close). */
    buttons: List<PdBtn>? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val design = LocalDesign.current
    // decorFitsSystemWindows = false: the dialog gets IME insets, so it rises above the keyboard and
    // "Save and use" stays reachable while typing (found on the Realme, 2026-12-23).
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        val density = LocalDensity.current
        val navBottom = with(density) { WindowInsets.navigationBars.getBottom(this).toDp() }
        val imeLift = with(density) { WindowInsets.ime.getBottom(this).toDp() } - navBottom
        Box(
            Modifier.fillMaxWidth().fillMaxHeight()
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(bottom = imeLift.coerceAtLeast(0.dp))
                .clickable(interactionSource = null, indication = null, onClick = onDismiss),
            contentAlignment = if (design == Design.ONEUI) Alignment.BottomCenter else Alignment.Center
        ) {
            val (outer: Modifier, shape, bg, pad) = when (design) {
                Design.ONEUI -> Quad4(Modifier.padding(start = 10.dp, end = 10.dp, bottom = 14.dp + navBottom).fillMaxWidth(), RoundedCornerShape(26.dp), cs.surfaceContainer, PadV(24.dp, 24.dp, 24.dp, 10.dp))
                Design.APPLE -> Quad4(Modifier.width(300.dp), RoundedCornerShape(14.dp), cs.surfaceContainer, PadV(16.dp, 19.dp, 16.dp, 4.dp))
                Design.BENTO -> Quad4(Modifier.padding(horizontal = 28.dp).fillMaxWidth(), RoundedCornerShape(28.dp), cs.surfaceContainer, PadV(20.dp, 20.dp, 20.dp, 20.dp))
                Design.EXPRESSIVE -> Quad4(Modifier.padding(horizontal = 28.dp).fillMaxWidth(), RoundedCornerShape(28.dp), cs.surfaceContainerHigh, PadV(24.dp, 24.dp, 24.dp, 24.dp))
            }
            Column(
                outer.heightIn(max = 640.dp).clip(shape).background(bg)
                    .clickable(interactionSource = null, indication = null) {}
                    .padding(start = pad.s, top = pad.t, end = pad.e, bottom = pad.b)
            ) {
                val (tSize, tWeight) = when (design) {
                    Design.ONEUI -> 20.sp to FontWeight.Bold
                    Design.APPLE -> 17.sp to FontWeight.SemiBold
                    Design.EXPRESSIVE -> 24.sp to FontWeight.Normal
                    Design.BENTO -> 18.sp to FontWeight.Bold
                }
                Text(
                    title, fontSize = tSize, lineHeight = tSize * 1.333f, fontWeight = tWeight, color = cs.onSurface,
                    textAlign = if (design == Design.APPLE) TextAlign.Center else TextAlign.Start,
                    modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp)
                )
                Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())) { content() }
                if (buttons != null) PdDialogButtonList(design, buttons, pad.s)
                else PdDialogButtons(design, dismissLabel, onDismiss, confirmLabel, confirmEnabled, confirmDanger, onConfirm, pad.s)
            }
        }
    }
}

private data class PadV(val s: Dp, val t: Dp, val e: Dp, val b: Dp)
private data class Quad4<A, B, C, D>(val a: A, val b: B, val c: C, val d: D)

@Composable
private fun PdDialogButtons(
    design: Design, dismissLabel: String, onDismiss: () -> Unit,
    confirmLabel: String?, confirmEnabled: Boolean, confirmDanger: Boolean, onConfirm: () -> Unit, side: Dp,
) {
    val cs = MaterialTheme.colorScheme
    when (design) {
        Design.APPLE -> {
            // `.dlg-a`: margin 16 -16 0, a 0.5 top line; equal 44 dp buttons at 17 sp, the second semibold.
            Column(Modifier.padding(top = 16.dp).bleed(side)) {
                Box(Modifier.fillMaxWidth().height(0.5.dp).background(cs.outlineVariant))
                Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
                    AppleDlgBtn(dismissLabel, false, true, false, onDismiss, Modifier.weight(1f))
                    if (confirmLabel != null) {
                        Box(Modifier.width(0.5.dp).fillMaxHeight().background(cs.outlineVariant))
                        AppleDlgBtn(confirmLabel, true, confirmEnabled, confirmDanger, onConfirm, Modifier.weight(1f))
                    }
                }
            }
        }
        Design.ONEUI -> Row(
            Modifier.padding(top = 16.dp).bleed(12.dp).height(IntrinsicSize.Min),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ProtoButton(dismissLabel, onDismiss, Modifier.weight(1f), kind = ProtoBtnKind.TEXT)
            if (confirmLabel != null) {
                Box(Modifier.width(1.dp).height(34.dp).background(cs.outlineVariant))
                ProtoButton(confirmLabel, onConfirm, Modifier.weight(1f), kind = ProtoBtnKind.TEXT, danger = confirmDanger, enabled = confirmEnabled)
            }
        }
        else -> Row(Modifier.fillMaxWidth().padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.End)) {
            ProtoButton(dismissLabel, onDismiss, kind = ProtoBtnKind.TEXT)
            if (confirmLabel != null) ProtoButton(confirmLabel, onConfirm, kind = ProtoBtnKind.TEXT, danger = confirmDanger, enabled = confirmEnabled)
        }
    }
}

/** One dialog button for [PdDialog]'s `buttons`. [strong]: Apple's semibold last button. */
internal data class PdBtn(val label: String, val strong: Boolean = false, val danger: Boolean = false, val onClick: () -> Unit)

/**
 * A free list of dialog buttons. Apple: two sit side by side, one or three stack as full-width
 * 44 dp rows (`.dlg-a.v`); One UI: split text buttons with hairlines; Bento / Expressive: text
 * buttons at the end.
 */
@Composable
private fun PdDialogButtonList(design: Design, buttons: List<PdBtn>, side: Dp) {
    val cs = MaterialTheme.colorScheme
    when (design) {
        Design.APPLE -> Column(Modifier.padding(top = 16.dp).bleed(side)) {
            if (buttons.size == 2) {
                Box(Modifier.fillMaxWidth().height(0.5.dp).background(cs.outlineVariant))
                Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
                    buttons.forEachIndexed { i, b ->
                        if (i > 0) Box(Modifier.width(0.5.dp).fillMaxHeight().background(cs.outlineVariant))
                        AppleDlgBtn(b.label, b.strong, true, b.danger, b.onClick, Modifier.weight(1f))
                    }
                }
            } else buttons.forEach { b ->
                Box(Modifier.fillMaxWidth().height(0.5.dp).background(cs.outlineVariant))
                AppleDlgBtn(b.label, b.strong, true, b.danger, b.onClick, Modifier.fillMaxWidth())
            }
        }
        Design.ONEUI -> Row(
            Modifier.padding(top = 16.dp).bleed(12.dp).height(IntrinsicSize.Min),
            verticalAlignment = Alignment.CenterVertically
        ) {
            buttons.forEachIndexed { i, b ->
                if (i > 0) Box(Modifier.width(1.dp).height(34.dp).background(cs.outlineVariant))
                // Width follows the label (`.ou-dlg .btns` is flex: auto), so "Open in Shell" keeps one line.
                ProtoButton(b.label, b.onClick, Modifier.weight(b.label.length.coerceAtLeast(6).toFloat()), kind = ProtoBtnKind.TEXT, danger = b.danger)
            }
        }
        else -> Row(Modifier.fillMaxWidth().padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.End)) {
            buttons.forEach { b -> ProtoButton(b.label, b.onClick, kind = ProtoBtnKind.TEXT, danger = b.danger) }
        }
    }
}

@Composable
private fun AppleDlgBtn(label: String, strong: Boolean, enabled: Boolean, danger: Boolean, onClick: () -> Unit, modifier: Modifier) {
    val cs = MaterialTheme.colorScheme
    val c = (if (danger) Color(0xFFFF3B30) else cs.primary).copy(alpha = if (enabled) 1f else .38f)
    Box(modifier.heightIn(min = 44.dp).clickable(enabled = enabled, role = Role.Button, onClick = onClick), contentAlignment = Alignment.Center) {
        Text(label, fontSize = 17.sp, fontWeight = if (strong) FontWeight.SemiBold else FontWeight.Normal, color = c)
    }
}

/** Negative side margin: the child reaches [by] into the parent's padding on both sides. */
private fun Modifier.bleed(by: Dp): Modifier = layout { m, c ->
    val p = by.roundToPx()
    val pl = m.measure(c.copy(minWidth = c.maxWidth + 2 * p, maxWidth = c.maxWidth + 2 * p))
    layout(c.maxWidth, pl.height) { pl.place(-p, 0) }
}

/**
 * `.dialog .rows`: rows grouped the way each design draws `.rows`. Apple: an inset group on a fill
 * with 0.5 dp lines; Expressive: separate tinted rows 2 dp apart, 24 dp outer corners; Bento and
 * One UI: plain rows (their `.rows` matches the dialog card).
 */
@Composable
internal fun PdRows(rows: List<@Composable () -> Unit>, modifier: Modifier = Modifier) {
    val cs = MaterialTheme.colorScheme
    when (LocalDesign.current) {
        Design.APPLE -> Column(modifier.fillMaxWidth().padding(top = 8.dp).clip(RoundedCornerShape(10.dp)).background(moe.shizuku.manager.ui.component.appleFill())) {
            rows.forEachIndexed { i, r ->
                if (i > 0) Box(Modifier.padding(start = 12.dp).fillMaxWidth().height(0.5.dp).background(cs.outlineVariant))
                Box(Modifier.padding(horizontal = 12.dp)) { r() }
            }
        }
        Design.EXPRESSIVE -> Column(modifier.fillMaxWidth().padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            val bg = if (cs.background.luminance() < .5f) cs.surfaceContainer else cs.surfaceContainerLowest
            rows.forEachIndexed { i, r ->
                val top = if (i == 0) 20.dp else 4.dp
                val bottom = if (i == rows.lastIndex) 20.dp else 4.dp
                Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(top, top, bottom, bottom)).background(bg).padding(horizontal = 14.dp)) { r() }
            }
        }
        else -> Column(modifier.fillMaxWidth()) { rows.forEach { it() } }
    }
}

/** Body copy in a dialog (`.dialog p`). */
@Composable
internal fun PdDialogText(text: String, color: androidx.compose.ui.graphics.Color? = null) {
    // `.dialog p`: 14 px label2 (Apple 13 px), 6 px under it in a form.
    val apple = LocalDesign.current == Design.APPLE
    Text(
        text, fontSize = if (apple) 13.sp else 14.sp, lineHeight = if (apple) 18.sp else 19.6.sp,
        color = color ?: MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = if (apple) TextAlign.Center else TextAlign.Start,
        modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp)
    )
}
