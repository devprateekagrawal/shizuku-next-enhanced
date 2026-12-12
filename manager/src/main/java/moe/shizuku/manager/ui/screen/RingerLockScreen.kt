package moe.shizuku.manager.ui.screen

import moe.shizuku.manager.ui.component.ProtoIcons
import androidx.compose.runtime.DisposableEffect
import moe.shizuku.manager.receiver.ShizukuReceiverStarter
import moe.shizuku.manager.utils.ShizukuStateMachine
import moe.shizuku.manager.ui.theme.LocalDesign
import moe.shizuku.manager.ui.theme.LocalWatch
import moe.shizuku.manager.ui.theme.Design
import moe.shizuku.manager.ui.component.ExpressiveSwitch
import moe.shizuku.manager.ui.component.ProtoBlock
import moe.shizuku.manager.ui.component.ProtoHero
import moe.shizuku.manager.ui.component.ProtoMasterBar
import moe.shizuku.manager.ui.component.ProtoNote
import moe.shizuku.manager.ui.component.ProtoStopNote
import moe.shizuku.manager.ui.component.ProtoTone
import moe.shizuku.manager.ui.component.protoStopNoteBottom
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import moe.shizuku.manager.ui.component.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import moe.shizuku.manager.R
import moe.shizuku.manager.manage.RingerLock
import moe.shizuku.manager.ui.component.SegmentedCard
import moe.shizuku.manager.ui.component.SegmentedListItem

/**
 * The switch for the sound lock, and what it can and cannot do.
 *
 * One switch, because the feature is one rule: while the keyguard is up, the ringer mode goes
 * back to what it was before the device locked. The screen says the two things a person needs to
 * know before trusting it - it needs a running Shizuku, and it puts a change back a moment after
 * it is made rather than preventing it - because both are the difference between a phone that
 * rings and one that does not.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RingerLockScreen(bottomPadding: Dp, onBack: () -> Unit) {
    val context = LocalContext.current
    var enabled by remember { mutableStateOf(RingerLock.isEnabled()) }

    var running by remember { mutableStateOf(ShizukuStateMachine.isRunning()) }
    DisposableEffect(Unit) {
        val listener: (ShizukuStateMachine.State) -> Unit = { running = it == ShizukuStateMachine.State.RUNNING }
        ShizukuStateMachine.addListener(listener)
        onDispose { ShizukuStateMachine.removeListener(listener) }
    }

    // One UI (prototype `soundlock`): the stopped note, the On/Off bar and the hero that says
    // what the lock does. The switch is greyed while Shizuku is stopped: the lock works through it.
    if (LocalDesign.current == Design.ONEUI && !LocalWatch.current) {
        val canAct = running && RingerLock.isSupported()
        val set: (Boolean) -> Unit = { checked ->
            RingerLock.setEnabled(context, checked)
            enabled = RingerLock.isEnabled()
        }
        Column(modifier = Modifier.fillMaxSize()) {
            TopAppBar(
                title = { Text(stringResource(R.string.tab_sound_lock)) },
                windowInsets = watchTopAppBarInsets(),
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(ProtoIcons.back, contentDescription = null) }
                }
            )
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = bottomPadding)
            ) {
                if (!running) item("stopped") {
                    ProtoBlock(bottom = protoStopNoteBottom()) {
                        ProtoStopNote(
                            title = stringResource(R.string.proto_stopped_title),
                            text = stringResource(R.string.proto_stopped_text),
                            startLabel = stringResource(R.string.action_start),
                            onStart = { ShizukuReceiverStarter.start(context, userInitiated = true, reason = "sound-lock") }
                        )
                    }
                }
                item("master") {
                    ProtoMasterBar(
                        on = enabled,
                        label = stringResource(if (enabled) R.string.proto_on else R.string.proto_off),
                        onToggle = set,
                        enabled = canAct
                    )
                }
                item("hero") {
                    ProtoBlock {
                        ProtoHero(
                            icon = ProtoIcons.sound,
                            title = stringResource(if (enabled) R.string.proto_sound_on else R.string.proto_sound_off),
                            plain = stringResource(R.string.proto_sound_plain),
                            tone = if (enabled) ProtoTone.OK else ProtoTone.OFF,
                            control = { ExpressiveSwitch(checked = enabled, onCheckedChange = set, enabled = canAct) }
                        )
                    }
                }
                // Only where it matters: the lock cannot work below Android 15.
                if (!RingerLock.isSupported()) item("unsupported") {
                    ProtoBlock { ProtoNote(stringResource(R.string.proto_sound_unsupported)) }
                }
            }
        }
        return
    }

    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text(stringResource(R.string.tab_sound_lock)) },
            windowInsets = watchTopAppBarInsets(),
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(ProtoIcons.back, contentDescription = null)
                }
            }
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                top = 16.dp,
                end = 16.dp,
                bottom = bottomPadding
            ),
            verticalArrangement = Arrangement.spacedBy(13.dp)
        ) {
            item {
                Text(
                    text = stringResource(R.string.ringer_lock_summary),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodyMedium
                )
            }

            item {
                SegmentedCard {
                    SegmentedListItem(
                        centerSlots = true,
                        leadingContent = {
                            Icon(Icons.Outlined.Lock, contentDescription = null)
                        },
                        headlineContent = { Text(stringResource(R.string.ringer_lock_switch)) },
                        supportingContent = {
                            Text(
                                stringResource(
                                    if (enabled) R.string.ringer_lock_on_summary
                                    else R.string.ringer_lock_off_summary
                                )
                            )
                        },
                        switchState = enabled,
                        onSwitchChange = { checked ->
                            RingerLock.setEnabled(context, checked)
                            enabled = RingerLock.isEnabled()
                        }
                    )
                }
            }

            item {
                Text(
                    text = stringResource(R.string.ringer_lock_requirements),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}
