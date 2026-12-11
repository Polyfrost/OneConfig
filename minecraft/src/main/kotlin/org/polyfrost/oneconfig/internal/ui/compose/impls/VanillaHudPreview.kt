//? if >= 1.21.8 {
@file:OptIn(ExperimentalOneConfigUiApi::class)
package org.polyfrost.oneconfig.internal.ui.compose.impls

import net.minecraft.client.gui.GuiGraphicsExtractor
//? if >= 26.4 {
import net.minecraft.client.gui.GuiPipeline
//?} else
//import net.minecraft.client.renderer.RenderPipelines
import net.minecraft.resources.Identifier
import org.polyfrost.oneconfig.api.ui.v1.ExperimentalOneConfigUiApi
import org.polyfrost.oneconfig.api.ui.v1.platform.VanillaHudElement
import org.polyfrost.oneconfig.api.ui.v1.platform.VanillaHudHooks
import org.polyfrost.oneconfig.internal.VanillaHudSampler
import org.polyfrost.oneconfig.internal.ui.hud.VanillaHudFootprint

internal object VanillaHudPreview {
    private val HOTBAR = Identifier.withDefaultNamespace("hud/hotbar")
    private val HOTBAR_SELECTION = Identifier.withDefaultNamespace("hud/hotbar_selection")
    private val EXPERIENCE_BAR = Identifier.withDefaultNamespace("hud/experience_bar_background")
    private val HEART_CONTAINER = Identifier.withDefaultNamespace("hud/heart/container")
    private val HEART_FULL = Identifier.withDefaultNamespace("hud/heart/full")
    private val FOOD_EMPTY = Identifier.withDefaultNamespace("hud/food_empty")
    private val FOOD_FULL = Identifier.withDefaultNamespace("hud/food_full")
    private val CROSSHAIR = Identifier.withDefaultNamespace("hud/crosshair")

    //? if >= 26.4 {
    private val TEXTURED = GuiPipeline.TEXTURED
    private val CROSSHAIR_PIPELINE = GuiPipeline.CROSSHAIR
    //?} else {
    /*private val TEXTURED = RenderPipelines.GUI_TEXTURED
    private val CROSSHAIR_PIPELINE = RenderPipelines.CROSSHAIR
    *///?}

    fun extract(ctx: GuiGraphicsExtractor, width: Int, height: Int) {
        VanillaHudFootprint.begin()
        try {
            draw(ctx, width, height)
            //? if >= 1.21.11
            VanillaHudSampler.drawOffWorld(ctx)
        } finally {
            VanillaHudFootprint.end(width.toFloat(), height.toFloat())
        }
    }

    private fun draw(ctx: GuiGraphicsExtractor, width: Int, height: Int) {
        val left = width / 2 - 91
        ctx.blitSprite(TEXTURED, HOTBAR, left, height - 22, 182, 22)
        ctx.blitSprite(TEXTURED, HOTBAR_SELECTION, left - 1, height - 23, 24, 23)
        ctx.blitSprite(TEXTURED, EXPERIENCE_BAR, left, height - 29, 182, 5)
        val statsY = height - 39
        for (i in 0 until 10) {
            val heartX = left + i * 8
            ctx.blitSprite(TEXTURED, HEART_CONTAINER, heartX, statsY, 9, 9)
            ctx.blitSprite(TEXTURED, HEART_FULL, heartX, statsY, 9, 9)
            val foodX = width / 2 + 91 - i * 8 - 9
            ctx.blitSprite(TEXTURED, FOOD_EMPTY, foodX, statsY, 9, 9)
            ctx.blitSprite(TEXTURED, FOOD_FULL, foodX, statsY, 9, 9)
        }
        if (VanillaHudHooks.top(VanillaHudElement.CROSSHAIR)?.let { it.intercept == null } == true) return
        ctx.blitSprite(CROSSHAIR_PIPELINE, CROSSHAIR, (width - 15) / 2, (height - 15) / 2, 15, 15)
    }
}
//?}
