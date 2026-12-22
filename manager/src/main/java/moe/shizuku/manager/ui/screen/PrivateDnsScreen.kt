package moe.shizuku.manager.ui.screen

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.ui.Alignment
import moe.shizuku.manager.ui.component.ScrollToTopButton
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import moe.shizuku.manager.R
import moe.shizuku.manager.ShizukuSettings
import moe.shizuku.manager.manage.Hiding
import moe.shizuku.manager.manage.NextDns
import moe.shizuku.manager.manage.PrivateDns
import moe.shizuku.manager.manage.PrivateDnsBackup
import moe.shizuku.manager.manage.PrivateDnsPresets
import moe.shizuku.manager.receiver.ShizukuReceiverStarter
import moe.shizuku.manager.start.canWriteSecureSettings
import moe.shizuku.manager.ui.component.ProtoAlert
import moe.shizuku.manager.ui.component.ProtoBlock
import moe.shizuku.manager.ui.component.ProtoBtnKind
import moe.shizuku.manager.ui.component.ProtoButton
import moe.shizuku.manager.ui.component.ProtoAction
import moe.shizuku.manager.ui.component.ProtoFloatActions
import moe.shizuku.manager.ui.component.protoFloatActionsInset
import moe.shizuku.manager.ui.component.ProtoEmpty
import moe.shizuku.manager.ui.component.ProtoGroup
import moe.shizuku.manager.ui.component.ProtoGroupFoot
import moe.shizuku.manager.ui.component.ProtoHero
import moe.shizuku.manager.ui.component.ProtoIconButton
import moe.shizuku.manager.ui.component.ProtoIcons
import moe.shizuku.manager.ui.component.ProtoMenuRows
import moe.shizuku.manager.ui.component.ProtoMenuSection
import moe.shizuku.manager.ui.component.ProtoMenuSheet
import moe.shizuku.manager.ui.component.ProtoNote
import moe.shizuku.manager.ui.component.ProtoRow
import moe.shizuku.manager.ui.component.ProtoRowIcon
import moe.shizuku.manager.ui.component.ProtoSearch
import moe.shizuku.manager.ui.component.ProtoStopNote
import moe.shizuku.manager.ui.component.ProtoTone
import moe.shizuku.manager.ui.component.ProtoToolButton
import moe.shizuku.manager.ui.component.TopAppBar
import moe.shizuku.manager.ui.component.protoMenuSep
import moe.shizuku.manager.ui.component.protoStopNoteBottom
import moe.shizuku.manager.ui.theme.Design
import moe.shizuku.manager.ui.theme.LocalDesign
import moe.shizuku.manager.utils.ShizukuStateMachine

/** The add/edit dialog: a plain hostname profile, or a NextDNS one built from its config ID. */
private data class PdEditor(
    val nextDns: Boolean,
    val editing: PrivateDns.Profile? = null,
    val name: String = "",
    val hostname: String = "",
    val configId: String = "",
    val device: String = "",
    val testing: Boolean = false,
    val testResult: Boolean? = null,
    val session: Any = Any(),
) {
    /** The hostname the dialog would save. */
    val target: String
        get() = if (nextDns) {
            if (NextDns.isValidConfigId(configId)) NextDns.hostname(configId, device) else ""
        } else PrivateDns.normalizeHostname(hostname)
}

/**
 * Private DNS (upstream Shizuku-Next 3cd34d08, drawn in our four designs from the prototype
 * `privatedns`): the mode and the saved profiles as radio rows, each profile's actions in a
 * sheet, add/edit and NextDNS dialogs, and import/export under More.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrivateDnsScreen(bottomPadding: Dp, onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val design = LocalDesign.current
    val cs = MaterialTheme.colorScheme

    var version by remember { mutableIntStateOf(0) }
    var firstResume by remember { mutableStateOf(true) }
    var loaded by remember { mutableStateOf(false) }
    var state by remember { mutableStateOf<PrivateDns.State?>(null) }
    var profiles by remember { mutableStateOf(emptyList<PrivateDns.Profile>()) }
    var canWrite by remember { mutableStateOf(false) }
    var holder by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    var menuFor by remember { mutableStateOf<PrivateDns.Profile?>(null) }
    var moreSheet by remember { mutableStateOf(false) }
    var editor by remember { mutableStateOf<PdEditor?>(null) }
    var presetsFor by remember { mutableStateOf<PdEditor?>(null) }
    var deleting by remember { mutableStateOf<PrivateDns.Profile?>(null) }
    var pendingReplace by remember { mutableStateOf<PrivateDnsBackup.Decoded?>(null) }

    var running by remember { mutableStateOf(ShizukuStateMachine.isRunning()) }
    DisposableEffect(Unit) {
        val listener: (ShizukuStateMachine.State) -> Unit = { running = it == ShizukuStateMachine.State.RUNNING; version++ }
        ShizukuStateMachine.addListener(listener)
        onDispose { ShizukuStateMachine.removeListener(listener) }
    }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        if (firstResume) firstResume = false else version++
    }

    LaunchedEffect(version) {
        val read = withContext(Dispatchers.IO) {
            val st = PrivateDns.readState(context)
            val list = PrivateDns.profiles()
            val write = runCatching { context.canWriteSecureSettings() }.getOrDefault(false)
            val held = runCatching { Hiding.privateDnsHolder() }.getOrNull()?.let { appLabel(context, it) }
            listOf(st, list, write, held)
        }
        state = read[0] as PrivateDns.State?
        @Suppress("UNCHECKED_CAST")
        profiles = read[1] as List<PrivateDns.Profile>
        canWrite = read[2] as Boolean
        holder = read[3] as String?
        loaded = true
    }

    fun toast(message: String) = Toast.makeText(context, message, Toast.LENGTH_SHORT).show()

    val canAct = running || canWrite

    fun applyTarget(target: PrivateDns.State, label: String) {
        if (busy) return
        scope.launch {
            busy = true
            val ok = withContext(Dispatchers.IO) { PrivateDns.applyState(context.applicationContext, target) }
            busy = false
            toast(if (ok) context.getString(R.string.private_dns_applied, label) else context.getString(R.string.private_dns_apply_failed))
            version++
        }
    }

    fun testProfile(profile: PrivateDns.Profile) {
        scope.launch {
            val reachable = PrivateDns.isReachable(profile.hostname)
            toast(context.getString(if (reachable) R.string.private_dns_reachable else R.string.private_dns_unreachable, profile.hostname))
        }
    }

    fun openEditor(profile: PrivateDns.Profile?, hostname: String = profile?.hostname.orEmpty()) {
        val nd = profile?.let { NextDns.parse(it.hostname) }
        editor = if (nd != null) PdEditor(true, profile, profile.name, configId = nd.configId, device = nd.device)
        else PdEditor(false, profile, profile?.name.orEmpty(), hostname)
    }

    fun openNextDns() {
        editor = PdEditor(nextDns = true, device = defaultDeviceName(context))
    }

    fun testEditor() {
        val current = editor ?: return
        val host = current.target
        if (host.isEmpty() || PrivateDns.hostnameProblem(host) != PrivateDns.HostnameProblem.NONE) return
        val session = current.session
        editor = current.copy(testing = true, testResult = null)
        scope.launch {
            val reachable = PrivateDns.isReachable(host)
            val latest = editor?.takeIf { it.session === session } ?: return@launch
            editor = latest.copy(testing = false, testResult = if (latest.target == host) reachable else null)
        }
    }

    fun saveEditor(current: PdEditor) {
        val host = current.target
        val name = current.name.trim().ifEmpty {
            if (current.nextDns) context.getString(R.string.nextdns_profile_default, current.device.trim().ifEmpty { current.configId.trim().lowercase(Locale.ROOT) }) else ""
        }
        val old = current.editing
        if (name.isEmpty() || host.isEmpty() || !checkPrivateDnsHost(profiles, host, exceptId = old?.id).ok) return
        if ((old == null || old.isPredefined) && profiles.count { !it.isPredefined } >= PrivateDns.MAX_CUSTOM_PROFILES) {
            toast(context.getString(R.string.private_dns_profiles_full))
            return
        }
        scope.launch {
            busy = true
            // "Save and use": the saved profile becomes the phone's Private DNS at once.
            val outcome = withContext(Dispatchers.IO) {
                val saved = (if (old == null) PrivateDns.addProfile(name, host) else PrivateDns.updateProfile(old.id, name, host))
                    ?: return@withContext null
                saved to PrivateDns.applyState(context.applicationContext, PrivateDns.State(PrivateDns.Mode.HOSTNAME, saved.hostname))
            }
            busy = false
            if (outcome == null) {
                toast(context.getString(R.string.private_dns_action_failed)); return@launch
            }
            val (saved, applied) = outcome
            editor = null
            toast(if (applied) context.getString(R.string.private_dns_saved_used, saved.name) else context.getString(R.string.private_dns_saved, saved.name) + ". " + context.getString(R.string.private_dns_apply_failed))
            version++
        }
    }

    fun deleteProfile(profile: PrivateDns.Profile) {
        deleting = null
        scope.launch {
            val removed = withContext(Dispatchers.IO) { PrivateDns.deleteProfile(profile.id) }
            toast(if (removed) context.getString(R.string.private_dns_deleted, profile.name) else context.getString(R.string.private_dns_action_failed))
            version++
        }
    }

    fun commitImport(decoded: PrivateDnsBackup.Decoded) {
        pendingReplace = null
        scope.launch {
            withContext(Dispatchers.IO) { PrivateDns.replaceProfiles(decoded.profiles) }
            toast(
                if (decoded.skipped > 0) context.getString(R.string.private_dns_imported_skipped, decoded.profiles.size, decoded.skipped)
                else context.getString(R.string.private_dns_imported, decoded.profiles.size)
            )
            version++
        }
    }

    val createFile = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val sorted = PrivateDns.sortedProfiles(profiles)
        scope.launch {
            val message = withContext(Dispatchers.IO) {
                val text = PrivateDnsBackup.encodeExport(sorted, System.currentTimeMillis(), ShizukuSettings.getSecureQuickTiles())
                val written = runCatching {
                    context.contentResolver.openOutputStream(uri)?.use { it.write(text.toByteArray(Charsets.UTF_8)) } != null
                }.getOrDefault(false)
                if (written) context.getString(R.string.private_dns_exported, sorted.size) else context.getString(R.string.private_dns_unwritable)
            }
            toast(message)
        }
    }

    val openFile = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val decoded = withContext(Dispatchers.IO) {
                runCatching { context.contentResolver.openInputStream(uri)?.use { it.readBytes().toString(Charsets.UTF_8) } }
                    .getOrNull()?.let { PrivateDnsBackup.decode(it) }
            }
            when {
                decoded == null -> toast(context.getString(R.string.private_dns_import_unreadable))
                decoded.profiles.isEmpty() -> toast(context.getString(R.string.private_dns_import_empty))
                profiles.isEmpty() -> commitImport(decoded)
                else -> pendingReplace = decoded
            }
        }
    }

    val sorted = remember(profiles) { PrivateDns.sortedProfiles(profiles) }
    val st = state
    val active = remember(st, profiles) { if (st != null) PrivateDns.activeProfile(st, profiles) else null }
    val labelOff = stringResource(R.string.private_dns_off)
    val labelAuto = stringResource(R.string.private_dns_auto)

    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text(stringResource(R.string.tab_private_dns)) },
            windowInsets = watchTopAppBarInsets(),
            navigationIcon = { IconButton(onClick = onBack) { Icon(ProtoIcons.back, contentDescription = null) } },
            actions = {
                if (PrivateDns.isSupported()) {
                    ProtoToolButton(ProtoIcons.refresh, stringResource(R.string.private_dns_refresh), {
                        version++; toast(context.getString(R.string.private_dns_refreshed))
                    })
                    ProtoToolButton(ProtoIcons.more, stringResource(R.string.private_dns_more), { moreSheet = true })
                }
            }
        )
        // One UI and Expressive lift the `actions` block out of the list (`.ou-acts` bar / `.mx-fab`
        // stack, oneui.js and expressive.js); Bento and Apple keep it inline under the profiles.
        val floatActs = design == Design.ONEUI || design == Design.EXPRESSIVE
        val showActs = PrivateDns.isSupported() && loaded
        val listState = rememberLazyListState()
        Box(Modifier.fillMaxWidth().weight(1f)) {
        LazyColumn(modifier = Modifier.fillMaxSize(), state = listState, contentPadding = PaddingValues(top = if (design == Design.APPLE) 8.dp else 4.dp, bottom = bottomPadding + 16.dp + if (floatActs && showActs) protoFloatActionsInset(2) else 0.dp)) {
            if (!PrivateDns.isSupported()) {
                item("old") {
                    ProtoBlock {
                        ProtoNote(
                            stringResource(R.string.private_dns_old_plain, Build.VERSION.RELEASE),
                            title = stringResource(R.string.private_dns_old_title), icon = ProtoIcons.warn
                        )
                    }
                }
                return@LazyColumn
            }
            if (!loaded) return@LazyColumn
            if (!canAct) item("stopped") {
                ProtoBlock(bottom = protoStopNoteBottom()) {
                    ProtoStopNote(
                        title = stringResource(R.string.proto_stopped_title),
                        text = stringResource(R.string.proto_stopped_text),
                        startLabel = stringResource(R.string.action_start),
                        onStart = { ShizukuReceiverStarter.start(context, userInitiated = true, reason = "private-dns") }
                    )
                }
            }
            item("hero") {
                ProtoBlock {
                    when (st?.mode) {
                        PrivateDns.Mode.HOSTNAME -> ProtoHero(
                            icon = ProtoIcons.dns,
                            title = active?.name ?: stringResource(R.string.private_dns_hero_custom),
                            plain = stringResource(R.string.private_dns_hero_on_plain),
                            tone = ProtoTone.OK,
                            extra = { c -> if (st.hostname.isNotEmpty()) PdHostLine(st.hostname, c) }
                        )
                        PrivateDns.Mode.AUTO -> ProtoHero(
                            icon = ProtoIcons.dns, title = stringResource(R.string.private_dns_hero_auto),
                            plain = stringResource(R.string.private_dns_hero_auto_plain), tone = ProtoTone.OFF
                        )
                        else -> ProtoHero(
                            icon = ProtoIcons.dns, title = stringResource(R.string.private_dns_hero_off),
                            plain = stringResource(R.string.private_dns_hero_off_plain), tone = ProtoTone.OFF
                        )
                    }
                }
            }
            holder?.let { app ->
                item("hiding") {
                    ProtoBlock {
                        ProtoNote(
                            stringResource(R.string.private_dns_hiding_plain, app),
                            title = stringResource(R.string.private_dns_hiding_title, app), icon = ProtoIcons.shield
                        )
                    }
                }
            }
            if (st?.mode == PrivateDns.Mode.HOSTNAME && active == null && st.hostname.isNotEmpty()) item("unsaved") {
                ProtoBlock {
                    ProtoNote(
                        stringResource(R.string.private_dns_unsaved_plain, st.hostname),
                        title = stringResource(R.string.private_dns_unsaved_title), icon = ProtoIcons.warn,
                        actions = {
                            ProtoButton(
                                stringResource(R.string.private_dns_save_current), { openEditor(null, st.hostname) },
                                kind = ProtoBtnKind.TONAL, icon = ProtoIcons.plus, small = true
                            )
                        }
                    )
                }
            }
            item("mode") {
                ProtoGroup(
                    title = stringResource(R.string.private_dns_mode_title),
                    rows = listOf(
                        {
                            ProtoRow(
                                label = labelOff, plain = stringResource(R.string.private_dns_off_summary),
                                lead = { PdRadio(st?.mode == PrivateDns.Mode.OFF) },
                                onClick = if (canAct) ({ applyTarget(PrivateDns.State(PrivateDns.Mode.OFF, ""), labelOff) }) else null
                            )
                        },
                        {
                            ProtoRow(
                                label = labelAuto, plain = stringResource(R.string.private_dns_auto_summary),
                                lead = { PdRadio(st?.mode == PrivateDns.Mode.AUTO) },
                                onClick = if (canAct) ({ applyTarget(PrivateDns.State(PrivateDns.Mode.AUTO, ""), labelAuto) }) else null
                            )
                        },
                    )
                )
            }
            item("profiles") {
                val actionsFor = stringResource(R.string.private_dns_profile_actions, "%s")
                val badge = stringResource(R.string.nextdns_badge)
                if (sorted.isEmpty()) {
                    ProtoGroup(
                        title = stringResource(R.string.private_dns_profiles),
                        plain = stringResource(R.string.private_dns_profiles_summary),
                        rows = listOf({ ProtoEmpty(stringResource(R.string.private_dns_profiles_empty)) })
                    )
                } else ProtoGroup(
                    title = stringResource(R.string.private_dns_profiles),
                    plain = stringResource(R.string.private_dns_profiles_summary),
                    rows = sorted.map { p ->
                        {
                            ProtoRow(
                                label = p.name, plain = p.hostname,
                                badge = if (NextDns.isNextDns(p.hostname)) badge else null,
                                lead = { PdRadio(active?.id == p.id) },
                                onClick = if (canAct) ({ applyTarget(PrivateDns.State(PrivateDns.Mode.HOSTNAME, p.hostname), p.name) }) else null
                            ) {
                                ProtoIconButton(ProtoIcons.more, actionsFor.replace("%s", p.name), { menuFor = p })
                            }
                        }
                    }
                )
            }
            if (!floatActs) item("actions") {
                ProtoBlock {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ProtoButton(
                            stringResource(R.string.private_dns_add), { openEditor(null) }, Modifier.weight(1f),
                            kind = ProtoBtnKind.PRIMARY, icon = ProtoIcons.plus, enabled = canAct
                        )
                        ProtoButton(
                            stringResource(R.string.nextdns_add), { openNextDns() }, Modifier.weight(1f),
                            kind = ProtoBtnKind.TONAL, icon = ProtoIcons.dns, enabled = canAct
                        )
                    }
                }
            }
            item("foot") { ProtoGroupFoot(stringResource(R.string.private_dns_foot)) }
        }
        if (floatActs && showActs) ProtoFloatActions(
            actions = listOf(
                ProtoAction(stringResource(R.string.private_dns_add), ProtoIcons.plus, ProtoBtnKind.PRIMARY, enabled = canAct) { openEditor(null) },
                ProtoAction(stringResource(R.string.nextdns_add), ProtoIcons.dns, ProtoBtnKind.TONAL, enabled = canAct) { openNextDns() },
            ),
            bottomPadding = bottomPadding
        )
        ScrollToTopButton(listState, bottomPadding, Modifier.align(Alignment.BottomEnd), extraBottom = if (floatActs && showActs) protoFloatActionsInset(2) else 0.dp)
        }
    }

    /* ---------- sheets ---------- */

    if (moreSheet) ProtoMenuSheet(
        title = stringResource(R.string.tab_private_dns),
        doneLabel = stringResource(android.R.string.cancel),
        onDismiss = { moreSheet = false }
    ) {
        ProtoMenuSection {
            ProtoMenuRows {
                ProtoRow(
                    label = stringResource(R.string.private_dns_import), plain = stringResource(R.string.private_dns_import_plain),
                    lead = { ProtoRowIcon(ProtoIcons.download) }, padding = PaddingValues(vertical = 9.dp),
                    onClick = { moreSheet = false; openFile.launch(arrayOf("application/json", "text/plain", "application/octet-stream")) }
                )
                ProtoRow(
                    label = stringResource(R.string.private_dns_export), plain = stringResource(R.string.private_dns_export_plain),
                    modifier = Modifier.protoMenuSep(true),
                    lead = { ProtoRowIcon(ProtoIcons.upload) }, padding = PaddingValues(vertical = 9.dp),
                    onClick = {
                        moreSheet = false
                        createFile.launch("shizuku-private-dns-" + SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(Date()) + ".json")
                    }
                )
            }
        }
    }

    menuFor?.let { p ->
        ProtoMenuSheet(title = p.name, plain = p.hostname, doneLabel = stringResource(android.R.string.cancel), onDismiss = { menuFor = null }) {
            ProtoMenuSection {
                ProtoMenuRows {
                    ProtoRow(
                        label = stringResource(R.string.private_dns_use), lead = { ProtoRowIcon(ProtoIcons.check) },
                        padding = PaddingValues(vertical = 9.dp),
                        onClick = if (canAct) ({ menuFor = null; applyTarget(PrivateDns.State(PrivateDns.Mode.HOSTNAME, p.hostname), p.name) }) else null
                    )
                    ProtoRow(
                        label = stringResource(R.string.private_dns_edit_action), lead = { ProtoRowIcon(ProtoIcons.edit) },
                        modifier = Modifier.protoMenuSep(true), padding = PaddingValues(vertical = 9.dp),
                        onClick = { menuFor = null; openEditor(p) }
                    )
                    ProtoRow(
                        label = stringResource(R.string.private_dns_test), plain = stringResource(R.string.private_dns_test_plain),
                        lead = { ProtoRowIcon(ProtoIcons.wifi) },
                        modifier = Modifier.protoMenuSep(true), padding = PaddingValues(vertical = 9.dp),
                        onClick = { menuFor = null; testProfile(p) }
                    )
                    ProtoRow(
                        label = stringResource(R.string.private_dns_delete_action), lead = { ProtoRowIcon(ProtoIcons.trash, tint = cs.error) },
                        labelColor = cs.error,
                        modifier = Modifier.protoMenuSep(true), padding = PaddingValues(vertical = 9.dp),
                        onClick = { menuFor = null; deleting = p }
                    )
                }
            }
        }
    }

    presetsFor?.let { back ->
        var query by remember { mutableStateOf("") }
        val shown = remember(query) {
            val q = query.trim()
            PrivateDnsPresets.all.filter { q.isEmpty() || it.name.contains(q, true) || it.hostname.contains(q, true) }
        }
        ProtoMenuSheet(
            title = stringResource(R.string.private_dns_choose_preset), plain = stringResource(R.string.private_dns_presets_plain),
            doneLabel = stringResource(android.R.string.cancel),
            onDismiss = { presetsFor = null; editor = back }
        ) {
            ProtoMenuSection {
                ProtoSearch(query, { query = it }, stringResource(R.string.private_dns_presets_search), pageSearch = false)
                Column(Modifier.padding(top = 8.dp)) {
                    ProtoMenuRows {
                        shown.forEachIndexed { i, preset ->
                            ProtoRow(
                                label = preset.name, plain = preset.hostname,
                                modifier = Modifier.protoMenuSep(i > 0), padding = PaddingValues(vertical = 9.dp),
                                onClick = {
                                    presetsFor = null
                                    editor = back.copy(name = preset.name, hostname = preset.hostname, testResult = null, testing = false, session = Any())
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    /* ---------- dialogs ---------- */

    editor?.let { ed -> PdEditorDialog(ed, profiles, onChange = { editor = it }, onDismiss = { editor = null },
        onPresets = { presetsFor = ed; editor = null }, onTest = { testEditor() }, onSave = { saveEditor(ed) }, busy = busy) }

    deleting?.let { p ->
        PdConfirm(
            title = stringResource(R.string.private_dns_delete_title),
            text = stringResource(R.string.private_dns_delete_message, p.name),
            confirm = stringResource(R.string.private_dns_delete_action),
            onConfirm = { deleteProfile(p) }, onDismiss = { deleting = null }
        )
    }

    pendingReplace?.let { d ->
        PdConfirm(
            title = stringResource(R.string.private_dns_import_replace_title),
            text = stringResource(R.string.private_dns_import_replace_message, profiles.size, d.profiles.size),
            confirm = stringResource(R.string.private_dns_replace),
            onConfirm = { commitImport(d) }, onDismiss = { pendingReplace = null }
        )
    }
}

/** A plain confirm: One UI keeps its shared bottom alert, the others the design's dialog. */
@Composable
private fun PdConfirm(title: String, text: String, confirm: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    val cancel = stringResource(android.R.string.cancel)
    if (LocalDesign.current == Design.ONEUI) {
        ProtoAlert(title, text, confirm, onConfirm, cancel, onDismiss, danger = true)
        return
    }
    PdDialog(title = title, onDismiss = onDismiss, dismissLabel = cancel, confirmLabel = confirm, confirmDanger = true, onConfirm = onConfirm) {
        PdDialogText(text)
    }
}

@Composable
private fun PdEditorDialog(
    ed: PdEditor,
    profiles: List<PrivateDns.Profile>,
    onChange: (PdEditor) -> Unit,
    onDismiss: () -> Unit,
    onPresets: () -> Unit,
    onTest: () -> Unit,
    onSave: () -> Unit,
    busy: Boolean,
) {
    val cancel = stringResource(android.R.string.cancel)
    val saveUse = stringResource(R.string.private_dns_save_use)
    if (ed.nextDns) {
        val idOk = NextDns.isValidConfigId(ed.configId)
        val idError = ed.configId.isNotBlank() && !idOk
        val check = if (idOk) checkPrivateDnsHost(profiles, ed.target, exceptId = ed.editing?.id) else null
        val error = when {
            idError -> stringResource(R.string.nextdns_config_invalid)
            check != null && !check.ok -> hostProblemText(check)
            else -> null
        }
        PdDialog(
            title = stringResource(if (ed.editing != null) R.string.nextdns_edit else R.string.nextdns_add),
            onDismiss = onDismiss, dismissLabel = cancel, confirmLabel = saveUse,
            confirmEnabled = idOk && check?.ok == true && !busy, onConfirm = onSave
        ) {
            PdDialogText(stringResource(R.string.nextdns_intro))
            PdField(stringResource(R.string.nextdns_config_id), ed.configId, { onChange(ed.copy(configId = it, testResult = null)) }, "abc123", hostname = true, maxLength = 6)
            if (error != null) PdHint(error, PdLine.ERROR) else PdHint(stringResource(R.string.nextdns_config_hint))
            PdField(stringResource(R.string.nextdns_device), ed.device, { onChange(ed.copy(device = it, testResult = null)) }, defaultDeviceName(LocalContext.current))
            PdField(
                stringResource(R.string.nextdns_profile_name), ed.name, { onChange(ed.copy(name = it)) },
                stringResource(R.string.nextdns_profile_default, ed.device.trim().ifEmpty { stringResource(R.string.nextdns_this_phone) })
            )
            PdPreview(stringResource(R.string.nextdns_preview_label), if (idOk) ed.target else stringResource(R.string.nextdns_preview_empty))
        }
        return
    }
    val hostTyped = ed.hostname.isNotBlank()
    val check = if (hostTyped) checkPrivateDnsHost(profiles, ed.hostname, exceptId = ed.editing?.id) else null
    PdDialog(
        title = stringResource(if (ed.editing != null) R.string.private_dns_edit else R.string.private_dns_add),
        onDismiss = onDismiss, dismissLabel = cancel, confirmLabel = saveUse,
        confirmEnabled = ed.name.isNotBlank() && check?.ok == true && !busy, onConfirm = onSave
    ) {
        PdField(stringResource(R.string.private_dns_name), ed.name, { onChange(ed.copy(name = it)) }, stringResource(R.string.private_dns_name_hint))
        PdField(stringResource(R.string.private_dns_hostname), ed.hostname, { onChange(ed.copy(hostname = it, testResult = null)) }, "dns.example.com", hostname = true)
        if (check != null && !check.ok) PdHint(hostProblemText(check), PdLine.ERROR) else PdHint(stringResource(R.string.private_dns_hostname_hint))
        PdFormButtons {
            ProtoButton(stringResource(R.string.private_dns_choose_preset), onPresets, kind = ProtoBtnKind.TONAL, icon = ProtoIcons.list, small = true)
            ProtoButton(stringResource(R.string.private_dns_test), onTest, kind = ProtoBtnKind.TONAL, icon = ProtoIcons.wifi, small = true, enabled = !ed.testing)
        }
        when {
            ed.testing -> PdHint(stringResource(R.string.private_dns_testing))
            ed.testResult == true -> PdHint(stringResource(R.string.private_dns_test_reachable), PdLine.OK)
            ed.testResult == false -> PdHint(stringResource(R.string.private_dns_test_unreachable), PdLine.ERROR)
        }
    }
}

@Composable
private fun hostProblemText(check: PrivateDnsHostCheck): String = stringResource(
    when (check.problem) {
        PrivateDns.HostnameProblem.NONE -> R.string.private_dns_hostname_duplicate
        PrivateDns.HostnameProblem.EMPTY -> R.string.private_dns_hostname_empty
        PrivateDns.HostnameProblem.IP_ADDRESS -> R.string.private_dns_hostname_ip
        PrivateDns.HostnameProblem.URL_SCHEME -> R.string.private_dns_hostname_scheme
        PrivateDns.HostnameProblem.URL_PATH -> R.string.private_dns_hostname_path
        PrivateDns.HostnameProblem.PORT -> R.string.private_dns_hostname_port
        PrivateDns.HostnameProblem.INVALID -> R.string.private_dns_hostname_invalid
    }
)

/** The phone's own name from Settings › About (what NextDNS Logs should show), else its model. */
internal fun defaultDeviceName(context: Context): String =
    runCatching { Settings.Global.getString(context.contentResolver, "device_name") }.getOrNull()?.takeIf { it.isNotBlank() }
        ?: Build.MODEL.orEmpty()

private fun appLabel(context: Context, packageName: String): String = runCatching {
    val pm = context.packageManager
    pm.getApplicationLabel(pm.getApplicationInfo(packageName, PackageManager.MATCH_UNINSTALLED_PACKAGES)).toString()
}.getOrDefault(packageName)
