package org.polyfrost.oneconfig.api.hud.v1.events

import org.polyfrost.oneconfig.api.event.v1.events.Event

/**
 * Event fired when the HUD editor is opened or closed
 */
public open class HudEditorToggleEvent private constructor(
    @JvmField public val open: Boolean,
    /**
     * Whether the editor screen is already being torn down, so nothing needs to close it
     */
    @JvmField public val screenAlreadyGone: Boolean,
) : Event {

    public companion object {
        @JvmField public val OPEN: HudEditorToggleEvent = HudEditorToggleEvent(true, false)
        @JvmField public val CLOSE: HudEditorToggleEvent = HudEditorToggleEvent(false, false)
        @JvmField public val SCREEN_REMOVED: HudEditorToggleEvent = HudEditorToggleEvent(false, true)
    }
}
