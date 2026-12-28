package org.polyfrost.oneconfig.internal.ui.components

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.polyfrost.oneconfig.api.event.v1.EventManager
import org.polyfrost.oneconfig.api.hud.v1.events.HudEditorToggleEvent

class ModToggleFlipsTest {

    @Test
    fun closingTheHudEditorRefreshesTheSwitches() {
        val before = ModToggleFlips.count

        EventManager.INSTANCE.post(HudEditorToggleEvent.OPEN)
        assertEquals(before, ModToggleFlips.count)

        EventManager.INSTANCE.post(HudEditorToggleEvent.SCREEN_REMOVED)
        assertEquals(before + 1, ModToggleFlips.count)
    }
}
