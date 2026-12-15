@file:OptIn(ExperimentalOneConfigUiApi::class)

package org.polyfrost.oneconfig.api.ui.v1.platform

import com.mojang.blaze3d.platform.InputConstants
//? if > 1.8.9
import net.minecraft.client.InputType
import net.minecraft.client.Minecraft
import org.apache.logging.log4j.LogManager
import org.polyfrost.compose.minecraft.hud.HudInput
import org.polyfrost.oneconfig.api.hud.v1.HudClickInput
import org.polyfrost.oneconfig.api.hud.v1.HudManager
import org.polyfrost.oneconfig.api.hud.v1.HudMouseButton
import org.polyfrost.oneconfig.api.platform.v1.Platform
import org.polyfrost.oneconfig.api.ui.v1.ExperimentalOneConfigUiApi
import org.polyfrost.oneconfig.internal.ui.hud.ScreenWidgetHit

internal object HudFrameHooks {
    private val LOGGER = LogManager.getLogger("OneConfig/HudFrame")
    private var pointerFailed = false

    init {
        HudClickInput.screenHit = { x, y -> ScreenWidgetHit.at(currentScreen(), x, y) }
        HudClickInput.screenTakesPointer = { x, y -> ScreenWidgetHit.screenTakesPointer(currentScreen(), x, y) }
    }

    @JvmStatic
    fun beginFrame(partialTick: Float) {
        HudManager.partialTick = partialTick
        feedPointer()
    }

    @JvmStatic
    fun consumeButton(button: Int, pressed: Boolean): Boolean {
        val kind = kind(button)
        if (kind < 0) return false
        feedPointer()
        //? if > 1.8.9
        if (currentScreen() != null) Minecraft.getInstance().setLastInputType(InputType.MOUSE)
        return HudClickInput.consumeButton(kind, pressed)
    }

    @JvmStatic
    fun screenIgnoredPress(button: Int): Boolean {
        val kind = kind(button)
        return kind >= 0 && HudClickInput.screenIgnoredPress(kind)
    }

    private fun kind(button: Int): Int =
        when (button) {
            InputConstants.MOUSE_BUTTON_LEFT -> HudMouseButton.Left.ordinal
            InputConstants.MOUSE_BUTTON_RIGHT -> HudMouseButton.Right.ordinal
            InputConstants.MOUSE_BUTTON_MIDDLE -> HudMouseButton.Middle.ordinal
            else -> -1
        }

    private fun feedPointer() {
        try {
            val anyScreen = Minecraft.getInstance().isWindowActive && currentScreen() != null
            HudClickInput.updatePointer(HudInput.pointerX, HudInput.pointerY, HudInput.pointerAllowed, anyScreen)
        } catch (e: Throwable) {
            if (e is VirtualMachineError) throw e
            if (!pointerFailed) {
                pointerFailed = true
                LOGGER.error("Failed to read the pointer for HUD click regions", e)
            }
        }
    }

    private fun currentScreen(): Any? =
        try {
            Platform.screen().current<Any?>()
        } catch (_: Throwable) {
            null
        }
}
