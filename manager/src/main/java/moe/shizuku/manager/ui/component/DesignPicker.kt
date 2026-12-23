package moe.shizuku.manager.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import moe.shizuku.manager.ui.theme.Design
import moe.shizuku.manager.ui.theme.LocalDesign
import moe.shizuku.manager.ui.theme.designColorScheme

/**
 * The four designs as cards, two to a row, each with a small drawing of itself. Tapping one
 * switches the whole app at once; nothing restarts.
 */
@Composable
fun DesignPicker(modifier: Modifier = Modifier) {
    val current = LocalDesign.current
    Column(
        modifier = modifier.selectableGroup(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Design.entries.chunked(2).forEach { pair ->
            Row(
                modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                pair.forEach { design ->
                    DesignCard(
                        design = design,
                        selected = design == current,
                        modifier = Modifier.weight(1f).fillMaxHeight()
                    )
                }
            }
        }
    }
}

@Composable
private fun DesignCard(design: Design, selected: Boolean, modifier: Modifier) {
    val scheme = MaterialTheme.colorScheme
    val shape = MaterialTheme.shapes.large
    Column(
        modifier = modifier
            .clip(shape)
            .background(scheme.surfaceContainer)
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) scheme.primary else scheme.outlineVariant.copy(alpha = 0.6f),
                shape = shape
            )
            .selectable(selected = selected, role = Role.RadioButton) { Design.save(design) }
            .padding(12.dp)
    ) {
        DesignPreview(design)
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(design.labelRes),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
            if (selected) {
                Icon(
                    Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = scheme.primary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
        Text(
            stringResource(design.summaryRes),
            style = MaterialTheme.typography.bodySmall,
            color = scheme.onSurfaceVariant
        )
    }
}

/** A small drawing of the design: its page colour, two of its cards and its bottom bar. */
@Composable
private fun DesignPreview(design: Design) {
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val palette = designColorScheme(design, dark)
    // Material Expressive follows the user's colours, so its drawing uses the baseline ones.
    val page = palette?.background ?: if (dark) Color(0xFF141218) else Color(0xFFFEF7FF)
    val card = palette?.surfaceContainer ?: if (dark) Color(0xFF211F26) else Color(0xFFF3EDF7)
    val accent = palette?.primary ?: if (dark) Color(0xFFD0BCFF) else Color(0xFF6750A4)
    val radius: Dp = when (design) {
        Design.BENTO -> 10.dp
        Design.APPLE -> 5.dp
        Design.ONEUI -> 12.dp
        Design.EXPRESSIVE -> 10.dp
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(92.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(page)
            .padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        when (design) {
            Design.BENTO -> {
                // Tiles: one wide, two half.
                Box(Modifier.fillMaxWidth().height(24.dp).background(card, RoundedCornerShape(radius))) {
                    Box(Modifier.padding(6.dp).size(8.dp).background(accent, CircleShape))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    Box(Modifier.weight(1f).height(20.dp).background(Color(0xFFFF8A3D).copy(alpha = 0.35f), RoundedCornerShape(radius)))
                    Box(Modifier.weight(1f).height(20.dp).background(Color(0xFF14B8A6).copy(alpha = 0.35f), RoundedCornerShape(radius)))
                }
            }
            Design.ONEUI -> {
                // The tall header: a big title low on the page.
                Spacer(Modifier.height(10.dp))
                Box(Modifier.width(54.dp).height(9.dp).background(accent.copy(alpha = 0.8f), RoundedCornerShape(3.dp)))
                Box(Modifier.fillMaxWidth().height(24.dp).background(card, RoundedCornerShape(radius)))
            }
            else -> {
                // A large title over a grouped list.
                Box(Modifier.width(44.dp).height(8.dp).background(accent.copy(alpha = 0.8f), RoundedCornerShape(3.dp)))
                Box(Modifier.fillMaxWidth().height(14.dp).background(card, RoundedCornerShape(radius)))
                Box(Modifier.fillMaxWidth().height(14.dp).background(card, RoundedCornerShape(radius)))
            }
        }
        Spacer(Modifier.weight(1f))
        PreviewBar(design, card, accent)
    }
}

@Composable
private fun PreviewBar(design: Design, card: Color, accent: Color) {
    when (design) {
        Design.BENTO -> Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
            Row(
                Modifier.background(Color(0xEB14161A), RoundedCornerShape(7.dp)).padding(3.dp),
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Box(Modifier.width(18.dp).height(8.dp).background(Color.White, RoundedCornerShape(3.dp)))
                repeat(3) { Box(Modifier.size(8.dp).background(Color.White.copy(alpha = 0.4f), CircleShape)) }
            }
        }
        Design.ONEUI -> Row(
            Modifier.fillMaxWidth().background(card, RoundedCornerShape(8.dp)).padding(3.dp),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            repeat(4) { i -> Box(Modifier.width(14.dp).height(6.dp).background(if (i == 0) accent.copy(alpha = 0.3f) else Color.Transparent, CircleShape)) }
        }
        else -> Row(
            Modifier.fillMaxWidth().background(card).padding(vertical = 3.dp),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            repeat(4) { i ->
                Box(
                    Modifier
                        .width(if (design == Design.EXPRESSIVE && i == 0) 16.dp else 7.dp)
                        .height(7.dp)
                        .background(if (i == 0) accent else accent.copy(alpha = 0.25f), CircleShape)
                )
            }
        }
    }
}
