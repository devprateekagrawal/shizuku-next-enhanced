package moe.shizuku.manager.ui.screen

import moe.shizuku.manager.ui.component.ProtoIcons
import moe.shizuku.manager.ui.component.ProtoBlock
import moe.shizuku.manager.ui.component.ProtoAction
import moe.shizuku.manager.ui.component.ProtoFloatActions
import moe.shizuku.manager.ui.component.protoFloatActionsInset
import moe.shizuku.manager.ui.component.ProtoStopNote
import moe.shizuku.manager.ui.component.protoStopNoteBottom
import moe.shizuku.manager.ui.component.ProtoButton
import moe.shizuku.manager.ui.component.ProtoBtnKind
import moe.shizuku.manager.ui.component.ProtoGroup
import moe.shizuku.manager.ui.component.ProtoGroupHeader
import moe.shizuku.manager.ui.component.ProtoRow
import moe.shizuku.manager.ui.component.ProtoSpace
import moe.shizuku.manager.ui.component.ProtoValue
import moe.shizuku.manager.ui.theme.Design
import moe.shizuku.manager.ui.theme.LocalDesign
import moe.shizuku.manager.ui.theme.LocalWatch
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import moe.shizuku.manager.ui.component.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import moe.shizuku.manager.R
import moe.shizuku.manager.manage.DeviceInfo
import moe.shizuku.manager.ui.component.AppFilterChip
import moe.shizuku.manager.ui.component.CenteredMessage
import moe.shizuku.manager.ui.component.ScrollToTopButton
import moe.shizuku.manager.ui.component.SegmentedCard
import moe.shizuku.manager.ui.component.SegmentedColumn
import moe.shizuku.manager.ui.component.SegmentedListItem
import moe.shizuku.manager.utils.ShizukuStateMachine

/**
 * One screen for what the device is and what it is doing.
 *
 * The battery figures are the reason it exists: they are spread across the battery service, the
 * statistics dump and the fuel gauge, and the apps that show them either ask for permissions an
 * app cannot have or read a sysfs node this device denies even to the shell. This app has the
 * shell, so it can read the one dump that has everything, and it already knows the things a
 * battery app cannot: how Shizuku is running and whether the hiding lists are holding anything.
 *
 * Its own state is a section rather than a separate screen, because the questions come together:
 * a battery that is draining faster than it should is often a server restarting in a loop, and the
 * Shizuku section says so without leaving the page.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DeviceInfoScreen(bottomPadding: Dp, onBack: () -> Unit) {
    var battery by remember { mutableStateOf<DeviceInfo.Battery?>(null) }
    var capacity by remember { mutableStateOf<DeviceInfo.Capacity?>(null) }
    var history by remember { mutableStateOf<List<DeviceInfo.Sample>>(emptyList()) }
    var samsung by remember { mutableStateOf<DeviceInfo.Samsung?>(null) }
    var drain by remember { mutableStateOf<List<Pair<String, Double>>>(emptyList()) }
    var usage by remember { mutableStateOf<DeviceInfo.Usage?>(null) }
    var system by remember { mutableStateOf<DeviceInfo.SystemFacts?>(null) }
    var thermal by remember { mutableStateOf<DeviceInfo.Thermal?>(null) }
    var cpu by remember { mutableStateOf<DeviceInfo.Cpu?>(null) }
    var shizuku by remember { mutableStateOf<DeviceInfo.ShizukuState?>(null) }
    var loading by remember { mutableStateOf(true) }
    var version by remember { mutableIntStateOf(0) }

    LaunchedEffect(version) {
        loading = true
        withContext(Dispatchers.IO) {
            // One pass: the three dumps this screen reads are fetched once and parsed by
            // everything that wants them. Reading them per section turned a second of shell into
            // five.
            val all = DeviceInfo.snapshot()
            battery = all.battery
            samsung = all.samsung
            capacity = all.capacity
            history = all.history
            drain = all.drain
            usage = all.usage
            system = all.system
            thermal = all.thermal
            cpu = all.cpu
            shizuku = all.shizuku
        }
        loading = false
    }

    val oneUi = LocalDesign.current == Design.ONEUI && !LocalWatch.current
    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text(stringResource(R.string.tab_device_info)) },
            windowInsets = watchTopAppBarInsets(),
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(ProtoIcons.back, contentDescription = null)
                }
            },
            actions = {
                // One UI keeps Refresh as the tonal button under the list, as the prototype does.
                if (!oneUi) {
                    IconButton(onClick = { version++ }) {
                        Icon(Icons.Outlined.Refresh, contentDescription = stringResource(R.string.device_refresh))
                    }
                }
            }
        )

        if (loading) {
            CenteredMessage { LoadingIndicator() }
            return@Column
        }

        if (oneUi) {
            DeviceInfoOneUi(
                bottomPadding = bottomPadding,
                battery = battery,
                samsung = samsung,
                usage = usage,
                drain = drain,
                capacity = capacity,
                history = history,
                system = system,
                thermal = thermal,
                cpu = cpu,
                shizuku = shizuku,
                onRefresh = { version++ },
                modifier = Modifier.weight(1f)
            )
            return@Column
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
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
                verticalArrangement = Arrangement.spacedBy(13.dp)
            ) {
            battery?.let { now ->
                item { SectionTitle(stringResource(R.string.device_battery)) }
                item { BatteryHeadline(now) }
                item {
                    SegmentedCard {
                        SegmentedColumn {
                            item {
                                Fact(
                                    stringResource(R.string.device_status),
                                    DeviceInfo.statusText(now.status) +
                                        " · " + DeviceInfo.plugText(now.plugged)
                                )
                            }
                            item {
                                Fact(
                                    stringResource(R.string.device_temperature),
                                    DeviceInfo.celsius(now.temperatureC)
                                )
                            }
                            item {
                                Fact(
                                    stringResource(R.string.device_voltage),
                                    DeviceInfo.volts(now.voltageMv)
                                )
                            }
                            item {
                                Fact(
                                    stringResource(R.string.device_current),
                                    DeviceInfo.amps(now.currentUa)
                                )
                            }
                            item {
                                Fact(
                                    stringResource(R.string.device_current_average),
                                    DeviceInfo.amps(now.currentAverageUa)
                                )
                            }
                            item {
                                Fact(
                                    stringResource(R.string.device_charge_counter),
                                    now.chargeCounterUah
                                        ?.let { "${it / 1000} mAh" } ?: "—"
                                )
                            }
                            item {
                                Fact(
                                    stringResource(R.string.device_technology),
                                    now.technology ?: "—"
                                )
                            }
                            item {
                                Fact(
                                    stringResource(R.string.device_health),
                                    DeviceInfo.healthText(now.health)
                                )
                            }
                            // Only while there is a number to show. On this device both fields sit
                            // at zero until a charge session has been measured, and a row reading
                            // "0 mV" is an empty field pretending to be a reading.
                            now.maxChargingCurrentMa?.takeIf { it > 0 }?.let { value ->
                                item {
                                    Fact(
                                        stringResource(R.string.device_max_charging_current),
                                        "$value mA"
                                    )
                                }
                            }
                            now.maxChargingVoltageMv?.takeIf { it > 0 }?.let { value ->
                                item {
                                    Fact(
                                        stringResource(R.string.device_max_charging_voltage),
                                        "$value mV"
                                    )
                                }
                            }
                        }
                    }
                }

                // Samsung's own figures, which are the only route to a health percentage and a
                // cycle count on this hardware. Shown only when the device keeps them.
                samsung?.let { health ->
                    if (health.present) {
                        item { SectionTitle(stringResource(R.string.device_health_section)) }
                        item {
                            SegmentedCard {
                                SegmentedColumn {
                                    item {
                                        Fact(
                                            stringResource(R.string.device_bsoh),
                                            health.bsohPercent?.let { "$it%" } ?: "—"
                                        )
                                    }
                                    item {
                                        Fact(
                                            stringResource(R.string.device_cycles),
                                            health.cycles?.let { String.format(java.util.Locale.US, "%.0f", it) } ?: "—"
                                        )
                                    }
                                    item {
                                        Fact(
                                            stringResource(R.string.device_asoc),
                                            health.asocPercent?.let { "$it%" } ?: "—"
                                        )
                                    }
                                    item {
                                        Fact(
                                            stringResource(R.string.device_first_use),
                                            health.firstUse ?: "—"
                                        )
                                    }
                                    item {
                                        Fact(
                                            stringResource(R.string.device_max_temp),
                                            DeviceInfo.celsius(health.maxTemperatureC)
                                        )
                                    }
                                    item {
                                        Fact(
                                            stringResource(R.string.device_max_current),
                                            health.maxCurrentMa?.let { "$it mA" } ?: "—"
                                        )
                                    }
                                }
                            }
                        }
                        item { Note(stringResource(R.string.device_health_source)) }
                    }
                }

                usage?.let { spent ->
                    if (spent.present) {
                        item { SectionTitle(stringResource(R.string.device_usage)) }
                        item {
                            SegmentedCard {
                                SegmentedColumn {
                                    item {
                                        Fact(
                                            stringResource(R.string.device_screen_on),
                                            spent.screenOn ?: "—"
                                        )
                                    }
                                    item {
                                        Fact(
                                            stringResource(R.string.device_time_on_battery),
                                            spent.onBattery ?: "—"
                                        )
                                    }
                                    item {
                                        Fact(
                                            stringResource(R.string.device_screen_off),
                                            spent.screenOff ?: "—"
                                        )
                                    }
                                    item {
                                        Fact(
                                            stringResource(R.string.device_doze),
                                            spent.doze ?: "—"
                                        )
                                    }
                                }
                            }
                        }
                        item { Note(stringResource(R.string.device_usage_note)) }
                    }
                }

                if (drain.isNotEmpty()) {
                    item { SectionTitle(stringResource(R.string.device_drain)) }
                    item {
                        SegmentedCard {
                            SegmentedColumn {
                                drain.forEach { (name, mah) ->
                                    item {
                                        Fact(
                                            DeviceInfo.drainLabel(name),
                                            String.format(java.util.Locale.US, "%.1f mAh", mah)
                                        )
                                    }
                                }
                            }
                        }
                    }
                    item { Note(stringResource(R.string.device_drain_note)) }
                }

                capacity?.let { held ->
                    if (held.estimated != null || held.last != null) {
                        item { SectionTitle(stringResource(R.string.device_capacity)) }
                        item {
                            SegmentedCard {
                                SegmentedColumn {
                                    item {
                                        Fact(
                                            stringResource(R.string.device_capacity_estimated),
                                            held.estimated?.let { "$it mAh" } ?: "—"
                                        )
                                    }
                                    item {
                                        Fact(
                                            stringResource(R.string.device_capacity_learned),
                                            held.last?.let { "$it mAh" } ?: "—"
                                        )
                                    }
                                    item {
                                        Fact(
                                            stringResource(R.string.device_capacity_rated),
                                            held.rated?.let { "$it mAh" } ?: "—"
                                        )
                                    }
                                    item {
                                        Fact(
                                            stringResource(R.string.device_capacity_typical),
                                            held.typical?.let { "$it mAh" } ?: "—"
                                        )
                                    }
                                    item {
                                        Fact(
                                            stringResource(R.string.device_capacity_range),
                                            if (held.min != null && held.max != null) {
                                                "${held.min} – ${held.max} mAh"
                                            } else {
                                                "—"
                                            }
                                        )
                                    }
                                }
                            }
                        }
                        item {
                            Note(stringResource(R.string.device_capacity_note))
                        }
                    }
                }

                val levels = history.mapNotNull { it.level?.toFloat() }
                val temps = history.mapNotNull { it.temperatureC?.toFloat() }
                if (levels.size > 1) {
                    item { SectionTitle(stringResource(R.string.device_history)) }
                    item {
                        Chart(
                            values = levels,
                            colour = MaterialTheme.colorScheme.primary,
                            caption = stringResource(R.string.device_history_level),
                            detail = "${levels.first().toInt()}% → ${levels.last().toInt()}%"
                        )
                    }
                }
                if (temps.size > 1) {
                    item {
                        Chart(
                            values = temps,
                            colour = MaterialTheme.colorScheme.tertiary,
                            caption = stringResource(R.string.device_history_temperature),
                            detail = String.format(
                                java.util.Locale.US,
                                "%.0f–%.0f °C",
                                temps.min(),
                                temps.max()
                            )
                        )
                    }
                }
            }

            system?.let { facts ->
                item { SectionTitle(stringResource(R.string.device_system)) }
                item {
                    SegmentedCard {
                        SegmentedColumn {
                            item { Fact(stringResource(R.string.device_model), facts.model) }
                            item { Fact(stringResource(R.string.device_android), "${facts.android} (SDK ${facts.sdk})") }
                            item { Fact(stringResource(R.string.device_kernel), facts.kernel) }
                            item { Fact(stringResource(R.string.device_abi), facts.abi) }
                            item { Fact(stringResource(R.string.device_cores), facts.cpuCores.toString()) }
                            item { Fact(stringResource(R.string.device_uptime), DeviceInfo.uptime(facts.uptimeMillis)) }
                        }
                    }
                }
                item {
                    Measure(
                        label = stringResource(R.string.device_memory),
                        value = DeviceInfo.percent(facts.memoryUsedMb, facts.memoryTotalMb),
                        detail = "${DeviceInfo.gigabytes(facts.memoryUsedMb)} / " +
                            DeviceInfo.gigabytes(facts.memoryTotalMb)
                    )
                }
                item {
                    Measure(
                        label = stringResource(R.string.device_storage),
                        value = facts.storageTotalMb?.let { total ->
                            facts.storageFreeMb?.let { free ->
                                DeviceInfo.percent(total - free, total)
                            }
                        },
                        detail = "${DeviceInfo.gigabytes(facts.storageFreeMb)} free of " +
                            DeviceInfo.gigabytes(facts.storageTotalMb)
                    )
                }
            }

            thermal?.let { heat ->
                if (heat.present) {
                    item { SectionTitle(stringResource(R.string.device_thermal)) }
                    item {
                        SegmentedCard {
                            SegmentedColumn {
                                heat.zones.take(8).forEach { zone ->
                                    item {
                                        Fact(
                                            DeviceInfo.thermalLabel(zone.name),
                                            DeviceInfo.celsius(zone.temperatureC)
                                        )
                                    }
                                }
                            }
                        }
                    }
                    item { Note(stringResource(R.string.device_thermal_note, heat.total)) }
                }
            }

            cpu?.let { busy ->
                if (busy.present) {
                    item { SectionTitle(stringResource(R.string.device_cpu)) }
                    item {
                        SegmentedCard {
                            SegmentedColumn {
                                item {
                                    Fact(
                                        stringResource(R.string.device_load_average),
                                        DeviceInfo.loadAverage(busy.load)
                                    )
                                }
                                busy.processes.take(8).forEach { process ->
                                    item {
                                        Fact(
                                            process.name,
                                            DeviceInfo.percentText(process.percent)
                                        )
                                    }
                                }
                            }
                        }
                    }
                    item { Note(stringResource(R.string.device_cpu_note)) }
                }
            }

            shizuku?.let { state ->
                item { SectionTitle(stringResource(R.string.device_shizuku)) }
                item {
                    SegmentedCard {
                        SegmentedColumn {
                            item {
                                Fact(
                                    stringResource(R.string.device_server),
                                    if (state.running) {
                                        "Running" + (state.uid?.let { " as uid $it" } ?: "")
                                    } else {
                                        "Not running"
                                    }
                                )
                            }
                            item { Fact(stringResource(R.string.device_start_method), state.startMethod) }
                            item { Fact(stringResource(R.string.device_transport), state.transport) }
                            item {
                                Fact(
                                    stringResource(R.string.device_watchdog),
                                    if (state.watchdog) "On" else "Off"
                                )
                            }
                            item {
                                Fact(
                                    stringResource(R.string.device_app_in_front),
                                    state.hiddenFor ?: "—"
                                )
                            }
                            item {
                                Fact(
                                    stringResource(R.string.device_hiding_held),
                                    if (state.heldSignals.isEmpty()) {
                                        "Nothing"
                                    } else {
                                        state.heldSignals.joinToString(", ")
                                    }
                                )
                            }
                        }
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

/** One group of the One UI layout: a title, label/value rows and an optional footnote. */
private class DiGroup(val title: String, val rows: List<Pair<String, String>>, val foot: String? = null)

/**
 * The One UI layout of the same readings: every stock section becomes a proto group of
 * label/value rows, its note the group's footnote; the level, memory and storage keep their bars and
 * the history keeps its charts.
 */
@Composable
private fun DeviceInfoOneUi(
    bottomPadding: Dp,
    battery: DeviceInfo.Battery?,
    samsung: DeviceInfo.Samsung?,
    usage: DeviceInfo.Usage?,
    drain: List<Pair<String, Double>>,
    capacity: DeviceInfo.Capacity?,
    history: List<DeviceInfo.Sample>,
    system: DeviceInfo.SystemFacts?,
    thermal: DeviceInfo.Thermal?,
    cpu: DeviceInfo.Cpu?,
    shizuku: DeviceInfo.ShizukuState?,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val dash = "—"
    val groupsAfterBattery = buildList {
        samsung?.takeIf { it.present }?.let { h ->
            add(DiGroup(stringResource(R.string.device_health_section), listOf(
                stringResource(R.string.device_bsoh) to (h.bsohPercent?.let { "$it%" } ?: dash),
                stringResource(R.string.device_cycles) to (h.cycles?.let { String.format(java.util.Locale.US, "%.0f", it) } ?: dash),
                stringResource(R.string.device_asoc) to (h.asocPercent?.let { "$it%" } ?: dash),
                stringResource(R.string.device_first_use) to (h.firstUse ?: dash),
                stringResource(R.string.device_max_temp) to DeviceInfo.celsius(h.maxTemperatureC),
                stringResource(R.string.device_max_current) to (h.maxCurrentMa?.let { "$it mA" } ?: dash),
            ), stringResource(R.string.device_health_source)))
        }
        usage?.takeIf { it.present }?.let { u ->
            add(DiGroup(stringResource(R.string.device_usage), listOf(
                stringResource(R.string.device_screen_on) to (u.screenOn ?: dash),
                stringResource(R.string.device_time_on_battery) to (u.onBattery ?: dash),
                stringResource(R.string.device_screen_off) to (u.screenOff ?: dash),
                stringResource(R.string.device_doze) to (u.doze ?: dash),
            ), stringResource(R.string.device_usage_note)))
        }
        if (drain.isNotEmpty()) {
            add(DiGroup(stringResource(R.string.device_drain), drain.map { (name, mah) ->
                DeviceInfo.drainLabel(name) to String.format(java.util.Locale.US, "%.1f mAh", mah)
            }, stringResource(R.string.device_drain_note)))
        }
        capacity?.takeIf { it.estimated != null || it.last != null }?.let { c ->
            add(DiGroup(stringResource(R.string.device_capacity), listOf(
                stringResource(R.string.device_capacity_estimated) to (c.estimated?.let { "$it mAh" } ?: dash),
                stringResource(R.string.device_capacity_learned) to (c.last?.let { "$it mAh" } ?: dash),
                stringResource(R.string.device_capacity_rated) to (c.rated?.let { "$it mAh" } ?: dash),
                stringResource(R.string.device_capacity_typical) to (c.typical?.let { "$it mAh" } ?: dash),
                stringResource(R.string.device_capacity_range) to
                    (if (c.min != null && c.max != null) "${c.min} – ${c.max} mAh" else dash),
            ), stringResource(R.string.device_capacity_note)))
        }
    }
    val groupsAfterSystem = buildList {
        thermal?.takeIf { it.present }?.let { t ->
            add(DiGroup(stringResource(R.string.device_thermal), t.zones.take(8).map {
                DeviceInfo.thermalLabel(it.name) to DeviceInfo.celsius(it.temperatureC)
            }, stringResource(R.string.device_thermal_note, t.total)))
        }
        cpu?.takeIf { it.present }?.let { b ->
            add(DiGroup(stringResource(R.string.device_cpu),
                listOf(stringResource(R.string.device_load_average) to DeviceInfo.loadAverage(b.load)) +
                    b.processes.take(8).map { it.name to DeviceInfo.percentText(it.percent) },
                stringResource(R.string.device_cpu_note)))
        }
        shizuku?.let { st ->
            add(DiGroup(stringResource(R.string.device_shizuku), listOf(
                stringResource(R.string.device_server) to
                    (if (st.running) "Running" + (st.uid?.let { " as uid $it" } ?: "") else "Not running"),
                stringResource(R.string.device_start_method) to st.startMethod,
                stringResource(R.string.device_transport) to st.transport,
                stringResource(R.string.device_watchdog) to (if (st.watchdog) "On" else "Off"),
                stringResource(R.string.device_app_in_front) to (st.hiddenFor ?: dash),
                stringResource(R.string.device_hiding_held) to
                    (if (st.heldSignals.isEmpty()) "Nothing" else st.heldSignals.joinToString(", ")),
            )))
        }
    }

    @Composable
    fun Bar(value: Int?, colour: Color = MaterialTheme.colorScheme.primary) {
        if (value != null) {
            LinearProgressIndicator(
                progress = { value / 100f },
                color = colour,
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp).height(6.dp)
            )
        }
    }

    @Composable
    fun Group(g: DiGroup) {
        ProtoGroup(
            title = g.title,
            foot = g.foot,
            rows = g.rows.map { (label, value) -> @Composable { ProtoRow(label) { ProtoValue(value) } } }
        )
    }

    val levels = history.mapNotNull { it.level?.toFloat() }
    val temps = history.mapNotNull { it.temperatureC?.toFloat() }
    val listState = rememberLazyListState()
    val context = androidx.compose.ui.platform.LocalContext.current
    val shizukuUp = remember { ShizukuStateMachine.isRunning() }
    Box(modifier.fillMaxWidth()) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = 4.dp, bottom = bottomPadding + protoFloatActionsInset(1) + 16.dp)
        ) {
            if (!shizukuUp) item(key = "stopped") {
                ProtoBlock(bottom = protoStopNoteBottom()) {
                    ProtoStopNote(
                        title = stringResource(R.string.proto_stopped_title),
                        text = stringResource(R.string.proto_stopped_text),
                        startLabel = stringResource(R.string.action_start),
                        onStart = { moe.shizuku.manager.receiver.ShizukuReceiverStarter.start(context, userInitiated = true, reason = "devinfo") }
                    )
                }
            }
            battery?.let { now ->
                item(key = "battery") {
                    val level = now.level
                    val rows = buildList<@Composable () -> Unit> {
                        add {
                            ProtoRow(
                                stringResource(R.string.device_level),
                                plain = when {
                                    now.charging && level == 100 -> stringResource(R.string.device_charged)
                                    now.charging -> stringResource(R.string.device_charging)
                                    else -> DeviceInfo.statusText(now.status)
                                },
                                below = {
                                    Bar(level, if (now.charging) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary)
                                }
                            ) { ProtoValue(level?.let { "$it %" } ?: dash) }
                        }
                        listOfNotNull(
                            // The prototype's order first: Health, Current, Temperature.
                            stringResource(R.string.device_health) to DeviceInfo.healthText(now.health),
                            stringResource(R.string.device_current) to DeviceInfo.amps(now.currentUa),
                            stringResource(R.string.device_temperature) to DeviceInfo.celsius(now.temperatureC),
                            stringResource(R.string.device_status) to
                                (DeviceInfo.statusText(now.status) + " · " + DeviceInfo.plugText(now.plugged)),
                            stringResource(R.string.device_current_average) to DeviceInfo.amps(now.currentAverageUa),
                            stringResource(R.string.device_voltage) to DeviceInfo.volts(now.voltageMv),
                            stringResource(R.string.device_charge_counter) to
                                (now.chargeCounterUah?.let { "${it / 1000} mAh" } ?: dash),
                            stringResource(R.string.device_technology) to (now.technology ?: dash),
                            now.maxChargingCurrentMa?.takeIf { it > 0 }?.let {
                                stringResource(R.string.device_max_charging_current) to "$it mA"
                            },
                            now.maxChargingVoltageMv?.takeIf { it > 0 }?.let {
                                stringResource(R.string.device_max_charging_voltage) to "$it mV"
                            },
                        ).forEach { (label, value) -> add { ProtoRow(label) { ProtoValue(value) } } }
                    }
                    ProtoGroup(title = stringResource(R.string.device_battery), rows = rows)
                }
            }
            groupsAfterBattery.forEach { g -> item(key = g.title) { Group(g) } }
            if (levels.size > 1 || temps.size > 1) {
                item(key = "history") {
                    ProtoGroupHeader(stringResource(R.string.device_history), Modifier.padding(horizontal = ProtoSpace.side()))
                    ProtoBlock {
                        if (levels.size > 1) {
                            Chart(
                                values = levels,
                                colour = MaterialTheme.colorScheme.primary,
                                caption = stringResource(R.string.device_history_level),
                                detail = "${levels.first().toInt()}% → ${levels.last().toInt()}%"
                            )
                        }
                        if (temps.size > 1) {
                            Spacer(Modifier.height(10.dp))
                            Chart(
                                values = temps,
                                colour = MaterialTheme.colorScheme.tertiary,
                                caption = stringResource(R.string.device_history_temperature),
                                detail = String.format(java.util.Locale.US, "%.0f–%.0f °C", temps.min(), temps.max())
                            )
                        }
                    }
                }
            }
            system?.let { f ->
                item(key = "system") {
                    val memory = DeviceInfo.percent(f.memoryUsedMb, f.memoryTotalMb)
                    val storage = f.storageTotalMb?.let { total -> f.storageFreeMb?.let { free -> DeviceInfo.percent(total - free, total) } }
                    ProtoGroup(
                        title = stringResource(R.string.device_system),
                        rows = listOf(
                            stringResource(R.string.device_model) to f.model,
                            stringResource(R.string.device_android) to "${f.android} (SDK ${f.sdk})",
                            stringResource(R.string.device_kernel) to f.kernel,
                            stringResource(R.string.device_abi) to f.abi,
                            stringResource(R.string.device_cores) to f.cpuCores.toString(),
                            stringResource(R.string.device_uptime) to DeviceInfo.uptime(f.uptimeMillis),
                        ).map { (label, value) -> @Composable { ProtoRow(label) { ProtoValue(value) } } } + listOf(
                            @Composable {
                                ProtoRow(
                                    stringResource(R.string.device_memory),
                                    plain = "${DeviceInfo.gigabytes(f.memoryUsedMb)} / ${DeviceInfo.gigabytes(f.memoryTotalMb)}",
                                    below = { Bar(memory) }
                                ) { ProtoValue(memory?.let { "$it %" } ?: dash) }
                            },
                            @Composable {
                                ProtoRow(
                                    stringResource(R.string.device_storage),
                                    plain = "${DeviceInfo.gigabytes(f.storageFreeMb)} free of ${DeviceInfo.gigabytes(f.storageTotalMb)}",
                                    below = { Bar(storage) }
                                ) { ProtoValue(storage?.let { "$it %" } ?: dash) }
                            },
                        )
                    )
                }
            }
            groupsAfterSystem.forEach { g -> item(key = g.title) { Group(g) } }
        }
        ProtoFloatActions(
            actions = listOf(ProtoAction(stringResource(R.string.device_refresh), ProtoIcons.restart, enabled = shizukuUp, onClick = onRefresh)),
            bottomPadding = bottomPadding
        )
        ScrollToTopButton(listState = listState, bottomPadding = bottomPadding, modifier = Modifier.align(Alignment.BottomEnd))
    }
}

/**
 * The level, as a number somebody reads first, and a bar under it.
 *
 * A ring would be prettier and would say less: the number and the bar answer "how much is left"
 * and "is it charging" in the order people ask them.
 */
@Composable
private fun BatteryHeadline(battery: DeviceInfo.Battery) {
    val level = battery.level
    SegmentedCard {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = level?.let { "$it%" } ?: "—",
                    style = MaterialTheme.typography.displaySmall,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = when {
                        battery.charging && level == 100 -> stringResource(R.string.device_charged)
                        battery.charging -> stringResource(R.string.device_charging)
                        else -> DeviceInfo.statusText(battery.status)
                    },
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 6.dp)
                )
            }

            if (level != null) {
                LinearProgressIndicator(
                    progress = { level / 100f },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp)
                        .height(8.dp),
                    color = if (battery.charging) {
                        MaterialTheme.colorScheme.tertiary
                    } else {
                        MaterialTheme.colorScheme.primary
                    }
                )
            }
        }
    }
}

/**
 * A line of the platform's history.
 *
 * Drawn rather than listed, because a shape is the only way to see whether the last few hours were
 * a steady slope or a cliff, and the numbers that go with it are the two ends and the range.
 */
@Composable
private fun Chart(values: List<Float>, colour: Color, caption: String, detail: String) {
    SegmentedCard {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(caption, style = MaterialTheme.typography.titleSmall)
                Text(
                    detail,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(96.dp)
                    .padding(top = 12.dp)
            ) {
                if (values.size < 2) return@Canvas

                val low = values.min()
                val high = values.max()
                // A flat line still has to be drawn somewhere, and the middle is where it reads
                // as flat rather than as a floor or a ceiling.
                val span = (high - low).takeIf { it > 0.5f } ?: 1f
                val stepX = size.width / (values.size - 1)

                fun point(index: Int): Offset {
                    val value = values[index]
                    val y = size.height - ((value - low) / span) * size.height
                    return Offset(index * stepX, y.coerceIn(0f, size.height))
                }

                val line = Path().apply {
                    moveTo(point(0).x, point(0).y)
                    for (i in 1 until values.size) lineTo(point(i).x, point(i).y)
                }
                val area = Path().apply {
                    moveTo(0f, size.height)
                    lineTo(point(0).x, point(0).y)
                    for (i in 1 until values.size) lineTo(point(i).x, point(i).y)
                    lineTo(size.width, size.height)
                    close()
                }

                drawPath(area, colour.copy(alpha = 0.18f))
                drawPath(line, colour, style = Stroke(width = 2.dp.toPx()))

                // The ends, so the two numbers in the caption have somewhere to point at.
                drawCircle(colour, radius = 3.dp.toPx(), center = point(0))
                drawCircle(colour, radius = 3.dp.toPx(), center = point(values.size - 1))
            }
        }
    }
}

/** One figure: what it is called on the left, what it says on the right. */
@Composable
private fun Fact(label: String, value: String) {
    SegmentedListItem(
        headlineContent = { Text(label) },
        trailingContent = {
            Text(
                value,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        },
        centerSlots = true
    )
}

/** A proportion, with the bar that makes it readable at a glance. */
@Composable
private fun Measure(label: String, value: Int?, detail: String) {
    SegmentedCard {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(label, style = MaterialTheme.typography.titleSmall)
                Text(
                    detail,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (value != null) {
                LinearProgressIndicator(
                    progress = { value / 100f },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp)
                        .height(8.dp)
                )
            }
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium,
        modifier = Modifier.padding(start = 4.dp, top = 8.dp)
    )
}

@Composable
private fun Note(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 4.dp)
    )
}
