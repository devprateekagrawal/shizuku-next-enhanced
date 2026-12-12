package moe.shizuku.manager.ui.screen

import androidx.compose.foundation.background
import moe.shizuku.manager.ui.component.AppToast
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import moe.shizuku.manager.ui.component.ProtoAction
import androidx.compose.runtime.DisposableEffect
import moe.shizuku.manager.receiver.ShizukuReceiverStarter
import moe.shizuku.manager.ui.component.ProtoStopNote
import moe.shizuku.manager.ui.component.ExpressiveSwitch
import moe.shizuku.manager.ui.component.ProtoButton
import moe.shizuku.manager.ui.component.ProtoValue
import moe.shizuku.manager.ui.component.ProtoRowIcon
import moe.shizuku.manager.ui.component.ProtoRow
import moe.shizuku.manager.ui.component.ProtoNote
import moe.shizuku.manager.ui.component.ProtoBlock
import moe.shizuku.manager.ui.component.ProtoBtnKind
import moe.shizuku.manager.ui.component.ProtoChip
import moe.shizuku.manager.ui.component.ProtoChips
import moe.shizuku.manager.ui.component.ProtoCountLine
import moe.shizuku.manager.ui.component.ProtoEmpty
import moe.shizuku.manager.ui.component.ProtoFloatActions
import moe.shizuku.manager.ui.component.ProtoGroup
import moe.shizuku.manager.ui.component.ProtoMenuSection
import moe.shizuku.manager.ui.component.ProtoMenuSheet
import moe.shizuku.manager.ui.component.ProtoSearch
import moe.shizuku.manager.ui.component.ProtoSeg
import moe.shizuku.manager.ui.component.ProtoSpace
import moe.shizuku.manager.ui.component.ProtoToolButton
import moe.shizuku.manager.ui.component.protoFloatActionsInset
import moe.shizuku.manager.ui.component.protoWarn
import moe.shizuku.manager.ui.theme.Design
import moe.shizuku.manager.ui.theme.LocalDesign
import moe.shizuku.manager.ui.theme.LocalTelevision
import moe.shizuku.manager.ui.component.ProtoIcons
import moe.shizuku.manager.ui.component.pageSearchTarget
import android.content.Context
import android.content.pm.PackageInfo
import android.os.Process
import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.SaveAlt
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Stop
import moe.shizuku.manager.ui.component.AppAlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import moe.shizuku.manager.ui.component.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import moe.shizuku.manager.ui.component.televisionTextInput
import moe.shizuku.manager.ui.component.PillButtonQuiet
import moe.shizuku.manager.ui.component.ScrollToTopButton
import moe.shizuku.manager.AppConstants
import moe.shizuku.manager.R
import moe.shizuku.manager.ShizukuSettings
import moe.shizuku.manager.manage.InstalledPackages
import moe.shizuku.manager.manage.Logcat
import moe.shizuku.manager.ui.component.AppFilterChip
import moe.shizuku.manager.ui.component.CenteredMessage
import moe.shizuku.manager.ui.component.packageLine
import moe.shizuku.manager.ui.component.rowKey
import moe.shizuku.manager.ui.component.appLabel
import moe.shizuku.manager.ui.theme.LocalWatch
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import moe.shizuku.manager.utils.Diag
import moe.shizuku.manager.utils.ShizukuStateMachine
import moe.shizuku.manager.utils.runShellCommand
import moe.shizuku.manager.utils.shareAppLog
import moe.shizuku.manager.utils.shareFile

/** Which lines the list is showing. */
private enum class LogFilter { ALL, PROBLEMS, CRASHES }

/**
 * What this app has done, and what the device is saying.
 *
 * Two different logs, and they are two tabs rather than one merged list because they answer
 * different questions. The first is this app's own record - the watch, the watchdog, the state
 * machine - which is the one to read when something this app did went wrong. The second is
 * logcat: the device's own log, which an app cannot read for itself because `READ_LOGS` has been
 * signature|privileged since Android 4.1 and is reached here through the shell this app already
 * holds. That one is what to record when *another* app is misbehaving, which is the reason
 * anybody installs a log reader at all.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LogScreen(bottomPadding: Dp, onBack: () -> Unit) {
    var tab by remember { mutableIntStateOf(0) }

    // One UI (prototype core.js `log`): large-title header whose tools belong to the tab, the
    // three tabs as a segmented control, and This app's lines as raw rows in one card.
    if (LocalDesign.current == Design.ONEUI && !LocalWatch.current && !LocalTelevision.current) {
        // Debug captures only: --es sub logview opens Saved and its newest recording (DebugNav).
        LaunchedEffect(moe.shizuku.manager.ui.DebugNav.request?.nonce) {
            if (moe.shizuku.manager.ui.DebugNav.sub == "logview") tab = 2
        }
        val chrome = OneUiLogChrome(
            header = { actions ->
                TopAppBar(
                    title = { Text(stringResource(R.string.tab_log)) },
                    windowInsets = watchTopAppBarInsets(),
                    navigationIcon = {
                        IconButton(onClick = onBack) { Icon(ProtoIcons.back, contentDescription = null) }
                    },
                    actions = actions
                )
            },
            tabs = {
                ProtoSeg(
                    modifier = Modifier.padding(horizontal = ProtoSpace.side()),
                    options = listOf(
                        0 to stringResource(R.string.log_tab_app),
                        1 to stringResource(R.string.log_tab_capture),
                        2 to stringResource(R.string.log_tab_saved)
                    ),
                    selected = tab,
                    onSelect = { tab = it }
                )
            }
        )
        when (tab) {
            0 -> AppLogTab(bottomPadding, chrome)
            1 -> OneUiCaptureTab(chrome, bottomPadding)
            else -> OneUiSavedTab(chrome, bottomPadding)
        }
        return
    }

    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            large = false,
            title = {
                Column {
                    Text(stringResource(R.string.tab_log))
                    Text(
                        text = stringResource(
                            when (tab) {
                                0 -> R.string.log_tab_app
                                1 -> R.string.log_tab_capture
                                else -> R.string.log_tab_saved
                            }
                        ),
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
            }
        )

        PrimaryTabRow(selectedTabIndex = tab) {
            Tab(
                selected = tab == 0,
                onClick = { tab = 0 },
                text = { Text(stringResource(R.string.log_tab_app)) }
            )
            Tab(
                selected = tab == 1,
                onClick = { tab = 1 },
                text = { Text(stringResource(R.string.log_tab_capture)) }
            )
            Tab(
                selected = tab == 2,
                onClick = { tab = 2 },
                text = { Text(stringResource(R.string.log_tab_saved)) }
            )
        }

        when (tab) {
            0 -> AppLogTab(bottomPadding)
            1 -> CaptureTab(bottomPadding)
            else -> SavedTab(bottomPadding)
        }
    }
}

/**
 * This app's own log, as it was before there was anything else on this screen: the last day of
 * lines, searchable, filterable by tag, and a pull that brings in the shell-written tags this
 * app does not write itself.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AppLogTab(bottomPadding: Dp, oneUi: OneUiLogChrome? = null) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var entries by remember { mutableStateOf<List<Diag.Entry>>(emptyList()) }
    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf(LogFilter.ALL) }
    var tag by remember { mutableStateOf<String?>(null) }
    var pulling by remember { mutableStateOf(false) }
    var version by remember { mutableIntStateOf(0) }

    LaunchedEffect(version) {
        entries = withContext(Dispatchers.IO) { Diag.entries() }
    }

    val tags = remember(entries) { Diag.tags().take(6) }
    val shown = remember(entries, query, filter, tag) {
        val byKind = when (filter) {
            LogFilter.ALL -> entries
            LogFilter.CRASHES -> entries.filter { it.level == 'F' || Logcat.isCrash(it.message) }
            LogFilter.PROBLEMS -> entries.filter { it.level == 'W' || it.level == 'E' }
        }
        val byTag = tag?.let { chosen -> byKind.filter { it.tag == chosen } } ?: byKind
        val trimmed = query.trim()
        if (trimmed.isBlank()) {
            byTag
        } else {
            byTag.filter {
                it.message.contains(trimmed, ignoreCase = true) ||
                    it.tag.contains(trimmed, ignoreCase = true)
            }
        }.reversed()
    }

    fun pull() {
        scope.launch {
            pulling = true
            val added = withContext(Dispatchers.IO) { pullLogcat() }
            pulling = false
            version++
            if (added > 0) {
                AppToast.makeText(context, context.getString(R.string.log_pulled, added), Toast.LENGTH_SHORT)
                    .show()
            }
        }
    }

    fun save() {
        val file = Diag.export()
        AppToast.makeText(
            context,
            if (file == null) context.getString(R.string.log_nothing_to_save)
            else context.getString(R.string.log_saved, file.name),
            Toast.LENGTH_LONG
        ).show()
    }

    fun share() {
        scope.launch {
            if (!shareAppLog(context)) {
                AppToast.makeText(context, context.getString(R.string.log_share_failed), Toast.LENGTH_SHORT).show()
            }
        }
    }

    fun clear() {
        Diag.clear()
        setPulledUpTo(0L)
        version++
        AppToast.makeText(context, context.getString(R.string.log_cleared), Toast.LENGTH_SHORT).show()
    }

    if (oneUi != null) {
        OneUiAppLog(
            chrome = oneUi,
            bottomPadding = bottomPadding,
            entries = entries,
            shown = shown,
            tags = tags,
            query = query,
            onQuery = { query = it },
            filter = filter,
            onFilter = { filter = it },
            tag = tag,
            onTag = { tag = it },
            pulling = pulling,
            onPull = { pull() },
            onSave = { save() },
            onShare = { share() },
            onClear = { clear() }
        )
        return
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AppFilterChip(
                label = stringResource(R.string.log_filter_all),
                count = entries.size,
                selected = filter == LogFilter.ALL && tag == null,
                fill = false,
                onClick = { filter = LogFilter.ALL; tag = null }
            )
            AppFilterChip(
                label = stringResource(R.string.log_filter_problems),
                count = entries.count { it.level == 'W' || it.level == 'E' },
                selected = filter == LogFilter.PROBLEMS,
                fill = false,
                onClick = {
                    filter = if (filter == LogFilter.PROBLEMS) LogFilter.ALL else LogFilter.PROBLEMS
                }
            )
            tags.forEach { name ->
                AppFilterChip(
                    label = name,
                    count = entries.count { it.tag == name },
                    selected = tag == name,
                    fill = false,
                    onClick = { tag = if (tag == name) null else name }
                )
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            IconButton(onClick = { pull() }, enabled = !pulling) {
                Icon(Icons.Outlined.Refresh, contentDescription = stringResource(R.string.log_refresh))
            }
            IconButton(
                onClick = {
                    val file = Diag.export()
                    AppToast.makeText(
                        context,
                        if (file == null) context.getString(R.string.log_nothing_to_save)
                        else context.getString(R.string.log_saved, file.name),
                        Toast.LENGTH_LONG
                    ).show()
                }
            ) {
                Icon(Icons.Outlined.SaveAlt, contentDescription = stringResource(R.string.log_save))
            }
            // The whole day of lines, not the tail a report carries: somebody looking at the lines
            // that matter should be able to send them on from here, without opening the report
            // dialog to do it.
            IconButton(
                onClick = {
                    scope.launch {
                        if (!shareAppLog(context)) {
                            AppToast.makeText(
                                context,
                                context.getString(R.string.log_share_failed),
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }
                }
            ) {
                Icon(Icons.Outlined.Share, contentDescription = stringResource(R.string.log_session_share))
            }
            IconButton(
                onClick = {
                    Diag.clear()
                    setPulledUpTo(0L)
                    version++
                    AppToast.makeText(context, context.getString(R.string.log_cleared), Toast.LENGTH_SHORT).show()
                }
            ) {
                Icon(Icons.Outlined.DeleteSweep, contentDescription = stringResource(R.string.log_clear))
            }
        }

        SearchField(query) { query = it }

        Box(modifier = Modifier.fillMaxSize()) {
            // Identified once per read rather than per frame: the entries are the same objects
            // until the log is read again, and handing them new ids every recomposition would
            // make the list re-key itself on every pass.
            val rows = remember(shown) { shown.mapIndexed { index, entry -> entry.toRow(index.toLong()) } }
            LogLineList(
                lines = rows,
                query = query,
                bottomPadding = bottomPadding
            )

            if (shown.isEmpty()) {
                CenteredMessage {
                    Text(
                        text = stringResource(
                            if (query.isNotBlank() || tag != null) R.string.apps_no_match
                            else R.string.log_empty
                        ),
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        }
    }
}

/**
 * Recording the device's log, for one app or for everything.
 *
 * The scope is picked before anything starts, because a log is not something to begin by
 * accident: whole-device recording is every app's output at once, and one app's is what somebody
 * reproducing a crash actually needs.
 */
@Composable
private fun CaptureTab(bottomPadding: Dp) {
    val context = LocalContext.current
    val state by Logcat.state.collectAsStateWithLifecycle()
    val listState = rememberLazyListState()

    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf(LogFilter.ALL) }
    var chosen by remember { mutableStateOf<Logcat.Scope?>(null) }
    var picking by remember { mutableStateOf(false) }

    val shown = remember(state.lines, query, filter) {
        filterLines(state.lines, query, filter)
    }

    // A crash is why somebody is recording, so the button that goes to the newest one is the
    // first thing on the row: scrolling a live list by hand while the app under test is
    // misbehaving is not a thing anybody can do.
    val lastCrash = remember(shown.lastOrNull()) { shown.indexOfLast { it.crash } }

    // Follow the tail while somebody is watching, and stop following the moment they scroll up -
    // a live list that keeps yanking itself back down is one nobody can read a line of.
    LaunchedEffect(shown.size, listState.isScrollInProgress) {
        if (listState.isScrollInProgress || shown.isEmpty()) return@LaunchedEffect
        val last = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
        if (last >= shown.size - 3) listState.animateScrollToItem(shown.lastIndex)
    }

    state.stoppedBy?.let { reason ->
        LaunchedEffect(reason) {
            AppToast.makeText(
                context,
                context.getString(
                    when (reason) {
                        Logcat.StopReason.SIZE -> R.string.log_capture_stopped_size
                        Logcat.StopReason.TIME -> R.string.log_capture_stopped_time
                        Logcat.StopReason.ENDED -> R.string.log_capture_stopped_ended
                    }
                ),
                Toast.LENGTH_LONG
            ).show()
            Logcat.clearStopReason()
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = {
                    if (Logcat.isRunning()) {
                        Logcat.stop()
                    } else {
                        val scope = chosen ?: Logcat.Scope.Device
                        if (!Logcat.start(context, scope)) {
                            AppToast.makeText(
                                context,
                                context.getString(R.string.log_capture_needs_shizuku),
                                Toast.LENGTH_LONG
                            ).show()
                        }
                    }
                },
                enabled = ShizukuStateMachine.isRunning() || Logcat.isRunning()
            ) {
                Icon(
                    if (state.running) Icons.Outlined.Stop else Icons.Outlined.PlayArrow,
                    contentDescription = null
                )
                Text(
                    text = stringResource(
                        if (state.running) R.string.log_capture_stop else R.string.log_capture_start
                    ),
                    modifier = Modifier.padding(start = 8.dp)
                )
            }

            // Outlined, and not a text button: a text button has no border and no container, so
            // the scope sat next to Start as bare words and read as a label rather than as the
            // one thing on this row that can be changed. The arrow says it opens something.
            OutlinedButton(
                onClick = { picking = true },
                enabled = !state.running,
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = chosen?.label ?: stringResource(R.string.log_capture_device),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Icon(Icons.Filled.ArrowDropDown, contentDescription = null)
            }
        }

        Text(
            text = if (state.running) {
                stringResource(
                    R.string.log_capture_running,
                    state.scopeLabel,
                    state.lines.size,
                    sizeText(state.bytes)
                )
            } else {
                stringResource(R.string.log_capture_idle)
            },
            modifier = Modifier.padding(horizontal = 20.dp),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AppFilterChip(
                label = stringResource(R.string.log_filter_all),
                count = state.lines.size,
                selected = filter == LogFilter.ALL,
                fill = false,
                onClick = { filter = LogFilter.ALL }
            )
            AppFilterChip(
                label = stringResource(R.string.log_filter_problems),
                count = state.lines.count { it.level == 'W' || it.level == 'E' },
                selected = filter == LogFilter.PROBLEMS,
                fill = false,
                onClick = { filter = LogFilter.PROBLEMS }
            )
            AppFilterChip(
                label = stringResource(R.string.log_filter_crashes),
                count = state.lines.count { it.crash },
                selected = filter == LogFilter.CRASHES,
                fill = false,
                onClick = { filter = LogFilter.CRASHES }
            )
            if (lastCrash >= 0) {
                val jump = rememberCoroutineScope()
                PillButtonQuiet(onClick = { jump.launch { listState.animateScrollToItem(lastCrash) } }) {
                    Text(stringResource(R.string.log_capture_jump))
                }
            }
        }

        SearchField(query) { query = it }

        Box(modifier = Modifier.fillMaxSize()) {
            LogLineList(lines = shown, query = query, bottomPadding = bottomPadding, listState = listState)

            if (shown.isEmpty()) {
                CenteredMessage {
                    Text(
                        text = stringResource(
                            if (query.isNotBlank() || filter != LogFilter.ALL) R.string.apps_no_match
                            else if (state.running) R.string.log_capture_waiting
                            else R.string.log_capture_empty
                        ),
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        }
    }

    if (picking) {
        AppPickerDialog(
            onDismiss = { picking = false },
            onPick = { picked ->
                chosen = picked
                picking = false
            }
        )
    }
}

/** What has been recorded, newest first, to read again, share or delete. */
@Composable
private fun SavedTab(bottomPadding: Dp) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var sessions by remember { mutableStateOf<List<Logcat.Session>>(emptyList()) }
    var viewing by remember { mutableStateOf<Logcat.Session?>(null) }
    var version by remember { mutableIntStateOf(0) }

    LaunchedEffect(version) {
        sessions = withContext(Dispatchers.IO) { Logcat.sessions(context) }
    }

    val open = viewing
    if (open != null) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
            ) {
                IconButton(onClick = { viewing = null }) {
                    Icon(ProtoIcons.back, contentDescription = null)
                }
                Text(open.file.name, style = MaterialTheme.typography.titleSmall, maxLines = 1)
                Box(modifier = Modifier.weight(1f))
                IconButton(onClick = { shareFile(context, open.file) }) {
                    Icon(Icons.Outlined.Share, contentDescription = stringResource(R.string.log_session_share))
                }
            }
            LogLineList(
                lines = Logcat.read(open),
                query = "",
                bottomPadding = bottomPadding
            )
        }
        return
    }

    Box(modifier = Modifier.fillMaxSize()) {
        val listState = rememberLazyListState()
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = bottomPadding)
        ) {
            items(sessions, key = { it.name }) { session ->
                SessionRow(
                    session = session,
                    onOpen = { viewing = session },
                    onShare = { shareFile(context, session.file) },
                    onDelete = {
                        scope.launch {
                            val done = withContext(Dispatchers.IO) { Logcat.delete(session) }
                            version++
                            AppToast.makeText(
                                context,
                                context.getString(
                                    if (done) R.string.log_session_deleted else R.string.log_session_busy,
                                    session.name
                                ),
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }
                )
                HorizontalDivider()
            }
        }

        if (sessions.isEmpty()) {
            CenteredMessage {
                Text(
                    text = stringResource(R.string.log_saved_empty),
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }

        ScrollToTopButton(
            listState = listState,
            bottomPadding = bottomPadding,
            modifier = Modifier.align(Alignment.BottomEnd)
        )
    }
}

@Composable
private fun SessionRow(
    session: Logcat.Session,
    onOpen: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit
) {
    val running = Logcat.isRunning() && Logcat.state.value.file == session.file

    ListItem(
        modifier = Modifier.clickable(onClick = onOpen),
        headlineContent = { Text(session.file.name, maxLines = 1) },
        supportingContent = {
            Text(
                text = buildString {
                    append(
                        if (session.packageName.isEmpty()) stringResource(R.string.log_capture_device)
                        else session.packageName
                    )
                    append(" · ")
                    append(sizeText(session.bytes))
                    if (running) {
                        append(" · ")
                        append(stringResource(R.string.log_session_running))
                    }
                },
                maxLines = 1
            )
        },
        trailingContent = {
            Row {
                if (!running) {
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Outlined.Delete, contentDescription = stringResource(R.string.log_session_delete))
                    }
                }
                IconButton(onClick = onShare) {
                    Icon(Icons.Outlined.Share, contentDescription = stringResource(R.string.log_session_share))
                }
            }
        },
        colors = ListItemDefaults.colors(containerColor = Color.Transparent)
    )
}

/** Picking the app to record, from the same shell-backed list every other list uses. */
@Composable
private fun AppPickerDialog(onDismiss: () -> Unit, onPick: (Logcat.Scope.App) -> Unit) {
    val context = LocalContext.current
    val pm = context.packageManager

    var apps by remember { mutableStateOf<List<PackageInfo>>(emptyList()) }
    var query by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        apps = withContext(Dispatchers.IO) { InstalledPackages.all(context, 0) }
    }

    val shown = remember(apps, query) {
        val trimmed = query.trim()
        val filtered = if (trimmed.isBlank()) {
            apps
        } else {
            apps.filter {
                appLabel(pm, it).contains(trimmed, ignoreCase = true) ||
                    it.packageName.contains(trimmed, ignoreCase = true)
            }
        }
        filtered.sortedBy { appLabel(pm, it).lowercase() }.take(200)
    }

    if (LocalWatch.current) {
        Dialog(
            onDismissRequest = onDismiss,
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            // 600dp is taller than the watch: the list and its title ran off the display.
            // A full-height sheet keeps the title, the search field and the rows on screen.
            val watchHeight = LocalConfiguration.current.screenHeightDp.dp
            Surface(
                modifier = Modifier.fillMaxWidth().height(watchHeight),
                color = MaterialTheme.colorScheme.background
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(start = 24.dp, end = 24.dp, top = 48.dp, bottom = 16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            stringResource(R.string.log_capture_choose),
                            style = MaterialTheme.typography.titleSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = onDismiss) {
                            Icon(
                                Icons.Filled.Close,
                                contentDescription = stringResource(android.R.string.cancel)
                            )
                        }
                    }
                    WatchAppSearchField(query, stringResource(R.string.log_capture_choose_hint)) { query = it }
                    LazyColumn(modifier = Modifier.weight(1f)) {
                        items(shown, key = { it.rowKey() }) { pi ->
                            ListItem(
                                modifier = Modifier.clickable {
                                    onPick(
                                        Logcat.Scope.App(
                                            packageName = pi.packageName,
                                            label = appLabel(pm, pi),
                                            uid = pi.applicationInfo?.uid ?: 0
                                        )
                                    )
                                },
                                headlineContent = { Text(appLabel(pm, pi), maxLines = 1) },
                                colors = ListItemDefaults.colors(containerColor = Color.Transparent)
                            )
                        }
                    }
                }
            }
        }
        return
    }

    if (LocalDesign.current == Design.ONEUI) {
        // The prototype's `pickapp` menu: a sheet with a search box and icon + name rows.
        ProtoMenuSheet(
            title = stringResource(R.string.log_capture_choose),
            doneLabel = stringResource(R.string.proto_done),
            onDismiss = onDismiss
        ) {
            ProtoMenuSection {
                ProtoSearch(query, { query = it }, stringResource(R.string.log_capture_choose_hint), pageSearch = false)
            }
            // `.msec .rows`: 6 dp top and bottom, five 62 dp rows in view, `.row+.row` rules inset 24 dp.
            val sep = MaterialTheme.colorScheme.outlineVariant
            LazyColumn(Modifier.fillMaxWidth().height(322.dp), contentPadding = PaddingValues(vertical = 6.dp)) {
                itemsIndexed(shown, key = { _, it -> it.rowKey() }) { i, pi ->
                    ProtoRow(
                        label = appLabel(pm, pi),
                        modifier = Modifier.drawBehind {
                            if (i > 0) drawRect(sep, Offset(24.dp.toPx(), 0f), size.copy(width = size.width - 48.dp.toPx(), height = 1.dp.toPx()))
                        },
                        padding = PaddingValues(vertical = 12.dp),
                        lead = { moe.shizuku.manager.ui.component.AppIcon(pi, 38.dp) },
                        onClick = {
                            onPick(Logcat.Scope.App(packageName = pi.packageName, label = appLabel(pm, pi), uid = pi.applicationInfo?.uid ?: 0))
                        }
                    )
                }
            }
        }
        return
    }

    AppAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.log_capture_choose)) },
        text = {
            Column {
                SearchField(query, stringResource(R.string.log_capture_choose_hint)) { query = it }
                LazyColumn(modifier = Modifier.height(420.dp)) {
                    items(shown, key = { it.rowKey() }) { pi ->
                        ListItem(
                            modifier = Modifier.clickable {
                                onPick(
                                    Logcat.Scope.App(
                                        packageName = pi.packageName,
                                        label = appLabel(pm, pi),
                                        uid = pi.applicationInfo?.uid ?: 0
                                    )
                                )
                            },
                            headlineContent = { Text(appLabel(pm, pi), maxLines = 1) },
                            supportingContent = { Text(pi.packageLine(), maxLines = 1) },
                            colors = ListItemDefaults.colors(containerColor = Color.Transparent)
                        )
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            PillButtonQuiet(onClick = onDismiss) { Text(stringResource(android.R.string.cancel)) }
        }
    )
}

// ---- the pieces both tabs use ----------------------------------------------------

/** The filter every list of lines answers to. */
private fun filterLines(lines: List<Logcat.Line>, query: String, filter: LogFilter): List<Logcat.Line> {
    val byKind = when (filter) {
        LogFilter.ALL -> lines
        LogFilter.PROBLEMS -> lines.filter { it.level == 'W' || it.level == 'E' }
        LogFilter.CRASHES -> lines.filter { it.crash }
    }
    val trimmed = query.trim()
    if (trimmed.isBlank()) return byKind
    return byKind.filter {
        it.message.contains(trimmed, ignoreCase = true) ||
            it.tag.contains(trimmed, ignoreCase = true)
    }
}

/** The search box, the same shape on both tabs. */
@Composable
private fun WatchAppSearchField(
    query: String,
    hint: String,
    onQuery: (String) -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainerHigh
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().height(48.dp).padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Icons.Filled.Search,
                contentDescription = null,
                modifier = Modifier.size(20.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
            BasicTextField(
                value = query,
                onValueChange = onQuery,
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyMedium.copy(
                    fontFamily = FontFamily.Monospace,
                    color = MaterialTheme.colorScheme.onSurface
                ),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                modifier = Modifier.weight(1f).padding(horizontal = 8.dp),
                decorationBox = { inner ->
                    if (query.isEmpty()) {
                        Text(
                            hint,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    inner()
                }
            )
            if (query.isNotEmpty()) {
                IconButton(onClick = { onQuery("") }, modifier = Modifier.size(40.dp)) {
                    Icon(
                        Icons.Filled.Close,
                        contentDescription = stringResource(android.R.string.cancel),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun SearchField(
    query: String,
    hint: String = stringResource(R.string.log_search_hint),
    onQuery: (String) -> Unit
) {
    OutlinedTextField(
        value = query,
        onValueChange = onQuery,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
            .televisionTextInput(MaterialTheme.shapes.extraLarge)
            .pageSearchTarget(),
        placeholder = { Text(hint) },
        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
        trailingIcon = {
            if (query.isNotEmpty()) {
                IconButton(onClick = { onQuery("") }) {
                    Icon(Icons.Filled.Close, contentDescription = stringResource(android.R.string.cancel))
                }
            }
        },
        singleLine = true,
        textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace),
        shape = MaterialTheme.shapes.extraLarge,
        colors = OutlinedTextFieldDefaults.colors(
            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
            focusedBorderColor = MaterialTheme.colorScheme.primary
        )
    )
}

/**
 * The lines, the way the shell's transcript draws them: fixed width, the time in its own column,
 * the search term marked where it was found, and a crash's announcing line picked out.
 */
@Composable
private fun LogLineList(
    lines: List<Logcat.Line>,
    query: String,
    bottomPadding: Dp,
    listState: androidx.compose.foundation.lazy.LazyListState = rememberLazyListState()
) {
    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, top = 4.dp, end = 16.dp, bottom = bottomPadding),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            // Keyed on the line's own identity rather than on what it says: a log holds lines that
            // are identical in every field, and a key that repeats is a crash rather than a
            // duplicate row.
            items(lines, key = { it.id }) { line ->
                LogLine(line, query)
            }
        }

        ScrollToTopButton(
            listState = listState,
            bottomPadding = bottomPadding,
            modifier = Modifier.align(Alignment.BottomEnd)
        )
    }
}

@Composable
private fun LogLine(line: Logcat.Line, query: String) {
    val tone = when {
        line.crash -> MaterialTheme.colorScheme.error
        line.level == 'E' -> MaterialTheme.colorScheme.error
        line.level == 'W' -> MaterialTheme.colorScheme.tertiary
        line.level == 'D' -> MaterialTheme.colorScheme.onSurfaceVariant
        else -> MaterialTheme.colorScheme.onSurface
    }

    Surface(
        color = if (line.crash) MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.35f) else Color.Transparent
    ) {
        Text(
            text = buildAnnotatedString {
                withStyle(SpanStyle(color = MaterialTheme.colorScheme.onSurfaceVariant)) {
                    append("${Diag.stamp(line.at)}  ")
                }
                withStyle(SpanStyle(fontWeight = FontWeight.SemiBold)) { append(line.tag) }
                append("  ")
                if (query.isBlank()) append(line.message) else appendMarked(line.message, query)
            },
            fontFamily = FontFamily.Monospace,
            style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
            color = tone
        )
    }
}

/** The message with every occurrence of [query] picked out. */
private fun AnnotatedString.Builder.appendMarked(message: String, query: String) {
    var index = 0
    while (true) {
        val at = message.indexOf(query, index, ignoreCase = true)
        if (at < 0) {
            append(message.substring(index))
            return
        }
        append(message.substring(index, at))
        withStyle(SpanStyle(background = Color(0x66FFB74D))) {
            append(message.substring(at, at + query.length))
        }
        index = at + query.length
    }
}

/**
 * Reads logcat through the shell and keeps what this app has not already stored.
 *
 * The API and the server are other processes, so their lines only exist in logcat; the tags here
 * are the ones Shizuku writes under, and the lines this app writes itself are skipped because
 * [Diag] already has them - which is what makes a second refresh add nothing rather than
 * everything twice.
 *
 * Runs shell commands; not for the main thread.
 */
/**
 * The newest logcat line this app has stored.
 *
 * Without it every pull took the same window again and appended all of it, so pressing
 * refresh twice doubled the stored log. That is what made a handful of attach lines read as a
 * flood (issue #122). Kept in the preferences rather than in memory so a restart of the app
 * does not import the same window again either.
 */
private const val PREF_PULLED_UP_TO = "log_pulled_up_to"

private fun pulledUpTo(): Long =
    ShizukuSettings.getPreferences().getLong(PREF_PULLED_UP_TO, 0L)

private fun setPulledUpTo(at: Long) {
    ShizukuSettings.getPreferences().edit().putLong(PREF_PULLED_UP_TO, at).apply()
}

private fun pullLogcat(): Int {
    val filter = SHIZUKU_TAGS.joinToString(" ") { "$it:V" }
    val out = runShellCommand("logcat -d -v epoch -t 600 $filter '*:S' 2>/dev/null") ?: return 0

    val since = pulledUpTo()
    var newest = since
    var added = 0
    out.lineSequence().forEach { line ->
        val match = LOGCAT.find(line) ?: return@forEach
        val pid = match.groupValues[2].toIntOrNull()
        val tag = match.groupValues[4].trim()
        // Ours are already stored, with the tag this app uses for them.
        if (OWN_TAGS.any { tag.startsWith(it) }) return@forEach
        // The attach line is written by every app that embeds this API, under a tag that names
        // no process: a server start hands the binder to all of them, and this screen pulled
        // every one of those lines into this app's log. That is the burst of
        // "ShizukuApplication attachApplication" reported in issue #122, and the line that
        // belongs here is this process's own.
        if (tag == "ShizukuApplication" && pid != Process.myPid()) return@forEach
        val at = match.groupValues[1].toDoubleOrNull()?.times(1000)?.toLong() ?: return@forEach
        // Already stored by an earlier pull.
        if (at <= since) return@forEach
        Diag.store(
            at,
            match.groupValues[3].firstOrNull() ?: 'I',
            tag,
            match.groupValues[5].trim()
        )
        if (at > newest) newest = at
        added++
    }
    if (newest > since) setPulledUpTo(newest)
    return added
}

private val SHIZUKU_TAGS = listOf(
    "Shizuku", "ShizukuServer", "ShizukuStarter", "ShizukuApi", "ShizukuManager",
    "ShizukuWatchdog", "ShizukuStateMachine", "ShizukuApplication"
)

/**
 * `-v epoch`: `"         1790809925.077 11885 11885 I ShizukuApi: message"`.
 *
 * The timestamp is padded to a fixed width, so the line starts with spaces - the first version
 * of this anchored on a digit and matched nothing at all, which looked exactly like there being
 * nothing to pull. The pid is captured because the tag alone cannot say which process a line
 * came from, and one of these tags is written by every app that embeds the API.
 */
private val LOGCAT = Regex("""^\s*(\d+\.\d+)\s+(\d+)\s+\d+\s+([VDIWEF])\s+(.+?):\s?(.*)$""")

private val OWN_TAGS = listOf(AppConstants.TAG, "ShizukuWatchdog", "ShizukuStateMachine")

private fun Diag.Entry.toRow(id: Long) =
    Logcat.Line(at = at, level = level, pid = 0, tag = tag, message = message, id = id)

private fun sizeText(bytes: Long): String = when {
    bytes >= 1024 * 1024 -> "%.1f MB".format(bytes / 1024.0 / 1024.0)
    bytes >= 1024 -> "${bytes / 1024} kB"
    else -> "$bytes B"
}



/** The One UI header and tab control, built once in [LogScreen] and drawn by the tab on screen. */
private class OneUiLogChrome(
    val header: @Composable (actions: @Composable RowScope.() -> Unit) -> Unit,
    val tabs: @Composable () -> Unit,
)

/**
 * This app's log as the One UI prototype draws it: search, All / Error / Crashes, the count line,
 * then the lines as raw rows in one card. Tag filter and Share sit in the header; Pull newest,
 * Save and Clear in the bar at the bottom.
 */
@Composable
private fun OneUiAppLog(
    chrome: OneUiLogChrome,
    bottomPadding: Dp,
    entries: List<Diag.Entry>,
    shown: List<Diag.Entry>,
    tags: List<String>,
    query: String,
    onQuery: (String) -> Unit,
    filter: LogFilter,
    onFilter: (LogFilter) -> Unit,
    tag: String?,
    onTag: (String?) -> Unit,
    pulling: Boolean,
    onPull: () -> Unit,
    onSave: () -> Unit,
    onShare: () -> Unit,
    onClear: () -> Unit,
) {
    var tagSheet by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()
    val cs = MaterialTheme.colorScheme
    Column(Modifier.fillMaxSize()) {
        chrome.header {
            ProtoToolButton(ProtoIcons.filter, stringResource(R.string.proto_log_filter_title), { tagSheet = true }, active = tag != null)
            ProtoToolButton(ProtoIcons.open, stringResource(R.string.log_session_share), onShare)
        }
        Box(Modifier.fillMaxSize()) {
            val rows = remember(shown) { shown.mapIndexed { index, entry -> entry.toRow(index.toLong()) } }
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = bottomPadding + protoFloatActionsInset(3))
            ) {
                item("tabs") { Box(Modifier.padding(bottom = ProtoSpace.gap())) { chrome.tabs() } }
                item("search") {
                    ProtoBlock { ProtoSearch(query, onQuery, stringResource(R.string.log_search_hint)) }
                }
                item("filter") {
                    ProtoBlock(bottom = 11.dp) {
                        ProtoSeg(
                            options = listOf(
                                LogFilter.ALL to stringResource(R.string.log_filter_all),
                                LogFilter.PROBLEMS to stringResource(R.string.log_filter_problems),
                                LogFilter.CRASHES to stringResource(R.string.log_filter_crashes)
                            ),
                            selected = filter,
                            onSelect = onFilter
                        )
                        Spacer(Modifier.height(8.dp))
                        ProtoCountLine(
                            text = tag ?: stringResource(R.string.log_count, entries.size),
                            action = null,
                            onAction = {}
                        )
                    }
                }
                if (rows.isEmpty()) item("empty") {
                    ProtoGroup(rows = listOf {
                        ProtoEmpty(
                            stringResource(
                                if (query.isNotBlank() || tag != null) R.string.apps_no_match else R.string.log_empty
                            )
                        )
                    })
                }
                itemsIndexed(rows, key = { _, line -> line.id }) { i, line ->
                    val first = i == 0
                    val last = i == rows.lastIndex
                    val sep = cs.outlineVariant
                    Box(
                        Modifier
                            .padding(horizontal = ProtoSpace.side())
                            .fillMaxWidth()
                            .clip(
                                RoundedCornerShape(
                                    topStart = if (first) 26.dp else 0.dp, topEnd = if (first) 26.dp else 0.dp,
                                    bottomStart = if (last) 26.dp else 0.dp, bottomEnd = if (last) 26.dp else 0.dp
                                )
                            )
                            .background(cs.surfaceContainer)
                            .padding(start = 22.dp, end = 22.dp, top = if (first) 6.dp else 0.dp, bottom = if (last) 6.dp else 0.dp)
                            .drawBehind {
                                if (!last) drawRect(sep, topLeft = Offset(0f, size.height - 1.dp.toPx()), size = size.copy(height = 1.dp.toPx()))
                            }
                            .padding(vertical = 8.dp)
                    ) {
                        OneUiLogRow(line, query)
                    }
                }
            }
            ProtoFloatActions(
                actions = listOf(
                    ProtoAction(stringResource(R.string.proto_log_pull), ProtoIcons.download, enabled = !pulling, onClick = onPull),
                    ProtoAction(stringResource(R.string.log_save), null, onClick = onSave),
                    ProtoAction(stringResource(R.string.log_clear), null, ProtoBtnKind.DANGER, onClick = onClear),
                ),
                bottomPadding = bottomPadding + 8.dp
            )
            ScrollToTopButton(
                listState = listState,
                bottomPadding = bottomPadding + protoFloatActionsInset(3),
                modifier = Modifier.align(Alignment.BottomEnd)
            )
        }
    }

    if (tagSheet) {
        ProtoMenuSheet(
            title = stringResource(R.string.proto_log_filter_title),
            plain = stringResource(R.string.proto_log_filter_plain),
            doneLabel = stringResource(R.string.proto_done),
            onDismiss = { tagSheet = false }
        ) {
            ProtoMenuSection {
                ProtoChips {
                    tags.forEach { name ->
                        ProtoChip(name, tag == name, { onTag(if (tag == name) null else name) })
                    }
                }
            }
        }
    }
}

/** `.ll` / `.lt`: time, level, tag and message on one wrapping monospace line. */
@Composable
private fun OneUiLogRow(line: Logcat.Line, query: String) {
    val cs = MaterialTheme.colorScheme
    val levelTone = when (line.level) {
        'E', 'F' -> cs.error
        'W' -> protoWarn()
        else -> cs.onSurface
    }
    Text(
        text = buildAnnotatedString {
            append(Diag.stamp(line.at))
            append(' ')
            withStyle(SpanStyle(color = levelTone, fontWeight = FontWeight.Bold)) { append(line.level) }
            append(' ')
            append(line.tag)
            append(' ')
            if (query.isBlank()) append(line.message) else appendMarked(line.message, query)
        },
        fontFamily = FontFamily.Monospace,
        fontSize = 11.5.sp,
        // `.lt` is an inline <code>: its lines take the row's body line box (16px x 1.4).
        lineHeight = 22.4.sp,
        color = cs.onSurfaceVariant
    )
}

/** One raw log row inside the One UI card (`.log`): rounded at the ends, a hairline between rows. */
@Composable
private fun OneUiLogCardRow(line: Logcat.Line, query: String, first: Boolean, last: Boolean) {
    val cs = MaterialTheme.colorScheme
    val sep = cs.outlineVariant
    Box(
        Modifier
            .padding(horizontal = ProtoSpace.side())
            .fillMaxWidth()
            .clip(
                RoundedCornerShape(
                    topStart = if (first) 26.dp else 0.dp, topEnd = if (first) 26.dp else 0.dp,
                    bottomStart = if (last) 26.dp else 0.dp, bottomEnd = if (last) 26.dp else 0.dp
                )
            )
            .background(cs.surfaceContainer)
            .padding(start = 22.dp, end = 22.dp, top = if (first) 6.dp else 0.dp, bottom = if (last) 6.dp else 0.dp)
            .drawBehind {
                if (!last) drawRect(sep, topLeft = Offset(0f, size.height - 1.dp.toPx()), size = size.copy(height = 1.dp.toPx()))
            }
            .padding(vertical = 8.dp)
    ) {
        OneUiLogRow(line, query)
    }
}

/**
 * Record as the One UI prototype draws it: why it needs Shizuku, "What to record" (Entire device
 * or one app), the status line, then Start / Stop and Latest crash in the bar at the bottom. While
 * there are lines, the search, All / Error / Crashes and the lines follow.
 */
@Composable
private fun OneUiCaptureTab(chrome: OneUiLogChrome, bottomPadding: Dp) {
    val context = LocalContext.current
    val state by Logcat.state.collectAsStateWithLifecycle()
    val listState = rememberLazyListState()
    val jump = rememberCoroutineScope()

    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf(LogFilter.ALL) }
    var chosen by remember { mutableStateOf<Logcat.Scope.App?>(null) }
    var picking by remember { mutableStateOf(false) }
    var shizukuUp by remember { mutableStateOf(ShizukuStateMachine.isRunning()) }
    DisposableEffect(Unit) {
        val listener: (ShizukuStateMachine.State) -> Unit = { shizukuUp = it == ShizukuStateMachine.State.RUNNING }
        ShizukuStateMachine.addListener(listener)
        onDispose { ShizukuStateMachine.removeListener(listener) }
    }
    // The stop note is inserted above the tabs; snap back so it does not open hidden under the header.
    LaunchedEffect(shizukuUp) {
        if (listState.firstVisibleItemIndex <= 1) listState.scrollToItem(0)
    }

    val shown = remember(state.lines, query, filter) { filterLines(state.lines, query, filter) }
    val lastCrash = remember(shown.lastOrNull()) { shown.indexOfLast { it.crash } }
    val showLines = state.running || state.lines.isNotEmpty()
    // (stop note,) tabs, note, what to record, status; then search and filter when there are lines.
    val headItems = (if (showLines) 6 else 4) + (if (shizukuUp) 0 else 1)

    // Follow the tail only once somebody has scrolled down into the lines: the page opens (and a
    // recording starts) at the top, with the tabs and What to record in view, like the prototype.
    LaunchedEffect(shown.size, listState.isScrollInProgress) {
        if (listState.isScrollInProgress || shown.isEmpty()) return@LaunchedEffect
        if (listState.firstVisibleItemIndex < headItems) return@LaunchedEffect
        val last = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
        if (last >= headItems + shown.size - 3) listState.animateScrollToItem(headItems + shown.lastIndex)
    }
    // Elapsed time of the running recording, ticking once a second ("00:42").
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    if (state.running) LaunchedEffect(state.startedAt) {
        while (true) { now = System.currentTimeMillis(); kotlinx.coroutines.delay(1000) }
    }
    val elapsed = ((now - state.startedAt).coerceAtLeast(0) / 1000).let { "%02d:%02d".format(it / 60, it % 60) }

    state.stoppedBy?.let { reason ->
        LaunchedEffect(reason) {
            AppToast.makeText(
                context,
                context.getString(
                    when (reason) {
                        Logcat.StopReason.SIZE -> R.string.log_capture_stopped_size
                        Logcat.StopReason.TIME -> R.string.log_capture_stopped_time
                        Logcat.StopReason.ENDED -> R.string.log_capture_stopped_ended
                    }
                ),
                Toast.LENGTH_LONG
            ).show()
            Logcat.clearStopReason()
        }
    }

    Column(Modifier.fillMaxSize()) {
        chrome.header {}
        Box(Modifier.fillMaxSize()) {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = bottomPadding + protoFloatActionsInset(2))
            ) {
                if (!shizukuUp) item("stopped") {
                    ProtoBlock {
                        ProtoStopNote(
                            title = stringResource(R.string.proto_stopped_title),
                            text = stringResource(R.string.proto_stopped_text),
                            startLabel = stringResource(R.string.action_start),
                            onStart = { ShizukuReceiverStarter.start(context, userInitiated = true, reason = "log-record") }
                        )
                    }
                }
                item("tabs") { Box(Modifier.padding(bottom = ProtoSpace.gap())) { chrome.tabs() } }
                item("note") {
                    ProtoBlock { ProtoNote(stringResource(R.string.proto_log_rec_note)) }
                }
                item("what") {
                    val app = chosen
                    ProtoGroup(
                        title = stringResource(R.string.proto_log_rec_what),
                        rows = listOf(
                            {
                                ProtoRow(
                                    label = stringResource(R.string.log_capture_device),
                                    plain = stringResource(R.string.proto_log_rec_device_plain),
                                    lead = { ProtoRowIcon(ProtoIcons.phone, "phone") },
                                    onClick = if (state.running) null else ({ if (app == null) picking = true else chosen = null }),
                                ) {
                                    ExpressiveSwitch(
                                        checked = app == null,
                                        enabled = !state.running,
                                        onCheckedChange = { on -> if (on) chosen = null else picking = true }
                                    )
                                }
                            },
                            {
                                ProtoRow(
                                    label = stringResource(R.string.log_capture_choose),
                                    plain = app?.label ?: stringResource(R.string.proto_log_rec_none),
                                    lead = { ProtoRowIcon(ProtoIcons.apps, "apps") },
                                    onClick = if (state.running) null else ({ picking = true }),
                                ) {
                                    ProtoValue(stringResource(if (app == null) R.string.proto_log_rec_choose else R.string.proto_log_rec_change))
                                }
                            },
                        )
                    )
                }
                item("status") {
                    ProtoBlock {
                        ProtoNote(
                            if (state.running) {
                                stringResource(R.string.proto_log_rec_running, state.scopeLabel, state.lines.size, elapsed)
                            } else {
                                stringResource(R.string.log_capture_idle)
                            }
                        )
                    }
                }
                if (showLines) {
                    item("search") {
                        ProtoBlock { ProtoSearch(query, { query = it }, stringResource(R.string.proto_log_rec_search)) }
                    }
                    item("filter") {
                        ProtoBlock(bottom = 11.dp) {
                            ProtoSeg(
                                options = listOf(
                                    LogFilter.ALL to stringResource(R.string.log_filter_all),
                                    LogFilter.PROBLEMS to stringResource(R.string.log_filter_problems),
                                    LogFilter.CRASHES to stringResource(R.string.log_filter_crashes)
                                ),
                                selected = filter,
                                onSelect = { filter = it }
                            )
                            Spacer(Modifier.height(8.dp))
                            ProtoCountLine(
                                text = stringResource(
                                    if (state.running) R.string.proto_log_rec_counts_live else R.string.proto_log_rec_counts,
                                    state.lines.size,
                                    state.lines.count { it.level == 'W' || it.level == 'E' },
                                    state.lines.count { it.crash }
                                ),
                                action = null,
                                onAction = {}
                            )
                        }
                    }
                    if (shown.isEmpty()) item("empty") {
                        ProtoGroup(rows = listOf {
                            ProtoEmpty(
                                stringResource(
                                    if (query.isNotBlank() || filter != LogFilter.ALL) R.string.apps_no_match
                                    else R.string.log_capture_waiting
                                )
                            )
                        })
                    }
                    itemsIndexed(shown) { i, line ->
                        OneUiLogCardRow(line, query, first = i == 0, last = i == shown.lastIndex)
                    }
                }
            }
            ProtoFloatActions(
                actions = listOf(
                    if (state.running) {
                        ProtoAction(stringResource(R.string.log_capture_stop), ProtoIcons.stop, ProtoBtnKind.DANGER, filled = true) { Logcat.stop() }
                    } else {
                        ProtoAction(
                            stringResource(R.string.log_capture_start), ProtoIcons.play, ProtoBtnKind.PRIMARY,
                            enabled = shizukuUp
                        ) {
                            if (!Logcat.start(context, chosen ?: Logcat.Scope.Device)) {
                                AppToast.makeText(context, context.getString(R.string.log_capture_needs_shizuku), Toast.LENGTH_LONG).show()
                            }
                        }
                    },
                    // Always offered while something can be recorded, as in the prototype; with no
                    // crash yet it says so rather than sitting greyed out without a reason.
                    ProtoAction(stringResource(R.string.log_capture_jump), ProtoIcons.warn, enabled = shizukuUp || state.lines.isNotEmpty()) {
                        if (lastCrash >= 0) jump.launch { listState.animateScrollToItem(headItems + lastCrash) }
                        else AppToast.makeText(context, context.getString(R.string.proto_log_rec_no_crash), Toast.LENGTH_SHORT).show()
                    },
                ),
                bottomPadding = bottomPadding + 8.dp
            )
            ScrollToTopButton(
                listState = listState,
                bottomPadding = bottomPadding + protoFloatActionsInset(2),
                modifier = Modifier.align(Alignment.BottomEnd)
            )
        }
    }

    if (picking) {
        AppPickerDialog(
            onDismiss = { picking = false },
            onPick = { picked ->
                chosen = picked
                picking = false
            }
        )
    }
}

/** "Entire device" or the app's name, then when the recording started: `RailOne · 6 Dec 22:41`. */
@Composable
private fun sessionTitle(session: Logcat.Session): String {
    val context = LocalContext.current
    val who = if (session.packageName.isEmpty()) {
        stringResource(R.string.log_capture_device)
    } else {
        remember(session.packageName) {
            runCatching {
                val pm = context.packageManager
                pm.getApplicationInfo(session.packageName, 0).loadLabel(pm).toString()
            }.getOrDefault(session.packageName)
        }
    }
    val at = remember(session.startedAt) {
        java.text.SimpleDateFormat("d MMM HH:mm", java.util.Locale.getDefault()).format(java.util.Date(session.startedAt))
    }
    return "$who · $at"
}

/**
 * Saved as the One UI prototype draws it: one "Saved recordings" group, a row per recording with
 * Share and Delete as text buttons (Delete asks first, and is not offered while it is still being
 * recorded). Tapping a row opens it in a sub-page with its own search.
 */
@Composable
private fun OneUiSavedTab(chrome: OneUiLogChrome, bottomPadding: Dp) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var sessions by remember { mutableStateOf<List<Logcat.Session>>(emptyList()) }
    var viewing by remember { mutableStateOf<Logcat.Session?>(null) }
    var deleting by remember { mutableStateOf<Logcat.Session?>(null) }
    var version by remember { mutableIntStateOf(0) }

    LaunchedEffect(version) {
        sessions = withContext(Dispatchers.IO) { Logcat.sessions(context) }
        if (moe.shizuku.manager.ui.DebugNav.sub == "logview") viewing = sessions.firstOrNull()
    }

    val open = viewing
    if (open != null) {
        androidx.activity.compose.BackHandler { viewing = null }
        OneUiSavedViewer(open, bottomPadding, onBack = { viewing = null })
        return
    }

    val listState = rememberLazyListState()
    Column(Modifier.fillMaxSize()) {
        chrome.header {}
        Box(Modifier.fillMaxSize()) {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = bottomPadding)
            ) {
                item("tabs") { Box(Modifier.padding(bottom = ProtoSpace.gap())) { chrome.tabs() } }
                item("saved") {
                    ProtoGroup(
                        title = stringResource(R.string.proto_log_saved_title),
                        plain = stringResource(R.string.proto_log_saved_plain),
                        rows = if (sessions.isEmpty()) {
                            listOf { ProtoEmpty(stringResource(R.string.log_saved_empty)) }
                        } else sessions.map { session ->
                            {
                                val running = Logcat.isRunning() && Logcat.state.value.file == session.file
                                ProtoRow(
                                    label = sessionTitle(session),
                                    plain = if (running) stringResource(R.string.proto_log_saved_still) else pluralStringResource(R.plurals.proto_log_saved_lines, session.lines, "%,d".format(session.lines)) + " · " + sizeText(session.bytes),
                                    badge = if (running) stringResource(R.string.log_session_running) else null,
                                    lead = { ProtoRowIcon(ProtoIcons.log, "log") },
                                    onClick = { viewing = session },
                                ) {
                                    ProtoButton(
                                        stringResource(R.string.log_session_share), { shareFile(context, session.file) },
                                        kind = ProtoBtnKind.TEXT, small = true
                                    )
                                    if (!running) {
                                        ProtoButton(
                                            stringResource(R.string.log_session_delete), { deleting = session },
                                            kind = ProtoBtnKind.TEXT, small = true, danger = true
                                        )
                                    }
                                }
                            }
                        }
                    )
                }
            }
            ScrollToTopButton(
                listState = listState,
                bottomPadding = bottomPadding,
                modifier = Modifier.align(Alignment.BottomEnd)
            )
        }
    }

    deleting?.let { session ->
        val title = sessionTitle(session)
        AppAlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text(stringResource(R.string.proto_log_delete_title)) },
            text = { Text(stringResource(R.string.proto_log_delete_text, title)) },
            confirmButton = {
                androidx.compose.material3.TextButton(onClick = {
                    deleting = null
                    scope.launch {
                        val done = withContext(Dispatchers.IO) { Logcat.delete(session) }
                        version++
                        AppToast.makeText(
                            context,
                            context.getString(if (done) R.string.log_session_deleted else R.string.log_session_busy, session.name),
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }) { Text(stringResource(R.string.log_session_delete), color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                androidx.compose.material3.TextButton(onClick = { deleting = null }) { Text(stringResource(android.R.string.cancel)) }
            }
        )
    }
}

/** The prototype's `logview` sub-page: the recording's name, Share, a search and its lines. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun OneUiSavedViewer(session: Logcat.Session, bottomPadding: Dp, onBack: () -> Unit) {
    val context = LocalContext.current
    var query by remember { mutableStateOf("") }
    val all = remember(session) { Logcat.read(session) }
    val shown = remember(all, query) { filterLines(all, query, LogFilter.ALL) }
    val listState = rememberLazyListState()
    Column(Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text(sessionTitle(session)) },
            windowInsets = watchTopAppBarInsets(),
            navigationIcon = {
                IconButton(onClick = onBack) { Icon(ProtoIcons.back, contentDescription = null) }
            },
            actions = {
                ProtoToolButton(ProtoIcons.open, stringResource(R.string.log_session_share), { shareFile(context, session.file) })
            }
        )
        Box(Modifier.fillMaxSize()) {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = bottomPadding)
            ) {
                item("search") {
                    ProtoBlock { ProtoSearch(query, { query = it }, stringResource(R.string.proto_log_view_search)) }
                }
                item("count") {
                    ProtoBlock(bottom = 11.dp) {
                        ProtoCountLine(text = stringResource(R.string.proto_log_view_count, session.name, all.size), action = null, onAction = {})
                    }
                }
                if (shown.isEmpty()) item("empty") {
                    ProtoGroup(rows = listOf {
                        ProtoEmpty(stringResource(if (query.isNotBlank()) R.string.apps_no_match else R.string.log_capture_empty))
                    })
                }
                itemsIndexed(shown) { i, line ->
                    OneUiLogCardRow(line, query, first = i == 0, last = i == shown.lastIndex)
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
