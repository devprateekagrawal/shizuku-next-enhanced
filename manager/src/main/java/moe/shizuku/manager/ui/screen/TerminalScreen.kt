package moe.shizuku.manager.ui.screen

import moe.shizuku.manager.ui.component.ProtoIcons
import moe.shizuku.manager.ui.theme.LocalDesign
import moe.shizuku.manager.ui.theme.LocalWatch
import moe.shizuku.manager.ui.theme.Design
import moe.shizuku.manager.ui.component.AppToast
import moe.shizuku.manager.ui.component.ProtoBlock
import moe.shizuku.manager.ui.component.ProtoBtnKind
import moe.shizuku.manager.ui.component.ProtoButton
import moe.shizuku.manager.ui.component.ProtoChevron
import moe.shizuku.manager.ui.component.ProtoCodeBox
import moe.shizuku.manager.ui.component.ProtoGroup
import moe.shizuku.manager.ui.component.ProtoNote
import moe.shizuku.manager.ui.component.ProtoRow
import moe.shizuku.manager.ui.component.ProtoRowIcon
import moe.shizuku.manager.ui.component.ProtoStep
import moe.shizuku.manager.ui.component.ProtoSteps
import android.content.ClipData
import android.content.ClipboardManager
import android.widget.Toast
import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import moe.shizuku.manager.ui.component.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import moe.shizuku.manager.Helps
import moe.shizuku.manager.R
import moe.shizuku.manager.ui.component.ScrollToTopButton
import moe.shizuku.manager.ui.component.SegmentedColumn
import moe.shizuku.manager.ui.component.SegmentedListItem
import moe.shizuku.manager.utils.CustomTabsHelper
import rikka.compatibility.DeviceCompatibility

private const val SH_NAME = "rish"
private const val DEX_NAME = "rish_shizuku.dex"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TerminalScreen(onBack: () -> Unit) {
    val context = LocalContext.current

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { tree ->
        if (tree != null) writeRish(context, tree)
    }

    if (LocalDesign.current == Design.ONEUI && !LocalWatch.current) {
        val command = "sh $SH_NAME -c \"id\""
        Column(modifier = Modifier.fillMaxSize()) {
            TopAppBar(
                title = { Text(stringResource(R.string.tools_terminal)) },
                windowInsets = watchTopAppBarInsets(),
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(ProtoIcons.back, contentDescription = null) }
                }
            )
            LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 16.dp)) {
                item("note") { ProtoBlock { ProtoNote(stringResource(R.string.proto_terminal_note)) } }
                item("steps") {
                    ProtoSteps(listOf(
                        ProtoStep(stringResource(R.string.proto_terminal_step1), stringResource(R.string.proto_terminal_step1_plain)) {
                            ProtoButton(stringResource(R.string.proto_terminal_export), { picker.launch(null) }, kind = ProtoBtnKind.PRIMARY, icon = ProtoIcons.download)
                        },
                        ProtoStep(stringResource(R.string.proto_terminal_step2), stringResource(R.string.proto_terminal_step2_plain)),
                        ProtoStep(stringResource(R.string.proto_terminal_step3), stringResource(R.string.proto_terminal_step3_plain)),
                    ))
                }
                item("code") {
                    ProtoCodeBox(stringResource(R.string.proto_terminal_code), command, stringResource(R.string.proto_copy), onCopy = {
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        clipboard.setPrimaryClip(ClipData.newPlainText("rish", command))
                        AppToast.makeText(context, R.string.proto_copied, Toast.LENGTH_SHORT).show()
                    })
                }
                // Stock parts kept once: the MIUI export warning (only on MIUI) and the Help link.
                if (runCatching { DeviceCompatibility.isMiui() }.getOrDefault(false)) item("miui") {
                    ProtoBlock { ProtoNote(stringResource(R.string.terminal_tutorial_miui) + " " + stringResource(R.string.terminal_tutorial_miui_2), icon = ProtoIcons.warn) }
                }
                item("help") {
                    ProtoGroup(rows = listOf({
                        ProtoRow(
                            label = stringResource(R.string.settings_help),
                            lead = { ProtoRowIcon(ProtoIcons.info, "help") },
                            onClick = { CustomTabsHelper.launchUrlOrCopy(context, Helps.RISH.get()) }
                        ) { ProtoChevron() }
                    }))
                }
            }
        }
        return
    }

    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text(stringResource(R.string.tools_terminal)) },
            windowInsets = watchTopAppBarInsets(),
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(ProtoIcons.back, contentDescription = null)
                }
            }
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            val listState = rememberLazyListState()
            LazyColumn(
                state = listState,
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(13.dp)
            ) {
            // What rish is lives on the settings row; the screen goes straight to
            // the steps.
            item {
                SegmentedColumn(modifier = Modifier.fillMaxWidth()) {
                    item {
                        SegmentedListItem(
                            headlineContent = { Text(stringResource(R.string.terminal_tutorial_1)) },
                            supportingContent = {
                                Text(
                                    stringResource(
                                        R.string.terminal_tutorial_1_description,
                                        SH_NAME,
                                        DEX_NAME
                                    )
                                )
                            },
                            onClick = { picker.launch(null) }
                        )
                    }
                    item {
                        SegmentedListItem(
                            headlineContent = { Text(stringResource(R.string.terminal_tutorial_2)) },
                            supportingContent = {
                                Column {
                                    Text(
                                        stringResource(
                                            R.string.terminal_tutorial_2_description,
                                            SH_NAME,
                                            SH_NAME,
                                            ".bashrc"
                                        )
                                    )
                                    Text(
                                        text = "cp /sdcard/chosen-folder/* /data/data/terminal.package.name/files",
                                        fontFamily = FontFamily.Monospace,
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                            }
                        )
                    }
                    item {
                        SegmentedListItem(
                            headlineContent = { Text(stringResource(R.string.terminal_tutorial_3)) },
                            supportingContent = {
                                Text(
                                    text = "sh /path/to/$SH_NAME",
                                    fontFamily = FontFamily.Monospace,
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        )
                    }
                    item {
                        SegmentedListItem(
                            headlineContent = { Text(stringResource(R.string.settings_help)) },
                            onClick = {
                                CustomTabsHelper.launchUrlOrCopy(context, Helps.RISH.get())
                            }
                        )
                    }
                }
            }

            if (runCatching { DeviceCompatibility.isMiui() }.getOrDefault(false)) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = stringResource(R.string.terminal_tutorial_miui),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = stringResource(R.string.terminal_tutorial_miui_2),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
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
}

private fun writeRish(context: Context, tree: Uri) {
    val cr = context.contentResolver
    val doc = DocumentsContract.buildDocumentUriUsingTree(tree, DocumentsContract.getTreeDocumentId(tree))
    val child = DocumentsContract.buildChildDocumentsUriUsingTree(tree, DocumentsContract.getTreeDocumentId(tree))

    runCatching {
        cr.query(
            child,
            arrayOf(
                DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                DocumentsContract.Document.COLUMN_DISPLAY_NAME
            ),
            null, null, null
        )?.use { cursor ->
            while (cursor.moveToNext()) {
                val id = cursor.getString(0)
                val name = cursor.getString(1)
                if (name == SH_NAME || name == DEX_NAME) {
                    runCatching {
                        DocumentsContract.deleteDocument(
                            cr,
                            DocumentsContract.buildDocumentUriUsingTree(tree, id)
                        )
                    }
                }
            }
        }
    }

    fun writeToDocument(name: String) {
        runCatching {
            val created = DocumentsContract.createDocument(cr, doc, "application/octet-stream", name) ?: return
            cr.openOutputStream(created)?.use { output ->
                context.assets.open(name).use { input ->
                    if (name == SH_NAME) {
                        input.bufferedReader().use {
                            output.write(it.readText().replace("MANAGER_PKG", context.packageName).toByteArray())
                        }
                    } else {
                        input.copyTo(output)
                    }
                }
            }
        }
    }

    writeToDocument(SH_NAME)
    writeToDocument(DEX_NAME)
}
