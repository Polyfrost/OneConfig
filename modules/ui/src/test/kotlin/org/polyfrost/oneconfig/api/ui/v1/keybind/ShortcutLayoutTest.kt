package org.polyfrost.oneconfig.api.ui.v1.keybind

import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.polyfrost.oneconfig.api.event.v1.EventManager
import org.polyfrost.oneconfig.api.event.v1.events.KeyInputEvent
import org.polyfrost.oneconfig.api.event.v1.events.ScreenOpenEvent
import org.polyfrost.oneconfig.api.event.v1.events.TickEvent
import org.polyfrost.oneconfig.api.event.v1.events.WindowFocusEvent

class ShortcutLayoutTest {
    private val fired = ArrayList<Boolean>()
    private val undo = shortcut('Z')

    @AfterEach
    fun reset() {
        KeybindManager.unregister(undo)
        testLayout = emptyMap()
        ShortcutLayout.refresh()
        EventManager.INSTANCE.post(ScreenOpenEvent(null))
        EventManager.INSTANCE.post(WindowFocusEvent.Lost.INSTANCE)
    }

    @Test
    fun undoIsOnTheKeyLabelledZOnAzerty() {
        use(AZERTY)
        KeybindManager.register(undo)
        assertEquals(emptyList<Boolean>(), press('Z'))
        assertEquals(listOf(true, false), press('W'))
    }

    @Test
    fun switchingTheLayoutMovesTheShortcutOnTheNextPress() {
        KeybindManager.register(undo)
        EventManager.INSTANCE.post(ScreenOpenEvent(Any()))
        assertEquals(listOf(true, false), press('Z'))
        testLayout = printed(AZERTY)
        assertEquals(emptyList<Boolean>(), press('Z'))
        assertEquals(listOf(true, false), press('W'))
    }

    @Test
    fun slashStaysOnItsPositionWhenNoKeyPrintsIt() {
        for (layout in listOf(QWERTZ, AZERTY)) {
            use(layout)
            assertArrayEquals(codes('/'), shortcut('/').physicalKeyCodes)
        }
        use(DVORAK)
        assertArrayEquals(codes('['), shortcut('/').physicalKeyCodes)
    }

    @Test
    fun layoutsWithoutLatinLettersKeepThePositions() {
        use(emptyMap())
        assertArrayEquals(codes('Z'), undo.physicalKeyCodes)
        assertArrayEquals(codes('Z'), undo.toKeyCodes(codes('Z')))
    }

    @Test
    fun everyRecordedKeyIsTheOnlyOneThatFires() {
        for (layout in listOf(AZERTY, QWERTZ, DVORAK)) {
            use(layout)
            val stored = KEYS.map { key ->
                val bind = shortcut(key).also { it.keyCodes = it.toKeyCodes(codes(key)) }
                assertArrayEquals(codes(key), bind.physicalKeyCodes, "$key")
                bind.keyCodes!!.single()
            }
            assertEquals(KEYS.length, stored.toSet().size)
        }
    }

    @Test
    fun defaultShortcutsNeverShareAKey() {
        for ((name, layout) in mapOf("BEPO" to BEPO, "Neo2" to NEO2, "Turkish F" to TURKISH_F, "Dvorak" to DVORAK, "Colemak" to COLEMAK, "AZERTY" to AZERTY)) {
            use(layout)
            val binds = DEFAULT_SHORTCUTS.map(::shortcut)
            for (bind in binds) assertTrue(binds.none(bind::conflictsWith), "$name ${bind.keyCodes?.toList()}")
        }
    }

    @Test
    fun digitsKeepTheirPosition() {
        use(AZERTY)
        for (digit in "46") assertArrayEquals(codes(digit), undo.toKeyCodes(codes(digit)))
    }

    @Test
    fun conflictsCompareTheKeysThatArePressed() {
        use(AZERTY)
        assertTrue(undo.conflictsWith(plain('W')))
        assertTrue(plain('W').conflictsWith(undo))
        assertFalse(undo.conflictsWith(plain('Z')))
        assertEquals('W'.code, undo.boundCode)
    }

    @Test
    fun otherKeybindsIgnoreTheLayout() {
        use(AZERTY)
        val bind = plain('Z')
        assertSame(bind.keyCodes, bind.physicalKeyCodes)
        assertArrayEquals(codes('W'), bind.toKeyCodes(codes('W')))
    }

    @Test
    fun theKeysAreOnlyLookedUpAgainWhenSomethingChanged() {
        use(AZERTY)
        val keys = undo.physicalKeyCodes
        ShortcutLayout.refresh()
        assertSame(keys, undo.physicalKeyCodes)
        undo.keyCodes = codes('A')
        assertArrayEquals(codes('Q'), undo.physicalKeyCodes)
    }

    private fun shortcut(key: Char) = OneConfigKeybind(codes(key), null, KeyModifiers.NONE, 0L) { fired += it; true }.also { it.followsLayout = true }

    private fun plain(key: Char) = OneConfigKeybind(codes(key), null, KeyModifiers.NONE, 0L) { true }

    private fun use(layout: Map<Char, Char>) {
        testLayout = printed(layout)
        ShortcutLayout.refresh()
    }

    private fun press(key: Char): List<Boolean> {
        fired.clear()
        for (state in listOf(KeyInputEvent.PRESSED, KeyInputEvent.RELEASED)) {
            EventManager.INSTANCE.post(KeyInputEvent(key.code, 0.toChar(), state))
            EventManager.INSTANCE.post(TickEvent.End.INSTANCE)
        }
        return fired.toList()
    }

    private companion object {
        const val KEYS = "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789-=[]\\;'`,./"

        val AZERTY = row("QWAZ;M", "AZQWM,") + row("1234567890", "&é\"'(-è_çà") + row("/", "!")
        val QWERTZ = row("YZ-/", "ZYß-")
        val DVORAK = row("QWERTYUIOP[]", "',.PYFGCRL/=") + row("ASDFGHJKL;'", "AOEUIDHTNS-") + row("ZXCVBNM,./", ";QJKXBMWVZ")

        val BEPO = row("1234567890-=", "\"«»()@+-/*=%") + row("QWERTYUIOP[]", "bépoè^vdljzw") + row("ASDFGHJKL;'", "auie,ctsrnm") + row("ZXCVBNM,./", "àyx.k'qghf")
        val NEO2 = row("-=", "-`") + row("QWERTYUIOP[]", "xvlcwkhgfqß´") + row("ASDFGHJKL;'", "uiaeosnrtdy") + row("ZXCVBNM,./", "üöäpzbm,.j")
        val TURKISH_F = row("QWERTYUIOP[]", "fgğ#odrnhpqw") + row("ASDFGHJKL;'\\", "uieaütkmlyşx") + row("ZXCVBNM,./", "jövcçzsb.,")
        val COLEMAK = row("ERTYUIOP", "FPGJLUY;") + row("SDFGJKL;", "RSTDNEIO") + row("N", "K")

        const val DEFAULT_SHORTCUTS = "EHLCXVDRAZYFK/"

        fun codes(vararg keys: Char) = IntArray(keys.size) { keys[it].code }

        fun row(positions: String, symbols: String): Map<Char, Char> = positions.toList().zip(symbols.toList()).toMap()

        fun printed(layout: Map<Char, Char>): Map<Int, Int> {
            if (layout.isEmpty()) return emptyMap()
            return KEYS.map { (layout[it] ?: it).uppercaseChar().code to it.code }.filter { (symbol, _) -> symbol in 'A'.code..'Z'.code || symbol == '/'.code }.toMap()
        }
    }
}
