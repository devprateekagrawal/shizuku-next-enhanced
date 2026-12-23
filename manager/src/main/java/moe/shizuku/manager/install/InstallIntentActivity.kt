package moe.shizuku.manager.install

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.text.format.Formatter
import android.widget.Toast
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import moe.shizuku.manager.AppConstants
import moe.shizuku.manager.BuildConfig
import moe.shizuku.manager.MainActivity
import moe.shizuku.manager.R
import moe.shizuku.manager.receiver.ShizukuReceiverStarter
import moe.shizuku.manager.ui.component.AppIcon
import moe.shizuku.manager.ui.component.AppToast
import moe.shizuku.manager.ui.component.ProtoAvatar
import moe.shizuku.manager.ui.component.ProtoRow
import moe.shizuku.manager.ui.component.protoAvatarSize
import moe.shizuku.manager.ui.screen.PdBtn
import moe.shizuku.manager.ui.screen.PdDialog
import moe.shizuku.manager.ui.screen.PdRows
import moe.shizuku.manager.ui.screen.PdDialogText
import moe.shizuku.manager.ui.screen.PdPreview
import moe.shizuku.manager.ui.screen.failureReason
import moe.shizuku.manager.ui.screen.launcherIntent
import moe.shizuku.manager.ui.theme.ShizukuTheme
import moe.shizuku.manager.utils.AppLocale
import moe.shizuku.manager.utils.ShizukuStateMachine

/** Installs started from the dialog outlive it: "Hide" closes the dialog, not the install. */
private object IntentInstalls {
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
}

/**
 * "Install with Shizuku": what a tap on an APK, APKS, APKM or XAPK file in another app opens
 * (feature #7). Reads the package, shows what it is against the installed copy, and installs it
 * with Shizuku's default options; "More options" passes it on to the App installer screen.
 *
 * Debug seeds (`--es dbg 1 --es installer inst-intent[-split|-run|-done|-fail|-bad|-stopped]`)
 * show each state with the prototype's data and never install anything.
 */
class InstallIntentActivity : FragmentActivity() {

    private enum class Stage { READING, IDLE, RUNNING, DONE, FAILED, BAD }

    private var stage by mutableStateOf(Stage.READING)
    private var picked by mutableStateOf<DocumentRead.Picked?>(null)
    private var details by mutableStateOf<PackageInspect.Details?>(null)
    private var installed by mutableStateOf<PackageInspect.Installed?>(null)
    private var parts by mutableStateOf<List<DocumentRead.Part>>(emptyList())
    private var fileName by mutableStateOf("")
    private var outcome by mutableStateOf<AppInstall.Outcome?>(null)
    private var running by mutableStateOf(ShizukuStateMachine.isRunning())
    private var seed: String? = null
    private var uri: Uri? = null
    private var mime: String? = null
    private var handedOver = false
    private var installing = false

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(AppLocale.wrap(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        seed = if (BuildConfig.DEBUG && intent.getStringExtra("dbg") != null)
            intent.getStringExtra("installer")?.takeIf { it.startsWith("inst-intent") } else null
        moe.shizuku.manager.ui.DebugNav.handle(intent)
        uri = intent.data ?: streamOf(intent)
        mime = intent.type
        enableEdgeToEdge()
        if (seed != null) applySeed(seed!!) else if (uri == null) { finish(); return } else read(uri!!)
        setContent {
            ShizukuTheme {
                DisposableEffect(Unit) {
                    val listener: (ShizukuStateMachine.State) -> Unit = { running = it == ShizukuStateMachine.State.RUNNING }
                    if (seed == null) ShizukuStateMachine.addListener(listener)
                    onDispose { ShizukuStateMachine.removeListener(listener) }
                }
                IntentDialog()
            }
        }
    }

    @Suppress("DEPRECATION")
    private fun streamOf(intent: Intent): Uri? =
        if (intent.action == Intent.ACTION_SEND) {
            if (Build.VERSION.SDK_INT >= 33) intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
            else intent.getParcelableExtra(Intent.EXTRA_STREAM)
        } else null

    private fun read(uri: Uri) {
        lifecycleScope.launch {
            fileName = DocumentRead.meta(this@InstallIntentActivity, uri).first?.substringAfterLast('/') ?: ""
            val next = runCatching { DocumentRead.open(this@InstallIntentActivity, uri) }.getOrNull()
            if (next == null) { stage = Stage.BAD; return@launch }
            picked = next
            fileName = DocumentRead.displayName(next.source)
            val read = PackageInspect.read(this@InstallIntentActivity, next.source.target, next.source.cached)
            if (read == null) { stage = Stage.BAD; return@launch }
            installed = PackageInspect.installed(read.packageName)
            parts = DocumentRead.parts(next.source)
            details = read
            stage = Stage.IDLE
        }
    }

    private fun install() {
        val current = picked ?: return
        if (seed != null || installing) return
        installing = true
        stage = Stage.RUNNING
        val label = details?.let { PackageInspect.title(it, fileName) } ?: fileName
        val app = applicationContext
        IntentInstalls.scope.launch {
            val result = try {
                current.source.install(AppInstall.Options())
            } catch (e: Exception) {
                AppInstall.Outcome.Failed(e.message ?: app.getString(R.string.catalog_install_failed))
            }
            installing = false
            if (isDestroyed || isFinishing) {
                AppToast.makeText(
                    app,
                    app.getString(if (result is AppInstall.Outcome.Done) R.string.inst_result_done else R.string.inst_result_failed, label),
                    Toast.LENGTH_SHORT
                ).show()
                if (!handedOver) current.source.release()
                return@launch
            }
            outcome = result
            if (result is AppInstall.Outcome.Done) {
                val before = installed
                installed = details?.let { PackageInspect.installed(it.packageName) }
                beforeVersion = before?.versionName
            }
            stage = if (result is AppInstall.Outcome.Done) Stage.DONE else Stage.FAILED
        }
    }

    private var beforeVersion by mutableStateOf<String?>(null)

    /** Hands the package (and any result) to the App installer screen, then closes. */
    private fun moreOptions() {
        val current = picked
        if (seed == null && current != null) {
            handedOver = true
            InstallerHandoff.give(current, outcome)
            startActivity(
                Intent(this, MainActivity::class.java)
                    .putExtra(AppConstants.EXTRA_OPEN_INSTALLER, true)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            )
        }
        finish()
    }

    /** Lets another installer (Android's own first) take the original file. */
    private fun androidInstaller() {
        val source = uri
        if (seed != null || source == null) { finish(); return }
        val view = Intent(Intent.ACTION_VIEW).setDataAndType(source, mime ?: contentResolver.getType(source) ?: "application/vnd.android.package-archive")
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        val handlers = runCatching {
            packageManager.queryIntentActivities(view, PackageManager.MATCH_DEFAULT_ONLY)
        }.getOrDefault(emptyList()).map { it.activityInfo }.filter { it.packageName != packageName }
        val preferred = listOf("com.google.android.packageinstaller", "com.android.packageinstaller")
        val chosen = handlers.firstOrNull { it.packageName in preferred } ?: handlers.firstOrNull()
        if (chosen == null) {
            AppToast.makeText(this, getString(R.string.inst_no_android_installer), Toast.LENGTH_SHORT).show()
            return
        }
        runCatching { startActivity(view.setClassName(chosen.packageName, chosen.name)) }
            .onFailure { AppToast.makeText(this, getString(R.string.inst_no_android_installer), Toast.LENGTH_SHORT).show() }
        finish()
    }

    override fun onDestroy() {
        super.onDestroy()
        if (isFinishing && !handedOver && !installing) picked?.source?.release()
    }

    @Composable
    private fun IntentDialog() {
        val context = this
        val d = details
        val label = d?.let { PackageInspect.title(it, fileName) } ?: fileName
        val stopped = if (seed != null) seed == "inst-intent-stopped" else !running
        val split = parts.size > 1
        val title = stringResource(if (stage == Stage.BAD) R.string.inst_intent_bad_title else R.string.inst_intent_title)

        val buttons: List<PdBtn> = when {
            stage == Stage.READING -> listOf(PdBtn(stringResource(android.R.string.cancel)) { finish() })
            stage == Stage.BAD -> listOf(PdBtn(stringResource(R.string.inst_close)) { finish() })
            stage == Stage.RUNNING -> listOf(PdBtn(stringResource(R.string.inst_hide)) { finish() })
            stage == Stage.DONE -> buildList {
                add(PdBtn(stringResource(R.string.inst_done_button)) { finish() })
                val open = d?.packageName?.let { launcherIntent(context, it) }
                if (open != null || seed != null) add(PdBtn(stringResource(R.string.install_open), strong = true) {
                    if (seed == null && open != null) runCatching { startActivity(open) }
                    finish()
                })
            }
            stage == Stage.FAILED -> listOf(
                PdBtn(stringResource(R.string.inst_close)) { finish() },
                PdBtn(stringResource(R.string.inst_details), strong = true) { moreOptions() },
            )
            stopped -> listOf(
                PdBtn(stringResource(android.R.string.cancel)) { finish() },
                PdBtn(stringResource(R.string.inst_android_installer)) { androidInstaller() },
                PdBtn(stringResource(R.string.inst_start_shizuku), strong = true) {
                    if (seed == null) ShizukuReceiverStarter.start(context, userInitiated = true, reason = "install-intent")
                },
            )
            else -> listOf(
                PdBtn(stringResource(android.R.string.cancel)) { finish() },
                PdBtn(stringResource(R.string.inst_more_options)) { moreOptions() },
                PdBtn(stringResource(R.string.install_action), strong = true) { install() },
            )
        }

        PdDialog(
            title = title,
            onDismiss = { if (stage != Stage.RUNNING) finish() },
            dismissLabel = "",
            buttons = buttons,
        ) {
            if (stage == Stage.READING) {
                PdDialogText(stringResource(R.string.inst_intent_reading))
                LinearProgressIndicator(Modifier.fillMaxWidth().padding(top = 10.dp, bottom = 4.dp))
                return@PdDialog
            }
            if (stage == Stage.BAD) {
                PdDialogText(stringResource(R.string.inst_intent_bad, fileName), color = MaterialTheme.colorScheme.error)
                return@PdDialog
            }
            if (d != null) {
                PdRows(listOf<@Composable () -> Unit>({
                    ProtoRow(
                        label, plain = d.packageName,
                        lead = {
                            val color = seedColor
                            if (color != null) ProtoAvatar(label, color)
                            else ProtoAvatar(label, MaterialTheme.colorScheme.primary) { AppIcon(d.packageName, size = protoAvatarSize()) }
                        },
                        padding = PaddingValues(vertical = 6.dp)
                    )
                }))
                val size = picked?.size ?: seedSize
                val kv = buildList {
                    add(stringResource(R.string.inst_kv_file) to fileName)
                    add(stringResource(R.string.install_details_version) to (d.versionName ?: d.versionCode.toString()))
                    add(
                        stringResource(R.string.install_details_installed) to
                            (installed?.versionName ?: stringResource(if (installed == null) R.string.install_details_not_installed else R.string.install_details_unknown))
                    )
                    if (split) add(stringResource(R.string.inst_split) to stringResource(R.string.inst_kv_split, parts.size, size?.let { Formatter.formatShortFileSize(context, it) } ?: "?"))
                    else if (size != null) add(stringResource(R.string.inst_kv_size) to Formatter.formatShortFileSize(context, size))
                    add(stringResource(R.string.inst_kv_permissions) to d.permissions.size.toString())
                }
                KvList(kv)
            }
            when (stage) {
                Stage.RUNNING -> {
                    PdDialogText(stringResource(R.string.inst_intent_running))
                    LinearProgressIndicator(Modifier.fillMaxWidth().padding(top = 10.dp, bottom = 4.dp))
                }
                Stage.DONE -> {
                    val from = beforeVersion
                    val to = d?.versionName
                    StatusLine(
                        if (from != null && to != null) stringResource(R.string.inst_intent_done, from, to) else stringResource(R.string.inst_intent_done_new),
                        ok = true
                    )
                }
                Stage.FAILED -> {
                    val failed = outcome as? AppInstall.Outcome.Failed
                    val reason = when {
                        failed == null -> ""
                        (failed.message + failed.output).contains("INSTALL_FAILED_UPDATE_INCOMPATIBLE") -> stringResource(R.string.inst_intent_fail_signature)
                        else -> failureReason(context, failed, label, installed?.versionName).replaceFirstChar { it.lowercase() }
                    }
                    StatusLine(stringResource(R.string.inst_intent_fail, reason), ok = false)
                    val code = Regex("INSTALL_[A-Z_]+").find(failed?.output.orEmpty() + " " + failed?.message.orEmpty())?.value
                        ?: failed?.output?.trim()?.takeIf { it.isNotEmpty() }
                    if (code != null) PdPreview(stringResource(R.string.inst_output), code)
                }
                else -> if (stopped) StatusLine(stringResource(R.string.inst_intent_stopped), ok = false)
                else PdDialogText(compareLine(d, split))
            }
        }
    }

    @Composable
    private fun compareLine(d: PackageInspect.Details?, split: Boolean): String {
        val i = installed
        return when {
            d == null -> ""
            i == null -> if (split) stringResource(R.string.inst_intent_new_split, parts.size) else stringResource(R.string.inst_intent_new)
            i.versionCode != null && d.versionCode < i.versionCode -> stringResource(R.string.inst_cmp_downgrade, i.versionName ?: i.versionCode.toString())
            i.versionCode != null && d.versionCode == i.versionCode -> stringResource(R.string.inst_intent_same)
            else -> stringResource(R.string.inst_cmp_update)
        }
    }

    @Composable
    private fun KvList(rows: List<Pair<String, String>>) {
        val cs = MaterialTheme.colorScheme
        Column(Modifier.fillMaxWidth().padding(top = 6.dp, bottom = 8.dp)) {
            rows.forEach { (k, v) ->
                Row(Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
                    Text(k, fontSize = 13.sp, color = cs.onSurfaceVariant, modifier = Modifier.weight(1f))
                    Text(v, fontSize = 13.sp, color = cs.onSurface, fontWeight = FontWeight.Medium, textAlign = TextAlign.End, modifier = Modifier.weight(1.6f))
                }
            }
        }
    }

    @Composable
    private fun StatusLine(text: String, ok: Boolean) {
        val cs = MaterialTheme.colorScheme
        Text(
            text, fontSize = 14.sp, lineHeight = 19.sp,
            color = if (ok) Color(0xFF1E8E3E) else cs.error,
            modifier = Modifier.padding(top = 4.dp)
        )
    }

    /* ---------- seeds ---------- */

    private var seedColor: Color? = null
    private var seedSize: Long? = null

    private fun applySeed(id: String) {
        val split = id == "inst-intent-split"
        if (id == "inst-intent-bad") {
            fileName = "notes_backup.zip"; stage = Stage.BAD
            return
        }
        val perms = (1..(if (split) 41 else 38)).map { "android.permission.P$it" }
        if (split) {
            fileName = "Telegram_11.4.2.apkm"; seedSize = 78_500_000; seedColor = Color(0xFF2AABEE)
            details = PackageInspect.Details("Telegram", "org.telegram.messenger", "11.4.2", 11_040_200, 35, 23, perms)
            installed = null
            parts = listOf(
                DocumentRead.Part("base.apk", 61_000_000), DocumentRead.Part("split_config.arm64_v8a.apk", 14_800_000),
                DocumentRead.Part("split_config.xxhdpi.apk", 2_100_000), DocumentRead.Part("split_config.en.apk", 600_000),
            )
        } else {
            fileName = "Instagram_312.0.apk"; seedSize = 64_200_000; seedColor = Color(0xFFD62976)
            details = PackageInspect.Details("Instagram", "com.instagram.android", "312.0.0.32", 312_000_032, 35, 28, perms)
            installed = PackageInspect.Installed("311.2.0.18", 311_020_018)
        }
        stage = when (id) {
            "inst-intent-run" -> Stage.RUNNING
            "inst-intent-done" -> {
                beforeVersion = "311.2.0.18"; installed = PackageInspect.Installed("312.0.0.32", 312_000_032)
                outcome = AppInstall.Outcome.Done("Success", emptyList()); Stage.DONE
            }
            "inst-intent-fail" -> {
                outcome = AppInstall.Outcome.Failed(
                    "INSTALL_FAILED_UPDATE_INCOMPATIBLE: signatures do not match", "Failure [INSTALL_FAILED_UPDATE_INCOMPATIBLE]"
                ); Stage.FAILED
            }
            else -> Stage.IDLE
        }
    }
}
