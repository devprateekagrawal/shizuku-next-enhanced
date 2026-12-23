package moe.shizuku.manager.ui.screen

import moe.shizuku.manager.ui.component.ProtoIcons
import android.content.pm.PackageInfo
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import moe.shizuku.manager.ui.component.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import moe.shizuku.manager.ui.component.televisionTextInput
import moe.shizuku.manager.R
import moe.shizuku.manager.manage.ForceDark
import moe.shizuku.manager.manage.firewallKey
import moe.shizuku.manager.ui.component.ProfileFilter
import moe.shizuku.manager.ui.component.ProfileFilterSection
import moe.shizuku.manager.ui.component.WorkAvatar
import moe.shizuku.manager.ui.component.WorkIcons
import moe.shizuku.manager.ui.component.WorkListNotes
import moe.shizuku.manager.ui.component.packageLine
import moe.shizuku.manager.ui.component.profileEmptyText
import moe.shizuku.manager.ui.component.rememberWorkState
import moe.shizuku.manager.ui.component.workBadge
import moe.shizuku.manager.manage.InstalledPackages
import moe.shizuku.manager.service.HidingWatchService
import moe.shizuku.manager.ui.component.AppFilterChip
import moe.shizuku.manager.ui.component.AppIcon
import moe.shizuku.manager.ui.component.AppRowLine
import moe.shizuku.manager.ui.component.AppStatusChips
import moe.shizuku.manager.ui.component.ScrollToTopButton
import moe.shizuku.manager.ui.component.rowKey
import moe.shizuku.manager.ui.component.CenteredMessage
import moe.shizuku.manager.ui.component.ExpressiveSwitch
import moe.shizuku.manager.ui.component.SegmentedCard
import moe.shizuku.manager.ui.component.WatchSearchField
import moe.shizuku.manager.ui.theme.LocalWatch
import moe.shizuku.manager.ui.component.appLabel
import moe.shizuku.manager.utils.ShizukuStateMachine
import androidx.compose.runtime.DisposableEffect
import moe.shizuku.manager.receiver.ShizukuReceiverStarter
import moe.shizuku.manager.ui.theme.Design
import moe.shizuku.manager.ui.theme.LocalDesign
import moe.shizuku.manager.ui.component.ProtoAvatar
import moe.shizuku.manager.ui.component.ProtoBlock
import moe.shizuku.manager.ui.component.ProtoChip
import moe.shizuku.manager.ui.component.ProtoChips
import moe.shizuku.manager.ui.component.ProtoEmpty
import moe.shizuku.manager.ui.component.ProtoGroup
import moe.shizuku.manager.ui.component.ProtoHero
import moe.shizuku.manager.ui.component.ProtoMasterBar
import moe.shizuku.manager.ui.component.ProtoMenuRows
import moe.shizuku.manager.ui.component.ProtoMenuSection
import moe.shizuku.manager.ui.component.ProtoMenuSheet
import moe.shizuku.manager.ui.component.ProtoRow
import moe.shizuku.manager.ui.component.ProtoRowIcon
import moe.shizuku.manager.ui.component.ProtoSearch
import moe.shizuku.manager.ui.component.ProtoSeg
import moe.shizuku.manager.ui.component.ProtoStopNote
import moe.shizuku.manager.ui.component.ProtoTone
import moe.shizuku.manager.ui.component.ProtoToolButton
import moe.shizuku.manager.ui.component.protoAvatarSize
import moe.shizuku.manager.ui.component.protoGroupItems
import moe.shizuku.manager.ui.component.protoStopNoteBottom

/**
 * One switch per app, over the force-dark rule.
 *
 * A list rather than a settings page, because this is a rule about apps and there are hundreds of
 * them: the same shape the hiding lists use, asking a different question. Only apps that can be
 * opened are listed, which is the whole population the question is about - an app with no launcher
 * is an app nobody sits in front of, and the switches below only matter while something is open.
 *
 * Toggling closes the app. Not tidiness: the switches are read when an app starts, so an app that
 * is already running keeps whatever it found, and without the close the feature looks broken until
 * the user works out that they have to reopen things. The app being toggled is behind this screen
 * rather than in front of it, so closing it is invisible.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ForceDarkScreen(bottomPadding: Dp, onBack: () -> Unit) {
    val context = LocalContext.current
    val pm = context.packageManager

    var apps by remember { mutableStateOf<List<PackageInfo>>(emptyList()) }
    var forced by remember { mutableStateOf<Set<String>>(emptySet()) }
    var loading by remember { mutableStateOf(true) }
    var query by remember { mutableStateOf("") }
    var searchOpen by remember { mutableStateOf(false) }
    // One UI opens on Forced, as the prototype does: the apps this mode is doing something to.
    val oneUiStart = !LocalWatch.current
    var showOnlyForced by remember { mutableStateOf(oneUiStart) }
    var version by remember { mutableIntStateOf(0) }
    var running by remember { mutableStateOf(ShizukuStateMachine.isRunning()) }
    var gateOn by remember { mutableStateOf(ForceDark.isEnabled()) }
    var systemTheme by remember { mutableStateOf(ForceDark.usesSystemTheme()) }
    var justToggled by remember { mutableStateOf<String?>(null) }
    // The order this list was last left in. Defaults to A-Z with forced apps on top.
    val sort = rememberAppSort("FORCE_DARK")
    val scope = rememberCoroutineScope()
    var profile by remember { mutableStateOf(ProfileFilter.initial()) }
    val workState = rememberWorkState(version, running)
    // Debug seed: the force dark write failure, shown once on open.
    LaunchedEffect(Unit) {
        if (moe.shizuku.manager.manage.WorkProfiles.seed?.forceDarkFail == true) {
            moe.shizuku.manager.ui.component.AppToast.makeText(
                context, context.getString(R.string.wp_forcedark_off_failed, context.getString(R.string.wp_app_work_suffix, "Instagram")),
                android.widget.Toast.LENGTH_LONG
            ).show()
        }
    }

    LaunchedEffect(version) {
        loading = true
        apps = withContext(Dispatchers.IO) {
            // Only apps with something in the launcher: force dark applies to an app somebody
            // opens. Which those are is asked of the shell, for the same reason the list is.
            val all = InstalledPackages.all(context, 0)
            val launchable = InstalledPackages.launchableKeys()?.let { moe.shizuku.manager.manage.WorkProfiles.seedLaunchable(it) }
            if (launchable != null) {
                all.filter { it.firewallKey() in launchable }
            } else {
                all.filter {
                    runCatching { pm.getLaunchIntentForPackage(it.packageName) != null }
                        .getOrDefault(false)
                }
            }
        }
        forced = withContext(Dispatchers.IO) { ForceDark.apps() }
        running = ShizukuStateMachine.isRunning()
        gateOn = ForceDark.isEnabled()
        systemTheme = ForceDark.usesSystemTheme()
        // Opening the list is as good a reason as any to make sure the watch is up: it may have
        // stood itself down while Shizuku was away, and a list that does nothing looks like a
        // broken switch.
        if (ForceDark.hasWorkToDo()) {
            withContext(Dispatchers.IO) { HidingWatchService.refresh(context) }
        }
        loading = false
    }

    /**
     * Flips one app: the list, then the close that makes the list mean something.
     *
     * The close is what the user would otherwise do by hand every single time, and the reason it
     * is here rather than in a note is that a force-dark feature that appears not to work is
     * indistinguishable from one that does not exist.
     */
    fun toggle(pi: PackageInfo, wanted: Boolean) {
        // Keyed by user as well as package: a work copy is forced apart from the personal one.
        val key = pi.firewallKey()
        val userId = moe.shizuku.manager.manage.WorkProfiles.userOf(pi)
        val packageName = pi.packageName
        forced = if (wanted) forced + key else forced - key
        justToggled = key
        scope.launch {
            val stuck = withContext(Dispatchers.IO) {
                ForceDark.setForced(userId, packageName, wanted)
                if (running) {
                    // The app is closed whether it is being turned on or off: in both directions
                    // the running process is holding the old answer.
                    ForceDark.restart(userId, packageName)
                    HidingWatchService.refresh(context)
                }
                ForceDark.isForced(userId, packageName) != wanted ||
                    (moe.shizuku.manager.manage.WorkProfiles.seed?.forceDarkFail == true && moe.shizuku.manager.manage.WorkProfiles.isWork(userId))
            }
            if (stuck) {
                // Say which copy did not change, and show the switch as it really is.
                val name = appLabel(pm, pi).let {
                    if (moe.shizuku.manager.manage.WorkProfiles.isWork(userId)) context.getString(R.string.wp_app_work_suffix, it) else it
                }
                moe.shizuku.manager.ui.component.AppToast.makeText(
                    context,
                    context.getString(if (wanted) R.string.wp_forcedark_on_failed else R.string.wp_forcedark_off_failed, name),
                    android.widget.Toast.LENGTH_LONG
                ).show()
                forced = withContext(Dispatchers.IO) { ForceDark.apps() }
                justToggled = null
            }
        }
    }

    val shown = remember(apps, forced, query, showOnlyForced, sort.order, sort.keepInPlace, profile, workState.live) {
        val byProfile = if (workState.live) apps.filter { profile.keeps(it) } else apps
        val byState = if (showOnlyForced) byProfile.filter { it.firewallKey() in forced } else byProfile
        val trimmed = query.trim()
        val searched = if (trimmed.isBlank()) {
            byState
        } else {
            byState.filter {
                appLabel(pm, it).contains(trimmed, ignoreCase = true) ||
                    it.packageName.contains(trimmed, ignoreCase = true)
            }
        }
        // The chosen order, then the apps this mode applies to on top of it: the rows somebody
        // opens this screen for are the ones already on. A stable sort keeps the chosen order
        // inside each group, and keeping them in place is the same list without that second pass.
        val ordered = searched.sortedForDisplay(sort.order) { appLabel(pm, it) }
        if (sort.keepInPlace) ordered else ordered.sortedBy { it.firewallKey() !in forced }
    }

    // One place for what turning the mode on or off does: the setting, the screen's own state and
    // telling the watch to look again are three things that must not drift apart, and the switch
    // that does them has moved to the header.
    fun setGate(checked: Boolean) {
        gateOn = checked
        scope.launch {
            withContext(Dispatchers.IO) {
                ForceDark.setEnabled(checked)
                // Turning it off has to put the switches back whether or not this app is the one
                // holding them: the user has just asked for exactly that.
                if (!checked) ForceDark.restoreAlways()
                HidingWatchService.refresh(context)
            }
            version++
        }
    }

    fun setSystemTheme(checked: Boolean) {
        systemTheme = checked
        scope.launch {
            withContext(Dispatchers.IO) {
                ForceDark.setUsesSystemTheme(checked)
                // Off means the theme goes back now, not on the next app change that may never come.
                if (!checked) ForceDark.restoreAlways()
                HidingWatchService.refresh(context)
            }
        }
    }

    DisposableEffect(Unit) {
        val listener: (ShizukuStateMachine.State) -> Unit = { running = it == ShizukuStateMachine.State.RUNNING }
        ShizukuStateMachine.addListener(listener)
        onDispose { ShizukuStateMachine.removeListener(listener) }
    }

    // One UI (prototype `forcedark`): large title, the stopped note, the master On/Off bar and
    // the mode's card, the system-theme switch, search, Forced | Not forced and one grouped
    // list. The order lives in the header's Filter sheet.
    if (!LocalWatch.current) {
        var filterSheet by remember { mutableStateOf(false) }
        val design = LocalDesign.current
        Column(modifier = Modifier.fillMaxSize()) {
            TopAppBar(
                title = { Text(stringResource(R.string.tab_force_dark)) },
                windowInsets = watchTopAppBarInsets(),
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(ProtoIcons.back, contentDescription = null) }
                },
                actions = {
                    ProtoToolButton(
                        icon = ProtoIcons.filter,
                        label = stringResource(R.string.proto_filter_sort),
                        onClick = { filterSheet = true },
                        active = sort.order != SortOrder.ALPHABETICAL || sort.keepInPlace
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
                                onStart = { ShizukuReceiverStarter.start(context, userInitiated = true, reason = "force-dark") }
                            )
                        }
                    }
                    // One UI carries the switch in its On bar too; the other designs only in the card.
                    if (design == Design.ONEUI) item("master") {
                        ProtoMasterBar(
                            on = gateOn,
                            label = stringResource(if (gateOn) R.string.proto_on else R.string.proto_off),
                            onToggle = { setGate(it) }
                        )
                    }
                    item("hero") {
                        ProtoBlock {
                            ProtoHero(
                                icon = ProtoIcons.moon,
                                title = stringResource(
                                    if (gateOn) R.string.force_dark_notification_title else R.string.force_dark_gate_disabled
                                ),
                                plain = stringResource(R.string.force_dark_count, forced.size) + " Â· " +
                                    stringResource(R.string.proto_forcedark_plain),
                                tone = if (gateOn) ProtoTone.OK else ProtoTone.OFF,
                                control = { ExpressiveSwitch(checked = gateOn, onCheckedChange = { setGate(it) }, onAccent = design == Design.BENTO && gateOn) }
                            )
                        }
                    }
                    item("system") {
                        ProtoGroup(rows = listOf({
                                ProtoRow(
                                    label = stringResource(R.string.force_dark_system_theme),
                                    plain = stringResource(R.string.proto_forcedark_system_plain),
                                    lead = { ProtoRowIcon(ProtoIcons.moon, "forcedark") },
                                    onClick = { setSystemTheme(!systemTheme) }
                                ) {
                                    ExpressiveSwitch(checked = systemTheme, onCheckedChange = { setSystemTheme(it) })
                                }
                        }))
                    }
                    item("wpnotes") {
                        WorkListNotes(workState, running, profile) { profile = ProfileFilter.ALL }
                    }
                    item("search") {
                        ProtoBlock(Modifier.alpha(if (gateOn) 1f else GateOffAlpha)) {
                            ProtoSearch(query, { query = it }, stringResource(R.string.app_management_search_hint))
                        }
                    }
                    item("seg") {
                        ProtoBlock(Modifier.alpha(if (gateOn) 1f else GateOffAlpha)) {
                            ProtoSeg(
                                options = listOf(
                                    true to stringResource(R.string.force_dark_filter_forced),
                                    false to stringResource(R.string.force_dark_filter_not)
                                ),
                                selected = showOnlyForced,
                                onSelect = { showOnlyForced = it },
                                enabled = gateOn
                            )
                        }
                    }
                    if (shown.isEmpty()) item("empty") {
                        if (loading) Box(Modifier.fillMaxWidth().padding(vertical = 28.dp), contentAlignment = Alignment.Center) { LoadingIndicator() }
                        else if (running && query.isBlank() && workState.live && profileEmptyText(profile) != null) ProtoEmpty(profileEmptyText(profile)!!)
                        else ProtoEmpty(
                            stringResource(
                                when {
                                    !running -> R.string.apps_needs_shizuku
                                    query.isNotBlank() -> R.string.apps_no_match
                                    showOnlyForced -> R.string.force_dark_empty
                                    else -> R.string.apps_empty
                                }
                            )
                        )
                    } else protoGroupItems(shown, key = { it.rowKey() }) { pi ->
                        val isForced = pi.firewallKey() in forced
                        val label = appLabel(pm, pi)
                        val work = moe.shizuku.manager.manage.WorkProfiles.isWork(pi)
                        ProtoRow(
                            label = label,
                            // A work copy says whose it is: "package · user 10".
                            plain = if (justToggled == pi.firewallKey()) stringResource(R.string.force_dark_toggled) else pi.packageLine(),
                            badge = if (work) workBadge(workState.paused) else null,
                            badgeIcon = if (work) WorkIcons.work else null,
                            lead = {
                                WorkAvatar(work) {
                                    ProtoAvatar(label, MaterialTheme.colorScheme.primary) {
                                        AppIcon(pi.packageName, size = protoAvatarSize())
                                    }
                                }
                            },
                            onClick = if (running && gateOn) ({ toggle(pi, !isForced) }) else null
                        ) {
                            ExpressiveSwitch(
                                checked = isForced,
                                enabled = running && gateOn,
                                onCheckedChange = { checked -> toggle(pi, checked) }
                            )
                        }
                    }
                }
                ScrollToTopButton(listState = listState, bottomPadding = bottomPadding, modifier = Modifier.align(Alignment.BottomEnd))
            }
        }
        if (filterSheet) {
            ProtoMenuSheet(
                title = stringResource(R.string.proto_filter_sort),
                plain = stringResource(R.string.proto_list_filter_plain),
                doneLabel = stringResource(R.string.proto_done),
                onDismiss = { filterSheet = false }
            ) {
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
                if (workState.live && running) ProfileFilterSection(profile, apps) { profile = it }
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
        return
    }

    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            ownSearch = true,
            large = false,
            title = {
                Column {
                    Text(
                        stringResource(R.string.tab_force_dark),
                        style = if (LocalWatch.current) {
                            MaterialTheme.typography.titleSmall
                        } else {
                            MaterialTheme.typography.titleLarge
                        },
                        maxLines = if (LocalWatch.current) 1 else Int.MAX_VALUE,
                        overflow = if (LocalWatch.current) TextOverflow.Ellipsis else TextOverflow.Clip
                    )
                    Text(
                        text = if (!gateOn) {
                            stringResource(
                                if (LocalWatch.current) R.string.force_dark_gate_off
                                else R.string.force_dark_gate_disabled
                            )
                        } else {
                            stringResource(R.string.force_dark_count, forced.size)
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
                if (!LocalWatch.current) {
                    AppSortMenu(
                        sortOrder = sort.order,
                        onSortOrderChange = { sort.order = it },
                        keepInPlace = sort.keepInPlace,
                        onKeepInPlaceChange = { sort.keepInPlace = it }
                    )
                }
                // In the header, where one look at the title says which mode is being switched,
                // and inset the way the title is: this bar has no padding of its own, so a switch
                // put in it without any lands on the glass.
                ExpressiveSwitch(
                    checked = gateOn,
                    onCheckedChange = { checked -> setGate(checked) },
                    modifier = Modifier.padding(end = 16.dp)
                )
            }
        )

        // The switch itself is in the header; what used to be here was a card saying "Enabled" or
        // "Disabled" above the list, which is the one thing a switch already says.

        SegmentedCard(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
            ListItem(
                headlineContent = { Text(stringResource(R.string.force_dark_system_theme)) },
                trailingContent = {
                    ExpressiveSwitch(
                        checked = systemTheme,
                        onCheckedChange = { checked ->
                            systemTheme = checked
                            scope.launch {
                                withContext(Dispatchers.IO) {
                                    ForceDark.setUsesSystemTheme(checked)
                                    // Off means the theme goes back now, not on the next app
                                    // change that may never come.
                                    if (!checked) ForceDark.restoreAlways()
                                    HidingWatchService.refresh(context)
                                }
                            }
                        }
                    )
                },
                colors = ListItemDefaults.colors(containerColor = Color.Transparent)
            )
        }

        // A mode that is switched off keeps its list, dimmed: the list is what the gate exists to
        // preserve, and the per-app switches on it are one of the reasons to come back to a mode
        // that is off.
        val contentAlpha = if (gateOn) 1f else GateOffAlpha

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
                label = stringResource(R.string.force_dark_filter_not),
                count = apps.count { it.firewallKey() !in forced },
                selected = !showOnlyForced,
                enabled = gateOn,
                onClick = { showOnlyForced = false }
            )
            AppFilterChip(
                modifier = Modifier.weight(1f),
                label = stringResource(R.string.force_dark_filter_forced),
                count = apps.count { it.firewallKey() in forced },
                selected = showOnlyForced,
                enabled = gateOn,
                onClick = { showOnlyForced = true }
            )
            if (LocalWatch.current) {
                IconButton(
                    onClick = {
                        searchOpen = !searchOpen
                        if (!searchOpen) query = ""
                    },
                    enabled = gateOn
                ) {
                    Icon(
                        if (searchOpen) Icons.Filled.Close else Icons.Filled.Search,
                        contentDescription = stringResource(R.string.app_management_search_hint)
                    )
                }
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
            // Shut with the list while the gate is off: what is shown then is what is being kept,
            // not something to sieve.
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
                items(shown, key = { it.rowKey() }) { pi ->
                    val isForced = pi.firewallKey() in forced
                    SegmentedCard {
                        ListItem(
                            leadingContent = { WorkAvatar(moe.shizuku.manager.manage.WorkProfiles.isWork(pi)) { AppIcon(pi) } },
                            headlineContent = { Text(appLabel(pm, pi)) },
                            supportingContent = {
                                AppRowLine(
                                    // The line under the name answers the one question the switch
                                    // raises the moment it moves: whether anything happened.
                                    text = if (justToggled == pi.firewallKey()) {
                                        stringResource(R.string.force_dark_toggled)
                                    } else {
                                        pi.packageLine()
                                    }
                                ) {
                                    AppStatusChips(pi, hidden = false)
                                    ExpressiveSwitch(
                                        checked = isForced,
                                        // Dimmed and inert while the gate is off: the list is being
                                        // kept, not applied, and a switch that changes nothing is
                                        // one to stop offering.
                                        enabled = running && gateOn,
                                        onCheckedChange = { checked -> toggle(pi, checked) }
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
                            !running -> Text(
                                text = stringResource(R.string.apps_needs_shizuku),
                                style = MaterialTheme.typography.bodyMedium,
                                textAlign = TextAlign.Center
                            )

                            query.isNotBlank() -> Text(
                                text = stringResource(R.string.apps_no_match),
                                style = MaterialTheme.typography.bodyMedium,
                                textAlign = TextAlign.Center
                            )

                            showOnlyForced -> Text(
                                text = stringResource(R.string.force_dark_empty),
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
}
