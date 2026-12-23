@file:OptIn(
    androidx.compose.foundation.layout.ExperimentalLayoutApi::class,
    androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class
)

package moe.shizuku.manager.ui.screen

import moe.shizuku.manager.ui.component.ProtoBlock
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.asPaddingValues
import moe.shizuku.manager.ui.component.ProtoStopNote
import moe.shizuku.manager.ui.component.protoStopNoteBottom
import moe.shizuku.manager.ui.component.ProtoAction
import moe.shizuku.manager.ui.component.ProtoFloatActions
import moe.shizuku.manager.ui.component.protoFloatActionsInset
import moe.shizuku.manager.ui.component.ProtoNote
import moe.shizuku.manager.ui.component.ProtoGroup
import moe.shizuku.manager.ui.component.ProtoRow
import moe.shizuku.manager.ui.component.ProtoButton
import moe.shizuku.manager.ui.component.ProtoBtnKind
import moe.shizuku.manager.ui.theme.LocalDesign
import moe.shizuku.manager.ui.theme.Design
import moe.shizuku.manager.ui.theme.LocalWatch
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.layout.width
import moe.shizuku.manager.ui.component.ProtoIcons
import moe.shizuku.manager.ui.component.AppToast
import android.content.Context
import android.content.BroadcastReceiver
import android.content.Intent
import android.content.IntentFilter
import android.net.Uri
import android.provider.DocumentsContract
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imeNestedScroll
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import moe.shizuku.manager.ui.component.AppAlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import moe.shizuku.manager.ui.component.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.viewmodel.compose.viewModel
import moe.shizuku.manager.ktx.registerNotExportedReceiver
import moe.shizuku.manager.ui.component.televisionTextInput
import moe.shizuku.manager.ui.component.PillButton
import moe.shizuku.manager.ui.component.PillButtonQuiet
import moe.shizuku.manager.ui.component.ScrollToTopButton
import moe.shizuku.manager.R
import moe.shizuku.manager.stealth.Action
import moe.shizuku.manager.stealth.ApkType
import moe.shizuku.manager.stealth.StealthTutorialViewModel
import moe.shizuku.manager.stealth.UiState
import moe.shizuku.manager.stealth.MAX_DISPLAY_NAME_LENGTH
import moe.shizuku.manager.stealth.validateDisplayName
import moe.shizuku.manager.stealth.validatePackageName
import moe.shizuku.manager.ui.component.SegmentedColumn
import moe.shizuku.manager.ui.component.SegmentedListItem
import moe.shizuku.manager.utils.ApkUtils.ORIGINAL_PACKAGE_NAME
import moe.shizuku.manager.utils.Diag
import moe.shizuku.manager.utils.ApkUtils.buildApkFilename
import moe.shizuku.manager.utils.ApkUtils.installPackage
import moe.shizuku.manager.utils.ApkUtils.requestPackageUninstall
import moe.shizuku.manager.utils.ApkUtils.wakeStub
import rikka.core.util.ClipboardUtils
import java.io.File

private const val codeSnippet = """
import android.content.Context
import rikka.shizuku.ShizukuProvider

private fun Context.shizukuPermission() =
    runCatching {
        packageManager.getPermissionInfo(ShizukuProvider.PERMISSION, 0)
    }.getOrNull()

fun Context.isShizukuInstalled() =
    shizukuPermission() != null

fun Context.getShizukuPackageName() =
    shizukuPermission()?.packageName
"""

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StealthScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val vm: StealthTutorialViewModel = viewModel()
    val state by vm.uiState.observeAsState(UiState.Idle(Action.HIDE))

    var packageName by remember { mutableStateOf("") }
    var displayName by remember { mutableStateOf("") }
    var outDir by remember { mutableStateOf<Uri?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var pendingUninstall by remember { mutableStateOf(false) }

    fun refreshIfIdle() {
        if (vm.uiState.value is UiState.Idle) vm.refresh()
    }

    // An uninstall handler can finish without reporting a result. Recheck on return and
    // re-entry, but never replace a pending APK export when the document picker returns.
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { refreshIfIdle() }

    // The uninstall confirmation can return to this screen before asynchronous package removal
    // finishes, so also refresh when the system broadcasts removal of the original package.
    DisposableEffect(context) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(receiverContext: Context, intent: Intent) {
                if (intent.getBooleanExtra(Intent.EXTRA_REPLACING, false)) return
                if (intent.data?.schemeSpecificPart == ORIGINAL_PACKAGE_NAME) refreshIfIdle()
            }
        }
        val filter = IntentFilter(Intent.ACTION_PACKAGE_REMOVED).apply { addDataScheme("package") }
        context.registerNotExportedReceiver(receiver, filter)
        onDispose { context.unregisterReceiver(receiver) }
    }

    fun uninstallOriginalPackage() {
        try {
            context.requestPackageUninstall(ORIGINAL_PACKAGE_NAME, ::refreshIfIdle)
        } catch (e: Exception) {
            Diag.error("Stealth", "Could not start package uninstall", e)
            error = e.message ?: e.javaClass.simpleName
        }
    }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { tree ->
        if (tree != null) {
            outDir = tree
            vm.createApk(ApkType.CLONE)
        }
    }

    LaunchedEffect(state) {
        when (val s = state) {
            is UiState.Pending -> when (s.apkType) {
                ApkType.CLONE -> {
                    val dir = outDir
                    if (dir != null) {
                        runCatching { exportApk(context, dir, s.apk) }
                            .onFailure {
                                // The stack is what says where an unexplained NPE came from; the
                                // dialog only has room for the sentence.
                                Diag.error("Stealth", "Could not save the repackaged APK", it)
                                error = it.message ?: it.javaClass.simpleName
                            }
                            .onSuccess { pendingUninstall = true }
                    }
                    vm.refresh()
                }

                ApkType.STUB -> {
                    context.installPackage(s.apk) { ok, msg ->
                        vm.refresh()
                        if (ok) {
                            // Straight after the install, and not on first use: a stub that has
                            // never been started is stopped as far as the platform is concerned,
                            // and stops taking broadcasts - which for an automation app means
                            // silently doing nothing. See wakeStub.
                            wakeStub(context, ORIGINAL_PACKAGE_NAME)
                        } else {
                            error = msg ?: "Install failed"
                        }
                    }
                }
            }

            is UiState.Error -> {
                error = s.error.message ?: s.error.javaClass.simpleName
                vm.refresh()
            }

            else -> Unit
        }
    }

    val action = (state as? UiState.Idle)?.action ?: Action.HIDE
    val busy = state is UiState.Loading || state is UiState.Pending
    val packageNameError = packageName.validatePackageName()
    val displayNameError = displayName.validateDisplayName()

    Column(modifier = Modifier.fillMaxSize().imePadding()) {
        TopAppBar(
            title = { Text(stringResource(R.string.tools_stealth)) },
            windowInsets = watchTopAppBarInsets(),
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(ProtoIcons.back, contentDescription = null)
                }
            }
        )

        if (busy) {
            // The wavy bar is Material 3's expressive indeterminate progress: it reads
            // as "something is running" at a glance without a track to fill.
            LinearWavyProgressIndicator(modifier = Modifier.fillMaxWidth())
        }

        if (LocalDesign.current == Design.ONEUI && !LocalWatch.current) {
            val cs = MaterialTheme.colorScheme
            val copySnippet = {
                if (ClipboardUtils.put(context, codeSnippet)) {
                    AppToast.makeText(context, context.getString(R.string.toast_copied_to_clipboard), Toast.LENGTH_SHORT).show()
                }
            }
            @Composable
            fun Field(value: String, onValue: (String) -> Unit, hint: String) {
                BasicTextField(
                    value = value,
                    onValueChange = onValue,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = cs.primary, textAlign = TextAlign.End),
                    cursorBrush = SolidColor(cs.primary),
                    modifier = Modifier.width(150.dp),
                    decorationBox = { inner ->
                        // Grey like every other ProtoKit placeholder, so an empty field never reads as filled in.
                        Box(contentAlignment = Alignment.CenterEnd) {
                            if (value.isEmpty()) Text(hint, style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant.copy(alpha = 0.7f), textAlign = TextAlign.End)
                            inner()
                        }
                    }
                )
            }
            val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
            val shizukuUp = remember { moe.shizuku.manager.utils.ShizukuStateMachine.isRunning() }
            Box(Modifier.fillMaxSize()) {
            LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(top = 4.dp, bottom = navBottom + protoFloatActionsInset(1) + 16.dp)) {
                if (!shizukuUp) item("stopped") {
                    ProtoBlock(bottom = protoStopNoteBottom()) {
                        ProtoStopNote(
                            title = stringResource(R.string.proto_stopped_title),
                            text = stringResource(R.string.proto_stopped_text),
                            startLabel = stringResource(R.string.action_start),
                            onStart = { moe.shizuku.manager.receiver.ShizukuReceiverStarter.start(context, userInitiated = true, reason = "stealth") }
                        )
                    }
                }
                item("note") { ProtoBlock { ProtoNote(stringResource(R.string.proto_stealth_note)) } }
                if (action == Action.HIDE) {
                    item("names") {
                        // The prototype's short labels; the stock helper texts sit under the group.
                        ProtoGroup(
                            // App name first, as on the stock screen: it is what people recognise in the launcher.
                            foot = stringResource(R.string.stealth_display_name_helper_text) + "\n" +
                                stringResource(R.string.stealth_package_name_helper_text),
                            rows = listOf(
                                {
                                    ProtoRow(
                                        label = stringResource(R.string.proto_stealth_app),
                                        plain = displayNameError?.let { stringResource(it, MAX_DISPLAY_NAME_LENGTH) }
                                    ) { Field(displayName, { displayName = it }, "Notes Helper") }
                                },
                                {
                                    ProtoRow(
                                        label = stringResource(R.string.proto_stealth_pkg),
                                        plain = packageNameError?.let { stringResource(it) }
                                    ) { Field(packageName, { packageName = it }, "com.notes.helper") }
                                },
                            )
                        )
                    }
                } else {
                    item("stub") { ProtoBlock { ProtoNote(stringResource(R.string.stealth_stub_note)) } }
                }
                item("compat") {
                    ProtoBlock {
                        ProtoNote(
                            text = stringResource(R.string.stealth_warning_compatibility) + "\n\n" +
                                stringResource(R.string.stealth_warning_compatibility_2) + "\n\n" +
                                stringResource(R.string.stealth_warning_compatibility_3),
                            modifier = Modifier.clickable { copySnippet() },
                            actions = { ProtoButton(stringResource(R.string.proto_stealth_copy), onClick = copySnippet, kind = ProtoBtnKind.TEXT, icon = ProtoIcons.copy, small = true) }
                        )
                    }
                }
                item("detect") { ProtoBlock { ProtoNote(stringResource(R.string.stealth_warning_detection), icon = ProtoIcons.warn) } }
                item("info") {
                    ProtoGroup(
                        title = stringResource(R.string.proto_stealth_after),
                        rows = listOf(R.string.stealth_info_reconfigure, R.string.stealth_info_rish, R.string.stealth_info_intents, R.string.stealth_info_update).map { res ->
                            @Composable { ProtoRow(label = stringResource(res)) {} }
                        }
                    )
                }
                // Prototype `stealth-defon`: with the default uninstaller on, removing the installed
                // copy goes through Android's own uninstall dialog (upstream 2a45e79e).
                if (action == Action.REHIDE && moe.shizuku.manager.ShizukuSettings.getUseDefaultPackageHandler()) item("defon") {
                    moe.shizuku.manager.ui.component.ProtoGroupFoot(stringResource(R.string.stealth_default_uninstall_foot))
                }
            }
            // While typing, the floating button would sit on the field being typed in, so it waits for the keyboard to close.
            if (!WindowInsets.isImeVisible) ProtoFloatActions(
                actions = listOf(
                    ProtoAction(
                        stringResource(
                            when (action) {
                                Action.HIDE -> R.string.proto_stealth_make
                                Action.UNHIDE -> R.string.stealth_unhide
                                else -> R.string.stealth_hide
                            }
                        ),
                        ProtoIcons.ghost,
                        ProtoBtnKind.PRIMARY,
                        enabled = shizukuUp && !busy && (action != Action.HIDE || (packageNameError == null && displayNameError == null))
                    ) {
                        when (action) {
                            Action.HIDE -> {
                                vm.setPackageName(packageName.ifEmpty { null })
                                vm.setDisplayName(displayName.ifEmpty { null })
                                picker.launch(null)
                            }
                            Action.UNHIDE -> vm.createApk(ApkType.STUB)
                            Action.REHIDE -> uninstallOriginalPackage()
                        }
                    }
                ),
                bottomPadding = navBottom
            )
            }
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
                modifier = Modifier.fillMaxSize().imeNestedScroll(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(13.dp)
            ) {
            // The description lives on the settings row; repeating it here would
            // just push the actual content down.
            // Tapping this card copies a snippet the user can send to a developer
            // whose "is Shizuku installed" check breaks while hidden.
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            if (ClipboardUtils.put(context, codeSnippet)) {
                                AppToast.makeText(
                                    context,
                                    context.getString(R.string.toast_copied_to_clipboard),
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        },
                    color = MaterialTheme.colorScheme.tertiaryContainer,
                    contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                    shape = MaterialTheme.shapes.large
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.stealth_warning_compatibility),
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Text(
                            text = stringResource(R.string.stealth_warning_compatibility_2),
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Text(
                            text = stringResource(R.string.stealth_warning_compatibility_3),
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }

            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.errorContainer,
                    contentColor = MaterialTheme.colorScheme.onErrorContainer,
                    shape = MaterialTheme.shapes.large
                ) {
                    Text(
                        text = stringResource(R.string.stealth_warning_detection),
                        modifier = Modifier.padding(16.dp),
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }

            item {
                SegmentedColumn(modifier = Modifier.fillMaxWidth()) {
                    item {
                        SegmentedListItem(
                            headlineContent = { Text(stringResource(R.string.stealth_info_reconfigure)) }
                        )
                    }
                    item {
                        SegmentedListItem(
                            headlineContent = { Text(stringResource(R.string.stealth_info_rish)) }
                        )
                    }
                    item {
                        SegmentedListItem(
                            headlineContent = { Text(stringResource(R.string.stealth_info_intents)) }
                        )
                    }
                    item {
                        SegmentedListItem(
                            headlineContent = { Text(stringResource(R.string.stealth_info_update)) }
                        )
                    }
                }
            }

            if (action == Action.HIDE) {
                // This is what a person sees the copy called. It comes first because it is the
                // name most people have in mind; the package name below is what other apps
                // address the copy by. Both are the copy's, so both are asked for before it is
                // built - the APK carries the name, and changing it afterwards means hiding again.
                item {
                    OutlinedTextField(
                        value = displayName,
                        onValueChange = { displayName = it },
                        modifier = Modifier.fillMaxWidth().televisionTextInput(OutlinedTextFieldDefaults.shape),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                        label = { Text(stringResource(R.string.stealth_display_name)) },
                        supportingText = {
                            Text(
                                displayNameError?.let {
                                    stringResource(it, MAX_DISPLAY_NAME_LENGTH)
                                } ?: stringResource(R.string.stealth_display_name_helper_text)
                            )
                        },
                        isError = displayNameError != null,
                        singleLine = true
                    )
                }

                item {
                    OutlinedTextField(
                        value = packageName,
                        onValueChange = { packageName = it },
                        modifier = Modifier.fillMaxWidth().televisionTextInput(OutlinedTextFieldDefaults.shape),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Ascii,
                            autoCorrectEnabled = false,
                            capitalization = KeyboardCapitalization.None,
                            imeAction = ImeAction.Done
                        ),
                        label = { Text(stringResource(R.string.stealth_package_name)) },
                        supportingText = {
                            Text(
                                packageNameError?.let { stringResource(it) }
                                    ?: stringResource(R.string.stealth_package_name_helper_text)
                            )
                        },
                        isError = packageNameError != null,
                        singleLine = true
                    )
                }
            }

            // The stub is the part of this screen nobody expects: Unhide does not put the app
            // back, it puts a forwarding name back. Said here, next to the button, because the
            // label alone cannot carry that.
            if (action != Action.HIDE) {
                item {
                    Text(
                        text = stringResource(R.string.stealth_stub_note),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            item {
                Button(
                    onClick = {
                        when (action) {
                            Action.HIDE -> {
                                vm.setPackageName(packageName.ifEmpty { null })
                                vm.setDisplayName(displayName.ifEmpty { null })
                                picker.launch(null)
                            }

                            Action.UNHIDE -> vm.createApk(ApkType.STUB)

                            Action.REHIDE -> uninstallOriginalPackage()
                        }
                    },
                    enabled = !busy && (
                        action != Action.HIDE ||
                            (packageNameError == null && displayNameError == null)
                        )
                ) {
                    Text(
                        stringResource(
                            when (action) {
                                Action.HIDE -> R.string.stealth_hide
                                Action.UNHIDE -> R.string.stealth_unhide
                                else -> R.string.stealth_hide
                            }
                        )
                    )
                }
            }
            }

            ScrollToTopButton(
                listState = listState,
                bottomPadding = 16.dp,
                modifier = Modifier.align(Alignment.BottomEnd)
            )
        }
    }

    if (pendingUninstall) {
        AppAlertDialog(
            onDismissRequest = { pendingUninstall = false },
            title = { Text(stringResource(R.string.stealth_uninstall_required)) },
            text = {
                Text(
                    stringResource(R.string.stealth_uninstall_message) +
                        if (moe.shizuku.manager.ShizukuSettings.getUseDefaultPackageHandler()) {
                            "\n\n" + stringResource(R.string.stealth_default_uninstall_foot)
                        } else ""
                )
            },
            confirmButton = {
                PillButton(onClick = {
                    pendingUninstall = false
                    uninstallOriginalPackage()
                }) { Text(stringResource(R.string.stealth_uninstall)) }
            },
            dismissButton = {
                PillButtonQuiet(onClick = { pendingUninstall = false }) {
                    Text(stringResource(android.R.string.cancel))
                }
            }
        )
    }

    error?.let { message ->
        AppAlertDialog(
            onDismissRequest = { error = null },
            title = { Text(stringResource(R.string.error)) },
            text = { Text(message) },
            confirmButton = {
                PillButton(onClick = { error = null }) { Text(stringResource(android.R.string.ok)) }
            }
        )
    }
}

private fun exportApk(context: Context, outDir: Uri, apk: File) {
    val cr = context.contentResolver

    // The picker offers folders from any provider, and only a tree the platform can name by id
    // can be written to this way. Asking here turns an opaque failure from inside the framework
    // into a sentence about the folder.
    val treeDocumentId = runCatching { DocumentsContract.getTreeDocumentId(outDir) }
        .getOrElse {
            throw IllegalStateException(
                "That folder cannot be written to. Pick one on internal storage.", it
            )
        }
    val docUri = DocumentsContract.buildDocumentUriUsingTree(outDir, treeDocumentId)
    val doc = try {
        DocumentsContract.createDocument(
            cr, docUri, "application/vnd.android.package-archive", buildApkFilename()
        )
    } catch (e: Exception) {
        throw IllegalStateException("The folder refused a new file: ${e.message}", e)
    } ?: throw IllegalStateException("Could not create a file in the selected folder")

    val output = cr.openOutputStream(doc)
        ?: throw IllegalStateException("The new file could not be opened for writing")
    output.use { out ->
        apk.inputStream().use { input -> input.copyTo(out) }
    }
}
