package moe.shizuku.manager.manage

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class KeyboardIdsTest {

    private val gboard = "com.google.android.inputmethod.latin/com.android.inputmethod.latin.LatinIME"
    private val custom = "com.custom.kbd/.CustomIme"
    private val list = "$gboard;-921088104:$custom;123;456"

    @Test
    fun shortAndLongIdsAreTheSameKeyboard() {
        assertTrue(KeyboardIds.same("com.custom.kbd/.CustomIme", "com.custom.kbd/com.custom.kbd.CustomIme"))
        assertFalse(KeyboardIds.same(custom, gboard))
        assertFalse(KeyboardIds.same(null, custom))
    }

    @Test
    fun idsDropSubtypes() {
        assertEquals(listOf(gboard, custom), KeyboardIds.ids(list))
        assertEquals(emptyList<String>(), KeyboardIds.ids(null))
        assertEquals(emptyList<String>(), KeyboardIds.ids(""))
    }

    @Test
    fun withoutRemovesTheWholeEntry() {
        assertEquals("$gboard;-921088104", KeyboardIds.without(list, "com.custom.kbd/com.custom.kbd.CustomIme"))
        assertTrue(KeyboardIds.contains(list, custom))
        assertFalse(KeyboardIds.contains(KeyboardIds.without(list, custom), custom))
    }

    @Test
    fun putBackRestoresSubtypesAndKeepsOtherChanges() {
        val stripped = "$gboard;-921088104:com.other/.Ime"
        assertEquals("$stripped:$custom;123;456", KeyboardIds.withEntryFrom(stripped, list, custom))
    }

    @Test
    fun putBackWithoutARecordAddsTheBareId() {
        assertEquals("$gboard:$custom", KeyboardIds.withEntryFrom(gboard, null, custom))
    }

    @Test
    fun putBackChangesNothingWhenAlreadyThere() {
        assertEquals(list, KeyboardIds.withEntryFrom(list, null, custom))
    }

    @Test
    fun keepOnlyDropsEveryOtherKeyboardWithItsSubtypes() {
        val three = "$list:com.other/.Ime;7"
        assertEquals("$gboard;-921088104", KeyboardIds.keepOnly(three) { KeyboardIds.same(it, gboard) })
    }

    @Test
    fun storedIdsRoundTrip() {
        val ids = listOf(custom, "com.other/.Ime")
        assertEquals(ids, KeyboardIds.split(KeyboardIds.join(ids)))
        assertEquals(emptyList<String>(), KeyboardIds.split(null))
    }
}
