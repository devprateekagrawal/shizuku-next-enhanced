package moe.shizuku.manager.ui.component

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchColors
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.semantics
import moe.shizuku.manager.ui.theme.Design
import moe.shizuku.manager.ui.theme.LocalDesign
import moe.shizuku.manager.ui.theme.LocalDesignColors
import moe.shizuku.manager.ui.theme.LocalTelevision
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.getValue
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp

/**
 * The switch this app uses everywhere.
 *
 * Each design draws the switch from its prototype (`.sw`), so no screen can end up with a switch
 * that looks different from the rest, and changing the treatment is one edit. [colors] is kept
 * for the call sites written against Material 3's switch and is not used.
 *
 * The parameters are named exactly as Material 3's are, which is what makes it a drop-in
 * replacement for the call sites it was introduced for.
 *
 * [focusableWhenDisabled] is for a TV, where a disabled Material 3 switch stops taking focus.
 * Where a switch is disabled only for a moment - while the change it just asked for is running -
 * the focus on it was dropped the moment it was pressed, and nothing held it afterwards. With
 * this, on a TV the switch is one focus target whether it is enabled or not, and while it is
 * disabled OK does nothing. Off a TV it changes nothing.
 */
@Composable
fun ExpressiveSwitch(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    focusableWhenDisabled: Boolean = false,
    colors: SwitchColors = SwitchDefaults.colors(),
    /**
     * Drawn on a coloured card: Bento's hero (`.hero .sw`, white see-through track) and One UI's
     * On bar (`.ou-master.on .sw`). The other designs ignore it.
     */
    onAccent: Boolean = false,
) {
    val steadyFocus = focusableWhenDisabled && onCheckedChange != null && LocalTelevision.current
    val design = LocalDesign.current
    run {
        // Every design draws its own switch, the one in its prototype (Expressive too: its
        // `.sw` has a small plain off thumb, not Material's thumb with a "-" icon).
        val interactions = remember { MutableInteractionSource() }
        val clickable = if (onCheckedChange != null) {
            Modifier.toggleable(
                value = checked,
                enabled = enabled || steadyFocus,
                interactionSource = interactions,
                indication = null,
                role = Role.Switch,
                onValueChange = { if (enabled) onCheckedChange(it) }
            ).semantics { if (!enabled) disabled() }
        } else {
            Modifier
        }
        DesignSwitchVisual(
            checked = checked,
            enabled = enabled,
            design = design,
            onAccent = onAccent,
            // A switch drawn inside a row that takes the tap (onCheckedChange null) gets no 48 dp
            // touch box, as Material's own Switch does.
            modifier = modifier
                // Expressive's rows are as tall as their text in the prototype (`.row` 14px padding round a
                // 32px switch), so there the box keeps the switch's own 52 x 32 and the touch
                // target is that, not 48dp: the 48dp box made every switch row 4dp too tall.
                .then(if (onCheckedChange != null && design != Design.EXPRESSIVE) Modifier.minimumInteractiveComponentSize() else Modifier)
                .then(clickable)
        )
        return
    }
}

/**
 * The switch as each prototype draws it: Apple's 51 x 31 capsule that turns green, One UI's thin
 * track with a ringed thumb that overhangs it, Bento's 46 x 28 pill in the accent colour,
 * Expressive's 52 x 32 outlined track whose thumb grows and takes a tick when on.
 */
@Composable
private fun DesignSwitchVisual(
    checked: Boolean,
    enabled: Boolean,
    design: Design,
    modifier: Modifier = Modifier,
    onAccent: Boolean = false,
) {
    val colors = LocalDesignColors.current
    val scheme = MaterialTheme.colorScheme
    val fraction by animateFloatAsState(
        targetValue = if (checked) 1f else 0f,
        animationSpec = spring(
            dampingRatio = if (design == Design.APPLE) 0.72f else Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "designSwitch"
    )
    val onColor = when (design) {
        Design.APPLE -> colors.good
        else -> scheme.primary
    }
    val track by animateColorAsState(
        targetValue = when {
            onAccent && design == Design.BENTO -> Color.White.copy(alpha = if (checked) .45f else .3f)
            onAccent && design == Design.ONEUI -> Color.White.copy(alpha = .55f)
            checked -> onColor
            else -> colors.track
        },
        label = "designSwitchTrack"
    )
    val (width, height) = when (design) {
        Design.APPLE -> 51.dp to 31.dp
        Design.ONEUI -> 50.dp to 26.dp
        Design.EXPRESSIVE -> 52.dp to 32.dp
        else -> 46.dp to 28.dp
    }
    val thumbFill = scheme.surfaceContainerHigh
    // Expressive `.sw`: 2dp border in label3 over c3 when off, with a 16dp label3 thumb 6dp in;
    // on, accent track and border with a 24dp onP thumb carrying an accent tick. Stopped pages
    // dim the whole switch to .38, so an on switch stays a faded accent.
    val mxOutline = scheme.outline
    val mxOff = scheme.surfaceContainerHighest
    Canvas(
        modifier = modifier
            .size(width = width, height = height)
            .alpha(if (enabled) 1f else if (design == Design.EXPRESSIVE) 0.38f else 0.4f)
    ) {
        when (design) {
            Design.EXPRESSIVE -> {
                val bw = 2.dp.toPx()
                val trackColor = if (checked) scheme.primary else mxOff
                val borderColor = if (checked) scheme.primary else mxOutline
                drawRoundRect(color = trackColor, cornerRadius = CornerRadius(size.height / 2f))
                drawRoundRect(
                    color = borderColor,
                    topLeft = Offset(bw / 2f, bw / 2f),
                    size = Size(size.width - bw, size.height - bw),
                    cornerRadius = CornerRadius((size.height - bw) / 2f),
                    style = Stroke(width = bw)
                )
                val r = (8.dp + 4.dp * fraction).toPx()
                val cx = (16.dp + 20.dp * fraction).toPx()
                val cy = size.height / 2f
                drawCircle(color = if (checked) scheme.onPrimary else mxOutline, radius = r, center = Offset(cx, cy))
                if (checked) {
                    // The CSS tick: a 5 x 10 L rotated 45deg, 2px stroke, in the accent.
                    val path = androidx.compose.ui.graphics.Path().apply {
                        moveTo(cx - 4.5.dp.toPx(), cy + 0.5.dp.toPx())
                        lineTo(cx - 1.dp.toPx(), cy + 4.dp.toPx())
                        lineTo(cx + 5.dp.toPx(), cy - 3.5.dp.toPx())
                    }
                    drawPath(path, color = scheme.primary, style = Stroke(width = 2.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round))
                }
            }
            Design.ONEUI -> {
                // A thin track with the thumb hanging over both ends of it.
                val trackHeight = 18.dp.toPx()
                val inset = 4.dp.toPx()
                drawRoundRect(
                    color = track,
                    topLeft = Offset(inset, (size.height - trackHeight) / 2f),
                    size = Size(size.width - inset * 2, trackHeight),
                    cornerRadius = CornerRadius(trackHeight / 2f)
                )
                val radius = size.height / 2f
                val stroke = 2.5.dp.toPx()
                val cx = radius + (size.width - radius * 2) * fraction
                val fill = if (onAccent) (if (checked) Color.White else scheme.primary) else thumbFill
                drawCircle(color = fill, radius = radius - stroke / 2f, center = Offset(cx, radius))
                drawCircle(
                    color = if (onAccent) Color.White else track,
                    radius = radius - stroke / 2f,
                    center = Offset(cx, radius),
                    style = Stroke(width = stroke)
                )
            }
            else -> {
                drawRoundRect(color = track, cornerRadius = CornerRadius(size.height / 2f))
                val pad = if (design == Design.APPLE) 2.dp.toPx() else 3.dp.toPx()
                val radius = size.height / 2f - pad
                val cx = pad + radius + (size.width - (pad + radius) * 2) * fraction
                // A soft shadow under the thumb, as both prototypes have.
                drawCircle(
                    color = Color.Black.copy(alpha = 0.12f),
                    radius = radius + 0.5.dp.toPx(),
                    center = Offset(cx, size.height / 2f + 1.dp.toPx())
                )
                drawCircle(color = Color.White, radius = radius, center = Offset(cx, size.height / 2f))
            }
        }
    }
}
