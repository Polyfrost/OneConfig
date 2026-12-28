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

    private fun frame() = EventManager.INSTANCE.post(FramebufferRenderEvent.End.INSTANCE)

    private fun tick() = EventManager.INSTANCE.post(TickEvent.End.INSTANCE)

    private companion object {
        const val KEY_G = 71
    }
}
