package org.polyfrost.oneconfig.api.ui.v1.keybind

import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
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
    fun bareLeftClickNeverFires() {
        bind.keyCodes = null
        bind.mouseBtns = intArrayOf(TestKeys.mouseButtonLeft)
        mouse(TestKeys.mouseButtonLeft, 1)
        tick()
        assertEquals(emptyList<Boolean>(), fired)
    }

    @Test
    fun leftClickWithModifierStillFires() {
        bind.keyCodes = null
        bind.mouseBtns = intArrayOf(TestKeys.mouseButtonLeft)
        bind.mods = KeyModifiers.SHIFT
        key(TestKeys.keyLeftShift, KeyInputEvent.PRESSED)
        mouse(TestKeys.mouseButtonLeft, 1)
        tick()
        assertEquals(listOf(true), fired)
    }

    @Test
    fun loadingBareLeftClickRestoresTheDefault() {
        bind.defaultKeybind = OneConfigKeybind(intArrayOf(KEY_G), null, KeyModifiers.SHIFT, 0L) { true }
        bind.mergeOverwrite(OneConfigKeybind(null, intArrayOf(TestKeys.mouseButtonLeft), KeyModifiers.NONE, 0L) { true })
        assertArrayEquals(intArrayOf(KEY_G), bind.keyCodes)
        assertNull(bind.mouseBtns)
        assertEquals(KeyModifiers.SHIFT, bind.mods)
    }

    @Test
    fun bareLeftClickLoadedBeforeTheDefaultIsKnownRestoresItOnceSet() {
        bind.mergeOverwrite(OneConfigKeybind(null, intArrayOf(TestKeys.mouseButtonLeft), KeyModifiers.NONE, 0L) { true })
        bind.defaultKeybind = OneConfigKeybind(intArrayOf(KEY_G), null, KeyModifiers.SHIFT, 0L) { true }
        assertArrayEquals(intArrayOf(KEY_G), bind.keyCodes)
        assertNull(bind.mouseBtns)
        assertEquals(KeyModifiers.SHIFT, bind.mods)
    }

    @Test
    fun menuLockingDefaultUnbinds() {
        bind.mergeOverwrite(OneConfigKeybind(null, intArrayOf(TestKeys.mouseButtonLeft), KeyModifiers.NONE, 0L) { true })
        bind.defaultKeybind = OneConfigKeybind(null, intArrayOf(TestKeys.mouseButtonLeft), KeyModifiers.NONE, 0L) { true }
        assertNull(bind.keyCodes)
        assertNull(bind.mouseBtns)
    }

    private fun key(code: Int, state: Int) = EventManager.INSTANCE.post(KeyInputEvent(code, 0.toChar(), state))

    private fun mouse(button: Int, state: Int) = EventManager.INSTANCE.post(MouseInputEvent(button, state))

    private fun frame() = EventManager.INSTANCE.post(FramebufferRenderEvent.End.INSTANCE)

    private fun tick() = EventManager.INSTANCE.post(TickEvent.End.INSTANCE)

    private companion object {
        const val KEY_G = 71
    }
}
