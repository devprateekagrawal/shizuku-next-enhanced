package moe.shizuku.manager.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt
import moe.shizuku.manager.ui.theme.Design
import moe.shizuku.manager.ui.theme.LocalDesign
import moe.shizuku.manager.ui.theme.LocalTelevision
import moe.shizuku.manager.ui.theme.LocalWatch

/**
 * How far the large title of the page around it has collapsed, in pixels from fully open.
 *
 * One per page: [CollapsingTitleHost] creates it and feeds it the page's scrolling, so a page's
 * large title collapses as that page's list scrolls, without every screen wiring a scroll
 * behaviour of its own into its bar.
 */
@Stable
class TitleCollapseState {
    /** Pixels the large title can give up; set by the bar when it measures. */
    var range by mutableFloatStateOf(0f)

    /** Between -[range] and 0. */
    var offset by mutableFloatStateOf(0f)

    /** 0 when the large title is fully open, 1 when it has gone. */
    val fraction: Float get() = if (range <= 0f) 0f else (-offset / range).coerceIn(0f, 1f)

    val connection = object : NestedScrollConnection {
        override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
            // Scrolling the content up shrinks the title first, the way a large title does.
            if (available.y >= 0f || range <= 0f) return Offset.Zero
            val before = offset
            offset = (offset + available.y).coerceIn(-range, 0f)
            return Offset(0f, offset - before)
        }

        override fun onPostScroll(
            consumed: Offset,
            available: Offset,
            source: NestedScrollSource
        ): Offset {
            // Pulled down past the top of the list: the title opens again.
            if (available.y <= 0f || range <= 0f) return Offset.Zero
            val before = offset
            offset = (offset + available.y).coerceIn(-range, 0f)
            return Offset(0f, offset - before)
        }
    }
}

val LocalTitleCollapse = compositionLocalOf<TitleCollapseState?> { null }

/** Gives the page inside it a large title that collapses as the page scrolls. */
@Composable
fun CollapsingTitleHost(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val state = remember { TitleCollapseState() }
    Box(modifier = modifier.nestedScroll(state.connection)) {
        CompositionLocalProvider(LocalTitleCollapse provides state) { content() }
    }
}

/**
 * The app's top bar, drawn the way the chosen design draws it.
 *
 * - Material Expressive: a 64dp row and a 40sp large title under it that collapses on scroll.
 * - Apple: a 44dp row with a centred title that appears once the 34pt large title has gone.
 * - One UI: a tall header whose big title sits low, in reach of the eye rather than the thumb,
 *   collapsing into a 56dp row.
 * - Bento: one compact row, a 28sp heavy title and a square back button.
 *
 * Same parameters as Material 3's TopAppBar as this app uses it, so screens swap the import.
 * [large] is false for a bar whose title is a search field or carries its own styled text: that
 * content is drawn once, in the row.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TopAppBar(
    title: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    navigationIcon: @Composable () -> Unit = {},
    actions: @Composable RowScope.() -> Unit = {},
    windowInsets: WindowInsets = WindowInsets(0, 0, 0, 0),
    large: Boolean = true,
) {
    val design = LocalDesign.current
    if (LocalWatch.current || LocalTelevision.current) {
        androidx.compose.material3.TopAppBar(
            title = title,
            modifier = modifier,
            navigationIcon = navigationIcon,
            actions = actions,
            windowInsets = windowInsets
        )
        return
    }

    val scheme = MaterialTheme.colorScheme
    if (design == Design.BENTO) {
        Row(
            modifier = modifier
                .fillMaxWidth()
                .background(scheme.background)
                .windowInsetsPadding(windowInsets)
                .padding(start = 14.dp, end = 8.dp, top = 6.dp, bottom = 8.dp)
                .height(52.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BentoNavigationSlot(navigationIcon)
            Box(modifier = Modifier.weight(1f).padding(start = 6.dp)) {
                ProvideTextStyle(
                    MaterialTheme.typography.headlineSmall.copy(
                        fontSize = 26.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-0.6).sp
                    )
                ) { title() }
            }
            Row(verticalAlignment = Alignment.CenterVertically, content = actions)
        }
        return
    }

    val spec = when (design) {
        Design.APPLE -> BarSpec(row = 44.dp, largeHeight = 52.dp, largeSize = 34, largeWeight = FontWeight.Bold, largeStart = 16.dp, centred = true)
        Design.ONEUI -> BarSpec(row = 56.dp, largeHeight = 168.dp, largeSize = 36, largeWeight = FontWeight.Bold, largeStart = 28.dp, centred = false)
        else -> BarSpec(row = 64.dp, largeHeight = 64.dp, largeSize = 38, largeWeight = FontWeight.Normal, largeStart = 20.dp, centred = false)
    }
    val collapse = LocalTitleCollapse.current
    val density = LocalDensity.current
    val showLarge = large && collapse != null
    val fraction = if (showLarge) collapse!!.fraction else 1f
    val backgroundColor = if (design == Design.EXPRESSIVE && fraction > 0.95f) {
        scheme.surfaceContainer
    } else {
        scheme.background
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(backgroundColor)
            .windowInsetsPadding(windowInsets)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(spec.row)
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (design == Design.APPLE) {
                CompositionLocalProvider(LocalContentColor provides scheme.primary) { navigationIcon() }
            } else {
                navigationIcon()
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 8.dp)
                    // The small title arrives as the large one leaves.
                    .graphicsLayer { alpha = if (showLarge) ((fraction - 0.6f) / 0.4f).coerceIn(0f, 1f) else 1f },
                contentAlignment = if (spec.centred) Alignment.Center else Alignment.CenterStart
            ) {
                ProvideTextStyle(
                    MaterialTheme.typography.titleLarge.copy(
                        fontSize = if (design == Design.APPLE) 17.sp else 20.sp,
                        fontWeight = if (design == Design.EXPRESSIVE) FontWeight.Normal else FontWeight.SemiBold
                    )
                ) { title() }
            }
            CompositionLocalProvider(
                LocalContentColor provides if (design == Design.APPLE) scheme.primary else LocalContentColor.current
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, content = actions)
            }
        }
        if (showLarge) {
            val state = collapse!!
            val rangePx = with(density) { spec.largeHeight.toPx() }
            if (state.range != rangePx) {
                state.range = rangePx
                state.offset = state.offset.coerceIn(-rangePx, 0f)
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clipToBounds()
                    .layout { measurable, constraints ->
                        val placeable = measurable.measure(constraints)
                        val height = (placeable.height + state.offset).roundToInt().coerceAtLeast(0)
                        layout(placeable.width, height) {
                            // Bottom-aligned, so the title slides up under the row as it goes.
                            placeable.place(0, height - placeable.height)
                        }
                    }
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(spec.largeHeight)
                        .padding(start = spec.largeStart, end = 16.dp, bottom = if (design == Design.ONEUI) 22.dp else 8.dp)
                        .graphicsLayer { alpha = 1f - (fraction * 1.4f).coerceIn(0f, 1f) },
                    contentAlignment = Alignment.BottomStart
                ) {
                    ProvideTextStyle(
                        MaterialTheme.typography.displaySmall.copy(
                            fontSize = spec.largeSize.sp,
                            lineHeight = (spec.largeSize + 6).sp,
                            fontWeight = spec.largeWeight,
                            letterSpacing = if (design == Design.APPLE) 0.3.sp else (-0.5).sp
                        )
                    ) { title() }
                }
            }
        }
    }
}

private data class BarSpec(
    val row: Dp,
    val largeHeight: Dp,
    val largeSize: Int,
    val largeWeight: FontWeight,
    val largeStart: Dp,
    val centred: Boolean
)

/**
 * Bento draws the back button as a small rounded-square card. The screen's own icon button sits
 * on that card, so its action and its description stay the screen's. With no icon the card has
 * nothing to measure and takes no room.
 */
@Composable
private fun BentoNavigationSlot(navigationIcon: @Composable () -> Unit) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh
    ) {
        navigationIcon()
    }
}
