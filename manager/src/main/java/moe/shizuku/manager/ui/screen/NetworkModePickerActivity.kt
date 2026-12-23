package moe.shizuku.manager.ui.screen

import android.app.KeyguardManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LoadingIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import moe.shizuku.manager.AppConstants
import moe.shizuku.manager.MainActivity
import moe.shizuku.manager.R
import moe.shizuku.manager.ShizukuSettings
import moe.shizuku.manager.manage.NetworkMode
import moe.shizuku.manager.manage.NetworkModeControl
import moe.shizuku.manager.manage.NetworkModePrefs
import moe.shizuku.manager.manage.TargetSim
import moe.shizuku.manager.manage.labelRes
import moe.shizuku.manager.ui.theme.ShizukuTheme
import moe.shizuku.manager.utils.AppLocale

/**
 * The Network mode tile's "Ask first" list (prototype `nmtile-pick`): the six modes with the
 * current one ticked and the tile cycle badged, a row to the full settings, and Cancel. Our own
 * themed dialog over a see-through activity, like the Private DNS chooser, so it follows the design.
 */
class NetworkModePickerActivity : FragmentActivity() {

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(AppLocale.wrap(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (ShizukuSettings.getSecureQuickTiles() &&
            (getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager)?.isKeyguardLocked == true
        ) {
            Toast.makeText(this, R.string.lab_switch_locked, Toast.LENGTH_SHORT).show()
            finish()
            return
        }
        enableEdgeToEdge()
        setContent {
            ShizukuTheme {
                NetworkModePicker(onFinish = { finish() })
            }
        }
    }
}

@Composable
private fun NetworkModePicker(onFinish: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var snap by remember { mutableStateOf<NmSnapshot?>(null) }
    var busy by remember { mutableStateOf(false) }
    var confirm by remember { mutableStateOf<NetworkMode?>(null) }
    val cycle = remember { NetworkModePrefs.cycle() }

    LaunchedEffect(Unit) {
        snap = withContext(Dispatchers.IO) { runCatching { NmSnapshot.read(context) }.getOrNull() }
    }

    fun toast(text: String) = Toast.makeText(context.applicationContext, text, Toast.LENGTH_SHORT).show()

    fun openSettings() {
        context.startActivity(
            Intent(context, MainActivity::class.java)
                .putExtra(AppConstants.EXTRA_OPEN_NETWORK_MODE, true)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        )
        onFinish()
    }

    fun apply(mode: NetworkMode) {
        confirm = null
        val s = snap
        if (s == null || !s.ready) { toast(context.getString(R.string.network_mode_shizuku_unavailable_open)); openSettings(); return }
        if (!s.hasSims) {
            toast(context.getString(if (s.target == TargetSim.BOTH) R.string.network_mode_both_sims_required else R.string.network_mode_no_sim))
            return
        }
        if (busy) return
        busy = true
        scope.launch {
            val outcome = withContext(Dispatchers.IO) { NetworkModeControl.applyMode(context.applicationContext, mode, s.target) }
            NetworkModeControl.updateTile(context.applicationContext)
            busy = false
            when (outcome) {
                NetworkModeControl.ApplyOutcome.SUCCESS -> { toast(context.getString(R.string.network_mode_switched, context.getString(mode.labelRes()))); onFinish() }
                NetworkModeControl.ApplyOutcome.SHIZUKU_UNAVAILABLE -> { toast(context.getString(R.string.network_mode_shizuku_unavailable_open)); openSettings() }
                NetworkModeControl.ApplyOutcome.NO_SIM -> toast(context.getString(R.string.network_mode_no_sim))
                NetworkModeControl.ApplyOutcome.FAILED -> toast(context.getString(R.string.network_mode_apply_failed))
            }
        }
    }

    val s = snap
    val where = when (s?.target ?: NetworkModePrefs.target()) {
        TargetSim.BOTH -> stringResource(R.string.network_mode_tile_both_sims)
        TargetSim.SIM_1 -> stringResource(R.string.network_mode_tile_sim, 1)
        TargetSim.SIM_2 -> stringResource(R.string.network_mode_tile_sim, 2)
        TargetSim.AUTO -> stringResource(R.string.network_mode_tile_sim, (s?.status?.sims?.firstOrNull()?.slotIndex ?: 0).coerceAtLeast(0) + 1)
    }

    val pending = confirm
    if (pending != null) {
        NmConfirm(pending, onConfirm = { apply(pending) }, onDismiss = { confirm = null })
        return
    }
    PdDialog(
        title = stringResource(R.string.network_mode_picker_title, where),
        onDismiss = { if (!busy) onFinish() },
        dismissLabel = stringResource(android.R.string.cancel),
    ) {
        if (s == null) {
            Box(Modifier.fillMaxWidth().padding(vertical = 16.dp), contentAlignment = Alignment.Center) { LoadingIndicator() }
            return@PdDialog
        }
        NmModeRows(current = s.mode, inCycle = cycle) { m ->
            if (busy) return@NmModeRows
            if (m.isOnly) confirm = m else apply(m)
        }
        NmSettingsRow(onClick = ::openSettings)
    }
}
