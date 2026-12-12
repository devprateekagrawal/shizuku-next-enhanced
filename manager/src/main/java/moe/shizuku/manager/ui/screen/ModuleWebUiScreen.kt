package moe.shizuku.manager.ui.screen

import moe.shizuku.manager.ui.component.ProtoIcons
import android.os.Build
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import moe.shizuku.manager.ui.component.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import java.io.File
import kotlinx.coroutines.CompletableDeferred
import moe.shizuku.manager.module.AdbModule
import moe.shizuku.manager.module.AdbModuleManager
import moe.shizuku.manager.module.ModuleCommandRequest
import moe.shizuku.manager.module.ModuleJsBridge
import moe.shizuku.manager.module.ModuleProp
import moe.shizuku.manager.module.ModuleSettings
import moe.shizuku.manager.R
import moe.shizuku.manager.ui.component.ProtoSpace
import moe.shizuku.manager.ui.component.ProtoBlock
import moe.shizuku.manager.ui.component.ProtoStopNote
import moe.shizuku.manager.ui.component.protoStopNoteBottom
import moe.shizuku.manager.utils.ShizukuStateMachine
import moe.shizuku.manager.receiver.ShizukuReceiverStarter
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalContext
import moe.shizuku.manager.ui.component.ProtoToolButton
import moe.shizuku.manager.ui.theme.Design
import moe.shizuku.manager.ui.theme.LocalDesign
import moe.shizuku.manager.ui.theme.LocalWatch
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource

/**
 * A module's own page, running inside this app.
 *
 * Two things about this WebView are the point of it. It has no internet - a page with a bridge back
 * into Shizuku does not also get a network this app cannot see - and its bridge is the whole of what
 * the page can reach: the information the format says it gets, commands that a person approves
 * unless they have marked that module trusted, and a way to ask for the module settings to be
 * opened - the page a person lands on to be told the access is wrong is the one place a shortcut
 * to the fix belongs.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ModuleWebUiScreen(
    module: AdbModule,
    active: Boolean = true,
    onBack: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val webRoot = module.webRoot ?: return

    var pendingCommand by remember { mutableStateOf<ModuleCommandRequest?>(null) }
    var approval by remember { mutableStateOf<CompletableDeferred<Boolean>?>(null) }
    var webView by remember { mutableStateOf<WebView?>(null) }
    var canGoBack by remember { mutableStateOf(false) }

    val approve: suspend (ModuleCommandRequest) -> Boolean = { request ->
        if (ModuleSettings.isTrusted(request.module.id)) {
            true
        } else {
            val answer = CompletableDeferred<Boolean>()
            approval = answer
            pendingCommand = request
            answer.await()
        }
    }

    // Android's back, and the page's own history first: a page that has gone somewhere inside
    // itself goes back a step, and only when there is nowhere left in it does back leave for the
    // module list - which the module screen's own back handler does. Switched off with the tab.
    BackHandler(enabled = active && canGoBack) { webView?.goBack() }
    val oneUi = LocalDesign.current == Design.ONEUI && !LocalWatch.current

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
                // Proto `modweb`: the bar's one tool reloads the module's page.
                if (oneUi) ProtoToolButton(ProtoIcons.restart, stringResource(R.string.proto_modweb_reload), onClick = { webView?.reload() })
            }
        )

        // One UI draws the page in the prototype's `.webframe`: a rounded box with a thin dashed
        // edge inside the side margins, so the module's own page reads as a page of the module's.
        val frame = if (oneUi) {
            val edge = MaterialTheme.colorScheme.outlineVariant
            Modifier
                .padding(start = ProtoSpace.side(), end = ProtoSpace.side(), bottom = 16.dp)
                .drawBehind {
                    val w = 1.dp.toPx()
                    drawRoundRect(
                        color = edge,
                        topLeft = Offset(w / 2, w / 2),
                        size = Size(size.width - w, size.height - w),
                        cornerRadius = CornerRadius(12.dp.toPx()),
                        style = Stroke(width = w, pathEffect = PathEffect.dashPathEffect(floatArrayOf(3.dp.toPx(), 3.dp.toPx())))
                    )
                }
                .padding(1.dp)
                .clip(RoundedCornerShape(12.dp))
        } else Modifier

        if (oneUi) {
            val context = LocalContext.current
            var shizukuOn by remember { mutableStateOf(ShizukuStateMachine.isRunning()) }
            DisposableEffect(Unit) {
                val listener: (ShizukuStateMachine.State) -> Unit = { shizukuOn = it == ShizukuStateMachine.State.RUNNING }
                ShizukuStateMachine.addListener(listener)
                onDispose { ShizukuStateMachine.removeListener(listener) }
            }
            if (!shizukuOn) {
                ProtoBlock(bottom = protoStopNoteBottom()) {
                    ProtoStopNote(
                        title = stringResource(R.string.proto_stopped_title),
                        text = stringResource(R.string.proto_stopped_text),
                        startLabel = stringResource(R.string.action_start),
                        onStart = { ShizukuReceiverStarter.start(context, userInitiated = true, reason = "module webui") }
                    )
                }
            }
        }

        AndroidView(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .then(frame),
            factory = { context ->
                WebView(context).apply {
                    webView = this

                    settings.javaScriptEnabled = true
                    settings.blockNetworkLoads = true
                    settings.allowFileAccess = true
                    settings.allowContentAccess = false

                    // A page that ships its own data has to be able to read it: without this a
                    // fetch() of a file sitting next to index.html is refused, and that looks like
                    // the module being broken rather than like a setting of ours.
                    settings.allowFileAccessFromFileURLs = true

                    // Pages that keep a little state expect to find it where they left it.
                    settings.domStorageEnabled = true

                    // The app is dark and a module's page often is not, and the page that cannot
                    // reach its own stylesheet - the internet is off, which is the point - is
                    // exactly the plainest one. Letting the platform darken a light page keeps it
                    // from glaring when everything around it is dark.
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        settings.isAlgorithmicDarkeningAllowed = true
                    }

                    // Where the page is in its own history, read as it goes: it is what decides
                    // whether back steps inside the page or leaves it.
                    webViewClient = object : WebViewClient() {
                        override fun doUpdateVisitedHistory(
                            view: WebView,
                            url: String?,
                            isReload: Boolean,
                        ) {
                            canGoBack = view.canGoBack()
                        }
                    }

                    addJavascriptInterface(
                        ModuleJsBridge(module, onOpenSettings) { command, timeoutSeconds ->
                            AdbModuleManager.runWebUiCommand(module, command, approve, timeoutSeconds)
                        },
                        "Shizuku"
                    )

                    loadUrl("file://${File(webRoot, ModuleProp.WEB_UI_ENTRY).absolutePath}")
                }
            }
        )
    }

    pendingCommand?.let { request ->
        CommandReviewDialog(
            request = request,
            onApprove = { trust ->
                if (trust) ModuleSettings.setTrusted(request.module.id, true)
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
