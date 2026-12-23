package moe.shizuku.manager.ui.screen

import android.widget.Toast
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.ui.Alignment
import moe.shizuku.manager.ui.component.ScrollToTopButton
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import moe.shizuku.manager.R
import moe.shizuku.manager.ui.component.protoFloatActionsInset
import moe.shizuku.manager.ui.component.ProtoAction
import moe.shizuku.manager.ui.component.ProtoFloatActions
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Box
import moe.shizuku.manager.ShizukuSettings
import moe.shizuku.manager.manage.NetworkMode
import moe.shizuku.manager.manage.NetworkModeControl
import moe.shizuku.manager.manage.NetworkModeCycle
import moe.shizuku.manager.manage.NetworkModePrefs
import moe.shizuku.manager.manage.TargetSim
import moe.shizuku.manager.manage.descriptionRes
import moe.shizuku.manager.manage.labelRes
import moe.shizuku.manager.receiver.ShizukuReceiverStarter
import moe.shizuku.manager.ui.component.ExpressiveSwitch
import moe.shizuku.manager.ui.component.ProtoBlock
import moe.shizuku.manager.ui.component.ProtoBtnKind
import moe.shizuku.manager.ui.component.ProtoButton
import moe.shizuku.manager.ui.component.ProtoChevron
import moe.shizuku.manager.ui.component.ProtoGroup
import moe.shizuku.manager.ui.component.ProtoGroupFoot
import moe.shizuku.manager.ui.component.ProtoHero
import moe.shizuku.manager.ui.component.ProtoIcons
import moe.shizuku.manager.ui.component.ProtoMenuSection
import moe.shizuku.manager.ui.component.ProtoMenuSheet
import moe.shizuku.manager.ui.component.ProtoNote
import moe.shizuku.manager.ui.component.ProtoRow
import moe.shizuku.manager.ui.component.ProtoRowIcon
import moe.shizuku.manager.ui.component.ProtoStopNote
import moe.shizuku.manager.ui.component.ProtoTone
import moe.shizuku.manager.ui.component.ProtoToolButton
import moe.shizuku.manager.ui.component.TopAppBar
import moe.shizuku.manager.ui.component.protoStopNoteBottom
import moe.shizuku.manager.ui.theme.Design
import moe.shizuku.manager.ui.theme.LocalDesign
import moe.shizuku.manager.utils.ShizukuStateMachine

/**
 * Network mode (upstream d3ec5960, a port of NetToggle by Dhangofa), drawn in our four designs
 * from the prototype `netmode`: the mode in force with a button naming the next one, a one-off
 * Choose sheet, the tile cycle, the target SIM and what a tile tap does.
 */
@Composable
fun NetworkModeScreen(bottomPadding: Dp, onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val design = LocalDesign.current

    var version by remember { mutableIntStateOf(0) }
    var firstResume by remember { mutableStateOf(true) }
    var snap by remember { mutableStateOf<NmSnapshot?>(null) }
    var busy by remember { mutableStateOf(false) }
    var applyFailed by remember { mutableStateOf(false) }
    var choose by remember { mutableStateOf(false) }
    var confirm by remember { mutableStateOf<NetworkMode?>(null) }
    var cycle by remember { mutableStateOf(NetworkModePrefs.cycle()) }
    var target by remember { mutableStateOf(NetworkModePrefs.target()) }
    var ask by remember { mutableStateOf(ShizukuSettings.getNetworkModeTileAsk()) }
    val radio = remember { hasMobileRadio(context) }

    var running by remember { mutableStateOf(ShizukuStateMachine.isRunning()) }
    DisposableEffect(Unit) {
        val listener: (ShizukuStateMachine.State) -> Unit = { running = it == ShizukuStateMachine.State.RUNNING; version++ }
        ShizukuStateMachine.addListener(listener)
        onDispose { ShizukuStateMachine.removeListener(listener) }
    }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { if (firstResume) firstResume = false else version++ }
    LaunchedEffect(version, target) {
        if (radio) snap = withContext(Dispatchers.IO) { NmSnapshot.read(context.applicationContext) }
    }

    fun toast(text: String) = Toast.makeText(context, text, Toast.LENGTH_SHORT).show()

    fun apply(mode: NetworkMode) {
        choose = false; confirm = null
        val s = snap
        if (!running || s == null || !s.ready) { toast(context.getString(R.string.network_mode_shizuku_unavailable)); return }
        if (!s.hasSims) {
            toast(context.getString(if (s.target == TargetSim.BOTH) R.string.network_mode_both_sims_required else R.string.network_mode_no_sim)); return
        }
        if (busy) return
        busy = true; applyFailed = false
        scope.launch {
            val outcome = withContext(Dispatchers.IO) { NetworkModeControl.applyMode(context.applicationContext, mode, s.target) }
            busy = false
            when (outcome) {
                NetworkModeControl.ApplyOutcome.SUCCESS -> toast(context.getString(R.string.network_mode_switched, context.getString(mode.labelRes())))
                NetworkModeControl.ApplyOutcome.SHIZUKU_UNAVAILABLE -> toast(context.getString(R.string.network_mode_shizuku_unavailable))
                NetworkModeControl.ApplyOutcome.NO_SIM -> toast(context.getString(R.string.network_mode_no_sim))
                NetworkModeControl.ApplyOutcome.FAILED -> { applyFailed = true; toast(context.getString(R.string.network_mode_apply_failed)) }
            }
            version++
        }
    }

    fun pick(mode: NetworkMode) { if (mode.isOnly) { choose = false; confirm = mode } else apply(mode) }

    fun setCycle(mode: NetworkMode, on: Boolean) {
        val r = NetworkModeCycle.setSelected(cycle, mode, on)
        when (r.change) {
            NetworkModeCycle.Change.MINIMUM_REACHED -> toast(context.getString(R.string.network_mode_min_modes))
            NetworkModeCycle.Change.MAXIMUM_REACHED -> toast(context.getString(R.string.network_mode_max_modes))
            else -> { cycle = r.cycle; NetworkModePrefs.saveCycle(r.cycle); NetworkModeControl.updateTile(context) }
        }
    }

    fun setTarget(t: TargetSim) {
        if (busy || t == target) return
        target = t; applyFailed = false; NetworkModePrefs.saveTarget(t); NetworkModeControl.updateTile(context)
    }

    val s = snap
    val loading = radio && running && (s == null || s.target != target)
    val cur = s?.mode?.takeIf { running && !loading }
    val canAct = running && s != null && s.ready && s.hasSims && !busy && !loading

    // One UI and Expressive lift the Switch button out of the card (`.ou-acts` / `.mx-fab`).
    val floatActs = design == Design.ONEUI || design == Design.EXPRESSIVE
    val showFloat = floatActs && radio && running && s != null && !loading

    Column(Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text(stringResource(R.string.tab_network_mode)) },
            windowInsets = watchTopAppBarInsets(),
            navigationIcon = { IconButton(onClick = onBack) { Icon(ProtoIcons.back, contentDescription = null) } },
            actions = {
                if (radio) ProtoToolButton(ProtoIcons.refresh, stringResource(R.string.network_mode_refresh), {
                    version++; toast(context.getString(R.string.network_mode_refreshed))
                })
            }
        )
        val listState = rememberLazyListState()
        Box(Modifier.fillMaxWidth().weight(1f)) {
        LazyColumn(
            Modifier.fillMaxSize(),
            state = listState,
            contentPadding = PaddingValues(
                top = if (design == Design.APPLE) 8.dp else 4.dp,
                bottom = bottomPadding + 16.dp + if (showFloat) protoFloatActionsInset(1) else 0.dp
            )
        ) {
            if (!radio) {
                item("nophone") {
                    ProtoBlock {
                        ProtoNote(
                            stringResource(R.string.network_mode_no_radio_plain),
                            title = stringResource(R.string.network_mode_no_radio_title), icon = ProtoIcons.warn
                        )
                    }
                }
                return@LazyColumn
            }
            if (!running) item("stopped") {
                ProtoBlock(bottom = protoStopNoteBottom()) {
                    ProtoStopNote(
                        title = stringResource(R.string.proto_stopped_title),
                        text = stringResource(R.string.proto_stopped_text),
                        startLabel = stringResource(R.string.action_start),
                        onStart = { ShizukuReceiverStarter.start(context, userInitiated = true, reason = "network-mode") }
                    )
                }
            }
            item("hero") { ProtoBlock { NmHero(s, running, loading, busy, cur, canAct, inlineAction = !floatActs) { s?.let { apply(nmNext(it)) } } } }
            if (applyFailed && s != null) item("failed") {
                ProtoBlock {
                    val where = nmWhere(context, s)
                    ProtoNote(
                        if (cur != null) stringResource(R.string.network_mode_failed_plain, where, stringResource(cur.labelRes()))
                        else stringResource(R.string.network_mode_failed_plain_unknown, where),
                        title = stringResource(R.string.network_mode_failed_title), icon = ProtoIcons.warn,
                        actions = {
                            ProtoButton(
                                stringResource(R.string.network_mode_try_again), { apply(nmNext(s)) },
                                kind = ProtoBtnKind.TONAL, icon = ProtoIcons.refresh, small = true, enabled = canAct
                            )
                        }
                    )
                }
            }
            item("choose") {
                val blocked = stringResource(if (running) R.string.network_mode_choose_blocked else R.string.network_mode_shizuku_unavailable)
                ProtoGroup(rows = listOf({
                    ProtoRow(
                        label = stringResource(R.string.network_mode_choose), plain = stringResource(R.string.network_mode_choose_plain),
                        lead = { ProtoRowIcon(ProtoIcons.list, "list") },
                        onClick = { if (canAct) choose = true else toast(blocked) }
                    ) { ProtoChevron() }
                }))
            }
            item("note") { ProtoBlock { ProtoNote(stringResource(R.string.network_mode_note)) } }
            item("cycle") {
                val now = stringResource(R.string.network_mode_now)
                ProtoGroup(
                    title = stringResource(R.string.network_mode_cycle),
                    plain = stringResource(R.string.network_mode_cycle_plain),
                    rows = NM_ORDER.map { m ->
                        {
                            val on = m in cycle
                            ProtoRow(
                                label = stringResource(m.labelRes()), plain = stringResource(m.descriptionRes()),
                                badge = if (m == cur) now else null,
                                onClick = if (busy) null else ({ setCycle(m, !on) })
                            ) { ExpressiveSwitch(checked = on, onCheckedChange = { setCycle(m, it) }, enabled = !busy) }
                        }
                    }
                )
            }
            item("target") {
                val unknown = stringResource(R.string.network_mode_mode_unknown)
                val dataWord = stringResource(R.string.network_mode_sim_data)
                val empty = stringResource(R.string.network_mode_sim_empty)
                fun simPlain(slot: NmSlot?): String {
                    if (slot == null) return empty
                    val modeText = if (running && slot.mode != NetworkMode.UNKNOWN) context.getString(slot.mode.labelRes()) else unknown
                    return listOfNotNull(slot.name, if (slot.data) dataWord else null, modeText).joinToString(" · ")
                }
                val dataSim = s?.dataSlot
                ProtoGroup(
                    title = stringResource(R.string.network_mode_target_sim),
                    plain = stringResource(R.string.network_mode_target_plain),
                    rows = listOf(
                        {
                            ProtoRow(
                                label = stringResource(R.string.network_mode_target_auto),
                                plain = if (dataSim != null) stringResource(R.string.network_mode_target_auto_now, slotName(context, dataSim))
                                else stringResource(R.string.network_mode_target_auto_summary),
                                lead = { PdRadio(target == TargetSim.AUTO) }, onClick = { setTarget(TargetSim.AUTO) }
                            )
                        },
                        {
                            ProtoRow(
                                label = stringResource(R.string.network_mode_target_sim_1), plain = simPlain(s?.slots?.getOrNull(0)),
                                lead = { PdRadio(target == TargetSim.SIM_1) }, onClick = { setTarget(TargetSim.SIM_1) }
                            )
                        },
                        {
                            ProtoRow(
                                label = stringResource(R.string.network_mode_target_sim_2), plain = simPlain(s?.slots?.getOrNull(1)),
                                lead = { PdRadio(target == TargetSim.SIM_2) }, onClick = { setTarget(TargetSim.SIM_2) }
                            )
                        },
                        {
                            ProtoRow(
                                label = stringResource(R.string.network_mode_target_both), plain = stringResource(R.string.network_mode_target_both_summary),
                                lead = { PdRadio(target == TargetSim.BOTH) }, onClick = { setTarget(TargetSim.BOTH) }
                            )
                        },
                    )
                )
            }
            item("tap") {
                ProtoGroup(
                    title = stringResource(R.string.network_mode_tap_title),
                    rows = listOf(
                        {
                            ProtoRow(
                                label = stringResource(R.string.network_mode_tap_next), plain = stringResource(R.string.network_mode_tap_next_plain),
                                lead = { PdRadio(!ask) }, onClick = { ask = false; ShizukuSettings.setNetworkModeTileAsk(false) }
                            )
                        },
                        {
                            ProtoRow(
                                label = stringResource(R.string.network_mode_tap_ask), plain = stringResource(R.string.network_mode_tap_ask_plain),
                                lead = { PdRadio(ask) }, onClick = { ask = true; ShizukuSettings.setNetworkModeTileAsk(true) }
                            )
                        },
                    )
                )
            }
            item("foot") { ProtoGroupFoot(stringResource(R.string.network_mode_foot)) }
        }
        if (showFloat && s != null) ProtoFloatActions(
            actions = listOf(
                ProtoAction(nmButtonLabel(s, busy, cur), ProtoIcons.refresh, ProtoBtnKind.PRIMARY, enabled = canAct) { apply(nmNext(s)) }
            ),
            bottomPadding = bottomPadding
        )
        ScrollToTopButton(listState, bottomPadding, Modifier.align(Alignment.BottomEnd), extraBottom = if (showFloat) protoFloatActionsInset(1) else 0.dp)
        }
    }

    if (choose && s != null) ProtoMenuSheet(
        title = stringResource(R.string.network_mode_choose),
        plain = stringResource(R.string.network_mode_choose_sheet_plain, nmWhere(context, s)),
        doneLabel = stringResource(android.R.string.cancel),
        onDismiss = { choose = false }
    ) {
        ProtoMenuSection { NmModeRows(cur, null) { pick(it) } }
    }
    confirm?.let { m -> NmConfirm(m, onConfirm = { apply(m) }, onDismiss = { confirm = null }) }
}

@Composable
private fun NmHero(
    s: NmSnapshot?, running: Boolean, loading: Boolean, busy: Boolean, cur: NetworkMode?, canAct: Boolean,
    inlineAction: Boolean, onSwitch: () -> Unit,
) {
    val context = LocalContext.current
    val design = LocalDesign.current
    if (!running) {
        ProtoHero(ProtoIcons.netmode, stringResource(R.string.network_mode_unknown_title), stringResource(R.string.network_mode_unknown_plain), tone = ProtoTone.OFF)
        return
    }
    if (loading || s == null) {
        val where = s?.let { nmWhere(context, it) } ?: stringResource(R.string.network_mode_where_sim, 1)
        ProtoHero(ProtoIcons.netmode, stringResource(R.string.network_mode_loading_title), stringResource(R.string.network_mode_loading_plain, where), tone = ProtoTone.OFF)
        return
    }
    val next = nmNext(s)
    val nextLabel = stringResource(next.labelRes())
    val btnLabel = nmButtonLabel(s, busy, cur)
    val tone: ProtoTone
    val title: String
    val plain: String
    when {
        !s.hasSims -> {
            tone = ProtoTone.WARN
            when {
                !s.anySim -> { title = stringResource(R.string.network_mode_nosim_all_title); plain = stringResource(R.string.network_mode_nosim_all_plain) }
                s.target == TargetSim.BOTH -> { title = stringResource(R.string.network_mode_both_needed_title); plain = stringResource(R.string.network_mode_both_needed_plain) }
                else -> {
                    title = stringResource(R.string.network_mode_nosim_slot_title, stringResource(if (s.target == TargetSim.SIM_2) R.string.network_mode_target_sim_2 else R.string.network_mode_target_sim_1))
                    plain = stringResource(R.string.network_mode_nosim_slot_plain)
                }
            }
        }
        cur == null && s.differ -> {
            tone = ProtoTone.WARN
            title = stringResource(R.string.network_mode_differ_title)
            plain = stringResource(R.string.network_mode_differ_plain, stringResource(s.slots[0]!!.mode.labelRes()), stringResource(s.slots[1]!!.mode.labelRes()), nextLabel)
        }
        cur == null -> {
            tone = ProtoTone.WARN
            title = stringResource(R.string.network_mode_readfail_title)
            plain = stringResource(R.string.network_mode_readfail_plain, nmWhere(context, s), nextLabel)
        }
        else -> {
            tone = ProtoTone.OK
            title = stringResource(cur.labelRes())
            plain = stringResource(
                if (s.target == TargetSim.AUTO) R.string.network_mode_hero_on_auto else R.string.network_mode_hero_on,
                stringResource(cur.descriptionRes()), nmWhere(context, s)
            )
        }
    }
    ProtoHero(
        ProtoIcons.netmode, title, plain, tone = tone,
        actions = if (!inlineAction) null else ({
            ProtoButton(
                btnLabel, onSwitch, Modifier.weight(1f), kind = ProtoBtnKind.PRIMARY, icon = ProtoIcons.refresh,
                enabled = canAct, onColor = design == Design.BENTO && tone == ProtoTone.OK
            )
        })
    )
}

/** "Switch to Preferred 4G", "Set Preferred 5G" or "Switching…": the hero's or the floating button's label. */
@Composable
private fun nmButtonLabel(s: NmSnapshot, busy: Boolean, cur: NetworkMode?): String {
    val nextLabel = stringResource(nmNext(s).labelRes())
    return when {
        busy -> stringResource(R.string.network_mode_switching)
        cur != null -> stringResource(R.string.network_mode_switch_to, nextLabel)
        else -> stringResource(R.string.network_mode_set, nextLabel)
    }
}
