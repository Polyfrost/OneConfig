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

class KeybindDurationTest {
    private val fired = ArrayList<Boolean>()

    // two ticks
    private val bind = OneConfigKeybind(null, intArrayOf(BUTTON), KeyModifiers.NONE, 100_000_000L) { fired += it; true }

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
    fun firesOnceHeldForTheDurationThenReleases() {
        mouse(MouseInputEvent.PRESSED)
        // input checks between ticks must not count towards the hold
        frame()
        tick()
        assertEquals(emptyList<Boolean>(), fired)
        tick()
        assertEquals(listOf(true), fired)
        tick()
        assertEquals(listOf(true), fired)
        mouse(MouseInputEvent.RELEASED)
        tick()
        assertEquals(listOf(true, false), fired)
    }

    @Test
    fun releasingEarlyFiresNothingAndRestartsTheHold() {
        mouse(MouseInputEvent.PRESSED)
        tick()
        mouse(MouseInputEvent.RELEASED)
        tick()
        mouse(MouseInputEvent.PRESSED)
        tick()
        assertEquals(emptyList<Boolean>(), fired)
    }

    @Test
    fun aClickBeforeTheReleaseDoesNotProlongTheHold() {
        mouse(MouseInputEvent.PRESSED)
        tick()
        mouse(MouseInputEvent.PRESSED, OTHER_BUTTON)
        mouse(MouseInputEvent.RELEASED)
        tick()
        assertEquals(emptyList<Boolean>(), fired)
    }

    @Test
    fun aQuickClickDoesNotCompleteTheHold() {
        bind.mods = KeyModifiers.CTRL
        key(KeyInputEvent.PRESSED)
        mouse(MouseInputEvent.PRESSED)
        tick()
        mouse(MouseInputEvent.RELEASED)
        mouse(MouseInputEvent.PRESSED)
        key(KeyInputEvent.RELEASED)
        tick()
        assertEquals(emptyList<Boolean>(), fired)
    }

    private fun key(state: Int) = EventManager.INSTANCE.post(KeyInputEvent(TestKeys.keyLeftControl, 0.toChar(), state))

    private fun mouse(state: Int, button: Int = BUTTON) = EventManager.INSTANCE.post(MouseInputEvent(button, state))

    private fun tick() = EventManager.INSTANCE.post(TickEvent.End.INSTANCE)

    private fun frame() = EventManager.INSTANCE.post(FramebufferRenderEvent.End.INSTANCE)

    private companion object {
        const val BUTTON = 3
        const val OTHER_BUTTON = 4
    }
}
