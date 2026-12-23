package moe.shizuku.manager.ui.screen

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.layout
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import moe.shizuku.manager.R
import moe.shizuku.manager.ui.component.ExpressiveSwitch
import moe.shizuku.manager.ui.component.ProtoBtnKind
import moe.shizuku.manager.ui.component.ProtoButton
import moe.shizuku.manager.ui.component.ProtoChevron
import moe.shizuku.manager.ui.component.ProtoCodeBox
import moe.shizuku.manager.ui.component.ProtoGroup
import moe.shizuku.manager.ui.component.ProtoIcons
import moe.shizuku.manager.ui.component.ProtoNote
import moe.shizuku.manager.ui.component.ProtoRow
import moe.shizuku.manager.ui.component.ProtoRowIcon
import moe.shizuku.manager.ui.component.ProtoStep
import moe.shizuku.manager.ui.component.ProtoSteps
import moe.shizuku.manager.ui.component.ProtoValue
import moe.shizuku.manager.ui.component.TopAppBar

/** ProtoGroup pads itself by the page side (One UI 12dp, Apple/Expressive 16); the home list already does, so undo it. */
@Composable
internal fun Modifier.oneUiHomeBleed(): Modifier {
    val side = moe.shizuku.manager.ui.component.ProtoSpace.side()
    return layout { m, c ->
        val extra = (side * 2).roundToPx()
        val p = m.measure(c.copy(minWidth = c.maxWidth + extra, maxWidth = c.maxWidth + extra))
        layout(c.maxWidth, p.height) { p.place(-side.roundToPx(), 0) }
    }
}

/** `.row` with a trailing Start button (the prototype's `btn:` rows). */
@Composable
private fun StartRow(label: String, plain: String, icon: androidx.compose.ui.graphics.vector.ImageVector, name: String, kind: ProtoBtnKind, enabled: Boolean, onClick: () -> Unit, badge: String? = null) {
    ProtoRow(label, plain = plain, lead = { ProtoRowIcon(icon, name) }, badge = badge) {
        ProtoButton(stringResource(R.string.proto_start), onClick = onClick, kind = kind, small = true, enabled = enabled)
    }
}

/** Home's "Start Shizuku" group: one row per way to start, the rest on the Start methods page. */
@Composable
internal fun OneUiStartGroup(
    running: Boolean,
    starting: Boolean,
    wirelessSupported: Boolean,
    rootAvailable: Boolean,
    rootPlain: String,
    onWireless: () -> Unit,
    onUsb: () -> Unit,
    onRoot: () -> Unit,
    onMore: () -> Unit,
    /** Start without Wi-Fi is on: the wireless row says it tries that first (feature #8). */
    noWifi: Boolean = false,
) {
    val can = !running && !starting
    val rows = buildList<@Composable () -> Unit> {
        if (wirelessSupported) add {
            StartRow(
                stringResource(R.string.proto_home_wireless),
                stringResource(if (noWifi) R.string.nw_home_wireless_plain else R.string.proto_home_wireless_plain),
                ProtoIcons.wifi, "wifi", ProtoBtnKind.PRIMARY, can, onWireless,
                badge = if (noWifi) stringResource(R.string.nw_home_badge) else null
            )
        }
        add {
            StartRow(stringResource(R.string.proto_home_usb), stringResource(R.string.proto_home_usb_plain), ProtoIcons.usb, "usb", ProtoBtnKind.TONAL, can, onUsb)
        }
        add {
            StartRow(
                stringResource(R.string.proto_home_root),
                if (rootAvailable) rootPlain else stringResource(R.string.proto_home_root_none),
                ProtoIcons.key, "key", ProtoBtnKind.TONAL, can && rootAvailable, onRoot
            )
        }
        add {
            ProtoRow(
                stringResource(R.string.proto_home_pair),
                plain = stringResource(R.string.proto_home_pair_plain),
                lead = { ProtoRowIcon(ProtoIcons.link) },
                onClick = onMore,
            ) { ProtoChevron() }
        }
    }
    ProtoGroup(
        modifier = Modifier.oneUiHomeBleed(),
        title = stringResource(R.string.proto_home_start_title),
        plain = stringResource(R.string.proto_home_start_plain),
        rows = rows,
    )
}

@Composable
internal fun OneUiShortcuts(
    running: Boolean,
    hidingOn: Boolean,
    hiddenSettings: Int,
    listedApps: Int,
    allowedCount: Int,
    onHiding: () -> Unit,
    onApps: () -> Unit,
) {
    ProtoGroup(
        modifier = Modifier.oneUiHomeBleed(),
        title = stringResource(R.string.proto_home_shortcuts),
        rows = listOf(
            {
                ProtoRow(
                    stringResource(R.string.tab_hiding),
                    plain = stringResource(R.string.proto_home_hiding_plain, hiddenSettings, listedApps),
                    lead = { ProtoRowIcon(ProtoIcons.hiding) },
                    onClick = onHiding,
                ) {
                    ProtoValue(stringResource(if (hidingOn) R.string.proto_on else R.string.proto_off))
                    ProtoChevron()
                }
            },
            {
                ProtoRow(
                    stringResource(R.string.proto_home_allowed),
                    plain = if (running) pluralStringResource(R.plurals.proto_home_allowed_plain, allowedCount, allowedCount)
                    else stringResource(R.string.proto_home_allowed_stopped),
                    lead = { ProtoRowIcon(ProtoIcons.apps) },
                    onClick = onApps,
                ) { ProtoChevron() }
            },
        ),
    )
}

/** "This device": the stock device rows, as a One UI group; the fingerprint is code, it is the content. */
@Composable
internal fun OneUiDeviceGroup(
    managerVersion: String,
    androidVersion: String,
    model: String,
    kernel: String,
    selinuxRes: Int?,
    seccompRes: Int?,
    fingerprint: String,
) {
    val cs = MaterialTheme.colorScheme
    var kernelSheet by androidx.compose.runtime.saveable.rememberSaveable { androidx.compose.runtime.mutableStateOf(false) }
    if (kernelSheet) moe.shizuku.manager.ui.component.ProtoMenuSheet(
        title = stringResource(R.string.home_device_kernel_version),
        onDismiss = { kernelSheet = false },
        plain = stringResource(R.string.proto_home_kernel_sheet_plain),
        doneLabel = null,
        closeLabel = stringResource(R.string.proto_close),
    ) {
        androidx.compose.foundation.text.selection.SelectionContainer {
            Text(
                kernel, fontFamily = FontFamily.Monospace, fontSize = 14.sp, lineHeight = 20.sp,
                color = cs.onSurface, modifier = Modifier.padding(top = 12.dp)
            )
        }
    }
    ProtoGroup(
        modifier = Modifier.oneUiHomeBleed(),
        title = stringResource(R.string.proto_home_device),
        leadInset = false,
        rows = listOf(
            { ProtoRow(stringResource(R.string.home_device_manager_version)) { ProtoValue(managerVersion) } },
            { ProtoRow(stringResource(R.string.home_device_android_version)) { ProtoValue(androidVersion) } },
            { ProtoRow(stringResource(R.string.home_device_model)) { ProtoValue(model) } },
            // Kernel names run long: one line with "…" and a chevron; the sheet shows all of it.
            {
                ProtoRow(stringResource(R.string.home_device_kernel_version), onClick = { kernelSheet = true }) {
                    // Capped so the label keeps its room; the rest of the name is in the sheet.
                    Box(Modifier.widthIn(max = 150.dp)) { ProtoValue(kernel, maxLines = 1) }
                    ProtoChevron()
                }
            },
            {
                ProtoRow(
                    stringResource(R.string.home_device_selinux),
                    plain = when (selinuxRes) {
                        R.string.selinux_enforcing -> stringResource(R.string.proto_home_selinux_enforcing)
                        null -> null
                        else -> stringResource(R.string.proto_home_selinux_off)
                    }
                ) { ProtoValue(selinuxRes?.let { stringResource(it) } ?: "-") }
            },
            { ProtoRow(stringResource(R.string.home_device_seccomp)) { ProtoValue(seccompRes?.let { stringResource(it) } ?: "-") } },
            {
                ProtoRow(
                    stringResource(R.string.home_device_fingerprint),
                    below = {
                        Text(
                            fingerprint, fontFamily = FontFamily.Monospace, fontSize = 11.5.sp, lineHeight = 16.sp,
                            color = cs.onSurfaceVariant, modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                )
            },
        ),
    )
}

/** Diagnostics as rows: every "Key: value" line of the stock block, then Copy. */
@Composable
internal fun OneUiDiagnostics(text: String, onCopy: () -> Unit) {
    val lines = text.lines().filter { it.isNotBlank() }.map {
        val i = it.indexOf(": ")
        if (i > 0) it.substring(0, i) to it.substring(i + 2) else it to ""
    }
    val rows = buildList<@Composable () -> Unit> {
        lines.forEach { (k, v) -> add { ProtoRow(k) { Box(Modifier.widthIn(max = 190.dp)) { ProtoValue(v) } } } }
        add {
            Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp)) {
                ProtoButton(stringResource(R.string.diagnostics_copy), onClick = onCopy, icon = ProtoIcons.copy, small = true)
            }
        }
    }
    ProtoGroup(
        modifier = Modifier.oneUiHomeBleed(),
        title = stringResource(R.string.diagnostics_title),
        leadInset = false,
        rows = rows,
    )
}

@Composable
internal fun OneUiCoffee(onClick: () -> Unit) {
    ProtoGroup(
        modifier = Modifier.oneUiHomeBleed(),
        rows = listOf({
            ProtoRow(
                stringResource(R.string.settings_support_coffee),
                plain = stringResource(R.string.home_support_body),
                lead = { ProtoRowIcon(ProtoIcons.coffee) },
                onClick = onClick,
            )
        }),
    )
}

/** The Start methods page (prototype `setup`): pairing steps, switches, other ways, no-Wi-Fi options. */
@Composable
internal fun OneUiStartMethods(
    running: Boolean,
    starting: Boolean,
    wirelessSupported: Boolean,
    developerOptionsOn: Boolean,
    wirelessDebuggingOn: Boolean,
    rootAvailable: Boolean,
    rootPlain: String,
    pairCode: String,
    onPairCode: (String) -> Unit,
    pairing: Boolean,
    pairMessage: String?,
    onPair: () -> Unit,
    onStartWireless: () -> Unit,
    onOpenDeveloper: () -> Unit,
    onOpenUsb: () -> Unit,
    onOpenWireless: () -> Unit,
    onSystem: () -> Unit,
    onRoot: () -> Unit,
    /** Start without Wi-Fi is on (its switch lives on its own page, which [onNoWifi] opens). */
    noWifi: Boolean,
    onNoWifi: () -> Unit,
    tcpMode: Boolean,
    onTcp: (Boolean) -> Unit,
    /** Opens Keep the ADB port, linked under TCP mode. */
    onAdbPort: () -> Unit,
    adbCommand: String,
    onCopyCommand: () -> Unit,
    bottomPadding: androidx.compose.ui.unit.Dp,
    onBack: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val can = !running && !starting
    Column(Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text(stringResource(R.string.proto_methods_title)) },
            windowInsets = watchTopAppBarInsets(),
            navigationIcon = { IconButton(onClick = onBack) { Icon(ProtoIcons.back, contentDescription = null) } },
        )
        LazyColumn(
            state = rememberLazyListState(),
            modifier = Modifier.fillMaxWidth().weight(1f),
            contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 0.dp, bottom = bottomPadding + 24.dp),
            verticalArrangement = Arrangement.spacedBy(13.dp)
        ) {
            item { ProtoNote(stringResource(R.string.proto_setup_note)) }
            item {
                val steps = buildList {
                    add(ProtoStep(stringResource(R.string.proto_setup_step_dev), stringResource(R.string.proto_setup_step_dev_plain), done = developerOptionsOn))
                    if (wirelessSupported) {
                        add(ProtoStep(stringResource(R.string.proto_setup_step_wifi), stringResource(R.string.proto_setup_step_wifi_plain), done = wirelessDebuggingOn))
                        add(ProtoStep(stringResource(R.string.proto_setup_step_pair), stringResource(R.string.proto_setup_step_pair_plain), extra = {
                            Column(Modifier.padding(top = 10.dp)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        Modifier.weight(1f)
                                            .background(cs.surfaceContainerLowest, RoundedCornerShape(10.dp))
                                            .border(1.dp, cs.outlineVariant, RoundedCornerShape(10.dp))
                                            .padding(horizontal = 12.dp, vertical = 10.dp)
                                    ) {
                                        val style = TextStyle(fontFamily = FontFamily.Monospace, fontWeight = FontWeight.SemiBold, fontSize = 18.sp, letterSpacing = 4.sp, color = cs.onSurface)
                                        if (pairCode.isEmpty()) Text(stringResource(R.string.proto_setup_code_hint), style = style.copy(color = cs.outline, fontSize = 15.sp, letterSpacing = 1.sp), maxLines = 1, softWrap = false)
                                        BasicTextField(
                                            value = pairCode,
                                            onValueChange = { v -> onPairCode(v.filter { it.isDigit() }.take(6)) },
                                            singleLine = true,
                                            textStyle = style,
                                            cursorBrush = SolidColor(cs.primary),
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                    ProtoButton(
                                        stringResource(if (pairing) R.string.proto_setup_pairing else R.string.action_pair),
                                        onClick = onPair, kind = ProtoBtnKind.PRIMARY,
                                        enabled = pairCode.length == 6 && !pairing
                                    )
                                }
                                if (pairMessage != null) Text(pairMessage, fontSize = 13.5.sp, color = cs.onSurfaceVariant, modifier = Modifier.padding(top = 8.dp))
                            }
                        }))
                    }
                    add(ProtoStep(stringResource(R.string.proto_setup_step_start), stringResource(R.string.proto_setup_step_start_plain), extra = {
                        Box(Modifier.padding(top = 10.dp)) {
                            ProtoButton(stringResource(R.string.proto_setup_start_wireless), onClick = onStartWireless, kind = ProtoBtnKind.PRIMARY, icon = ProtoIcons.play, enabled = can && wirelessSupported)
                        }
                    }))
                }
                ProtoSteps(steps)
            }
            item {
                val open = stringResource(R.string.proto_open)
                ProtoGroup(
                    modifier = Modifier.oneUiHomeBleed(),
                    title = stringResource(R.string.proto_setup_switches),
                    plain = stringResource(R.string.proto_setup_switches_plain),
                    rows = buildList<@Composable () -> Unit> {
                        add { ProtoRow(stringResource(R.string.proto_setup_dev), lead = { ProtoRowIcon(ProtoIcons.dev, "dev") }) { ProtoButton(open, onClick = onOpenDeveloper, small = true) } }
                        add { ProtoRow(stringResource(R.string.proto_home_usb), lead = { ProtoRowIcon(ProtoIcons.usb, "usb") }) { ProtoButton(open, onClick = onOpenUsb, small = true) } }
                        if (wirelessSupported) add { ProtoRow(stringResource(R.string.proto_home_wireless), lead = { ProtoRowIcon(ProtoIcons.wifi, "wifi") }) { ProtoButton(open, onClick = onOpenWireless, small = true) } }
                    },
                )
            }
            item {
                ProtoGroup(
                    modifier = Modifier.oneUiHomeBleed(),
                    title = stringResource(R.string.proto_setup_other),
                    rows = listOf(
                        { StartRow(stringResource(R.string.home_system_title), stringResource(R.string.proto_setup_system_plain), ProtoIcons.shield, "shield", ProtoBtnKind.TONAL, can, onSystem) },
                        {
                            StartRow(
                                stringResource(R.string.home_root_title),
                                if (rootAvailable) rootPlain else stringResource(R.string.proto_setup_root_none),
                                ProtoIcons.key, "key", ProtoBtnKind.TONAL, can && rootAvailable, onRoot
                            )
                        },
                    ),
                )
            }
            item {
                ProtoGroup(
                    modifier = Modifier.oneUiHomeBleed(),
                    title = stringResource(R.string.proto_setup_nowifi),
                    rows = buildList<@Composable () -> Unit> {
                        // A row to its page: the switch itself lives there, once (feature #8).
                        add {
                            val old = android.os.Build.VERSION.SDK_INT < 30
                            ProtoRow(
                                stringResource(R.string.nw_title),
                                plain = stringResource(if (old) R.string.nw_row_old_plain else R.string.nw_row_plain),
                                lead = { ProtoRowIcon(ProtoIcons.wifi, "wifi") },
                                badge = stringResource(R.string.nw_badge),
                                onClick = onNoWifi,
                            ) {
                                ProtoValue(
                                    if (old) stringResource(R.string.nw_value_na)
                                    else stringResource(if (noWifi) R.string.proto_on else R.string.proto_off)
                                )
                                ProtoChevron()
                            }
                        }
                        add {
                            ProtoRow(
                                stringResource(R.string.settings_tcp_mode),
                                plain = stringResource(R.string.proto_setup_tcp_plain),
                                lead = { ProtoRowIcon(ProtoIcons.usb, "usb") },
                                onClick = { onTcp(!tcpMode) },
                            ) { ExpressiveSwitch(checked = tcpMode, onCheckedChange = onTcp) }
                        }
                        // The kept port: a link to its page, or why this phone cannot keep one.
                        add { AdbPortLinkRow(onAdbPort) }
                    },
                )
            }
            item {
                ProtoCodeBox(
                    plain = stringResource(R.string.proto_setup_computer),
                    code = adbCommand,
                    copyLabel = stringResource(R.string.proto_copy),
                    onCopy = onCopyCommand,
                )
            }
            item { Spacer(Modifier.height(4.dp)) }
        }
    }
}

internal val pairingSupported: Boolean get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.R

/** Finds the pairing port the system opens for "Pair device with pairing code"; returns the stop. */
internal fun watchPairingPort(context: android.content.Context, onPort: (String, Int) -> Unit): () -> Unit {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return {}
    val mdns = moe.shizuku.manager.adb.AdbMdns(
        context, moe.shizuku.manager.adb.AdbMdns.TLS_PAIRING,
        androidx.lifecycle.Observer { (host, port) -> if (port > 0) onPort(host, port) }
    )
    mdns.start()
    return { mdns.stop() }
}
