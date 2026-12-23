package moe.shizuku.manager.ui.screen

import moe.shizuku.manager.ui.component.ProtoIcons
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import moe.shizuku.manager.ui.theme.Design
import moe.shizuku.manager.ui.theme.LocalDesign
import moe.shizuku.manager.ui.component.ProtoAlert
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.border
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import moe.shizuku.manager.R
import moe.shizuku.manager.manage.Hiding
import moe.shizuku.manager.receiver.ShizukuReceiverStarter
import moe.shizuku.manager.ui.component.AppIcon
import moe.shizuku.manager.ui.component.ProtoAvatar
import moe.shizuku.manager.ui.component.ProtoBlock
import moe.shizuku.manager.ui.component.ProtoChip
import moe.shizuku.manager.ui.component.ProtoFeatureTheme
import moe.shizuku.manager.ui.component.ProtoChips
import moe.shizuku.manager.ui.component.ProtoGroup
import moe.shizuku.manager.ui.component.ProtoNote
import moe.shizuku.manager.ui.component.ProtoRow
import moe.shizuku.manager.ui.component.ProtoStopNote
import moe.shizuku.manager.ui.component.protoStopNoteBottom
import moe.shizuku.manager.ui.component.ScrollToTopButton
import moe.shizuku.manager.ui.component.TopAppBar
import moe.shizuku.manager.ui.component.protoAvatarSize
import moe.shizuku.manager.ui.theme.LocalDesignColors
import moe.shizuku.manager.utils.ShizukuStateMachine

/** One app, its grace in minutes, and the label to tell it apart. */
private data class GraceRow(
    val packageName: String,
    val label: String,
    val minutes: Int
)

/** The app the custom dialog is open for, and what has been typed so far. */
private data class CustomTarget(val packageName: String, val text: String, val label: String = packageName)

/**
 * A grace each, per app, for how long the settings stay hidden after the app leaves the front
 * (the prototype's Recovery grace page): two notes, the hiding notification as it stands, then
 * every app on any hiding list with its chips - Off, 5 min, 10 min, the last custom value (once
 * there is one) and Custom, which asks for any number of minutes. A newly listed app starts at 10 minutes (Hiding.GRACE_DEFAULT_MINUTES).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GraceScreen(
    bottomPadding: Dp,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var rows by remember { mutableStateOf<List<GraceRow>>(emptyList()) }
    var lastCustom by remember { mutableIntStateOf(0) }
    var refresh by remember { mutableIntStateOf(0) }
    var idle by remember { mutableStateOf(false) }
    var customFor by remember { mutableStateOf<CustomTarget?>(null) }
    val oneUi = LocalDesign.current == Design.ONEUI
    var running by remember { mutableStateOf(ShizukuStateMachine.isRunning()) }

    DisposableEffect(Unit) {
        val listener: (ShizukuStateMachine.State) -> Unit = { running = it == ShizukuStateMachine.State.RUNNING }
        ShizukuStateMachine.addListener(listener)
        onDispose { ShizukuStateMachine.removeListener(listener) }
    }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { refresh++ }

    LaunchedEffect(refresh) {
        val loaded = withContext(Dispatchers.IO) {
            val pm = context.packageManager
            val last = Hiding.lastCustomGraceMinutes()
            val list = Hiding.appsOnAnyList()
                .map { pkg ->
                    val label = runCatching {
                        pm.getApplicationInfo(pkg, 0).loadLabel(pm).toString()
                    }.getOrNull()?.takeIf { it.isNotBlank() } ?: pkg
                    GraceRow(pkg, label, Hiding.graceMinutesFor(pkg))
                }
                .sortedBy { it.label.lowercase() }
            Triple(last, list, Hiding.isOn() && !Hiding.isPaused() && list.isNotEmpty())
        }
        lastCustom = loaded.first
        rows = loaded.second
        idle = loaded.third
    }

    // Set one app's grace, show it at once, and write it off the main thread.
    fun setMinutes(packageName: String, minutes: Int) {
        val clamped = minutes.coerceIn(0, Hiding.GRACE_MINUTES_MAX)
        rows = rows.map { if (it.packageName == packageName) it.copy(minutes = clamped) else it }
        scope.launch {
            withContext(Dispatchers.IO) { Hiding.setGraceMinutesFor(packageName, clamped) }
        }
    }

    // A value the user typed by hand: store it, keep it as "last used", and offer it again at once.
    fun setCustom(packageName: String, minutes: Int) {
        val clamped = minutes.coerceIn(1, Hiding.GRACE_MINUTES_MAX)
        setMinutes(packageName, clamped)
        scope.launch {
            withContext(Dispatchers.IO) { Hiding.setLastCustomGraceMinutes(clamped) }
        }
        lastCustom = Hiding.run { if (clamped in GRACE_PRESETS) 0 else clamped }
    }

    ProtoFeatureTheme(LocalDesignColors.current.hide, LocalDesignColors.current.hideSoft) {
    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text(stringResource(R.string.hiding_grace_screen_title)) },
            windowInsets = watchTopAppBarInsets(),
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(ProtoIcons.back, contentDescription = null)
                }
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
                            onStart = { ShizukuReceiverStarter.start(context, userInitiated = true, reason = "grace-screen") }
                        )
                    }
                }
                item("note1") { ProtoBlock { ProtoNote(stringResource(R.string.proto_grace_note)) } }
                item("note2") { ProtoBlock { ProtoNote(stringResource(R.string.proto_grace_note_max)) } }
                item("notif") { HidingNotifBlock(running, idle) }
                if (rows.isEmpty()) item("empty") {
                    Text(
                        text = stringResource(R.string.hiding_grace_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 24.dp, vertical = 24.dp)
                    )
                } else item("apps") {
                    val off = stringResource(R.string.hiding_grace_off)
                    val customLabel = stringResource(R.string.hiding_grace_custom)
                    val lastLabel = stringResource(R.string.hiding_grace_last_used, lastCustom)
                    val presets = Hiding.GRACE_PRESETS.associateWith { stringResource(R.string.hiding_grace_minutes, it) }
                    val typed = rows.associate { it.packageName to stringResource(R.string.hiding_grace_minutes, it.minutes) }
                    val appRows: List<@Composable () -> Unit> = rows.map { row ->
                        {
                            val g = row.minutes
                            val custom = g > 0 && g !in Hiding.GRACE_PRESETS
                            val own = custom && g != lastCustom
                            ProtoRow(
                                label = row.label,
                                lead = {
                                    ProtoAvatar(row.label, MaterialTheme.colorScheme.primary) {
                                        AppIcon(row.packageName, size = protoAvatarSize())
                                    }
                                },
                                below = {
                                    Spacer(Modifier.height(9.dp))
                                    ProtoChips {
                                        ProtoChip(off, g <= 0, { setMinutes(row.packageName, 0) }, enabled = running)
                                        presets.forEach { (m, l) ->
                                            ProtoChip(l, g == m, { setMinutes(row.packageName, m) }, enabled = running)
                                        }
                                        if (lastCustom > 0) ProtoChip(
                                            lastLabel, custom && g == lastCustom,
                                            { setMinutes(row.packageName, lastCustom) }, enabled = running
                                        )
                                        ProtoChip(
                                            if (own) typed[row.packageName]!! else customLabel, own,
                                            {
                                                // One UI opens with a value in place, as the prototype does: the
                                                // app's own grace, else the last custom one.
                                                val start = g.takeIf { it > 0 } ?: lastCustom.takeIf { oneUi && it > 0 }
                                                customFor = CustomTarget(row.packageName, start?.toString().orEmpty(), row.label)
                                            },
                                            enabled = running
                                        )
                                    }
                                }
                            )
                        }
                    }
                    ProtoGroup(title = stringResource(R.string.proto_grace_group), rows = appRows)
                }
            }

            ScrollToTopButton(
                listState = listState,
                bottomPadding = bottomPadding,
                modifier = Modifier.align(Alignment.BottomEnd)
            )
        }
    }

    customFor?.let { target ->
        CustomGraceDialog(
            target = target,
            onTextChange = { customFor = target.copy(text = it) },
            onDismiss = { customFor = null },
            onConfirm = { minutes ->
                customFor = null
                setCustom(target.packageName, minutes)
            }
        )
    }
    }
}

/** Asks for any number of minutes, 1..max; empty or out of range leaves the confirm disabled. */
@Composable
private fun CustomGraceDialog(
    target: CustomTarget,
    onTextChange: (String) -> Unit,
    onDismiss: () -> Unit,
    onConfirm: (Int) -> Unit
) {
    val parsed = target.text.trim().toIntOrNull()
    val valid = parsed != null && parsed in 1..Hiding.GRACE_MINUTES_MAX

    if (LocalDesign.current == Design.ONEUI) {
        val cs = MaterialTheme.colorScheme
        ProtoAlert(
            title = stringResource(R.string.hiding_grace_custom_title),
            text = stringResource(R.string.proto_grace_custom_message, target.label, Hiding.GRACE_MINUTES_MAX),
            confirmLabel = stringResource(android.R.string.ok),
            onConfirm = { if (valid && parsed != null) onConfirm(parsed) },
            dismissLabel = stringResource(android.R.string.cancel),
            onDismiss = onDismiss,
            confirmEnabled = valid,
        ) {
            // `.numin`: margin 14 0 4, a 22 sp mono field (padding 10/12, radius 10, 1 dp line) and "min".
            Row(
                Modifier.padding(top = 14.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp)
            ) {
                androidx.compose.foundation.text.BasicTextField(
                    value = target.text,
                    onValueChange = { input -> onTextChange(input.filter { it.isDigit() }.take(2)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    textStyle = androidx.compose.ui.text.TextStyle(
                        fontSize = 22.sp, lineHeight = 22.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold,
                        fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                        color = if (target.text.isNotEmpty() && !valid) cs.error else cs.onSurface
                    ),
                    cursorBrush = androidx.compose.ui.graphics.SolidColor(cs.primary),
                    modifier = Modifier
                        .weight(1f)
                        .border(1.dp, cs.outlineVariant, androidx.compose.foundation.shape.RoundedCornerShape(10.dp))
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                )
                Text(stringResource(R.string.hiding_grace_custom_suffix), fontSize = 14.sp, color = cs.onSurfaceVariant)
            }
        }
        return
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.hiding_grace_custom_title)) },
        text = {
            Column {
                Text(
                    text = stringResource(
                        R.string.proto_grace_custom_message,
                        target.label,
                        Hiding.GRACE_MINUTES_MAX
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = target.text,
                    onValueChange = { input -> onTextChange(input.filter { it.isDigit() }.take(2)) },
                    singleLine = true,
                    isError = target.text.isNotEmpty() && !valid,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    suffix = { Text(stringResource(R.string.hiding_grace_custom_suffix)) },
                    modifier = Modifier.padding(top = 12.dp)
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { if (valid && parsed != null) onConfirm(parsed) },
                enabled = valid
            ) {
                Text(stringResource(android.R.string.ok))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(android.R.string.cancel))
            }
        }
    )
}
