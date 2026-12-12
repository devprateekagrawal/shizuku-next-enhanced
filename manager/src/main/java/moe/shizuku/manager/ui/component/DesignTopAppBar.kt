package moe.shizuku.manager.ui.component

import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.text.style.TextAlign

import androidx.compose.ui.semantics.Role

import androidx.compose.ui.draw.clip

import androidx.compose.material3.Icon

import androidx.compose.foundation.layout.size

import androidx.compose.foundation.clickable

import androidx.activity.compose.LocalOnBackPressedDispatcherOwner

import androidx.compose.ui.layout.onSizeChanged

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.Layout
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

/**
 * Where the open detail page goes back to, by name ("Labs", "Hiding"), or null on a tab page.
 * Apple's pushed bar shows it beside the chevron, as iOS does.
 */
val LocalBackLabel = compositionLocalOf<String?> { null }

/** Gives the page inside it a large title that collapses as the page scrolls. */
@Composable
fun CollapsingTitleHost(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val state = remember { TitleCollapseState() }
    val search = remember { PageSearch() }
    Box(modifier = modifier.nestedScroll(state.connection)) {
        CompositionLocalProvider(LocalTitleCollapse provides state, LocalPageSearch provides search) { content() }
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
    /** The prototype's line under the page title (tab pages only), in the secondary label colour. */
    subtitle: String? = null,
    /**
     * The screen's actions already hold a search button of its own. One UI and Expressive add the
     * prototype's header Search to every other screen (see HeaderJump.kt).
     */
    ownSearch: Boolean = false,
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
        // Proto: status 44 + `.body{padding-top:112px}` → content starts 68dp under the status.
        // One-line `.bn-bar` is only ~56dp (6+40bk+10), so 12dp of empty space sits under the
        // absolute bar. Scaffold cannot overlay, so a pushed bar is at least 68dp and top-aligned
        // (HDR: button→card was 56 vs 75 px@1080). Two-line titles grow past 68 on their own.
        val pushed = LocalBackLabel.current != null
        val minBar = if (pushed) 68.dp else 0.dp
        Layout(
            content = {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 18.dp, end = 8.dp, top = 6.dp, bottom = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    BentoNavigationSlot(navigationIcon)
                    Column(modifier = Modifier.weight(1f)) {
                        ProvideTextStyle(
                            MaterialTheme.typography.headlineSmall.copy(
                                fontSize = 28.sp,
                                lineHeight = 31.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = (-0.6).sp
                            )
                        ) { title() }
                        if (subtitle != null) {
                            Text(
                                subtitle,
                                modifier = Modifier.padding(top = 1.dp),
                                fontSize = 13.sp,
                                lineHeight = 16.sp,
                                color = scheme.onSurfaceVariant
                            )
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, content = actions)
                }
            },
            modifier = modifier
                .fillMaxWidth()
                .background(scheme.background)
                .windowInsetsPadding(windowInsets)
        ) { measurables, constraints ->
            val bar = measurables.first().measure(constraints)
            val h = maxOf(bar.height, minBar.roundToPx())
            layout(bar.width, h) { bar.place(0, 0) }
        }
        return
    }

    val backLabel = LocalBackLabel.current
    if (design == Design.APPLE && large && backLabel != null) {
        ApplePushedBar(backLabel, title, actions, modifier, windowInsets)
        return
    }

    val spec = when (design) {
        Design.APPLE -> BarSpec(row = 44.dp, largeHeight = 52.dp, largeSize = 34, largeWeight = FontWeight.Bold, largeStart = 16.dp, centred = true)
        Design.ONEUI -> BarSpec(row = 56.dp, largeHeight = 168.dp, largeSize = 36, largeWeight = FontWeight.Bold, largeStart = 40.dp, centred = false)
        else -> BarSpec(row = 64.dp, largeHeight = 64.dp, largeSize = 38, largeWeight = FontWeight.Normal, largeStart = 36.dp, centred = false)
    }
    val collapse = LocalTitleCollapse.current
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
        var navWidth by remember { mutableIntStateOf(-1) }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(spec.row)
                // `.ou-bar` padding-right 12 / `.mx-bar` 8: where the header buttons end.
                .padding(start = if (design == Design.ONEUI) 8.dp else 4.dp, end = when (design) { Design.ONEUI -> 12.dp; Design.EXPRESSIVE -> 8.dp; else -> 4.dp }),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (design == Design.APPLE) {
                CompositionLocalProvider(LocalContentColor provides scheme.primary) { navigationIcon() }
            } else {
                Box(Modifier.onSizeChanged { navWidth = it.width }) { navigationIcon() }
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    // One UI with no back control: `.ou-bar` puts a 14 px spacer + 6 gap there, so the
                    // collapsed title sits at 10 + 14 + 6 = 30, i.e. 18 more than the 12 it gets here.
                    .padding(start = if (design == Design.ONEUI && navWidth == 0) 18.dp else 0.dp)
                    // `.mx-bar h2` margin-left 12 + gap 2 = 14 from the back control's edge.
                    // 20 dp overshot (collapsed title x221 vs proto 203); 14 matches the measured gap.
                    // One UI: the row starts 8 (back chevron at `.ou-bar` 10 + 44/2), so 4 keeps the title at 60 / 12.
                    .padding(start = when (design) { Design.EXPRESSIVE -> 14.dp; Design.ONEUI -> 4.dp; else -> 8.dp }, end = 8.dp)
                    // The small title arrives as the large one leaves.
                    .graphicsLayer { alpha = if (showLarge) ((fraction - 0.6f) / 0.4f).coerceIn(0f, 1f) else 1f },
                contentAlignment = if (spec.centred) Alignment.Center else Alignment.CenterStart
            ) {
                ProvideTextStyle(
                    MaterialTheme.typography.titleLarge.copy(
                        fontSize = when (design) { Design.APPLE -> 17.sp; Design.EXPRESSIVE -> 22.sp; else -> 20.sp },  // `.mx-bar h2` 22px
                        fontWeight = when (design) { Design.EXPRESSIVE -> FontWeight.Normal; Design.ONEUI -> FontWeight.Bold; else -> FontWeight.SemiBold }  // `.ou-bar h2` 700
                    )
                ) { title() }
            }
            CompositionLocalProvider(
                LocalContentColor provides if (design == Design.APPLE) scheme.primary else LocalContentColor.current
            ) {
                if (design == Design.ONEUI || design == Design.EXPRESSIVE) {
                    // `.ou-bar` gap 6 / `.mx-bar` gap 2: Search, then the page's tools or More.
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(if (design == Design.ONEUI) 6.dp else 2.dp)
                    ) {
                        if (!ownSearch) HeaderSearchButton()
                        ActionsOrMore(actions)
                    }
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically, content = actions)
                }
            }
        }
        if (showLarge) {
            val state = collapse!!
            // Tab pages (title + subtitle), measured against the prototype at 360dp from the
            // status bar down: extra height puts the content where the prototype starts it, the
            // bottom padding puts the title and subtitle where they sit in it.
            // Apple without a subtitle: `.ltitle` margin 2 + 40.8 line + 14 below = about 57dp; the
            // phone measured the first card ~5dp too close, so the space under the title grows by that.
            // One UI without a subtitle (Hiding, the feature pages): the phone had the title ~9dp low and
            // the On bar ~10dp high against `.ou-big` (164 tall, 30 under the title); 10 more height
            // and 19 more space under the title put both where the prototype has them.
            // Expressive on a pushed page (`.body.pushed .mx-big h1`): 32px, line 1.1. The phone had
            // the first card ~13dp high and the title ~4dp low, so the box grows 13 and the space under
            // the title takes the rest.
            val mxPushed = design == Design.EXPRESSIVE && backLabel != null && subtitle == null
            val tabExtra = if (mxPushed) 7.dp else if (subtitle == null) when (design) { Design.APPLE -> 5.dp; Design.ONEUI -> 10.dp; else -> 0.dp } else when (design) {
                Design.APPLE -> 24.dp + 8.dp
                Design.ONEUI -> 10.dp
                else -> 24.dp + 21.dp
            }
            val largeBottom = when (design) {
                Design.APPLE -> if (subtitle != null) 15.dp else 13.dp
                Design.ONEUI -> if (subtitle != null) 43.dp else 41.dp
                else -> if (subtitle != null) 33.dp else if (mxPushed) 32.dp else 8.dp  // mx pushed: title 10dp higher, 4dp more under it
            }
            val largeHeight = spec.largeHeight + tabExtra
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
                        // A title too long for one line wraps (the prototype's `.big` does) and
                        // the header grows with it; the collapse range follows what was measured.
                        .heightIn(min = largeHeight)
                        .onSizeChanged {
                            val rangePx = it.height.toFloat()
                            if (state.range != rangePx) {
                                state.range = rangePx
                                state.offset = state.offset.coerceIn(-rangePx, 0f)
                            }
                        }
                        // Expressive pushed: the prototype's header grows a full 35dp line per
                        // extra title line and line 1 stays put, so pad the top instead of letting
                        // a second line eat into the minimum height.
                        .padding(start = spec.largeStart, end = 16.dp, bottom = largeBottom, top = if (mxPushed) (largeHeight - 35.dp - largeBottom).coerceAtLeast(0.dp) else 0.dp)
                        .graphicsLayer { alpha = 1f - (fraction * 1.4f).coerceIn(0f, 1f) },
                    contentAlignment = Alignment.BottomStart
                ) {
                    ProvideTextStyle(
                        MaterialTheme.typography.displaySmall.copy(
                            fontSize = if (mxPushed) 32.sp else spec.largeSize.sp,
                            lineHeight = if (mxPushed) 35.sp else (spec.largeSize + 6).sp,
                            fontWeight = spec.largeWeight,
                            letterSpacing = if (design == Design.APPLE) 0.3.sp else (-0.5).sp
                        )
                    ) {
                        Column {
                            title()
                            if (subtitle != null) {
                                Text(
                                    subtitle,
                                    modifier = Modifier.padding(top = 6.dp),
                                    fontSize = 15.sp,
                                    lineHeight = 20.sp,
                                    fontWeight = FontWeight.Normal,
                                    letterSpacing = 0.sp,
                                    color = scheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/** The page's own tools, or the prototype's More button when the page has none. */
@Composable
private fun ActionsOrMore(actions: @Composable RowScope.() -> Unit) {
    Layout(
        contents = listOf(
            { Row(verticalAlignment = Alignment.CenterVertically, content = actions) },
            { HeaderMoreButton() }
        )
    ) { (tools, more), constraints ->
        val loose = constraints.copy(minWidth = 0, minHeight = 0)
        val t = tools.first().measure(loose)
        val shown = if (t.width > 0) t else more.first().measure(loose)
        layout(shown.width, shown.height) { shown.place(0, 0) }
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
    // `.bn-bk` is a 40dp square: without the 48dp minimum touch box the IconButton is exactly that,
    // and a page with no back button still gets no tile.
    // `.bn-bar` gap 10: only after a real button, so a top-level title still starts at 18dp.
    Layout(content = {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh
        ) {
            CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides Dp.Unspecified) {
                navigationIcon()
            }
        }
    }) { measurables, constraints ->
        val p = measurables.first().measure(constraints.copy(minWidth = 0, minHeight = 0))
        val gap = if (p.width > 0) 10.dp.roundToPx() else 0
        layout(p.width + gap, p.height) { p.place(0, 0) }
    }
}

/**
 * Apple's bar on a pushed page (`.navb.pushed`): the chevron and the previous page's name in the
 * accent on the left, the title centred in 17pt semibold, the page's tools on the right, and no
 * large title. The back button sends Back, so the page's own handler decides where it goes.
 */
@Composable
private fun ApplePushedBar(
    backLabel: String,
    title: @Composable () -> Unit,
    actions: @Composable RowScope.() -> Unit,
    modifier: Modifier,
    windowInsets: WindowInsets,
) {
    val scheme = MaterialTheme.colorScheme
    val dispatcher = LocalOnBackPressedDispatcherOwner.current?.onBackPressedDispatcher
    Layout(
        contents = listOf(
            {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClickLabel = backLabel, role = Role.Button) { dispatcher?.onBackPressed() }
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(ProtoIcons.back, contentDescription = null, tint = scheme.primary, modifier = Modifier.size(26.dp))
                    Text(backLabel, color = scheme.primary, fontSize = 17.sp, maxLines = 1)
                }
            },
            {
                ProvideTextStyle(
                    MaterialTheme.typography.titleLarge.copy(fontSize = 17.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
                ) { Box(contentAlignment = Alignment.Center) { title() } }
            },
            {
                CompositionLocalProvider(LocalContentColor provides scheme.primary) {
                    Row(verticalAlignment = Alignment.CenterVertically, content = actions)
                }
            }
        ),
        modifier = modifier
            .fillMaxWidth()
            .background(scheme.background)
            .windowInsetsPadding(windowInsets)
            // A pushed page's `.body` starts below the 44 px bar plus its own top space; the
            // phone measured about 28 dp short, so the bar keeps that space under it.
            .padding(bottom = 28.dp)
            .height(48.dp)
            .padding(horizontal = 8.dp)
    ) { (back, mid, tools), constraints ->
        val loose = constraints.copy(minWidth = 0, minHeight = 0)
        val b = back.first().measure(loose)
        val t = tools.first().measure(loose)
        // CSS grid `1fr auto 1fr`: the title track takes its one-line width when that fits between
        // the two sides; the 1fr tracks split what is left but never shrink below their content,
        // so a long title sits right after "‹ Parent" on one line instead of wrapping to stay centred.
        val w = constraints.maxWidth
        val natural = mid.first().maxIntrinsicWidth(constraints.maxHeight)
        val mw = natural.coerceAtMost((w - b.width - t.width).coerceAtLeast(0))
        val m = mid.first().measure(loose.copy(minWidth = mw, maxWidth = mw))
        val rest = w - mw
        val leftCol = when {
            b.width * 2 > rest -> b.width
            t.width * 2 > rest -> rest - t.width
            else -> rest / 2
        }
        val h = constraints.maxHeight
        layout(w, h) {
            b.place(0, (h - b.height) / 2)
            m.place(leftCol, (h - m.height) / 2)
            t.place(constraints.maxWidth - t.width, (h - t.height) / 2)
        }
    }
}
