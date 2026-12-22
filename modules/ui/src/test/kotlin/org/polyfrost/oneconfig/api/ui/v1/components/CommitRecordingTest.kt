package org.polyfrost.oneconfig.api.ui.v1.components

import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertInstanceOf
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.polyfrost.oneconfig.api.ui.v1.keybind.BindNotInScreen
import org.polyfrost.oneconfig.api.ui.v1.keybind.KeyModifiers
import org.polyfrost.oneconfig.api.ui.v1.keybind.OneConfigKeybind
import org.polyfrost.oneconfig.api.ui.v1.keybind.TestKeys

class CommitRecordingTest {
    private val left = intArrayOf(TestKeys.mouseButtonLeft)
    private val bind = OneConfigKeybind(intArrayOf(75), null, KeyModifiers.SHIFT, 0L) { true }

    private fun record(
        keys: IntArray?,
        mouse: IntArray?,
        mods: Byte = KeyModifiers.NONE,
        current: OneConfigKeybind? = bind,
    ): List<OneConfigKeybind?> {
        val changes = ArrayList<OneConfigKeybind?>()
        val committed = commitRecording(current, keys, mouse, mods) { changes += it }
        assertEquals(changes.isNotEmpty(), committed)
        return changes
    }

    @Test
    fun plainLeftClickIsRefusedAndKeepsTheBind() {
        assertTrue(record(null, left).isEmpty())
        assertTrue(record(intArrayOf(), left).isEmpty())
        assertTrue(record(null, left, current = null).isEmpty())
        assertArrayEquals(intArrayOf(75), bind.keyCodes)
        assertNull(bind.mouseBtns)
        assertEquals(KeyModifiers.SHIFT, bind.mods)
    }

    @Test
    fun otherInputsAreRecorded() {
        for (button in 2..5) assertArrayEquals(intArrayOf(button), record(null, intArrayOf(button)).single()?.mouseBtns)
        assertEquals(KeyModifiers.CTRL, record(null, left, KeyModifiers.CTRL).single()?.mods)
        assertArrayEquals(left, record(intArrayOf(75), left).single()?.mouseBtns)
        assertArrayEquals(intArrayOf(1, 3), record(null, intArrayOf(1, 3)).single()?.mouseBtns)
        assertArrayEquals(intArrayOf(80), record(intArrayOf(80), null).single()?.keyCodes)
    }

    @Test
    fun clearingUnbinds() {
        assertFalse(record(null, null).single()!!.isBound)
    }

    @Test
    fun bindsThatNeverFireInScreensCanTakeLeftClick() {
        val current = BindNotInScreen(intArrayOf(75), null, KeyModifiers.NONE, 0L) { true }
        val recorded = record(null, left, current = current).single()
        assertInstanceOf(BindNotInScreen::class.java, recorded)
        assertArrayEquals(left, recorded?.mouseBtns)
    }
}
