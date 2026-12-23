package moe.shizuku.manager.ui.screen

import androidx.compose.material.icons.outlined.Layers
import moe.shizuku.manager.ui.theme.Design
import moe.shizuku.manager.ui.theme.LocalDesign
import android.content.Context
import android.os.Build
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.AccessibilityNew
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.AspectRatio
import androidx.compose.material.icons.outlined.Android
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.PowerSettingsNew
import androidx.compose.material.icons.outlined.ScreenRotation
import androidx.compose.material.icons.outlined.Extension
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import moe.shizuku.manager.ui.component.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import moe.shizuku.manager.R
import moe.shizuku.manager.accessibility.AccessibilityKeepAlive
import moe.shizuku.manager.manage.FirewallChain
import moe.shizuku.manager.manage.ForceDark
import moe.shizuku.manager.manage.Hiding
import moe.shizuku.manager.manage.PackageTools
import moe.shizuku.manager.manage.PrivateDns
import moe.shizuku.manager.manage.RingerLock
import moe.shizuku.manager.manage.RotationOverride
import moe.shizuku.manager.ui.Detail
import moe.shizuku.manager.ui.component.ProtoIcons
import moe.shizuku.manager.ui.component.ProtoTileItem
import moe.shizuku.manager.ui.component.ProtoTiles
import moe.shizuku.manager.ui.component.ScrollToTopButton
import moe.shizuku.manager.ui.component.SegmentedCard
import moe.shizuku.manager.ui.component.SegmentedListItem
import moe.shizuku.manager.ui.televisionReturnFocus

/** The dot that says a feature named on a row is doing something. */
private val ActiveDotSize = 10.dp

/**
 * Deliberately not a theme role.
 *
 * The palette is seeded from the wallpaper, so a role here would come out teal on a teal phone,
 * amber on an amber one - and the one thing this dot has to do is mean the same thing on every
 * device. The home screen's Restart button is a fixed blue for the same reason.
 */
private val ActiveGreen = Color(0xFF34C759)

/**
 * The things that are gone to rather than lived in.
 *
 * Every one of these was a tab of its own before, which is most of the bar's width spent on
 * screens that are largely empty when you land on them: you open the app-ops list to look one
 * app up, and you open the shell to run something and leave. A tab is for a place the app keeps
 * you in, so this is a list of the others instead, and the next one to earn a place here costs a
 * line rather than a fifth of the bar.
 *
 * It used to be a grid of tiles. A grid has to be told how many columns it is, and a count that
 * is not a multiple of that number leaves a partly empty last row - three columns and thirteen
 * features did exactly that. A list has no such arithmetic: it takes any number of rows, a long
 * name like "Hide wireless debugging" reads on one line, and it is the shape every other list in
 * the app already has.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LabsScreen(bottomPadding: Dp, onOpenDetail: (Detail) -> Unit) {
    val context = LocalContext.current

    // What each feature is doing, so the list can be read without opening eight screens to find
    // out. It is the only place every one of them is in sight at once, and a hiding mode that is
    // on with apps listed looks exactly like one that is off from here.
    //
    // Re-read whenever the tab is come back to, which is when a change made in one of the lists
    // is about to be looked at.
    var refresh by remember { mutableIntStateOf(0) }
    var active by remember { mutableStateOf<Set<Detail>>(emptySet()) }
    // Android 13 is known to have chain 3. Before that the row waits for a real answer from the
    // device: some Android 11 and 12 ROMs expose the command, and some do not.
    var firewallAvailable by remember {
        mutableStateOf(
            FirewallChain.supportsFirewall() &&
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
        )
    }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { refresh++ }
    LaunchedEffect(refresh) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            firewallAvailable = withContext(Dispatchers.IO) { FirewallChain.isAvailable() }
        }
        active = withContext(Dispatchers.IO) { activeFeatures(context) }
    }
    // In the prototype's order (prototypes/engine/core.js `labs`): the features people come for
    // first, then the tools. Entries the device cannot run are left out, as before, and a tool
    // that is a tab of its own in this design (Apple: Hiding; the others: Modules) is not a tile.
    val design = LocalDesign.current
    val entries = labEntries(design, firewallAvailable, hasMobileRadio(context))
    val tiles = entries.map { e ->
        ProtoTileItem(
            icon = e.icon,
            name = stringResource(e.labelRes),
            plain = stringResource(e.plainRes),
            active = e.detail in active,
            key = e.detail.name,
            // The tile that opened a detail takes the focus back when it closes, on a TV.
            focus = Modifier.televisionReturnFocus(e.detail),
            onClick = { onOpenDetail(e.detail) },
        )
    }

    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text(stringResource(R.string.tab_labs)) },
            subtitle = stringResource(R.string.header_labs_sub),
            windowInsets = watchTopAppBarInsets(),
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            val listState = rememberLazyListState()
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = bottomPadding),
            ) {
                item("tiles") { ProtoTiles(tiles) }
            }

            ScrollToTopButton(
                listState = listState,
                bottomPadding = bottomPadding,
                modifier = Modifier.align(Alignment.BottomEnd)
            )
        }
    }
}

/**
 * The Lab features that are doing something right now.
 *
 * A list counts only when it is switched on *and* has apps on it. The switch arms a hiding mode
 * and the list is what it acts on, so either without the other is a setting rather than a state -
 * and a dot that lit up for an empty list would say a phone was hiding something it was not.
 *
 * Every answer here but one is this app's own record, which is a preference read. Autostart is the
 * exception: its list belongs to the platform, and the platform is asked one command for all of
 * it. That, and the size of the hiding lists, is why this is worked out off the main thread once
 * when the tab is shown rather than inside each row.
 *
 * Two features are left out on purpose, and not because they were forgotten. App ops is a browser
 * rather than a mode: nothing about it is on or off, and the one change it can make that is
 * recorded at all - blocking an app's network - writes the firewall's list, which already has a
 * dot of its own. Activities, device info, the log, the shell and More Apps are places to look
 * rather than things that run, so there is no state of theirs to report either.
 */
private fun activeFeatures(context: Context): Set<Detail> = buildSet {
    AppToggleFeature.entries.forEach { feature ->
        // Every hiding signal answers for the grouped row rather than for a detail of its own:
        // whichever of the six is doing something lights the one dot, and the set is what keeps
        // six answers from becoming six entries.
        val detail = if (feature.signal != null) {
            Detail.HIDING
        } else {
            Detail.of(feature) ?: return@forEach
        }

        val count = when {
            // The mode has to be on for the list to be doing anything, which is the whole
            // difference between the two hiding lists that look alike from here.
            feature.signal != null ->
                if (Hiding.isSignalEnabled(feature.signal)) Hiding.appsFor(feature.signal).size
                else 0

            // The effective modes, every user's (upstream 228b0014), and only while the list is on.
            feature == AppToggleFeature.AUTOSTART ->
                if (moe.shizuku.manager.manage.AutoStartGate.supported && moe.shizuku.manager.manage.AutoStartGate.isOn())
                    moe.shizuku.manager.manage.AutoStartGate.restrictions()?.blocked?.size ?: 0
                else 0
            else -> PackageTools.readFirewallBlockedInstalled(context).size
        }

        if (count > 0) add(detail)
    }

    // The other switch in the list, and the same question asked of it: on, and with apps to act
    // on.
    if (ForceDark.hasWorkToDo()) add(Detail.FORCE_DARK)

    // The sound lock is doing something whenever it is armed: the mode it holds is the one from
    // before the lock, which is a state even while the phone is unlocked.
    if (RingerLock.hasWorkToDo()) add(Detail.RINGER_LOCK)

    // Private DNS is doing something when a hostname is in force.
    if (PrivateDns.readState(context)?.mode == PrivateDns.Mode.HOSTNAME) add(Detail.PRIVATE_DNS)

    // The rotation row is doing something when its switch is on and any app has a mode.
    if (RotationOverride.isSupported() && RotationOverride.hasWorkToDo()) {
        add(Detail.ROTATION)
    }

    // The accessibility manager is doing something when it is armed and at least one service is
    // locked to keep on; either one without the other is a setting, not a state.
    if (AccessibilityKeepAlive.isEnabled(context) &&
        AccessibilityKeepAlive.pinned(context).isNotEmpty()
    ) {
        add(Detail.ACCESSIBILITY)
    }
}

/**
 * The Labs tiles in the prototype's order (prototypes/engine/core.js `labs`), also the list the
 * header's app-wide search offers. Entries the device cannot run are left out, and a tool that is
 * a tab of its own in this design (Apple: Hiding; the others: Modules) is not a tile.
 */
internal fun labEntries(
    design: Design,
    // Android 13 is known to have chain 3; before that the caller asks the device.
    firewallAvailable: Boolean = FirewallChain.supportsFirewall() &&
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU,
    // A Wi-Fi-only device has no network mode; the screen itself also says so if reached.
    mobileRadio: Boolean = true,
): List<LabEntry> = listOfNotNull(
    if (design != Design.APPLE) LabEntry(R.string.tab_hiding, R.string.labs_plain_hiding, ProtoIcons.hiding, Detail.HIDING) else null,
    // Chain 3 exists from Android 11, but not every older ROM exposes it. The tile is shown
    // only after the device answers, because a tile whose switches cannot do anything is
    // worse than no tile.
    if (firewallAvailable) LabEntry(AppToggleFeature.FIREWALL.titleRes, R.string.labs_plain_firewall, ProtoIcons.firewall, Detail.FIREWALL) else null,
    LabEntry(AppToggleFeature.AUTOSTART.titleRes, R.string.labs_plain_autostart, ProtoIcons.autostart, Detail.AUTOSTART),
    LabEntry(R.string.tab_log, R.string.labs_plain_log, ProtoIcons.log, Detail.LOG),
    // Apple's tab bar has Hiding where Modules is, so Modules is reached from here.
    if (design == Design.APPLE) LabEntry(R.string.tools_modules, R.string.labs_plain_modules, ProtoIcons.modules, Detail.MODULES) else null,
    LabEntry(R.string.tab_manage, R.string.labs_plain_appops, ProtoIcons.perm, Detail.APP_OPS),
    LabEntry(R.string.tab_shell, R.string.labs_plain_shell, ProtoIcons.terminal, Detail.SHELL),
    LabEntry(R.string.tab_force_dark, R.string.labs_plain_forcedark, ProtoIcons.moon, Detail.FORCE_DARK),
    // The audio service's own `set-ringer-mode` command arrived with Android 15.
    if (RingerLock.isSupported()) LabEntry(R.string.tab_sound_lock, R.string.labs_plain_soundlock, ProtoIcons.sound, Detail.RINGER_LOCK) else null,
    LabEntry(R.string.tab_activities, R.string.labs_plain_activities, ProtoIcons.open, Detail.ACTIVITIES),
    LabEntry(R.string.tab_power, R.string.labs_plain_power, ProtoIcons.power, Detail.POWER),
    LabEntry(R.string.tab_display, R.string.labs_plain_display, ProtoIcons.display, Detail.DISPLAY),
    // The platform added this change with Android 16.
    if (RotationOverride.isSupported()) LabEntry(R.string.tab_rotation, R.string.labs_plain_rotation, ProtoIcons.rotate, Detail.ROTATION) else null,
    if (PrivateDns.isSupported()) LabEntry(R.string.tab_private_dns, R.string.labs_private_dns_plain, ProtoIcons.dns, Detail.PRIVATE_DNS) else null,
    LabEntry(R.string.tab_wifi_passwords, R.string.labs_plain_wifipw, ProtoIcons.wifikey, Detail.WIFI_PASSWORDS),
    LabEntry(R.string.tab_files, R.string.labs_plain_files, ProtoIcons.folder, Detail.FILES),
    LabEntry(R.string.tab_install, R.string.labs_plain_installer, ProtoIcons.download, Detail.INSTALL),
    LabEntry(R.string.tab_accessibility, R.string.labs_plain_a11y, ProtoIcons.a11y, Detail.ACCESSIBILITY),
    LabEntry(R.string.labs_quick_tiles, R.string.labs_plain_qstiles, ProtoIcons.tile, Detail.QUICK_TILES),
    LabEntry(R.string.tab_device_info, R.string.labs_plain_devinfo, ProtoIcons.phone, Detail.DEVICE_INFO),
    LabEntry(R.string.lab_more_apps, R.string.labs_plain_catalog, ProtoIcons.apps, Detail.MORE_APPS),
    // New tiles go at the end so the colours Apple and Expressive give by position stay put.
    if (mobileRadio) LabEntry(R.string.tab_network_mode, R.string.labs_network_mode_plain, ProtoIcons.netmode, Detail.NETWORK_MODE) else null,
    LabEntry(R.string.tab_permission_history, R.string.labs_plain_permission_history, ProtoIcons.history, Detail.PERMISSION_HISTORY),
    LabEntry(R.string.tab_uninstaller, R.string.labs_plain_uninstaller, ProtoIcons.trash, Detail.UNINSTALLER),
)

/** One row of the list: what it is called, what is on it, and where it goes. */
internal data class LabEntry(
    @StringRes val labelRes: Int,
    @StringRes val plainRes: Int,
    val icon: ImageVector,
    val detail: Detail
)
