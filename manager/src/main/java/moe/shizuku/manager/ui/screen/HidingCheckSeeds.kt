package moe.shizuku.manager.ui.screen

import moe.shizuku.manager.manage.Hiding
import moe.shizuku.manager.manage.HidingCheck
import moe.shizuku.manager.manage.HidingCheck.Kind
import moe.shizuku.manager.manage.Signal

/**
 * Debug builds only: the prototype's sample data for every state of the Hiding check, opened with
 * `--es detail HIDING_CHECK|HIDING_CHECK_APP --es hc STATE`, so the two can be compared.
 */
internal object HidingCheckSeeds {

    private const val PHONEPE = "com.phonepe.app"
    private const val GPAY = "com.google.android.apps.nbu.paisa.user"
    private const val YONO = "com.sbi.lotusintouch"

    /** Which settings each app is listed for, in [Signal]'s own order. */
    private val lists = linkedMapOf(
        "in.railone.app" to ("RailOne" to "1111001"),
        PHONEPE to ("PhonePe" to "1111111"),
        YONO to ("YONO SBI" to "1110111"),
        GPAY to ("Google Pay" to "1010000"),
        "net.one97.paytm" to ("Paytm" to "1100000"),
        "com.instagram.android" to ("Instagram" to "0000000"),
        "com.facebook.katana" to ("Facebook" to "0000000"),
        "com.android.chrome" to ("Chrome" to "0000000")
    )

    private val order = listOf(
        Signal.DEVELOPER_OPTIONS, Signal.USB_DEBUGGING, Signal.WIRELESS_DEBUGGING, Signal.ACCESSIBILITY,
        Signal.PRIVATE_DNS, Signal.VPN, Signal.CUSTOM_KEYBOARD
    )

    private val phone = order.zip(listOf("on", "on", "on", "2", "dns.adguard.com", "off", "HeliBoard")).toMap()

    private fun result(pkg: String, over: Map<Signal, Kind> = emptyMap()): HidingCheck.Result {
        val bits = lists.getValue(pkg).second
        val kinds = order.mapIndexed { i, s ->
            s to (over[s] ?: if (s == Signal.VPN) Kind.NONE else if (bits[i] == '1') Kind.OK else Kind.LIST)
        }.toMap()
        return HidingCheck.Result(0L, kinds, phone, "Gboard", "")
    }

    fun apps(state: String): List<CheckApp>? {
        if (state == "hc-loading") return null
        if (state == "hc-empty") return emptyList()
        val whens = mapOf(PHONEPE to "Today, 21:40", GPAY to "Today, 21:38", YONO to "Yesterday, 19:12")
        return lists.filterValues { '1' in it.second }.map { (pkg, v) ->
            CheckApp(pkg, v.first, whens[pkg]?.let { Tested(it, result(pkg).seen.size, pkg == YONO) }, fake = true)
        }
    }

    fun everyApp(): List<PickApp> = lists.map { (pkg, v) -> PickApp(pkg, v.first, '1' in v.second, fake = true) }

    val vpnApps = listOf("WireGuard" to "WireGuard", "Proton VPN" to "Proton VPN")
    val keyboards = listOf(Hiding.Keyboard("Gboard", "Gboard"), Hiding.Keyboard("OnePlus keyboard", "OnePlus keyboard"))

    /** The sheet open over the page in [state], if any. */
    fun sheet(state: String): CheckSheet? = when (state) {
        "hcapp-row" -> CheckSheet.Setting(Signal.PRIVATE_DNS)
        "hcapp-rowbad" -> CheckSheet.Setting(Signal.USB_DEBUGGING)
        "hcapp-vpn" -> CheckSheet.Vpn
        "hcapp-kbd" -> CheckSheet.Keyboard
        else -> null
    }

    fun page(state: String): CheckPage {
        val pkg = when (state) {
            "hcapp-seen", "hcapp-fixed", "hcapp-rowbad" -> GPAY
            "hcapp-old" -> YONO
            else -> PHONEPE
        }
        val now = "Just now"
        val over: Map<Signal, Kind> = when (state) {
            "hcapp-reasons" -> mapOf(
                Signal.ACCESSIBILITY to Kind.SIGNAL_OFF, Signal.WIRELESS_DEBUGGING to Kind.SESSION,
                Signal.PRIVATE_DNS to Kind.CAME_BACK, Signal.VPN to Kind.VPN_CHOICE,
                Signal.CUSTOM_KEYBOARD to Kind.KEYBOARD_CHOICE
            )
            "hcapp-a17" -> order.take(3).associateWith { Kind.SYS }
            "hcapp-vpn" -> mapOf(Signal.VPN to Kind.VPN_CHOICE)
            "hcapp-kbd" -> mapOf(Signal.CUSTOM_KEYBOARD to Kind.KEYBOARD_CHOICE)
            else -> emptyMap()
        }
        val r = result(pkg, over)
        val tested = state !in setOf("hcapp", "hcapp-run", "hcapp-off", "hcapp-paused", "hcapp-held", "hcapp-fail")
        return CheckPage(
            packageName = pkg,
            label = lists.getValue(pkg).first,
            result = r.takeIf { tested },
            whenText = when { over.isNotEmpty() -> now; pkg == GPAY -> "Today, 21:38"; pkg == YONO -> "Yesterday, 19:12"; else -> "Today, 21:40" },
            seen = if (state == "hcapp-fixed") emptyMap() else r.seen.associateWith { r.kinds.getValue(it) },
            old = state == "hcapp-old" || state == "hcapp-fixed",
            blocker = when (state) {
                "hcapp-off" -> HidingCheck.Blocker.Off
                "hcapp-paused" -> HidingCheck.Blocker.Paused
                "hcapp-held" -> HidingCheck.Blocker.Held("in.railone.app")
                else -> null
            },
            heldLabel = "RailOne",
            failed = state == "hcapp-fail",
            restartOnOpen = state != "hcapp-reasons",
            dropComputers = state != "hcapp-reasons"
        )
    }

    fun run(state: String): HidingCheck.Run? = if (state != "hcapp-run") null else HidingCheck.Run(
        PHONEPE, HidingCheck.Phase.READING, Signal.ACCESSIBILITY, order.take(3).associateWith { Kind.OK }
    )

    fun notBack(state: String): List<Signal> =
        if (state == "hcapp-notback") listOf(Signal.PRIVATE_DNS) else emptyList()
}
