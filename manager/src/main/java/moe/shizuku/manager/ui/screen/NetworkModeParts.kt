package moe.shizuku.manager.ui.screen

import android.content.Context
import android.content.pm.PackageManager
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import moe.shizuku.manager.R
import moe.shizuku.manager.manage.NetworkMode
import moe.shizuku.manager.manage.NetworkModeControl
import moe.shizuku.manager.manage.NetworkModeCycle
import moe.shizuku.manager.manage.NetworkModePrefs
import moe.shizuku.manager.manage.TargetSim
import moe.shizuku.manager.manage.descriptionRes
import moe.shizuku.manager.manage.labelRes
import moe.shizuku.manager.ui.component.ProtoIcons
import moe.shizuku.manager.ui.component.ProtoMenuRows
import moe.shizuku.manager.ui.component.ProtoRow
import moe.shizuku.manager.ui.component.ProtoRowIcon
import moe.shizuku.manager.ui.component.protoMenuSep
import moe.shizuku.manager.utils.runShellCommand

/** The modes in upstream's order, which is also the order the tile cycle steps through. */
internal val NM_ORDER = NetworkMode.entries.filter { it != NetworkMode.UNKNOWN }

/** Modes that can stop calls or leave no signal: the screen asks before applying them. */
internal val NetworkMode.isOnly: Boolean
    get() = this == NetworkMode.FOUR_G_ONLY || this == NetworkMode.FIVE_G_ONLY || this == NetworkMode.TWO_G_ONLY

/** One SIM slot as the Target SIM rows show it. */
internal data class NmSlot(val slot: Int, val name: String?, val mode: NetworkMode, val data: Boolean)

/** Everything the screen, the tile explainer and the picker draw, read in one go off the main thread. */
internal data class NmSnapshot(
    val ready: Boolean,
    val target: TargetSim,
    val status: NetworkModeControl.Status,
    /** SIM 1 and SIM 2; null for an empty slot. */
    val slots: List<NmSlot?>,
) {
    val hasSims: Boolean
        get() = if (target == TargetSim.BOTH) status.sims.size >= 2 else status.sims.isNotEmpty()
    val anySim: Boolean get() = slots.any { it != null }
    val mode: NetworkMode? get() = status.mode.takeIf { ready && hasSims && it != NetworkMode.UNKNOWN }
    val dataSlot: NmSlot? get() = slots.firstOrNull { it?.data == true }
    /** Both SIMs with a mode each that differs: a warn hero instead of "could not read". */
    val differ: Boolean
        get() = target == TargetSim.BOTH && slots.all { it != null } &&
            slots[0]!!.mode != NetworkMode.UNKNOWN && slots[1]!!.mode != NetworkMode.UNKNOWN && slots[0]!!.mode != slots[1]!!.mode

    companion object {
        fun read(context: Context): NmSnapshot {
            val target = NetworkModePrefs.target()
            val status = NetworkModeControl.readStatus(context, target)
            if (!status.shizukuReady) return NmSnapshot(false, target, status, listOf(null, null))
            // Carrier names per slot ("Jio 4G,Airtel"), the same list the status bar reads.
            val names = runShellCommand("getprop gsm.sim.operator.alpha")?.trim()?.split(',').orEmpty()
            val dataSlot = NetworkModeControl.resolveSims(TargetSim.AUTO).firstOrNull()?.slotIndex
            val slots = listOf(TargetSim.SIM_1, TargetSim.SIM_2).mapIndexed { i, t ->
                if (NetworkModeControl.resolveSims(t).isEmpty()) null
                else NmSlot(
                    slot = i + 1,
                    name = names.getOrNull(i)?.trim()?.takeIf { it.isNotEmpty() },
                    mode = if (t == target) status.mode else NetworkModeControl.readStatus(context, t).mode,
                    data = dataSlot == i
                )
            }
            return NmSnapshot(true, target, status, slots)
        }
    }
}

/** Whether this device has a mobile radio at all (a Wi-Fi tablet has none). */
internal fun hasMobileRadio(context: Context): Boolean =
    context.packageManager.hasSystemFeature(PackageManager.FEATURE_TELEPHONY)

/** "SIM 1 · Jio", "SIM 2" or "both SIMs": where a change lands. */
internal fun nmWhere(context: Context, s: NmSnapshot): String {
    if (s.target == TargetSim.BOTH) return context.getString(R.string.network_mode_where_both)
    val slot = s.status.sims.firstOrNull()?.slotIndex?.takeIf { it >= 0 }?.let { s.slots.getOrNull(it) }
    if (slot != null) return slotName(context, slot)
    return context.getString(R.string.network_mode_where_sim, if (s.target == TargetSim.SIM_2) 2 else 1)
}

internal fun slotName(context: Context, slot: NmSlot): String =
    if (slot.name != null) context.getString(R.string.network_mode_where_sim_named, slot.slot, slot.name)
    else context.getString(R.string.network_mode_where_sim, slot.slot)

/** The tile's second line: Auto SIM, SIM 1, SIM 2 or Both SIMs. */
internal fun nmTileSub(context: Context, target: TargetSim): String = when (target) {
    TargetSim.AUTO -> context.getString(R.string.network_mode_tile_auto_sim)
    TargetSim.BOTH -> context.getString(R.string.network_mode_tile_both_sims)
    else -> context.getString(R.string.network_mode_tile_sim, target.slotIndex + 1)
}

/** The next mode a tap or the Switch button applies (upstream: an unknown mode starts the cycle). */
internal fun nmNext(s: NmSnapshot): NetworkMode =
    NetworkModeCycle.next(s.mode ?: NetworkMode.UNKNOWN, NetworkModePrefs.cycle())

/** The six modes as radio rows, for the Choose sheet and the tile picker ([inCycle]: the picker's badge). */
@Composable
internal fun NmModeRows(current: NetworkMode?, inCycle: List<NetworkMode>?, onPick: (NetworkMode) -> Unit) {
    val badge = stringResource(R.string.network_mode_in_cycle)
    ProtoMenuRows {
        NM_ORDER.forEachIndexed { i, m ->
            ProtoRow(
                label = stringResource(m.labelRes()), plain = stringResource(m.descriptionRes()),
                badge = if (inCycle != null && m in inCycle) badge else null,
                modifier = Modifier.protoMenuSep(i > 0), padding = PaddingValues(vertical = 9.dp),
                lead = { PdRadio(m == current) },
                onClick = { onPick(m) }
            )
        }
    }
}

/** The picker's last row: open the full settings. */
@Composable
internal fun NmSettingsRow(onClick: () -> Unit) {
    ProtoRow(
        label = stringResource(R.string.network_mode_settings), plain = stringResource(R.string.network_mode_settings_plain),
        lead = { ProtoRowIcon(ProtoIcons.settings, "settings") },
        modifier = Modifier.protoMenuSep(true), padding = PaddingValues(vertical = 9.dp),
        onClick = onClick
    )
}

/** Confirm before an "only" mode: it can stop calls or leave no signal. */
@Composable
internal fun NmConfirm(mode: NetworkMode, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val label = stringResource(mode.labelRes())
    val title = stringResource(R.string.network_mode_confirm_title, label)
    val text = stringResource(R.string.network_mode_confirm_body, context.getString(mode.descriptionRes()))
    val ok = stringResource(R.string.network_mode_confirm_ok, label)
    val cancel = stringResource(android.R.string.cancel)
    if (moe.shizuku.manager.ui.theme.LocalDesign.current == moe.shizuku.manager.ui.theme.Design.ONEUI) {
        moe.shizuku.manager.ui.component.ProtoAlert(title, text, ok, onConfirm, cancel, onDismiss)
        return
    }
    PdDialog(title = title, onDismiss = onDismiss, dismissLabel = cancel, confirmLabel = ok, onConfirm = onConfirm) {
        PdDialogText(text)
    }
}
