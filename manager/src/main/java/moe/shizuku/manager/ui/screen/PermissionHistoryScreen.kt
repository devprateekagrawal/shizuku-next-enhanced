package moe.shizuku.manager.ui.screen

import android.content.Context
import android.os.Process
import android.text.format.DateUtils
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import moe.shizuku.manager.ui.component.ScrollToTopButton
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import moe.shizuku.manager.R
import moe.shizuku.manager.authorization.AuthorizationManager
import moe.shizuku.manager.authorization.PermissionAction
import moe.shizuku.manager.authorization.PermissionEvent
import moe.shizuku.manager.authorization.PermissionHistoryLog
import moe.shizuku.manager.ui.component.AppIcon
import moe.shizuku.manager.ui.component.ProtoAvatar
import moe.shizuku.manager.ui.component.ProtoBlock
import moe.shizuku.manager.ui.component.ProtoBtnKind
import moe.shizuku.manager.ui.component.ProtoButton
import moe.shizuku.manager.ui.component.ProtoCountLine
import moe.shizuku.manager.ui.component.ProtoEmpty
import moe.shizuku.manager.ui.component.ProtoGroup
import moe.shizuku.manager.ui.component.ProtoGroupFoot
import moe.shizuku.manager.ui.component.ProtoIcons
import moe.shizuku.manager.ui.component.ProtoMenuRows
import moe.shizuku.manager.ui.component.ProtoMenuSection
import moe.shizuku.manager.ui.component.ProtoMenuSheet
import moe.shizuku.manager.ui.component.ProtoNote
import moe.shizuku.manager.ui.component.ProtoRow
import moe.shizuku.manager.ui.component.ProtoSearch
import moe.shizuku.manager.ui.component.ProtoSeg
import moe.shizuku.manager.ui.component.ProtoToolButton
import moe.shizuku.manager.ui.component.ProtoValue
import moe.shizuku.manager.ui.component.TopAppBar
import moe.shizuku.manager.ui.component.protoAvatarSize
import moe.shizuku.manager.ui.component.protoMenuSep
import moe.shizuku.manager.ui.theme.LocalDesignColors
import moe.shizuku.manager.utils.ShizukuStateMachine

/** The Permission history filter: Allowed covers Allowed once. */
private enum class PhFilter(val actions: Set<PermissionAction>) {
    ALL(PermissionAction.entries.toSet()),
    ALLOWED(setOf(PermissionAction.GRANTED, PermissionAction.GRANTED_ONCE)),
    DENIED(setOf(PermissionAction.DENIED)),
    REVOKED(setOf(PermissionAction.REVOKED)),
}

private enum class PhDay { TODAY, YESTERDAY, EARLIER }

/** One event with what the screen shows for it: the app's label (null once uninstalled) and its day. */
private data class PhLine(val event: PermissionEvent, val label: String?, val day: PhDay) {
    val name: String get() = label ?: event.packageName
    val user: Int get() = event.uid / 100000
}

internal fun PermissionAction.labelRes(): Int = when (this) {
    PermissionAction.GRANTED -> R.string.permission_history_granted
    PermissionAction.GRANTED_ONCE -> R.string.permission_history_granted_once
    PermissionAction.DENIED -> R.string.permission_history_denied
    PermissionAction.REVOKED -> R.string.permission_history_revoked
}

internal val PermissionAction.isBad: Boolean get() = this == PermissionAction.DENIED || this == PermissionAction.REVOKED

private fun dayOf(time: Long, now: Long): PhDay {
    val start = Calendar.getInstance().apply {
        timeInMillis = now; set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
    }.timeInMillis
    return when {
        time >= start -> PhDay.TODAY
        time >= start - DateUtils.DAY_IN_MILLIS -> PhDay.YESTERDAY
        else -> PhDay.EARLIER
    }
}

/** "2 min ago" today, "21:14" yesterday, "12 Dec, 22:05" before that. */
/** The prototype's short times: "Just now", "2 min ago", "3 hours ago", then "21:14" and "12 Dec, 22:05". */
@Composable
internal fun permissionHistoryWhen(time: Long, now: Long = System.currentTimeMillis()): String = when (dayOf(time, now)) {
    PhDay.TODAY -> {
        val min = ((now - time).coerceAtLeast(0) / DateUtils.MINUTE_IN_MILLIS).toInt()
        when {
            min < 1 -> stringResource(R.string.permission_history_just_now)
            min < 60 -> pluralStringResource(R.plurals.permission_history_min_ago, min, min)
            else -> pluralStringResource(R.plurals.permission_history_hours_ago, min / 60, min / 60)
        }
    }
    PhDay.YESTERDAY -> SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(time))
    PhDay.EARLIER -> SimpleDateFormat("d MMM, HH:mm", Locale.getDefault()).format(Date(time))
}

/** The label of an installed app, or null when the package is gone. */
internal fun historyAppLabel(context: Context, packageName: String): String? = runCatching {
    val pm = context.packageManager
    pm.getApplicationInfo(packageName, 0).loadLabel(pm).toString()
}.getOrNull()

/**
 * Permission history (upstream Shizuku-Next 4a170aab, ab976fa3, d9c917b1), drawn in our four
 * designs from the prototype `phist`: the privacy note, a search and an All / Allowed / Denied /
 * Revoked filter, the events grouped by day, and a sheet per app. It reads the app's own file,
 * so it works while Shizuku is stopped.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PermissionHistoryScreen(bottomPadding: Dp, onBack: () -> Unit, onOpenApps: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val colors = LocalDesignColors.current

    var version by remember { mutableIntStateOf(0) }
    var loaded by remember { mutableStateOf(false) }
    var lines by remember { mutableStateOf(emptyList<PhLine>()) }
    var filter by remember { mutableStateOf(PhFilter.ALL) }
    var query by remember { mutableStateOf("") }
    var sheetFor by remember { mutableStateOf<PhLine?>(null) }
    var confirmClear by remember { mutableStateOf(false) }

    // Upstream reloads on every resume, so a grant made in a request dialog meanwhile shows up.
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { version++ }
    LaunchedEffect(version) {
        val events = PermissionHistoryLog.read()
        val now = System.currentTimeMillis()
        lines = withContext(Dispatchers.IO) {
            val labels = HashMap<String, String?>()
            events.map { e -> PhLine(e, labels.getOrPut(e.packageName) { historyAppLabel(context, e.packageName) }, dayOf(e.timeMillis, now)) }
        }
        loaded = true
    }

    val q = query.trim()
    val shown = remember(lines, filter, q) {
        lines.filter { it.event.action in filter.actions && (q.isEmpty() || it.name.contains(q, true) || it.event.packageName.contains(q, true)) }
    }

    Column(Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text(stringResource(R.string.tab_permission_history)) },
            windowInsets = watchTopAppBarInsets(),
            navigationIcon = { IconButton(onClick = onBack) { Icon(ProtoIcons.back, contentDescription = null) } },
            actions = {
                if (loaded && lines.isNotEmpty()) {
                    ProtoToolButton(ProtoIcons.trash, stringResource(R.string.permission_history_clear), { confirmClear = true })
                }
            }
        )
        val listState = rememberLazyListState()
        Box(Modifier.fillMaxWidth().weight(1f)) {
        LazyColumn(Modifier.fillMaxSize(), state = listState, contentPadding = PaddingValues(top = 4.dp, bottom = bottomPadding + 16.dp)) {
            if (!loaded) {
                item("loading") {
                    Column(
                        Modifier.fillMaxWidth().padding(top = 120.dp, bottom = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator(Modifier.size(28.dp), strokeWidth = 3.dp)
                        Text(stringResource(R.string.permission_history_loading), fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                return@LazyColumn
            }
            if (lines.isEmpty()) {
                item("empty") { PhEmptyState() }
                item("note") { ProtoBlock { PhNote() } }
                return@LazyColumn
            }
            item("note") { ProtoBlock { PhNote() } }
            item("search") {
                ProtoBlock { ProtoSearch(query, { query = it }, stringResource(R.string.permission_history_search)) }
            }
            item("filter") {
                ProtoBlock(bottom = 11.dp) {
                    ProtoSeg(
                        options = listOf(
                            PhFilter.ALL to stringResource(R.string.permission_history_filter_all),
                            PhFilter.ALLOWED to stringResource(R.string.permission_history_granted),
                            PhFilter.DENIED to stringResource(R.string.permission_history_denied),
                            PhFilter.REVOKED to stringResource(R.string.permission_history_revoked),
                        ),
                        selected = filter,
                        onSelect = { filter = it }
                    )
                    Spacer(Modifier.height(8.dp))
                    ProtoCountLine(
                        text = if (filter == PhFilter.ALL && q.isEmpty()) stringResource(R.string.permission_history_count, lines.size)
                        else stringResource(R.string.permission_history_count_of, shown.size, lines.size),
                        action = null, onAction = {}
                    )
                }
            }
            if (shown.isEmpty()) {
                item("nomatch") {
                    val kind = if (filter == PhFilter.ALL) "" else when (filter) {
                        PhFilter.ALLOWED -> stringResource(R.string.permission_history_granted)
                        PhFilter.DENIED -> stringResource(R.string.permission_history_denied)
                        else -> stringResource(R.string.permission_history_revoked)
                    }.lowercase(Locale.getDefault()) + " "
                    val forQ = if (q.isEmpty()) "" else stringResource(R.string.permission_history_none_match_for, q)
                    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        ProtoEmpty(stringResource(R.string.permission_history_none_match, kind, forQ))
                        ProtoButton(
                            stringResource(R.string.permission_history_show_all), { filter = PhFilter.ALL; query = "" },
                            kind = ProtoBtnKind.TEXT, small = true
                        )
                    }
                }
            } else {
                PhDay.entries.forEach { day ->
                    val dayLines = shown.filter { it.day == day }
                    if (dayLines.isNotEmpty()) item("day-$day") {
                        ProtoGroup(
                            title = stringResource(
                                when (day) {
                                    PhDay.TODAY -> R.string.permission_history_today
                                    PhDay.YESTERDAY -> R.string.permission_history_yesterday
                                    PhDay.EARLIER -> R.string.permission_history_earlier
                                }
                            ),
                            rows = dayLines.map { line -> { PhEventRow(line) { sheetFor = line } } }
                        )
                    }
                }
            }
            item("foot") { ProtoGroupFoot(stringResource(R.string.permission_history_foot)) }
        }
        ScrollToTopButton(listState, bottomPadding, Modifier.align(Alignment.BottomEnd))
        }
    }

    sheetFor?.let { line ->
        val forApp = lines.filter { it.event.packageName == line.event.packageName && it.user == line.user }
        // The live grant, read as the switch on the Apps tab reads it; null while Shizuku is stopped.
        val access by produceState<Boolean?>(null, line) {
            value = withContext(Dispatchers.IO) {
                if (line.label == null || !ShizukuStateMachine.isRunning()) null
                else runCatching { AuthorizationManager.granted(line.event.packageName, line.event.uid) }.getOrNull()
            }
        }
        ProtoMenuSheet(
            title = line.name,
            plain = stringResource(R.string.permission_history_app_sub, line.event.packageName, line.user),
            doneLabel = stringResource(R.string.permission_history_close),
            onDismiss = { sheetFor = null }
        ) {
            ProtoMenuSection {
                ProtoMenuRows {
                    ProtoRow(
                        label = stringResource(R.string.permission_history_access_now),
                        plain = stringResource(
                            when {
                                line.label == null -> R.string.permission_history_access_gone
                                access == true -> R.string.permission_history_access_allowed
                                access == false -> R.string.permission_history_access_denied
                                else -> R.string.permission_history_access_unknown
                            }
                        ),
                        padding = PaddingValues(vertical = 9.dp)
                    ) {
                        ProtoValue(
                            when (access) {
                                true -> stringResource(R.string.permission_history_granted)
                                false -> stringResource(R.string.permission_history_denied)
                                null -> "—"
                            }
                        )
                    }
                }
            }
            ProtoMenuSection(title = pluralStringResource(R.plurals.permission_history_decisions, forApp.size, forApp.size)) {
                ProtoMenuRows {
                    forApp.forEachIndexed { i, e ->
                        val whenText = permissionHistoryWhen(e.event.timeMillis)
                        ProtoRow(
                            label = stringResource(e.event.action.labelRes()),
                            plain = when (e.day) {
                                PhDay.TODAY -> stringResource(R.string.permission_history_today) + ", " + whenText
                                PhDay.YESTERDAY -> stringResource(R.string.permission_history_yesterday) + ", " + whenText
                                PhDay.EARLIER -> whenText
                            },
                            modifier = Modifier.protoMenuSep(i > 0), padding = PaddingValues(vertical = 9.dp)
                        ) {
                            Box(Modifier.size(10.dp).clip(CircleShape).background(if (e.event.action.isBad) colors.bad else colors.good))
                        }
                    }
                }
            }
            ProtoMenuSection {
                // Stacked full width in all four designs (`.phapp .btn{width:100%}`).
                Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (line.label != null) ProtoButton(
                        stringResource(R.string.permission_history_open_in_apps), { sheetFor = null; onOpenApps() },
                        Modifier.fillMaxWidth(), kind = ProtoBtnKind.TONAL, icon = ProtoIcons.apps
                    )
                    ProtoButton(
                        stringResource(R.string.permission_history_only_this_app), { sheetFor = null; filter = PhFilter.ALL; query = line.name },
                        Modifier.fillMaxWidth(), kind = ProtoBtnKind.TONAL, icon = ProtoIcons.filter
                    )
                }
            }
        }
    }

    if (confirmClear) PdDialog(
        title = stringResource(R.string.permission_history_clear_title),
        confirmLabel = stringResource(R.string.permission_history_clear_action),
        onConfirm = {
            confirmClear = false
            scope.launch {
                // Wait for the deletion itself (it runs on the history's own scope, so leaving
                // the screen does not cancel it), then show the empty page.
                PermissionHistoryLog.clear().join()
                filter = PhFilter.ALL; query = ""
                version++
                Toast.makeText(context, context.getString(R.string.permission_history_cleared), Toast.LENGTH_SHORT).show()
            }
        },
        dismissLabel = stringResource(android.R.string.cancel),
        onDismiss = { confirmClear = false },
        confirmDanger = true,
    ) {
        PdDialogText(stringResource(R.string.permission_history_clear_message))
    }
}

@Composable
private fun PhNote() {
    ProtoNote(stringResource(R.string.permission_history_note), icon = ProtoIcons.lock)
}

@Composable
private fun PhEmptyState() {
    val cs = MaterialTheme.colorScheme
    Column(
        Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, top = 56.dp, bottom = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(Modifier.padding(bottom = 6.dp).size(64.dp).clip(CircleShape).background(LocalDesignColors.current.techBackground), contentAlignment = Alignment.Center) {
            Icon(ProtoIcons.history, null, Modifier.size(30.dp), tint = cs.onSurfaceVariant)
        }
        Text(stringResource(R.string.permission_history_empty_title), fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = cs.onSurface)
        Text(
            stringResource(R.string.permission_history_empty), fontSize = 14.sp, color = cs.onSurfaceVariant,
            textAlign = TextAlign.Center, modifier = Modifier.widthIn(max = 280.dp)
        )
    }
}

@Composable
private fun PhEventRow(line: PhLine, onClick: () -> Unit) {
    val colors = LocalDesignColors.current
    val badges = listOfNotNull(
        line.user.takeIf { it != Process.myUid() / 100000 }?.let { stringResource(R.string.permission_history_user, it) },
        if (line.label == null) stringResource(R.string.permission_history_not_installed) else null
    )
    ProtoRow(
        label = line.name,
        // A bare package name ends with "�"; a real app name may take two lines.
        labelMaxLines = if (line.label == null) 1 else 2,
        plain = permissionHistoryWhen(line.event.timeMillis) + " · " + line.event.packageName,
        badge = badges.takeIf { it.isNotEmpty() }?.joinToString(" · "),
        lead = {
            if (line.label == null) ProtoAvatar("?", Color(0xFF8E8E93))
            else ProtoAvatar(line.name, MaterialTheme.colorScheme.primary) { AppIcon(line.event.packageName, size = protoAvatarSize()) }
        },
        onClick = onClick
    ) {
        Text(
            stringResource(line.event.action.labelRes()), fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1,
            color = if (line.event.action.isBad) colors.bad else colors.good
        )
    }
}
