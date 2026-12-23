package moe.shizuku.manager.ui.component

import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.graphics.luminance
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.Stable
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import moe.shizuku.manager.ui.theme.Design
import moe.shizuku.manager.ui.theme.LocalAmoledTheme
import moe.shizuku.manager.ui.theme.LocalDesignColors

/** One destination of the bottom bar. */
class NavigationTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    /** A count drawn over the icon, or 0 for none. */
    val badge: Int = 0
)

/**
 * The bar sliding away while a page scrolls down and back while it scrolls up, for the
 * "hide the bar" setting. It only watches the scrolling and never takes any of it, so the page
 * and its large title see every pixel they would without it.
 */
@Stable
class NavigationHideState {
    /** Pixels the bar has to move to be fully gone; set by the bar's band. */
    var range by mutableFloatStateOf(0f)

    /** 0 when the bar is fully shown, [range] when it has gone. */
    var hidden by mutableFloatStateOf(0f)

    val connection = object : NestedScrollConnection {
        override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
            hidden = (hidden - available.y).coerceIn(0f, range)
            return Offset.Zero
        }
    }
}

/**
 * How much room the pages leave at their bottom for the bar of [design], on top of the system
 * navigation bar's own inset.
 */
fun navigationBarClearance(design: Design): Dp = when (design) {
    // The floating dock: 62dp of pill, standing 14dp off the bottom, and a breath above.
    Design.BENTO -> 90.dp
    // The tab bar is 50pt tall and sits flush on the bottom.
    Design.APPLE -> 58.dp
    // The floating card: 64dp of tabs, 12dp off the bottom, and a breath above.
    Design.ONEUI -> 88.dp
    // The navigation bar is 80dp tall and flush on the bottom.
    Design.EXPRESSIVE -> 84.dp
}

/**
 * The bottom bar, drawn the way the chosen design draws it.
 *
 * - Bento: a dark floating dock; the open tab is a white pill that carries its name.
 * - Apple: a full-width tab bar, every tab named, the open one in the accent.
 * - One UI: a floating rounded card, every tab named, the open one on a soft pill.
 * - Material Expressive: a full-width navigation bar with the 56x32 indicator pill.
 */
@Composable
fun DesignNavigationBar(
    design: Design,
    tabs: List<NavigationTab>,
    selected: Int,
    onSelect: (Int) -> Unit,
    hideState: NavigationHideState?,
    modifier: Modifier = Modifier
) {
    // An iOS tab bar stays put while the page scrolls, so Apple never hides it.
    val hideModifier = if (hideState == null || design == Design.APPLE || design == Design.ONEUI) {
        Modifier
    } else {
        Modifier.graphicsLayer {
            hideState.range = size.height
            translationY = hideState.hidden
        }
    }
    when (design) {
        Design.BENTO -> BentoDock(tabs, selected, onSelect, modifier.then(hideModifier))
        Design.APPLE -> AppleTabBar(tabs, selected, onSelect, modifier.then(hideModifier))
        Design.ONEUI -> OneUiBar(tabs, selected, onSelect, modifier.then(hideModifier))
        Design.EXPRESSIVE -> ExpressiveBar(tabs, selected, onSelect, modifier.then(hideModifier))
    }
}

@Composable
private fun TabIcon(
    tab: NavigationTab,
    isSelected: Boolean,
    tint: Color,
    size: Dp = 24.dp,
    description: String? = null
) {
    BadgedBox(
        badge = {
            if (tab.badge > 0) {
                Badge(containerColor = MaterialTheme.colorScheme.primaryContainer) {
                    Text(tab.badge.toString())
                }
            }
        }
    ) {
        Icon(
            if (isSelected) tab.selectedIcon else tab.unselectedIcon,
            // Null where a label beside it already names the tab.
            contentDescription = description,
            tint = tint,
            modifier = Modifier.size(size)
        )
    }
}

@Composable
private fun BentoDock(
    tabs: List<NavigationTab>,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(bottom = 18.dp),
        contentAlignment = Alignment.Center
    ) {
        // bento.css .bn-dock: rgba(20,22,26,.92), rgba(40,43,50,.92) on a dark page.
        val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(24.dp))
                .background(if (dark) Color(0xEB282B32) else Color(0xEB14161A))
                .padding(7.dp)
                .selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            tabs.forEachIndexed { index, tab ->
                val isSelected = index == selected
                val background by animateColorAsState(
                    if (isSelected) Color.White else Color.Transparent,
                    label = "dockTab"
                )
                val content = if (isSelected) Color(0xFF14161A) else Color(0xFF9AA1AD)
                Row(
                    modifier = Modifier
                        .height(48.dp)
                        .widthIn(min = 48.dp)
                        .clip(RoundedCornerShape(17.dp))
                        .background(background)
                        .selectable(selected = isSelected, role = Role.Tab) { onSelect(index) }
                        .padding(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // The dock names only the open tab on screen; the others are named for
                    // anyone listening.
                    TabIcon(tab, isSelected, content, 22.dp, if (isSelected) null else tab.label)
                    if (isSelected) {
                        Spacer(Modifier.width(6.dp))
                        Text(
                            tab.label,
                            color = content,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AppleTabBar(
    tabs: List<NavigationTab>,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier
) {
    val scheme = MaterialTheme.colorScheme
    Column(
        modifier = modifier
            .fillMaxWidth()
            // No backdrop blur on Android, so near-solid: content under it must not read through.
            .background(scheme.surfaceContainer.copy(alpha = 0.985f))
    ) {
        HorizontalDivider(thickness = 0.5.dp, color = scheme.outlineVariant)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars)
                .height(50.dp)
                .selectableGroup(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            tabs.forEachIndexed { index, tab ->
                val isSelected = index == selected
                val tint = if (isSelected) scheme.primary else scheme.onSurfaceVariant
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .selectable(selected = isSelected, role = Role.Tab) { onSelect(index) },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    TabIcon(tab, isSelected, tint, 26.dp)
                    Text(
                        tab.label,
                        color = tint,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun OneUiBar(
    tabs: List<NavigationTab>,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier
) {
    val scheme = MaterialTheme.colorScheme
    val pill = LocalDesignColors.current.pill
    Box(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(start = 12.dp, end = 12.dp, bottom = 12.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = scheme.surfaceContainer,
            // .ou-nav: 0 2px 12px rgba(0,0,0,.08) -> softer than a plain 6dp elevation.
            modifier = Modifier
                .fillMaxWidth()
                .shadow(6.dp, RoundedCornerShape(28.dp), ambientColor = Color.Black.copy(alpha = .4f), spotColor = Color.Black.copy(alpha = .4f))
                .then(
                    if (LocalAmoledTheme.current) {
                        Modifier.border(1.dp, scheme.outlineVariant, RoundedCornerShape(28.dp))
                    } else {
                        Modifier
                    }
                )
        ) {
            Row(
                modifier = Modifier.padding(6.dp).selectableGroup(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                tabs.forEachIndexed { index, tab ->
                    val isSelected = index == selected
                    val background by animateColorAsState(
                        if (isSelected) pill else Color.Transparent,
                        label = "oneUiTab"
                    )
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .height(56.dp)
                            .clip(RoundedCornerShape(22.dp))
                            .background(background)
                            .selectable(selected = isSelected, role = Role.Tab) { onSelect(index) },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        // `.ou-nav button`: 24px icon, gap 3, 12px label at the 1.4 body line height,
                        // label2 / 500 when not selected, label / 700 when selected.
                        TabIcon(tab, isSelected, if (isSelected) scheme.onSurface else scheme.onSurfaceVariant)
                        Spacer(Modifier.height(3.dp))
                        Text(
                            tab.label,
                            color = if (isSelected) scheme.onSurface else scheme.onSurfaceVariant,
                            fontSize = 12.sp,
                            lineHeight = 16.8.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ExpressiveBar(
    tabs: List<NavigationTab>,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier
) {
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(scheme.surfaceContainer)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .height(80.dp)
            .selectableGroup(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        tabs.forEachIndexed { index, tab ->
            val isSelected = index == selected
            val indicatorWidth by animateDpAsState(if (isSelected) 56.dp else 32.dp, label = "indicator")
            val indicator by animateColorAsState(
                if (isSelected) scheme.secondaryContainer else Color.Transparent,
                label = "indicatorColor"
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .height(80.dp)
                    .selectable(selected = isSelected, role = Role.Tab) { onSelect(index) },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(width = indicatorWidth, height = 32.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(indicator),
                    contentAlignment = Alignment.Center
                ) {
                    TabIcon(
                        tab,
                        isSelected,
                        if (isSelected) scheme.onSecondaryContainer else scheme.onSurfaceVariant
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    tab.label,
                    color = if (isSelected) scheme.onSurface else scheme.onSurfaceVariant,
                    fontSize = 12.sp,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    maxLines = 1
                )
            }
        }
    }
}
