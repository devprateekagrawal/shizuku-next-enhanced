package moe.shizuku.manager.ui.screen

import moe.shizuku.manager.ui.component.ProtoIcons
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import moe.shizuku.manager.ui.component.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import moe.shizuku.manager.R
import moe.shizuku.manager.module.AdbModule
import moe.shizuku.manager.module.AdbModuleManager
import moe.shizuku.manager.module.ModuleCommandRequest
import moe.shizuku.manager.module.ModuleSettings
import moe.shizuku.manager.ui.component.ScrollToTopButton
import moe.shizuku.manager.ui.component.ProtoAction
import moe.shizuku.manager.ui.component.ProtoBlock
import moe.shizuku.manager.ui.component.ProtoBtnKind
import moe.shizuku.manager.ui.component.ProtoFloatActions
import moe.shizuku.manager.ui.component.ProtoNote
import moe.shizuku.manager.ui.component.ProtoStopNote
import moe.shizuku.manager.ui.component.protoStopNoteBottom
import moe.shizuku.manager.utils.ShizukuStateMachine
import moe.shizuku.manager.receiver.ShizukuReceiverStarter
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalContext
import moe.shizuku.manager.ui.component.protoFloatActionsInset
import moe.shizuku.manager.ui.theme.Design
import moe.shizuku.manager.ui.theme.LocalDesign
import moe.shizuku.manager.ui.theme.LocalWatch
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.sp

/**
 * A module's action, on its own screen.
 *
 * Their screen, and their reason for having one: an action is something a person sits and watches,
 * and what it printed is what they came for - so the output stays on the screen instead of leaving
 * with a dialog, it appears while the script is still printing rather than after it stops, and
 * running it again is one button in the bar.
 *
 * The command still goes through the review first, which is this fork's own rule and not theirs:
 * an action here runs as shell through Shizuku rather than as root.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ModuleActionScreen(module: AdbModule, onBack: () -> Unit) {
    val scope = rememberCoroutineScope()

    var output by remember { mutableStateOf("") }
    var exitCode by remember { mutableStateOf<Int?>(null) }
    var running by remember { mutableStateOf(false) }
    var pendingCommand by remember { mutableStateOf<ModuleCommandRequest?>(null) }
    var approval by remember { mutableStateOf<CompletableDeferred<Boolean>?>(null) }
    val consoleScroll = rememberScrollState()

    val approve: suspend (ModuleCommandRequest) -> Boolean = { request ->
        if (ModuleSettings.isTrusted(module.id)) {
            true
        } else {
            val answer = CompletableDeferred<Boolean>()
            approval = answer
            pendingCommand = request
            answer.await()
        }
    }

    fun run() {
        scope.launch {
            running = true
            output = ""
            exitCode = null

            // The console fills while the script runs: each piece is appended as it is read,
            // instead of everything appearing at once when the script is already over.
            val result = AdbModuleManager.runAction(module, approve) { piece ->
                output += piece
            }

            // A script that printed nothing is still a script that finished, and this is how the
            // console said so when the whole output arrived at the end.
            if (output.isBlank()) output = result.combinedOutput
            exitCode = result.exitCode
            running = false
        }
    }

    // The screen opens with the run already asked for: the run button was the whole point of it,
    // and a console that sat blank waiting for a second tap was a screen with nothing on it. It is
    // the same path the button takes - a trusted module runs at once, and one that is not trusted
    // gets the command review first.
    LaunchedEffect(Unit) { run() }

    // The console follows the script, because watching something print is the whole reason it is
    // open: the newest line is the one being watched for. It scrolls whenever the content has
    // actually grown - maxValue is written once the new text has been measured - rather than a
    // frame ahead of it, which is a guess that is wrong exactly when a script is chatty.
    val oneUi = LocalDesign.current == Design.ONEUI && !LocalWatch.current
    LaunchedEffect(consoleScroll) {
        // One UI scrolls the whole page (note, output, large title), so it follows the output only
        // while the script is still printing; a finished run stays where the person left it.
        snapshotFlow { consoleScroll.maxValue }.collect { if (!oneUi || running) consoleScroll.scrollTo(it) }
    }

    if (oneUi) {
        // Proto `modaction`: large title, the note, `.termline` output ("$ sh action.sh", what the
        // script printed, "exit code N"), and Run action + Stop at the bottom in `.ou-acts`.
        val bottom = WindowInsets.safeDrawing.asPaddingValues().calculateBottomPadding()
        val cs = MaterialTheme.colorScheme
        val context = LocalContext.current
        var shizukuOn by remember { mutableStateOf(ShizukuStateMachine.isRunning()) }
        DisposableEffect(Unit) {
            val listener: (ShizukuStateMachine.State) -> Unit = { shizukuOn = it == ShizukuStateMachine.State.RUNNING }
            ShizukuStateMachine.addListener(listener)
            onDispose { ShizukuStateMachine.removeListener(listener) }
        }
        Box(modifier = Modifier.fillMaxSize()) {
            Column(modifier = Modifier.fillMaxSize()) {
                TopAppBar(
                    title = { Text(module.name) },
                    windowInsets = watchTopAppBarInsets(),
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(ProtoIcons.back, contentDescription = null)
                        }
                    }
                )
                if (running) {
                    LinearWavyProgressIndicator(modifier = Modifier.fillMaxWidth())
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(consoleScroll)
                ) {
                    if (!shizukuOn) {
                        ProtoBlock(bottom = protoStopNoteBottom()) {
                            ProtoStopNote(
                                title = stringResource(R.string.proto_stopped_title),
                                text = stringResource(R.string.proto_stopped_text),
                                startLabel = stringResource(R.string.action_start),
                                onStart = { ShizukuReceiverStarter.start(context, userInitiated = true, reason = "module action") }
                            )
                        }
                    }
                    ProtoBlock { ProtoNote(stringResource(R.string.proto_modaction_note)) }
                    ProtoBlock {
                        val script = module.actionScript?.name ?: "action.sh"
                        val exit = exitCode?.let { "\n" + stringResource(R.string.proto_modaction_exit, it) } ?: ""
                        Text(
                            text = "$ sh $script\n" + output.trimEnd('\n') + exit,
                            fontSize = 12.sp,
                            lineHeight = 18.sp,
                            fontFamily = FontFamily.Monospace,
                            color = cs.onSurface,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(cs.surfaceContainer)
                                .padding(horizontal = 14.dp, vertical = 12.dp)
                        )
                    }
                    Spacer(Modifier.height(protoFloatActionsInset(2) + bottom))
                }
            }
            ScrollToTopButton(
                scrollState = consoleScroll,
                bottomPadding = protoFloatActionsInset(2) + bottom,
                modifier = Modifier.align(Alignment.BottomEnd)
            )
            ProtoFloatActions(
                actions = listOf(
                    ProtoAction(stringResource(R.string.modules_action_run), ProtoIcons.play, kind = ProtoBtnKind.PRIMARY, enabled = !running && shizukuOn) { run() },
                    ProtoAction(stringResource(R.string.modules_action_stop), ProtoIcons.stop, kind = ProtoBtnKind.DANGER, enabled = running) { AdbModuleManager.stopAction(module) },
                ),
                bottomPadding = bottom
            )
        }
    } else
    Box(modifier = Modifier.fillMaxSize()) {
    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text(module.name) },
            windowInsets = watchTopAppBarInsets(),
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(ProtoIcons.back, contentDescription = null)
                }
            },
            actions = {
                if (running) {
                    // The bar's one button stops the run it started. A script that will not end on
                    // its own is the reason to have it, and the bar's progress line says which
                    // state this button is in without the icon having to.
                    IconButton(onClick = { AdbModuleManager.stopAction(module) }) {
                        Icon(
                            imageVector = Icons.Outlined.Stop,
                            contentDescription = stringResource(R.string.modules_action_stop)
                        )
                    }
                } else {
                    IconButton(onClick = { run() }) {
                        Icon(
                            imageVector = Icons.Outlined.PlayArrow,
                            contentDescription = stringResource(R.string.modules_action_run)
                        )
                    }
                }
            }
        )

        if (running) {
            LinearWavyProgressIndicator(modifier = Modifier.fillMaxWidth())
        }

        exitCode?.let { code ->
            Text(
                text = stringResource(R.string.modules_result_exit, code),
                style = MaterialTheme.typography.labelLarge,
                modifier = Modifier.padding(start = 16.dp, top = 12.dp, end = 16.dp)
            )
        }

        // Their console: what the script printed, in the font it printed in.
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            shape = MaterialTheme.shapes.large
        ) {
            Text(
                text = output,
                style = MaterialTheme.typography.bodySmall,
                fontFamily = FontFamily.Monospace,
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(consoleScroll)
                    .padding(14.dp)
            )
        }
        }

        ScrollToTopButton(
            scrollState = consoleScroll,
            bottomPadding = 16.dp,
            modifier = Modifier.align(Alignment.BottomEnd)
        )
    }

    pendingCommand?.let { request ->
        CommandReviewDialog(
            request = request,
            onApprove = {
                pendingCommand = null
                approval?.complete(true)
                approval = null
            },
            onReject = {
                pendingCommand = null
                approval?.complete(false)
                approval = null
            }
        )
    }
}
