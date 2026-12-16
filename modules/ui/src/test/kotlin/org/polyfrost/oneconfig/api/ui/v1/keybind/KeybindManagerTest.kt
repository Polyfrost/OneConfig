package org.polyfrost.oneconfig.api.ui.v1.keybind

import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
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
        TestScreenPlatform.setCurrent(null)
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
    fun plainLeftClickFiresInGameplay() {
        bind.keyCodes = null
        bind.mouseBtns = intArrayOf(TestKeys.mouseButtonLeft)
        mouse(TestKeys.mouseButtonLeft, 1)
        tick()
        assertEquals(listOf(true), fired)
    }

    @Test
    fun plainLeftClickIsSkippedInScreens() {
        TestScreenPlatform.setCurrent(Any())
        bind.keyCodes = null
        bind.mouseBtns = intArrayOf(TestKeys.mouseButtonLeft, TestKeys.mouseButtonLeft)
        mouse(TestKeys.mouseButtonLeft, 1)
        tick()
        assertEquals(emptyList<Boolean>(), fired)
    }

    @Test
    fun leftClickWithModifierFiresInScreens() {
        TestScreenPlatform.setCurrent(Any())
        bind.keyCodes = null
        bind.mouseBtns = intArrayOf(TestKeys.mouseButtonLeft)
        bind.mods = KeyModifiers.SHIFT
        key(TestKeys.keyLeftShift, KeyInputEvent.PRESSED)
        mouse(TestKeys.mouseButtonLeft, 1)
        tick()
        assertEquals(listOf(true), fired)
    }

    private fun key(code: Int, state: Int) = EventManager.INSTANCE.post(KeyInputEvent(code, 0.toChar(), state))

    private fun mouse(button: Int, state: Int) = EventManager.INSTANCE.post(MouseInputEvent(button, state))

    private fun frame() = EventManager.INSTANCE.post(FramebufferRenderEvent.End.INSTANCE)

    private fun tick() = EventManager.INSTANCE.post(TickEvent.End.INSTANCE)

    private companion object {
        const val KEY_G = 71
    }
}
