package org.polyfrost.oneconfig.api.ui.v1.keybind

import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.polyfrost.oneconfig.api.event.v1.EventManager
import org.polyfrost.oneconfig.api.event.v1.events.FramebufferRenderEvent
import org.polyfrost.oneconfig.api.event.v1.events.KeyInputEvent
import org.polyfrost.oneconfig.api.event.v1.events.MouseInputEvent
import org.polyfrost.oneconfig.api.event.v1.events.TickEvent
import org.polyfrost.oneconfig.api.event.v1.events.WindowFocusEvent

class KeybindManagerTest {
    private val fired = ArrayList<Boolean>()
    private val bind = OneConfigKeybind(intArrayOf(KEY_G), null, KeyModifiers.NONE, 0L) { fired += it; true }

    @BeforeEach
    fun register() {
        KeybindManager.register(bind)
    }

    @AfterEach
    fun reset() {
        KeybindManager.unregister(bind)
        EventManager.INSTANCE.post(WindowFocusEvent.Lost.INSTANCE)
    }

    @Test
    fun tapReleasedWithinOneFrameFiresPressThenRelease() {
        key(KEY_G, KeyInputEvent.PRESSED)
        key(KEY_G, KeyInputEvent.RELEASED)
        frame()
        assertEquals(listOf(true), fired)
        tick()
        assertEquals(listOf(true, false), fired)
    }

    @Test
    fun modifierReleasedBeforeTheCheckStillCountsForTheKeyPressedWithIt() {
        bind.mods = KeyModifiers.CTRL
        for (ctrl in listOf(TestKeys.keyLeftControl, TestKeys.keyRightControl)) {
            fired.clear()
            key(ctrl, KeyInputEvent.PRESSED)
            tick()
            key(KEY_G, KeyInputEvent.PRESSED)
            key(ctrl, KeyInputEvent.RELEASED)
            tick()
            assertEquals(listOf(true), fired)
            key(KEY_G, KeyInputEvent.RELEASED)
            tick()
            assertEquals(listOf(true, false), fired)
        }
    }

    @Test
    fun modifierReleasedBeforeTheCheckStillCountsForAClick() {
        bind.keyCodes = null
        bind.mouseBtns = intArrayOf(BUTTON)
        bind.mods = KeyModifiers.CTRL
        key(TestKeys.keyLeftControl, KeyInputEvent.PRESSED)
        tick()
        mouse(MouseInputEvent.PRESSED)
        key(TestKeys.keyLeftControl, KeyInputEvent.RELEASED)
        mouse(MouseInputEvent.RELEASED)
        frame()
        tick()
        assertEquals(listOf(true, false), fired)
    }

    @Test
    fun quickTapsOnlyUseTheModifiersOfTheirOwnPress() {
        val seen = ArrayList<Pair<Set<Int>, Byte>>()
        val recorder = object : OneConfigKeybind(intArrayOf(KEY_G), null, KeyModifiers.NONE, 0L, { true }) {
            override fun test(downKeys: Set<Int>, downMouse: Set<Int>, currentMods: Byte): Boolean {
                seen += downKeys to currentMods
                return super.test(downKeys, downMouse, currentMods)
            }
        }
        KeybindManager.register(recorder)
        try {
            val ctrl = TestKeys.keyLeftControl
            key(ctrl, KeyInputEvent.PRESSED)
            tick()
            seen.clear()
            tap(KEY_G)
            key(ctrl, KeyInputEvent.RELEASED)
            tap(KEY_H)
            tap(ctrl)
            frame()
            assertEquals(
                listOf(setOf(ctrl, KEY_G) to KeyModifiers.CTRL, setOf(KEY_H) to KeyModifiers.NONE, setOf(ctrl) to KeyModifiers.CTRL),
                seen,
            )
        } finally {
            KeybindManager.unregister(recorder)
        }
    }

    @Test
    fun aBindHeldThroughOtherTapsFiresOnce() {
        key(KEY_G, KeyInputEvent.PRESSED)
        tick()
        tap(KEY_H)
        tap(TestKeys.keyLeftControl)
        key(KEY_G, KeyInputEvent.RELEASED)
        repeat(3) { tick() }
        assertEquals(listOf(true, false), fired)
    }

    @Test
    fun releasingOneShiftKeepsShiftHeldByTheOther() {
        bind.mods = KeyModifiers.SHIFT
        key(TestKeys.keyLeftShift, KeyInputEvent.PRESSED)
        key(TestKeys.keyRightShift, KeyInputEvent.PRESSED)
        key(TestKeys.keyRightShift, KeyInputEvent.RELEASED)
        key(KEY_G, KeyInputEvent.PRESSED)
        tick()
        assertEquals(listOf(true), fired)
    }

    @Test
    fun aKeyOnlyTriggersWhileItsModifierIsHeld() {
        bind.mods = KeyModifiers.SHIFT
        key(KEY_G, KeyInputEvent.PRESSED)
        assertFalse(KeybindManager.isTriggeredByKey(bind, KEY_G))
        key(TestKeys.keyLeftShift, KeyInputEvent.PRESSED)
        assertTrue(KeybindManager.isTriggeredByKey(bind, KEY_G))
        assertFalse(KeybindManager.isTriggeredByKey(bind, TestKeys.keyLeftShift))
    }

    private fun key(code: Int, state: Int) = EventManager.INSTANCE.post(KeyInputEvent(code, 0.toChar(), state))

    private fun tap(code: Int) {
        key(code, KeyInputEvent.PRESSED)
        key(code, KeyInputEvent.RELEASED)
    }

    private fun mouse(state: Int) = EventManager.INSTANCE.post(MouseInputEvent(BUTTON, state))

    private fun frame() = EventManager.INSTANCE.post(FramebufferRenderEvent.End.INSTANCE)

    private fun tick() = EventManager.INSTANCE.post(TickEvent.End.INSTANCE)

    private companion object {
        const val KEY_G = 71
        const val KEY_H = 72
        const val BUTTON = 3
    }
}
