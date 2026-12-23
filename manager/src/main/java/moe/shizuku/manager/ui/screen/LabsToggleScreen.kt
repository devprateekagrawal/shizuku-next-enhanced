package moe.shizuku.manager.ui.screen

import androidx.compose.runtime.DisposableEffect
import moe.shizuku.manager.ui.component.AppToast
import moe.shizuku.manager.receiver.ShizukuReceiverStarter
import moe.shizuku.manager.ui.component.ProtoAvatar
import moe.shizuku.manager.ui.component.ProtoBlock
import moe.shizuku.manager.ui.component.ProtoBtnKind
import moe.shizuku.manager.ui.component.ProtoButton
import moe.shizuku.manager.ui.component.ProtoChip
import moe.shizuku.manager.ui.component.ProtoChips
import moe.shizuku.manager.ui.component.ProtoCountLine
import moe.shizuku.manager.ui.component.ProtoEmpty
import moe.shizuku.manager.ui.component.ProtoFeatureTheme
import moe.shizuku.manager.ui.component.ProtoGroup
import moe.shizuku.manager.ui.component.ProtoGroupFoot
import moe.shizuku.manager.ui.component.ProtoGroupSegment
import moe.shizuku.manager.ui.component.ProtoHero
import moe.shizuku.manager.ui.component.ProtoIconButton
import moe.shizuku.manager.ui.component.ProtoSwitchDivider
import moe.shizuku.manager.ui.component.ProtoIcons
import moe.shizuku.manager.ui.component.ProtoMasterBar
import moe.shizuku.manager.ui.component.ProtoMenuRows
import moe.shizuku.manager.ui.component.protoMenuSep
import moe.shizuku.manager.ui.component.ProtoMenuSection
import moe.shizuku.manager.ui.component.ProtoMenuSheet
import moe.shizuku.manager.ui.component.ProtoNote
import moe.shizuku.manager.ui.component.ProtoRow
import moe.shizuku.manager.ui.component.ProtoRowIcon
import moe.shizuku.manager.ui.component.ProtoSearch
import moe.shizuku.manager.ui.component.ProtoSeg
import moe.shizuku.manager.ui.component.ProtoStopNote
import moe.shizuku.manager.ui.component.protoStopNoteBottom
import moe.shizuku.manager.ui.component.ProtoTone
import moe.shizuku.manager.ui.component.ProtoToolButton
import moe.shizuku.manager.ui.component.ProtoValue
import moe.shizuku.manager.ui.component.ProtoWarnLine
import moe.shizuku.manager.ui.component.protoAvatarSize
import moe.shizuku.manager.ui.component.protoGroupItems
import moe.shizuku.manager.ui.component.protoBulkButtonHeight
import moe.shizuku.manager.ui.theme.Design
import moe.shizuku.manager.ui.theme.LocalDesign
import moe.shizuku.manager.ui.theme.LocalDesignColors
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import android.util.Log
import android.widget.Toast
import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.AccessibilityNew
import androidx.compose.material.icons.outlined.DeveloperMode
import androidx.compose.material.icons.outlined.Dns
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.SignalCellularAlt
import androidx.compose.material.icons.outlined.Usb
import androidx.compose.material.icons.outlined.VpnKey
import androidx.compose.material.icons.outlined.Keyboard
import androidx.compose.material.icons.outlined.WifiOff
import moe.shizuku.manager.ui.component.AppAlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import moe.shizuku.manager.ui.component.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import moe.shizuku.manager.ui.theme.LocalWatch
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import moe.shizuku.manager.ui.component.televisionTextInput
import moe.shizuku.manager.ui.component.PillButton
import moe.shizuku.manager.ui.component.PillButtonQuiet
import moe.shizuku.manager.AppConstants
import moe.shizuku.manager.R
import moe.shizuku.manager.manage.AutoStartGate
import moe.shizuku.manager.manage.BlockedGates
import moe.shizuku.manager.manage.FirewallChain
import moe.shizuku.manager.manage.FirewallGate
import moe.shizuku.manager.manage.FirewallAppMode
import moe.shizuku.manager.manage.FirewallKey
import moe.shizuku.manager.manage.FirewallMode
import moe.shizuku.manager.manage.Hiding
import moe.shizuku.manager.manage.HidingGrants
import moe.shizuku.manager.manage.InstalledPackages
import moe.shizuku.manager.manage.KeyboardIds
import moe.shizuku.manager.manage.PackageTools
import moe.shizuku.manager.manage.PinnedApps
import moe.shizuku.manager.manage.Signal
import moe.shizuku.manager.manage.SmartForegroundFirewall
import moe.shizuku.manager.manage.firewallKey
import moe.shizuku.manager.manage.WorkProfiles
import moe.shizuku.manager.ui.component.ProfileFilter
import moe.shizuku.manager.ui.component.ProfileFilterSection
import moe.shizuku.manager.ui.component.WorkAvatar
import moe.shizuku.manager.ui.component.WorkIcons
import moe.shizuku.manager.ui.component.WorkListNotes
import moe.shizuku.manager.ui.component.profileEmptyText
import moe.shizuku.manager.ui.component.rememberWorkState
import moe.shizuku.manager.ui.component.workBadge
import moe.shizuku.manager.ui.component.protoWarn
import moe.shizuku.manager.service.HidingWatchService
import moe.shizuku.manager.service.SmartForegroundFirewallService
import moe.shizuku.manager.ui.component.AppFilterChip
import moe.shizuku.manager.ui.component.AppIcon
import moe.shizuku.manager.ui.component.rowKey
import moe.shizuku.manager.ui.component.AppRowLine
import moe.shizuku.manager.ui.component.AppStatusChips
import moe.shizuku.manager.ui.component.ScrollToTopButton
import moe.shizuku.manager.ui.component.CenteredMessage
import moe.shizuku.manager.ui.component.ChoiceRow
import moe.shizuku.manager.ui.component.ExpressiveSwitch
import moe.shizuku.manager.ui.component.SegmentedCard
import moe.shizuku.manager.ui.component.WatchSearchField
import moe.shizuku.manager.ui.component.appLabel
import moe.shizuku.manager.ui.component.packageLine
import moe.shizuku.manager.utils.Diag
import moe.shizuku.manager.utils.ShizukuStateMachine
import moe.shizuku.manager.utils.UserHandleCompat

/**
 * One switch per app, over one state, with the filters that make such a list usable: everything,
 * what is blocked, and what is not.
 *
 * The two features that use it differ only in where that state lives. Autostart is an app op, and
 * the platform will hand over every app in it in a single command. The firewall's deny bit cannot
 * be asked for in bulk - the command takes one package, and six hundred round trips is not a
 * screen anyone waits for - so that list keeps its own record and says so, which is what a
 * firewall without root does, and why the app's own page reads the truth from the platform
 * instead.
 *
 * A row is the row the Apps tab uses, a card per app with its icon and its switch, because this
 * is the same kind of list asking a different question.
 */
enum class AppToggleFeature(
    @StringRes val titleRes: Int,
    val icon: ImageVector,
    /** The setting this list hides, or null for the two lists that are about an app op. */
    val signal: Signal? = null
) {
    FIREWALL(R.string.tab_firewall, Icons.Outlined.Shield),
    AUTOSTART(R.string.tab_autostart, Icons.Outlined.RestartAlt),
    HIDE_DEVELOPER_OPTIONS(
        R.string.tab_hide_developer_options,
        Icons.Outlined.DeveloperMode,
        Signal.DEVELOPER_OPTIONS
    ),

    HIDE_USB_DEBUGGING(
        R.string.tab_hide_usb_debugging,
        Icons.Outlined.Usb,
        Signal.USB_DEBUGGING
    ),

    HIDE_WIRELESS_DEBUGGING(
        R.string.tab_hide_wireless_debugging,
        Icons.Outlined.WifiOff,
        Signal.WIRELESS_DEBUGGING
    ),

    HIDE_ACCESSIBILITY(
        R.string.tab_hide_accessibility,
        Icons.Outlined.AccessibilityNew,
        Signal.ACCESSIBILITY
    ),

    HIDE_PRIVATE_DNS(
        R.string.tab_hide_private_dns,
        Icons.Outlined.Dns,
        Signal.PRIVATE_DNS
    ),

    HIDE_VPN(
        R.string.tab_hide_vpn,
        Icons.Outlined.VpnKey,
        Signal.VPN
    ),

    HIDE_CUSTOM_KEYBOARD(
        R.string.tab_hide_custom_keyboard,
        Icons.Outlined.Keyboard,
        Signal.CUSTOM_KEYBOARD
    );

    /**
     * The op behind Autostart. The firewall's bit is not an app op at all, so nothing reads
     * this for it.
     */
    val op: String
        get() = "RUN_ANY_IN_BACKGROUND"

    /** What the count under the title is called: the hiding lists count apps, not blocked ones. */
    @get:StringRes
    val countRes: Int
        get() = if (signal != null) R.string.hiding_hidden_count else R.string.labs_blocked_count

    @get:StringRes
    val emptyRes: Int
        get() = if (signal != null) R.string.hiding_filter_empty else R.string.labs_blocked_empty

    @get:StringRes
    val onLabelRes: Int
        get() = if (signal != null) R.string.hiding_filter_hidden else R.string.labs_filter_blocked

    @get:StringRes
    val offLabelRes: Int
        get() = if (signal != null) R.string.hiding_filter_shown else R.string.labs_filter_allowed

    /**
     * Whether the list is only about apps somebody installed.
     *
     * A setting like this is not one a system app asks about: the packages that read developer
     * options to decide whether to run are the ones you installed, and six hundred system
     * packages listed against a question they never ask would bury the six that do.
     */
    val userAppsOnly: Boolean get() = signal != null

    /** Whether the list cannot do anything at all without the shell. */
    val needsShell: Boolean get() = signal != null || this == AUTOSTART
}

/**
 * Whether the app is blocked. Its two named states are the only two there are, so the row holds
 * exactly those two and neither being chosen means both: unlike the kind of app, which has a
 * list to choose from, this has nothing else to offer.
 */
private enum class ToggleFilter { ALL, ALLOWED, BLOCKED }

/** What one bulk change will write, and how many pinned apps it leaves alone. */
private data class BulkToggleRequest(
    val block: Boolean,
    val packages: List<String>,
    val pinnedSkipped: Int,
    /** Apps under a UID rule, which bulk changes leave alone (Autostart). */
    val uidSkipped: Int = 0
)

private sealed interface BulkToggleState {
    data class Confirm(val request: BulkToggleRequest) : BulkToggleState
    data class Running(
        val request: BulkToggleRequest,
        val completed: Int,
        val failed: Int
    ) : BulkToggleState

    data class Finished(
        val request: BulkToggleRequest,
        val failed: Int,
        /** The names of the apps that would not change, when they could be read back. */
        val failedLabels: List<String> = emptyList()
    ) : BulkToggleState
}

/**
 * How much of itself a list keeps while its mode is switched off.
 *
 * Dimmed rather than absent: the list is *kept* while the gate is off - that is what the gate is
 * for - and what is kept is work somebody came back for, so it is shown as what it is, out of
 * effect rather than gone. Far enough down to read as out of effect, far enough up to read.
 */
internal const val GateOffAlpha = 0.45f

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LabsToggleScreen(
    feature: AppToggleFeature,
    bottomPadding: Dp,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val pm = context.packageManager
    // Autostart (upstream 228b0014): the list is the effective app-op modes, read per user, and a
    // change is confirmed by reading it back. While one is being applied every switch waits.
    val autostart = feature == AppToggleFeature.AUTOSTART
    val wpSeed = WorkProfiles.seed
    val supported = !autostart || (AutoStartGate.supported && wpSeed?.autostart != "old")
    val revision by AutoStartGate.revision.collectAsState()
    var busy by remember { mutableStateOf(false) }
    // Debug seed `--es wpauto busy`: the applying state held still, for a capture.
    val seedBusy = autostart && wpSeed?.autostart == "busy"
    val locked = autostart && (busy || seedBusy)
    var busyProgress by remember { mutableStateOf<Pair<Int, Int>?>(if (seedBusy) 3 to 7 else null) }
    var readFailed by remember { mutableStateOf(false) }
    var uidWide by remember { mutableStateOf<Set<String>>(emptySet()) }
    // Firewall and Autostart are kept per user, so a work copy is its own row with its own switch.
    val perUser = feature == AppToggleFeature.FIREWALL || autostart
    var profile by remember { mutableStateOf(ProfileFilter.initial()) }

    var apps by remember { mutableStateOf<List<PackageInfo>>(emptyList()) }
    var blocked by remember { mutableStateOf<Set<String>>(emptySet()) }
    var mobileOnly by remember { mutableStateOf<Set<String>>(emptySet()) }
    var loading by remember { mutableStateOf(true) }
    var query by remember { mutableStateOf("") }
    var searchOpen by remember { mutableStateOf(false) }
    val watch = LocalWatch.current
    var filter by remember { mutableStateOf(if (watch) ToggleFilter.ALL else ToggleFilter.BLOCKED) }
    // The other question the list answers, and the one the app-ops list already asked: what
    // kind of app it is, so a system package can be told from something you installed.
    var kind by remember { mutableStateOf(ManageFilter.ALL) }
    // The order this list was last left in, remembered per list: the firewall can be sorted
    // by install date while autostart is by name. Defaults to A-Z with active apps on top.
    val sort = rememberAppSort(feature.name)
    var version by remember { mutableIntStateOf(0) }
    var running by remember { mutableStateOf(ShizukuStateMachine.isRunning()) }
    val firewallMode by SmartForegroundFirewallService.mode.collectAsState()
    var changedAppModes by remember { mutableStateOf<Map<String, FirewallAppMode>>(emptyMap()) }
    var vpnClient by remember { mutableStateOf(Hiding.chosenVpnClient()) }
    var gateOn by remember {
        mutableStateOf(
            feature.signal?.let { Hiding.isSignalEnabled(it) }
                ?: BlockedGates.isEnabled(feature.name)
        )
    }
    // The name rather than the package, with the package as the fallback: what a person chose is
    // PairVPN, and "com.pairvpn" is the answer to a different question.
    val vpnClientLabel = vpnClient
        ?.let { chosen ->
            apps.firstOrNull { it.packageName == chosen }?.let { appLabel(pm, it) } ?: chosen
        }
        ?: stringResource(R.string.hiding_vpn_client_none)
    var pickingVpn by remember { mutableStateOf(false) }
    var kbdSafe by remember { mutableStateOf(Hiding.chosenSafeKeyboard()) }
    var kbdMode by remember { mutableStateOf(Hiding.keyboardMode()) }
    var pickingKbd by remember { mutableStateOf(false) }
    var keyboards by remember { mutableStateOf<List<Hiding.Keyboard>>(emptyList()) }
    LaunchedEffect(feature) {
        if (feature.signal == Signal.CUSTOM_KEYBOARD) {
            keyboards = withContext(Dispatchers.IO) { Hiding.enabledKeyboards() }
        }
    }
    // The keyboard's name, as the picker shows it; the id only when the keyboard is gone.
    val kbdSafeLabel = kbdSafe?.let { id ->
        keyboards.firstOrNull { KeyboardIds.same(it.id, id) }?.label ?: id.substringBefore('/')
    }
    val kbdScope = rememberCoroutineScope()
    fun chooseKbdMode(mode: Hiding.KeyboardMode) {
        kbdMode = mode
        kbdScope.launch {
            withContext(Dispatchers.IO) {
                Hiding.setKeyboardMode(mode)
                HidingWatchService.refresh(context)
            }
        }
    }
    var pinned by remember { mutableStateOf(PinnedApps.all()) }
    var bulkMenu by remember { mutableStateOf(false) }
    var bulkToggle by remember { mutableStateOf<BulkToggleState?>(null) }
    val scope = rememberCoroutineScope()
    var filterSheet by remember { mutableStateOf(false) }
    var bulkSheet by remember { mutableStateOf(false) }
    // The prototype's Show chips: any number of kinds, none meaning every app.
    var show by remember { mutableStateOf(setOf<ManageFilter>()) }
    DisposableEffect(Unit) {
        val listener: (ShizukuStateMachine.State) -> Unit = { running = it == ShizukuStateMachine.State.RUNNING }
        ShizukuStateMachine.addListener(listener)
        onDispose { ShizukuStateMachine.removeListener(listener) }
    }
    val workState = rememberWorkState(version, running)

    /** The key one row's state is kept under: a package, or a package under another user. */
    fun slotKey(pi: PackageInfo): String =
        if (perUser) pi.firewallKey() else pi.packageName

    /** Bulk changes leave pinned apps and apps under a UID rule as they are. */
    fun canBulkEdit(pi: PackageInfo) = pi.firewallKey() !in pinned && slotKey(pi) !in uidWide

    /** What putting one app on or off this list writes, whichever kind of list it is. */
    suspend fun writeBlocked(packageName: String, shouldBlock: Boolean): Boolean = when {
        feature.signal != null -> Hiding.setOnList(feature.signal, packageName, shouldBlock)
        autostart -> AutoStartGate.setExplicitChanges(listOf(packageName), shouldBlock) == 0

        else -> PackageTools.setNetworkBlocked(context, packageName, shouldBlock)
    }

    LaunchedEffect(version, if (autostart) revision else null, busy) {
        if (busy) return@LaunchedEffect
        // A re-read after a change keeps the rows on screen rather than blinking to a spinner.
        if (!autostart || apps.isEmpty()) loading = true
        Log.d(AppConstants.TAG, "${feature.name}: reading the apps and their state")

        val installed = withContext(Dispatchers.IO) {
            if (perUser) {
                InstalledPackages.allUsers(context, 0)
            } else {
                // The hiding lists are this app's own record, one per package: the other users'
                // copies would be the same switch twice.
                InstalledPackages.all(context, 0).filterNot { WorkProfiles.isWork(it) }
            }
        }
        if (autostart && supported) {
            val restrictions = withContext(Dispatchers.IO) {
                if (wpSeed?.autostart == "fail") null else AutoStartGate.restrictions()
            }
            readFailed = restrictions == null
            apps = if (readFailed) emptyList() else installed
            uidWide = restrictions?.uidWide.orEmpty() + seedUidRule(installed)
            blocked = if (!BlockedGates.isEnabled(feature.name)) BlockedGates.kept(feature.name)
                else restrictions?.blocked.orEmpty() + seedUidRule(installed)
            if (wpSeed?.autostart == "result" && bulkToggle == null) {
                val work = installed.firstOrNull { WorkProfiles.isWork(it) }
                bulkToggle = BulkToggleState.Finished(
                    BulkToggleRequest(block = true, packages = List(6) { "" }, pinnedSkipped = 1, uidSkipped = 1),
                    failed = 1,
                    failedLabels = listOfNotNull(work?.let { context.getString(R.string.wp_app_work_suffix, appLabel(pm, it)) })
                )
                WorkProfiles.seed = wpSeed.copy(autostart = null)
            }
        } else {
            apps = if (autostart) emptyList() else installed
            blocked = withContext(Dispatchers.IO) { readBlocked(feature, context) }
        }
        mobileOnly = withContext(Dispatchers.IO) {
            if (feature == AppToggleFeature.FIREWALL) {
                PackageTools.readFirewallMobileOnly(context)
            } else {
                emptySet()
            }
        }
        running = ShizukuStateMachine.isRunning()
        // Opening a list is as good a reason as any to make sure the watch is up: it may have
        // stood itself down while Shizuku was away, and a list that does nothing would look
        // like a broken switch.
        if (feature.signal != null) {
            // Opening a hiding list is the first time the feature could be used, so the two
            // grants it needs are asked for here rather than left to a settings page somebody
            // has to find. Nothing is shown: there is no decision in it.
            withContext(Dispatchers.IO) { HidingGrants.ensureQuietly() }
        }
        if (feature.signal != null && Hiding.isActive()) {
            withContext(Dispatchers.IO) { HidingWatchService.refresh(context) }
        }
        vpnClient = Hiding.chosenVpnClient()
        // Read back the same way it is first read, and for both kinds of list: the two that are about
        // an app op keep their gate in this app's settings, and reading "on" for them here would put
        // the switch back wherever it was before the tap that changed it.
        gateOn = feature.signal?.let { Hiding.isSignalEnabled(it) }
            ?: BlockedGates.isEnabled(feature.name)
        loading = false
    }

    /**
     * Flips one app, then reads the state back.
     *
     * The switch moves with the tap and the read is what settles it: a change the platform
     * refuses leaves the row where it was rather than showing something that did not happen,
     * which is the same trade the app-ops dialog makes.
     */
    fun toggle(packageName: String, shouldBlock: Boolean) {
        if (locked) return
        if (autostart) {
            busy = true
            busyProgress = 0 to 1
        }
        scope.launch {
          try {
            val applied = withContext(Dispatchers.IO) {
                when {
                    // A hiding list is a rule about an app and not a state: what it writes down
                    // is that this app objects, and whether anything is hidden right now is a
                    // question for the watch, which is told to look again.
                    feature.signal != null -> writeBlocked(packageName, shouldBlock)

                    // While the gate is off the rows edit what is being kept rather than the
                    // platform: nothing is applied until it is switched back on, which is the whole
                    // of what a gate is for.
                    !BlockedGates.isEnabled(feature.name) -> {
                        val kept = BlockedGates.kept(feature.name)
                        BlockedGates.setKept(
                            feature.name,
                            if (shouldBlock) kept + packageName else kept - packageName
                        )
                        true
                    }

                    else -> writeBlocked(packageName, shouldBlock)
                }
            }
            if (!applied) {
                Diag.warn(AppConstants.TAG, "${feature.name}: $packageName would not change")
                AppToast.makeText(context, R.string.app_action_failed, Toast.LENGTH_SHORT).show()
            }
            if (feature.signal != null) {
                withContext(Dispatchers.IO) { HidingWatchService.refresh(context) }
            }
            blocked = withContext(Dispatchers.IO) { readBlocked(feature, context) }
          } finally {
            busy = false
            busyProgress = null
          }
        }
    }

    // The one list that cannot be applied: the setting hides, and takes the shell that hid it
    // with it, so nothing is left to notice the app is gone. Saying so beats a switch that
    // appears to work and an app that dies on it.
    val carriesSession = feature.signal?.let { Hiding.carriesSession(it) } == true

    // What "hidden" means here as well: installed, and never in the app drawer. Asked of the
    // package manager once per app, off the main thread, which is why it is worked out once per
    // read rather than per keystroke.
    val systemPackages = remember(apps) {
        apps.filter { (it.applicationInfo?.flags ?: 0) and ApplicationInfo.FLAG_SYSTEM != 0 }
            .map { it.firewallKey() }.toSet()
    }
    val userPackages = remember(apps, systemPackages) {
        apps.filter { it.applicationInfo != null && it.firewallKey() !in systemPackages }
            .map { it.firewallKey() }.toSet()
    }
    val disabledPackages = remember(apps) {
        apps.filter {
            val ai = it.applicationInfo ?: return@filter false
            !ai.enabled || (ai.flags and ApplicationInfo.FLAG_SUSPENDED) != 0
        }.map { it.firewallKey() }.toSet()
    }
    var launcherless by remember { mutableStateOf<Set<String>>(emptySet()) }
    LaunchedEffect(apps) {
        launcherless = if (apps.isEmpty()) {
            emptySet()
        } else {
            withContext(Dispatchers.IO) {
                InstalledPackages.launcherless(context, apps)
            }
        }
    }

    val shown = remember(
        apps, blocked, launcherless, systemPackages, userPackages, disabledPackages,
        query, filter, kind, show, pinned, sort.order, sort.keepInPlace, profile, workState.live, running
    ) {
        val byKind = if (feature.userAppsOnly) {
            apps.filter { it.firewallKey() in userPackages }
        } else if (show.isNotEmpty()) {
            apps.filter { pi ->
                show.any { k ->
                    when (k) {
                        ManageFilter.ALL -> true
                        ManageFilter.USER -> pi.firewallKey() in userPackages
                        ManageFilter.SYSTEM -> pi.firewallKey() in systemPackages
                        ManageFilter.DISABLED -> pi.firewallKey() in disabledPackages
                        ManageFilter.HIDDEN -> pi.firewallKey() in launcherless
                    }
                }
            }
        } else when (kind) {
            ManageFilter.ALL -> apps
            ManageFilter.USER -> apps.filter { it.firewallKey() in userPackages }
            ManageFilter.SYSTEM -> apps.filter { it.firewallKey() in systemPackages }
            ManageFilter.DISABLED -> apps.filter { it.firewallKey() in disabledPackages }
            ManageFilter.HIDDEN -> apps.filter { it.firewallKey() in launcherless }
        }
        val byState = when (filter) {
            ToggleFilter.ALL -> byKind
            ToggleFilter.BLOCKED -> byKind.filter { slotKey(it) in blocked }
            ToggleFilter.ALLOWED -> byKind.filter { slotKey(it) !in blocked }
        }
        val byProfile = if (perUser && workState.live && running) byState.filter { profile.keeps(it) } else byState
        val trimmed = query.trim()
        val searched = if (trimmed.isBlank()) {
            byProfile
        } else {
            byProfile.filter {
                appLabel(pm, it).contains(trimmed, ignoreCase = true) ||
                    it.packageName.contains(trimmed, ignoreCase = true)
            }
        }
        // The chosen order first, then - each a stable sort of the one before - the rows that
        // stay at the top. Pinned apps are always first; the apps this mode applies to come next
        // unless the list was asked to keep them in place. A stable sort leaves the order within
        // each group alone, so nothing moves except across those lines.
        val ordered = searched.sortedForDisplay(sort.order) { appLabel(pm, it) }
        val pinnedFirst = ordered.sortedBy { it.firewallKey() !in pinned }
        if (sort.keepInPlace) pinnedFirst
        else pinnedFirst.sortedBy { slotKey(it) !in blocked }
    }

    if (pickingVpn) {
        val candidates = remember(apps) { Hiding.vpnCandidates() }
        AppAlertDialog(
            onDismissRequest = { pickingVpn = false },
            title = { Text(stringResource(R.string.hiding_vpn_client)) },
            text = {
                LazyColumn {
                    items(
                        candidates.mapNotNull { pkg ->
                            apps.firstOrNull { it.packageName == pkg }
                        },
                        key = { it.rowKey() }
                    ) { pi ->
                        // The same row the rest of the app's single-choice lists use, with the
                        // app's icon after the radio: which app is chosen is a choice like any
                        // other, and the icon is only how the row is found among the rest.
                        ChoiceRow(
                            selected = pi.packageName == vpnClient,
                            label = appLabel(pm, pi),
                            supporting = pi.packageName,
                            leading = { AppIcon(pi) },
                            onClick = {
                                Hiding.chooseVpnClient(pi.packageName)
                                vpnClient = pi.packageName
                                pickingVpn = false
                                version++
                            }
                        )
                    }
                }
            },
            confirmButton = {
                PillButtonQuiet(onClick = { pickingVpn = false }) {
                    Text(stringResource(android.R.string.cancel))
                }
            }
        )
    }

    if (pickingKbd) {
        ProtoMenuSheet(
            title = stringResource(R.string.hiding_kbd_safe),
            plain = stringResource(R.string.hiding_kbd_pick_plain),
            doneLabel = stringResource(R.string.proto_done),
            onDismiss = { pickingKbd = false }
        ) {
            ProtoMenuSection {
                ProtoMenuRows {
                    if (keyboards.isEmpty()) {
                        ProtoRow(
                            label = stringResource(R.string.hiding_kbd_pick_empty),
                            padding = PaddingValues(vertical = 9.dp)
                        )
                    }
                    keyboards.forEachIndexed { i, kb ->
                        ProtoRow(
                            label = kb.label,
                            modifier = Modifier.protoMenuSep(i > 0),
                            plain = kb.id.substringBefore('/'),
                            padding = PaddingValues(vertical = 9.dp),
                            onClick = {
                                kbdSafe = kb.id
                                pickingKbd = false
                                scope.launch {
                                    withContext(Dispatchers.IO) {
                                        Hiding.chooseSafeKeyboard(kb.id)
                                        HidingWatchService.refresh(context)
                                    }
                                }
                            }
                        ) {
                            if (KeyboardIds.same(kb.id, kbdSafe)) ProtoValue(stringResource(R.string.hiding_kbd_chosen))
                        }
                    }
                }
            }
        }
    }

    // One place for what turning the mode on or off does, because the switch that does it sits in
    // the header: the setting, what the list applies, the screen's own state and telling the watch
    // to look again are four things that must not drift apart.
    fun setGate(checked: Boolean) {
        if (locked) return
        gateOn = checked
        if (autostart) busy = true
        scope.launch {
          try {
            // Whether the platform refused to put something back, which is the one outcome the
            // switch is not allowed to hide.
            var refused = false
            val now = withContext(Dispatchers.IO) {
                val signal = feature.signal
                if (signal != null) {
                    Hiding.setSignalEnabled(signal, checked)
                } else if (feature == AppToggleFeature.AUTOSTART) {
                    // The one gate that also exists outside this screen, on a tile and a widget: the
                    // same code answers both, so a list disarmed from one place is disarmed in all
                    // of them and a refusal reads the same wherever it was asked for.
                    refused = !AutoStartGate.setOn(checked)
                } else {
                    // The firewall's list is about an app op and has no rule of its own, so the
                    // gate keeps the list itself; FirewallGate holds that rule, shared with the
                    // switch on Home so both work the list the same way.
                    refused = !FirewallGate.setOn(context, checked)
                }
                // The watch starts and stops with the gates, so it is told to look again: turning
                // the last one off has nothing left to do.
                HidingWatchService.refresh(context)
                readBlocked(feature, context)
            }
            blocked = now
            if (refused) {
                val message = when {
                    // A UID rule cannot be changed per app, so the list could not be put back.
                    autostart && !checked && uidWide.any { it in now } -> R.string.labs_autostart_uid_rule_note
                    autostart && checked -> R.string.labs_bulk_failed_hint
                    else -> R.string.labs_gate_stays_on
                }
                AppToast.makeText(context, message, Toast.LENGTH_SHORT).show()
            }
            if (autostart) gateOn = AutoStartGate.isOn()
            version++
          } finally {
            busy = false
          }
        }
    }

    // Bulk actions act on what is on screen, so a search or a state filter is a way to choose
    // a subset. Pinned apps are deliberately left out: a pin is the answer to "do not change
    // this one when I change everything else".
    fun beginBulk(block: Boolean) {
        if (locked) return
        val packages = shown.filter(::canBulkEdit).map { slotKey(it) }
        if (packages.isEmpty()) return
        bulkMenu = false
        bulkToggle = BulkToggleState.Confirm(
            BulkToggleRequest(
                block = block,
                packages = packages,
                pinnedSkipped = shown.count { it.firewallKey() in pinned },
                uidSkipped = shown.count { it.firewallKey() !in pinned && slotKey(it) in uidWide }
            )
        )
    }

    fun applyBulk(request: BulkToggleRequest) {
        if (locked) return
        bulkToggle = BulkToggleState.Running(request, 0, 0)
        val live = autostart && BlockedGates.isEnabled(feature.name)
        if (live) {
            busy = true
            busyProgress = 0 to request.packages.size
        }
        scope.launch {
          try {
            var failed = 0
            var failedLabels = emptyList<String>()
            if (live) {
                // One app at a time, each confirmed by reading the modes back (upstream 228b0014).
                failed = withContext(Dispatchers.IO) {
                    AutoStartGate.setExplicitChanges(request.packages, request.block) { done ->
                        scope.launch(Dispatchers.Main) {
                            bulkToggle = BulkToggleState.Running(request, done, 0)
                            busyProgress = done to request.packages.size
                        }
                    }
                }
                val now = withContext(Dispatchers.IO) { AutoStartGate.restrictions() }
                if (now != null) {
                    val missed = request.packages.filter { (it in now.blocked) != request.block }
                    failedLabels = apps.filter { slotKey(it) in missed }.map {
                        val label = appLabel(pm, it)
                        if (WorkProfiles.isWork(it)) context.getString(R.string.wp_app_work_suffix, label) else label
                    }
                }
            } else
            // A list whose gate is off is being kept rather than applied. The whole kept set can
            // be written once, so a bulk edit there is as cheap as one row's switch.
            if (feature.signal == null && !BlockedGates.isEnabled(feature.name)) {
                val kept = BlockedGates.kept(feature.name)
                BlockedGates.setKept(
                    feature.name,
                    if (request.block) kept + request.packages else kept - request.packages
                )
                bulkToggle = BulkToggleState.Running(request, request.packages.size, 0)
            } else {
                request.packages.forEachIndexed { index, packageName ->
                    val applied = withContext(Dispatchers.IO) {
                        runCatching { writeBlocked(packageName, request.block) }
                            .getOrDefault(false)
                    }
                    if (!applied) {
                        failed++
                        Log.w(AppConstants.TAG, "${feature.name}: bulk $packageName would not change")
                    }
                    bulkToggle = BulkToggleState.Running(request, index + 1, failed)
                }
                if (feature.signal != null) {
                    withContext(Dispatchers.IO) { HidingWatchService.refresh(context) }
                }
            }
            blocked = withContext(Dispatchers.IO) { readBlocked(feature, context) }
            bulkToggle = BulkToggleState.Finished(request, failed, failedLabels)
          } finally {
            busy = false
            busyProgress = null
          }
        }
    }

    // The bulk actions are a menu on the list's own row on a watch, where the header has room
    // for the title and the gate switch and nothing else.
    val bulkActions: @Composable (Modifier) -> Unit = { modifier ->
        Box(modifier = modifier) {
            IconButton(
                onClick = { bulkMenu = true },
                enabled = shown.isNotEmpty() || pinned.isNotEmpty()
            ) {
                Icon(
                    Icons.Filled.MoreVert,
                    contentDescription = stringResource(R.string.labs_bulk_actions)
                )
            }
            DropdownMenu(
                expanded = bulkMenu,
                onDismissRequest = { bulkMenu = false }
            ) {
                val canBulk = gateOn && !carriesSession &&
                    (!feature.needsShell || running) &&
                    !locked && shown.any(::canBulkEdit)
                DropdownMenuItem(
                    text = {
                        Text(
                            stringResource(
                                if (feature.signal == null) R.string.labs_bulk_allow_all
                                else R.string.labs_bulk_show_all
                            )
                        )
                    },
                    onClick = { beginBulk(false) },
                    enabled = canBulk
                )
                DropdownMenuItem(
                    text = {
                        Text(
                            stringResource(
                                if (feature.signal == null) R.string.labs_bulk_block_all
                                else R.string.labs_bulk_hide_all
                            )
                        )
                    },
                    onClick = { beginBulk(true) },
                    enabled = canBulk
                )
                if (pinned.isNotEmpty()) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.labs_clear_pins)) },
                        onClick = {
                            PinnedApps.clear()
                            pinned = emptySet()
                            bulkMenu = false
                        }
                    )
                }
            }
        }
    }

    if (LocalWatch.current) {
    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            ownSearch = true,
            large = false,
            title = {
                Column {
                    Text(
                        stringResource(feature.titleRes),
                        style = if (LocalWatch.current) {
                            MaterialTheme.typography.titleSmall
                        } else {
                            MaterialTheme.typography.titleLarge
                        },
                        maxLines = if (LocalWatch.current) 1 else Int.MAX_VALUE,
                        overflow = if (LocalWatch.current) TextOverflow.Ellipsis else TextOverflow.Clip
                    )
                    // How many are blocked, next to the name: the list's filters can say it,
                    // but the count is the thing somebody opens this screen to see.
                    Text(
                        // "Off" rather than a count while the mode is switched off: the number
                        // of apps on the list is true either way, and it is not the thing this
                        // screen is currently doing.
                        // Off shows what is being kept rather than repeating the word below it,
                        // which is the one question this screen still answers with the list out
                        // of sight.
                        text = if (!gateOn) {
                            stringResource(R.string.hiding_gate_kept, blocked.size)
                        } else {
                            stringResource(feature.countRes, blocked.size)
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            windowInsets = watchTopAppBarInsets(),
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(ProtoIcons.back, contentDescription = null)
                }
            },
            actions = {
                // In the header, where the whole screen is about it and one look at the title says
                // which mode is being switched: on a card of its own it took the top of the list
                // and said nothing the switch does not say itself.
                // Every list here has a gate: the hiding ones had it already, and the two that are
                // about an app op have one now, which keeps the list itself.
                ExpressiveSwitch(
                    checked = gateOn,
                    onCheckedChange = { checked -> setGate(checked) },
                    // Inset the way the title is, rather than hard against the edge: the bar has no
                    // padding of its own, so a switch put in it lands on the glass.
                    modifier = Modifier.padding(start = 4.dp)
                )
                if (!LocalWatch.current) {
                    AppSortMenu(
                        sortOrder = sort.order,
                        onSortOrderChange = { sort.order = it },
                        keepInPlace = sort.keepInPlace,
                        onKeepInPlaceChange = { sort.keepInPlace = it }
                    )
                    bulkActions(Modifier.padding(end = 8.dp))
                }
            }
        )

        // Two rows, because they answer two questions and one row cannot say which is which:
        // what kind of app this is, and whether it is blocked. Five kind labels do not fit on a
        // phone, so that row scrolls like the app-ops list's does; the state row is two chips
        // and fits, and leaves room for the next kind to be added without moving anything.
        // The one list that has to be told what to act on, because a tunnel does not say whose
        // it is: eight apps on this device answer VpnService, and stopping the wrong one leaves a
        // VPN down that nothing knows how to bring back.
        //
        // A sibling of the chip rows and not inside one. It was inside the kind row, which
        // scrolls horizontally - and a scrolling row hands its children an unbounded width, so
        // a card that asked to fill the width hugged its own text and changed size with the
        // length of a package name.
        // The switch itself is in the header, so the body of the screen is the list and nothing
        // else: what used to be here was a card saying "Enabled" or "Disabled" above it, which is
        // the one thing a switch already says.

        // A mode that is switched off keeps its list, dimmed. Letting go of it was the wrong thing
        // to lose: it is what the gate exists to preserve, and the rows stay usable, because taking
        // an app off a list is one of the reasons to come back to one that is switched off.
        val contentAlpha = if (gateOn) 1f else GateOffAlpha

        if (feature == AppToggleFeature.FIREWALL && FirewallChain.canReadRule()) {
            FirewallModePicker(mode = firewallMode, enabled = gateOn && running)
        }

        if (feature.signal == Signal.CUSTOM_KEYBOARD) {
            SegmentedCard(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
            ) {
                ListItem(
                    modifier = Modifier.clickable { pickingKbd = true },
                    headlineContent = { Text(stringResource(R.string.hiding_kbd_safe)) },
                    supportingContent = { Text(kbdSafeLabel ?: stringResource(R.string.hiding_kbd_safe_none)) },
                    trailingContent = {
                        Icon(Icons.Filled.ChevronRight, contentDescription = null)
                    },
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent)
                )
                ListItem(
                    headlineContent = { Text(stringResource(R.string.hiding_kbd_mode)) },
                    supportingContent = {
                        Column {
                            ProtoSeg(
                                options = listOf(
                                    Hiding.KeyboardMode.SWITCH to stringResource(R.string.hiding_kbd_mode_a),
                                    Hiding.KeyboardMode.SWITCH_AND_DISABLE to stringResource(R.string.hiding_kbd_mode_b)
                                ),
                                selected = kbdMode,
                                onSelect = { chooseKbdMode(it) },
                                segWrap = false
                            )
                            Text(stringResource(kbdMode.plainRes()))
                        }
                    },
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent)
                )
            }
        }

        if (feature.signal == Signal.VPN) {
            SegmentedCard(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
            ) {
                ListItem(
                    modifier = Modifier.clickable { pickingVpn = true },
                    headlineContent = { Text(stringResource(R.string.hiding_vpn_client)) },
                    supportingContent = { Text(vpnClientLabel) },
                    trailingContent = {
                        Icon(Icons.Filled.ChevronRight, contentDescription = null)
                    },
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent)
                )
            }
        }

        // Every chip gets an equal slot and shrinks its label to fit. A wide font changes
        // the text size, not the number of rows. On a watch the kind row is left out: the
        // state row is the question this screen is about, and two rows of chips leave no list.
        if (!LocalWatch.current) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .alpha(contentAlpha)
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Not on a hiding list: everything on one is an app somebody installed, so there
                // is no second kind of app to tell it apart from.
                if (!feature.userAppsOnly) ManageFilter.entries.forEach { option ->
                    val count = when (option) {
                        ManageFilter.ALL -> apps.size
                        ManageFilter.USER -> userPackages.size
                        ManageFilter.SYSTEM -> systemPackages.size
                        ManageFilter.DISABLED -> disabledPackages.size
                        ManageFilter.HIDDEN -> launcherless.size
                    }
                    AppFilterChip(
                        modifier = Modifier.weight(1f),
                        label = stringResource(
                            when (option) {
                                ManageFilter.ALL -> R.string.manage_filter_all
                                ManageFilter.USER -> R.string.manage_filter_user
                                ManageFilter.SYSTEM -> R.string.manage_filter_system
                                ManageFilter.DISABLED -> R.string.manage_filter_disabled
                                ManageFilter.HIDDEN -> R.string.manage_filter_hidden
                            }
                        ),
                        count = count,
                        selected = kind == option,
                        enabled = gateOn,
                        onClick = { kind = option }
                    )
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .alpha(contentAlpha)
                .padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AppFilterChip(
                modifier = Modifier.weight(1f),
                label = stringResource(feature.offLabelRes),
                count = apps.count { slotKey(it) !in blocked },
                selected = filter == ToggleFilter.ALLOWED,
                enabled = gateOn,
                // Tapping the chosen one again lets go of it: with no filter the list shows
                // both, which is what opening the screen should do.
                onClick = {
                    filter = if (filter == ToggleFilter.ALLOWED) ToggleFilter.ALL else ToggleFilter.ALLOWED
                }
            )
            AppFilterChip(
                modifier = Modifier.weight(1f),
                label = stringResource(feature.onLabelRes),
                count = apps.count { slotKey(it) in blocked },
                selected = filter == ToggleFilter.BLOCKED,
                enabled = gateOn,
                onClick = {
                    filter = if (filter == ToggleFilter.BLOCKED) ToggleFilter.ALL else ToggleFilter.BLOCKED
                }
            )
            if (LocalWatch.current) {
                IconButton(onClick = {
                    searchOpen = !searchOpen
                    if (!searchOpen) query = ""
                }) {
                    Icon(
                        if (searchOpen) Icons.Filled.Close else Icons.Filled.Search,
                        contentDescription = stringResource(R.string.app_management_search_hint)
                    )
                }
                bulkActions(Modifier)
            }
        }

        if (LocalWatch.current) {
            if (searchOpen) {
                WatchSearchField(
                    query = query,
                    hint = stringResource(R.string.app_management_search_hint),
                    enabled = gateOn,
                    onQuery = { query = it }
                )
            }
        } else OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            modifier = Modifier
                .fillMaxWidth()
                .alpha(contentAlpha)
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .televisionTextInput(MaterialTheme.shapes.extraLarge),
            // A search is part of working through the list, and the list is shut while the gate is
            // off: what is shown then is what is being kept, not something to sieve.
            enabled = gateOn,
            placeholder = { Text(stringResource(R.string.app_management_search_hint)) },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { query = "" }) {
                        Icon(
                            Icons.Filled.Close,
                            contentDescription = stringResource(android.R.string.cancel)
                        )
                    }
                }
            },
            singleLine = true,
            shape = MaterialTheme.shapes.extraLarge,
            colors = OutlinedTextFieldDefaults.colors(
                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                focusedBorderColor = MaterialTheme.colorScheme.primary
            )
        )

        Box(modifier = Modifier.fillMaxSize().alpha(contentAlpha)) {
            val listState = rememberLazyListState()
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    top = 4.dp,
                    end = 16.dp,
                    bottom = bottomPadding
                ),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Said here rather than in one setting somewhere: the firewall's list is this
                // app's own record, and the app's page is where the platform is asked.
                if (carriesSession) {
                    item {
                        Text(
                            text = stringResource(
                                if (feature == AppToggleFeature.HIDE_WIRELESS_DEBUGGING) {
                                    R.string.hiding_carries_session_wireless
                                } else {
                                    R.string.hiding_carries_session_usb
                                }
                            ),
                            modifier = Modifier
                                .padding(horizontal = 4.dp)
                                .padding(bottom = 4.dp),
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }

                if (pinned.isNotEmpty()) {
                    item {
                        Text(
                            text = stringResource(R.string.labs_pinned_note),
                            modifier = Modifier
                                .padding(horizontal = 4.dp)
                                .padding(bottom = 4.dp),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                items(shown, key = { it.rowKey() }) { pi ->
                    val slot = slotKey(pi)
                    val isBlocked = slot in blocked
                    SegmentedCard {
                        ListItem(
                            leadingContent = { AppIcon(pi) },
                            headlineContent = {
                                Column {
                                    Text(appLabel(pm, pi))
                                    if (feature == AppToggleFeature.FIREWALL && isBlocked &&
                                        firewallMode == FirewallMode.HYBRID
                                    ) {
                                        val mode = changedAppModes[slot] ?: SmartForegroundFirewall.appMode(slot)
                                        FirewallAppModePicker(mode, enabled = gateOn && running) { selected ->
                                            scope.launch {
                                                val changed = withContext(Dispatchers.IO) {
                                                    SmartForegroundFirewall.setAppMode(context, slot, selected)
                                                }
                                                if (changed) {
                                                    changedAppModes = changedAppModes + (slot to selected)
                                                } else {
                                                    AppToast.makeText(
                                                        context, R.string.firewall_smart_change_failed,
                                                        Toast.LENGTH_SHORT
                                                    ).show()
                                                }
                                            }
                                        }
                                    }
                                }
                            },
                            supportingContent = {
                                AppRowLine(pi.packageLine()) {
                                    // Hiding an app while it is starting is the only way that works
                                    // for a check made during startup, so the list can open an app
                                    // the way the watch cannot: hide first, then launch. Offered only
                                    // where hiding it is something this app can actually do.
                                    val openWithHiding = feature.signal?.takeIf {
                                        isBlocked && gateOn && !carriesSession &&
                                            (!feature.needsShell || running)
                                    }
                                    if (!LocalWatch.current && openWithHiding != null) {
                                        IconButton(
                                            onClick = {
                                                scope.launch {
                                                    withContext(Dispatchers.IO) {
                                                        Hiding.openWithHiding(
                                                            openWithHiding,
                                                            pi.packageName
                                                        )
                                                    }
                                                }
                                            }
                                        ) {
                                            Icon(
                                                Icons.Outlined.OpenInNew,
                                                contentDescription = stringResource(
                                                    R.string.hiding_open_with_hiding
                                                )
                                            )
                                        }
                                    }

                                    // The chips the other app lists carry, so an app says the
                                    // same things about itself wherever it is listed. Left off a
                                    // watch row: with the switch they leave the package name no
                                    // room, and the row wraps past the card.
                                    if (!LocalWatch.current) {
                                        AppStatusChips(
                                            pi,
                                            hidden = FirewallKey.userIdOf(slot) ==
                                                UserHandleCompat.myUserId() &&
                                                pi.firewallKey() in launcherless
                                        )
                                    }
                                    if (!LocalWatch.current &&
                                        feature == AppToggleFeature.FIREWALL &&
                                        PackageTools.supportsMobileOnly()
                                    ) {
                                        val isMobileOnly = slot in mobileOnly
                                        IconButton(
                                            enabled = gateOn && (!feature.needsShell || running),
                                            onClick = {
                                                scope.launch {
                                                    val changed = withContext(Dispatchers.IO) {
                                                        PackageTools.setFirewallMobileOnly(
                                                            context,
                                                            slot,
                                                            !isMobileOnly
                                                        )
                                                    }
                                                    if (!changed) {
                                                        AppToast.makeText(
                                                            context,
                                                            R.string.firewall_mobile_only_failed,
                                                            Toast.LENGTH_SHORT
                                                        ).show()
                                                    }
                                                    mobileOnly = withContext(Dispatchers.IO) {
                                                        PackageTools.readFirewallMobileOnly(context)
                                                    }
                                                    blocked = withContext(Dispatchers.IO) {
                                                        readBlocked(feature, context)
                                                    }
                                                }
                                            }
                                        ) {
                                            Icon(
                                                Icons.Outlined.SignalCellularAlt,
                                                contentDescription = stringResource(
                                                    if (isMobileOnly) {
                                                        R.string.firewall_mobile_only_on
                                                    } else {
                                                        R.string.firewall_mobile_only_off
                                                    }
                                                ),
                                                tint = if (isMobileOnly) {
                                                    MaterialTheme.colorScheme.primary
                                                } else {
                                                    MaterialTheme.colorScheme.onSurfaceVariant
                                                }
                                            )
                                        }
                                    }
                                    if (!LocalWatch.current) {
                                        IconButton(
                                            onClick = {
                                                val nowPinned = PinnedApps.toggle(pi.firewallKey())
                                                pinned = if (nowPinned) {
                                                    pinned + pi.firewallKey()
                                                } else {
                                                    pinned - pi.firewallKey()
                                                }
                                            }
                                        ) {
                                            Icon(
                                                Icons.Outlined.PushPin,
                                                contentDescription = stringResource(
                                                    if (pi.firewallKey() in pinned) R.string.labs_unpin_app
                                                    else R.string.labs_pin_app
                                                ),
                                                tint = if (pi.firewallKey() in pinned) {
                                                    MaterialTheme.colorScheme.primary
                                                } else {
                                                    MaterialTheme.colorScheme.onSurfaceVariant
                                                }
                                            )
                                        }
                                    }
                                    ExpressiveSwitch(
                                        checked = isBlocked,
                                        // The gate off means the list is not being applied, and a
                                        // switch that changes nothing is a switch to stop offering:
                                        // it is dimmed with the rest of the list.
                                        enabled = (!feature.needsShell || running) &&
                                            !carriesSession && gateOn,
                                        onCheckedChange = { checked ->
                                            blocked = if (checked) blocked + slot else blocked - slot
                                            toggle(slot, checked)
                                        }
                                    )
                                }
                            },
                            colors = ListItemDefaults.colors(containerColor = Color.Transparent)
                        )
                    }
                }
            }

            if (loading || shown.isEmpty()) {
                if (loading) {
                    CenteredMessage { LoadingIndicator() }
                } else {
                    CenteredMessage {
                        when {
                            !running && feature.needsShell -> Text(
                                text = stringResource(R.string.apps_needs_shizuku),
                                style = MaterialTheme.typography.bodyMedium,
                                textAlign = TextAlign.Center
                            )

                            query.isNotBlank() -> Text(
                                text = stringResource(R.string.apps_no_match),
                                style = MaterialTheme.typography.bodyMedium,
                                textAlign = TextAlign.Center
                            )

                            filter == ToggleFilter.BLOCKED -> Text(
                                text = stringResource(feature.emptyRes),
                                style = MaterialTheme.typography.bodyMedium,
                                textAlign = TextAlign.Center
                            )

                            kind != ManageFilter.ALL -> Text(
                                text = stringResource(R.string.apps_filter_empty),
                                style = MaterialTheme.typography.bodyMedium,
                                textAlign = TextAlign.Center
                            )

                            else -> Text(
                                text = stringResource(R.string.apps_empty),
                                style = MaterialTheme.typography.bodyMedium,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }

            ScrollToTopButton(
                listState = listState,
                bottomPadding = bottomPadding,
                modifier = Modifier.align(Alignment.BottomEnd)
            )
        }
    }
    } else {
        // The prototype's list page (core.js firewall / autostart / sig-*): hero with the mode's
        // switch, the firewall mode or VPN client where they apply, search, Allowed/Blocked (or
        // Hidden/Visible) with the count and Bulk actions, the app rows, and the note. The kind
        // filter, sort and Keep in place moved behind the header's filter button.
        val dc = LocalDesignColors.current
        val design = LocalDesign.current
        val signal = feature.signal
        val (accent, soft) = when {
            signal != null -> dc.hide to dc.hideSoft
            feature == AppToggleFeature.FIREWALL -> dc.firewall to dc.firewallSoft
            else -> dc.autostart to dc.autostartSoft
        }
        val canAct = !feature.needsShell || running
        val canBulk = gateOn && !carriesSession && canAct && !locked && !readFailed && shown.any(::canBulkEdit)
        val mobileOnlyOffered = feature == AppToggleFeature.FIREWALL && PackageTools.supportsMobileOnly()

        // One app: avatar, what the list does to it in a plain line, then the row's own buttons
        // (open with the settings hidden, network, pin) and its switch. Hybrid adds the per-app
        // mode as chips under the line; the app's status chips (System, Disabled, …) sit there too.
        val PhoneRow: @Composable (PackageInfo) -> Unit = { pi ->
            val slot = slotKey(pi)
            val isBlocked = slot in blocked
            val label = appLabel(pm, pi)
            val hybrid = feature == AppToggleFeature.FIREWALL && isBlocked && firewallMode == FirewallMode.HYBRID
            val appMode = if (hybrid) changedAppModes[slot] ?: SmartForegroundFirewall.appMode(slot) else null
            val isMobileOnly = slot in mobileOnly
            val plain = when {
                signal != null -> stringResource(if (isBlocked) signal.protoRowPlain() else R.string.proto_sig_row_visible)
                feature == AppToggleFeature.FIREWALL -> if (!isBlocked) stringResource(R.string.proto_fw_row_allowed) else {
                    val base = stringResource(
                        if (appMode == FirewallAppMode.FOREGROUND_ONLY) R.string.proto_fw_row_foreground else R.string.proto_fw_row_blocked
                    )
                    if (!mobileOnlyOffered) base
                    else stringResource(if (isMobileOnly) R.string.proto_fw_row_mobile else R.string.proto_fw_row_all, base)
                }
                else -> stringResource(if (isBlocked) R.string.proto_auto_row_blocked else R.string.proto_auto_row_allowed)
            }
            val statusHidden = FirewallKey.userIdOf(slot) == UserHandleCompat.myUserId() && pi.firewallKey() in launcherless
            val work = perUser && WorkProfiles.isWork(pi)
            // A UID rule (upstream 228b0014) is not a per-app mode: the row says so and its switch waits.
            val uidRule = autostart && slot in uidWide
            ProtoRow(
                label = label,
                plain = if (uidRule && isBlocked) stringResource(R.string.labs_autostart_uid_rule) else plain,
                badge = if (work) workBadge(workState.paused) else null,
                badgeIcon = if (work) WorkIcons.work else null,
                lead = {
                    WorkAvatar(work) {
                        Box(if (uidRule) Modifier.alpha(0.55f) else Modifier) {
                            ProtoAvatar(label, MaterialTheme.colorScheme.primary) { AppIcon(pi, size = protoAvatarSize()) }
                        }
                    }
                },
                below = {
                    if (uidRule) ProtoWarnLine(stringResource(R.string.labs_autostart_uid_rule_note))
                    AppStatusChips(pi, hidden = statusHidden, modifier = Modifier.padding(top = 4.dp))
                    if (appMode != null) {
                        Spacer(Modifier.height(9.dp))
                        ProtoChips {
                            FirewallAppMode.entries.forEach { choice ->
                                ProtoChip(
                                    stringResource(choice.label), appMode == choice,
                                    {
                                        if (choice != appMode) scope.launch {
                                            val changed = withContext(Dispatchers.IO) {
                                                SmartForegroundFirewall.setAppMode(context, slot, choice)
                                            }
                                            if (changed) {
                                                changedAppModes = changedAppModes + (slot to choice)
                                            } else {
                                                AppToast.makeText(context, R.string.firewall_smart_change_failed, Toast.LENGTH_SHORT).show()
                                            }
                                        }
                                    },
                                    enabled = gateOn && running
                                )
                            }
                        }
                    }
                }
            ) {
                ProtoSwitchDivider()
                // Offered only where hiding it is something this app can do right now.
                val openWithHiding = signal?.takeIf { isBlocked && gateOn && !carriesSession && canAct }
                if (signal != null) {
                    ProtoIconButton(
                        ProtoIcons.open,
                        stringResource(R.string.hiding_open_with_hiding),
                        {
                            if (openWithHiding != null) scope.launch {
                                withContext(Dispatchers.IO) { Hiding.openWithHiding(openWithHiding, pi.packageName) }
                            }
                        },
                        enabled = openWithHiding != null
                    )
                }
                if (mobileOnlyOffered) {
                    ProtoIconButton(
                        if (isMobileOnly) ProtoIcons.phone else ProtoIcons.wifi,
                        stringResource(if (isMobileOnly) R.string.firewall_mobile_only_on else R.string.firewall_mobile_only_off),
                        {
                            scope.launch {
                                val changed = withContext(Dispatchers.IO) {
                                    PackageTools.setFirewallMobileOnly(context, slot, !isMobileOnly)
                                }
                                if (!changed) {
                                    AppToast.makeText(context, R.string.firewall_mobile_only_failed, Toast.LENGTH_SHORT).show()
                                }
                                mobileOnly = withContext(Dispatchers.IO) { PackageTools.readFirewallMobileOnly(context) }
                                blocked = withContext(Dispatchers.IO) { readBlocked(feature, context) }
                            }
                        },
                        enabled = gateOn && canAct
                    )
                }
                val isPinned = pi.firewallKey() in pinned
                // A UID rule row has nothing to pin: bulk changes skip it anyway.
                if (!uidRule) ProtoIconButton(
                    ProtoIcons.pin,
                    stringResource(if (isPinned) R.string.labs_unpin_app else R.string.labs_pin_app),
                    {
                        val nowPinned = PinnedApps.toggle(pi.firewallKey())
                        pinned = if (nowPinned) pinned + pi.firewallKey() else pinned - pi.firewallKey()
                    },
                    dim = !isPinned
                )
                ExpressiveSwitch(
                    checked = isBlocked,
                    enabled = canAct && !carriesSession && gateOn && !uidRule && !locked,
                    onCheckedChange = { checked ->
                        blocked = if (checked) blocked + slot else blocked - slot
                        toggle(slot, checked)
                    }
                )
            }
        }
        ProtoFeatureTheme(accent, soft) {
            Column(modifier = Modifier.fillMaxSize()) {
                TopAppBar(
                    title = {
                        Text(
                            stringResource(
                                if (feature == AppToggleFeature.HIDE_ACCESSIBILITY) R.string.proto_sig_title_a11y
                                else feature.titleRes
                            )
                        )
                    },
                    windowInsets = watchTopAppBarInsets(),
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(ProtoIcons.back, contentDescription = null)
                        }
                    },
                    actions = {
                        ProtoToolButton(
                            icon = ProtoIcons.filter,
                            label = stringResource(R.string.proto_filter_sort),
                            onClick = { filterSheet = true },
                            active = show.isNotEmpty()
                        )
                    }
                )

                Box(Modifier.fillMaxWidth().weight(1f)) {
                    val listState = rememberLazyListState()
                    LaunchedEffect(running) { if (!running) listState.scrollToItem(0) }
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = bottomPadding)
                    ) {
                        if (!running) item("stopped") {
                            ProtoBlock(bottom = protoStopNoteBottom()) {
                                ProtoStopNote(
                                    title = stringResource(R.string.proto_stopped_title),
                                    text = stringResource(R.string.proto_stopped_text),
                                    startLabel = stringResource(R.string.action_start),
                                    onStart = { ShizukuReceiverStarter.start(context, userInitiated = true, reason = "labs-toggle") }
                                )
                            }
                        }
                        // The user's stopped look: every page's main switch is greyed while Shizuku is
                        // stopped, Firewall's too (its rules are applied through Shizuku).
                        val gateCanAct = canAct && running && supported && !locked && !readFailed
                        if (design == Design.ONEUI) item("master") {
                            ProtoMasterBar(
                                on = gateOn && supported,
                                label = stringResource(if (gateOn && supported) R.string.proto_on else R.string.proto_off),
                                onToggle = { setGate(it) },
                                enabled = gateCanAct
                            )
                        }
                        item("hero") {
                            val count = blocked.size
                            val title: String
                            val plain: String
                            when {
                                signal != null -> {
                                    title = stringResource(signal.labelRes)
                                    plain = if (gateOn) stringResource(R.string.proto_sig_on_plain, stringResource(signal.protoPlain()))
                                    else stringResource(R.string.proto_sig_off_plain, count)
                                }
                                feature == AppToggleFeature.FIREWALL -> {
                                    title = stringResource(if (gateOn) R.string.proto_fw_on else R.string.proto_fw_off)
                                    plain = if (gateOn) pluralStringResource(R.plurals.proto_fw_on_plain, count, count)
                                        else stringResource(R.string.proto_fw_off_plain, count)
                                }
                                !supported -> {
                                    title = stringResource(R.string.labs_autostart_title)
                                    plain = stringResource(R.string.labs_autostart_unsupported_hero)
                                }
                                else -> {
                                    title = stringResource(if (gateOn) R.string.proto_auto_on else R.string.proto_auto_off)
                                    plain = when {
                                        locked -> (busyProgress ?: (0 to 0)).let { (done, total) ->
                                            stringResource(R.string.labs_autostart_busy, done, total)
                                        }
                                        readFailed && running -> stringResource(R.string.labs_read_failed_hero)
                                        else -> stringResource(if (gateOn) R.string.proto_auto_on_plain else R.string.proto_auto_off_plain, count)
                                    }
                                }
                            }
                            ProtoBlock {
                                ProtoHero(
                                    icon = signal?.protoIcon()?.first
                                        ?: if (feature == AppToggleFeature.FIREWALL) ProtoIcons.firewall else ProtoIcons.autostart,
                                    title = title,
                                    plain = plain,
                                    tone = if (gateOn && supported) ProtoTone.OK else ProtoTone.OFF,
                                    accent = accent,
                                    control = {
                                        ExpressiveSwitch(
                                            checked = gateOn && supported,
                                            onCheckedChange = { setGate(it) },
                                            enabled = gateCanAct,
                                            onAccent = design == Design.BENTO && gateOn
                                        )
                                    }
                                )
                            }
                        }
                        if (!supported) item("old") {
                            ProtoBlock {
                                ProtoNote(
                                    stringResource(R.string.labs_autostart_unsupported_text, android.os.Build.VERSION.RELEASE),
                                    title = stringResource(R.string.labs_autostart_unsupported),
                                    icon = ProtoIcons.warn, iconTint = protoWarn()
                                )
                            }
                        }
                        val readFailShown = autostart && supported && readFailed && running && !loading
                        if (readFailShown) item("readfail") {
                            ProtoBlock {
                                ProtoNote(
                                    stringResource(R.string.labs_read_failed_text),
                                    title = stringResource(R.string.labs_read_failed),
                                    icon = ProtoIcons.warn, iconTint = protoWarn(),
                                    actions = {
                                        ProtoButton(stringResource(R.string.labs_try_again), {
                                            WorkProfiles.seed = WorkProfiles.seed?.copy(autostart = null)
                                            version++
                                        }, small = true)
                                    }
                                )
                            }
                        }
                        if (supported) {
                        if (feature == AppToggleFeature.FIREWALL && FirewallChain.canReadRule()) item("mode") {
                            FirewallModeGroup(mode = firewallMode, enabled = gateOn && running)
                        }
                        if (signal == Signal.VPN) item("vpn") {
                            val client = vpnClient?.let { vpnClientLabel } ?: stringResource(R.string.proto_vpn_none)
                            ProtoGroup(
                                rows = listOf<@Composable () -> Unit>({
                                    ProtoRow(
                                        label = stringResource(R.string.hiding_vpn_client),
                                        plain = client,
                                        lead = { ProtoRowIcon(ProtoIcons.vpn, "vpn") },
                                        onClick = { pickingVpn = true }
                                    ) { ProtoValue(stringResource(R.string.proto_change)) }
                                })
                            )
                        }
                        if (signal == Signal.CUSTOM_KEYBOARD) item("kbd") {
                            val design = LocalDesign.current
                            val rpSize = when (design) {
                                Design.BENTO, Design.APPLE -> 13f
                                Design.ONEUI -> 13.5f
                                Design.EXPRESSIVE -> 14f
                            }
                            ProtoGroup(
                                rows = listOf<@Composable () -> Unit>({
                                    ProtoRow(
                                        label = stringResource(R.string.hiding_kbd_safe),
                                        plain = kbdSafeLabel ?: stringResource(R.string.hiding_kbd_safe_none),
                                        lead = { ProtoRowIcon(ProtoIcons.kbd, "kbd") },
                                        onClick = { pickingKbd = true }
                                    ) { ProtoValue(stringResource(R.string.proto_change)) }
                                }, {
                                    // `.row.col`: the label, the two ways, and what the chosen one does.
                                    ProtoRow(
                                        label = stringResource(R.string.hiding_kbd_mode),
                                        below = {
                                            ProtoSeg(
                                                options = listOf(
                                                    Hiding.KeyboardMode.SWITCH to stringResource(R.string.hiding_kbd_mode_a),
                                                    Hiding.KeyboardMode.SWITCH_AND_DISABLE to stringResource(R.string.hiding_kbd_mode_b)
                                                ),
                                                selected = kbdMode,
                                                onSelect = { chooseKbdMode(it) },
                                                modifier = Modifier.padding(top = 8.dp),
                                                segWrap = false
                                            )
                                            Text(
                                                stringResource(kbdMode.plainRes()),
                                                fontSize = rpSize.sp,
                                                lineHeight = (rpSize * 1.4f).sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.padding(top = 10.dp)
                                            )
                                        }
                                    )
                                })
                            )
                        }
                        if (carriesSession) item("carries") {
                            ProtoBlock {
                                ProtoWarnLine(
                                    stringResource(
                                        if (feature == AppToggleFeature.HIDE_WIRELESS_DEBUGGING) R.string.hiding_carries_session_wireless
                                        else R.string.hiding_carries_session_usb
                                    )
                                )
                            }
                        }
                        if (perUser) item("wpnotes") { WorkListNotes(workState, running, profile) { profile = ProfileFilter.ALL } }
                        if (!readFailShown) item("search") {
                            ProtoBlock {
                                ProtoSearch(query, { query = it }, stringResource(R.string.app_management_search_hint))
                            }
                        }
                        if (!readFailShown) item("seg") {
                            val on = feature.onLabelRes
                            val off = feature.offLabelRes
                            val opts = if (signal != null) {
                                listOf(ToggleFilter.BLOCKED to stringResource(on), ToggleFilter.ALLOWED to stringResource(off))
                            } else {
                                listOf(ToggleFilter.ALLOWED to stringResource(off), ToggleFilter.BLOCKED to stringResource(on))
                            }
                            ProtoBlock {
                                ProtoSeg(opts, filter, { filter = it })
                                Spacer(Modifier.height(10.dp))
                                ProtoCountLine(
                                    text = stringResource(feature.countRes, blocked.size) + " ·",
                                    action = stringResource(R.string.labs_bulk_actions),
                                    onAction = { bulkSheet = true }
                                )
                            }
                        }
                        val foot = when {
                            signal != null -> null
                            feature == AppToggleFeature.FIREWALL -> R.string.proto_fw_foot
                            readFailShown -> null
                            else -> R.string.labs_autostart_foot
                        }
                        when {
                            loading -> item("loading") {
                                Box(Modifier.fillMaxWidth().padding(vertical = 32.dp), contentAlignment = Alignment.Center) { LoadingIndicator() }
                            }
                            shown.isEmpty() -> item("empty") {
                                val wpEmpty = if (perUser && workState.live && running) profileEmptyText(profile) else null
                                val text = when {
                                    readFailShown -> R.string.labs_read_failed_empty
                                    // Only where the list itself needs Shizuku to be read (Autostart with its
                                    // gate on); the hiding lists are this app's own record, so the prototype's
                                    // wording holds while stopped too.
                                    !running && feature == AppToggleFeature.AUTOSTART && gateOn -> R.string.apps_needs_shizuku
                                    query.isNotBlank() -> R.string.apps_no_match
                                    show.isNotEmpty() -> R.string.apps_filter_empty
                                    filter == ToggleFilter.BLOCKED -> if (signal != null) R.string.proto_empty_hidden else R.string.proto_empty_blocked
                                    else -> if (signal != null) R.string.proto_empty_all_hidden else R.string.proto_empty_all_blocked
                                }
                                val emptyLine = if (wpEmpty != null && !readFailShown && query.isBlank()) wpEmpty else stringResource(text)
                                ProtoGroupSegment(first = true, last = true, gapAfter = foot == null) { ProtoEmpty(emptyLine) }
                                if (foot != null) ProtoGroupFoot(stringResource(foot))
                            }
                            else -> protoGroupItems(
                                items = shown,
                                key = { it.rowKey() },
                                foot = null,
                            ) { pi -> PhoneRow(pi) }
                        }
                        if (!loading && shown.isNotEmpty() && foot != null) item("foot") { ProtoGroupFoot(stringResource(foot)) }
                        if (signal != null) item("note") {
                            ProtoBlock { ProtoNote(stringResource(R.string.proto_sig_note)) }
                        }
                        }
                    }

                    ScrollToTopButton(
                        listState = listState,
                        bottomPadding = bottomPadding,
                        modifier = Modifier.align(Alignment.BottomEnd)
                    )
                }
            }

            // The header's filter button (prototype MENUS.list): kinds to show (not on a hiding
            // list, which is only apps you installed), sort, and Keep apps in place.
            if (filterSheet) {
                ProtoMenuSheet(
                    title = stringResource(R.string.proto_filter_sort),
                    plain = stringResource(R.string.proto_list_filter_plain),
                    doneLabel = stringResource(R.string.proto_done),
                    onDismiss = { filterSheet = false }
                ) {
                    if (!feature.userAppsOnly) ProtoMenuSection(stringResource(R.string.proto_show)) {
                        ProtoChips {
                            listOf(
                                ManageFilter.USER to R.string.manage_filter_user,
                                ManageFilter.SYSTEM to R.string.manage_filter_system,
                                ManageFilter.DISABLED to R.string.manage_filter_disabled,
                                ManageFilter.HIDDEN to R.string.manage_filter_hidden
                            ).forEach { (k, res) ->
                                ProtoChip(stringResource(res), k in show, { show = if (k in show) show - k else show + k })
                            }
                        }
                    }
                    if (perUser && workState.live && running) ProfileFilterSection(profile, apps) { profile = it }
                    ProtoMenuSection(stringResource(R.string.proto_sort)) {
                        ProtoChips {
                            listOf(
                                SortOrder.ALPHABETICAL to R.string.app_management_sort_alphabetical,
                                SortOrder.RECENTLY_INSTALLED to R.string.app_management_sort_last_added,
                                SortOrder.RECENTLY_UPDATED to R.string.app_management_sort_updated
                            ).forEach { (o, res) ->
                                ProtoChip(stringResource(res), sort.order == o, { sort.order = o })
                            }
                        }
                    }
                    ProtoMenuSection {
                        ProtoMenuRows {
                            ProtoRow(
                                label = stringResource(R.string.proto_keep_in_place),
                                plain = stringResource(R.string.proto_keep_in_place_plain),
                                padding = PaddingValues(vertical = 9.dp),
                                onClick = { sort.keepInPlace = !sort.keepInPlace }
                            ) {
                                ExpressiveSwitch(checked = sort.keepInPlace, onCheckedChange = { sort.keepInPlace = it })
                            }
                        }
                    }
                }
            }

            // Bulk actions (prototype sheet bulk-*): the two bulk changes over what is shown, and
            // clearing the pins. Each change still goes through the confirm, progress and result
            // dialogs below.
            if (bulkSheet) {
                ProtoMenuSheet(
                    title = stringResource(R.string.labs_bulk_actions),
                    plain = stringResource(R.string.proto_bulk_plain),
                    doneLabel = stringResource(R.string.proto_cancel),
                    doneInStack = true,
                    protoBody = LocalDesign.current == Design.APPLE || LocalDesign.current == Design.EXPRESSIVE,
                    onDismiss = { bulkSheet = false }
                ) {
                    // `.sheet-a` margin-top 16 (One UI, Apple, Expressive; Bento keeps the section's 12).
                    ProtoMenuSection(top = if (LocalDesign.current == Design.BENTO) 12.dp else 16.dp) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            ProtoButton(
                                stringResource(if (signal != null) R.string.proto_bulk_hide_all else R.string.proto_bulk_block_all),
                                { bulkSheet = false; beginBulk(true) },
                                Modifier.fillMaxWidth(),
                                kind = ProtoBtnKind.PRIMARY,
                                enabled = canBulk,
                                minHeight = protoBulkButtonHeight(),
                                sheet = true
                            )
                            ProtoButton(
                                stringResource(if (signal != null) R.string.proto_bulk_show_all else R.string.proto_bulk_allow_all),
                                { bulkSheet = false; beginBulk(false) },
                                Modifier.fillMaxWidth(),
                                enabled = canBulk,
                                minHeight = protoBulkButtonHeight(),
                                sheet = true
                            )
                            ProtoButton(
                                stringResource(R.string.labs_clear_pins),
                                {
                                    PinnedApps.clear()
                                    pinned = emptySet()
                                    bulkSheet = false
                                },
                                Modifier.fillMaxWidth(),
                                kind = ProtoBtnKind.TEXT,
                                enabled = pinned.isNotEmpty(),
                                minHeight = protoBulkButtonHeight(),
                                sheet = true
                            )
                        }
                    }
                }
            }
        }
    }

    when (val state = bulkToggle) {
        is BulkToggleState.Confirm -> BulkConfirmDialog(
            feature = feature,
            request = state.request,
            onDismiss = { bulkToggle = null },
            onConfirm = { applyBulk(state.request) }
        )

        is BulkToggleState.Running -> BulkProgressDialog(feature, state)
        is BulkToggleState.Finished -> BulkResultDialog(
            feature = feature,
            state = state,
            onDismiss = { bulkToggle = null }
        )

        null -> Unit
    }
}

@Composable
private fun BulkConfirmDialog(
    feature: AppToggleFeature,
    request: BulkToggleRequest,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AppAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.labs_bulk_confirm_title)) },
        text = {
            Column {
                Text(stringResource(R.string.labs_bulk_confirm_count, request.packages.size))
                Text(
                    stringResource(
                        R.string.labs_bulk_confirm_state,
                        stringResource(if (request.block) feature.onLabelRes else feature.offLabelRes)
                    )
                )
                if (request.pinnedSkipped > 0) {
                    Text(
                        stringResource(
                            R.string.labs_bulk_confirm_pinned,
                            request.pinnedSkipped
                        )
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.labs_bulk_confirm_warning),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            PillButton(onClick = onConfirm) {
                Text(stringResource(R.string.labs_bulk_apply))
            }
        },
        dismissButton = {
            PillButtonQuiet(onClick = onDismiss) {
                Text(stringResource(android.R.string.cancel))
            }
        }
    )
}

@Composable
private fun BulkProgressDialog(feature: AppToggleFeature, state: BulkToggleState.Running) {
    val total = state.request.packages.size
    AppAlertDialog(
        onDismissRequest = {},
        title = { Text(stringResource(R.string.labs_bulk_progress_title)) },
        text = {
            Column {
                Text(
                    stringResource(
                        R.string.labs_bulk_confirm_state,
                        stringResource(
                            if (state.request.block) feature.onLabelRes else feature.offLabelRes
                        )
                    ),
                    style = MaterialTheme.typography.bodySmall
                )
                Spacer(modifier = Modifier.height(12.dp))
                LinearProgressIndicator(
                    progress = {
                        if (total == 0) 0f else state.completed.toFloat() / total
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(stringResource(R.string.labs_bulk_progress, state.completed, total))
            }
        },
        confirmButton = {}
    )
}

@Composable
private fun BulkResultDialog(
    feature: AppToggleFeature,
    state: BulkToggleState.Finished,
    onDismiss: () -> Unit
) {
    val changed = state.request.packages.size - state.failed
    AppAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.labs_bulk_result_title)) },
        text = {
            Column {
                Text(
                    if (feature == AppToggleFeature.AUTOSTART) stringResource(
                        R.string.labs_bulk_result_summary_skips, changed, state.failed,
                        state.request.pinnedSkipped, state.request.uidSkipped
                    ) else stringResource(R.string.labs_bulk_result_summary, changed, state.failed),
                    style = MaterialTheme.typography.titleSmall
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    stringResource(
                        R.string.labs_bulk_confirm_state,
                        stringResource(
                            if (state.request.block) feature.onLabelRes else feature.offLabelRes
                        )
                    ),
                    style = MaterialTheme.typography.bodySmall
                )
                if (state.request.pinnedSkipped > 0) {
                    Text(
                        stringResource(
                            R.string.labs_bulk_confirm_pinned,
                            state.request.pinnedSkipped
                        ),
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                if (state.failed > 0) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        if (state.failedLabels.size == 1) stringResource(R.string.labs_bulk_result_failed_one, state.failedLabels[0])
                        else stringResource(R.string.labs_bulk_failed_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        confirmButton = {
            PillButton(onClick = onDismiss) {
                Text(stringResource(R.string.labs_bulk_done))
            }
        }
    )
}

/** The state this feature is about: which apps are blocked, according to its own source. */
private suspend fun readBlocked(
    feature: AppToggleFeature,
    context: android.content.Context
): Set<String> = when {
    // This app's own record, one list per setting: the platform can be asked about a setting
    // but not about which apps asked for it to be hidden.
    feature.signal != null -> Hiding.appsFor(feature.signal)

    // A gate that is off is keeping a list rather than applying it, so what the rows show is what
    // will be put back when it is switched on again.
    !BlockedGates.isEnabled(feature.name) -> BlockedGates.kept(feature.name)

    // One command for every app in the mode.
    // The effective modes, per user (upstream 228b0014); empty when they cannot be read.
    feature == AppToggleFeature.AUTOSTART -> AutoStartGate.restrictions()?.blocked.orEmpty()

    // This app's own record; the platform cannot be asked for the list.
    else -> PackageTools.readFirewallBlockedInstalled(context)
}

@Composable
private fun FirewallModePicker(mode: FirewallMode, enabled: Boolean) {
    val context = LocalContext.current
    val status by SmartForegroundFirewallService.status.collectAsState()
    var expanded by remember { mutableStateOf(false) }
    val canChoose = (enabled || mode != FirewallMode.DEFAULT) &&
        status != SmartForegroundFirewallService.Status.STARTING
    val summary = when (status) {
        SmartForegroundFirewallService.Status.RESTORING -> R.string.firewall_smart_restoring
        SmartForegroundFirewallService.Status.UNAVAILABLE -> R.string.firewall_smart_unavailable
        else -> when (mode) {
            FirewallMode.DEFAULT -> R.string.firewall_mode_summary
            FirewallMode.SMART_FOREGROUND -> R.string.firewall_smart_summary
            FirewallMode.HYBRID -> R.string.firewall_hybrid_summary
        }
    }
    SegmentedCard(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
        ListItem(
            modifier = Modifier.clickable(enabled = canChoose) { expanded = true },
            headlineContent = { Text(stringResource(mode.label)) },
            supportingContent = { Text(stringResource(summary)) },
            trailingContent = {
                Box {
                    Icon(Icons.Filled.ArrowDropDown, stringResource(R.string.firewall_mode_title))
                    DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                        FirewallMode.entries.forEach { choice ->
                            DropdownMenuItem(
                                text = { Text(stringResource(choice.label)) },
                                enabled = choice != mode && (enabled || choice == FirewallMode.DEFAULT),
                                onClick = {
                                    expanded = false
                                    if (!SmartForegroundFirewallService.selectMode(context, choice)) {
                                        AppToast.makeText(
                                            context, R.string.firewall_smart_change_failed,
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                }
                            )
                        }
                    }
                }
            },
            colors = ListItemDefaults.colors(containerColor = Color.Transparent)
        )
    }
}

@Composable
private fun FirewallAppModePicker(
    mode: FirewallAppMode, enabled: Boolean, onSelect: (FirewallAppMode) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        TextButton(onClick = { expanded = true }, enabled = enabled) {
            Text(stringResource(mode.label))
            Icon(Icons.Filled.ArrowDropDown, contentDescription = null)
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            FirewallAppMode.entries.forEach { choice ->
                DropdownMenuItem(
                    text = { Text(stringResource(choice.label)) },
                    enabled = choice != mode,
                    onClick = {
                        expanded = false
                        onSelect(choice)
                    }
                )
            }
        }
    }
}

private val FirewallMode.label: Int
    get() = when (this) {
        FirewallMode.DEFAULT -> R.string.firewall_default_title
        FirewallMode.SMART_FOREGROUND -> R.string.firewall_smart_title
        FirewallMode.HYBRID -> R.string.firewall_hybrid_title
    }

private val FirewallAppMode.label: Int
    get() = when (this) {
        FirewallAppMode.ALWAYS_BLOCK -> R.string.firewall_app_always_block
        FirewallAppMode.FOREGROUND_ONLY -> R.string.firewall_app_foreground_only
    }

/**
 * The prototype's Firewall mode group: the three modes as a segment with what the chosen one does,
 * and, once a dynamic mode is chosen, the row saying whether its rules are being applied.
 */
@Composable
private fun FirewallModeGroup(mode: FirewallMode, enabled: Boolean) {
    val context = LocalContext.current
    val status by SmartForegroundFirewallService.status.collectAsState()
    val canChoose = (enabled || mode != FirewallMode.DEFAULT) &&
        status != SmartForegroundFirewallService.Status.STARTING
    val modePlain = when (mode) {
        FirewallMode.DEFAULT -> R.string.proto_fw_mode_default_plain
        FirewallMode.SMART_FOREGROUND -> R.string.proto_fw_mode_smart_plain
        FirewallMode.HYBRID -> R.string.proto_fw_mode_hybrid_plain
    }
    // `.row.col` in each prototype: the design's row padding, then `.rp` (size / line height) 10dp below.
    val design = LocalDesign.current
    val (padH, padV) = when (design) {
        Design.BENTO -> 16.dp to 12.dp
        Design.APPLE -> 16.dp to 11.dp
        Design.ONEUI -> 24.dp to 14.dp
        Design.EXPRESSIVE -> 16.dp to 14.dp
    }
    val (rpSize, rpLine) = when (design) {
        Design.BENTO -> 13f to 1.4f
        Design.APPLE -> 13f to 1.35f
        Design.ONEUI -> 13.5f to 1.4f
        Design.EXPRESSIVE -> 14f to 1.4f
    }
    val rows = buildList<@Composable () -> Unit> {
        add {
            Column(Modifier.fillMaxWidth().padding(horizontal = padH, vertical = padV)) {
                ProtoSeg(
                    options = FirewallMode.entries.map {
                        it to stringResource(if (it == FirewallMode.SMART_FOREGROUND) R.string.proto_fw_mode_smart else it.label)
                    },
                    selected = mode,
                    onSelect = { choice ->
                        if (choice != mode && (enabled || choice == FirewallMode.DEFAULT)) {
                            if (!SmartForegroundFirewallService.selectMode(context, choice)) {
                                AppToast.makeText(context, R.string.firewall_smart_change_failed, Toast.LENGTH_SHORT).show()
                            }
                        }
                    },
                    enabled = canChoose,
                    segWrap = false
                )
                Text(
                    stringResource(modePlain),
                    fontSize = rpSize.sp,
                    lineHeight = (rpSize * rpLine).sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    // `<p class="rp">`: 8px column gap + 2px margin-top; the browser's default
                    // `p` margin-bottom (1em = the .rp font size) stays under it.
                    modifier = Modifier.padding(top = 10.dp, bottom = rpSize.dp)
                )
            }
        }
        if (mode != FirewallMode.DEFAULT) add {
            val watching = status == SmartForegroundFirewallService.Status.WATCHING
            ProtoRow(
                label = stringResource(if (watching) R.string.proto_fw_dynamic_on else R.string.proto_fw_dynamic_off),
                plain = stringResource(
                    when {
                        watching -> R.string.proto_fw_dynamic_on_plain
                        status == SmartForegroundFirewallService.Status.RESTORING -> R.string.firewall_smart_restoring
                        else -> R.string.firewall_smart_unavailable
                    }
                ),
                lead = { ProtoRowIcon(ProtoIcons.bolt, "bolt") },
                // `btn(smartRunning ? 'Stop' : 'Start', …, 'tonal sm')`. Stop is the notification's
                // own stop (back to Default); Start asks for the chosen mode again.
                trailing = {
                    ProtoButton(
                        stringResource(if (watching) R.string.action_stop else R.string.action_start),
                        {
                            val target = if (watching) FirewallMode.DEFAULT else mode
                            if (!SmartForegroundFirewallService.selectMode(context, target)) {
                                AppToast.makeText(context, R.string.firewall_smart_change_failed, Toast.LENGTH_SHORT).show()
                            }
                        },
                        small = true,
                        enabled = watching || (enabled && status != SmartForegroundFirewallService.Status.STARTING)
                    )
                }
            )
        }
    }
    ProtoGroup(
        title = stringResource(R.string.proto_fw_mode),
        plain = stringResource(R.string.proto_fw_mode_plain),
        rows = rows
    )
}

/** What a hiding list's hero says it does, in the prototype's words. */
private fun Signal.protoPlain(): Int = when (this) {
    Signal.DEVELOPER_OPTIONS -> R.string.proto_sig_dev
    Signal.USB_DEBUGGING -> R.string.proto_sig_usb
    Signal.WIRELESS_DEBUGGING -> R.string.proto_sig_wifi
    Signal.ACCESSIBILITY -> R.string.proto_sig_a11y
    Signal.PRIVATE_DNS -> R.string.proto_sig_dns
    Signal.VPN -> R.string.proto_sig_vpn
    Signal.CUSTOM_KEYBOARD -> R.string.proto_sig_kbd
}

/** What each way of hiding the keyboard does, in the prototype's words. */
private fun Hiding.KeyboardMode.plainRes(): Int = when (this) {
    Hiding.KeyboardMode.SWITCH -> R.string.hiding_kbd_mode_a_plain
    Hiding.KeyboardMode.SWITCH_AND_DISABLE -> R.string.hiding_kbd_mode_b_plain
}

/** The same, said of one app on the list. */
private fun Signal.protoRowPlain(): Int = when (this) {
    Signal.DEVELOPER_OPTIONS -> R.string.proto_sig_row_dev
    Signal.USB_DEBUGGING -> R.string.proto_sig_row_usb
    Signal.WIRELESS_DEBUGGING -> R.string.proto_sig_row_wifi
    Signal.ACCESSIBILITY -> R.string.proto_sig_row_a11y
    Signal.PRIVATE_DNS -> R.string.proto_sig_row_dns
    Signal.VPN -> R.string.proto_sig_row_vpn
    Signal.CUSTOM_KEYBOARD -> R.string.proto_sig_row_kbd
}

/** Debug seed: the last seeded work copy stands in for an app under a UID rule. */
private fun seedUidRule(apps: List<PackageInfo>): Set<String> =
    if (WorkProfiles.seed == null) emptySet()
    else apps.lastOrNull { WorkProfiles.isWork(it) && it.applicationInfo != null }?.let { setOf(it.firewallKey()) }.orEmpty()
