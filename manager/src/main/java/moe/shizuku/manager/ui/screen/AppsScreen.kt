package moe.shizuku.manager.ui.screen

import androidx.compose.ui.res.pluralStringResource
import moe.shizuku.manager.ui.component.ProtoAvatar
import moe.shizuku.manager.ui.component.ProtoBlock
import moe.shizuku.manager.ui.component.ProtoBtnKind
import moe.shizuku.manager.ui.component.ProtoButton
import moe.shizuku.manager.ui.component.ProtoChip
import moe.shizuku.manager.ui.component.ProtoChips
import moe.shizuku.manager.ui.component.ProtoGroup
import moe.shizuku.manager.ui.component.ProtoIcons
import moe.shizuku.manager.ui.component.ProtoLink
import moe.shizuku.manager.ui.component.ProtoMenuSection
import moe.shizuku.manager.ui.component.ProtoMenuRows
import moe.shizuku.manager.ui.component.protoSheetButtonHeight
import moe.shizuku.manager.ui.component.ProtoMenuSheet
import moe.shizuku.manager.ui.component.ProtoNote
import moe.shizuku.manager.ui.component.ProtoRow
import moe.shizuku.manager.ui.component.ProtoEmpty
import moe.shizuku.manager.ui.component.ProtoRowIcon
import moe.shizuku.manager.ui.component.ProtoSearch
import moe.shizuku.manager.ui.component.ProtoSeg
import moe.shizuku.manager.ui.component.ProtoSelBar
import moe.shizuku.manager.ui.component.ProtoStopNote
import moe.shizuku.manager.ui.component.ProtoSpace
import moe.shizuku.manager.ui.theme.Design
import moe.shizuku.manager.ui.theme.LocalDesign
import moe.shizuku.manager.ui.component.ProtoAlert
import moe.shizuku.manager.ui.component.ProtoToolButton
import moe.shizuku.manager.ui.component.protoAvatarSize
import android.content.pm.ApplicationInfo
import android.util.Log
import moe.shizuku.manager.ui.component.PillButton
import moe.shizuku.manager.ui.component.PillButtonQuiet
import moe.shizuku.manager.AppConstants
import android.content.pm.PackageInfo
import android.content.Intent
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Sort
import moe.shizuku.manager.ui.component.AppAlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import moe.shizuku.manager.ui.component.RefreshBox
import moe.shizuku.manager.ui.component.TelevisionRefreshButton
import moe.shizuku.manager.ui.component.ExpressiveSwitch
import moe.shizuku.manager.ui.component.televisionTextInput
import androidx.compose.material3.Text
import moe.shizuku.manager.ui.component.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import moe.shizuku.manager.Helps
import moe.shizuku.manager.R
import moe.shizuku.manager.authorization.AppsSnapshot
import moe.shizuku.manager.authorization.AuthorizationManager
import moe.shizuku.manager.authorization.ClientProcessInfo
import moe.shizuku.manager.authorization.GrantAuthenticator
import moe.shizuku.manager.manage.InstalledPackages
import moe.shizuku.manager.receiver.ShizukuReceiverStarter
import moe.shizuku.manager.ui.component.AppFilterChip
import moe.shizuku.manager.ui.component.AppIcon
import moe.shizuku.manager.ui.component.appLabel
import moe.shizuku.manager.ui.component.packageLine
import moe.shizuku.manager.manage.WorkProfiles
import moe.shizuku.manager.manage.firewallKey
import moe.shizuku.manager.ui.component.ProfileFilter
import moe.shizuku.manager.ui.component.ProfileFilterSection
import moe.shizuku.manager.ui.component.WorkAvatar
import moe.shizuku.manager.ui.component.WorkIcons
import moe.shizuku.manager.ui.component.WorkListNotes
import moe.shizuku.manager.ui.component.profileEmptyText
import moe.shizuku.manager.ui.component.rememberWorkState
import moe.shizuku.manager.ui.component.workBadge
import moe.shizuku.manager.ui.component.rowKey
import moe.shizuku.manager.ui.component.AppRowLine
import moe.shizuku.manager.ui.component.AppStatusChips
import moe.shizuku.manager.ui.component.ProcessCountChip
import moe.shizuku.manager.ui.component.ScrollToTopButton
import moe.shizuku.manager.ui.component.CenteredMessage
import moe.shizuku.manager.ui.component.ChipEmphasis
import moe.shizuku.manager.ui.component.SegmentedCard
import moe.shizuku.manager.ui.component.StatusChip
import moe.shizuku.manager.ui.component.stripHtmlTags
import moe.shizuku.manager.ui.component.WatchSearchField
import moe.shizuku.manager.ui.theme.LocalWatch
import moe.shizuku.manager.utils.ShizukuStateMachine

/**
 * The Shizuku half of the filter: whether this app is allowed to use the service.
 *
 * The other half - what kind of app it is - is the same list every other app list in the app
 * uses, so the words are the same wherever the question is asked. Filtering by kind was on the
 * app-ops and Labs lists long before it was here, and a list of the same apps with a different
 * set of chips is how two screens end up disagreeing about what "hidden" means.
 */
enum class AppFilter {
    ALL,

    /** Shizuku's permission is granted to these. */
    GRANTED,

    /** It is not the apps you can still hand it to. */
    REVOKED
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun AppsScreen(
    bottomPadding: Dp,
    active: Boolean = true,
    warmUp: Boolean = false,
    // Reported so the tab bar can carry it as a badge: the count is worked out here, over the
    // list the server just handed over, and nowhere else has that list.
    onGrantedCount: (Int) -> Unit = {},
    /** Opens Permission history from the row under the list; null: no row. */
    onOpenHistory: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val activity = context as? FragmentActivity
    val pm = context.packageManager

    var all by remember { mutableStateOf<List<PackageInfo>>(emptyList()) }
    var query by remember { mutableStateOf("") }
    // The order this list was last left in. Defaults to recently added.
    val sort = rememberAppSort("APPS", SortOrder.RECENTLY_INSTALLED)
    var selected by remember { mutableStateOf(setOf<String>()) }
    var version by remember { mutableIntStateOf(0) }
    // The newest Permission history line, for the row under the list; re-read after each change and on resume.
    var lastDecision by remember { mutableStateOf<moe.shizuku.manager.authorization.PermissionEvent?>(null) }
    var historyTick by remember { mutableIntStateOf(0) }
    androidx.lifecycle.compose.LifecycleEventEffect(androidx.lifecycle.Lifecycle.Event.ON_RESUME) { historyTick++ }
    LaunchedEffect(version, historyTick) {
        lastDecision = moe.shizuku.manager.authorization.PermissionHistoryLog.read().firstOrNull()
    }
    var sortMenu by remember { mutableStateOf(false) }
    var filterMenu by remember { mutableStateOf(false) }
    var moreMenu by remember { mutableStateOf(false) }
    var selectionMenu by remember { mutableStateOf(false) }
    var searchOpen by remember { mutableStateOf(false) }
    var filter by remember { mutableStateOf(AppFilter.ALL) }
    // The kind of app, from the same set of filters the app-ops and Labs lists use.
    var kind by remember { mutableStateOf(ManageFilter.ALL) }
    // The filter sheet's Show chips: any mix of kinds; none picked shows every app.
    var show by remember { mutableStateOf(setOf<ManageFilter>()) }
    // The Profile section of the filter sheet: personal and work copies are separate rows.
    var profile by remember { mutableStateOf(ProfileFilter.initial()) }
    var filterSheet by remember { mutableStateOf(false) }
    // With Keep in place on, an app flipped while Allowed or Denied is shown stays in the
    // list until the filter changes, instead of jumping out from under the finger.
    var sticky by remember { mutableStateOf(setOf<String>()) }
    var pendingBatch by remember { mutableStateOf<Boolean?>(null) }
    // Set to the state every listed app should end up in, once the user confirms.
    var pendingToggleAll by remember { mutableStateOf<Boolean?>(null) }
    var permissionLimited by remember { mutableStateOf(false) }
    var loading by remember { mutableStateOf(true) }
    var running by remember { mutableStateOf(ShizukuStateMachine.isRunning()) }
    // Pull-to-refresh. While this is set the list is being read again behind the rows
    // already on screen, so the gesture's own indicator stands in for the page spinner
    // and the list never blinks back to blank.
    var refreshing by remember { mutableStateOf(false) }
    var refreshKey by remember { mutableIntStateOf(0) }

    // Attached client processes, per app uid. These are read with the app list and expanded
    // inline, so this screen does not need a separate temporary-grants tab or filter.
    var clientProcessesByUid by remember { mutableStateOf<Map<Int, List<ClientProcessInfo>>>(emptyMap()) }
    var expandedProcessUid by remember { mutableStateOf<Int?>(null) }
    var pendingStopProcess by remember { mutableStateOf<ClientProcessInfo?>(null) }

    // The list comes from the server, so it has to be re-read when that comes or goes
    // (and the answer while it is down is "there is nothing to list", not an empty page).
    DisposableEffect(Unit) {
        val listener: (ShizukuStateMachine.State) -> Unit = {
            running = it == ShizukuStateMachine.State.RUNNING
        }
        ShizukuStateMachine.addListener(listener)
        onDispose { ShizukuStateMachine.removeListener(listener) }
    }

    // Read once per version: either when this is the tab on screen, or once the app has
    // settled after launch, so that the swipe towards it stays cheap and the first visit does
    // not wait for the server to be asked about every package.
    var loadedFor by remember { mutableStateOf<Pair<Boolean, Int>?>(null) }
    LaunchedEffect(running, active, warmUp, refreshKey, version) {
        if (!active && !warmUp) return@LaunchedEffect
        // A pull starts from a list that is already on screen, so it is the one case that
        // skips the guard: reading again is the whole point of the gesture. Every other
        // trigger still waits until its version is the one that was read.
        if (!refreshing && loadedFor == (running to version)) return@LaunchedEffect

        loading = true
        Log.d(AppConstants.TAG, "Apps: reading the authorised apps")
        val loaded = withContext(Dispatchers.IO) {
            if (running) runCatching {
                AuthorizationManager.getPackages(exclude = listOf(context.packageName))
            }.getOrDefault(emptyList())
            // Stopped: the list as the server last gave it, switches greyed out below.
            else AppsSnapshot.load(context).first
        }
        all = if (running) WorkProfiles.withSeed(loaded, removed = false) else loaded
        clientProcessesByUid = withContext(Dispatchers.IO) {
            val uids = loaded.mapNotNull { it.applicationInfo?.uid }.distinct().toIntArray()
            if (uids.isEmpty() || !running) {
                emptyMap()
            } else {
                AuthorizationManager.getClientProcesses(uids).groupBy { it.uid }
            }
        }
        expandedProcessUid = null
        loadedFor = running to version
        loading = false
        refreshing = false
    }

    // Both sets are worked out once per loaded list, off the main thread: the granted one is
    // a server round trip per app, and the chips want its size before anyone picks that
    // filter. Recomputed when a toggle changes something (version), which is what keeps the
    // counts honest.
    var permanentGrantedNames by remember { mutableStateOf(emptySet<String>()) }
    var launcherless by remember { mutableStateOf(emptySet<String>()) }
    var derivedFor by remember { mutableStateOf<Pair<Boolean, Int>?>(null) }
    LaunchedEffect(all, version, active, warmUp) {
        if ((!active && !warmUp) || all.isEmpty()) {
            permanentGrantedNames = emptySet()
            launcherless = emptySet()
            return@LaunchedEffect
        }
        if (derivedFor == (running to version)) return@LaunchedEffect
        val (granted, withoutLauncher) = withContext(Dispatchers.IO) {
            val granted = if (running) all.filter {
                val uid = it.applicationInfo?.uid ?: return@filter false
                runCatching { AuthorizationManager.granted(it.packageName, uid) }.getOrDefault(false)
            }.map { it.firewallKey() }.toSet().also { AppsSnapshot.save(context, all, it) }
            else AppsSnapshot.load(context).second

            // An app with no launcher entry is what "hidden" means: it is in the list, but
            // never in the app drawer. The leanback category counts as an entry on TV.
            val withoutLauncher = InstalledPackages.launcherless(context, all)

            granted to withoutLauncher
        }
        permanentGrantedNames = granted
        launcherless = withoutLauncher
    }

    // A temporary grant lives in the server's attached process, not in the saved flags. Its app
    // is still holding access, so the Granted filter and the tab count include it. The row keeps
    // the switch off because there is no permanent grant to switch off.
    val oneTimeNames = remember(all, clientProcessesByUid, permanentGrantedNames) {
        val namesByUid = all.mapNotNull { pi ->
            pi.applicationInfo?.uid?.let { uid -> uid to pi.firewallKey() }
        }.toMap()
        clientProcessesByUid
            .filterValues { processes -> processes.any { it.allowed } }
            .keys
            .mapNotNull { namesByUid[it] }
            .filterNot { it in permanentGrantedNames }
            .toSet()
    }
    val grantedNames = permanentGrantedNames + oneTimeNames

    LaunchedEffect(grantedNames.size) { onGrantedCount(grantedNames.size) }

    // What kind of app it is, which needs no server: the flags and the record are on the app
    // already, so these three are worked out from the list the package manager just handed over.
    val systemPackages = remember(all) {
        all.filter { (it.applicationInfo?.flags ?: 0) and ApplicationInfo.FLAG_SYSTEM != 0 }
            .map { it.firewallKey() }.toSet()
    }
    val userPackages = remember(all, systemPackages) {
        all.filter { it.applicationInfo != null && it.firewallKey() !in systemPackages }
            .map { it.firewallKey() }.toSet()
    }
    val disabledPackages = remember(all) {
        all.filter {
            val ai = it.applicationInfo ?: return@filter false
            !ai.enabled || (ai.flags and ApplicationInfo.FLAG_SUSPENDED) != 0
        }.map { it.firewallKey() }.toSet()
    }

    val workState = rememberWorkState(version, running)
    val shown = remember(
        all, query, sort.order, filter, kind, show, sticky, profile, workState.live, running,
        userPackages, systemPackages, disabledPackages, launcherless, grantedNames
    ) {
        val q = query.trim()
        fun inKind(pi: PackageInfo, k: ManageFilter) = when (k) {
            ManageFilter.ALL -> true
            ManageFilter.USER -> pi.firewallKey() in userPackages
            ManageFilter.SYSTEM -> pi.firewallKey() in systemPackages
            ManageFilter.DISABLED -> pi.firewallKey() in disabledPackages
            ManageFilter.HIDDEN -> pi.firewallKey() in launcherless
        }
        val byKind = if (show.isNotEmpty()) all.filter { pi -> show.any { inKind(pi, it) } } else when (kind) {
            ManageFilter.ALL -> all
            ManageFilter.USER -> all.filter { it.firewallKey() in userPackages }
            ManageFilter.SYSTEM -> all.filter { it.firewallKey() in systemPackages }
            ManageFilter.DISABLED -> all.filter { it.firewallKey() in disabledPackages }
            ManageFilter.HIDDEN -> all.filter { it.firewallKey() in launcherless }
        }
        val byFilter = when (filter) {
            AppFilter.ALL -> byKind
            AppFilter.GRANTED -> byKind.filter { it.firewallKey() in grantedNames || it.firewallKey() in sticky }
            AppFilter.REVOKED -> byKind.filter { it.firewallKey() !in grantedNames || it.firewallKey() in sticky }
        }
        val byProfile = if (workState.live && running) byFilter.filter { profile.keeps(it) } else byFilter
        val filtered = if (q.isBlank()) {
            byProfile
        } else {
            byProfile.filter {
                val label = runCatching { it.applicationInfo?.loadLabel(pm)?.toString() ?: "" }.getOrDefault("")
                label.contains(q, ignoreCase = true) || it.packageName.contains(q, ignoreCase = true)
            }
        }
        // The two timestamps the package manager keeps: when it was installed, and when the
        // APK was last replaced. They differ for anything that has been updated.
        filtered.sortedForDisplay(sort.order) { appLabel(pm, it) }
    }

    val selectionMode = selected.isNotEmpty()
    val scope = rememberCoroutineScope()
    // Remembered for the whole screen rather than per batch, so a second batch replaces
    // the first offer to undo instead of stacking snackbars.
    val snackbarHostState = remember { SnackbarHostState() }

    fun toggleProcesses(uid: Int) {
        expandedProcessUid = if (expandedProcessUid == uid) null else uid
    }

    fun stopProcess(process: ClientProcessInfo) {
        pendingStopProcess = null
        scope.launch {
            val stopped = withContext(Dispatchers.IO) {
                AuthorizationManager.stopClientProcess(process.uid, process.pid)
            }
            if (!stopped) {
                snackbarHostState.showSnackbar(context.getString(R.string.apps_process_stop_failed))
                return@launch
            }

            val remaining = clientProcessesByUid[process.uid].orEmpty()
                .filterNot { it.pid == process.pid }
            clientProcessesByUid = clientProcessesByUid + (process.uid to remaining)
            if (remaining.none { it.allowed }) expandedProcessUid = null
            version++
        }
    }

    /**
     * Changes one app's grant, asking for the device's authentication first when that grant is
     * being created. Revoking needs no proof: it only takes access away.
     */
    fun updateGrant(pi: PackageInfo, grant: Boolean) {
        if (sort.keepInPlace) sticky = sticky + pi.firewallKey()
        if (!grant) {
            val result = runCatching { AuthorizationManager.revoke(pi.packageName, pi.applicationInfo!!.uid) }
            if (result.exceptionOrNull() is SecurityException) permissionLimited = true
            version++
            return
        }

        val host = activity ?: return
        scope.launch {
            if (!GrantAuthenticator.authenticate(host)) return@launch
            val result = withContext(Dispatchers.IO) {
                runCatching { AuthorizationManager.grant(pi.packageName, pi.applicationInfo!!.uid) }
            }
            if (result.exceptionOrNull() is SecurityException) permissionLimited = true
            version++
        }
    }

    /**
     * Applies a batch and offers to take it back.
     *
     * Flipping every listed app is one tap and one confirmation, which is a lot of
     * permission to change by accident, so the snackbar that follows carries Undo and
     * puts the same apps back the way they were. A batch the server refused is not
     * reversible and gets no offer to undo it.
     */
    fun applyBatch(grant: Boolean, apps: List<PackageInfo>) {
        scope.launch {
            val host = activity ?: return@launch
            if (grant && !GrantAuthenticator.authenticate(host)) return@launch
            val limited = withContext(Dispatchers.IO) {
                var limited = false
                for (pi in apps) {
                    val result = runCatching {
                        if (grant) AuthorizationManager.grant(pi.packageName, pi.applicationInfo!!.uid)
                        else AuthorizationManager.revoke(pi.packageName, pi.applicationInfo!!.uid)
                    }
                    if (result.exceptionOrNull() is SecurityException) limited = true
                }
                limited
            }
            if (limited) permissionLimited = true
            version++
            if (limited) return@launch

            val result = snackbarHostState.showSnackbar(
                message = context.getString(
                    if (grant) R.string.app_management_batch_granted
                    else R.string.app_management_batch_revoked,
                    apps.size
                ),
                actionLabel = context.getString(R.string.action_undo),
                withDismissAction = true,
                duration = SnackbarDuration.Short
            )
            if (result == SnackbarResult.ActionPerformed) {
                // Turning a revoke back into a grant is a new grant, so it is authenticated too.
                if (!grant && !GrantAuthenticator.authenticate(host)) return@launch
                // Back the other way, over the same apps.
                withContext(Dispatchers.IO) {
                    for (pi in apps) {
                        runCatching {
                            if (grant) AuthorizationManager.revoke(pi.packageName, pi.applicationInfo!!.uid)
                            else AuthorizationManager.grant(pi.packageName, pi.applicationInfo!!.uid)
                        }
                    }
                }
                version++
            }
        }
    }

    val refresh: () -> Unit = {
        refreshing = true
        // The derived sets are worked out per list, so a re-read has to ask for
        // them again too: a pull is how you pick up a grant made elsewhere.
        derivedFor = null
        refreshKey++
    }

    val listState = rememberLazyListState()
    // The stopped banner is added above the rows: bring it on screen rather than keep the
    // scroll anchored to the rows below it.
    LaunchedEffect(running) { if (!running) listState.scrollToItem(0) }

    Box(modifier = Modifier.fillMaxSize()) {
    Column(modifier = Modifier.fillMaxSize()) {
        if (selectionMode && LocalWatch.current) {
            TopAppBar(
                large = false,
                title = {
                    Text(
                        stringResource(R.string.batch_selected_count, selected.size),
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1
                    )
                },
                windowInsets = watchTopAppBarInsets(),
                navigationIcon = {
                    IconButton(onClick = { selected = emptySet() }) {
                        Icon(Icons.Filled.Close, contentDescription = null)
                    }
                },
                actions = {
                    Box {
                        IconButton(onClick = { selectionMenu = true }) {
                            Icon(Icons.Filled.MoreVert, contentDescription = null)
                        }
                        DropdownMenu(
                            expanded = selectionMenu,
                            onDismissRequest = { selectionMenu = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.app_management_action_select_all)) },
                                onClick = {
                                    selected = shown.map { it.firewallKey() }.toSet()
                                    selectionMenu = false
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.app_management_action_grant)) },
                                onClick = {
                                    pendingBatch = true
                                    selectionMenu = false
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.app_management_action_revoke)) },
                                onClick = {
                                    pendingBatch = false
                                    selectionMenu = false
                                }
                            )
                        }
                    }
                }
            )
        } else if (LocalWatch.current) {
            TopAppBar(
                large = false,
                title = {
                    Text(
                        stringResource(R.string.tab_apps),
                        style = MaterialTheme.typography.titleMedium
                    )
                },
                windowInsets = watchTopAppBarInsets(),
                actions = {
                    IconButton(onClick = {
                        if (searchOpen) {
                            searchOpen = false
                            query = ""
                        } else {
                            searchOpen = true
                        }
                    }) {
                        Icon(
                            Icons.Filled.Search,
                            contentDescription = stringResource(R.string.app_management_search_hint)
                        )
                    }
                    Box {
                        IconButton(onClick = { filterMenu = true }) {
                            Icon(
                                Icons.Filled.FilterList,
                                contentDescription = stringResource(R.string.apps_filter_title),
                                tint = if (kind != ManageFilter.ALL || filter != AppFilter.ALL) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }
                        DropdownMenu(
                            expanded = filterMenu,
                            onDismissRequest = { filterMenu = false }
                        ) {
                            ManageFilter.entries.forEach { option ->
                                val count = when (option) {
                                    ManageFilter.ALL -> all.size
                                    ManageFilter.USER -> userPackages.size
                                    ManageFilter.SYSTEM -> systemPackages.size
                                    ManageFilter.DISABLED -> disabledPackages.size
                                    ManageFilter.HIDDEN -> launcherless.size
                                }
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            stringResource(
                                                when (option) {
                                                    ManageFilter.ALL -> R.string.manage_filter_all
                                                    ManageFilter.USER -> R.string.manage_filter_user
                                                    ManageFilter.SYSTEM -> R.string.manage_filter_system
                                                    ManageFilter.DISABLED -> R.string.manage_filter_disabled
                                                    ManageFilter.HIDDEN -> R.string.manage_filter_hidden
                                                }
                                            ) + "  " + count
                                        )
                                    },
                                    onClick = {
                                        kind = option
                                        filterMenu = false
                                    }
                                )
                            }
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        stringResource(R.string.apps_filter_granted) +
                                            "  " + grantedNames.size
                                    )
                                },
                                onClick = {
                                    filter = if (filter == AppFilter.GRANTED) {
                                        AppFilter.ALL
                                    } else {
                                        AppFilter.GRANTED
                                    }
                                    filterMenu = false
                                }
                            )
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        stringResource(R.string.apps_filter_revoked) +
                                            "  " + (all.size - grantedNames.size)
                                    )
                                },
                                onClick = {
                                    filter = if (filter == AppFilter.REVOKED) {
                                        AppFilter.ALL
                                    } else {
                                        AppFilter.REVOKED
                                    }
                                    filterMenu = false
                                }
                            )
                        }
                    }
                    Box {
                        IconButton(onClick = { moreMenu = true }) {
                            Icon(Icons.Filled.MoreVert, contentDescription = null)
                        }
                        DropdownMenu(
                            expanded = moreMenu,
                            onDismissRequest = { moreMenu = false }
                        ) {
                            if (shown.isNotEmpty()) {
                                DropdownMenuItem(
                                    text = {
                                        Text(stringResource(R.string.app_management_toggle_all))
                                    },
                                    onClick = {
                                        moreMenu = false
                                        scope.launch {
                                            val allGranted = shown.all {
                                                it.firewallKey() in grantedNames
                                            }
                                            pendingToggleAll = !allGranted
                                        }
                                    }
                                )
                            }
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.app_management_sort_last_added)) },
                                onClick = {
                                    sort.order = SortOrder.RECENTLY_INSTALLED
                                    moreMenu = false
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.app_management_sort_updated)) },
                                onClick = {
                                    sort.order = SortOrder.RECENTLY_UPDATED
                                    moreMenu = false
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.app_management_sort_alphabetical)) },
                                onClick = {
                                    sort.order = SortOrder.ALPHABETICAL
                                    moreMenu = false
                                }
                            )
                        }
                    }
                }
            )
        } else {
            TopAppBar(
                title = { Text(stringResource(R.string.tab_apps)) },
                subtitle = stringResource(R.string.header_apps_sub),
                windowInsets = watchTopAppBarInsets(),
                actions = {
                    TelevisionRefreshButton(refreshing, refresh)
                    ProtoToolButton(
                        icon = ProtoIcons.filter,
                        label = stringResource(R.string.proto_filter_sort),
                        onClick = { filterSheet = true },
                        active = show.isNotEmpty()
                    )
                }
            )
        }

        if (LocalWatch.current && searchOpen) {
            WatchSearchField(
                query = query,
                hint = stringResource(R.string.app_management_search_hint),
                onQuery = { query = it }
            )
        }

        RefreshBox(
            isRefreshing = refreshing,
            onRefresh = refresh,
            modifier = Modifier.fillMaxSize()
        ) {
        if (LocalWatch.current) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            // Every app is its own card, so they need room between them; the padding
            // keeps the cards off the edges like the cards on the other tabs.
            contentPadding = PaddingValues(start = 16.dp, top = 4.dp, end = 16.dp, bottom = bottomPadding),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(shown, key = { it.rowKey() }) { pi ->
                val uid = pi.applicationInfo!!.uid
                val permanentGranted = remember(pi.packageName, version) {
                    runCatching { AuthorizationManager.granted(pi.packageName, uid) }.getOrDefault(false)
                }
                val oneTime = pi.firewallKey() in oneTimeNames
                // The switch is on while either kind of access is held, so turning it off
                // revokes the temporary grant as well as the permanent one.
                val granted = permanentGranted || oneTime
                val isSelected = pi.firewallKey() in selected
                val processes = clientProcessesByUid[uid].orEmpty().filter { it.allowed }

                SegmentedCard(
                    // A selected row tints its card, so a multi-select pass reads at a
                    // glance instead of needing the checkbox to be spotted each time.
                    color = if (selectionMode && isSelected) {
                        MaterialTheme.colorScheme.secondaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHigh
                    }
                ) {
                    Column {
                        ListItem(
                            modifier = Modifier.combinedClickable(
                                onClick = {
                                    if (selectionMode) {
                                        selected = if (isSelected) selected - pi.firewallKey() else selected + pi.firewallKey()
                                    } else {
                                        updateGrant(pi, !granted)
                                    }
                                },
                                onLongClick = {
                                    selected = if (isSelected) selected - pi.firewallKey() else selected + pi.firewallKey()
                                }
                            ),
                            leadingContent = { WorkAvatar(WorkProfiles.isWork(pi)) { AppIcon(pi) } },
                            headlineContent = {
                                Text(
                                    runCatching { pi.applicationInfo!!.loadLabel(pm).toString() }
                                        .getOrDefault(pi.packageName)
                                )
                            },
                            // The name has the whole first line now, so a long one no longer wraps to
                            // make room for the chip and the switch: they moved to the line under it,
                            // with the package name giving way instead.
                            supportingContent = {
                                AppRowLine(pi.packageLine()) {
                                    // The process count comes first when there is one, then the
                                    // same chips every app list carries.
                                    if (!selectionMode && processes.isNotEmpty()) {
                                        ProcessCountChip(
                                            count = processes.size,
                                            expanded = expandedProcessUid == uid,
                                            onClick = { toggleProcesses(uid) }
                                        )
                                    }
                                    AppStatusChips(
                                        pi,
                                        hidden = pi.firewallKey() in launcherless,
                                        oneTime = oneTime
                                    )
                                    if (selectionMode) {
                                        Checkbox(checked = isSelected, onCheckedChange = null)
                                    } else {
                                        ExpressiveSwitch(
                                            checked = granted,
                                            onCheckedChange = { checked -> updateGrant(pi, checked) }
                                        )
                                    }
                                }
                            },
                            colors = ListItemDefaults.colors(containerColor = Color.Transparent)
                        )
                        if (expandedProcessUid == uid && processes.isNotEmpty()) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            processes.forEach { process ->
                                ClientProcessRow(
                                    process = process,
                                    onStop = { pendingStopProcess = process }
                                )
                            }
                        }
                    }
                }
            }
        }
        } else {
            // The prototype's Apps page (core.js `apps`): note, selection bar, search, the
            // All / Allowed / Denied control, then one group of app rows. The kind filters,
            // sort, Keep in place and Toggle all live behind the header's filter button.
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = bottomPadding)
            ) {
                if (!running) item("stopped") {
                    // Apple's `.note.stopnote{margin:0 16px}` drops the usual block gap below
                    // the card, so the info note follows it straight away.
                    val apple = LocalDesign.current == Design.APPLE
                    Column(
                        Modifier.fillMaxWidth().padding(
                            start = ProtoSpace.side(), end = ProtoSpace.side(),
                            bottom = if (apple) 0.dp else ProtoSpace.gap()
                        )
                    ) {
                        ProtoStopNote(
                            title = stringResource(R.string.proto_stopped_title),
                            text = stringResource(R.string.proto_stopped_text),
                            startLabel = stringResource(R.string.action_start),
                            onStart = { ShizukuReceiverStarter.start(context, userInitiated = true, reason = "apps-screen") }
                        )
                    }
                }
                item("note") {
                    ProtoBlock { ProtoNote(stringResource(R.string.proto_apps_note)) }
                }
                if (selectionMode) item("selbar") {
                    ProtoBlock {
                        ProtoSelBar(pluralStringResource(R.plurals.proto_n_selected, selected.size, selected.size)) {
                            ProtoButton(stringResource(R.string.proto_select_all), { selected = shown.map { it.firewallKey() }.toSet() }, kind = ProtoBtnKind.TEXT, small = true)
                            ProtoButton(stringResource(R.string.proto_grant), { pendingBatch = true }, small = true)
                            ProtoButton(stringResource(R.string.proto_revoke), { pendingBatch = false }, kind = ProtoBtnKind.DANGER, small = true)
                            ProtoButton(stringResource(R.string.proto_cancel), { selected = emptySet() }, kind = ProtoBtnKind.TEXT, small = true)
                        }
                    }
                }
                item("wpnotes") { WorkListNotes(workState, running, profile) { profile = ProfileFilter.ALL } }
                item("search") {
                    ProtoBlock {
                        ProtoSearch(query, { query = it }, stringResource(R.string.app_management_search_hint))
                    }
                }
                item("seg") {
                    ProtoBlock {
                        ProtoSeg(
                            options = listOf(
                                AppFilter.ALL to stringResource(R.string.proto_seg_all),
                                AppFilter.GRANTED to stringResource(R.string.proto_seg_allowed),
                                AppFilter.REVOKED to stringResource(R.string.proto_seg_denied)
                            ),
                            selected = filter,
                            onSelect = { filter = it; sticky = emptySet() }
                        )
                    }
                }
                if (shown.isEmpty() && !loading && running && query.isBlank() && workState.live && profile != ProfileFilter.ALL) item("wpempty") {
                    ProtoBlock { ProtoEmpty(profileEmptyText(profile)!!) }
                }
                if (shown.isNotEmpty()) item("rows") {
                    val oneUiRows = LocalDesign.current == Design.ONEUI
                    val workBadgeText = workBadge(workState.paused)
                    val rows = shown.flatMap { pi ->
                        val uid = pi.applicationInfo!!.uid
                        val oneTime = pi.firewallKey() in oneTimeNames
                        val granted = pi.firewallKey() in permanentGrantedNames || oneTime
                        val isSelected = pi.firewallKey() in selected
                        val processes = clientProcessesByUid[uid].orEmpty().filter { it.allowed }
                        val open = expandedProcessUid == uid && processes.isNotEmpty()
                        val toggleSel = { selected = if (isSelected) selected - pi.firewallKey() else selected + pi.firewallKey() }
                        val work = WorkProfiles.isWork(pi)
                        val badge = when {
                            isSelected -> context.getString(R.string.proto_selected_badge)
                            work -> workBadgeText
                            oneTime -> context.getString(R.string.proto_one_time_badge)
                            pi.firewallKey() in disabledPackages -> context.getString(R.string.manage_filter_disabled)
                            pi.firewallKey() in launcherless -> context.getString(R.string.manage_filter_hidden)
                            pi.firewallKey() in systemPackages -> context.getString(R.string.manage_filter_system)
                            else -> null
                        }
                        val label = appLabel(pm, pi)
                        val row: @Composable () -> Unit = {
                            ProtoRow(
                                label = label,
                                // A work copy has its own grant, apart from the personal copy's.
                                plain = if (work) stringResource(R.string.wp_apps_plain, WorkProfiles.userOf(pi)) else null,
                                lead = {
                                    WorkAvatar(work) {
                                        ProtoAvatar(label, MaterialTheme.colorScheme.primary) {
                                            AppIcon(pi, size = protoAvatarSize())
                                        }
                                    }
                                },
                                badge = badge,
                                badgeIcon = if (work && !isSelected) WorkIcons.work else null,
                                // One UI's `.row.sel` has no fill: the Selected badge marks it, and the
                                // process link and switch stay as they are (oneui.css, core.js apps rows).
                                selected = isSelected && !oneUiRows,
                                below = if (processes.isNotEmpty() && (!selectionMode || oneUiRows)) {
                                    {
                                        ProtoLink(
                                            pluralStringResource(R.plurals.proto_processes_running, processes.size, processes.size) +
                                                if (open) " ▴" else " ▾"
                                        ) { toggleProcesses(uid) }
                                    }
                                } else null,
                                onClick = { if (selectionMode) toggleSel() else if (running) updateGrant(pi, !granted) },
                                onLongClick = toggleSel,
                                // The whole row is the switch (as in the prototype, where `.row`
                                // is the tap target): one control for TalkBack, and no 48 dp
                                // touch box around the switch making the row taller than 58 dp.
                                modifier = if (selectionMode) Modifier.semantics { this.selected = isSelected } else Modifier.semantics(mergeDescendants = true) {
                                    role = Role.Switch
                                    toggleableState = ToggleableState(granted)
                                    if (!running) disabled()
                                },
                            ) {
                                if (selectionMode && !oneUiRows) {
                                    Checkbox(checked = isSelected, onCheckedChange = null)
                                } else {
                                    ExpressiveSwitch(
                                        checked = granted,
                                        onCheckedChange = null,
                                        enabled = running
                                    )
                                }
                            }
                        }
                        val subs: List<@Composable () -> Unit> = if (open) processes.map { process ->
                            {
                                ProtoRow(
                                    label = process.packageName,
                                    plain = stringResource(R.string.apps_process_pid, process.pid),
                                    lead = { ProtoRowIcon(ProtoIcons.terminal, "terminal") },
                                ) {
                                    ProtoButton(
                                        stringResource(R.string.proto_stop),
                                        { pendingStopProcess = process },
                                        kind = ProtoBtnKind.TEXT,
                                        danger = true,
                                        small = true,
                                        enabled = running
                                    )
                                }
                            }
                        } else emptyList()
                        listOf(row) + subs
                    }
                    ProtoGroup(rows = rows)
                }
                // Permission history (upstream 4a170aab): a row under the list with the newest decision.
                if (onOpenHistory != null && !loading) item("history") {
                    val last = lastDecision
                    ProtoGroup(rows = listOf {
                        ProtoRow(
                            label = stringResource(R.string.tab_permission_history),
                            plain = if (last == null) stringResource(R.string.permission_history_empty_title)
                            else stringResource(
                                R.string.permission_history_last,
                                historyAppLabel(context, last.packageName) ?: last.packageName,
                                stringResource(last.action.labelRes()).lowercase(java.util.Locale.getDefault()),
                                permissionHistoryWhen(last.timeMillis)
                            ),
                            lead = { ProtoRowIcon(ProtoIcons.history) },
                            onClick = onOpenHistory
                        ) { moe.shizuku.manager.ui.component.ProtoChevron() }
                    })
                }
            }
        }

        // While the first read is in flight the rows are stood in for rather than left as
        // a blank page with a spinner over it; the list keeps its shape and the wait is
        // spent looking at where the content will be. A pull is not this case: the rows
        // already there stay, which is why the skeleton asks for an empty list as well.
        if (loading && shown.isEmpty()) {
            CenteredMessage { LoadingIndicator() }
        }

        // Say why the page is empty: no server to ask, nothing matching the search, or
        // genuinely no apps a blank page explains nothing.
        if (!loading && shown.isEmpty()) {
            CenteredMessage {
                when {
                    // On a phone the stopped banner at the top already says this.
                    !running && !LocalWatch.current -> Unit

                    !running -> {
                        Text(
                            text = stringResource(R.string.apps_needs_shizuku),
                            style = MaterialTheme.typography.bodyMedium,
                            textAlign = TextAlign.Center
                        )
                        Button(
                            modifier = Modifier.padding(top = 12.dp),
                            onClick = {
                                ShizukuReceiverStarter.start(context, userInitiated = true, reason = "apps-screen")
                            }
                        ) { Text(stringResource(R.string.action_start)) }
                    }

                    // The list's own empty line already says the Profile filter emptied it.
                    workState.live && profile != ProfileFilter.ALL -> Unit

                    query.isNotBlank() -> Text(
                        text = stringResource(R.string.apps_no_match),
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center
                    )

                    // A filter can legitimately hold nothing (Hidden often does), which is
                    // not the same as there being no apps at all.
                    filter != AppFilter.ALL || kind != ManageFilter.ALL -> Text(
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
    }

    // The header's filter button (prototype MENUS.apps): kinds to show, sort, Keep in place
    // and Toggle all shown, which used to be two chip rows, a sort menu and a header button.
    if (filterSheet) {
        ProtoMenuSheet(
            title = stringResource(R.string.proto_apps_filter_title),
            plain = stringResource(R.string.proto_apps_filter_plain),
            doneLabel = stringResource(R.string.proto_done),
            onDismiss = { filterSheet = false }
        ) {
            ProtoMenuSection(stringResource(R.string.proto_show)) {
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
            if (workState.live && running) ProfileFilterSection(profile, all) { profile = it }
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
            // Always listed, like the prototype; greyed out when nothing is shown or Shizuku is stopped.
            ProtoMenuSection {
                ProtoButton(
                    stringResource(R.string.proto_apps_toggle_all),
                    {
                        filterSheet = false
                        pendingToggleAll = !shown.all { it.firewallKey() in grantedNames }
                    },
                    Modifier.fillMaxWidth(),
                    enabled = running && shown.isNotEmpty(),
                    minHeight = protoSheetButtonHeight(),
                    sheet = true
                )
            }
        }
    }

    // The undo offer sits above the list and above the floating bar, which is drawn over
    // the page rather than beside it, so the same padding the list uses to clear the bar is
    // what keeps the snackbar from appearing underneath it.
    SnackbarHost(
        hostState = snackbarHostState,
        modifier = Modifier
            .align(Alignment.BottomCenter)
            .padding(start = 16.dp, end = 16.dp, bottom = bottomPadding + 16.dp)
    )

    ScrollToTopButton(
        listState = listState,
        bottomPadding = bottomPadding,
        modifier = Modifier.align(Alignment.BottomEnd)
    )
    }

    if (permissionLimited) {
        val adbUrl = runCatching { Helps.ADB.get() }.getOrDefault("")
        AppAlertDialog(
            onDismissRequest = { permissionLimited = false },
            title = { Text(stringResource(R.string.app_management_dialog_adb_is_limited_title)) },
            text = {
                // The string is written for the View UI, which parses its markup: here the tags
                // were drawn as tags. It links the document it names, and the link is inside the
                // markup, so the address is printed under the sentence rather than lost with it.
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        stringResource(R.string.app_management_dialog_adb_is_limited_message, adbUrl)
                            .stripHtmlTags()
                    )
                    if (adbUrl.isNotEmpty()) {
                        Text(
                            adbUrl,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            },
            confirmButton = {
                PillButton(onClick = { permissionLimited = false }) {
                    Text(stringResource(android.R.string.ok))
                }
            }
        )
    }

    pendingToggleAll?.let { grant ->
        AppAlertDialog(
            onDismissRequest = { pendingToggleAll = null },
            title = {
                Text(
                    stringResource(
                        if (grant) R.string.app_management_batch_grant_title
                        else R.string.app_management_batch_revoke_title
                    )
                )
            },
            // Only what is listed: searching first is how you narrow this down.
            text = { Text(stringResource(R.string.app_management_toggle_all_message, shown.size)) },
            confirmButton = {
                PillButton(onClick = {
                    val target = shown.toList()
                    pendingToggleAll = null
                    applyBatch(grant, target)
                }) { Text(stringResource(android.R.string.ok)) }
            },
            dismissButton = {
                PillButtonQuiet(onClick = { pendingToggleAll = null }) {
                    Text(stringResource(android.R.string.cancel))
                }
            }
        )
    }

    pendingBatch?.let { grant ->
        AppAlertDialog(
            onDismissRequest = { pendingBatch = null },
            title = {
                Text(
                    stringResource(
                        if (grant) R.string.app_management_batch_grant_title
                        else R.string.app_management_batch_revoke_title
                    )
                )
            },
            text = { Text(stringResource(R.string.app_management_batch_message, selected.size)) },
            confirmButton = {
                PillButton(onClick = {
                    // Same path as Toggle all, so a hand-picked batch can be taken back
                    // just as easily.
                    val target = all.filter { it.firewallKey() in selected }
                    pendingBatch = null
                    selected = emptySet()
                    applyBatch(grant, target)
                }) { Text(stringResource(android.R.string.ok)) }
            },
            dismissButton = {
                PillButtonQuiet(onClick = { pendingBatch = null }) {
                    Text(stringResource(android.R.string.cancel))
                }
            }
        )
    }

    pendingStopProcess?.let { process ->
        val label = all.firstOrNull { it.applicationInfo?.uid == process.uid }
            ?.let { runCatching { it.applicationInfo?.loadLabel(pm)?.toString() }.getOrNull() }
            ?: process.packageName.ifBlank { "uid ${process.uid}" }
        if (LocalDesign.current == Design.ONEUI) ProtoAlert(
            title = stringResource(R.string.apps_process_stop_title),
            text = stringResource(R.string.proto_stop_process_message, process.packageName.ifBlank { label }, process.pid),
            confirmLabel = stringResource(R.string.proto_stop),
            onConfirm = { stopProcess(process) },
            dismissLabel = stringResource(R.string.proto_cancel),
            onDismiss = { pendingStopProcess = null },
            danger = true,
        ) else AppAlertDialog(
            onDismissRequest = { pendingStopProcess = null },
            title = { Text(stringResource(R.string.apps_process_stop_title)) },
            text = { Text(stringResource(R.string.apps_process_stop_message, process.pid, label)) },
            confirmButton = {
                PillButton(onClick = { stopProcess(process) }) {
                    Text(stringResource(R.string.apps_process_stop))
                }
            },
            dismissButton = {
                PillButtonQuiet(onClick = { pendingStopProcess = null }) {
                    Text(stringResource(android.R.string.cancel))
                }
            }
        )
    }
}
