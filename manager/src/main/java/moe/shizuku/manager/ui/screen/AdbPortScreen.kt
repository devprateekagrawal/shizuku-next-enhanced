package moe.shizuku.manager.ui.screen

import android.os.SystemProperties
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.topjohnwu.superuser.Shell
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import moe.shizuku.manager.BuildConfig
import moe.shizuku.manager.R
import moe.shizuku.manager.ShizukuSettings
import moe.shizuku.manager.receiver.ShizukuReceiverStarter
import moe.shizuku.manager.shell.ShellBackend
import moe.shizuku.manager.start.AdbPortPersistence
import moe.shizuku.manager.start.PortOutcome
import moe.shizuku.manager.start.PortReview
import moe.shizuku.manager.start.canOfferPersistAdbPort
import moe.shizuku.manager.start.canShizukuWritePersistPort
import moe.shizuku.manager.ui.DebugNav
import moe.shizuku.manager.ui.component.ProtoAction
import moe.shizuku.manager.ui.component.ProtoBlock
import moe.shizuku.manager.ui.component.ProtoBtnKind
import moe.shizuku.manager.ui.component.ProtoButton
import moe.shizuku.manager.ui.component.ProtoChevron
import moe.shizuku.manager.ui.component.ProtoFloatActions
import moe.shizuku.manager.ui.component.ProtoGroup
import moe.shizuku.manager.ui.component.ProtoGroupFoot
import moe.shizuku.manager.ui.component.ProtoHero
import moe.shizuku.manager.ui.component.ProtoIcons
import moe.shizuku.manager.ui.component.ProtoMenuRows
import moe.shizuku.manager.ui.component.ProtoMenuSection
import moe.shizuku.manager.ui.component.ProtoMenuSheet
import moe.shizuku.manager.ui.component.ProtoNote
import moe.shizuku.manager.ui.component.ProtoRow
import moe.shizuku.manager.ui.component.ProtoRowIcon
import moe.shizuku.manager.ui.component.ProtoStopNote
import moe.shizuku.manager.ui.component.ProtoTone
import moe.shizuku.manager.ui.component.ProtoToolButton
import moe.shizuku.manager.ui.component.ProtoValue
import moe.shizuku.manager.ui.component.ScrollToTopButton
import moe.shizuku.manager.ui.component.TopAppBar
import moe.shizuku.manager.ui.component.protoFloatActionsInset
import moe.shizuku.manager.ui.component.protoMenuSep
import moe.shizuku.manager.ui.component.protoStopNoteBottom
import moe.shizuku.manager.ui.theme.Design
import moe.shizuku.manager.ui.theme.LocalDesign
import moe.shizuku.manager.utils.ShizukuStateMachine
import rikka.shizuku.Shizuku

/**
 * What the Keep the ADB port page and the rows that link to it know (feature #6). Read with no su
 * request: root counts only once the root app has granted it (or a root shell is already open).
 */
internal data class AdbPortInfo(
    /** `persist.adb.tcp.port`; null when it could not be read (or was not read: see [read]). */
    val kept: Int?,
    /** `service.adb.tcp.port`: the port adbd listens on now; 0 or less is none. */
    val open: Int,
    /** The TCP port setting, which is the port the page offers to keep. */
    val tcp: Int,
    /** The last port saved and read back, a hint only. */
    val last: Int,
    val rooted: Boolean,
    val running: Boolean,
    val uid: Int?,
    val permissive: Boolean,
    val runningMethod: Int,
    /** Whether [kept] was read at all (rows elsewhere skip it where the feature is not offered). */
    val read: Boolean,
) {
    val shizukuCanWrite: Boolean get() = running && canShizukuWritePersistPort(uid, permissive)
    val canChange: Boolean get() = rooted || shizukuCanWrite

    /** Upstream 9d1e1be3: shown where something can write it, or while a verified port is saved. */
    val offer: Boolean
        get() = canOfferPersistAdbPort(rooted, runningMethod, if (running) uid else null, permissive, last)

    /** The server runs as the shell on an enforcing policy and there is no root: nothing can write. */
    val shellOnly: Boolean get() = running && !canChange
}

private const val SERVICE_PORT = "service.adb.tcp.port"

internal suspend fun readAdbPortInfo(onlyIfOffered: Boolean): AdbPortInfo = withContext(Dispatchers.IO) {
    val running = ShizukuStateMachine.isRunning()
    val uid = if (running) runCatching { if (Shizuku.pingBinder()) Shizuku.getUid() else null }.getOrNull() else null
    val rooted = runCatching {
        Shell.isAppGrantedRoot() == true || Shell.getCachedShell()?.isRoot == true
    }.getOrDefault(false)
    val base = AdbPortInfo(
        kept = null,
        open = runCatching { SystemProperties.getInt(SERVICE_PORT, -1) }.getOrDefault(-1),
        tcp = ShizukuSettings.getTcpPort(),
        last = ShizukuSettings.getLastVerifiedAdbPort(),
        rooted = rooted,
        running = running,
        uid = uid,
        permissive = AdbPortPersistence.selinuxNotEnforced(),
        runningMethod = ShizukuSettings.getRunningStartMethod(),
        read = false,
    )
    if (onlyIfOffered && !base.offer) return@withContext base
    base.copy(kept = runCatching { AdbPortPersistence.inspect() }.getOrNull(), read = true)
}

/** The current [AdbPortInfo], read again on resume, when Shizuku starts or stops, and when [refresh] moves. */
@Composable
internal fun rememberAdbPortInfo(onlyIfOffered: Boolean, refresh: Int = 0): Pair<AdbPortInfo?, Boolean> {
    var version by remember { mutableIntStateOf(0) }
    var firstResume by remember { mutableStateOf(true) }
    var info by remember { mutableStateOf<AdbPortInfo?>(null) }
    var loading by remember { mutableStateOf(true) }
    DisposableEffect(Unit) {
        val listener: (ShizukuStateMachine.State) -> Unit = { version++ }
        ShizukuStateMachine.addListener(listener)
        onDispose { ShizukuStateMachine.removeListener(listener) }
    }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        if (firstResume) firstResume = false else version++
    }
    LaunchedEffect(version, refresh) {
        loading = true
        info = readAdbPortInfo(onlyIfOffered)
        loading = false
    }
    return info to loading
}

/** The value a row shows: "…" while reading, Unknown, Off or the port. */
@Composable
internal fun adbPortValue(info: AdbPortInfo?, loading: Boolean): String = when {
    info == null || (loading && !info.read) -> stringResource(R.string.adbport_value_busy)
    info.kept == null -> stringResource(R.string.adbport_value_unknown)
    info.kept == 0 -> stringResource(R.string.adbport_value_off)
    else -> info.kept.toString()
}

/** The sentence a row elsewhere shows under "Keep the ADB port after reboot". */
@Composable
internal fun adbPortLine(info: AdbPortInfo?, loading: Boolean): String = when {
    info == null || (loading && !info.read) -> stringResource(R.string.adbport_line_busy)
    info.kept == null -> stringResource(R.string.adbport_line_unknown)
    info.kept == 0 -> stringResource(R.string.adbport_line_off)
    else -> stringResource(R.string.adbport_line_on, info.kept)
}

/**
 * Start & pairing's row under TCP mode: a link to the page where something can keep the port, and
 * on a phone where nothing can, why not (no control there, so nothing is offered twice).
 */
@Composable
internal fun AdbPortLinkRow(onOpen: () -> Unit) {
    val (info, loading) = rememberAdbPortInfo(onlyIfOffered = true)
    val label = stringResource(R.string.settings_persist_adb_port)
    val lead: @Composable () -> Unit = { ProtoRowIcon(ProtoIcons.pin, "pin") }
    if (info != null && !info.offer) {
        ProtoRow(label, plain = stringResource(R.string.adbport_not_here_plain), lead = lead) {
            ProtoValue(stringResource(R.string.adbport_not_here))
        }
        return
    }
    ProtoRow(label, plain = adbPortLine(info, loading), lead = lead, onClick = onOpen) {
        ProtoValue(adbPortValue(info, loading))
        ProtoChevron()
    }
}

private enum class AdbPortResult { OK, OFF_OK, REFUSED, CHANGED, UNKNOWN }

/** A confirm: the [review] to commit (null only in a debug seed, where confirming just closes). */
private data class AdbPortConfirm(val review: PortReview?, val backend: ShellBackend, val reading: Int?, val target: Int)

/**
 * Debug builds only (`--es dbg 1 --es detail ADB_PORT --es adbport STATE`): a fake [AdbPortInfo] and
 * the dialog, sheet, progress or result the prototype variant STATE shows. Nothing is read through
 * su or written in this mode. States: on, off, diff, unknown, busy, method, review, disable,
 * overwrite, saving, edit, editerr, ok, refused, changed, unverified, shellkept, shell, stopped.
 */
private val ADB_PORT_SEEDS = setOf(
    "on", "off", "diff", "unknown", "busy", "method", "review", "disable", "overwrite", "saving",
    "edit", "editerr", "ok", "refused", "changed", "unverified", "shellkept", "shell", "stopped"
)

private fun adbPortSeedInfo(state: String): AdbPortInfo {
    val on = AdbPortInfo(
        kept = 5555, open = 5555, tcp = 5555, last = 5555, rooted = false, running = true, uid = 1000,
        permissive = false, runningMethod = 0, read = true
    )
    return when (state) {
        "off", "review", "saving", "refused" -> on.copy(kept = 0, open = 0)
        "diff" -> on.copy(tcp = 5556)
        "unknown", "overwrite", "unverified" -> on.copy(kept = null)
        "busy" -> on.copy(kept = null, read = false)
        "method" -> on.copy(kept = 0, open = 0, rooted = true)
        "changed" -> on.copy(kept = 5037)
        "shell" -> on.copy(kept = 0, open = 0, last = -1, uid = 2000)
        "shellkept" -> on.copy(uid = 2000)
        "stopped" -> on.copy(running = false, uid = null)
        else -> on
    }
}

/**
 * Keep the ADB port (prototype `adbport`, upstream 7df49768 + 9d1e1be3 logic): what adbd opens after
 * a reboot and now, and the one explicit way to change it - pick a method, review what it reads,
 * confirm, write, read back. Nothing here writes on entry, on resume or at boot.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdbPortScreen(bottomPadding: Dp, onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val design = LocalDesign.current

    var refresh by remember { mutableIntStateOf(0) }
    val seed = if (BuildConfig.DEBUG) DebugNav.adbPort?.takeIf { it in ADB_PORT_SEEDS } else null
    val (realInfo, realLoading) = rememberAdbPortInfo(onlyIfOffered = false, refresh = refresh)
    val seedInfo = remember(seed) { seed?.let(::adbPortSeedInfo) }
    val info = seedInfo ?: realInfo
    val loading = if (seedInfo != null) seed == "busy" else realLoading
    // The seed lasts while the page is open; opening it again later shows the real values.
    DisposableEffect(Unit) { onDispose { if (BuildConfig.DEBUG) DebugNav.adbPort = null } }
    var result by remember { mutableStateOf<Pair<AdbPortResult, Int>?>(null) }
    var methodFor by remember { mutableStateOf<Int?>(null) }
    var checking by remember { mutableStateOf<ShellBackend?>(null) }
    var confirm by remember { mutableStateOf<AdbPortConfirm?>(null) }
    var saving by remember { mutableStateOf(false) }
    var editText by remember { mutableStateOf<String?>(null) }
    var gloss by remember { mutableStateOf<Pair<String, String>?>(null) }

    val busy = info == null || loading
    val inFlight = checking != null || saving

    fun review(backend: ShellBackend, target: Int) {
        result = null
        if (seed != null) {
            confirm = AdbPortConfirm(null, backend, info?.kept, target)
            return
        }
        scope.launch {
            checking = backend
            val r = runCatching { AdbPortPersistence.review(backend) }.getOrNull()
            checking = null
            if (r == null) {
                result = AdbPortResult.REFUSED to target
                refresh++
            } else confirm = AdbPortConfirm(r, r.backend, r.reading.port, target)
        }
    }

    fun act(target: Int) {
        val i = info ?: return
        when {
            // Method choice only when both can work; otherwise the one that can goes straight on.
            i.rooted && i.shizukuCanWrite -> methodFor = target
            i.rooted -> review(ShellBackend.ROOT, target)
            i.shizukuCanWrite -> review(ShellBackend.SHIZUKU, target)
        }
    }

    fun commit(c: AdbPortConfirm, overwriteUnknown: Boolean) {
        confirm = null
        val review = c.review ?: return
        scope.launch {
            saving = true
            val r = AdbPortPersistence.setByUser(review, c.target, overwriteUnknown)
            saving = false
            result = when (r.outcome) {
                PortOutcome.VERIFIED -> (if (c.target == 0) AdbPortResult.OFF_OK else AdbPortResult.OK) to c.target
                PortOutcome.CHANGED -> AdbPortResult.CHANGED to c.target
                PortOutcome.UNKNOWN -> AdbPortResult.UNKNOWN to c.target
                PortOutcome.REFUSED, PortOutcome.UNAVAILABLE, PortOutcome.INVALID, PortOutcome.CONSUMED ->
                    AdbPortResult.REFUSED to c.target
            }
            refresh++
        }
    }

    // A debug seed opens with the state its variant shows; set once per request.
    LaunchedEffect(seed, DebugNav.request?.nonce) {
        if (seed == null) return@LaunchedEffect
        methodFor = null; confirm = null; saving = false; editText = null; result = null; checking = null
        when (seed) {
            "method" -> methodFor = 5555
            "review" -> confirm = AdbPortConfirm(null, ShellBackend.SHIZUKU, 0, 5555)
            "disable" -> confirm = AdbPortConfirm(null, ShellBackend.SHIZUKU, 5555, 0)
            "overwrite" -> confirm = AdbPortConfirm(null, ShellBackend.SHIZUKU, null, 5555)
            "saving" -> saving = true
            "edit" -> editText = "5556"
            "editerr" -> editText = "70000"
            "ok" -> result = AdbPortResult.OK to 5555
            "refused" -> result = AdbPortResult.REFUSED to 5555
            "changed" -> result = AdbPortResult.CHANGED to 5555
            "unverified" -> result = AdbPortResult.UNKNOWN to 5555
        }
    }

    val i = info
    val kept = if (busy && i?.read != true) null else i?.kept
    val on = !busy && kept != null && kept > 0
    val shell = i != null && i.shellOnly
    val stopped = i != null && !i.running
    val tcp = i?.tcp ?: ShizukuSettings.getTcpPort()
    val canAct = i != null && i.canChange && !inFlight
    // Actions: none on a phone where nothing can write and nothing is kept; greyed while shell-only
    // keeps a port, so it shows what would turn it off.
    val noActions = shell && (i?.last ?: 0) <= 0 && (kept ?: 0) <= 0
    val keepLabel = stringResource(R.string.adbport_keep_n, tcp)
    val offLabel = stringResource(R.string.adbport_turn_off)
    val actions = buildList {
        if (!busy && !noActions) {
            if (kept != tcp) add(ProtoAction(keepLabel, ProtoIcons.pin, ProtoBtnKind.PRIMARY, enabled = canAct) { act(tcp) })
            if (kept != 0) add(ProtoAction(offLabel, null, ProtoBtnKind.TONAL, enabled = canAct) { act(0) })
        }
    }
    val floatActs = design == Design.ONEUI || design == Design.EXPRESSIVE
    val inset = if (floatActs) protoFloatActionsInset(actions.size) else 0.dp

    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text(stringResource(R.string.adbport_title)) },
            windowInsets = watchTopAppBarInsets(),
            navigationIcon = { IconButton(onClick = onBack) { Icon(ProtoIcons.back, contentDescription = null) } },
            actions = {
                ProtoToolButton(ProtoIcons.refresh, stringResource(R.string.adbport_check_again), { refresh++ })
            }
        )
        val listState = rememberLazyListState()
        Box(Modifier.fillMaxWidth().weight(1f)) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(), state = listState,
                contentPadding = PaddingValues(top = if (design == Design.APPLE) 8.dp else 4.dp, bottom = bottomPadding + 16.dp + inset)
            ) {
                if (stopped) item("stopped") {
                    ProtoBlock(bottom = protoStopNoteBottom()) {
                        ProtoStopNote(
                            title = stringResource(R.string.proto_stopped_title),
                            text = stringResource(R.string.proto_stopped_text),
                            startLabel = stringResource(R.string.action_start),
                            onStart = {
                                if (seed == null) ShizukuReceiverStarter.start(context, userInitiated = true, reason = "adb-port")
                            }
                        )
                    }
                }
                item("hero") {
                    ProtoBlock {
                        when {
                            busy && kept == null -> ProtoHero(
                                icon = ProtoIcons.pin, tone = ProtoTone.OFF,
                                title = stringResource(R.string.adbport_hero_busy),
                                plain = stringResource(R.string.adbport_hero_busy_plain)
                            )
                            kept == null -> ProtoHero(
                                icon = ProtoIcons.pin, tone = ProtoTone.OFF,
                                title = stringResource(R.string.adbport_hero_unknown),
                                plain = stringResource(R.string.adbport_hero_unknown_plain)
                            )
                            kept > 0 -> ProtoHero(
                                icon = ProtoIcons.pin, tone = ProtoTone.OK,
                                title = stringResource(R.string.adbport_hero_on, kept),
                                plain = stringResource(R.string.adbport_hero_on_plain)
                            )
                            else -> ProtoHero(
                                icon = ProtoIcons.pin, tone = ProtoTone.OFF,
                                title = stringResource(R.string.adbport_hero_off),
                                plain = stringResource(if (shell) R.string.adbport_hero_off_plain else R.string.adbport_hero_off_plain_more)
                            )
                        }
                    }
                }
                result?.let { (kind, port) ->
                    item("result") {
                        ProtoBlock {
                            when (kind) {
                                AdbPortResult.OK -> ProtoNote(
                                    stringResource(R.string.adbport_res_ok_plain, port),
                                    title = stringResource(R.string.adbport_res_ok), icon = ProtoIcons.check
                                )
                                AdbPortResult.OFF_OK -> ProtoNote(
                                    stringResource(R.string.adbport_res_offok_plain),
                                    title = stringResource(R.string.adbport_res_offok), icon = ProtoIcons.check
                                )
                                AdbPortResult.REFUSED -> ProtoNote(
                                    stringResource(R.string.adbport_res_refused_plain),
                                    title = stringResource(R.string.adbport_res_refused), icon = ProtoIcons.warn
                                )
                                AdbPortResult.CHANGED -> ProtoNote(
                                    stringResource(R.string.adbport_res_changed_plain),
                                    title = stringResource(R.string.adbport_res_changed), icon = ProtoIcons.warn
                                )
                                AdbPortResult.UNKNOWN -> ProtoNote(
                                    stringResource(R.string.adbport_res_unknown_plain),
                                    title = stringResource(R.string.adbport_res_unknown), icon = ProtoIcons.warn
                                )
                            }
                        }
                    }
                }
                if (shell && i != null) item("shell") {
                    ProtoBlock {
                        if (i.last > 0 || (kept ?: 0) > 0) ProtoNote(
                            stringResource(R.string.adbport_shell_kept_plain),
                            title = stringResource(R.string.adbport_shell_kept), icon = ProtoIcons.warn
                        ) else ProtoNote(
                            stringResource(R.string.adbport_shell_plain),
                            title = stringResource(R.string.adbport_shell), icon = ProtoIcons.info
                        )
                    }
                }
                if (on && !shell) item("network") {
                    ProtoBlock {
                        ProtoNote(
                            stringResource(R.string.adbport_warn_network_plain),
                            title = stringResource(R.string.adbport_warn_network), icon = ProtoIcons.warn
                        )
                    }
                }
                item("port") {
                    val rows = buildList<@Composable () -> Unit> {
                        add {
                            ProtoRow(
                                stringResource(R.string.adbport_kept_after_reboot),
                                plain = stringResource(
                                    when {
                                        busy && kept == null -> R.string.adbport_hero_busy_plain
                                        kept == null -> R.string.adbport_kept_unknown_plain
                                        kept > 0 -> R.string.adbport_kept_on_plain
                                        else -> R.string.adbport_kept_off_plain
                                    }
                                ),
                                lead = { ProtoRowIcon(ProtoIcons.pin, "pin") }
                            ) { ProtoValue(adbPortValue(i, loading)) }
                        }
                        if (!busy && kept == null && (i?.last ?: 0) > 0) add {
                            ProtoRow(
                                stringResource(R.string.adbport_last_confirmed),
                                plain = stringResource(R.string.adbport_last_confirmed_plain),
                                lead = { ProtoRowIcon(ProtoIcons.refresh, "refresh") }
                            ) { ProtoValue(i!!.last.toString()) }
                        }
                        add {
                            val open = i?.open ?: 0
                            ProtoRow(
                                stringResource(R.string.adbport_open_now),
                                plain = stringResource(if (open > 0) R.string.adbport_open_now_plain else R.string.adbport_open_none_plain),
                                lead = { ProtoRowIcon(ProtoIcons.usb, "usb") }
                            ) {
                                ProtoValue(
                                    if (i == null) stringResource(R.string.adbport_value_busy)
                                    else if (open > 0) open.toString() else stringResource(R.string.adbport_value_no)
                                )
                            }
                        }
                        if (!shell) add {
                            ProtoRow(
                                stringResource(R.string.adbport_port_to_keep),
                                plain = if (kept != null && kept > 0 && kept != tcp) stringResource(R.string.adbport_port_diff_plain, kept)
                                else stringResource(R.string.adbport_port_same_plain),
                                lead = { ProtoRowIcon(ProtoIcons.edit, "edit") },
                                onClick = { editText = tcp.toString() }
                            ) {
                                ProtoValue(tcp.toString())
                                ProtoChevron()
                            }
                        }
                        add {
                            val root = i?.rooted == true
                            val shz = i?.shizukuCanWrite == true
                            ProtoRow(
                                stringResource(R.string.adbport_change_with),
                                plain = stringResource(
                                    when {
                                        root || shz -> R.string.adbport_change_with_plain
                                        shell -> R.string.adbport_change_with_shell_plain
                                        else -> R.string.adbport_change_with_stopped_plain
                                    }
                                ),
                                lead = { ProtoRowIcon(ProtoIcons.shield, "shield") }
                            ) {
                                ProtoValue(
                                    stringResource(
                                        when {
                                            root && shz -> R.string.adbport_with_both
                                            root -> R.string.adbport_with_root
                                            shz -> R.string.adbport_with_shizuku
                                            else -> R.string.adbport_with_nothing
                                        }
                                    )
                                )
                            }
                        }
                    }
                    ProtoGroup(title = stringResource(R.string.adbport_group_port), rows = rows)
                }
                if (!floatActs && actions.isNotEmpty()) item("actions") {
                    ProtoBlock {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            actions.forEach { a ->
                                ProtoButton(a.label, a.onClick, Modifier.weight(1f), kind = a.kind, icon = a.icon, enabled = a.enabled)
                            }
                        }
                    }
                }
                item("details") {
                    val keptCode = "persist.adb.tcp.port = " + (if (busy && kept == null) "…" else kept?.toString() ?: "?")
                    val open = i?.open ?: 0
                    val openCode = "service.adb.tcp.port = " + (if (open > 0) open.toString() else "0")
                    val uid = i?.uid
                    val serverCode = when {
                        i == null -> "…"
                        !i.running || uid == null -> stringResource(R.string.adbport_server_not_running)
                        else -> "uid $uid" + when (uid) {
                            0 -> " (root)"
                            1000 -> " (system)"
                            2000 -> " (shell)"
                            else -> ""
                        }
                    }
                    val serverGloss = stringResource(
                        when {
                            i == null || !i.running || uid == null -> R.string.adbport_gloss_stopped
                            uid == 0 -> R.string.adbport_gloss_uid0
                            uid == 1000 -> R.string.adbport_gloss_uid1000
                            else -> R.string.adbport_gloss_uid2000
                        }
                    )
                    val permissive = i?.permissive == true
                    val selinuxCode = stringResource(if (permissive) R.string.adbport_selinux_permissive else R.string.adbport_selinux_enforcing)
                    val glossPersist = stringResource(R.string.adbport_gloss_persist)
                    val glossService = stringResource(R.string.adbport_gloss_service)
                    val glossSelinux = stringResource(if (permissive) R.string.adbport_gloss_permissive else R.string.adbport_gloss_enforcing)
                    ProtoGroup(
                        title = stringResource(R.string.adbport_group_details),
                        plain = stringResource(R.string.adbport_details_plain),
                        rows = listOf(
                            { AdbPortCodeRow(stringResource(R.string.adbport_detail_kept), keptCode) { gloss = "persist.adb.tcp.port" to glossPersist } },
                            { AdbPortCodeRow(stringResource(R.string.adbport_detail_open), openCode) { gloss = "service.adb.tcp.port" to glossService } },
                            { AdbPortCodeRow(stringResource(R.string.adbport_detail_server), serverCode) { gloss = serverCode to serverGloss } },
                            { AdbPortCodeRow(stringResource(R.string.adbport_detail_selinux), selinuxCode) { gloss = "SELinux · $selinuxCode" to glossSelinux } },
                        )
                    )
                }
                item("foot") { ProtoGroupFoot(stringResource(R.string.adbport_footer)) }
            }
            if (floatActs) ProtoFloatActions(actions = actions, bottomPadding = bottomPadding)
            ScrollToTopButton(listState, bottomPadding, Modifier.align(Alignment.BottomEnd), extraBottom = inset)
        }
    }

    /* ---------- method sheet ---------- */

    methodFor?.let { target ->
        val root = info?.rooted == true
        val shz = info?.shizukuCanWrite == true
        val uid = info?.uid
        val unavailable = stringResource(R.string.adbport_method_unavailable)
        ProtoMenuSheet(
            title = stringResource(R.string.adbport_method_title),
            plain = stringResource(R.string.adbport_method_plain),
            doneLabel = stringResource(android.R.string.cancel),
            onDismiss = { methodFor = null }
        ) {
            ProtoMenuSection {
                ProtoMenuRows {
                    ProtoRow(
                        label = stringResource(R.string.adbport_method_root),
                        plain = stringResource(if (root) R.string.adbport_method_root_plain else R.string.adbport_method_root_none),
                        lead = { ProtoRowIcon(ProtoIcons.key, "key") },
                        padding = PaddingValues(vertical = 9.dp),
                        onClick = if (root) ({ methodFor = null; review(ShellBackend.ROOT, target) }) else null
                    ) { if (!root) ProtoValue(unavailable) }
                    ProtoRow(
                        label = stringResource(R.string.adbport_method_shizuku),
                        plain = stringResource(
                            when {
                                info?.running != true -> R.string.adbport_method_shizuku_stopped
                                uid == 1000 -> R.string.adbport_method_shizuku_system
                                uid == 0 -> R.string.adbport_method_shizuku_root
                                shz -> R.string.adbport_method_shizuku_permissive
                                else -> R.string.adbport_method_shizuku_shell
                            }
                        ),
                        modifier = Modifier.protoMenuSep(true),
                        lead = { ProtoRowIcon(ProtoIcons.bolt, "bolt") },
                        padding = PaddingValues(vertical = 9.dp),
                        onClick = if (shz) ({ methodFor = null; review(ShellBackend.SHIZUKU, target) }) else null
                    ) { if (!shz) ProtoValue(unavailable) }
                }
            }
        }
    }

    /* ---------- progress ---------- */

    checking?.let { backend ->
        AdbPortProgress(
            stringResource(R.string.adbport_checking_title),
            stringResource(if (backend == ShellBackend.ROOT) R.string.adbport_checking_root else R.string.adbport_checking_shizuku)
        )
    }
    if (saving) AdbPortProgress(stringResource(R.string.adbport_saving_title), stringResource(R.string.adbport_saving_plain))

    /* ---------- confirm ---------- */

    confirm?.let { c ->
        val reading = c.reading
        val unknown = reading == null
        val cancel = stringResource(android.R.string.cancel)
        val withLabel = when {
            c.backend == ShellBackend.ROOT -> stringResource(R.string.adbport_with_root)
            info?.uid == 1000 -> stringResource(R.string.adbport_kv_shizuku_system)
            info?.uid == 0 -> stringResource(R.string.adbport_kv_shizuku_root)
            else -> stringResource(R.string.adbport_kv_shizuku_permissive)
        }
        val keptNow = when {
            reading == null -> stringResource(R.string.adbport_value_unknown)
            reading == 0 -> stringResource(R.string.adbport_value_off)
            else -> stringResource(R.string.adbport_kv_port, reading)
        }
        val newSetting = if (c.target == 0) stringResource(R.string.adbport_value_off) else stringResource(R.string.adbport_kv_port, c.target)
        val (title, text, label) = when {
            unknown -> Triple(
                stringResource(R.string.adbport_confirm_unknown), stringResource(R.string.adbport_confirm_unknown_plain),
                stringResource(R.string.adbport_save_anyway)
            )
            c.target == 0 -> Triple(
                stringResource(R.string.adbport_confirm_off), stringResource(R.string.adbport_confirm_off_plain), offLabel
            )
            else -> Triple(
                stringResource(R.string.adbport_confirm_keep, c.target), stringResource(R.string.adbport_confirm_keep_plain),
                stringResource(R.string.adbport_keep_n, c.target)
            )
        }
        PdDialog(
            title = title, onDismiss = { confirm = null }, dismissLabel = cancel,
            confirmLabel = label, confirmDanger = unknown, onConfirm = { commit(c, overwriteUnknown = unknown) }
        ) {
            PdDialogText(text)
            Column(Modifier.fillMaxWidth().padding(top = 6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                AdbPortKv(stringResource(R.string.adbport_kv_checked_with), withLabel)
                AdbPortKv(stringResource(R.string.adbport_kv_kept_now), keptNow)
                AdbPortKv(stringResource(R.string.adbport_kv_new), newSetting)
            }
        }
    }

    /* ---------- port edit ---------- */

    editText?.let { text ->
        val n = text.toIntOrNull()
        val valid = n != null && n in 1..65535
        PdDialog(
            title = stringResource(R.string.adbport_edit_title),
            onDismiss = { editText = null },
            dismissLabel = stringResource(android.R.string.cancel),
            confirmLabel = stringResource(R.string.adbport_edit_save),
            confirmEnabled = valid,
            onConfirm = onConfirm@{
                val port = n ?: return@onConfirm
                editText = null
                if (seed != null) return@onConfirm
                ShizukuSettings.setTcpPort(port)
                Toast.makeText(context, context.getString(R.string.adbport_edit_saved, port.toString()), Toast.LENGTH_SHORT).show()
                refresh++
            }
        ) {
            PdDialogText(stringResource(R.string.adbport_edit_plain))
            PdField(stringResource(R.string.adbport_edit_field), text, { editText = it }, "5555", maxLength = 5, digits = true)
            when {
                text.isNotEmpty() && !valid -> PdHint(stringResource(R.string.dialog_adb_invalid_port), PdLine.ERROR)
                n != null && n < 1024 -> PdHint(stringResource(R.string.adbport_edit_low))
                else -> PdHint(stringResource(R.string.adbport_edit_hint))
            }
        }
    }

    /* ---------- glossary ---------- */

    gloss?.let { (term, text) ->
        PdDialog(
            title = term, onDismiss = { gloss = null },
            dismissLabel = stringResource(R.string.adbport_gloss_close)
        ) { PdDialogText(text) }
    }

}

/** A Details row: the plain name, the raw value under it in monospace; a tap explains the term. */
@Composable
private fun AdbPortCodeRow(label: String, code: String, onClick: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    ProtoRow(
        label = label,
        below = {
            Text(
                code, fontFamily = FontFamily.Monospace, fontSize = 12.5.sp, lineHeight = 17.sp,
                color = cs.onSurfaceVariant, modifier = Modifier.padding(top = 2.dp)
            )
        },
        onClick = onClick
    ) { ProtoChevron() }
}

/** One line of a confirm's key/value list: the name left, the value right. */
@Composable
private fun AdbPortKv(label: String, value: String) {
    val cs = MaterialTheme.colorScheme
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(label, fontSize = 13.5.sp, color = cs.onSurfaceVariant)
        Text(value, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, color = cs.onSurface, textAlign = TextAlign.End)
    }
}

/** Check / save in flight: title, sentence and a bar; no buttons and no dismiss until it ends. */
@Composable
private fun AdbPortProgress(title: String, text: String) {
    PdDialog(title = title, onDismiss = {}, dismissLabel = "", buttons = emptyList()) {
        PdDialogText(text)
        LinearProgressIndicator(Modifier.fillMaxWidth().padding(top = 10.dp, bottom = 4.dp))
    }
}
