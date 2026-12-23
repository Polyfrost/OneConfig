package org.polyfrost.oneconfig.api.ui.v1.keybind

import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertArrayEquals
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
import org.polyfrost.oneconfig.api.ui.v1.components.splitModifiers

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

    @Test
    fun recordedRightControlDoesNotFireWithLeftControl() {
        val (mods, keys) = splitModifiers(listOf(TestKeys.keyRightControl, KEY_G))
        assertArrayEquals(intArrayOf(KEY_G), keys)
        bind.mods = mods
        assertEquals("Right Control + G", bind.displayName())
        key(TestKeys.keyLeftControl, KeyInputEvent.PRESSED)
        key(KEY_G, KeyInputEvent.PRESSED)
        tick()
        assertTrue(fired.isEmpty())
        assertFalse(KeybindManager.isTriggeredByKey(bind, KEY_G))

        key(TestKeys.keyRightControl, KeyInputEvent.PRESSED)
        tick()
        assertEquals(listOf(true), fired)
        key(TestKeys.keyRightControl, KeyInputEvent.RELEASED)
        tick()
        assertEquals(listOf(true, false), fired)
    }

    @Test
    fun recordedLeftControlRequiresTheLeftKeyEvenWithOtherModifiers() {
        val (mods, _) = splitModifiers(listOf(TestKeys.keyLeftControl, TestKeys.keyRightShift, KEY_G))
        bind.mods = mods
        key(KEY_G, KeyInputEvent.PRESSED)
        key(TestKeys.keyRightControl, KeyInputEvent.PRESSED)
        key(TestKeys.keyLeftShift, KeyInputEvent.PRESSED)
        assertFalse(KeybindManager.isTriggeredByKey(bind, KEY_G))
        key(TestKeys.keyLeftControl, KeyInputEvent.PRESSED)
        assertTrue(KeybindManager.isTriggeredByKey(bind, KEY_G))
        key(TestKeys.keyLeftShift, KeyInputEvent.RELEASED)
        assertFalse(KeybindManager.isTriggeredByKey(bind, KEY_G))
    }

    @Test
    fun rightControlMouseComboUsesThePhysicalKeyWithGenericModifierFlags() {
        val (mods, _) = splitModifiers(listOf(TestKeys.keyRightControl))
        val mouse = BindNotInScreen(null, intArrayOf(1), mods, 0L) { true }
        assertFalse(mouse.test(setOf(TestKeys.keyLeftControl), setOf(1), KeyModifiers.CTRL))
        assertTrue(mouse.test(setOf(TestKeys.keyRightControl), setOf(1), KeyModifiers.CTRL))
    }

    @Test
    fun genericControlStillAcceptsEitherSide() {
        bind.mods = KeyModifiers.CTRL
        assertEquals("Ctrl + G", bind.displayName())
        key(KEY_G, KeyInputEvent.PRESSED)
        for (ctrl in listOf(TestKeys.keyLeftControl, TestKeys.keyRightControl)) {
            assertEquals(KeyModifiers.CTRL, KeyModifiers.of(ctrl))
            key(ctrl, KeyInputEvent.PRESSED)
            assertTrue(KeybindManager.isTriggeredByKey(bind, KEY_G))
            key(ctrl, KeyInputEvent.RELEASED)
        }
    }

    private fun key(code: Int, state: Int) = EventManager.INSTANCE.post(KeyInputEvent(code, 0.toChar(), state))

    private fun frame() = EventManager.INSTANCE.post(FramebufferRenderEvent.End.INSTANCE)

    private fun tick() = EventManager.INSTANCE.post(TickEvent.End.INSTANCE)

    private companion object {
        const val KEY_G = 71
    }
}
