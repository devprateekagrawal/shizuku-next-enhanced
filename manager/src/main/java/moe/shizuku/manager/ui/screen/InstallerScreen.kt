package moe.shizuku.manager.ui.screen

import android.content.ClipData
import android.content.ClipboardManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Process
import android.os.UserManager
import android.text.format.Formatter
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import moe.shizuku.manager.BuildConfig
import moe.shizuku.manager.R
import moe.shizuku.manager.ShizukuSettings
import moe.shizuku.manager.install.AppInstall
import moe.shizuku.manager.install.DocumentRead
import moe.shizuku.manager.install.InstallerHandoff
import moe.shizuku.manager.install.PackageInspect
import moe.shizuku.manager.receiver.ShizukuReceiverStarter
import moe.shizuku.manager.ui.DebugNav
import moe.shizuku.manager.ui.component.AppIcon
import moe.shizuku.manager.ui.component.AppToast
import moe.shizuku.manager.ui.component.ExpressiveSwitch
import moe.shizuku.manager.ui.component.ProtoAction
import moe.shizuku.manager.ui.component.ProtoAvatar
import moe.shizuku.manager.ui.component.ProtoBlock
import moe.shizuku.manager.ui.component.ProtoBtnKind
import moe.shizuku.manager.ui.component.ProtoButton
import moe.shizuku.manager.ui.component.ProtoChip
import moe.shizuku.manager.ui.component.ProtoChips
import moe.shizuku.manager.ui.component.ProtoCodeBox
import moe.shizuku.manager.ui.component.ProtoFloatActions
import moe.shizuku.manager.ui.component.ProtoGroup
import moe.shizuku.manager.ui.component.ProtoGroupFoot
import moe.shizuku.manager.ui.component.ProtoHero
import moe.shizuku.manager.ui.component.ProtoIcons
import moe.shizuku.manager.ui.component.ProtoMenuRows
import moe.shizuku.manager.ui.component.ProtoMenuSection
import moe.shizuku.manager.ui.component.ProtoMenuSheet
import moe.shizuku.manager.ui.component.ProtoNote
import moe.shizuku.manager.ui.component.ProtoRow
import moe.shizuku.manager.ui.component.ProtoRowIcon
import moe.shizuku.manager.ui.component.ProtoStopNote
import moe.shizuku.manager.ui.component.ProtoTone
import moe.shizuku.manager.ui.component.ProtoToolButton
import moe.shizuku.manager.ui.component.ProtoValue
import moe.shizuku.manager.ui.component.ScrollToTopButton
import moe.shizuku.manager.ui.component.TopAppBar
import moe.shizuku.manager.ui.component.protoAvatarSize
import moe.shizuku.manager.ui.component.protoFloatActionsInset
import moe.shizuku.manager.ui.component.protoMenuSep
import moe.shizuku.manager.ui.component.protoStopNoteBottom
import moe.shizuku.manager.ui.theme.Design
import moe.shizuku.manager.ui.theme.LocalDesign
import moe.shizuku.manager.utils.ExternalApkInstaller
import moe.shizuku.manager.utils.ShizukuStateMachine

/**
 * Debug seeds for the App installer (feature #7), one per prototype state:
 * `--es detail INSTALL --es installer <id>`. Seeds never install, hand off or uninstall anything.
 */
internal val INSTALLER_SEEDS = setOf(
    "installer", "installer-stopped", "inst-reading", "inst-apk", "inst-apk-stopped", "inst-new", "inst-down",
    "inst-split", "inst-bad", "inst-run", "inst-srun", "inst-done", "inst-fail", "inst-handoff",
)

/** Where a package may be put, as `pm` numbers it, with the sheet's plain line. */
private val Locations = listOf(
    Triple(0, R.string.install_location_auto, R.string.inst_loc_auto_plain),
    Triple(1, R.string.install_location_internal, R.string.inst_loc_internal_plain),
    Triple(2, R.string.install_location_shared, R.string.inst_loc_shared_plain),
)

/** The compiler filters `pm` takes for an install's own dexopt, spelled as `pm` spells them. */
private val DexoptFilters = listOf(
    R.string.install_dexopt_default to "",
    R.string.install_dexopt_verify to "verify",
    R.string.install_dexopt_quicken to "quicken",
    R.string.install_dexopt_speed_profile to "speed-profile",
    R.string.install_dexopt_speed to "speed",
    R.string.install_dexopt_everything to "everything",
)

/** Common packages Android can be told installed an app. */
private val InstallSources: List<Pair<Int, String?>> = listOf(
    R.string.install_source_none to null,
    R.string.install_source_play_store to "com.android.vending",
    R.string.install_source_shell to "com.android.shell",
    R.string.install_source_google_package_installer to "com.google.android.packageinstaller",
    R.string.install_source_aosp_package_installer to "com.android.packageinstaller",
)

/**
 * Installing a package with the flags a terminal would need a cable for, or, with "Use default
 * installer" on and nothing changed, handing it to Android's own installer (upstream 14cd6649).
 *
 * [initial] comes from a file already opened elsewhere (Files); with none, the screen asks for
 * one. [takeHandoff]: the main App installer route also takes a package the "Install with
 * Shizuku" dialog passes on ("More options", "Details").
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun InstallerScreen(
    initial: ExternalApkInstaller.Source?,
    bottomPadding: Dp,
    onBack: () -> Unit,
    onOpenUninstaller: (() -> Unit)? = null,
    onOpenSettings: (() -> Unit)? = null,
    takeHandoff: Boolean = false,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val design = LocalDesign.current
    val cs = MaterialTheme.colorScheme

    val seed = if (BuildConfig.DEBUG) DebugNav.installer?.takeIf { it in INSTALLER_SEEDS } else null
    DisposableEffect(Unit) { onDispose { if (BuildConfig.DEBUG && DebugNav.installer in INSTALLER_SEEDS) DebugNav.installer = null } }

    // A picked file is copied where the installer can read it; that copy is this screen's.
    var picked by remember(initial) { mutableStateOf(initial) }
    var fileName by remember(initial) { mutableStateOf(initial?.let(DocumentRead::displayName)) }
    var fileSize by remember(initial) { mutableStateOf<Long?>(null) }
    var fileFrom by remember(initial) { mutableStateOf<String?>(null) }
    var refresh by remember { mutableIntStateOf(0) }
    var options by remember { mutableStateOf(AppInstall.Options()) }
    // The options the last install ran with: a switch moved afterwards must not rewrite them.
    var lastOptions by remember { mutableStateOf<AppInstall.Options?>(null) }
    var running by remember { mutableStateOf(false) }
    var output by remember { mutableStateOf("") }
    var result by remember { mutableStateOf<AppInstall.Outcome?>(null) }
    var handedOff by remember { mutableStateOf(false) }
    var details by remember { mutableStateOf<PackageInspect.Details?>(null) }
    var installed by remember { mutableStateOf<PackageInspect.Installed?>(null) }
    // The installed copy when the last install started, for "Updated from A to B".
    var before by remember { mutableStateOf<PackageInspect.Installed?>(null) }
    var reading by remember { mutableStateOf(false) }
    var unreadable by remember { mutableStateOf(false) }
    var parts by remember { mutableStateOf<List<DocumentRead.Part>>(emptyList()) }
    var partsWritten by remember { mutableStateOf<Int?>(null) }
    var setting by remember { mutableStateOf(ShizukuSettings.getUseDefaultPackageHandler()) }
    var splitSetting by remember { mutableStateOf(ShizukuSettings.getUseDefaultHandlerForSplits()) }
    var shizukuUp by remember { mutableStateOf(ShizukuStateMachine.isRunning()) }
    var sheet by remember { mutableStateOf<String?>(null) }
    var seedSetting by remember { mutableStateOf<Boolean?>(null) }
    var seedColor by remember { mutableStateOf<Color?>(null) }

    DisposableEffect(Unit) {
        val listener: (ShizukuStateMachine.State) -> Unit = { shizukuUp = it == ShizukuStateMachine.State.RUNNING }
        ShizukuStateMachine.addListener(listener)
        onDispose { ShizukuStateMachine.removeListener(listener) }
    }
    // Android's installer gives no result back: read the installed version again on return, and
    // the settings, which the which-installer note links to.
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        if (seed != null) return@LifecycleEventEffect
        setting = ShizukuSettings.getUseDefaultPackageHandler()
        splitSetting = ShizukuSettings.getUseDefaultHandlerForSplits()
        shizukuUp = ShizukuStateMachine.isRunning()
        if (picked?.cached != null || handedOff) refresh++
    }
    DisposableEffect(initial) { onDispose { picked?.release() } }

    LaunchedEffect(picked, refresh) {
        if (seed != null) return@LaunchedEffect
        val source = picked
        if (source == null) {
            details = null; installed = null; unreadable = false; parts = emptyList()
            return@LaunchedEffect
        }
        val first = details == null
        if (first) { reading = true; unreadable = false }
        if (fileSize == null) fileSize = withContext(Dispatchers.IO) { DocumentRead.sizeOf(source) }
        val read = PackageInspect.read(context, source.target, source.cached)
        val there = read?.let { PackageInspect.installed(it.packageName) }
        if (first) parts = if (read != null) DocumentRead.parts(source) else emptyList()
        reading = false
        details = read
        installed = there
        unreadable = read == null
    }

    // "More options" / "Details" from the Install with Shizuku dialog.
    if (takeHandoff) LaunchedEffect(InstallerHandoff.version) {
        val (next, outcome) = InstallerHandoff.take() ?: return@LaunchedEffect
        if (next.source !== picked) picked?.release()
        details = null; parts = emptyList(); installed = null; handedOff = false
        fileName = DocumentRead.displayName(next.source); fileSize = next.size; fileFrom = next.from
        result = outcome; output = outcome?.output.orEmpty()
        lastOptions = if (outcome != null) AppInstall.Options() else null
        picked = next.source
    }

    // A debug seed: fake state from the prototype, set once per request.
    LaunchedEffect(seed, DebugNav.request?.nonce) {
        if (seed == null) return@LaunchedEffect
        val split = seed == "inst-split" || seed == "inst-srun"
        val sample = if (split) SeedSplit else SeedApk
        options = AppInstall.Options(); lastOptions = null; result = null; output = ""; running = false
        handedOff = false; reading = false; unreadable = false; partsWritten = null; before = null
        details = null; installed = null; parts = emptyList(); fileName = null; fileSize = null; fileFrom = null
        seedSetting = seed == "inst-new" || seed == "inst-handoff"
        seedColor = Color(if (split) 0xFF2AABEE else 0xFFD62976)
        if (seed == "installer" || seed == "installer-stopped") return@LaunchedEffect
        if (seed == "inst-bad") {
            fileName = "notes_backup.zip"; fileSize = 3_000_000; fileFrom = "Downloads"; unreadable = true
            return@LaunchedEffect
        }
        fileName = if (split) "Telegram_11.4.2.apkm" else "Instagram_312.0.apk"
        fileSize = if (split) 78_500_000 else 64_200_000
        fileFrom = "Downloads"
        if (seed == "inst-reading") { reading = true; return@LaunchedEffect }
        details = sample
        installed = when (seed) {
            "inst-new", "inst-split", "inst-srun" -> null
            "inst-down" -> PackageInspect.Installed("313.1.0.10", 313_010_010)
            else -> PackageInspect.Installed("311.2.0.18", 311_020_018)
        }
        if (split) parts = SeedParts
        when (seed) {
            "inst-down" -> options = options.copy(downgrade = true)
            "inst-run" -> { running = true; output = "Performing Streamed Install" }
            "inst-srun" -> {
                running = true; partsWritten = 2
                output = "Success: created install session [1184021530]\nSuccess: streamed 63963136 bytes\nSuccess: streamed 15518924 bytes\n…"
            }
            "inst-done" -> {
                options = options.copy(grantAll = true, bypassLowTargetSdk = true)
                lastOptions = options
                before = installed
                installed = PackageInspect.Installed(sample.versionName, sample.versionCode)
                output = "Success"
                result = AppInstall.Outcome.Done("Success", listOf("-r", "-g", "--user", "current"))
            }
            "inst-fail" -> {
                lastOptions = options
                output = "Failure [INSTALL_FAILED_UPDATE_INCOMPATIBLE: Existing package com.instagram.android signatures do not match newer version; ignoring!]"
                result = AppInstall.Outcome.Failed(
                    "INSTALL_FAILED_UPDATE_INCOMPATIBLE: Existing package com.instagram.android signatures do not match newer version; ignoring!",
                    output, listOf("-r", "--user", "current")
                )
            }
            "inst-handoff" -> handedOff = true
        }
    }

    val stopped = if (seed != null) seed == "installer-stopped" || seed == "inst-apk-stopped" else !shizukuUp
    val settingOn = seedSetting ?: setting
    val hasFile = fileName != null || picked != null
    val bad = hasFile && unreadable && !reading
    val split = parts.size > 1
    val untouched = options == AppInstall.Options()
    // Upstream's rule: Android's installer only for an untouched option set, and never for the
    // file Files already tried to hand over.
    val dflt = hasFile && !bad && !reading && settingOn && untouched &&
        if (seed != null) !split else picked !== initial && picked?.eligible == true
    val failed = result is AppInstall.Outcome.Failed
    val label = details?.let { PackageInspect.title(it, fileName.orEmpty()) } ?: fileName.orEmpty()

    fun copy(text: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText("install", text))
        AppToast.makeText(context, R.string.proto_copied, Toast.LENGTH_SHORT).show()
    }

    fun perform() {
        if (seed != null || running) return
        val source = picked ?: return
        val external = dflt
        scope.launch {
            running = true; output = ""; result = null; handedOff = false; partsWritten = null
            before = installed
            val request = options
            lastOptions = null
            try {
                if (external && source.dispatch()) {
                    handedOff = true
                    return@launch
                }
                lastOptions = request
                val log = StringBuilder()
                val outcome = source.install(request) { chunk ->
                    log.append(chunk)
                    output = log.toString()
                    partsWritten = Regex("Success: streamed").findAll(log).count().takeIf { it > 0 }
                }
                output = log.toString().ifBlank { outcome.output }
                result = outcome
                if (outcome is AppInstall.Outcome.Done) refresh++
            } catch (e: Exception) {
                ensureActive()
                result = AppInstall.Outcome.Failed(e.message ?: context.getString(R.string.catalog_install_failed))
            } finally {
                running = false
            }
        }
    }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        val chosen = uri ?: return@rememberLauncherForActivityResult
        if (seed != null) return@rememberLauncherForActivityResult
        scope.launch {
            result = null; output = ""; handedOff = false; lastOptions = null
            details = null; installed = null; parts = emptyList(); unreadable = false
            reading = true
            DocumentRead.meta(context, chosen).let { (name, size) ->
                fileName = name?.substringAfterLast('/') ?: fileName
                fileSize = size
            }
            val next = try {
                DocumentRead.open(context, chosen)
            } catch (_: Exception) {
                ensureActive()
                reading = false
                result = AppInstall.Outcome.Failed(context.getString(R.string.install_could_not_read))
                return@launch
            }
            // Choosing a second package replaces the first: the old copy is nobody's now.
            picked?.takeIf { it !== next.source }?.release()
            fileName = DocumentRead.displayName(next.source)
            fileSize = next.size
            fileFrom = next.from
            picked = next.source
        }
    }

    fun choose() {
        if (running) AppToast.makeText(context, context.getString(R.string.inst_wait), Toast.LENGTH_SHORT).show()
        else if (seed == null) picker.launch(arrayOf("*/*"))
    }

    val primaryLabel = stringResource(
        when {
            running -> R.string.install_running
            dflt -> R.string.install_action_default
            settingOn -> R.string.install_action_shizuku
            else -> R.string.install_action
        }
    )
    val primaryEnabled = (hasFile && !bad && !reading && !running && (dflt || !stopped)) || (failed && !running && !stopped)
    val actions = listOf(
        ProtoAction(primaryLabel, if (dflt) ProtoIcons.open else ProtoIcons.download, ProtoBtnKind.PRIMARY, enabled = primaryEnabled) { perform() }
    )
    val floatActs = design == Design.ONEUI || design == Design.EXPRESSIVE
    val inset = if (floatActs) protoFloatActionsInset(actions.size) else 0.dp

    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text(stringResource(R.string.tab_install)) },
            windowInsets = watchTopAppBarInsets(),
            navigationIcon = { IconButton(onClick = onBack) { Icon(ProtoIcons.back, contentDescription = null) } },
            actions = {
                if (onOpenUninstaller != null) ProtoToolButton(ProtoIcons.trash, stringResource(R.string.tab_uninstaller), onOpenUninstaller)
            }
        )
        val listState = rememberLazyListState()
        Box(Modifier.fillMaxWidth().weight(1f)) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(), state = listState,
                contentPadding = PaddingValues(top = if (design == Design.APPLE) 8.dp else 4.dp, bottom = bottomPadding + 16.dp + inset)
            ) {
                if (stopped) item("stopped") {
                    ProtoBlock(bottom = protoStopNoteBottom()) {
                        ProtoStopNote(
                            title = stringResource(R.string.proto_stopped_title),
                            text = stringResource(R.string.proto_stopped_text),
                            startLabel = stringResource(R.string.action_start),
                            onStart = { if (seed == null) ShizukuReceiverStarter.start(context, userInitiated = true, reason = "installer") }
                        )
                    }
                }

                /* ---------- the result, first so it is read first ---------- */
                if (running) item("running") {
                    val total = parts.size
                    ProtoBlock {
                        ProtoHero(
                            icon = ProtoIcons.download, tone = ProtoTone.OFF,
                            title = stringResource(R.string.inst_installing_title, label),
                            plain = when {
                                split && partsWritten != null -> stringResource(R.string.inst_installing_part, ((partsWritten ?: 0) + 1).coerceAtMost(total), total)
                                split -> stringResource(R.string.inst_installing_parts, total)
                                else -> stringResource(R.string.inst_installing_plain)
                            },
                            actions = {
                                val done = partsWritten
                                if (split && done != null) {
                                    LinearProgressIndicator(progress = { (done.toFloat() / total).coerceIn(0f, 1f) }, modifier = Modifier.weight(1f).padding(vertical = 6.dp))
                                } else {
                                    LinearProgressIndicator(Modifier.weight(1f).padding(vertical = 6.dp))
                                }
                            }
                        )
                    }
                }
                val outcome = result
                if (!running && outcome is AppInstall.Outcome.Done) item("done") {
                    val open = remember(details, outcome) { details?.packageName?.let { launcherIntent(context, it) } }
                    val from = before?.versionName
                    val to = details?.versionName ?: installed?.versionName
                    ProtoBlock {
                        ProtoHero(
                            icon = ProtoIcons.check, tone = ProtoTone.OK,
                            title = stringResource(R.string.inst_done_title, label),
                            plain = if (from != null && to != null) stringResource(R.string.inst_done_updated, from, to)
                            else stringResource(R.string.inst_done_new, to ?: "?"),
                            actions = {
                                if (open != null || seed != null) ProtoButton(
                                    stringResource(R.string.install_open),
                                    {
                                        if (seed == null && open != null) runCatching { context.startActivity(open) }
                                            .onFailure { AppToast.makeText(context, R.string.install_open_failed, Toast.LENGTH_SHORT).show() }
                                    },
                                    Modifier.weight(1f), kind = ProtoBtnKind.PRIMARY, icon = ProtoIcons.open
                                )
                                ProtoButton(stringResource(R.string.inst_install_another), { choose() }, Modifier.weight(1f), kind = ProtoBtnKind.TONAL, icon = ProtoIcons.download)
                            }
                        )
                    }
                }
                if (!running && outcome is AppInstall.Outcome.Failed) item("fail") {
                    val canUninstall = installed?.let { it.versionName != null || it.versionCode != null } == true && details != null
                    ProtoBlock {
                        ProtoNote(
                            text = failureReason(context, outcome, label, installed?.versionName),
                            title = stringResource(R.string.inst_fail_title),
                            icon = ProtoIcons.warn,
                            actions = if (canUninstall) ({
                                ProtoButton(stringResource(R.string.inst_fail_uninstall), { sheet = "uninstall" }, kind = ProtoBtnKind.TONAL, icon = ProtoIcons.trash, small = true, danger = true)
                            }) else null
                        )
                    }
                }
                if (!running && handedOff && result == null) item("handoff") {
                    ProtoBlock {
                        ProtoNote(
                            text = stringResource(R.string.inst_handoff_plain),
                            title = stringResource(R.string.inst_handoff_title),
                            icon = ProtoIcons.open,
                            actions = {
                                ProtoButton(stringResource(R.string.inst_handoff_again), {
                                    val source = picked
                                    if (seed == null && source != null) scope.launch {
                                        if (!source.dispatch()) AppToast.makeText(context, context.getString(R.string.inst_handoff_none), Toast.LENGTH_SHORT).show()
                                    }
                                }, kind = ProtoBtnKind.TONAL, icon = ProtoIcons.open, small = true)
                            }
                        )
                    }
                }
                if (!running && outcome is AppInstall.Outcome.Done) item("applied") {
                    val rows = appliedRows(context, lastOptions, outcome.flags, bypassExists = seed == null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE)
                    if (rows.isNotEmpty()) ProtoGroup(
                        title = stringResource(R.string.inst_applied),
                        rows = rows.map { row ->
                            @Composable {
                                ProtoRow(
                                    label = row.label, plain = row.note,
                                    lead = { ProtoRowIcon(if (row.flag != null) ProtoIcons.check else ProtoIcons.x, if (row.flag != null) "check" else "x") }
                                ) { ProtoValue(row.flag ?: stringResource(R.string.inst_skipped)) }
                            }
                        }
                    )
                }
                if (running || outcome != null) item("output") {
                    val text = output.ifBlank { (outcome as? AppInstall.Outcome.Failed)?.message.orEmpty() }.trimEnd()
                    if (text.isNotEmpty()) ProtoCodeBox(stringResource(R.string.inst_output), text, stringResource(R.string.proto_copy), onCopy = { copy(text) })
                }

                /* ---------- the file ---------- */
                if (!hasFile && !reading) item("intro") { ProtoBlock { ProtoNote(stringResource(R.string.inst_intro)) } }
                item("file") {
                    val plain = if (hasFile) {
                        val size = fileSize?.let { Formatter.formatShortFileSize(context, it) }
                        when {
                            size != null && fileFrom != null -> stringResource(R.string.inst_from, size, fileFrom!!)
                            else -> size ?: fileFrom
                        }
                    } else stringResource(R.string.install_choose_hint)
                    ProtoGroup(
                        title = stringResource(R.string.inst_package),
                        rows = listOf {
                            ProtoRow(
                                label = fileName ?: stringResource(R.string.install_no_file),
                                plain = plain,
                                lead = { ProtoRowIcon(ProtoIcons.download, "download") },
                                onClick = { choose() }
                            ) { ProtoValue(stringResource(if (hasFile && !reading) R.string.inst_change else R.string.install_choose)) }
                        }
                    )
                }
                if (reading) item("reading") {
                    ProtoGroup(rows = listOf {
                        ProtoRow(
                            label = stringResource(R.string.install_details_reading),
                            below = { LinearProgressIndicator(Modifier.fillMaxWidth().padding(top = 8.dp)) }
                        )
                    })
                }
                if (bad) item("bad") {
                    ProtoBlock {
                        ProtoNote(
                            text = stringResource(R.string.inst_bad_plain, fileName.orEmpty()),
                            title = stringResource(R.string.inst_bad_title),
                            icon = ProtoIcons.warn
                        )
                    }
                }
                val d = details
                if (d != null && !bad && !reading) item("details") {
                    DetailsGroup(d, installed, parts, seedColor.takeIf { seed != null }, label) { sheet = "perms" }
                }

                /* ---------- which installer runs it ---------- */
                if (hasFile && !bad && !reading && settingOn) item("which") {
                    ProtoBlock {
                        ProtoNote(
                            title = stringResource(if (dflt) R.string.inst_which_default_title else R.string.inst_which_shizuku_title),
                            text = stringResource(
                                when {
                                    dflt -> R.string.inst_which_default_plain
                                    !untouched -> R.string.inst_which_option_plain
                                    split && !(if (seed != null) false else splitSetting) -> R.string.inst_which_split_plain
                                    else -> R.string.inst_which_fallback_plain
                                }
                            ),
                            icon = ProtoIcons.open,
                            actions = if (onOpenSettings != null) ({
                                ProtoButton(stringResource(R.string.inst_settings), { if (seed == null) onOpenSettings() }, kind = ProtoBtnKind.TEXT, icon = ProtoIcons.settings, small = true)
                            }) else null
                        )
                    }
                }

                /* ---------- options: every control of the old screen, once ---------- */
                item("options") {
                    val sdkOk = seed == null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE
                    val release = if (seed != null) "12" else Build.VERSION.RELEASE
                    // Prototype `inst-down`: the option that unblocks an older package is set in bold.
                    val dd = details
                    val olderPkg = dd != null && !bad && dd.versionCode > 0 && installed?.versionCode != null && dd.versionCode < installed!!.versionCode!!
                    ProtoGroup(
                        title = stringResource(R.string.install_options_heading),
                        rows = listOf(
                            { OptionRow(R.string.install_replace, stringResource(R.string.install_replace_desc), options.replace, !running) { options = options.copy(replace = it) } },
                            { OptionRow(R.string.install_downgrade, stringResource(R.string.install_downgrade_desc), options.downgrade, !running, strong = olderPkg) { options = options.copy(downgrade = it) } },
                            { OptionRow(R.string.install_grant_all, stringResource(R.string.install_grant_all_desc), options.grantAll, !running) { options = options.copy(grantAll = it) } },
                            { OptionRow(R.string.install_allow_test, stringResource(R.string.install_allow_test_desc), options.allowTest, !running) { options = options.copy(allowTest = it) } },
                            { OptionRow(R.string.install_keep_running, stringResource(R.string.install_keep_running_desc), options.keepRunning, !running) { options = options.copy(keepRunning = it) } },
                            { OptionRow(R.string.install_skip_verification, stringResource(R.string.install_skip_verification_desc), options.skipVerification, !running) { options = options.copy(skipVerification = it) } },
                            {
                                OptionRow(
                                    R.string.install_bypass_sdk,
                                    if (sdkOk) stringResource(R.string.install_bypass_sdk_desc) else stringResource(R.string.inst_bypass_skipped, release),
                                    options.bypassLowTargetSdk, !running
                                ) { options = options.copy(bypassLowTargetSdk = it) }
                            },
                        )
                    )
                }
                item("where") {
                    val sourceLabel = InstallSources.firstOrNull { it.second == options.installerPackage }?.let { stringResource(it.first) }
                        ?: options.installerPackage.orEmpty()
                    ProtoGroup(
                        title = stringResource(R.string.inst_where_group),
                        rows = listOf(
                            {
                                ProtoRow(stringResource(R.string.install_user), onClick = { if (!running) sheet = "user" }) {
                                    ProtoValue(userLabel(context, options.user))
                                }
                            },
                            {
                                ProtoRow(stringResource(R.string.install_location), onClick = { if (!running) sheet = "loc" }) {
                                    ProtoValue(stringResource(Locations.firstOrNull { it.first == options.location }?.second ?: R.string.install_location_auto))
                                }
                            },
                            {
                                ProtoRow(
                                    stringResource(R.string.install_spoof_source),
                                    plain = stringResource(R.string.install_spoof_source_desc),
                                    onClick = { if (!running) sheet = "src" }
                                ) { ProtoValue(sourceLabel) }
                            },
                        )
                    )
                }
                item("advanced") {
                    ProtoGroup(
                        title = stringResource(R.string.inst_advanced),
                        rows = listOf(
                            { OptionRow(R.string.install_instant, stringResource(R.string.install_instant_desc), options.instant, !running) { options = options.copy(instant = it) } },
                            { OptionRow(R.string.install_rollback, stringResource(R.string.install_rollback_desc), options.rollback, !running) { options = options.copy(rollback = it) } },
                            { OptionRow(R.string.install_ignore_dexopt, stringResource(R.string.install_ignore_dexopt_desc), options.ignoreDexoptProfile, !running) { options = options.copy(ignoreDexoptProfile = it) } },
                            {
                                ProtoRow(
                                    stringResource(R.string.install_dexopt),
                                    plain = stringResource(R.string.inst_dexopt_plain),
                                    onClick = { if (!running) sheet = "dex" }
                                ) { ProtoValue(options.dexoptFilter ?: stringResource(R.string.install_dexopt_default)) }
                            },
                            {
                                ProtoRow(
                                    stringResource(R.string.install_referrer),
                                    plain = stringResource(R.string.install_referrer_desc),
                                    onClick = { if (!running) sheet = "referrer" }
                                ) { ProtoValue(options.referrer ?: stringResource(R.string.inst_none)) }
                            },
                        )
                    )
                }
                if (hasFile && !bad && !reading && !dflt) item("command") {
                    val path = picked?.target?.takeIf { it.startsWith("/") }
                        ?: "/data/local/tmp/${fileName.orEmpty()}"
                    val command = (listOf("pm install") + AppInstall.flags(options) + path).joinToString(" ")
                    ProtoCodeBox(stringResource(R.string.inst_command), command, stringResource(R.string.proto_copy), onCopy = { copy(command) })
                }
                if (!floatActs) item("actions") {
                    ProtoBlock {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            actions.forEach { a ->
                                ProtoButton(a.label, a.onClick, Modifier.weight(1f), kind = a.kind, icon = a.icon, enabled = a.enabled)
                            }
                        }
                    }
                }
                item("foot") { ProtoGroupFoot(stringResource(R.string.inst_footer)) }
            }
            if (floatActs) ProtoFloatActions(actions = actions, bottomPadding = bottomPadding)
            ScrollToTopButton(listState, bottomPadding, Modifier.align(Alignment.BottomEnd), extraBottom = inset)
        }
    }

    /* ---------- sheets and dialogs ---------- */

    when (sheet) {
        "perms" -> details?.let { d ->
            val labels = remember(d) { permissionLabels(context, d.permissions) }
            ProtoMenuSheet(
                title = stringResource(R.string.install_details_permissions, d.permissions.size),
                plain = stringResource(R.string.inst_perms_sheet_plain, label),
                doneLabel = stringResource(R.string.inst_done_button),
                onDismiss = { sheet = null }
            ) {
                ProtoMenuSection {
                    ProtoMenuRows {
                        labels.forEachIndexed { i, (name, text) ->
                            ProtoRow(text, plain = name, modifier = Modifier.protoMenuSep(i > 0), padding = PaddingValues(vertical = 9.dp))
                        }
                    }
                }
            }
        }
        "user" -> {
            val me = remember { myUserId() }
            val profiles = remember { workProfiles(context) }
            ProtoMenuSheet(
                title = stringResource(R.string.install_user),
                doneLabel = stringResource(android.R.string.cancel),
                onDismiss = { sheet = null }
            ) {
                ProtoMenuSection {
                    ProtoMenuRows {
                        val rows = buildList {
                            add(Triple("current", stringResource(R.string.install_user_current), stringResource(R.string.inst_user_this_plain, me)))
                            add(Triple("all", stringResource(R.string.install_user_all), stringResource(R.string.inst_user_all_plain)))
                            (if (seed != null) listOf(10) else profiles).forEach { id ->
                                add(Triple(id.toString(), stringResource(R.string.inst_user_work, id), stringResource(R.string.inst_user_work_plain)))
                            }
                        }
                        rows.forEachIndexed { i, (value, text, plain) ->
                            ProtoRow(
                                text, plain = plain, modifier = Modifier.protoMenuSep(i > 0),
                                lead = { PdRadio(options.user == value) },
                                padding = PaddingValues(vertical = 9.dp),
                                onClick = { options = options.copy(user = value); sheet = null }
                            )
                        }
                    }
                }
            }
        }
        "loc" -> ProtoMenuSheet(
            title = stringResource(R.string.install_location),
            doneLabel = stringResource(android.R.string.cancel),
            onDismiss = { sheet = null }
        ) {
            ProtoMenuSection {
                ProtoMenuRows {
                    Locations.forEachIndexed { i, (value, text, plain) ->
                        ProtoRow(
                            stringResource(text), plain = stringResource(plain), modifier = Modifier.protoMenuSep(i > 0),
                            lead = { PdRadio(options.location == value) },
                            padding = PaddingValues(vertical = 9.dp),
                            onClick = { options = options.copy(location = value); sheet = null }
                        )
                    }
                }
            }
        }
        "src" -> ProtoMenuSheet(
            title = stringResource(R.string.install_spoof_source),
            plain = stringResource(R.string.inst_src_plain),
            doneLabel = stringResource(android.R.string.cancel),
            onDismiss = { sheet = null }
        ) {
            ProtoMenuSection {
                ProtoMenuRows {
                    InstallSources.forEachIndexed { i, (text, value) ->
                        ProtoRow(
                            stringResource(text), plain = value ?: stringResource(R.string.inst_src_none_plain),
                            modifier = Modifier.protoMenuSep(i > 0),
                            lead = { PdRadio(options.installerPackage == value) },
                            padding = PaddingValues(vertical = 9.dp),
                            onClick = { options = options.copy(installerPackage = value); sheet = null }
                        )
                    }
                    val custom = options.installerPackage?.takeIf { p -> InstallSources.none { it.second == p } }
                    ProtoRow(
                        stringResource(R.string.inst_src_other), plain = custom,
                        modifier = Modifier.protoMenuSep(true),
                        lead = { ProtoRowIcon(ProtoIcons.edit, "edit") },
                        padding = PaddingValues(vertical = 9.dp),
                        onClick = { sheet = "src-other" }
                    )
                }
            }
        }
        "dex" -> ProtoMenuSheet(
            title = stringResource(R.string.install_dexopt),
            plain = stringResource(R.string.inst_dexopt_sheet_plain),
            doneLabel = stringResource(android.R.string.cancel),
            onDismiss = { sheet = null }
        ) {
            ProtoMenuSection {
                ProtoChips {
                    DexoptFilters.forEach { (text, value) ->
                        ProtoChip(stringResource(text), on = (options.dexoptFilter ?: "") == value, onClick = {
                            options = options.copy(dexoptFilter = value.ifBlank { null }); sheet = null
                        })
                    }
                }
            }
        }
        "referrer", "src-other" -> {
            val referrer = sheet == "referrer"
            var value by remember(sheet) { mutableStateOf((if (referrer) options.referrer else options.installerPackage).orEmpty()) }
            PdDialog(
                title = stringResource(if (referrer) R.string.install_referrer else R.string.install_spoof_source),
                onDismiss = { sheet = null },
                dismissLabel = stringResource(android.R.string.cancel),
                confirmLabel = stringResource(R.string.inst_save),
                onConfirm = {
                    val v = value.trim().ifEmpty { null }
                    options = if (referrer) options.copy(referrer = v) else options.copy(installerPackage = v)
                    sheet = null
                }
            ) {
                PdDialogText(stringResource(if (referrer) R.string.install_referrer_desc else R.string.install_spoof_source_desc))
                PdField(
                    label = stringResource(if (referrer) R.string.inst_referrer_field else R.string.inst_src_field),
                    value = value, onValueChange = { value = it },
                    placeholder = if (referrer) "https://…" else "com.android.vending"
                )
            }
        }
        "uninstall" -> details?.let { d ->
            UninstallDialog(
                app = UnApp(
                    label = label, packageName = d.packageName, versionName = installed?.versionName,
                    size = null, system = false, removed = false, color = seedColor.takeIf { seed != null }
                ),
                seed = seed != null,
                onDismiss = { sheet = null },
                onDone = {
                    sheet = null
                    result = null; output = ""; lastOptions = null
                    refresh++
                }
            )
        }
    }
}

/** A switch row of the options groups. */
@Composable
private fun OptionRow(label: Int, plain: String, checked: Boolean, enabled: Boolean, strong: Boolean = false, onChange: (Boolean) -> Unit) {
    ProtoRow(stringResource(label), plain = plain, labelWeight = if (strong) FontWeight.Bold else null, onClick = if (enabled) ({ onChange(!checked) }) else null) {
        ExpressiveSwitch(checked = checked, onCheckedChange = if (enabled) onChange else null, enabled = enabled)
    }
}

/** The package's own details: name, version, installed copy, target SDK, parts and permissions. */
@Composable
private fun DetailsGroup(
    d: PackageInspect.Details,
    installed: PackageInspect.Installed?,
    parts: List<DocumentRead.Part>,
    seedColor: Color?,
    label: String,
    onPermissions: () -> Unit,
) {
    val context = LocalContext.current
    val cs = MaterialTheme.colorScheme
    val unknown = installed != null && installed.versionName == null && installed.versionCode == null
    val older = !unknown && installed != null && d.versionCode > 0 && installed.versionCode != null && d.versionCode < installed.versionCode
    val compare = when {
        installed == null -> stringResource(R.string.install_details_not_installed_note)
        unknown -> stringResource(R.string.install_details_unknown_note)
        d.versionCode > 0 && installed.versionCode != null && d.versionCode < installed.versionCode ->
            stringResource(R.string.inst_cmp_downgrade, installed.versionName ?: installed.versionCode.toString())
        d.versionCode > 0 && installed.versionCode != null && d.versionCode == installed.versionCode ->
            stringResource(R.string.install_details_same)
        else -> stringResource(R.string.inst_cmp_update)
    }
    val rows = buildList<@Composable () -> Unit> {
        add {
            ProtoRow(
                label, plain = d.packageName,
                lead = {
                    if (seedColor == null && installed != null && !unknown) {
                        ProtoAvatar(label, cs.primary) { AppIcon(d.packageName, size = protoAvatarSize()) }
                    } else ProtoAvatar(label, seedColor ?: cs.primary)
                }
            )
        }
        add { ProtoRow(stringResource(R.string.install_details_version)) { ProtoValue(d.versionName ?: d.versionCode.toString()) } }
        add {
            ProtoRow(stringResource(R.string.install_details_installed), plain = compare, plainColor = if (older) cs.error else null) {
                ProtoValue(
                    installed?.versionName ?: installed?.versionCode?.toString()
                    ?: stringResource(if (installed == null) R.string.install_details_not_installed else R.string.install_details_unknown)
                )
            }
        }
        if (d.targetSdk > 0) add {
            val name = androidVersion(d.targetSdk)
            ProtoRow(
                stringResource(R.string.install_details_target),
                plain = if (d.minSdk > 0) stringResource(R.string.inst_min_sdk, "Android " + androidVersion(d.minSdk)) else null
            ) { ProtoValue(stringResource(R.string.inst_target_value, d.targetSdk, "Android $name")) }
        }
        if (parts.size > 1) {
            add {
                ProtoRow(stringResource(R.string.inst_split), plain = stringResource(R.string.inst_split_plain)) {
                    ProtoValue(stringResource(R.string.inst_split_parts, parts.size))
                }
            }
            parts.forEach { part ->
                add {
                    ProtoRow(
                        partLabel(context, part.file), plain = part.file,
                        modifier = Modifier.padding(start = 16.dp)
                    ) { ProtoValue(Formatter.formatShortFileSize(context, part.size)) }
                }
            }
        }
        add {
            val preview = permissionPreview(context, d.permissions)
            ProtoRow(
                stringResource(R.string.install_details_permissions, d.permissions.size),
                plain = preview,
                onClick = if (d.permissions.isNotEmpty()) onPermissions else null
            ) { if (d.permissions.isNotEmpty()) ProtoValue(stringResource(R.string.inst_view)) }
        }
    }
    ProtoGroup(rows = rows)
}

/** Android's own version number for an API level ("9" for 28, "12L" for 32). */
private fun androidVersion(sdk: Int): String = when (sdk) {
    in 1..20 -> "4"
    21 -> "5"
    22 -> "5.1"
    23 -> "6"
    24 -> "7"
    25 -> "7.1"
    26 -> "8"
    27 -> "8.1"
    28 -> "9"
    32 -> "12L"
    else -> (sdk - 19 - if (sdk > 32) 1 else 0).toString()
}

/** A split part's plain name, from bundletool's naming: base, an ABI, a density or a language. */
private fun partLabel(context: Context, file: String): String {
    val name = file.substringAfterLast('/').removeSuffix(".apk").removeSuffix(".APK")
    if (name.equals("base", true) || name.startsWith("base-", true) && !name.contains("config", true)) return context.getString(R.string.inst_part_base)
    val config = name.substringAfter("config.", "").ifEmpty { name.substringAfterLast('-') }.lowercase()
    return when {
        config.contains("arm") || config.contains("x86") || config.contains("mips") -> context.getString(R.string.inst_part_abi)
        config.endsWith("dpi") -> context.getString(R.string.inst_part_dpi)
        config.length in 2..3 && config.all { it.isLetter() } -> {
            val language = Locale(config).getDisplayLanguage(Locale.getDefault())
            if (language.isNotBlank() && !language.equals(config, true)) context.getString(R.string.inst_part_language, language)
            else context.getString(R.string.inst_part_other)
        }
        else -> context.getString(R.string.inst_part_other)
    }
}

/** Short names for the permissions people ask about first, in that order. */
private val PermissionShort = listOf(
    "android.permission.CAMERA" to "Camera",
    "android.permission.RECORD_AUDIO" to "microphone",
    "android.permission.ACCESS_FINE_LOCATION" to "location",
    "android.permission.ACCESS_COARSE_LOCATION" to "location",
    "android.permission.ACCESS_BACKGROUND_LOCATION" to "location",
    "android.permission.READ_CONTACTS" to "contacts",
    "android.permission.READ_SMS" to "SMS",
    "android.permission.RECEIVE_SMS" to "SMS",
    "android.permission.CALL_PHONE" to "phone calls",
    "android.permission.READ_PHONE_STATE" to "phone status",
    "android.permission.READ_CALL_LOG" to "call log",
    "android.permission.READ_CALENDAR" to "calendar",
    "android.permission.BODY_SENSORS" to "body sensors",
    "android.permission.READ_MEDIA_IMAGES" to "photos",
    "android.permission.READ_EXTERNAL_STORAGE" to "storage",
    "android.permission.POST_NOTIFICATIONS" to "notifications",
)

/** "Camera, microphone, location and 35 more". */
private fun permissionPreview(context: Context, permissions: List<String>): String {
    if (permissions.isEmpty()) return context.getString(R.string.inst_perms_none)
    val shortNames = PermissionShort.filter { it.first in permissions }.map { it.second }.distinct().take(3)
    val names = (shortNames + permissions.filter { p -> PermissionShort.none { it.first == p } }
        .map { humanize(it) }).distinct().take(3)
        .mapIndexed { i, s -> if (i == 0) s.replaceFirstChar { it.titlecase() } else s }
    val rest = permissions.size - names.size
    return if (rest > 0) context.getString(R.string.inst_perms_more, names.joinToString(", "), rest) else names.joinToString(", ")
}

/** Each permission as (name, what Android calls it), most-asked first. */
private fun permissionLabels(context: Context, permissions: List<String>): List<Pair<String, String>> {
    val pm = context.packageManager
    val order = PermissionShort.map { it.first }
    return permissions.sortedBy { order.indexOf(it).let { i -> if (i < 0) Int.MAX_VALUE else i } }.map { name ->
        val text = runCatching { pm.getPermissionInfo(name, 0).loadLabel(pm).toString() }.getOrNull()
            ?.takeIf { it.isNotBlank() && it != name } ?: humanize(name)
        name to text.replaceFirstChar { it.titlecase() }
    }
}

private fun humanize(permission: String): String =
    permission.substringAfterLast('.').replace('_', ' ').lowercase()

private fun myUserId(): Int = Process.myUserHandle().hashCode()

/** Other profiles of this user (a work profile), by user id. */
private fun workProfiles(context: Context): List<Int> = runCatching {
    val um = context.getSystemService(Context.USER_SERVICE) as UserManager
    val me = Process.myUserHandle()
    um.userProfiles.filter { it != me }.map { it.hashCode() }
}.getOrDefault(emptyList())

private fun userLabel(context: Context, user: String): String = when (user) {
    "current" -> context.getString(R.string.install_user_current)
    "all" -> context.getString(R.string.install_user_all)
    else -> context.getString(R.string.inst_user_work, user.toIntOrNull() ?: 0)
}

/** What a refused install means, in a sentence, from `pm`'s INSTALL_FAILED_* code. */
internal fun failureReason(context: Context, outcome: AppInstall.Outcome.Failed, label: String, installedVersion: String?): String {
    val text = outcome.message + "\n" + outcome.output
    fun has(code: String) = text.contains(code)
    return when {
        has("INSTALL_FAILED_UPDATE_INCOMPATIBLE") || has("INCONSISTENT_CERTIFICATES") || has("SHARED_USER_INCOMPATIBLE") ->
            context.getString(R.string.inst_why_signature, label)
        has("INSTALL_FAILED_VERSION_DOWNGRADE") -> context.getString(R.string.inst_why_downgrade, installedVersion ?: "")
        has("INSTALL_FAILED_INSUFFICIENT_STORAGE") -> context.getString(R.string.inst_why_storage)
        has("INSTALL_FAILED_OLDER_SDK") -> context.getString(R.string.inst_why_sdk)
        has("INSTALL_FAILED_DEPRECATED_SDK_VERSION") -> context.getString(R.string.inst_why_old_target)
        has("INSTALL_FAILED_NO_MATCHING_ABIS") -> context.getString(R.string.inst_why_abi)
        has("INSTALL_FAILED_TEST_ONLY") -> context.getString(R.string.inst_why_test)
        has("INSTALL_FAILED_MISSING_SPLIT") -> context.getString(R.string.inst_why_split)
        has("INSTALL_FAILED_INVALID_APK") || has("INSTALL_PARSE_FAILED") -> context.getString(R.string.inst_why_invalid)
        has("INSTALL_FAILED_VERIFICATION_FAILURE") || has("INSTALL_FAILED_VERIFICATION_TIMEOUT") -> context.getString(R.string.inst_why_verify)
        has("INSTALL_FAILED_USER_RESTRICTED") -> context.getString(R.string.inst_why_restricted)
        has("INSTALL_FAILED_ABORTED") -> context.getString(R.string.inst_why_aborted)
        has("INSTALL_FAILED_DUPLICATE_PERMISSION") -> context.getString(R.string.inst_why_permission)
        outcome.output.isBlank() && outcome.message.isNotBlank() -> outcome.message
        else -> context.getString(R.string.inst_why_other)
    }
}

private data class AppliedRow(val label: String, val flag: String?, val note: String?)

/**
 * What the install was told to do, read back from the flags it ran with: a switch that is on and
 * left nothing behind (the target SDK bypass before Android 14) shows as skipped.
 */
private fun appliedRows(context: Context, options: AppInstall.Options?, flags: List<String>, bypassExists: Boolean): List<AppliedRow> {
    if (options == null) return emptyList()
    val rows = ArrayList<AppliedRow>()
    fun on(set: Boolean, label: Int, flag: String) {
        if (set) rows += AppliedRow(context.getString(label), flag.takeIf { it in flags }, null)
    }
    on(options.replace, R.string.install_replace, "-r")
    on(options.downgrade, R.string.install_downgrade, "-d")
    on(options.grantAll, R.string.install_grant_all, "-g")
    on(options.allowTest, R.string.install_allow_test, "-t")
    on(options.keepRunning, R.string.install_keep_running, "--dont-kill")
    on(options.skipVerification, R.string.install_skip_verification, "--skip-verification")
    if (options.bypassLowTargetSdk) {
        val flag = "--bypass-low-target-sdk-block"
        rows += AppliedRow(
            context.getString(R.string.install_bypass_sdk), flag.takeIf { it in flags },
            if (bypassExists) null else context.getString(R.string.install_option_unsupported)
        )
    }
    if (options.user != "current") rows += AppliedRow(context.getString(R.string.install_user), "--user ${options.user}".takeIf { "--user" in flags }, null)
    if (options.location in 1..2) rows += AppliedRow(context.getString(R.string.install_location), "--install-location ${options.location}".takeIf { "--install-location" in flags }, null)
    options.installerPackage?.let { rows += AppliedRow(context.getString(R.string.install_spoof_source), "-i $it".takeIf { "-i" in flags }, null) }
    on(options.instant, R.string.install_instant, "--instant")
    on(options.rollback, R.string.install_rollback, "--enable-rollback")
    on(options.ignoreDexoptProfile, R.string.install_ignore_dexopt, "--ignore-dexopt-profile")
    options.dexoptFilter?.let { rows += AppliedRow(context.getString(R.string.install_dexopt), it.takeIf { "--dexopt-compiler-filter" in flags }, null) }
    options.referrer?.let { rows += AppliedRow(context.getString(R.string.install_referrer), "--referrer".takeIf { f -> f in flags }, null) }
    return rows
}

/**
 * The intent that opens [packageName], including apps that only put a launcher on Android TV.
 */
internal fun launcherIntent(context: Context, packageName: String): Intent? = runCatching {
    context.packageManager.getLaunchIntentForPackage(packageName)
        ?: context.packageManager.queryIntentActivities(
            Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER).setPackage(packageName),
            PackageManager.MATCH_DEFAULT_ONLY
        ).firstOrNull()?.let { activity ->
            Intent(Intent.ACTION_MAIN)
                .addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER)
                .setComponent(ComponentName(activity.activityInfo.packageName, activity.activityInfo.name))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
}.getOrNull()

/* ---------- seed data: the prototype's Instagram and Telegram ---------- */

private val SeedPermissions = listOf(
    "CAMERA", "RECORD_AUDIO", "ACCESS_FINE_LOCATION", "READ_CONTACTS", "POST_NOTIFICATIONS", "INTERNET",
    "ACCESS_COARSE_LOCATION", "ACCESS_NETWORK_STATE", "ACCESS_WIFI_STATE", "BLUETOOTH_CONNECT", "READ_MEDIA_IMAGES",
    "READ_MEDIA_VIDEO", "READ_MEDIA_AUDIO", "VIBRATE", "WAKE_LOCK", "FOREGROUND_SERVICE", "RECEIVE_BOOT_COMPLETED",
    "READ_PHONE_STATE", "GET_ACCOUNTS", "USE_BIOMETRIC", "USE_FINGERPRINT", "CHANGE_NETWORK_STATE",
    "MODIFY_AUDIO_SETTINGS", "NFC", "READ_CALENDAR", "WRITE_CALENDAR", "SCHEDULE_EXACT_ALARM",
    "USE_FULL_SCREEN_INTENT", "ACCESS_MEDIA_LOCATION", "READ_EXTERNAL_STORAGE", "WRITE_EXTERNAL_STORAGE",
    "FOREGROUND_SERVICE_DATA_SYNC", "REQUEST_INSTALL_PACKAGES", "SYSTEM_ALERT_WINDOW", "BLUETOOTH_SCAN",
    "CALL_PHONE", "READ_SMS", "READ_SYNC_SETTINGS", "WRITE_SYNC_SETTINGS", "READ_PROFILE", "MANAGE_OWN_CALLS",
).map { "android.permission.$it" }

private val SeedApk = PackageInspect.Details(
    "Instagram", "com.instagram.android", "312.0.0.32", 312_000_032, 35, 28, SeedPermissions.take(38)
)
private val SeedSplit = PackageInspect.Details(
    "Telegram", "org.telegram.messenger", "11.4.2", 11_040_200, 35, 23, SeedPermissions.take(41)
)
private val SeedParts = listOf(
    DocumentRead.Part("base.apk", 61_000_000),
    DocumentRead.Part("split_config.arm64_v8a.apk", 14_800_000),
    DocumentRead.Part("split_config.xxhdpi.apk", 2_100_000),
    DocumentRead.Part("split_config.en.apk", 600_000),
)
