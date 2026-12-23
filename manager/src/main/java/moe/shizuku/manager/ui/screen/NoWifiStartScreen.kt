package moe.shizuku.manager.ui.screen

import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import moe.shizuku.manager.BuildConfig
import moe.shizuku.manager.R
import moe.shizuku.manager.ShizukuSettings
import moe.shizuku.manager.receiver.ShizukuReceiverStarter
import moe.shizuku.manager.start.AdbPortPersistence
import moe.shizuku.manager.start.ClientWifi
import moe.shizuku.manager.start.NoWifiLive
import moe.shizuku.manager.start.NoWifiPhase
import moe.shizuku.manager.start.NoWifiStart
import moe.shizuku.manager.start.cancelStart
import moe.shizuku.manager.start.hasPermission
import moe.shizuku.manager.start.hasWriteSecureSettings
import moe.shizuku.manager.start.isPermissionPermanentlyDenied
import moe.shizuku.manager.start.localHotspotPermission
import moe.shizuku.manager.start.localNetworkPermission
import moe.shizuku.manager.start.openAppSettings
import moe.shizuku.manager.start.setNoWifiStart
import moe.shizuku.manager.ui.DebugNav
import moe.shizuku.manager.ui.Detail
import moe.shizuku.manager.ui.component.AppToast
import moe.shizuku.manager.ui.component.ExpressiveSwitch
import moe.shizuku.manager.ui.component.LocalAppJump
import moe.shizuku.manager.ui.component.ProtoAction
import moe.shizuku.manager.ui.component.ProtoBlock
import moe.shizuku.manager.ui.component.ProtoBtnKind
import moe.shizuku.manager.ui.component.ProtoButton
import moe.shizuku.manager.ui.component.ProtoChevron
import moe.shizuku.manager.ui.component.ProtoFloatActions
import moe.shizuku.manager.ui.component.ProtoNotifCard
import moe.shizuku.manager.ui.component.ProtoGroup
import moe.shizuku.manager.ui.component.ProtoHero
import moe.shizuku.manager.ui.component.ProtoIcons
import moe.shizuku.manager.ui.component.ProtoMasterBar
import moe.shizuku.manager.ui.component.ProtoNote
import moe.shizuku.manager.ui.component.ProtoRow
import moe.shizuku.manager.ui.component.ProtoRowIcon
import moe.shizuku.manager.ui.component.ProtoTone
import moe.shizuku.manager.ui.component.ProtoValue
import moe.shizuku.manager.ui.component.ScrollToTopButton
import moe.shizuku.manager.ui.component.TopAppBar
import moe.shizuku.manager.ui.component.protoFloatActionsInset
import moe.shizuku.manager.ui.theme.Design
import moe.shizuku.manager.ui.theme.LocalDesign
import moe.shizuku.manager.ui.theme.LocalDesignColors
import moe.shizuku.manager.utils.Diag
import moe.shizuku.manager.utils.EnvironmentUtils
import moe.shizuku.manager.utils.ShizukuStateMachine

/** The Settings tab in the pager (ShizukuApp `tabs`), where the settings this page changes live. */
private const val SETTINGS_TAB = 4

/** Debug-only page seeds (`--es nowifi STATE`); the `home-*` seeds are Home's. */
internal val NOWIFI_PAGE_SEEDS = setOf(
    "nowifi", "off", "enable", "nowss", "perm", "starting", "fallback", "ok", "rejected", "gaveup", "a17", "displace", "old"
)

/** The debug seed asked for, when this is a debug build; null otherwise. */
internal fun noWifiSeed(): String? = if (BuildConfig.DEBUG) DebugNav.noWifi else null

private enum class NwDialog { ENABLE, PERM }

/** A fake state for a capture. Null fields read the real value. */
private data class NwSeed(
    val live: NoWifiLive = NoWifiLive(),
    val on: Boolean = true,
    val wss: Boolean = true,
    val perm: Boolean = true,
    val sdk: Int = 35,
    val running: Boolean? = null,
    val displaces: Boolean = false,
    val dialog: NwDialog? = null,
)

private fun nwSeed(s: String): NwSeed? = when (s) {
    "nowifi" -> NwSeed()
    "off" -> NwSeed(on = false)
    "enable" -> NwSeed(on = false, dialog = NwDialog.ENABLE)
    "nowss" -> NwSeed(on = false, wss = false)
    "perm" -> NwSeed(running = false, perm = false, dialog = NwDialog.PERM)
    "starting" -> NwSeed(NoWifiLive(NoWifiPhase.STARTING, attempt = 1, step = 2), running = false)
    "fallback" -> NwSeed(NoWifiLive(NoWifiPhase.FALLBACK, attempt = 3, step = 3), running = false)
    "ok" -> NwSeed(NoWifiLive(NoWifiPhase.OK, step = 3), running = true)
    "rejected" -> NwSeed(NoWifiLive(NoWifiPhase.REJECTED, step = 3), running = false)
    "gaveup" -> NwSeed(NoWifiLive(NoWifiPhase.GAVE_UP, attempt = 3, step = 3), running = false)
    "a17" -> NwSeed(sdk = 37)
    "displace" -> NwSeed(NoWifiLive(NoWifiPhase.OK, step = 3, displaced = true), running = true, displaces = true)
    "old" -> NwSeed(sdk = 29)
    else -> null
}

/** The log lines a seed shows, as a real start of that state writes them. */
private fun nwSeedLog(live: NoWifiLive, a17: Boolean, displaces: Boolean): List<Diag.Entry> {
    val t0 = System.currentTimeMillis() - 8_000L
    val out = mutableListOf<Diag.Entry>()
    fun add(dt: Long, level: Char, msg: String) = out.add(Diag.Entry(t0 + dt, level, "Start", msg))
    if (a17) {
        add(0, 'I', "Start without Wi-Fi: switched USB debugging on for adbd")
        add(1_000, 'I', "connect 127.0.0.1:5555 (classic port)")
    } else {
        add(0, 'I', "forced wireless: adb_wifi_enabled=1 x80 @20ms")
        if (live.step >= 2 || live.phase != NoWifiPhase.STARTING) add(3_000, 'I', "LocalOnlyHotspot up, mdns _adb-tls-connect")
        if (displaces) add(3_000, 'W', "hotspot displaced the Wi-Fi client")
    }
    when (live.phase) {
        NoWifiPhase.OK -> {
            add(8_000, 'I', "shizuku_server started uid=2000")
            add(8_000, 'I', if (a17) "adb_enabled kept on, server up" else "LocalOnlyHotspot closed")
        }
        NoWifiPhase.REJECTED -> {
            add(5_000, 'E', "connect 192.168.49.1:37215: key rejected (pairing)")
            add(5_000, 'I', "no retry: pairing rejected")
        }
        NoWifiPhase.FALLBACK, NoWifiPhase.GAVE_UP -> {
            add(6_000, 'W', "Forced wireless start failed (attempt 3 of 3)")
            add(6_000, 'I', "falling back to normal Wireless debugging")
            if (live.phase == NoWifiPhase.GAVE_UP) add(7_000, 'E', "start failed: no Wi-Fi network")
        }
        else -> Unit
    }
    return out
}

/**
 * Whether a start without Wi-Fi goes over the classic ADB port here (upstream b866e1ac): Android 17,
 * or a phone whose radio drops Wi-Fi for a hotspot or whose SELinux is not enforced. Turning the
 * setting on then also turns on TCP mode.
 */
@Composable
internal fun classicPortFallbackState(): State<Boolean> {
    val context = LocalContext.current
    return produceState(initialValue = EnvironmentUtils.isAdbWifiOverhauled()) {
        if (!value) value = withContext(Dispatchers.IO) { runCatching { AdbPortPersistence.needsClassicPortFallback(context) }.getOrDefault(false) }
    }
}

/** Upstream ab2f18ff's option of Wireless debugging, on a page of its own (feature #8). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NoWifiStartScreen(bottomPadding: Dp, onBack: () -> Unit, onOpenDetail: (Detail) -> Unit) {
    val context = LocalContext.current
    val design = LocalDesign.current
    val jump = LocalAppJump.current

    val seedKey = noWifiSeed()?.takeIf { it in NOWIFI_PAGE_SEEDS }
    val seed = remember(seedKey) { seedKey?.let(::nwSeed) }
    // The seed lasts while the page is open; opening it again later shows the real values.
    DisposableEffect(Unit) { onDispose { if (BuildConfig.DEBUG && DebugNav.noWifi in NOWIFI_PAGE_SEEDS) DebugNav.noWifi = null } }

    var refresh by remember { mutableIntStateOf(0) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { refresh++ }

    val machine by ShizukuStateMachine.asFlow().collectAsState(initial = ShizukuStateMachine.get())
    val realLive by NoWifiStart.live.collectAsState()
    val classicReal by classicPortFallbackState()
    val displacesReal by produceState(initialValue = false, refresh) {
        value = withContext(Dispatchers.IO) { runCatching { ClientWifi.hotspotDisplacesClient(context) == true }.getOrDefault(false) }
    }

    var seedOn by remember(seed) { mutableStateOf(seed?.on ?: false) }
    var dialog by remember(seed) { mutableStateOf(seed?.dialog) }

    val sdk = seed?.sdk ?: Build.VERSION.SDK_INT
    val a17 = if (seed != null) sdk >= 37 else EnvironmentUtils.isAdbWifiOverhauled()
    val classic = if (seed != null) a17 else classicReal
    val live = seed?.live ?: realLive
    val running = seed?.running ?: (machine == ShizukuStateMachine.State.RUNNING)
    val displaces = seed?.displaces ?: displacesReal

    // Read again on every resume and after every change made here.
    val on = if (seed != null) seedOn else remember(refresh) { ShizukuSettings.getForceWirelessDebugging() }
    val wss = seed?.wss ?: remember(refresh) { context.hasWriteSecureSettings() }
    val hotspotPerm = localHotspotPermission()
    val netPerm = localNetworkPermission()
    val nearbyOk = seed?.perm ?: remember(refresh) { hotspotPerm == null || context.hasPermission(hotspotPerm) }
    val localOk = seed?.perm ?: remember(refresh) { netPerm == null || context.hasPermission(netPerm) }
    val waitWifi = if (seed != null) !seedOn else remember(refresh) { ShizukuSettings.getWaitForWifi() }
    val autoDisable = if (seed != null) !seedOn else remember(refresh) { ShizukuSettings.getAutoDisableWirelessDebugging() }
    val tcpMode = if (seed != null) seedOn && classic else remember(refresh) { ShizukuSettings.getTcpMode() }
    val pairingNeeded = if (seed != null) false else remember(refresh) { ShizukuSettings.getPairingNeeded() }
    val tcpPort = remember(refresh) { ShizukuSettings.getTcpPort() }
    val release = if (seed != null) (if (sdk >= 37) "17" else if (sdk < 30) "10" else "15") else Build.VERSION.RELEASE

    val busy = live.busy
    val phase = live.phase

    fun toast(res: Int) = AppToast.makeText(context, res, Toast.LENGTH_SHORT).show()

    fun flip(checked: Boolean) {
        if (busy) return toast(R.string.nw_toast_busy)
        if (!checked) {
            if (seed != null) seedOn = false else setNoWifiStart(false, classic)
            refresh++
            toast(R.string.nw_toast_off)
        } else {
            dialog = NwDialog.ENABLE
        }
    }

    fun turnOn() {
        dialog = null
        if (!wss) return
        if (seed != null) seedOn = true else setNoWifiStart(true, classic)
        refresh++
        toast(R.string.nw_toast_on)
    }

    fun launchStart() {
        if (seed != null) return
        ShizukuReceiverStarter.start(context, userInitiated = true, startMethod = ShizukuSettings.StartMethod.WIRELESS, reason = "nowifi-page")
    }

    // Android asks before the private hotspot (Nearby devices, 13+) and before local ports (17).
    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { results ->
        refresh++
        val denied = results.filterValues { !it }.keys.firstOrNull { context.isPermissionPermanentlyDenied(it) }
        if (denied != null) {
            AppToast.makeText(context, context.getString(R.string.permissions_open_settings_hint), Toast.LENGTH_LONG).show()
            context.openAppSettings()
            return@rememberLauncherForActivityResult
        }
        launchStart()
    }
    fun missingPerms(): List<String> = listOfNotNull(
        netPerm?.takeIf { !localOk },
        hotspotPerm?.takeIf { !nearbyOk && !a17 }
    )

    fun start() {
        if (running || busy) return
        if (!a17 && !nearbyOk && hotspotPerm != null) { dialog = NwDialog.PERM; return }
        val missing = missingPerms()
        if (seed == null && missing.isNotEmpty()) permLauncher.launch(missing.toTypedArray()) else launchStart()
    }

    fun cancel() {
        if (seed == null) cancelStart(context, "cancelled from Start without Wi-Fi")
        toast(R.string.nw_toast_cancelled)
    }

    fun openSettings() { jump?.openTab?.invoke(SETTINGS_TAB) }

    /* ---------- actions ---------- */

    val startLabel = stringResource(if (a17) R.string.nw_start_a17 else R.string.nw_start)
    val startingLabel = stringResource(R.string.nw_starting_btn)
    val cancelLabel = stringResource(R.string.nw_cancel)
    val stopLabel = stringResource(R.string.nw_stop)
    val pairLabel = stringResource(R.string.nw_pair_again)
    val tryLabel = stringResource(R.string.nw_try_again)
    val usbLabel = stringResource(R.string.nw_start_usb)
    val bad = LocalDesignColors.current.bad
    val old = sdk < 30
    val actions: List<ProtoAction> = if (old) emptyList() else when (phase) {
        // Off: no start action at all (the switch is the way in), as in the prototype.
        NoWifiPhase.IDLE, NoWifiPhase.OK -> if (phase == NoWifiPhase.OK || !on) emptyList() else listOf(
            ProtoAction(startLabel, ProtoIcons.play, ProtoBtnKind.PRIMARY, enabled = on && !running) { start() }
        )
        NoWifiPhase.STARTING -> listOf(
            ProtoAction(startingLabel, null, ProtoBtnKind.PRIMARY, enabled = false, spinner = true) {},
            ProtoAction(cancelLabel, ProtoIcons.x, round = true, iconTint = bad) { cancel() }
        )
        NoWifiPhase.FALLBACK -> listOf(ProtoAction(stopLabel, ProtoIcons.stop, ProtoBtnKind.TONAL) { cancel() })
        NoWifiPhase.REJECTED -> listOf(ProtoAction(pairLabel, ProtoIcons.link, ProtoBtnKind.PRIMARY) { onOpenDetail(Detail.START_METHODS) })
        NoWifiPhase.GAVE_UP -> listOf(
            ProtoAction(tryLabel, ProtoIcons.restart, ProtoBtnKind.PRIMARY, enabled = !running) { start() },
            ProtoAction(usbLabel, ProtoIcons.usb, ProtoBtnKind.TONAL, enabled = !running) {
                if (seed == null) ShizukuReceiverStarter.start(context, userInitiated = true, startMethod = ShizukuSettings.StartMethod.USB, reason = "nowifi-page-usb")
            }
        )
    }
    val floatActs = design == Design.ONEUI || design == Design.EXPRESSIVE
    val inset = if (floatActs) protoFloatActionsInset(actions.size) else 0.dp

    // The real Diag lines of this start, newest last; read again every second while it runs.
    var logTick by remember { mutableIntStateOf(0) }
    LaunchedEffect(busy) { while (busy) { delay(1_000); logTick++ } }
    val logLines = if (seed != null) remember(seed) { nwSeedLog(seed.live, a17, seed.displaces) }
    else remember(live, logTick) {
        if (live.phase == NoWifiPhase.IDLE) emptyList()
        else Diag.entries().filter { it.at >= live.since && it.level != 'D' }.takeLast(40)
    }

    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text(stringResource(R.string.nw_title)) },
            windowInsets = watchTopAppBarInsets(),
            navigationIcon = { IconButton(onClick = onBack) { Icon(ProtoIcons.back, contentDescription = null) } }
        )
        val listState = rememberLazyListState()
        Box(Modifier.fillMaxWidth().weight(1f)) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(), state = listState,
                contentPadding = PaddingValues(top = if (design == Design.APPLE) 8.dp else 4.dp, bottom = bottomPadding + 16.dp + inset)
            ) {
                if (old) {
                    item("hero") {
                        ProtoBlock {
                            ProtoHero(
                                icon = ProtoIcons.wifi, tone = ProtoTone.OFF,
                                title = stringResource(R.string.nw_old_title),
                                plain = stringResource(R.string.nw_old_plain, release)
                            )
                        }
                    }
                    item("old-note") {
                        ProtoBlock {
                            ProtoNote(stringResource(R.string.nw_old_note)) {
                                ProtoButton(stringResource(R.string.nw_methods), { onOpenDetail(Detail.START_METHODS) }, small = true, icon = ProtoIcons.link)
                            }
                        }
                    }
                    return@LazyColumn
                }
                if (!busy) item("master") {
                    ProtoMasterBar(
                        on = on,
                        label = stringResource(if (on) R.string.proto_on else R.string.proto_off),
                        onToggle = ::flip,
                        enabled = wss || on
                    )
                }
                item("hero") {
                    ProtoBlock {
                        val (tone, icon) = when (phase) {
                            NoWifiPhase.IDLE -> (if (on) ProtoTone.OK else ProtoTone.OFF) to ProtoIcons.wifi
                            NoWifiPhase.STARTING -> ProtoTone.OFF to ProtoIcons.wifi
                            NoWifiPhase.FALLBACK, NoWifiPhase.GAVE_UP -> ProtoTone.WARN to ProtoIcons.wifi
                            NoWifiPhase.OK -> ProtoTone.OK to ProtoIcons.bolt
                            NoWifiPhase.REJECTED -> ProtoTone.WARN to ProtoIcons.key
                        }
                        val title = when (phase) {
                            NoWifiPhase.IDLE -> stringResource(if (on) R.string.nw_on_title else R.string.nw_off_title)
                            NoWifiPhase.STARTING -> stringResource(R.string.nw_starting_title)
                            NoWifiPhase.FALLBACK -> stringResource(R.string.nw_fallback_title)
                            NoWifiPhase.OK -> stringResource(R.string.nw_ok_title)
                            NoWifiPhase.REJECTED -> stringResource(R.string.nw_rejected_title)
                            NoWifiPhase.GAVE_UP -> stringResource(R.string.nw_gaveup_title)
                        }
                        val plain = when (phase) {
                            NoWifiPhase.IDLE -> stringResource(
                                if (!on) R.string.nw_off_plain else if (running) R.string.nw_on_running_plain else R.string.nw_on_plain
                            )
                            NoWifiPhase.STARTING -> stringResource(R.string.nw_starting_plain, live.attempt)
                            NoWifiPhase.FALLBACK -> stringResource(R.string.nw_fallback_plain)
                            NoWifiPhase.OK -> stringResource(
                                if (a17) R.string.nw_ok_a17_plain else if (live.displaced) R.string.nw_ok_displaced_plain else R.string.nw_ok_plain
                            )
                            NoWifiPhase.REJECTED -> stringResource(R.string.nw_rejected_plain)
                            NoWifiPhase.GAVE_UP -> stringResource(R.string.nw_gaveup_plain)
                        }
                        ProtoHero(
                            icon = icon, tone = tone, title = title, plain = plain,
                            // Hidden while a start runs: the setting cannot change under it.
                            control = if (busy) null else ({
                                ExpressiveSwitch(checked = on, onCheckedChange = ::flip, enabled = wss || on, onAccent = on)
                            }),
                            actions = if (floatActs || actions.isEmpty()) null else ({ InlineActions(actions) })
                        )
                    }
                }
                if (!wss && !on) item("nowss") {
                    ProtoBlock {
                        ProtoNote(
                            stringResource(R.string.nw_nowss_plain),
                            title = stringResource(R.string.nw_nowss_title), icon = ProtoIcons.lock
                        ) {
                            ProtoButton(stringResource(R.string.nw_methods), { onOpenDetail(Detail.START_METHODS) }, small = true, icon = ProtoIcons.link)
                        }
                    }
                }
                if (displaces && !a17) item("displace") {
                    ProtoBlock {
                        ProtoNote(stringResource(R.string.nw_displace_plain), title = stringResource(R.string.nw_displace_title), icon = ProtoIcons.wifi)
                    }
                }
                if (a17 && phase == NoWifiPhase.IDLE) item("a17") {
                    ProtoBlock {
                        ProtoNote(stringResource(R.string.nw_a17_plain), title = stringResource(R.string.nw_a17_title), icon = ProtoIcons.usb)
                    }
                }
                // `.nw-shade`: the start notification as it shows in the shade, live, with its Stop.
                if (busy) item("shade") {
                    ProtoBlock {
                        Text(
                            stringResource(R.string.nw_shade_title), fontSize = 13.sp, lineHeight = 18.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(start = 4.dp, end = 4.dp, bottom = 6.dp)
                        )
                        val fb = phase == NoWifiPhase.FALLBACK
                        val stepText = stringResource(
                            when (live.step) { 1 -> R.string.nw_shade_step1; 2 -> R.string.nw_shade_step2; else -> R.string.nw_shade_step3 }
                        )
                        ProtoNotifCard(
                            channel = stringResource(R.string.nw_shade_channel),
                            title = stringResource(if (fb) R.string.nw_fallback_title else R.string.nw_shade_starting),
                            text = if (fb) stringResource(R.string.nw_shade_fallback_plain) else stringResource(R.string.nw_shade_attempt, live.attempt, stepText),
                            nowLabel = stringResource(if (fb) R.string.nw_shade_waiting else R.string.nw_shade_now),
                            headIcon = ProtoIcons.bolt,
                            progress = if (fb) 1f else live.step * .3f,
                            actions = listOf(stringResource(R.string.nw_stop) to { cancel() })
                        )
                    }
                }
                item("steps") {
                    val titles = if (a17) listOf(R.string.nw_step1_a17, R.string.nw_step2_a17, R.string.nw_step3_a17)
                        else listOf(R.string.nw_step1, R.string.nw_step2, R.string.nw_step3)
                    val plains = if (a17) listOf(
                        stringResource(R.string.nw_step1_a17_plain),
                        stringResource(R.string.nw_step2_a17_plain, tcpPort),
                        stringResource(R.string.nw_step3_a17_plain)
                    ) else listOf(
                        stringResource(R.string.nw_step1_plain), stringResource(R.string.nw_step2_plain), stringResource(R.string.nw_step3_plain)
                    )
                    val steps = titles.mapIndexed { i, t ->
                        val n = i + 1
                        NwStep(
                            stringResource(t), plains[i],
                            done = phase == NoWifiPhase.OK || (phase == NoWifiPhase.STARTING && live.step > n),
                            active = phase == NoWifiPhase.STARTING && live.step == n
                        )
                    }
                    ProtoGroup(
                        title = stringResource(R.string.nw_steps_title),
                        plain = if (busy) null else stringResource(R.string.nw_steps_plain),
                        rows = listOf({ NwSteps(steps) })
                    )
                }
                if (phase != NoWifiPhase.IDLE) item("log") {
                    ProtoGroup(title = stringResource(R.string.nw_log_title), rows = listOf({ NwLog(logLines) }))
                }
                item("req") {
                    val yes = stringResource(R.string.nw_req_yes)
                    val rows = buildList<@Composable () -> Unit> {
                        add {
                            ProtoRow(
                                stringResource(R.string.nw_req_paired), plain = stringResource(R.string.nw_req_paired_plain),
                                lead = { ProtoRowIcon(ProtoIcons.link, "link") }
                            ) {
                                ProtoValue(
                                    if (phase == NoWifiPhase.REJECTED) stringResource(R.string.nw_req_rejected)
                                    else if (pairingNeeded) stringResource(R.string.nw_req_not_yet) else yes
                                )
                            }
                        }
                        add {
                            ProtoRow(
                                stringResource(R.string.nw_req_wss),
                                plain = stringResource(if (wss) R.string.nw_req_wss_ok_plain else R.string.nw_req_wss_missing_plain),
                                lead = { ProtoRowIcon(ProtoIcons.shield, "shield") }
                            ) { ProtoValue(stringResource(if (wss) R.string.nw_req_granted else R.string.nw_req_missing)) }
                        }
                        if (a17) add {
                            ProtoRow(
                                stringResource(R.string.nw_req_local), plain = stringResource(R.string.nw_req_local_plain),
                                lead = { ProtoRowIcon(ProtoIcons.perm, "perm") }
                            ) { ProtoValue(stringResource(if (localOk) R.string.nw_req_allowed else R.string.nw_req_asks)) }
                        } else if (sdk >= 33) add {
                            ProtoRow(
                                stringResource(R.string.nw_req_nearby), plain = stringResource(R.string.nw_req_nearby_plain),
                                lead = { ProtoRowIcon(ProtoIcons.perm, "perm") }
                            ) { ProtoValue(stringResource(if (nearbyOk) R.string.nw_req_allowed else R.string.nw_req_asks)) }
                        }
                        add {
                            ProtoRow(
                                stringResource(R.string.nw_req_android),
                                plain = stringResource(if (a17) R.string.nw_req_android_a17_plain else R.string.nw_req_android_plain),
                                lead = { ProtoRowIcon(ProtoIcons.phone, "phone") }
                            ) { ProtoValue(release) }
                        }
                    }
                    ProtoGroup(title = stringResource(R.string.nw_req_title), rows = rows)
                }
                item("changes") {
                    val onTxt = stringResource(R.string.proto_on)
                    val offTxt = stringResource(R.string.proto_off)
                    val rows = buildList<@Composable () -> Unit> {
                        add {
                            ProtoRow(
                                stringResource(R.string.nw_chg_wait), plain = stringResource(R.string.nw_chg_wait_plain),
                                lead = { ProtoRowIcon(ProtoIcons.wifi, "wifi") }, onClick = ::openSettings
                            ) { ProtoValue(if (waitWifi) onTxt else offTxt); ProtoChevron() }
                        }
                        add {
                            ProtoRow(
                                stringResource(R.string.nw_chg_auto), plain = stringResource(R.string.nw_chg_auto_plain),
                                lead = { ProtoRowIcon(ProtoIcons.wifi, "wifi") }, onClick = ::openSettings
                            ) { ProtoValue(if (autoDisable) onTxt else offTxt); ProtoChevron() }
                        }
                        if (classic) add {
                            ProtoRow(
                                stringResource(R.string.nw_chg_tcp), plain = stringResource(R.string.nw_chg_tcp_plain),
                                lead = { ProtoRowIcon(ProtoIcons.usb, "usb") }, onClick = ::openSettings
                            ) { ProtoValue(if (tcpMode) onTxt else offTxt); ProtoChevron() }
                        }
                        add {
                            ProtoRow(
                                stringResource(R.string.nw_chg_wifi),
                                plain = stringResource(if (displaces) R.string.nw_chg_wifi_displaced_plain else R.string.nw_chg_wifi_plain),
                                lead = { ProtoRowIcon(ProtoIcons.wifikey, "wifi") }
                            ) { ProtoValue(stringResource(if (displaces) R.string.nw_chg_paused else R.string.nw_chg_untouched)) }
                        }
                        add {
                            ProtoRow(
                                stringResource(R.string.nw_chg_data), plain = stringResource(R.string.nw_chg_data_plain),
                                lead = { ProtoRowIcon(ProtoIcons.web, "web") }
                            ) { ProtoValue(stringResource(R.string.nw_chg_untouched)) }
                        }
                    }
                    ProtoGroup(title = stringResource(R.string.nw_chg_title), foot = stringResource(R.string.nw_chg_foot), rows = rows)
                }
            }
            if (floatActs) ProtoFloatActions(actions = actions, bottomPadding = bottomPadding)
            ScrollToTopButton(listState, bottomPadding, Modifier.align(Alignment.BottomEnd), extraBottom = inset)
        }
    }

    /* ---------- dialogs ---------- */

    when (dialog) {
        NwDialog.ENABLE -> if (!wss) {
            PdDialog(
                title = stringResource(R.string.nw_nowss_title),
                onDismiss = { dialog = null },
                dismissLabel = stringResource(R.string.nw_ok)
            ) { PdDialogText(stringResource(R.string.nw_wss_dialog_plain)) }
        } else {
            PdDialog(
                title = stringResource(R.string.nw_enable_title),
                onDismiss = { dialog = null },
                dismissLabel = stringResource(android.R.string.cancel),
                confirmLabel = stringResource(R.string.nw_enable_ok),
                onConfirm = ::turnOn
            ) {
                PdDialogText(stringResource(R.string.nw_enable_plain))
                val offTxt = stringResource(R.string.proto_off)
                DialogRow(ProtoIcons.wifi, "wifi", stringResource(R.string.nw_chg_wait), offTxt, stringResource(R.string.nw_enable_wait_plain))
                DialogRow(ProtoIcons.wifi, "wifi", stringResource(R.string.nw_chg_auto), offTxt, stringResource(R.string.nw_enable_auto_plain))
                if (classic) DialogRow(
                    ProtoIcons.usb, "usb", stringResource(R.string.nw_chg_tcp), stringResource(R.string.proto_on),
                    stringResource(if (a17) R.string.nw_enable_tcp_plain else R.string.nw_enable_tcp_fallback_plain)
                )
            }
        }
        NwDialog.PERM -> PdDialog(
            title = stringResource(R.string.nw_perm_title),
            onDismiss = { dialog = null },
            dismissLabel = stringResource(android.R.string.cancel),
            confirmLabel = stringResource(R.string.nw_perm_ok),
            onConfirm = {
                dialog = null
                val missing = missingPerms()
                if (seed == null && missing.isNotEmpty()) permLauncher.launch(missing.toTypedArray()) else launchStart()
            }
        ) { PdDialogText(stringResource(R.string.nw_perm_plain)) }
        null -> Unit
    }
}

@Composable
private fun DialogRow(icon: androidx.compose.ui.graphics.vector.ImageVector, name: String, label: String, value: String, plain: String) {
    ProtoRow(label, plain = plain, lead = { ProtoRowIcon(icon, name) }, padding = PaddingValues(vertical = 8.dp)) { ProtoValue(value) }
}

/** Bento and Apple: the hero's own buttons; the cancel X is a round icon button. */
@Composable
private fun RowScope.InlineActions(actions: List<ProtoAction>) {
    actions.forEach { a ->
        if (a.round) {
            val cs = MaterialTheme.colorScheme
            Box(
                Modifier.size(44.dp).clip(CircleShape)
                    .background(cs.primary.copy(alpha = if (cs.background.luminance() < .5f) .2f else .12f))
                    .clickable(onClickLabel = a.label, onClick = a.onClick)
                    .semantics { contentDescription = a.label; role = Role.Button },
                contentAlignment = Alignment.Center
            ) { if (a.icon != null) Icon(a.icon, null, Modifier.size(20.dp), tint = a.iconTint ?: cs.primary) }
        } else {
            ProtoButton(a.label, a.onClick, Modifier.weight(1f), kind = a.kind, icon = a.icon, enabled = a.enabled, spinner = a.spinner)
        }
    }
}

private class NwStep(val title: String, val plain: String, val done: Boolean, val active: Boolean)

/** `.steps` inside a group row: a number, a green tick when done, a turning ring on the step now running. */
@Composable
private fun NwSteps(steps: List<NwStep>) {
    val cs = MaterialTheme.colorScheme
    val done = Color(0xFF34C759)
    // `.steps .sn`: techbg everywhere, Apple's quiet fill, Expressive's primary container.
    val (snBg, snFg) = when (LocalDesign.current) {
        Design.APPLE -> LocalDesignColors.current.pill to cs.onSurface
        Design.EXPRESSIVE -> cs.primaryContainer to cs.onPrimaryContainer
        else -> LocalDesignColors.current.techBackground to cs.onSurface
    }
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        steps.forEachIndexed { i, s ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(
                    Modifier.size(26.dp)
                        .background(if (s.done) done else snBg, CircleShape)
                        .then(if (s.active) Modifier.border(2.dp, cs.primary, CircleShape) else Modifier),
                    contentAlignment = Alignment.Center
                ) {
                    if (s.done) Icon(ProtoIcons.check, null, Modifier.size(15.dp), tint = Color.White)
                    else Text("${i + 1}", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = if (s.active) cs.primary else snFg)
                }
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (s.active) CircularProgressIndicator(Modifier.size(13.dp), color = cs.primary, strokeWidth = 2.dp)
                        Text(
                            s.title, fontSize = 15.sp, fontWeight = FontWeight.Bold, lineHeight = 20.sp,
                            color = if (s.active) cs.primary else cs.onSurface
                        )
                    }
                    Text(s.plain, fontSize = 13.5.sp, lineHeight = 19.sp, color = cs.onSurfaceVariant, modifier = Modifier.padding(top = 2.dp))
                }
            }
        }
    }
}

/** `.logbox`: the log lines of this start. The log is the content here, so it is monospace. */
@Composable
private fun NwLog(lines: List<Diag.Entry>) {
    val cs = MaterialTheme.colorScheme
    val dc = LocalDesignColors.current
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        if (lines.isEmpty()) {
            Text(stringResource(R.string.nw_log_empty), fontSize = 13.5.sp, color = cs.onSurfaceVariant)
        }
        lines.forEach { e ->
            val levelColor = when (e.level) { 'E' -> dc.bad; 'W' -> Color(0xFFE08A00); else -> cs.onSurfaceVariant }
            Text(
                androidx.compose.ui.text.buildAnnotatedString {
                    pushStyle(androidx.compose.ui.text.SpanStyle(color = cs.onSurfaceVariant))
                    append(Diag.stamp(e.at).substringBefore('.'))
                    pop()
                    append(' ')
                    pushStyle(androidx.compose.ui.text.SpanStyle(color = levelColor, fontWeight = FontWeight.Bold))
                    append(e.level)
                    pop()
                    append(' ')
                    pushStyle(androidx.compose.ui.text.SpanStyle(color = cs.onSurfaceVariant))
                    append(e.tag)
                    pop()
                    append(' ')
                    append(e.message)
                },
                fontFamily = FontFamily.Monospace, fontSize = 12.sp, lineHeight = 17.sp, color = cs.onSurface,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
