package moe.shizuku.manager.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** One tile of [ProtoQsMock]. [target]: the tile this screen is about (dashed ring, tappable). */
data class QsMockTile(
    val icon: ImageVector,
    val label: String,
    val sub: String,
    val on: Boolean = false,
    val target: Boolean = false,
    /** `.sht-na`: greyed out, the ring dotted. */
    val dim: Boolean = false,
    val onClick: (() -> Unit)? = null,
    /** Text in place of the icon, like the network mode tile's "P5G" (`.nmtag`). */
    val tag: String? = null,
)

private val ShadeBg = Color(0xFF1B1B1F)
private val TileBg = Color(0xFF2B2A30)
private val TileFg = Color(0xFFE6E1E9)
private val OnBg = Color(0xFFA8C7FA)
private val OnFg = Color(0xFF062E6F)
private val Ring = Color(0x99A8C7FA)

/**
 * `.qsmock`: a slice of the quick settings shade, the same dark panel in every design and theme
 * (it is the system's shade, not ours), with the tile a screen is about ringed. 2 columns, gap 8.
 */
@Composable
fun ProtoQsMock(tiles: List<QsMockTile>, caption: String?) {
    Column(
        Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp)
            .clip(RoundedCornerShape(24.dp)).background(ShadeBg).padding(16.dp)
    ) {
        tiles.chunked(2).forEachIndexed { i, pair ->
            if (i > 0) Spacer(Modifier.size(8.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                pair.forEach { QsTile(it, Modifier.weight(1f)) }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        }
        if (caption != null) Text(
            caption, fontSize = 12.sp, color = TileFg.copy(alpha = .7f), textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(top = 12.dp)
        )
    }
}

@Composable
private fun QsTile(t: QsMockTile, modifier: Modifier) {
    val shape = RoundedCornerShape(18.dp)
    val fg = if (t.on) OnFg else TileFg
    // `opacity` dims the whole tile, ring included.
    var m = modifier.alpha(if (t.dim) .45f else 1f)
    if (t.target) m = m.drawBehind {
        // `outline: 2px dashed; outline-offset: 3px` (dotted when greyed out).
        val grow = 4.dp.toPx()
        val w = 2.dp.toPx()
        val effect = if (t.dim) PathEffect.dashPathEffect(floatArrayOf(w, w * 1.5f)) else PathEffect.dashPathEffect(floatArrayOf(w * 3, w * 2))
        drawRoundRect(
            color = Ring, topLeft = Offset(-grow, -grow), size = Size(size.width + grow * 2, size.height + grow * 2),
            cornerRadius = CornerRadius(22.dp.toPx()), style = Stroke(width = w, pathEffect = effect)
        )
    }
    m = m.clip(shape).background(if (t.on) OnBg else TileBg)
    if (t.onClick != null) m = m.clickable(onClick = t.onClick)
    m = m.semantics { contentDescription = "${t.label}, ${t.sub}" }
    Row(m.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
        if (t.tag != null) Column(Modifier.width(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            // `.nmtag`: 10.5px bold text over a 12 x 2 bar, like upstream's bitmap tile icon.
            Text(t.tag, fontSize = 10.5.sp, lineHeight = 10.5.sp, fontWeight = FontWeight.Bold, color = fg, maxLines = 1, letterSpacing = (-0.2).sp)
            Box(Modifier.padding(top = 3.dp).size(12.dp, 2.dp).clip(RoundedCornerShape(2.dp)).background(fg))
        } else Icon(t.icon, null, Modifier.size(22.dp), tint = fg)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(t.label, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, color = fg, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(t.sub, fontSize = 11.5.sp, color = fg.copy(alpha = .75f), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}
