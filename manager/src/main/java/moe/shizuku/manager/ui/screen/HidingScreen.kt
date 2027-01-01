package moe.shizuku.manager.ui.screen

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.background
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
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
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import moe.shizuku.manager.R
import moe.shizuku.manager.manage.Hiding
import moe.shizuku.manager.manage.HidingCheck
import moe.shizuku.manager.manage.HidingGrants
import moe.shizuku.manager.manage.Signal
import moe.shizuku.manager.receiver.HidingRestoreReceiver
import moe.shizuku.manager.receiver.ShizukuReceiverStarter
import moe.shizuku.manager.service.HidingWatchService
import moe.shizuku.manager.ui.Detail
import moe.shizuku.manager.ui.component.ExpressiveSwitch
import moe.shizuku.manager.ui.component.ProtoAction
import moe.shizuku.manager.ui.component.ProtoBlock
import moe.shizuku.manager.ui.component.ProtoBtnKind
import moe.shizuku.manager.ui.component.ProtoButton
import moe.shizuku.manager.ui.component.ProtoChevron
import moe.shizuku.manager.ui.component.ProtoFloatActions
import moe.shizuku.manager.ui.component.ProtoGroup
import moe.shizuku.manager.ui.component.ProtoHero
import moe.shizuku.manager.ui.component.ProtoIcons
import moe.shizuku.manager.ui.component.ProtoMasterBar
import moe.shizuku.manager.ui.component.ProtoNotifCard
import moe.shizuku.manager.ui.component.ProtoRow
import moe.shizuku.manager.ui.component.ProtoRowIcon
import moe.shizuku.manager.ui.component.ProtoSpace
import moe.shizuku.manager.ui.component.ProtoStopNote
import moe.shizuku.manager.ui.component.protoStopNoteBottom
import moe.shizuku.manager.ui.component.ProtoTone
import moe.shizuku.manager.ui.component.ProtoValue
import moe.shizuku.manager.ui.component.ProtoWarnLine
import moe.shizuku.manager.ui.component.TopAppBar
import moe.shizuku.manager.ui.component.protoFloatActionsInset
import moe.shizuku.manager.ui.theme.Design
import moe.shizuku.manager.ui.theme.LocalDesign
import moe.shizuku.manager.ui.component.ProtoFeatureTheme
import moe.shizuku.manager.ui.theme.LocalDesignColors
import moe.shizuku.manager.utils.ShizukuStateMachine

/** One mode as the list shows it: its switch, how many apps it covers, and the session warning. */
private data class ModeRow(
    val signal: Signal,
    val enabled: Boolean,
    val listed: Int,
    /** Hiding this would take down the wire Shizuku runs over (USB or wireless debugging). */
    val carriesSession: Boolean
)

/** The prototype's icon for each mode (core.js `SIG`). */
internal fun Signal.protoIcon() = when (this) {
    Signal.DEVELOPER_OPTIONS -> ProtoIcons.dev to "dev"
    Signal.USB_DEBUGGING -> ProtoIcons.usb to "usb"
    Signal.WIRELESS_DEBUGGING -> ProtoIcons.wifi to "wifi"
    Signal.ACCESSIBILITY -> ProtoIcons.a11y to "a11y"
    Signal.PRIVATE_DNS -> ProtoIcons.dns to "dns"
    Signal.VPN -> ProtoIcons.vpn to "vpn"
    Signal.CUSTOM_KEYBOARD -> ProtoIcons.kbd to "kbd"
}

internal fun sendHidingAction(context: Context, action: String) {
    context.sendBroadcast(Intent(context, HidingRestoreReceiver::class.java).setAction(action))
}

/**
 * All of hiding on one screen (the prototype's `hiding` page): one switch for the whole feature,
 * the live notification, the six modes each with its own switch and the way into its list, and
 * what happens when a listed app opens.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HidingScreen(
    bottomPadding: Dp,
    /** Null when Hiding is a tab (Apple): no back arrow then. */
    onBack: (() -> Unit)?,
    onOpenDetail: (Detail) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val design = LocalDesign.current

    var rows by remember { mutableStateOf<List<ModeRow>>(emptyList()) }
    var restartOnOpen by remember { mutableStateOf(false) }
    var dropComputers by remember { mutableStateOf(true) }
    var paused by remember { mutableStateOf(Hiding.isPaused()) }
    var listedApps by remember { mutableIntStateOf(0) }
    var maxGrace by remember { mutableIntStateOf(0) }
    /** How many apps the Hiding check tested, and how many of them could see a setting. */
    var checked by remember { mutableStateOf(0 to 0) }
    var refresh by remember { mutableIntStateOf(0) }
    var running by remember { mutableStateOf(ShizukuStateMachine.isRunning()) }

    DisposableEffect(Unit) {
        val listener: (ShizukuStateMachine.State) -> Unit = { running = it == ShizukuStateMachine.State.RUNNING }
        ShizukuStateMachine.addListener(listener)
        onDispose { ShizukuStateMachine.removeListener(listener) }
    }

    // Read whenever this screen is come back to: a mode's own list has a switch too.
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { refresh++ }

    LaunchedEffect(refresh) {
        restartOnOpen = Hiding.isRestartOnOpenEnabled()
        dropComputers = Hiding.isDropComputersEnabled()
        paused = Hiding.isPaused()
        withContext(Dispatchers.IO) {
            // The first screen most people reach hiding from, so the two grants it needs are
            // asked for here; there is no decision in it, so nothing is shown.
            HidingGrants.ensureQuietly()
            val r = Signal.entries.map { signal ->
                ModeRow(signal, Hiding.isSignalEnabled(signal), Hiding.appsFor(signal).size, Hiding.carriesSession(signal))
            }
            val apps = Hiding.appsOnAnyList()
            val g = apps.maxOfOrNull { Hiding.graceMinutesFor(it) } ?: 0
            val tests = HidingCheck.results().values
            val c = tests.size to tests.count { it.seen.isNotEmpty() }
            withContext(Dispatchers.Main) { rows = r; listedApps = apps.size; maxGrace = g; checked = c }
        }
    }

    fun setEnabled(signal: Signal, enabled: Boolean) {
        rows = rows.map { if (it.signal == signal) it.copy(enabled = enabled) else it }
        scope.launch {
            withContext(Dispatchers.IO) {
                Hiding.setSignalEnabled(signal, enabled)
                HidingWatchService.refresh(context)
            }
            refresh++
        }
    }

    fun setOn(on: Boolean) {
        rows = rows.map { it.copy(enabled = on) }
        scope.launch {
            withContext(Dispatchers.IO) {
                Hiding.setOn(on)
                HidingWatchService.refresh(context)
            }
            refresh++
        }
    }

    fun setPaused(p: Boolean) {
        paused = p
        scope.launch {
            withContext(Dispatchers.IO) {
                sendHidingAction(context, if (p) Hiding.ACTION_RESTORE_HIDING else Hiding.ACTION_RESUME_HIDING)
            }
            delay(400)
            refresh++
        }
    }

    val hidingOn = rows.any { it.enabled }
    val hiddenCount = rows.filter { it.enabled }.sumOf { it.listed }
    val tone = if (!hidingOn) ProtoTone.OFF else if (paused) ProtoTone.WARN else ProtoTone.OK
    val heroTitle = stringResource(if (!hidingOn) R.string.proto_hiding_off else if (paused) R.string.proto_hiding_paused else R.string.proto_hiding_on)
    val heroPlain = if (!hidingOn) stringResource(R.string.proto_hiding_off_plain)
    else if (paused) stringResource(R.string.proto_hiding_paused_plain)
    else stringResource(R.string.proto_hiding_on_plain, hiddenCountText(hiddenCount, listedApps))

    val restoreLabel = stringResource(R.string.proto_hiding_restore_now)
    val resumeLabel = stringResource(R.string.hiding_resume)
    val heroActions: List<ProtoAction> = if (!hidingOn) emptyList() else listOf(
        if (paused) ProtoAction(resumeLabel, ProtoIcons.play, ProtoBtnKind.PRIMARY, enabled = running) { setPaused(false) }
        else ProtoAction(restoreLabel, ProtoIcons.restart, ProtoBtnKind.TONAL, enabled = running) { setPaused(true) }
    )
    // Bento and Apple keep the actions in the hero; One UI and Expressive float them.
    val floating = design == Design.ONEUI || design == Design.EXPRESSIVE

    ProtoFeatureTheme(LocalDesignColors.current.hide, LocalDesignColors.current.hideSoft) {
    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text(stringResource(R.string.tab_hiding)) },
            windowInsets = watchTopAppBarInsets(),
            navigationIcon = {
                if (onBack != null) {
                    IconButton(onClick = onBack) {
                        Icon(ProtoIcons.back, contentDescription = null)
                    }
                }
            }
        )

        Box(Modifier.fillMaxWidth().weight(1f)) {
            val listState = rememberLazyListState()
            LaunchedEffect(running) { if (!running) listState.scrollToItem(0) }
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = bottomPadding + if (floating) protoFloatActionsInset(heroActions.size) else 0.dp)
            ) {
                if (!running) item("stopped") {
                    ProtoBlock(bottom = protoStopNoteBottom()) {
                        ProtoStopNote(
                            title = stringResource(R.string.proto_stopped_title),
                            text = stringResource(R.string.proto_stopped_text),
                            startLabel = stringResource(R.string.action_start),
                            onStart = { ShizukuReceiverStarter.start(context, userInitiated = true, reason = "hiding-screen") }
                        )
                    }
                }
                if (design == Design.ONEUI) item("master") {
                    ProtoMasterBar(
                        on = hidingOn,
                        label = stringResource(if (hidingOn) R.string.proto_on else R.string.proto_off),
                        onToggle = { setOn(it) },
                        enabled = running
                    )
                }
                item("hero") {
                    ProtoBlock {
                        ProtoHero(
                            icon = ProtoIcons.hiding,
                            title = heroTitle,
                            plain = heroPlain,
                            tone = tone,
                            accent = LocalDesignColors.current.hide,
                            control = {
                                ExpressiveSwitch(
                                    checked = hidingOn,
                                    onCheckedChange = { setOn(it) },
                                    enabled = running,
                                    onAccent = design == Design.BENTO && hidingOn
                                )
                            },
                            actions = if (floating || heroActions.isEmpty()) null else ({
                                heroActions.forEach { a ->
                                    ProtoButton(
                                        a.label, a.onClick, Modifier.weight(1f), kind = a.kind, icon = a.icon,
                                        enabled = a.enabled, onColor = design == Design.BENTO
                                    )
                                }
                            })
                        )
                    }
                }
                // The notification as it stands: only there while hiding is doing something.
                item("notif") { HidingNotifBlock(running, idle = hidingOn && !paused && listedApps > 0) }
                item("modes") {
                    val hiddenFmt = rows.associate { it.signal to stringResource(R.string.hiding_hidden_count, it.listed) }
                    val disabled = stringResource(R.string.hiding_gate_disabled)
                    val labels = rows.associate { it.signal to stringResource(it.signal.labelRes) }
                    val carries = rows.associate { it.signal to stringResource(R.string.proto_hiding_carries, labels[it.signal]!!.lowercase()) }
                    val modeRows: List<@Composable () -> Unit> = rows.map { row ->
                            {
                                val feature = AppToggleFeature.entries.firstOrNull { it.signal == row.signal }
                                val (icon, name) = row.signal.protoIcon()
                                ProtoRow(
                                    label = labels[row.signal]!!,
                                    plain = if (row.enabled) hiddenFmt[row.signal] else disabled,
                                    lead = { ProtoRowIcon(icon, name) },
                                    below = if (row.carriesSession) ({ ProtoWarnLine(carries[row.signal]!!) }) else null,
                                    onClick = feature?.let { f -> { Detail.of(f)?.let(onOpenDetail) } },
                                ) {
                                    ProtoChevron()
                                    if (design == Design.ONEUI) Box(Modifier.width(1.dp).height(28.dp).background(MaterialTheme.colorScheme.outlineVariant))
                                    ExpressiveSwitch(
                                        checked = row.enabled,
                                        onCheckedChange = { setEnabled(row.signal, it) },
                                        enabled = running
                                    )
                                }
                            }
                        }
                    ProtoGroup(
                        title = stringResource(R.string.proto_hiding_what),
                        plain = stringResource(R.string.proto_hiding_what_plain),
                        rows = modeRows
                    )
                }
                item("check") {
                    val (tested, seeing) = checked
                    ProtoGroup(rows = listOf<@Composable () -> Unit>({
                        ProtoRow(
                            label = stringResource(R.string.hc_title),
                            plain = when {
                                tested == 0 -> stringResource(R.string.hc_entry_plain)
                                seeing == 0 -> stringResource(R.string.hc_entry_clean)
                                else -> pluralStringResource(R.plurals.hc_entry_seen, seeing, seeing)
                            },
                            lead = { ProtoRowIcon(ProtoIcons.hcheck, "hcheck") },
                            onClick = { onOpenDetail(Detail.HIDING_CHECK) },
                        ) { ProtoChevron() }
                    }))
                }
                item("when") {
                    ProtoGroup(
                        title = stringResource(R.string.proto_hiding_when),
                        rows = listOf<@Composable () -> Unit>(
                            {
                                ProtoRow(
                                    label = stringResource(R.string.hiding_restart_on_open),
                                    plain = stringResource(R.string.proto_hiding_restart_plain),
                                    lead = { ProtoRowIcon(ProtoIcons.restart, "restart") },
                                    onClick = if (running) ({
                                        val checked = !restartOnOpen
                                        restartOnOpen = checked
                                        scope.launch {
                                            withContext(Dispatchers.IO) { Hiding.setRestartOnOpen(checked) }
                                            refresh++
                                        }
                                    }) else null,
                                ) {
                                    ExpressiveSwitch(checked = restartOnOpen, onCheckedChange = null, enabled = running)
                                }
                            },
                            {
                                ProtoRow(
                                    label = stringResource(R.string.proto_hiding_drop_computers),
                                    plain = stringResource(R.string.proto_hiding_drop_computers_plain),
                                    lead = { ProtoRowIcon(ProtoIcons.display, "computer") },
                                    onClick = if (running) ({
                                        val checked = !dropComputers
                                        dropComputers = checked
                                        scope.launch {
                                            withContext(Dispatchers.IO) { Hiding.setDropComputers(checked) }
                                            refresh++
                                        }
                                    }) else null,
                                ) {
                                    ExpressiveSwitch(checked = dropComputers, onCheckedChange = null, enabled = running)
                                }
                            },
                            {
                                ProtoRow(
                                    label = stringResource(R.string.hiding_grace),
                                    plain = stringResource(R.string.proto_hiding_grace_plain),
                                    lead = { ProtoRowIcon(ProtoIcons.grace, "grace") },
                                    onClick = { onOpenDetail(Detail.HIDING_GRACE) },
                                ) {
                                    ProtoValue(if (maxGrace > 0) stringResource(R.string.hiding_grace_minutes, maxGrace) else stringResource(R.string.hiding_grace_off))
                                    ProtoChevron()
                                }
                            },
                        )
                    )
                }
            }

            if (floating) ProtoFloatActions(heroActions, bottomPadding)
        }
    }
    }
}

/**
 * The hiding notification as it stands, drawn in the page: the live grace (ring, bar, Start now
 * and +1 min) while an app is holding, else the idle "watching" card when [idle], else nothing.
 * Read once a second from the watch in this process, as the notification itself is.
 */
@Composable
internal fun HidingNotifBlock(running: Boolean, idle: Boolean, inBlock: Boolean = true) {
    val context = LocalContext.current
    var graceApp by remember { mutableStateOf<String?>(null) }
    var graceLeft by remember { mutableLongStateOf(0L) }
    var graceTotal by remember { mutableLongStateOf(0L) }
    LaunchedEffect(Unit) {
        while (true) {
            val pkg = Hiding.graceAppName()
            val left = Hiding.graceRemainingMillis()
            if (pkg != null && left > 0L) {
                val label = runCatching {
                    val pm = context.packageManager
                    pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString()
                }.getOrDefault(pkg)
                if (label != graceApp) { graceApp = label; graceTotal = 0L }
                graceTotal = maxOf(graceTotal, Hiding.graceMinutesFor(pkg) * 60_000L, left)
                graceLeft = left
            } else {
                graceApp = null; graceLeft = 0L
            }
            delay(1_000L)
        }
    }
    val app = graceApp
    if (app == null && !idle) return
    // Home's list already gives its rows their side inset and gap, so there the card stands alone.
    val wrap: @Composable (@Composable () -> Unit) -> Unit =
        if (inBlock) { body -> ProtoBlock { body() } } else { body -> body() }
    wrap {
        if (app != null) ProtoNotifCard(
            channel = stringResource(R.string.proto_hiding_channel),
            title = stringResource(R.string.hiding_grace_notification_title, app),
            text = stringResource(R.string.hiding_grace_notification_text),
            remainingMillis = graceLeft,
            totalMillis = graceTotal,
            actions = listOf(
                stringResource(R.string.hiding_grace_start_now) to { sendHidingAction(context, Hiding.ACTION_GRACE_START_NOW) },
                stringResource(R.string.hiding_grace_extend) to { sendHidingAction(context, Hiding.ACTION_GRACE_EXTEND) },
            ),
            // One UI, Apple and Expressive keep them live when stopped, as the prototype does:
            // both work without the server.
            actionsEnabled = running || LocalDesign.current != Design.BENTO
        ) else ProtoNotifCard(
            channel = stringResource(R.string.proto_hiding_channel),
            title = stringResource(R.string.hiding_notification_idle_title),
            text = stringResource(R.string.hiding_notification_watching),
            nowLabel = stringResource(R.string.proto_now)
        )
    }
}

/** "3 settings hidden across 1 app", on the Hiding page and on Home. */
@Composable
internal fun hiddenCountText(settings: Int, apps: Int): String = stringResource(
    R.string.proto_hiding_count,
    pluralStringResource(R.plurals.proto_hiding_count_settings, settings, settings),
    pluralStringResource(R.plurals.proto_hiding_count_apps, apps, apps)
)
