package moe.shizuku.manager.ui.component

// GENERATED from prototypes/engine/core.js ICONS by genicons.mjs. Do not edit by hand.
// 24x24 stroke icons (1.8 width, round caps/joins), the same glyphs every prototype design draws.

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

object ProtoIcons {
    private fun icon(name: String, filled: Boolean, vararg paths: Pair<String, Boolean>): ImageVector {
        val b = ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f)
        for ((d, solid) in paths) {
            val fill = filled || solid
            b.addPath(
                pathData = addPathNodes(d),
                fill = if (fill) SolidColor(Color.Black) else null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            )
        }
        return b.build()
    }
    val home: ImageVector by lazy { icon("home", false, "M3 11l9-7 9 7v9a1 1 0 0 1-1 1h-5v-6H9v6H4a1 1 0 0 1-1-1z" to false) }
    val apps: ImageVector by lazy { icon("apps", false, "M5.5,4h3a1.5,1.5 0 0 1 1.5,1.5v3a1.5,1.5 0 0 1 -1.5,1.5h-3a1.5,1.5 0 0 1 -1.5,-1.5v-3a1.5,1.5 0 0 1 1.5,-1.5z" to false, "M15.5,4h3a1.5,1.5 0 0 1 1.5,1.5v3a1.5,1.5 0 0 1 -1.5,1.5h-3a1.5,1.5 0 0 1 -1.5,-1.5v-3a1.5,1.5 0 0 1 1.5,-1.5z" to false, "M5.5,14h3a1.5,1.5 0 0 1 1.5,1.5v3a1.5,1.5 0 0 1 -1.5,1.5h-3a1.5,1.5 0 0 1 -1.5,-1.5v-3a1.5,1.5 0 0 1 1.5,-1.5z" to false, "M15.5,14h3a1.5,1.5 0 0 1 1.5,1.5v3a1.5,1.5 0 0 1 -1.5,1.5h-3a1.5,1.5 0 0 1 -1.5,-1.5v-3a1.5,1.5 0 0 1 1.5,-1.5z" to false) }
    val modules: ImageVector by lazy { icon("modules", false, "M10 3h4v3a2 2 0 1 0 4 0V3h3v7h-3a2 2 0 1 0 0 4h3v7h-7v-3a2 2 0 1 0-4 0v3H3v-7h3a2 2 0 1 0 0-4H3V3z" to false) }
    val labs: ImageVector by lazy { icon("labs", false, "M9 3h6M10 3v6L4.5 18.5A2 2 0 0 0 6.2 21h11.6a2 2 0 0 0 1.7-2.5L14 9V3" to false, "M7 15h10" to false) }
    val settings: ImageVector by lazy { icon("settings", false, "M9,12a3,3 0 1,0 6,0a3,3 0 1,0 -6,0z" to false, "M19.4 15a1.7 1.7 0 0 0 .3 1.8l.1.1a2 2 0 1 1-2.8 2.8l-.1-.1a1.7 1.7 0 0 0-1.8-.3 1.7 1.7 0 0 0-1 1.5V21a2 2 0 1 1-4 0v-.1a1.7 1.7 0 0 0-1.1-1.5 1.7 1.7 0 0 0-1.8.3l-.1.1a2 2 0 1 1-2.8-2.8l.1-.1a1.7 1.7 0 0 0 .3-1.8 1.7 1.7 0 0 0-1.5-1H3a2 2 0 1 1 0-4h.1a1.7 1.7 0 0 0 1.5-1.1 1.7 1.7 0 0 0-.3-1.8l-.1-.1a2 2 0 1 1 2.8-2.8l.1.1a1.7 1.7 0 0 0 1.8.3H9a1.7 1.7 0 0 0 1-1.5V3a2 2 0 1 1 4 0v.1a1.7 1.7 0 0 0 1 1.5 1.7 1.7 0 0 0 1.8-.3l.1-.1a2 2 0 1 1 2.8 2.8l-.1.1a1.7 1.7 0 0 0-.3 1.8V9a1.7 1.7 0 0 0 1.5 1H21a2 2 0 1 1 0 4h-.1a1.7 1.7 0 0 0-1.5 1z" to false) }
    val hiding: ImageVector by lazy { icon("hiding", false, "M3 3l18 18" to false, "M10.6 5.1A10 10 0 0 1 12 5c5 0 9 4.5 10 7a13 13 0 0 1-2.6 3.6M6.6 6.6A13 13 0 0 0 2 12c1 2.5 5 7 10 7a9.6 9.6 0 0 0 4.4-1.1" to false, "M9.9 9.9a3 3 0 0 0 4.2 4.2" to false) }
    val grace: ImageVector by lazy { icon("grace", false, "M4,13a8,8 0 1,0 16,0a8,8 0 1,0 -16,0z" to false, "M12 9v4l2.5 2.5M9 2h6" to false) }
    val firewall: ImageVector by lazy { icon("firewall", false, "M5,4h14a2,2 0 0 1 2,2v12a2,2 0 0 1 -2,2h-14a2,2 0 0 1 -2,-2v-12a2,2 0 0 1 2,-2z" to false, "M3 9h18M3 14h18M9 4v5M15 9v5M9 14v6" to false) }
    val autostart: ImageVector by lazy { icon("autostart", false, "M5 12a7 7 0 1 0 2-4.9" to false, "M5 4v4h4" to false, "M12 8v4l3 2" to false) }
    val log: ImageVector by lazy { icon("log", false, "M5 4h14v16H5z" to false, "M8 8h8M8 12h8M8 16h5" to false) }
    val dev: ImageVector by lazy { icon("dev", false, "M8 9l-4 3 4 3M16 9l4 3-4 3M13.5 6l-3 12" to false) }
    val usb: ImageVector by lazy { icon("usb", false, "M12 3v15" to false, "M10.5,19.5a1.5,1.5 0 1,0 3,0a1.5,1.5 0 1,0 -3,0z" to false, "M12 14l-4-3V8M12 11l4-2V6" to false, "M6.5,6h3v2h-3z" to false, "M14.8,5a1.2,1.2 0 1,0 2.4,0a1.2,1.2 0 1,0 -2.4,0z" to false) }
    val wifi: ImageVector by lazy { icon("wifi", false, "M2 8.8a15 15 0 0 1 20 0M5 12.5a10 10 0 0 1 14 0M8.5 16a5 5 0 0 1 7 0" to false, "M11,19a1,1 0 1,0 2,0a1,1 0 1,0 -2,0z" to true) }
    val a11y: ImageVector by lazy { icon("a11y", false, "M10.4,4.5a1.6,1.6 0 1,0 3.2,0a1.6,1.6 0 1,0 -3.2,0z" to false, "M5 8l7 1.5L19 8M12 9.5V14l-3 6M12 14l3 6" to false) }
    val kbd: ImageVector by lazy { icon("kbd", false, "M4.5,6h15a2,2 0 0 1 2,2v8a2,2 0 0 1 -2,2h-15a2,2 0 0 1 -2,-2v-8a2,2 0 0 1 2,-2z" to false, "M6 10h.01M10 10h.01M14 10h.01M18 10h.01M6 14h.01M18 14h.01M9 14h6" to false) }
    val netmode: ImageVector by lazy { icon("netmode", false, "M5 20v-3M10 20v-7M15 20v-11M20 20V4" to false) }
    val history: ImageVector by lazy { icon("history", false, "M4 12a8 8 0 1 0 2.4-5.7" to false, "M4 4v4h4" to false, "M12 8v4.5l3 2" to false) }
    val dns: ImageVector by lazy { icon("dns", false, "M3,12a9,9 0 1,0 18,0a9,9 0 1,0 -18,0z" to false, "M3 12h18M12 3a14 14 0 0 1 0 18M12 3a14 14 0 0 0 0 18" to false) }
    val vpn: ImageVector by lazy { icon("vpn", false, "M12 3l8 3v6c0 4.5-3.4 8-8 9-4.6-1-8-4.5-8-9V6z" to false, "M10,11h4a1,1 0 0 1 1,1v3a1,1 0 0 1 -1,1h-4a1,1 0 0 1 -1,-1v-3a1,1 0 0 1 1,-1z" to false, "M10 11V9.5a2 2 0 0 1 4 0V11" to false) }
    val play: ImageVector by lazy { icon("play", true, "M7 4.5v15l12-7.5z" to false) }
    val stop: ImageVector by lazy { icon("stop", true, "M8,6h8a2,2 0 0 1 2,2v8a2,2 0 0 1 -2,2h-8a2,2 0 0 1 -2,-2v-8a2,2 0 0 1 2,-2z" to false) }
    val x: ImageVector by lazy { icon("x", false, "M6 6l12 12M18 6L6 18" to false) }
    val restart: ImageVector by lazy { icon("restart", false, "M20 12a8 8 0 1 1-2.3-5.7" to false, "M20 4v5h-5" to false) }
    val chev: ImageVector by lazy { icon("chev", false, "M9 6l6 6-6 6" to false) }
    val back: ImageVector by lazy { icon("back", false, "M15 5l-7 7 7 7" to false) }
    val search: ImageVector by lazy { icon("search", false, "M4.5,11a6.5,6.5 0 1,0 13,0a6.5,6.5 0 1,0 -13,0z" to false, "M20 20l-4.2-4.2" to false) }
    val copy: ImageVector by lazy { icon("copy", false, "M10,8h8a2,2 0 0 1 2,2v8a2,2 0 0 1 -2,2h-8a2,2 0 0 1 -2,-2v-8a2,2 0 0 1 2,-2z" to false, "M16 8V5a1 1 0 0 0-1-1H5a1 1 0 0 0-1 1v10a1 1 0 0 0 1 1h3" to false) }
    val info: ImageVector by lazy { icon("info", false, "M3,12a9,9 0 1,0 18,0a9,9 0 1,0 -18,0z" to false, "M12 11v6M12 7.5v.5" to false) }
    val phone: ImageVector by lazy { icon("phone", false, "M8.5,2.5h7a2.5,2.5 0 0 1 2.5,2.5v14a2.5,2.5 0 0 1 -2.5,2.5h-7a2.5,2.5 0 0 1 -2.5,-2.5v-14a2.5,2.5 0 0 1 2.5,-2.5z" to false, "M11 18.5h2" to false) }
    val shield: ImageVector by lazy { icon("shield", false, "M12 3l8 3v6c0 4.5-3.4 8-8 9-4.6-1-8-4.5-8-9V6z" to false, "M8.5 12l2.5 2.5 4.5-5" to false) }
    val open: ImageVector by lazy { icon("open", false, "M14 4h6v6M20 4l-9 9" to false, "M18 14v5a1 1 0 0 1-1 1H5a1 1 0 0 1-1-1V7a1 1 0 0 1 1-1h5" to false) }
    val pin: ImageVector by lazy { icon("pin", false, "M9 4h6l-1 6 3 3v1H7v-1l3-3z" to false, "M12 14v6" to false) }
    val more: ImageVector by lazy { icon("more", false, "M3.7,12a1.3,1.3 0 1,0 2.6,0a1.3,1.3 0 1,0 -2.6,0z" to true, "M10.7,12a1.3,1.3 0 1,0 2.6,0a1.3,1.3 0 1,0 -2.6,0z" to true, "M17.7,12a1.3,1.3 0 1,0 2.6,0a1.3,1.3 0 1,0 -2.6,0z" to true) }
    val terminal: ImageVector by lazy { icon("terminal", false, "M5,4h14a2,2 0 0 1 2,2v12a2,2 0 0 1 -2,2h-14a2,2 0 0 1 -2,-2v-12a2,2 0 0 1 2,-2z" to false, "M7 9l3 3-3 3M12 15h5" to false) }
    val key: ImageVector by lazy { icon("key", false, "M4,15a4,4 0 1,0 8,0a4,4 0 1,0 -8,0z" to false, "M11 12l9-9M16 7l3 3" to false) }
    val bolt: ImageVector by lazy { icon("bolt", false, "M13 2L4 14h7l-1 8 9-12h-7z" to false) }
    val moon: ImageVector by lazy { icon("moon", false, "M20 14.5A8 8 0 1 1 9.5 4a6.5 6.5 0 0 0 10.5 10.5z" to false) }
    val bell: ImageVector by lazy { icon("bell", false, "M6 16V11a6 6 0 0 1 12 0v5l1.5 2h-15z" to false, "M10 20a2 2 0 0 0 4 0" to false) }
    val rotate: ImageVector by lazy { icon("rotate", false, "M9,3h6a2,2 0 0 1 2,2v14a2,2 0 0 1 -2,2h-6a2,2 0 0 1 -2,-2v-14a2,2 0 0 1 2,-2z" to false, "M3 9a6 6 0 0 1 3-4M21 15a6 6 0 0 1-3 4" to false) }
    val display: ImageVector by lazy { icon("display", false, "M5,4h14a2,2 0 0 1 2,2v8a2,2 0 0 1 -2,2h-14a2,2 0 0 1 -2,-2v-8a2,2 0 0 1 2,-2z" to false, "M8 20h8M12 16v4" to false) }
    val folder: ImageVector by lazy { icon("folder", false, "M3 6a1 1 0 0 1 1-1h5l2 2h9a1 1 0 0 1 1 1v10a1 1 0 0 1-1 1H4a1 1 0 0 1-1-1z" to false) }
    val download: ImageVector by lazy { icon("download", false, "M12 4v11M7 10l5 5 5-5M5 20h14" to false) }
    val ghost: ImageVector by lazy { icon("ghost", false, "M5 20V10a7 7 0 0 1 14 0v10l-2.3-1.6L14.3 20 12 18.4 9.7 20l-2.4-1.6z" to false, "M8.5,10.5a1,1 0 1,0 2,0a1,1 0 1,0 -2,0z" to true, "M13.5,10.5a1,1 0 1,0 2,0a1,1 0 1,0 -2,0z" to true) }
    val link: ImageVector by lazy { icon("link", false, "M10 14a4 4 0 0 0 5.7 0l3-3a4 4 0 0 0-5.7-5.7L11.5 7" to false, "M14 10a4 4 0 0 0-5.7 0l-3 3a4 4 0 0 0 5.7 5.7l1.5-1.5" to false) }
    val tile: ImageVector by lazy { icon("tile", false, "M5,3h4a2,2 0 0 1 2,2v4a2,2 0 0 1 -2,2h-4a2,2 0 0 1 -2,-2v-4a2,2 0 0 1 2,-2z" to false, "M15,3h4a2,2 0 0 1 2,2v4a2,2 0 0 1 -2,2h-4a2,2 0 0 1 -2,-2v-4a2,2 0 0 1 2,-2z" to false, "M5,13h14a2,2 0 0 1 2,2v4a2,2 0 0 1 -2,2h-14a2,2 0 0 1 -2,-2v-4a2,2 0 0 1 2,-2z" to false) }
    val plus: ImageVector by lazy { icon("plus", false, "M12 5v14M5 12h14" to false) }
    val edit: ImageVector by lazy { icon("edit", false, "M4 20h4L19 9l-4-4L4 16v4z" to false, "M13.5 6.5l4 4" to false) }
    val list: ImageVector by lazy { icon("list", false, "M8 6h12M8 12h12M8 18h12" to false, "M3,6a1,1 0 1,0 2,0a1,1 0 1,0 -2,0z" to true, "M3,12a1,1 0 1,0 2,0a1,1 0 1,0 -2,0z" to true, "M3,18a1,1 0 1,0 2,0a1,1 0 1,0 -2,0z" to true) }
    val refresh: ImageVector by lazy { icon("refresh", false, "M20 11a8 8 0 1 0-2.3 5.7" to false, "M20 4v7h-7" to false) }
    val upload: ImageVector by lazy { icon("upload", false, "M12 16V4M7 9l5-5 5 5M5 20h14" to false) }
    val lock: ImageVector by lazy { icon("lock", false, "M7,11h10a2,2 0 0 1 2,2v6a2,2 0 0 1 -2,2h-10a2,2 0 0 1 -2,-2v-6a2,2 0 0 1 2,-2z" to false, "M8 11V7a4 4 0 0 1 8 0v4" to false) }
    val bt: ImageVector by lazy { icon("bt", false, "M7 7l10 10-5 4V3l5 4L7 17" to false) }
    val eye: ImageVector by lazy { icon("eye", false, "M2 12c1-2.5 5-7 10-7s9 4.5 10 7c-1 2.5-5 7-10 7S3 14.5 2 12z" to false, "M9,12a3,3 0 1,0 6,0a3,3 0 1,0 -6,0z" to false) }
    val hcheck: ImageVector by lazy { icon("hcheck", false, "M4,10.5a6.5,6.5 0 1,0 13,0a6.5,6.5 0 1,0 -13,0z" to false, "M15.5 15.5 21 21" to false, "m7.8 10.6 2 2 3.4-3.8" to false) }
    val check: ImageVector by lazy { icon("check", false, "M5 12.5l4.5 4.5L19 7.5" to false) }
    val warn: ImageVector by lazy { icon("warn", false, "M12 3l9.5 17h-19z" to false, "M12 10v4.5M12 17.5v.3" to false) }
    val sound: ImageVector by lazy { icon("sound", false, "M4 9h4l5-4v14l-5-4H4z" to false, "M16.5 8.5a5 5 0 0 1 0 7" to false) }
    val power: ImageVector by lazy { icon("power", false, "M12 3v9" to false, "M6.3 6.5a8 8 0 1 0 11.4 0" to false) }
    val wifikey: ImageVector by lazy { icon("wifikey", false, "M2 8.8a15 15 0 0 1 20 0M5 12.5a10 10 0 0 1 14 0" to false, "M9.5,17.5a2.5,2.5 0 1,0 5,0a2.5,2.5 0 1,0 -5,0z" to false) }
    val intent: ImageVector by lazy { icon("intent", false, "M4 12h12M12 6l6 6-6 6" to false, "M20 4v16" to false) }
    val filter: ImageVector by lazy { icon("filter", false, "M4 6h16M7 12h10M10 18h4" to false) }
    val sort: ImageVector by lazy { icon("sort", false, "M7 4v16M4 17l3 3 3-3M17 20V4M14 7l3-3 3 3" to false) }
    val up: ImageVector by lazy { icon("up", false, "M12 19V5M6 11l6-6 6 6" to false) }
    val trash: ImageVector by lazy { icon("trash", false, "M4 7h16M10 11v6M14 11v6M6 7l1 13h10l1-13M9 7V4h6v3" to false) }
    val web: ImageVector by lazy { icon("web", false, "M5,4h14a2,2 0 0 1 2,2v12a2,2 0 0 1 -2,2h-14a2,2 0 0 1 -2,-2v-12a2,2 0 0 1 2,-2z" to false, "M3 9h18M7 6.5h.01M10 6.5h.01" to false) }
    val coffee: ImageVector by lazy { icon("coffee", false, "M4 9h13v5a5 5 0 0 1-5 5H9a5 5 0 0 1-5-5z" to false, "M17 10h1.5a2.5 2.5 0 0 1 0 5H17M8 3v3M12 3v3" to false) }
    val battery: ImageVector by lazy { icon("battery", false, "M5,7h12a2,2 0 0 1 2,2v6a2,2 0 0 1 -2,2h-12a2,2 0 0 1 -2,-2v-6a2,2 0 0 1 2,-2z" to false, "M21 11v2M7 10v4" to false) }
    val bug: ImageVector by lazy { icon("bug", false, "M12,6h0a4,4 0 0 1 4,4v5a4,4 0 0 1 -4,4h0a4,4 0 0 1 -4,-4v-5a4,4 0 0 1 4,-4z" to false, "M12 10v9M3 13h5M16 13h5M5 7l3 2M19 7l-3 2M5 19l3-2M19 19l-3-2" to false) }
    val palette: ImageVector by lazy { icon("palette", false, "M12 3a9 9 0 1 0 0 18c1.1 0 1.5-.8 1.2-1.6-.4-1 .3-2.4 1.6-2.4H17a4 4 0 0 0 4-4c0-5-4-10-9-10z" to false, "M6.5,11a1,1 0 1,0 2,0a1,1 0 1,0 -2,0z" to true, "M9.5,7.5a1,1 0 1,0 2,0a1,1 0 1,0 -2,0z" to true, "M14,8a1,1 0 1,0 2,0a1,1 0 1,0 -2,0z" to true) }
    val people: ImageVector by lazy { icon("people", false, "M5.5,8a3.5,3.5 0 1,0 7,0a3.5,3.5 0 1,0 -7,0z" to false, "M2.5 20a6.5 6.5 0 0 1 13 0" to false, "M16 4.5a3.5 3.5 0 0 1 0 7M18 14a6 6 0 0 1 3.5 6" to false) }
    val perm: ImageVector by lazy { icon("perm", false, "M7,10h10a2,2 0 0 1 2,2v6a2,2 0 0 1 -2,2h-10a2,2 0 0 1 -2,-2v-6a2,2 0 0 1 2,-2z" to false, "M8 10V7a4 4 0 0 1 8 0v3" to false) }
}
