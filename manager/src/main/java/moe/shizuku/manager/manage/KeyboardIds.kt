package moe.shizuku.manager.manage

/**
 * Reading and editing `enabled_input_methods`, kept free of Android so it can be tested.
 *
 * The setting is a list of entries joined by `:`, each an IME id with its subtypes after `;`,
 * for example `com.a/.Ime;12;34:com.b/com.b.Ime`. An IME id is a component name, which can be
 * written short (`pkg/.Cls`) or long (`pkg/pkg.Cls`); both mean the same keyboard.
 */
object KeyboardIds {

    private fun entries(list: String?): List<String> =
        list.orEmpty().split(':').filter { it.isNotBlank() }

    private fun idOf(entry: String): String = entry.substringBefore(';')

    /** The long form of an IME id, so the short and long spellings compare equal. */
    fun normalize(id: String): String {
        val slash = id.indexOf('/')
        if (slash < 0) return id
        val pkg = id.substring(0, slash)
        val cls = id.substring(slash + 1)
        return if (cls.startsWith('.')) "$pkg/$pkg$cls" else id
    }

    fun same(a: String?, b: String?): Boolean =
        a != null && b != null && normalize(a) == normalize(b)

    /** The IME ids in a list, without their subtypes. */
    fun ids(list: String?): List<String> = entries(list).map(::idOf)

    fun contains(list: String?, id: String): Boolean = ids(list).any { same(it, id) }

    /** The list with [id]'s entry taken out, subtypes and all. */
    fun without(list: String?, id: String): String =
        entries(list).filterNot { same(idOf(it), id) }.joinToString(":")

    /**
     * [current] with [id] put back, using its entry from [original] so its subtypes come back too.
     * Nothing changes when [id] is already there.
     */
    fun withEntryFrom(current: String?, original: String?, id: String): String {
        val now = entries(current)
        if (now.any { same(idOf(it), id) }) return now.joinToString(":")
        val entry = entries(original).firstOrNull { same(idOf(it), id) } ?: id
        return (now + entry).joinToString(":")
    }

    /** The list with only the entries [keep] accepts, subtypes kept. */
    fun keepOnly(list: String?, keep: (String) -> Boolean): String =
        entries(list).filter { keep(idOf(it)) }.joinToString(":")

    /** Ids joined for storing; [split] reads them back. */
    fun join(ids: List<String>): String = ids.joinToString(":")

    fun split(stored: String?): List<String> = entries(stored)
}
