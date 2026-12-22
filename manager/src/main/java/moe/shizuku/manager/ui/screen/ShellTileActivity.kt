package moe.shizuku.manager.ui.screen

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.fragment.app.FragmentActivity
import moe.shizuku.manager.AppConstants
import moe.shizuku.manager.MainActivity
import moe.shizuku.manager.R
import moe.shizuku.manager.receiver.ShizukuReceiverStarter
import moe.shizuku.manager.shell.ShellBookmarks
import moe.shizuku.manager.shell.ShellLine
import moe.shizuku.manager.shell.ShellTile
import moe.shizuku.manager.ui.theme.ShizukuTheme
import moe.shizuku.manager.utils.AppLocale

/**
 * The Shell tile's dialogs: Run X?, Running X, the result, and Shizuku is stopped.
 *
 * They are our own themed dialogs (the same card as the Private DNS chooser) over a see-through
 * activity, rather than the system's tile dialog, so they follow the chosen design. Opening an
 * activity closes the shade; the command itself belongs to [ShellTile], so closing this dialog
 * does not stop it, and the tile keeps saying Running… until it ends.
 */
class ShellTileActivity : FragmentActivity() {

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(AppLocale.wrap(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val bookmark = ShellTile.target(this)
        if (bookmark == null) {
            openShell(this)
            finish()
            return
        }
        enableEdgeToEdge()
        setContent {
            ShizukuTheme {
                ShellTileDialogs(bookmark, onFinish = { finish() })
            }
        }
    }
}

private enum class Face { ASK, RUNNING, RESULT, STOPPED }

private fun openShell(context: Context) {
    context.startActivity(
        Intent(context, MainActivity::class.java)
            .putExtra(AppConstants.EXTRA_OPEN_SHELL, true)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    )
}

@Composable
private fun ShellTileDialogs(bookmark: ShellBookmarks.Bookmark, onFinish: () -> Unit) {
    val context = LocalContext.current
    val run by ShellTile.run.collectAsState()
    var face by remember {
        val current = ShellTile.run.value
        mutableStateOf(
            when {
                current is ShellTile.Run.Running -> Face.RUNNING
                // "Failed · exit code 1": a tap shows the error.
                current is ShellTile.Run.Done && !current.ok && current.bookmark.id == bookmark.id -> Face.RESULT
                !ShellTile.shizukuUp() -> Face.STOPPED
                ShellTile.ask(context) -> Face.ASK
                else -> Face.RUNNING.also { ShellTile.start(context, bookmark) }
            }
        )
    }

    // Running → done: the output, or with the output off a short message (a failure is always shown).
    LaunchedEffect(run, face) {
        val done = run as? ShellTile.Run.Done ?: return@LaunchedEffect
        if (face != Face.RUNNING) return@LaunchedEffect
        if (done.stopped) { onFinish(); return@LaunchedEffect }
        if (ShellTile.showOutput(context) || !done.ok) {
            face = Face.RESULT
            ShellTile.resultSeen = true
        } else {
            Toast.makeText(context, context.getString(R.string.shell_tile_toast, done.bookmark.name, done.exitCode), Toast.LENGTH_SHORT).show()
            onFinish()
        }
    }

    val shown = (run as? ShellTile.Run)?.bookmark ?: bookmark
    when (face) {
        Face.ASK -> PdDialog(
            title = stringResource(R.string.shell_tile_ask_title, bookmark.name),
            onDismiss = onFinish,
            dismissLabel = stringResource(android.R.string.cancel),
            confirmLabel = stringResource(R.string.shell_run),
            onConfirm = { ShellTile.start(context, bookmark); face = Face.RUNNING },
        ) {
            PdDialogText(stringResource(R.string.shell_tile_ask_text))
            TermBox(bookmark.command)
        }

        Face.RUNNING -> PdDialog(
            title = stringResource(R.string.shell_tile_running_title, shown.name),
            onDismiss = onFinish,
            dismissLabel = "",
            buttons = listOf(
                PdBtn(stringResource(R.string.shell_tile_stop), strong = true, danger = true) {
                    ShellTile.stop()
                    Toast.makeText(context, R.string.shell_tile_stopped_toast, Toast.LENGTH_SHORT).show()
                    onFinish()
                }
            ),
        ) {
            PdDialogText(stringResource(R.string.shell_tile_running_text))
            TermBox(shown.command)
            LinearProgressIndicator(
                Modifier.fillMaxWidth().padding(top = 10.dp).height(3.dp).clip(RoundedCornerShape(2.dp)),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = .08f),
                strokeCap = StrokeCap.Round,
            )
        }

        Face.RESULT -> {
            val done = run as? ShellTile.Run.Done
            if (done == null) { onFinish(); return }
            val title = when {
                done.timedOut -> stringResource(R.string.shell_tile_timeout_title)
                !done.ok -> stringResource(R.string.shell_tile_failed_title)
                else -> done.bookmark.name
            }
            val sub = when {
                done.timedOut -> stringResource(R.string.shell_tile_timeout_sub, done.bookmark.name, (ShellTile.TIME_LIMIT_MS / 1000).toInt())
                !done.ok -> stringResource(R.string.shell_tile_failed_sub, done.bookmark.name, done.exitCode, ShellTile.seconds(done.millis))
                else -> stringResource(R.string.shell_tile_done_sub, done.exitCode, ShellTile.seconds(done.millis))
            }
            val copied = stringResource(R.string.shell_tile_copied)
            PdDialog(
                title = title,
                onDismiss = onFinish,
                dismissLabel = "",
                buttons = listOf(
                    PdBtn(stringResource(R.string.shell_copy)) {
                        val cm = context.getSystemService(ClipboardManager::class.java)
                        cm?.setPrimaryClip(ClipData.newPlainText("shell", ShellTile.transcript(done)))
                        Toast.makeText(context, copied, Toast.LENGTH_SHORT).show()
                        onFinish()
                    },
                    PdBtn(stringResource(R.string.shell_tile_open_shell)) {
                        ShellTile.clearResult(context)
                        openShell(context)
                        onFinish()
                    },
                    if (done.ok) PdBtn(stringResource(R.string.shell_tile_close), strong = true) { onFinish() }
                    else PdBtn(stringResource(R.string.shell_tile_run_again), strong = true) {
                        if (ShellTile.shizukuUp()) { ShellTile.start(context, done.bookmark); face = Face.RUNNING }
                        else face = Face.STOPPED
                    },
                ),
            ) {
                PdDialogText(sub)
                OutputBox(done)
            }
        }

        Face.STOPPED -> PdDialog(
            title = stringResource(R.string.shell_tile_stopped_title),
            onDismiss = onFinish,
            dismissLabel = stringResource(android.R.string.cancel),
            confirmLabel = stringResource(R.string.shell_tile_start_shizuku),
            onConfirm = {
                ShizukuReceiverStarter.start(context, userInitiated = true, reason = "shell tile")
                onFinish()
            },
        ) {
            PdDialogText(stringResource(R.string.shell_tile_stopped_text, bookmark.name))
        }
    }
}

/** `.termline.sht-cmd`: the command on the tech fill, monospace 12 / 18. */
@Composable
private fun TermBox(text: String) {
    val cs = MaterialTheme.colorScheme
    Text(
        text, fontFamily = FontFamily.Monospace, fontSize = 12.sp, lineHeight = 18.sp, color = cs.onSurface,
        modifier = Modifier.fillMaxWidth().padding(top = 10.dp, bottom = 4.dp).clip(RoundedCornerShape(12.dp))
            .background(cs.onSurface.copy(alpha = .06f)).padding(horizontal = 14.dp, vertical = 12.dp)
    )
}

/** `.termline.sht-out`: `$ command`, then the output (errors red), scrolling past 140 dp. */
@Composable
private fun OutputBox(done: ShellTile.Run.Done) {
    val cs = MaterialTheme.colorScheme
    val lines = done.output.filter { it.kind == ShellLine.Kind.OUTPUT || it.kind == ShellLine.Kind.ERROR }
    val noOutput = stringResource(R.string.shell_tile_no_output)
    val timeoutText = stringResource(R.string.shell_tile_timeout_text, (ShellTile.TIME_LIMIT_MS / 1000).toInt())
    val text = buildAnnotatedString {
        append("$ "); append(done.bookmark.command)
        lines.forEach { l ->
            append('\n')
            if (l.kind == ShellLine.Kind.ERROR) withStyle(SpanStyle(color = cs.error)) { append(l.text) } else append(l.text)
        }
        when {
            done.timedOut -> { append('\n'); withStyle(SpanStyle(color = cs.error)) { append(timeoutText) } }
            lines.isEmpty() -> { append('\n'); withStyle(SpanStyle(color = cs.onSurfaceVariant)) { append(noOutput) } }
        }
    }
    Column(
        Modifier.fillMaxWidth().padding(top = 10.dp, bottom = 4.dp).heightIn(max = 140.dp).clip(RoundedCornerShape(12.dp))
            .background(cs.onSurface.copy(alpha = .06f)).verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
        Text(text, fontFamily = FontFamily.Monospace, fontSize = 12.sp, lineHeight = 18.sp, color = cs.onSurface)
    }
}
