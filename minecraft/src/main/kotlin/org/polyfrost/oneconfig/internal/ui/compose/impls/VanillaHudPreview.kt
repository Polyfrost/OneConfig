@file:OptIn(ExperimentalOneConfigUiApi::class)
package org.polyfrost.oneconfig.internal.ui.compose.impls

import net.minecraft.resources.Identifier
import org.polyfrost.oneconfig.api.ui.v1.ExperimentalOneConfigUiApi
import org.polyfrost.oneconfig.api.ui.v1.platform.VanillaHud
import org.polyfrost.oneconfig.api.ui.v1.platform.VanillaHudElement
import org.polyfrost.oneconfig.internal.ui.hud.VanillaHudFootprint
//? if > 1.8.9 {
import net.minecraft.client.gui.GuiGraphicsExtractor
//?}
//? if >= 26.4 {
import net.minecraft.client.gui.GuiPipeline
//?} elif >= 1.21.8 {
/*import net.minecraft.client.renderer.RenderPipelines
*///?} elif > 1.8.9 {
/*import com.mojang.blaze3d.platform.GlStateManager
import com.mojang.blaze3d.systems.RenderSystem
*///?} else {
/*import com.mojang.blaze3d.platform.GlStateManager
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.GuiElement
*///?}

internal object VanillaHudPreview {
    //? if > 1.8.9 {
    private val HOTBAR = Identifier.withDefaultNamespace("hud/hotbar")
    private val HOTBAR_SELECTION = Identifier.withDefaultNamespace("hud/hotbar_selection")
    private val EXPERIENCE_BAR = Identifier.withDefaultNamespace("hud/experience_bar_background")
    private val HEART_CONTAINER = Identifier.withDefaultNamespace("hud/heart/container")
    private val HEART_FULL = Identifier.withDefaultNamespace("hud/heart/full")
    private val FOOD_EMPTY = Identifier.withDefaultNamespace("hud/food_empty")
    private val FOOD_FULL = Identifier.withDefaultNamespace("hud/food_full")
    private val CROSSHAIR = Identifier.withDefaultNamespace("hud/crosshair")
    //?} else
    //private val WIDGETS = Identifier("textures/gui/widgets.png")

    //? if >= 26.4 {
    private val TEXTURED = GuiPipeline.TEXTURED
    private val CROSSHAIR_PIPELINE = GuiPipeline.CROSSHAIR
    //?} elif >= 1.21.8 {
    /*private val TEXTURED = RenderPipelines.GUI_TEXTURED
    private val CROSSHAIR_PIPELINE = RenderPipelines.CROSSHAIR
    *///?}

    //? if > 1.8.9 {
    fun extract(ctx: GuiGraphicsExtractor, width: Int, height: Int) {
    //?} else
    //fun extract(width: Int, height: Int) {
        VanillaHudFootprint.begin()
        try {
            //? if > 1.8.9 {
            draw(ctx, width, height)
            //?} else
            //draw(width, height)
        } finally {
            //? if > 1.8.9 && < 1.21.8 {
            /*RenderSystem.disableBlend()
            *///?} elif = 1.8.9
            //GlStateManager.disableBlend()
            VanillaHudFootprint.end(width.toFloat(), height.toFloat())
        }
    }

    //? if > 1.8.9 {
    private fun draw(ctx: GuiGraphicsExtractor, width: Int, height: Int) {
        //? if < 1.21.8
        //RenderSystem.enableBlend()
        val left = width / 2 - 91
        if (!VanillaHud.isClaimed(VanillaHudElement.HOTBAR)) {
            sprite(ctx, HOTBAR, left, height - 22, 182, 22)
            sprite(ctx, HOTBAR_SELECTION, left - 1, height - 23, 24, 23)
        }
        if (!VanillaHud.isClaimed(VanillaHudElement.EXPERIENCE)) sprite(ctx, EXPERIENCE_BAR, left, height - 29, 182, 5)
        val statsY = height - 39
        val health = !VanillaHud.isClaimed(VanillaHudElement.HEALTH)
        val food = !VanillaHud.isClaimed(VanillaHudElement.FOOD)
        for (i in 0 until 10) {
            if (health) {
                sprite(ctx, HEART_CONTAINER, left + i * 8, statsY, 9, 9)
                sprite(ctx, HEART_FULL, left + i * 8, statsY, 9, 9)
            }
            if (food) {
                val foodX = width / 2 + 91 - i * 8 - 9
                sprite(ctx, FOOD_EMPTY, foodX, statsY, 9, 9)
                sprite(ctx, FOOD_FULL, foodX, statsY, 9, 9)
            }
        }
        if (VanillaHud.isClaimed(VanillaHudElement.CROSSHAIR)) return
        //? if >= 1.21.8 {
        ctx.blitSprite(CROSSHAIR_PIPELINE, CROSSHAIR, (width - 15) / 2, (height - 15) / 2, 15, 15)
        //?} else {
        /*RenderSystem.blendFuncSeparate(
            GlStateManager.SourceFactor.ONE_MINUS_DST_COLOR, GlStateManager.DestFactor.ONE_MINUS_SRC_COLOR,
            GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ZERO,
        )
        ctx.blitSprite(CROSSHAIR, (width - 15) / 2, (height - 15) / 2, 15, 15)
        RenderSystem.defaultBlendFunc()
        *///?}
    }

    private fun sprite(ctx: GuiGraphicsExtractor, sprite: Identifier, x: Int, y: Int, width: Int, height: Int) {
        //? if >= 1.21.8 {
        ctx.blitSprite(TEXTURED, sprite, x, y, width, height)
        //?} else
        //ctx.blitSprite(sprite, x, y, width, height)
    }
    //?} else {
    /*private fun draw(width: Int, height: Int) {
        val minecraft = Minecraft.getInstance()
        val gui = minecraft.gui
        val left = width / 2 - 91
        GlStateManager.enableBlend()
        GlStateManager.color4f(1f, 1f, 1f, 1f)
        if (!VanillaHud.isClaimed(VanillaHudElement.HOTBAR)) {
            minecraft.textureManager.bind(WIDGETS)
            gui.drawTexture(left, height - 22, 0, 0, 182, 22)
            gui.drawTexture(left - 1, height - 23, 0, 22, 24, 22)
        }
        minecraft.textureManager.bind(GuiElement.ICONS_LOCATION)
        if (!VanillaHud.isClaimed(VanillaHudElement.EXPERIENCE)) gui.drawTexture(left, height - 29, 0, 64, 182, 5)
        val statsY = height - 39
        val health = !VanillaHud.isClaimed(VanillaHudElement.HEALTH)
        val food = !VanillaHud.isClaimed(VanillaHudElement.FOOD)
        for (i in 0 until 10) {
            if (health) {
                gui.drawTexture(left + i * 8, statsY, 16, 0, 9, 9)
                gui.drawTexture(left + i * 8, statsY, 52, 0, 9, 9)
            }
            if (food) {
                val foodX = width / 2 + 91 - i * 8 - 9
                gui.drawTexture(foodX, statsY, 16, 27, 9, 9)
                gui.drawTexture(foodX, statsY, 52, 27, 9, 9)
            }
        }
        if (VanillaHud.isClaimed(VanillaHudElement.CROSSHAIR)) return
        GlStateManager.blendFuncSeparate(775, 769, 1, 0)
        gui.drawTexture(width / 2 - 7, height / 2 - 7, 0, 0, 16, 16)
        GlStateManager.blendFuncSeparate(770, 771, 1, 0)
    }
    *///?}
}
