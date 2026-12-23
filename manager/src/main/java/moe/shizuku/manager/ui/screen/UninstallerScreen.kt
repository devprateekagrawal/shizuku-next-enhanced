package moe.shizuku.manager.ui.screen

import android.app.usage.StorageStatsManager
import android.app.usage.UsageStatsManager
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.os.Process
import android.provider.Settings
import android.text.format.Formatter
import android.widget.Toast
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import moe.shizuku.manager.BuildConfig
import moe.shizuku.manager.R
import moe.shizuku.manager.files.PrivilegedFiles
import moe.shizuku.manager.manage.InstalledPackages
import moe.shizuku.manager.receiver.ShizukuReceiverStarter
import moe.shizuku.manager.ui.DebugNav
import moe.shizuku.manager.ui.component.AppIcon
import moe.shizuku.manager.ui.component.AppToast
import moe.shizuku.manager.ui.component.ExpressiveSwitch
import moe.shizuku.manager.ui.component.ProtoAvatar
import moe.shizuku.manager.ui.component.ProtoBlock
import moe.shizuku.manager.ui.component.ProtoBtnKind
import moe.shizuku.manager.ui.component.ProtoButton
import moe.shizuku.manager.ui.component.ProtoChip
import moe.shizuku.manager.ui.component.ProtoChips
import moe.shizuku.manager.ui.component.ProtoEmpty
import moe.shizuku.manager.ui.component.ProtoGroup
import moe.shizuku.manager.ui.component.ProtoGroupFoot
import moe.shizuku.manager.ui.component.ProtoIcons
import moe.shizuku.manager.ui.component.ProtoMenuSection
import moe.shizuku.manager.ui.component.ProtoMenuSheet
import moe.shizuku.manager.ui.component.ProtoNote
import moe.shizuku.manager.ui.component.ProtoRow
import moe.shizuku.manager.ui.component.ProtoSearch
import moe.shizuku.manager.ui.component.ProtoSeg
import moe.shizuku.manager.ui.component.ProtoStopNote
import moe.shizuku.manager.ui.component.ProtoToolButton
import moe.shizuku.manager.ui.component.ScrollToTopButton
import moe.shizuku.manager.ui.component.TopAppBar
import moe.shizuku.manager.ui.component.protoAvatarSize
import moe.shizuku.manager.ui.component.protoStopNoteBottom
import moe.shizuku.manager.ui.theme.Design
import moe.shizuku.manager.ui.theme.LocalDesign
import moe.shizuku.manager.utils.ShizukuStateMachine

/**
 * Debug seeds for the App uninstaller: `--es detail UNINSTALLER --es installer <id>`. Seeds never
 * run `pm uninstall` or `pm install-existing`.
 */
internal val UNINSTALLER_SEEDS = setOf(
    "uninstaller", "uninstaller-stopped", "uninst-sys", "uninst-gone", "uninst-opts", "uninst-sysopt",
    "uninst-run", "uninst-done", "uninst-err",
)

/** An app the uninstaller lists. [color] is set only for seeds, which have no real icon. */
internal data class UnApp(
    val label: String,
    val packageName: String,
    val versionName: String?,
    val size: Long?,
    val system: Boolean,
    val removed: Boolean,
    val color: Color? = null,
    val lastUsed: Long = 0,
    val installedAt: Long = 0,
)

/** What an uninstall did, for the note on top of the list. */
internal data class UnDone(val app: UnApp, val kept: Boolean, val allUsers: Boolean)

private enum class UnTab { USER, SYSTEM, REMOVED }
private enum class UnSort { NAME, SIZE, USED, INSTALLED }

/** Apps that carry calls and mobile data: removing one can cut the phone's network. */
private fun isTelephony(pkg: String): Boolean =
    pkg == "com.android.phone" || pkg.startsWith("com.android.networkstack") ||
        pkg == "com.android.providers.telephony" || pkg == "com.android.server.telecom" ||
        pkg == "com.android.ims" || pkg == "com.android.ims.rcsservice" ||
        ((pkg.startsWith("com.qualcomm") || pkg.startsWith("com.qti") || pkg.startsWith("vendor.qti") || pkg.startsWith("com.mediatek")) &&
            listOf("ims", "ril", "radio", "data", "telephony").any { pkg.contains(it) })

/** Apps Android itself needs to show a screen at all. */
private fun isCore(pkg: String): Boolean = pkg == "com.android.systemui" || pkg == "com.android.settings" || pkg == "android"

/** Packages this screen never removes: Shizuku's own shell identity and this app. */
private fun refused(context: Context, pkg: String): Boolean = pkg == "com.android.shell" || pkg == context.packageName

private val PackageName = Regex("^[A-Za-z0-9_]+(\\.[A-Za-z0-9_]+)+$")

private fun myUser(): Int = Process.myUserHandle().hashCode()

/** `pm uninstall [-k] [--user N] pkg`: `--user` is left out only for all users of a user app. */
internal fun uninstallCommand(app: UnApp, keep: Boolean, allUsers: Boolean, user: Int): String = buildString {
    append("pm uninstall")
    if (keep) append(" -k")
    if (!(allUsers && !app.system)) append(" --user ").append(user)
    append(' ').append(app.packageName)
}

/**
 * Removing apps, including system apps for this user only, with the choices Android's own
 * uninstall does not give (upstream 8fbe626f's logic in our ProtoKit UI).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun UninstallerScreen(bottomPadding: Dp, onBack: () -> Unit, onOpenInstaller: (() -> Unit)? = null) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val design = LocalDesign.current

    val seed = if (BuildConfig.DEBUG) DebugNav.installer?.takeIf { it in UNINSTALLER_SEEDS } else null
    DisposableEffect(Unit) { onDispose { if (BuildConfig.DEBUG && DebugNav.installer in UNINSTALLER_SEEDS) DebugNav.installer = null } }

    var apps by remember { mutableStateOf<List<UnApp>?>(null) }
    var tab by remember { mutableStateOf(UnTab.USER) }
    var query by remember { mutableStateOf("") }
    var sort by remember { mutableStateOf(UnSort.NAME) }
    var sheet by remember { mutableStateOf(false) }
    var dialog by remember { mutableStateOf<UnApp?>(null) }
    var dialogSeed by remember { mutableStateOf<String?>(null) }
    var done by remember { mutableStateOf<UnDone?>(null) }
    var refresh by remember { mutableIntStateOf(0) }
    var shizukuUp by remember { mutableStateOf(ShizukuStateMachine.isRunning()) }

    DisposableEffect(Unit) {
        val listener: (ShizukuStateMachine.State) -> Unit = { shizukuUp = it == ShizukuStateMachine.State.RUNNING }
        ShizukuStateMachine.addListener(listener)
        onDispose { ShizukuStateMachine.removeListener(listener) }
    }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { if (seed == null) refresh++ }

    LaunchedEffect(refresh, shizukuUp) {
        if (seed != null) return@LaunchedEffect
        apps = withContext(Dispatchers.IO) { loadApps(context) }
    }

    LaunchedEffect(seed, DebugNav.request?.nonce) {
        if (seed == null) return@LaunchedEffect
        dialog = null; dialogSeed = null; done = null; query = ""
        apps = SeedUser + SeedSystem + SeedRemoved
        tab = when (seed) {
            "uninst-sys", "uninst-sysopt" -> UnTab.SYSTEM
            "uninst-gone" -> UnTab.REMOVED
            else -> UnTab.USER
        }
        when (seed) {
            "uninst-opts" -> { dialog = SeedUser[0]; dialogSeed = "opts" }
            "uninst-sysopt" -> { dialog = SeedSystem[2]; dialogSeed = "opts" }
            "uninst-err" -> { dialog = SeedUser[4]; dialogSeed = "err" }
            "uninst-run" -> { dialog = SeedUser[1]; dialogSeed = "run" }
            "uninst-done" -> {
                apps = apps!!.filter { it.packageName != SeedUser[0].packageName }
                done = UnDone(SeedUser[0], kept = true, allUsers = false)
            }
        }
    }

    val stopped = if (seed != null) seed == "uninstaller-stopped" else !shizukuUp
    val all = apps.orEmpty()
    val inTab = all.filter {
        when (tab) {
            UnTab.USER -> !it.system && !it.removed
            UnTab.SYSTEM -> it.system && !it.removed
            UnTab.REMOVED -> it.removed
        }
    }
    val q = query.trim()
    val shown = inTab.filter { q.isEmpty() || it.label.contains(q, true) || it.packageName.contains(q, true) }.let { list ->
        when (sort) {
            UnSort.NAME -> list.sortedBy { it.label.lowercase() }
            UnSort.SIZE -> list.sortedByDescending { it.size ?: -1 }
            UnSort.USED -> list.sortedByDescending { it.lastUsed }
            UnSort.INSTALLED -> list.sortedByDescending { it.installedAt }
        }
    }

    fun restore(app: UnApp) {
        if (seed != null) {
            AppToast.makeText(context, context.getString(R.string.un_restored, app.label), Toast.LENGTH_SHORT).show()
            return
        }
        if (!PackageName.matches(app.packageName)) return
        scope.launch {
            val ok = withContext(Dispatchers.IO) {
                runCatching { PrivilegedFiles.exec("pm install-existing --user ${myUser()} ${app.packageName}") }
                    .map { it.contains("installed for user", true) || it.contains("Success", true) }.getOrDefault(false)
            }
            AppToast.makeText(
                context, context.getString(if (ok) R.string.un_restored else R.string.un_restore_failed, app.label), Toast.LENGTH_SHORT
            ).show()
            if (ok) { done = null; refresh++ }
        }
    }

    Column(Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text(stringResource(R.string.tab_uninstaller)) },
            windowInsets = watchTopAppBarInsets(),
            navigationIcon = { IconButton(onClick = onBack) { Icon(ProtoIcons.back, contentDescription = null) } },
            actions = {
                if (onOpenInstaller != null) ProtoToolButton(ProtoIcons.download, stringResource(R.string.tab_install), onOpenInstaller)
                ProtoToolButton(ProtoIcons.sort, stringResource(R.string.un_sort_title), { sheet = true }, active = sort != UnSort.NAME)
            }
        )
        val listState = rememberLazyListState()
        // The result note is a new first item: the list keeps "intro" in place and would leave the
        // note scrolled off the top, so go to the top when it appears.
        LaunchedEffect(done) { if (done != null) listState.scrollToItem(0) }
        Box(Modifier.fillMaxWidth().weight(1f)) {
            LazyColumn(
                Modifier.fillMaxSize(), state = listState,
                contentPadding = PaddingValues(top = if (design == Design.APPLE) 8.dp else 4.dp, bottom = bottomPadding + 16.dp)
            ) {
                if (stopped) item("stopped") {
                    ProtoBlock(bottom = protoStopNoteBottom()) {
                        ProtoStopNote(
                            stringResource(R.string.proto_stopped_title), stringResource(R.string.proto_stopped_text), stringResource(R.string.action_start),
                            onStart = { if (seed == null) ShizukuReceiverStarter.start(context, userInitiated = true, reason = "uninstaller") }
                        )
                    }
                }
                done?.let { d ->
                    item("done") {
                        val canRestore = !d.allUsers && d.app.system || (!d.allUsers && d.kept)
                        ProtoBlock {
                            ProtoNote(
                                title = stringResource(if (d.allUsers) R.string.un_done_title_all else R.string.un_done_title, d.app.label),
                                text = stringResource(
                                    when {
                                        d.kept -> R.string.un_done_kept
                                        canRestore -> R.string.un_done_restorable
                                        else -> R.string.un_done_gone
                                    }
                                ),
                                icon = ProtoIcons.check,
                                actions = if (canRestore) ({
                                    ProtoButton(stringResource(R.string.un_restore), { restore(d.app) }, kind = ProtoBtnKind.TONAL, icon = ProtoIcons.restart, small = true)
                                }) else null
                            )
                        }
                    }
                }
                item("intro") { ProtoBlock { ProtoNote(stringResource(R.string.un_intro)) } }
                item("search") { ProtoBlock { ProtoSearch(query, { query = it }, stringResource(R.string.un_search)) } }
                item("seg") {
                    ProtoBlock {
                        ProtoSeg(
                            listOf(
                                UnTab.USER to stringResource(R.string.un_tab_user),
                                UnTab.SYSTEM to stringResource(R.string.un_tab_system),
                                UnTab.REMOVED to stringResource(R.string.un_tab_removed),
                            ),
                            tab, { tab = it }
                        )
                    }
                }
                if (apps == null) item("loading") {
                    ProtoBlock { LinearProgressIndicator(Modifier.fillMaxWidth()) }
                } else item("list") {
                    val plain = when {
                        tab == UnTab.REMOVED && inTab.isEmpty() -> null
                        tab == UnTab.SYSTEM -> stringResource(R.string.un_system_plain)
                        tab == UnTab.REMOVED -> stringResource(R.string.un_removed_plain)
                        else -> null
                    }
                    val title = pluralStringResource(R.plurals.un_count, shown.size, shown.size)
                    if (shown.isEmpty()) {
                        ProtoBlock {
                            ProtoEmpty(stringResource(if (tab == UnTab.REMOVED && inTab.isEmpty()) R.string.un_removed_empty else R.string.un_empty_search))
                        }
                    } else ProtoGroup(
                        title = title, plain = plain,
                        rows = shown.map { app ->
                            @Composable {
                                UnRow(app, onClick = { if (!app.removed) { dialog = app; dialogSeed = null } }) {
                                    if (app.removed) ProtoButton(stringResource(R.string.un_restore), { restore(app) }, kind = ProtoBtnKind.TONAL, icon = ProtoIcons.restart, small = true, enabled = !stopped)
                                }
                            }
                        }
                    )
                }
                item("foot") { ProtoGroupFoot(stringResource(R.string.un_footer)) }
            }
            ScrollToTopButton(listState, bottomPadding, Modifier.align(Alignment.BottomEnd))
        }
    }

    if (sheet) ProtoMenuSheet(
        title = stringResource(R.string.un_sort_title),
        doneLabel = stringResource(R.string.inst_done_button),
        onDismiss = { sheet = false }
    ) {
        ProtoMenuSection {
            ProtoChips {
                listOf(
                    UnSort.NAME to R.string.un_sort_name, UnSort.SIZE to R.string.un_sort_size,
                    UnSort.USED to R.string.un_sort_used, UnSort.INSTALLED to R.string.un_sort_installed,
                ).forEach { (s, label) -> ProtoChip(stringResource(label), on = sort == s, onClick = { sort = s }) }
            }
        }
    }

    dialog?.let { app ->
        UninstallDialog(
            app = app,
            seed = seed != null,
            seedStage = dialogSeed,
            onDismiss = { dialog = null; dialogSeed = null },
            onDone = { result ->
                dialog = null; dialogSeed = null
                done = result
                refresh++
            }
        )
    }
}

/** One app: avatar, name, the critical badge, and "pkg · version · size". */
@Composable
private fun UnRow(app: UnApp, onClick: () -> Unit, trailing: @Composable () -> Unit) {
    val context = LocalContext.current
    val cs = MaterialTheme.colorScheme
    val badge = when {
        isTelephony(app.packageName) -> stringResource(R.string.un_badge_calls)
        isCore(app.packageName) -> stringResource(R.string.un_badge_android)
        else -> null
    }
    val plain = listOfNotNull(
        app.packageName,
        app.versionName,
        if (app.removed) stringResource(R.string.un_data_kept) else app.size?.let { Formatter.formatShortFileSize(context, it) },
    ).joinToString(" · ")
    ProtoRow(
        app.label, plain = plain, badge = badge,
        lead = {
            if (app.color != null) ProtoAvatar(app.label, app.color)
            else ProtoAvatar(app.label, cs.primary) { AppIcon(app.packageName, size = protoAvatarSize()) }
        },
        onClick = if (app.removed) null else onClick,
        labelMaxLines = 1,
    ) { trailing() }
}

private enum class UnStage { OPTIONS, CONFIRM, RUNNING, FAILED }

/**
 * The uninstall dialog: keep data, this user or all users, the command it runs, and a second
 * confirm for apps the phone needs. A seed never runs the command.
 */
@Composable
internal fun UninstallDialog(
    app: UnApp,
    seed: Boolean,
    onDismiss: () -> Unit,
    onDone: (UnDone) -> Unit,
    /** Seed only: "opts", "run" or "err". */
    seedStage: String? = null,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val user = if (seed) 0 else myUser()
    val critical = isTelephony(app.packageName) || isCore(app.packageName)
    val isRefused = refused(context, app.packageName)
    var keep by remember(app) { mutableStateOf(app.system || seedStage == "opts") }
    var allUsers by remember(app) { mutableStateOf(seedStage == "run") }
    var stage by remember(app) {
        mutableStateOf(
            when (seedStage) {
                "run" -> UnStage.RUNNING
                "err" -> UnStage.FAILED
                else -> UnStage.OPTIONS
            }
        )
    }
    var output by remember(app) { mutableStateOf(if (seedStage == "err") "Failure [DELETE_FAILED_DEVICE_POLICY_MANAGER]" else "") }
    val command = uninstallCommand(app, keep, allUsers && !app.system, user)

    fun run() {
        if (seed || isRefused || !PackageName.matches(app.packageName)) return
        stage = UnStage.RUNNING
        val all = allUsers && !app.system
        scope.launch {
            val text = withContext(Dispatchers.IO) {
                runCatching { PrivilegedFiles.exec(command) }.fold({ it }, { it.message ?: "" })
            }
            if (text.contains("Success")) onDone(UnDone(app, keep, all))
            else { output = text.trim().ifEmpty { "Failure" }; stage = UnStage.FAILED }
        }
    }

    when (stage) {
        // Prototype `uninst-run`: the same dialog (title + app row), a "Removing…" line and a bar, no buttons.
        UnStage.RUNNING -> PdDialog(
            title = stringResource(R.string.un_dialog_title, app.label),
            onDismiss = {}, dismissLabel = "", buttons = emptyList()
        ) {
            PdRows(listOf<@Composable () -> Unit>({ UnDialogApp(app) }))
            Text(
                stringResource(R.string.un_removing, app.label), fontSize = 12.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 10.dp)
            )
            LinearProgressIndicator(Modifier.fillMaxWidth().padding(top = 6.dp, bottom = 4.dp))
        }
        UnStage.FAILED -> {
            val admin = output.contains("DEVICE_POLICY_MANAGER")
            val text = when {
                admin -> stringResource(R.string.un_fail_admin, app.label)
                output.contains("DELETE_FAILED_INTERNAL_ERROR") && app.system -> stringResource(R.string.un_fail_protected, app.label)
                output.contains("DELETE_FAILED_OWNER_BLOCKED") || output.contains("DELETE_FAILED_USER_RESTRICTED") -> stringResource(R.string.un_fail_owner, app.label)
                else -> stringResource(R.string.un_fail_other, app.label)
            }
            PdDialog(
                title = stringResource(R.string.un_fail_title),
                onDismiss = onDismiss,
                dismissLabel = stringResource(R.string.inst_close),
                buttons = buildList {
                    add(PdBtn(stringResource(R.string.inst_close), onClick = onDismiss))
                    if (admin) add(PdBtn(stringResource(R.string.un_open_admin), strong = true) {
                        if (!seed) openAdminSettings(context)
                        onDismiss()
                    })
                }
            ) {
                // Prototype `uninst-err`: the app row, the reason in red, then Android's output.
                PdRows(listOf<@Composable () -> Unit>({ UnDialogApp(app) }))
                DialogWarn(text)
                PdPreview(stringResource(R.string.inst_output), output)
            }
        }
        UnStage.CONFIRM -> PdDialog(
            title = stringResource(R.string.un_confirm_title, app.label),
            onDismiss = onDismiss,
            dismissLabel = stringResource(android.R.string.cancel),
            confirmLabel = stringResource(R.string.un_confirm_go),
            confirmDanger = true,
            onConfirm = { run() }
        ) {
            PdDialogText(
                stringResource(if (isTelephony(app.packageName)) R.string.un_critical_calls else R.string.un_critical_android, app.label)
            )
            PdPreview(stringResource(R.string.un_this_runs), command)
        }
        UnStage.OPTIONS -> PdDialog(
            title = stringResource(R.string.un_dialog_title, app.label),
            onDismiss = onDismiss,
            dismissLabel = stringResource(android.R.string.cancel),
            confirmLabel = stringResource(R.string.un_uninstall),
            confirmEnabled = !isRefused,
            confirmDanger = true,
            onConfirm = { if (critical) stage = UnStage.CONFIRM else run() }
        ) {
            PdRows(listOf<@Composable () -> Unit>({ UnDialogApp(app) }))
            if (isRefused) DialogWarn(stringResource(R.string.un_refused_shell))
            else if (critical) DialogWarn(
                stringResource(if (isTelephony(app.packageName)) R.string.un_critical_calls else R.string.un_critical_android, app.label)
            )
            PdRows(listOf<@Composable () -> Unit>(
            {
                ProtoRow(
                    stringResource(R.string.un_keep), plain = stringResource(R.string.un_keep_plain),
                    onClick = { keep = !keep }, padding = PaddingValues(vertical = 8.dp)
                ) { ExpressiveSwitch(checked = keep, onCheckedChange = { keep = it }) }
            },
            {
                ProtoRow(
                    stringResource(R.string.un_this_user),
                    plain = stringResource(if (app.system) R.string.un_this_user_sys else R.string.un_this_user_app),
                    lead = { PdRadio(!allUsers || app.system) },
                    onClick = { allUsers = false }, padding = PaddingValues(vertical = 8.dp)
                )
            },
            {
                ProtoRow(
                    stringResource(R.string.un_all_users),
                    plain = stringResource(if (app.system) R.string.un_all_users_sys else R.string.un_all_users_app),
                    lead = { PdRadio(allUsers && !app.system) },
                    onClick = if (app.system) null else ({ allUsers = true }),
                    padding = PaddingValues(vertical = 8.dp),
                    modifier = if (app.system) Modifier.alpha(0.45f) else Modifier
                )
            }
            ))
            PdPreview(stringResource(R.string.un_this_runs), command)
        }
    }
}

/** The app at the top of the uninstall dialog: avatar, name, package · size. */
@Composable
private fun UnDialogApp(app: UnApp) {
    val context = LocalContext.current
    val sizeText = app.size?.let { Formatter.formatShortFileSize(context, it) }
    ProtoRow(
        app.label, plain = listOfNotNull(app.packageName, sizeText).joinToString(" · "),
        lead = {
            if (app.color != null) ProtoAvatar(app.label, app.color)
            else ProtoAvatar(app.label, MaterialTheme.colorScheme.primary) { AppIcon(app.packageName, size = protoAvatarSize()) }
        },
        padding = PaddingValues(vertical = 6.dp)
    )
}

@Composable
private fun DialogWarn(text: String) {
    Text(text, color = MaterialTheme.colorScheme.error, fontSize = 13.sp, lineHeight = 18.sp, modifier = Modifier.padding(top = 10.dp, bottom = 4.dp))
}

private fun openAdminSettings(context: Context) {
    val admin = Intent().setClassName("com.android.settings", "com.android.settings.DeviceAdminSettings").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    try {
        context.startActivity(admin)
    } catch (_: Exception) {
        try {
            context.startActivity(Intent(Settings.ACTION_SECURITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (_: ActivityNotFoundException) {
        }
    }
}

/** Every app of this user, including ones removed for it whose copy is still on the phone. */
@Suppress("DEPRECATION")
private fun loadApps(context: Context): List<UnApp> {
    val pm = context.packageManager
    val infos: List<PackageInfo> = InstalledPackages.all(context, PackageManager.MATCH_UNINSTALLED_PACKAGES)
    val used: Map<String, Long> = runCatching {
        val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
        val now = System.currentTimeMillis()
        usm.queryAndAggregateUsageStats(now - 1000L * 60 * 60 * 24 * 365, now).mapValues { it.value.lastTimeUsed }
    }.getOrDefault(emptyMap())
    val storage = runCatching { context.getSystemService(Context.STORAGE_STATS_SERVICE) as StorageStatsManager }.getOrNull()
    return infos.mapNotNull { info ->
        val ai = info.applicationInfo ?: return@mapNotNull null
        val removed = (ai.flags and ApplicationInfo.FLAG_INSTALLED) == 0
        val size = runCatching {
            storage!!.queryStatsForPackage(ai.storageUuid, info.packageName, Process.myUserHandle()).let { it.appBytes + it.dataBytes + it.cacheBytes }
        }.getOrElse {
            (listOfNotNull(ai.sourceDir) + ai.splitSourceDirs.orEmpty()).sumOf { runCatching { File(it).length() }.getOrDefault(0L) }.takeIf { it > 0 }
        }
        UnApp(
            label = runCatching { ai.loadLabel(pm).toString() }.getOrDefault(info.packageName),
            packageName = info.packageName,
            versionName = info.versionName,
            size = if (removed) null else size,
            system = (ai.flags and ApplicationInfo.FLAG_SYSTEM) != 0,
            removed = removed,
            lastUsed = used[info.packageName] ?: 0,
            installedAt = info.firstInstallTime,
        )
    }
}

/* ---------- seed data: the prototype's lists ---------- */

private const val MB = 1_000_000L

private val SeedUser = listOf(
    UnApp("Instagram", "com.instagram.android", "311.2", 412 * MB, false, false, Color(0xFFD62976), 9, 5),
    UnApp("RailOne", "in.railone.app", "2.8.1", 96 * MB, false, false, Color(0xFFE65100), 7, 4),
    UnApp("Telegram", "org.telegram.messenger", "11.4.2", 1_200 * MB, false, false, Color(0xFF2AABEE), 8, 3),
    UnApp("Truecaller", "com.truecaller", "14.31", 188 * MB, false, false, Color(0xFF0087FF), 6, 2),
    UnApp("Work Policy", "com.example.mdm", "3.0", 24 * MB, false, false, Color(0xFF5F6368), 1, 1),
)
private val SeedSystem = listOf(
    UnApp("Facebook App Manager", "com.facebook.appmanager", "128.0", 18 * MB, true, false, Color(0xFF1877F2), 1, 1),
    UnApp("Glance", "com.glance.internet", "4.2", 64 * MB, true, false, Color(0xFF7B1FA2), 2, 1),
    UnApp("Phone services", "com.android.phone", "12", 22 * MB, true, false, Color(0xFF1E8E3E), 9, 1),
    UnApp("Network stack", "com.android.networkstack", "12", 9 * MB, true, false, Color(0xFF00897B), 9, 1),
)
private val SeedRemoved = listOf(
    UnApp("Hot Apps", "com.heytap.market.hot", "5.1", null, true, true, Color(0xFFF4511E)),
)
