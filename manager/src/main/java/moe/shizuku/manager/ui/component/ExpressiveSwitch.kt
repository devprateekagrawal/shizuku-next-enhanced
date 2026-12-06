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
 * It is Material 3's own switch carrying a thumb icon, which is the expressive treatment of
 * it: the state reads on its own without reading the row it belongs to, and the theme's
 * expressive motion scheme animates it. One component rather than a `thumbContent` at every
 * call site, so that no screen can end up with a switch that looks different from the rest,
 * and so that changing the treatment is one edit rather than fifteen.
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
    colors: SwitchColors = SwitchDefaults.colors()
) {
    val steadyFocus = focusableWhenDisabled && onCheckedChange != null && LocalTelevision.current
    val toggle = if (steadyFocus) {
        val interactions = remember { MutableInteractionSource() }
        Modifier
            .toggleable(
                value = checked,
                interactionSource = interactions,
                indication = ripple(),
                role = Role.Switch,
                onValueChange = { if (enabled) onCheckedChange?.invoke(it) }
            )
            .semantics { if (!enabled) disabled() }
    } else {
        Modifier
    }
    val design = LocalDesign.current
    if (design != Design.EXPRESSIVE) {
        // The other three designs draw their own switch, the one in their prototype. The toggle
        // is the same modifier the TV path uses, so behaviour and semantics do not change.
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
            modifier = modifier
                .minimumInteractiveComponentSize()
                .then(clickable)
        )
        return
    }
    Switch(
        checked = checked,
        // With a steady focus target the toggle is on the modifier, and the switch only draws.
        onCheckedChange = if (steadyFocus) null else onCheckedChange,
        modifier = modifier.then(toggle),
        enabled = enabled,
        colors = colors,
        thumbContent = {
            Icon(
                imageVector = if (checked) Icons.Rounded.Check else Icons.Rounded.Remove,
                contentDescription = null,
                modifier = Modifier.size(SwitchDefaults.IconSize)
            )
        }
    )
}

/**
 * The switch as each prototype draws it: Apple's 51 x 31 capsule that turns green, One UI's thin
 * track with a ringed thumb that overhangs it, Bento's 46 x 28 pill in the accent colour.
 */
@Composable
private fun DesignSwitchVisual(
    checked: Boolean,
    enabled: Boolean,
    design: Design,
    modifier: Modifier = Modifier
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
        targetValue = if (checked) onColor else colors.track,
        label = "designSwitchTrack"
    )
    val (width, height) = when (design) {
        Design.APPLE -> 51.dp to 31.dp
        Design.ONEUI -> 50.dp to 26.dp
        else -> 46.dp to 28.dp
    }
    val thumbFill = scheme.surfaceContainerHigh
    Canvas(
        modifier = modifier
            .size(width = width, height = height)
            .alpha(if (enabled) 1f else 0.4f)
    ) {
        when (design) {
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
                drawCircle(color = thumbFill, radius = radius - stroke / 2f, center = Offset(cx, radius))
                drawCircle(
                    color = track,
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
