package moe.shizuku.manager.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import moe.shizuku.manager.ui.theme.Design
import moe.shizuku.manager.ui.theme.LocalDesign

/*
 * Pieces for the long app lists (Firewall, Autostart, the hiding lists): the same `.grp .rows`
 * look as [ProtoGroup], but one LazyColumn item per row so six hundred apps stay cheap, the
 * row's small icon buttons (`.btn.icon`), and Bento's feature colours (`.f-hide/.f-fw/.f-auto`).
 */

/** One row of a group drawn as its own lazy item: corners on the first and last, separator above. */
@Composable
fun ProtoGroupSegment(first: Boolean, last: Boolean, leadInset: Boolean = true, gapAfter: Boolean = last, content: @Composable () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val design = LocalDesign.current
    val dark = cs.background.luminance() < .5f
    val side = Modifier.padding(start = ProtoSpace.side(), end = ProtoSpace.side())
    if (design == Design.EXPRESSIVE) {
        val rowBg = if (dark) cs.surfaceContainer else cs.surfaceContainerLow
        val top = if (first) 24.dp else 4.dp
        val bottom = if (last) 24.dp else 4.dp
        Box(side.fillMaxWidth().padding(top = if (first) 0.dp else 2.dp).clip(RoundedCornerShape(top, top, bottom, bottom)).background(rowBg)) { content() }
    } else {
        val (r, vpad) = when (design) {
            Design.BENTO -> 24.dp to 4.dp
            Design.APPLE -> 10.dp to 0.dp
            else -> 26.dp to 6.dp
        }
        val top = if (first) r else 0.dp
        val bottom = if (last) r else 0.dp
        val (start, end, thick) = when (design) {
            Design.BENTO -> Triple(if (leadInset) 62.dp else 16.dp, 16.dp, 1.dp)
            Design.APPLE -> Triple(if (leadInset) 60.dp else 16.dp, 0.dp, 0.5.dp)
            else -> Triple(24.dp, 24.dp, 1.dp)
        }
        val sep = cs.outlineVariant
        Box(
            side.fillMaxWidth()
                .clip(RoundedCornerShape(top, top, bottom, bottom))
                .background(cs.surfaceContainer)
                .padding(top = if (first) vpad else 0.dp, bottom = if (last) vpad else 0.dp)
                .drawBehind {
                    if (!first) drawRect(sep, topLeft = Offset(start.toPx(), 0f), size = size.copy(width = size.width - start.toPx() - end.toPx(), height = thick.toPx()))
                }
        ) { content() }
    }
    if (gapAfter) Spacer(Modifier.height(ProtoSpace.gap()))
}

/** `.grp .foot`: the line under a group, with the page gap after it. */
@Composable
fun ProtoGroupFoot(text: String) {
    val design = LocalDesign.current
    val side = when (design) { Design.BENTO -> 4.dp; Design.APPLE -> 16.dp; Design.ONEUI -> 24.dp; Design.EXPRESSIVE -> 8.dp }
    Text(
        text, fontSize = if (design == Design.BENTO) 12.5.sp else 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = ProtoSpace.side() + side, end = ProtoSpace.side() + side, top = 8.dp, bottom = ProtoSpace.gap())
    )
}

/** A group whose rows are lazy items. [foot] goes under the last row. */
fun <T> LazyListScope.protoGroupItems(
    items: List<T>,
    key: (T) -> Any,
    foot: String? = null,
    footKey: String = "group-foot",
    leadInset: Boolean = true,
    row: @Composable (T) -> Unit,
) {
    itemsIndexed(items, key = { _, it -> key(it) }) { i, item ->
        ProtoGroupSegment(first = i == 0, last = i == items.lastIndex, leadInset = leadInset, gapAfter = i == items.lastIndex && foot == null) { row(item) }
    }
    if (foot != null) item(footKey) { ProtoGroupFoot(foot) }
}

/** `.empty`: the line a list shows in its group when nothing matches. */
@Composable
fun ProtoEmpty(text: String) {
    Text(
        text, fontSize = 14.sp, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 28.dp)
    )
}

/**
 * One UI's `.rc:has(.sw):before`: a 1 x 28 hairline (margin-right 4) before a row's actions when
 * they end in a switch. The other designs draw nothing.
 */
@Composable
fun ProtoSwitchDivider() {
    if (LocalDesign.current != Design.ONEUI) return
    Box(Modifier.padding(end = 4.dp).width(1.dp).height(28.dp).background(MaterialTheme.colorScheme.outlineVariant))
}

/**
 * `.btn.icon`: a row's small icon button in the accent colour (One UI: its accent text colour).
 * [dim] is the app's own off state (an unpinned pin), which the prototype doesn't draw.
 */
@Composable
fun ProtoIconButton(icon: ImageVector, label: String, onClick: () -> Unit, enabled: Boolean = true, dim: Boolean = false) {
    val cs = MaterialTheme.colorScheme
    val tint = if (LocalDesign.current == Design.ONEUI) cs.onPrimaryContainer else cs.primary
    val a = when { !enabled -> .38f; dim -> .55f; else -> 1f }
    Box(
        Modifier.clip(CircleShape).clickable(enabled = enabled, onClickLabel = label, role = Role.Button, onClick = onClick).padding(6.dp)
    ) {
        Icon(icon, label, Modifier.size(17.dp), tint = tint.copy(alpha = a))
    }
}

/**
 * Bento's `.f-hide` / `.f-fw` / `.f-auto`: a feature page takes the feature's colour as its accent
 * (switches, segments, buttons, links). The other designs keep their own accent.
 */
@Composable
fun ProtoFeatureTheme(accent: Color, soft: Color, content: @Composable () -> Unit) {
    if (LocalDesign.current != Design.BENTO) {
        content(); return
    }
    val cs = MaterialTheme.colorScheme
    MaterialTheme(
        colorScheme = cs.copy(primary = accent, primaryContainer = soft, onPrimaryContainer = accent),
        typography = MaterialTheme.typography,
        shapes = MaterialTheme.shapes,
        content = content
    )
}
