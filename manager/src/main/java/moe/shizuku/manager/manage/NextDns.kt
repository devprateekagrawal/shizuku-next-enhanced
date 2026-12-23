package moe.shizuku.manager.manage

import java.util.Locale

/**
 * Our NextDNS helper for Private DNS: the config ID and a device name become the DNS-over-TLS
 * hostname NextDNS asks for, so the long name is never typed by hand.
 *
 * NextDNS reads the device name from the front of the hostname: `<device>-<config id>.dns.nextdns.io`.
 * A space in the device name is written as "--", and anything but letters, digits and "-" is dropped.
 * The profile itself stays a plain [PrivateDns.Profile]; [parse] reads the ID and device back out of
 * its hostname for the badge and for editing, so backups and the tile need nothing new.
 */
object NextDns {

    const val SUFFIX = ".dns.nextdns.io"

    private val CONFIG_ID = Regex("^[a-f0-9]{6}$", RegexOption.IGNORE_CASE)
    private val HOST = Regex("^(?:(.+)-)?([a-f0-9]{6})\\.dns\\.nextdns\\.io$", RegexOption.IGNORE_CASE)

    data class Config(val configId: String, val device: String)

    fun isValidConfigId(raw: String): Boolean = CONFIG_ID.matches(raw.trim())

    /** The device name as NextDNS reads it: spaces become "--", other symbols are dropped. */
    fun deviceLabel(device: String): String =
        device.trim().replace(Regex("\\s+"), "--").replace(Regex("[^A-Za-z0-9-]"), "")

    fun hostname(configId: String, device: String): String {
        val label = deviceLabel(device)
        val id = configId.trim().lowercase(Locale.ROOT)
        return if (label.isEmpty()) "$id$SUFFIX" else "$label-$id$SUFFIX"
    }

    /** The config ID and device name in [hostname], or null when it is not a NextDNS endpoint. */
    fun parse(hostname: String): Config? {
        val match = HOST.matchEntire(hostname.trim()) ?: return null
        val device = match.groupValues[1].replace("--", " ")
        return Config(match.groupValues[2].lowercase(Locale.ROOT), device)
    }

    fun isNextDns(hostname: String): Boolean = parse(hostname) != null
}
