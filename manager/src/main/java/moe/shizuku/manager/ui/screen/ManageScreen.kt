package moe.shizuku.manager.ui.screen

import moe.shizuku.manager.ui.component.ProtoIcons
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableStateMapOf
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import moe.shizuku.manager.receiver.ShizukuReceiverStarter
import moe.shizuku.manager.utils.ShizukuStateMachine
import moe.shizuku.manager.ui.theme.LocalDesign
import moe.shizuku.manager.ui.theme.Design
import moe.shizuku.manager.ui.component.ProtoAvatar
import moe.shizuku.manager.ui.component.ProtoBlock
import moe.shizuku.manager.ui.component.ProtoBtnKind
import moe.shizuku.manager.ui.component.ProtoButton
import moe.shizuku.manager.ui.component.ProtoChevron
import moe.shizuku.manager.ui.component.ProtoChip
import moe.shizuku.manager.ui.component.ProtoChips
import moe.shizuku.manager.ui.component.ProtoEmpty
import moe.shizuku.manager.ui.component.ProtoIconButton
import moe.shizuku.manager.ui.component.ProtoMenuSection
import moe.shizuku.manager.ui.component.ProtoMenuSheet
import moe.shizuku.manager.ui.component.ProtoNote
import moe.shizuku.manager.ui.component.ProtoRow
import moe.shizuku.manager.ui.component.ProtoSearch
import moe.shizuku.manager.ui.component.ProtoSelBar
import moe.shizuku.manager.ui.component.ProtoStopNote
import moe.shizuku.manager.ui.component.ProtoToolButton
import moe.shizuku.manager.ui.component.protoAvatarSize
import moe.shizuku.manager.ui.component.protoGroupItems
import moe.shizuku.manager.ui.component.protoStopNoteBottom
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.util.Log
import moe.shizuku.manager.ui.component.televisionTextInput
import moe.shizuku.manager.AppConstants
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material.icons.filled.Sort
import androidx.compose.material.icons.outlined.PushPin
import moe.shizuku.manager.ui.component.AppAlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import moe.shizuku.manager.ui.component.TopAppBar
import moe.shizuku.manager.ui.component.RefreshBox
import moe.shizuku.manager.ui.component.TelevisionRefreshButton
import moe.shizuku.manager.ui.component.WatchSearchField
import moe.shizuku.manager.ui.theme.LocalWatch
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import moe.shizuku.manager.R
import moe.shizuku.manager.manage.APP_OPS
import moe.shizuku.manager.manage.AppOpChoice
import moe.shizuku.manager.manage.InstalledPackages
import moe.shizuku.manager.manage.OpMode
import moe.shizuku.manager.manage.PackageTools
import moe.shizuku.manager.manage.PinnedApps
import moe.shizuku.manager.manage.FirewallKey
import moe.shizuku.manager.manage.WorkProfiles
import moe.shizuku.manager.manage.firewallKey
import moe.shizuku.manager.ui.component.AppToast
import moe.shizuku.manager.ui.component.ProfileFilter
import moe.shizuku.manager.ui.component.ProfileFilterSection
import moe.shizuku.manager.ui.component.WorkAvatar
import moe.shizuku.manager.ui.component.WorkIcons
import moe.shizuku.manager.ui.component.WorkListNotes
import moe.shizuku.manager.ui.component.rememberWorkState
import moe.shizuku.manager.ui.component.workBadge
import moe.shizuku.manager.ui.component.AppFilterChip
import moe.shizuku.manager.ui.component.appLabel
import moe.shizuku.manager.ui.component.packageLine
import moe.shizuku.manager.ui.component.rowKey
import moe.shizuku.manager.ui.component.AppIcon
import moe.shizuku.manager.ui.component.AppRowLine
import moe.shizuku.manager.ui.component.AppStatusChips
import moe.shizuku.manager.ui.component.ScrollToTopButton
import moe.shizuku.manager.ui.component.CenteredMessage
import moe.shizuku.manager.ui.component.ChoiceRow
import moe.shizuku.manager.ui.component.ChipEmphasis
import moe.shizuku.manager.ui.component.PillButton
import moe.shizuku.manager.ui.component.PillButtonQuiet
import moe.shizuku.manager.ui.component.SegmentedCard
import moe.shizuku.manager.ui.component.SegmentedListItem
import moe.shizuku.manager.ui.component.StatusChip

/** Which slice of the installed apps to list. */
enum class ManageFilter {
    ALL,

    /** Apps the user brought, which are the safe ones to change. */
    USER,

    /** Apps that came with the system image, where changing anything is riskier. */
    SYSTEM,

    /**
     * Apps that are installed but not running: disabled with the package manager, or
     * suspended. Both mean the same thing to whoever is looking for them here.
     */
    DISABLED,

    /**
     * Apps with no launcher entry, so they never appear in the app drawer services,
     * system pieces and background components. The same meaning the Apps tab gives it.
     */
    HIDDEN
}

@StringRes
private fun ManageFilter.labelRes(): Int = when (this) {
    ManageFilter.ALL -> R.string.manage_filter_all
    ManageFilter.USER -> R.string.manage_filter_user
    ManageFilter.SYSTEM -> R.string.manage_filter_system
    ManageFilter.DISABLED -> R.string.manage_filter_disabled
    ManageFilter.HIDDEN -> R.string.manage_filter_hidden
}

/** The next filter on a watch, where one chip takes the place of five. */
private fun ManageFilter.next(): ManageFilter = when (this) {
    ManageFilter.ALL -> ManageFilter.USER
    ManageFilter.USER -> ManageFilter.SYSTEM
    ManageFilter.SYSTEM -> ManageFilter.DISABLED
    ManageFilter.DISABLED -> ManageFilter.HIDDEN
    ManageFilter.HIDDEN -> ManageFilter.ALL
}

private data class BulkTarget(
    val packageName: String,
    val label: String,
    /** The [FirewallKey]: a work copy is its own target, changed under its own user. */
    val key: String = packageName
)

private data class BulkRequest(
    val choice: AppOpChoice,
    val mode: OpMode,
    val targets: List<BulkTarget>
)

private data class BulkOutcome(
    val packageName: String,
    val label: String,
    val changed: Boolean,
    val key: String = packageName
)

private data class BulkReport(
    val choice: AppOpChoice,
    val mode: OpMode,
    val outcomes: List<BulkOutcome>
)

private sealed interface BulkState {
    data class Confirm(val request: BulkRequest) : BulkState
    data class Running(val request: BulkRequest, val completed: Int) : BulkState
    data class Finished(val report: BulkReport) : BulkState
}

/**
 * The Manage tab: every installed app, and behind each one the things that are normally
 * only reachable from a computer system permissions, app ops, run state and battery
 * policy.
 *
 * Unlike the Apps tab this list is read straight from the local package manager, so it
 * works with Shizuku stopped; only the rows that change something need the server, and
 * they say so instead of failing.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ManageScreen(
    bottomPadding: Dp,
    onBack: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val pm = context.packageManager

    var apps by remember { mutableStateOf<List<PackageInfo>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    // Pull-to-refresh. While this is set the list is being read again behind the rows
    // already on screen, so the gesture's own indicator stands in for the page spinner
    // and the list never blinks back to blank.
    var refreshing by remember { mutableStateOf(false) }
    var refreshKey by remember { mutableIntStateOf(0) }
    var query by remember { mutableStateOf("") }
    var searchOpen by remember { mutableStateOf(false) }
    // The order this list was last left in. Defaults to A-Z.
    val sort = rememberAppSort("APP_OPS")
    var sortMenu by remember { mutableStateOf(false) }
    var filter by remember { mutableStateOf(ManageFilter.ALL) }
    // Personal or work copies only; shown in the filter sheet while a work profile is listed.
    var profile by remember { mutableStateOf(ProfileFilter.initial()) }
    // The open app is remembered across rotation, like the tab itself: coming back should
    // not drop you out of the app you were reading.
    var openPackage by rememberSaveable { mutableStateOf<String?>(null) }
    // Debug builds: a capture script can open one app's page straight from adb.
    val debugRequest = moe.shizuku.manager.ui.DebugNav.request
    LaunchedEffect(debugRequest?.nonce) { debugRequest?.pkg?.let { openPackage = it } }
    // Bumped whenever something changed, to re-read the list (a removed app belongs under
    // a different filter afterwards).
    var version by remember { mutableIntStateOf(0) }
    // Selecting apps is its own mode: while it is open the rows pick apps instead of
    // opening them, and the batch editor applies one app op to the whole set.
    var selecting by remember { mutableStateOf(false) }
    var selected by remember { mutableStateOf<Set<String>>(emptySet()) }
    var pinned by remember { mutableStateOf(PinnedApps.all()) }
    var bulkPicker by remember { mutableStateOf(false) }
    var bulkState by remember { mutableStateOf<BulkState?>(null) }
    val scope = rememberCoroutineScope()
    var filterSheet by remember { mutableStateOf(false) }
    var running by remember { mutableStateOf(ShizukuStateMachine.isRunning()) }
    DisposableEffect(Unit) {
        val listener: (ShizukuStateMachine.State) -> Unit = { running = it == ShizukuStateMachine.State.RUNNING }
        ShizukuStateMachine.addListener(listener)
        onDispose { ShizukuStateMachine.removeListener(listener) }
    }
    // One UI rows: "N app ops · M changed", read per app while Shizuku runs.
    val opCounts = remember { mutableStateMapOf<String, Pair<Int, Int>>() }
    val opGate = remember { Semaphore(2) }
    LaunchedEffect(version, running) { opCounts.clear() }
    val workState = rememberWorkState(version, running)

    // Which version the list has been read for, so that opening this screen twice cannot read
    // it twice: the second read would put the cost back on a screen that already has an
    // answer.
    var loadedFor by remember { mutableIntStateOf(-1) }

    // Reading every installed package, and then asking about each one, is the most expensive
    // thing this app does, which is why it happens on open rather than for a page nobody asked
    // for: this screen is a tile on the Labs tab, so it exists only once somebody opened it,
    // and the placeholder rows stand in while it reads.
    LaunchedEffect(version, refreshKey) {
        // A pull starts from a list that is already on screen, so it is the one case that
        // skips the guard: reading again is the whole point of the gesture. Every other
        // trigger still waits until its version is the one that was read.
        if (!refreshing && loadedFor == version) return@LaunchedEffect

        loading = true
        Log.d(AppConstants.TAG, "Manage: reading the installed packages")
        apps = withContext(Dispatchers.IO) {
            @Suppress("DEPRECATION")
            InstalledPackages.all(context, PackageManager.MATCH_UNINSTALLED_PACKAGES)
        }
        loadedFor = version
        loading = false
        refreshing = false
    }

    // An app that is no longer installed keeps its row but has no application record, so it
    // belongs to neither half it stays reachable through All, where its row says so.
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
    val removedPackages = remember(apps) {
        apps.filter { it.applicationInfo == null }.map { it.firewallKey() }.toSet()
    }

    // Worked out off the main thread, and once per loaded list: it is a package manager
    // question per app, and the chip needs its size before anyone picks it.
    var launcherless by remember { mutableStateOf(emptySet<String>()) }
    var derivedFor by remember { mutableIntStateOf(-1) }
    LaunchedEffect(apps, version) {
        if (apps.isEmpty()) {
            launcherless = emptySet()
            return@LaunchedEffect
        }
        if (derivedFor == version) return@LaunchedEffect
        launcherless = withContext(Dispatchers.IO) {
            InstalledPackages.launcherless(context, apps)
        }
        derivedFor = version
    }

    val shown = remember(
        apps, query, sort.order, filter,
        systemPackages, userPackages, disabledPackages, launcherless, pinned, profile, workState.live
    ) {
        val byFilter = when (filter) {
            ManageFilter.ALL -> apps
            ManageFilter.USER -> apps.filter { it.firewallKey() in userPackages }
            ManageFilter.SYSTEM -> apps.filter { it.firewallKey() in systemPackages }
            ManageFilter.DISABLED -> apps.filter { it.firewallKey() in disabledPackages }
            ManageFilter.HIDDEN -> apps.filter { it.firewallKey() in launcherless }
        }
        val trimmed = query.trim()
        val filtered = if (trimmed.isBlank()) {
            byFilter
        } else {
            byFilter.filter {
                appLabel(pm, it).contains(trimmed, ignoreCase = true) ||
                    it.packageName.contains(trimmed, ignoreCase = true)
            }
        }
        // The chosen order first, then pinned apps on top of it with a stable sort, so the
        // order inside each group is still the one that was asked for.
        filtered.sortedForDisplay(sort.order) { appLabel(pm, it) }
            .sortedBy { it.firewallKey() !in pinned }
            .filter { !workState.live || profile.keeps(it) }
    }

    if (selecting) {
        BackHandler {
            selecting = false
            selected = emptySet()
        }
    }

    val open = openPackage
    if (open != null) {
        BackHandler { openPackage = null }
        AppDetailScreen(
            packageName = FirewallKey.packageOf(open),
            userId = FirewallKey.userIdOf(open),
            bottomPadding = bottomPadding,
            onBack = { openPackage = null },
            onChanged = { version++ }
        )
        return
    }

    val refresh: () -> Unit = {
        refreshing = true
        // The hidden set is worked out per list, so a re-read has to ask for it
        // again too: a pull is how you pick up an app installed elsewhere.
        derivedFor = -1
        refreshKey++
    }

    // Runs the reviewed batch one verified write at a time, updating progress after each
    // app and keeping every outcome for the result screen.
    fun applyBulk(request: BulkRequest) {
        if (request.targets.isEmpty()) return
        bulkState = BulkState.Running(request, 0)
        scope.launch {
            val outcomes = mutableListOf<BulkOutcome>()
            for (target in request.targets) {
                val changed = withContext(Dispatchers.IO) {
                    runCatching {
                        PackageTools.setOp(
                            context,
                            target.packageName,
                            request.choice.name,
                            request.mode,
                            FirewallKey.userIdOf(target.key)
                        )
                    }.getOrDefault(false)
                }
                outcomes += BulkOutcome(target.packageName, target.label, changed, target.key)
                bulkState = BulkState.Running(request, outcomes.size)
            }
            selecting = false
            selected = emptySet()
            bulkState = BulkState.Finished(
                BulkReport(request.choice, request.mode, outcomes)
            )
        }
    }

    // One UI (prototype `appops`): large title, the stopped note, a note, the page's search and
    // one grouped list; filter and sort live in the header's sheet, touch and hold selects.
    if (LocalDesign.current == Design.ONEUI && !LocalWatch.current) Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            title = {
                Text(
                    if (selecting) stringResource(R.string.manage_selected_count, selected.size)
                    else stringResource(R.string.tab_manage)
                )
            },
            windowInsets = watchTopAppBarInsets(),
            navigationIcon = {
                if (selecting) {
                    IconButton(onClick = { selecting = false; selected = emptySet() }) {
                        Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.manage_selection_close))
                    }
                } else if (onBack != null) {
                    IconButton(onClick = onBack) { Icon(ProtoIcons.back, contentDescription = null) }
                }
            },
            actions = {
                ProtoToolButton(
                    icon = ProtoIcons.filter,
                    label = stringResource(R.string.proto_filter_sort),
                    onClick = { filterSheet = true },
                    active = filter != ManageFilter.ALL
                )
            }
        )
        Box(Modifier.fillMaxWidth().weight(1f)) {
            val listState = rememberLazyListState()
            LaunchedEffect(running) { if (!running) listState.scrollToItem(0) }
            RefreshBox(isRefreshing = refreshing, onRefresh = refresh, modifier = Modifier.fillMaxSize()) {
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
                                onStart = { ShizukuReceiverStarter.start(context, userInitiated = true, reason = "app-ops") }
                            )
                        }
                    }
                    item("note") { ProtoBlock { ProtoNote(stringResource(R.string.proto_appops_note)) } }
                    if (selecting) item("selbar") {
                        ProtoBlock {
                            ProtoSelBar(stringResource(R.string.manage_selected_count, selected.size)) {
                                ProtoButton(
                                    stringResource(R.string.manage_bulk_action), { bulkPicker = true },
                                    small = true, enabled = selected.isNotEmpty() && running
                                )
                                ProtoButton(
                                    stringResource(R.string.proto_cancel), { selecting = false; selected = emptySet() },
                                    kind = ProtoBtnKind.TEXT, small = true
                                )
                            }
                        }
                    }
                    item("wpnotes") { WorkListNotes(workState, running, profile) { profile = ProfileFilter.ALL } }
                    item("search") {
                        ProtoBlock {
                            ProtoSearch(query, { query = it }, stringResource(R.string.manage_search_hint))
                        }
                    }
                    if (shown.isEmpty()) item("empty") {
                        if (loading) Box(Modifier.fillMaxWidth().padding(vertical = 28.dp), contentAlignment = Alignment.Center) { LoadingIndicator() }
                        else ProtoEmpty(
                            stringResource(
                                when {
                                    query.isNotBlank() -> R.string.apps_no_match
                                    filter != ManageFilter.ALL -> R.string.manage_filter_empty
                                    profile != ProfileFilter.ALL && workState.live ->
                                        if (profile == ProfileFilter.WORK) R.string.wp_empty_work else R.string.wp_empty_personal
                                    else -> R.string.manage_empty
                                }
                            )
                        )
                    } else protoGroupItems(shown, key = { it.rowKey() }) { pi ->
                        val key = pi.firewallKey()
                        val removed = key in removedPackages
                        val isPinned = key in pinned
                        val label = appLabel(pm, pi)
                        val workUser = FirewallKey.userIdOf(key)
                        val work = WorkProfiles.isWork(workUser)
                        // Read per row as it comes on screen, two at a time, and kept for the list.
                        val counts = opCounts[key]
                        if (running && counts == null && !removed) LaunchedEffect(key, version) {
                            val c = opGate.withPermit {
                                withContext(Dispatchers.IO) { PackageTools.opCounts(context, pi.packageName, workUser) }
                            }
                            if (c != null) opCounts[key] = c
                        }
                        fun pick() {
                            selected = if (key in selected) selected - key else selected + key
                        }
                        ProtoRow(
                            label = label,
                            plain = if (work && removed) stringResource(R.string.wp_removed_plain)
                                else counts?.let { stringResource(R.string.proto_appops_counts, it.first, it.second) }
                                ?: pi.packageLine(),
                            badge = if (work) workBadge(workState.paused, removed) else null,
                            badgeIcon = if (work) WorkIcons.work else null,
                            lead = {
                                WorkAvatar(work) {
                                    ProtoAvatar(label, MaterialTheme.colorScheme.primary) {
                                        if (!removed) AppIcon(pi.packageName, size = protoAvatarSize())
                                    }
                                }
                            },
                            selected = selecting && key in selected,
                            onClick = { if (selecting) pick() else openPackage = key },
                            onLongClick = {
                                if (!isPinned) {
                                    selecting = true
                                    pick()
                                }
                            }
                        ) {
                            // A copy removed from the work profile only: Restore puts it back there.
                            if (work && removed && !selecting) ProtoButton(
                                stringResource(R.string.wp_restore),
                                {
                                    scope.launch {
                                        val ok = withContext(Dispatchers.IO) {
                                            runCatching { PackageTools.restoreSystemApp(context, pi.packageName, workUser) }.getOrDefault(false)
                                        }
                                        AppToast.makeText(
                                            context,
                                            context.getString(if (ok) R.string.wp_restored else R.string.wp_restore_failed, label),
                                            android.widget.Toast.LENGTH_SHORT
                                        ).show()
                                        if (ok) version++
                                    }
                                },
                                small = true, enabled = running
                            )
                            ProtoIconButton(
                                ProtoIcons.pin,
                                stringResource(if (isPinned) R.string.manage_unpin_app else R.string.manage_pin_app),
                                {
                                    val nowPinned = PinnedApps.toggle(key)
                                    pinned = if (nowPinned) pinned + key else pinned - key
                                    if (nowPinned) selected = selected - key
                                },
                                dim = !isPinned
                            )
                            if (selecting) Checkbox(checked = key in selected, onCheckedChange = null)
                            else ProtoChevron()
                        }
                    }
                }
            }
            ScrollToTopButton(listState = listState, bottomPadding = bottomPadding, modifier = Modifier.align(Alignment.BottomEnd))
        }

        // The header's filter button (prototype MENUS.list): which apps, the order, and pins on top.
        if (filterSheet) {
            ProtoMenuSheet(
                title = stringResource(R.string.proto_filter_sort),
                plain = stringResource(R.string.proto_list_filter_plain),
                doneLabel = stringResource(R.string.proto_done),
                onDismiss = { filterSheet = false }
            ) {
                ProtoMenuSection(stringResource(R.string.proto_show)) {
                    ProtoChips {
                        ManageFilter.entries.forEach { option ->
                            ProtoChip(stringResource(option.labelRes()), filter == option, { filter = option })
                        }
                    }
                }
                if (workState.live && running) ProfileFilterSection(profile, apps) { profile = it }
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
            }
        }
    } else
    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            ownSearch = true,
            large = false,
            title = {
                Text(
                    if (selecting) {
                        stringResource(R.string.manage_selected_count, selected.size)
                    } else {
                        stringResource(R.string.tab_manage)
                    },
                    style = if (LocalWatch.current) {
                        MaterialTheme.typography.titleSmall
                    } else {
                        MaterialTheme.typography.titleLarge
                    },
                    maxLines = if (LocalWatch.current) 1 else Int.MAX_VALUE,
                    overflow = if (LocalWatch.current) TextOverflow.Ellipsis else TextOverflow.Clip
                )
            },
            windowInsets = watchTopAppBarInsets(),
            // Shown when this is opened from the Labs list rather than being the page: it is a
            // detail over the tabs then, with no bar underneath to go back to.
            navigationIcon = {
                if (selecting) {
                    IconButton(onClick = { selecting = false; selected = emptySet() }) {
                        Icon(
                            Icons.Filled.Close,
                            contentDescription = stringResource(R.string.manage_selection_close)
                        )
                    }
                } else if (onBack != null) {
                    IconButton(onClick = onBack) {
                        Icon(
                            ProtoIcons.back,
                            contentDescription = null
                        )
                    }
                }
            },
            actions = {
                if (selecting) {
                    // Select all is scoped to what is shown, so a search or filter is a way
                    // to pick a subset instead of having to tap every row.
                    val selectableNames = shown.mapTo(HashSet()) { it.firewallKey() } - pinned
                    val allShownSelected = selectableNames.isNotEmpty() &&
                        selected.containsAll(selectableNames)
                    IconButton(
                        onClick = {
                            selected = if (allShownSelected) {
                                selected - selectableNames
                            } else {
                                selected + selectableNames
                            }
                        },
                        enabled = selectableNames.isNotEmpty()
                    ) {
                        Icon(
                            Icons.Filled.SelectAll,
                            contentDescription = stringResource(
                                if (allShownSelected) R.string.manage_clear_selection
                                else R.string.manage_select_all
                            )
                        )
                    }
                } else {
                    IconButton(
                        onClick = { selecting = true },
                        enabled = shown.isNotEmpty()
                    ) {
                        Icon(
                            Icons.Filled.Checklist,
                            contentDescription = stringResource(R.string.manage_select)
                        )
                    }
                    TelevisionRefreshButton(refreshing, refresh)
                    IconButton(onClick = { sortMenu = true }) {
                        Icon(Icons.Filled.Sort, contentDescription = null)
                    }
                    DropdownMenu(expanded = sortMenu, onDismissRequest = { sortMenu = false }) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.app_management_sort_alphabetical)) },
                            onClick = { sort.order = SortOrder.ALPHABETICAL; sortMenu = false }
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.app_management_sort_last_added)) },
                            onClick = { sort.order = SortOrder.RECENTLY_INSTALLED; sortMenu = false }
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.app_management_sort_updated)) },
                            onClick = { sort.order = SortOrder.RECENTLY_UPDATED; sortMenu = false }
                        )
                    }
                }
            }
        )

        // Each chip gets an equal slot and shrinks its label to fit. A wide font changes the
        // text size, not the number of rows. On a watch the five choices become one chip and a
        // menu: five chips and a search button left the chosen one with no room for its name.
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (LocalWatch.current) {
                AppFilterChip(
                    modifier = Modifier.weight(1f),
                    label = stringResource(filter.labelRes()),
                    count = when (filter) {
                        ManageFilter.ALL -> apps.size
                        ManageFilter.USER -> userPackages.size
                        ManageFilter.SYSTEM -> systemPackages.size
                        ManageFilter.DISABLED -> disabledPackages.size
                        ManageFilter.HIDDEN -> launcherless.size
                    },
                    selected = true,
                    onClick = { filter = filter.next() }
                )
                IconButton(onClick = {
                    searchOpen = !searchOpen
                    if (!searchOpen) query = ""
                }) {
                    Icon(
                        if (searchOpen) Icons.Filled.Close else Icons.Filled.Search,
                        contentDescription = stringResource(R.string.manage_search_hint)
                    )
                }
            } else {
                ManageFilter.entries.forEach { option ->
                    val count = when (option) {
                        ManageFilter.ALL -> apps.size
                        ManageFilter.USER -> userPackages.size
                        ManageFilter.SYSTEM -> systemPackages.size
                        ManageFilter.DISABLED -> disabledPackages.size
                        ManageFilter.HIDDEN -> launcherless.size
                    }
                    AppFilterChip(
                        modifier = Modifier.weight(1f),
                        label = stringResource(option.labelRes()),
                        count = count,
                        selected = filter == option,
                        onClick = { filter = option }
                    )
                }
            }
        }

        if (LocalWatch.current) {
            if (searchOpen) {
                WatchSearchField(
                    query = query,
                    hint = stringResource(R.string.manage_search_hint),
                    onQuery = { query = it }
                )
            }
        } else OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .televisionTextInput(MaterialTheme.shapes.extraLarge),
            placeholder = { Text(stringResource(R.string.manage_search_hint)) },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { query = "" }) {
                        Icon(Icons.Filled.Close, contentDescription = stringResource(android.R.string.cancel))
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

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            val listState = rememberLazyListState()
            RefreshBox(
                isRefreshing = refreshing,
                onRefresh = refresh,
                modifier = Modifier.fillMaxSize()
            ) {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    top = 4.dp,
                    end = 16.dp,
                    bottom = bottomPadding + if (selecting) 88.dp else 0.dp
                ),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(shown, key = { it.rowKey() }) { pi ->
                    val key = pi.firewallKey()
                    val removed = key in removedPackages

                    SegmentedCard {
                        SegmentedListItem(
                            onClick = {
                                if (selecting) {
                                    selected = if (key in selected) {
                                        selected - key
                                    } else {
                                        selected + key
                                    }
                                } else {
                                    openPackage = key
                                }
                            },
                            leadingContent = {
                                // A removed app has no icon to load the row keeps the
                                // space so the labels stay aligned with the rest.
                                if (removed) Box(modifier = Modifier.padding(20.dp)) else WorkAvatar(WorkProfiles.isWork(pi)) { AppIcon(pi) }
                            },
                            headlineContent = { Text(appLabel(pm, pi)) },
                            // The name has the whole first line now; the package, the chips and
                            // the arrow share the line under it, and the package gives way.
                            supportingContent = {
                                AppRowLine(pi.packageLine()) {
                                    // The same chips every app list carries, worked out in one
                                    // place: what kind of app it is, and what is worth
                                    // knowing about it.
                                    AppStatusChips(
                                        pi,
                                        hidden = key in launcherless,
                                        removed = removed
                                    )
                                    IconButton(
                                        onClick = {
                                            val nowPinned = PinnedApps.toggle(key)
                                            pinned = if (nowPinned) {
                                                pinned + key
                                            } else {
                                                pinned - key
                                            }
                                            if (nowPinned) {
                                                selected = selected - key
                                            }
                                        }
                                    ) {
                                        Icon(
                                            Icons.Outlined.PushPin,
                                            contentDescription = stringResource(
                                                if (key in pinned) R.string.manage_unpin_app
                                                else R.string.manage_pin_app
                                            ),
                                            tint = if (key in pinned) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            }
                                        )
                                    }
                                    if (!selecting) {
                                        Icon(
                                            Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            },
                            trailingContent = if (selecting) {
                                {
                                    Checkbox(
                                        checked = key in selected,
                                        onCheckedChange = null
                                    )
                                }
                            } else {
                                null
                            },
                            // Centred, so the chip and the arrow sit against the row rather than
                            // level with its first line, and the row's own padding keeps them off
                            // the card's edge.
                            centerSlots = true
                        )
                    }
                }
            }

            // While the first read is in flight the rows are stood in for rather than left
            // as a blank page with a spinner over it; the list keeps its shape and the wait
            // is spent looking at where the content will be. A pull is not this case: the
            // rows already there stay, which is why the skeleton asks for an empty list too.
            if (loading && shown.isEmpty()) {
                CenteredMessage { LoadingIndicator() }
            }

            if (!loading && shown.isEmpty()) {
                CenteredMessage {
                    when {
                        query.isNotBlank() -> Text(
                            text = stringResource(R.string.apps_no_match),
                            style = MaterialTheme.typography.bodyMedium,
                            textAlign = TextAlign.Center
                        )

                        filter != ManageFilter.ALL -> Text(
                            text = stringResource(R.string.manage_filter_empty),
                            style = MaterialTheme.typography.bodyMedium,
                            textAlign = TextAlign.Center
                        )

                        else -> Text(
                            text = stringResource(R.string.manage_empty),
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

            if (selecting) {
                Surface(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth(),
                    tonalElevation = 4.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.manage_selected_count, selected.size),
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier.weight(1f)
                        )
                        PillButton(
                            onClick = { bulkPicker = true },
                            enabled = selected.isNotEmpty()
                        ) {
                            Text(stringResource(R.string.manage_bulk_action))
                        }
                    }
                }
            }
        }
    }

    if (bulkPicker) {
        BulkOpDialog(
            count = selected.size,
            onDismiss = { bulkPicker = false },
            onApply = { choice, mode ->
                bulkPicker = false
                val targets = selected.map { key ->
                    val info = apps.firstOrNull { it.firewallKey() == key }
                    val packageName = FirewallKey.packageOf(key)
                    val label = info?.let { appLabel(pm, it) } ?: packageName
                    BulkTarget(
                        packageName = packageName,
                        // A work copy says so in the review list.
                        label = if (WorkProfiles.isWork(FirewallKey.userIdOf(key))) context.getString(R.string.wp_app_work_suffix, label) else label,
                        key = key
                    )
                }.sortedBy { it.label.lowercase() }
                if (targets.isNotEmpty()) {
                    bulkState = BulkState.Confirm(BulkRequest(choice, mode, targets))
                }
            }
        )
    }

    when (val state = bulkState) {
        is BulkState.Confirm -> BulkConfirmDialog(
            request = state.request,
            onDismiss = { bulkState = null },
            onConfirm = { applyBulk(state.request) }
        )

        is BulkState.Running -> BulkProgressDialog(state)
        is BulkState.Finished -> BulkResultDialog(
            report = state.report,
            onDismiss = { bulkState = null }
        )

        null -> Unit
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BulkOpDialog(
    count: Int,
    onDismiss: () -> Unit,
    onApply: (AppOpChoice, OpMode) -> Unit
) {
    var selectedOp by remember { mutableStateOf<AppOpChoice?>(null) }
    var selectedMode by remember { mutableStateOf<OpMode?>(null) }

    AppAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.manage_bulk_title)) },
        text = {
            Column {
                Text(
                    text = stringResource(R.string.manage_selected_count, count),
                    style = MaterialTheme.typography.labelLarge
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.manage_bulk_note),
                    style = MaterialTheme.typography.bodySmall
                )
                Text(
                    text = stringResource(R.string.manage_bulk_pinned_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(12.dp))
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 300.dp)
                ) {
                    items(APP_OPS, key = { it.name }) { choice ->
                        ChoiceRow(
                            selected = selectedOp?.name == choice.name,
                            label = stringResource(choice.label),
                            supporting = stringResource(choice.note),
                            onClick = { selectedOp = choice }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = stringResource(R.string.manage_bulk_mode),
                    style = MaterialTheme.typography.labelLarge
                )
                Spacer(modifier = Modifier.height(8.dp))
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OpMode.entries.forEach { mode ->
                        FilterChip(
                            selected = selectedMode == mode,
                            onClick = { selectedMode = mode },
                            label = { Text(opModeLabel(mode)) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            PillButton(
                onClick = {
                    val choice = selectedOp
                    val mode = selectedMode
                    if (choice != null && mode != null) onApply(choice, mode)
                },
                enabled = selectedOp != null && selectedMode != null
            ) {
                Text(stringResource(R.string.manage_bulk_review))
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
private fun BulkConfirmDialog(
    request: BulkRequest,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AppAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.manage_bulk_confirm_title)) },
        text = {
            Column {
                Text(
                    text = stringResource(
                        R.string.manage_bulk_confirm_op,
                        stringResource(request.choice.label)
                    )
                )
                Text(
                    text = stringResource(
                        R.string.manage_bulk_confirm_mode,
                        opModeLabel(request.mode)
                    )
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(
                        R.string.manage_bulk_confirm_targets,
                        request.targets.size
                    ),
                    style = MaterialTheme.typography.titleSmall
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.manage_bulk_confirm_warning),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(8.dp))
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 280.dp)
                ) {
                    items(request.targets, key = { it.key }) { target ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp)
                        ) {
                            Text(
                                text = target.label,
                                style = MaterialTheme.typography.bodyMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = target.packageName,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            PillButton(onClick = onConfirm) {
                Text(stringResource(R.string.manage_bulk_apply))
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
private fun BulkProgressDialog(state: BulkState.Running) {
    val total = state.request.targets.size
    AppAlertDialog(
        onDismissRequest = {},
        title = { Text(stringResource(R.string.manage_bulk_progress_title)) },
        text = {
            Column {
                Text(
                    text = stringResource(
                        R.string.manage_bulk_confirm_op,
                        stringResource(state.request.choice.label)
                    ),
                    style = MaterialTheme.typography.bodySmall
                )
                Text(
                    text = stringResource(
                        R.string.manage_bulk_confirm_mode,
                        opModeLabel(state.request.mode)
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
                Text(stringResource(R.string.manage_bulk_progress, state.completed, total))
            }
        },
        confirmButton = {}
    )
}

@Composable
private fun BulkResultDialog(report: BulkReport, onDismiss: () -> Unit) {
    val changed = report.outcomes.count { it.changed }
    val failed = report.outcomes.size - changed
    var failuresOnly by remember(report) { mutableStateOf(false) }

    AppAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.manage_bulk_result_title)) },
        text = {
            Column {
                Text(
                    text = stringResource(R.string.manage_bulk_result_summary, changed, failed),
                    style = MaterialTheme.typography.titleSmall
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(
                        R.string.manage_bulk_confirm_op,
                        stringResource(report.choice.label)
                    ),
                    style = MaterialTheme.typography.bodySmall
                )
                Text(
                    text = stringResource(
                        R.string.manage_bulk_confirm_mode,
                        opModeLabel(report.mode)
                    ),
                    style = MaterialTheme.typography.bodySmall
                )
                if (failed > 0) {
                    Spacer(modifier = Modifier.height(8.dp))
                    FilterChip(
                        selected = failuresOnly,
                        onClick = { failuresOnly = !failuresOnly },
                        label = { Text(stringResource(R.string.manage_bulk_failures_only)) }
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 280.dp)
                ) {
                    val shown = if (failuresOnly) {
                        report.outcomes.filterNot { it.changed }
                    } else {
                        report.outcomes
                    }
                    items(shown, key = { it.key }) { outcome ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = outcome.label,
                                    style = MaterialTheme.typography.bodyMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = outcome.packageName,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = stringResource(
                                    if (outcome.changed) {
                                        R.string.manage_bulk_result_changed
                                    } else {
                                        R.string.manage_bulk_result_failed
                                    }
                                ),
                                style = MaterialTheme.typography.labelLarge,
                                color = if (outcome.changed) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.error
                                }
                            )
                        }
                    }
                }
                if (failed > 0) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = stringResource(R.string.manage_bulk_result_failed_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        confirmButton = {
            PillButton(onClick = onDismiss) {
                Text(stringResource(R.string.manage_bulk_done_action))
            }
        }
    )
}

@Composable
private fun opModeLabel(mode: OpMode): String = stringResource(
    when (mode) {
        OpMode.DEFAULT -> R.string.app_op_mode_default
        OpMode.ALLOW -> R.string.app_op_mode_allow
        OpMode.IGNORE -> R.string.app_op_mode_ignore
        OpMode.DENY -> R.string.app_op_mode_deny
    }
)
