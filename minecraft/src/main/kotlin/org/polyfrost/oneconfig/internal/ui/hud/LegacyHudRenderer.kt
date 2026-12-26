package org.polyfrost.oneconfig.internal.ui.hud

import androidx.compose.runtime.snapshots.Snapshot
import java.util.Collections
import java.util.WeakHashMap
import org.apache.logging.log4j.LogManager
import org.polyfrost.oneconfig.api.hud.v1.HudManager
import org.polyfrost.oneconfig.api.hud.v1.LegacyHud
import org.polyfrost.oneconfig.api.hud.v1.LegacyHudMarker
import org.polyfrost.compose.minecraft.render.gl.GuiDraw

//? if > 1.8.9 {
import net.minecraft.client.gui.GuiGraphicsExtractor
//?}

//? if < 1.21.8 {
/*import com.mojang.blaze3d.platform.GlStateManager
import org.lwjgl.opengl.GL11
*///?}

//? if > 1.8.9 && < 1.21.8 {
/*import net.minecraft.client.Minecraft
*///?}

private val LOGGER = LogManager.getLogger("OneConfig/HUD-Render")

object LegacyHudRenderer {
    /**
     * Reused across frames to hold the HUDs drawn this frame because HUD callbacks may add to or remove
     * from [HudManager.activeInstances] which must never be iterated while they run
     */
    private val frame = ArrayList<LegacyHud>()

    /**
     * HUDs that already logged a failure since a throwing HUD usually throws every frame and would flood
     * the log at framerate
     *
     * Weak so a removed HUD can be collected
     */
    private val reportedFailures =
        Collections.newSetFromMap(WeakHashMap<LegacyHud, Boolean>())

    private fun reportFailure(hud: LegacyHud, e: Throwable) {
        if (!reportedFailures.add(hud)) return
        LOGGER.error(
            "Failed to render HUD ${hud.title}; it was dropped from this frame and further failures " +
                "from it will not be logged",
            e,
        )
    }

    private val drawLive: GuiDraw = ::renderLive

    /** [renderLive], or null when it has nothing to draw */
    internal val liveDraw: GuiDraw?
        get() = drawLive.takeIf { CompatOverlayRenderer.hasHooks() || hasLegacyHud() }

    private fun hasLegacyHud(): Boolean {
        val instances = HudManager.activeInstances
        for (i in instances.indices) if (instances[i] is LegacyHud) return true
        return false
    }

    //~ if = 1.8.9 '(graphics: GuiGraphicsExtractor)' -> '()'
    fun renderLive(graphics: GuiGraphicsExtractor) {
        //~ if = 1.8.9 '(graphics, ' -> '('
        renderLive(graphics, HudManager.LAYER_ALL, null)
    }

    /**
     * Draws the HUDs of [layer] which sit above every Compose HUD in it when [above] is true, the rest when it is
     * false, and all of them when it is null
     */
    // shortcut: a legacy HUD goes under or over all Compose HUDs, split the Compose layer to put one in between
    //~ if = 1.8.9 '(graphics: GuiGraphicsExtractor, ' -> '('
    fun renderLive(graphics: GuiGraphicsExtractor, layer: Int, above: Boolean?) {
        if (HudManager.isHiddenByMenu) return
        //~ if = 1.8.9 '(graphics, ' -> '('
        renderLiveHuds(graphics, layer, above)
        if (above == true || layer == HudManager.LAYER_UNDER_CHAT) return
        //~ if = 1.8.9 '.render(graphics)' -> '.render()'
        if (CompatOverlayRenderer.oneConfigScreenOpen()) CompatOverlayRenderer.render(graphics)
    }

    private fun topComposeZOrder(layer: Int): Int {
        val instances = HudManager.activeInstances
        var top = Int.MIN_VALUE
        for (i in instances.indices) {
            val hud = instances[i]
            if (hud !is LegacyHudMarker && hud.isVisible.value && HudManager.inLayer(hud, layer)) top = maxOf(top, hud.zOrder)
        }
        return top
    }

    //~ if = 1.8.9 '(graphics: GuiGraphicsExtractor, ' -> '('
    private fun renderLiveHuds(graphics: GuiGraphicsExtractor, layer: Int, above: Boolean?) {
        frame.clear()
        val instances = HudManager.activeInstances
        val top = if (above == null) 0 else topComposeZOrder(layer)
        for (i in instances.indices) {
            val hud = instances[i]
            if (hud !is LegacyHud) continue
            if (!HudManager.inLayer(hud, layer)) continue
            if (above != null && above != (hud.zOrder > top)) continue
            if (HudManager.passesVisibilityRules(hud)) frame.add(hud) else setShown(hud, false)
        }
        if (frame.size > 1) frame.sortBy { it.zOrder }
        for (i in frame.indices) {
            val hud = frame[i]
            try {
                HudManager.updateIfDue(hud)
                val shown = HudManager.isPreviewing(hud) || hud.shouldShow()
                setShown(hud, shown)
                if (!shown) continue
                val hudScale = hud.frameScale
                val (mw, mh) = hud.frameMinimumSize()
                val w = mw * hudScale
                val h = mh * hudScale
                if (hud.renderedW != w || hud.renderedH != h) {
                    Snapshot.withMutableSnapshot {
                        hud.renderedW = w
                        hud.renderedH = h
                    }
                }
                hud.settlePin()
                //? if < 1.21.8 {
                /*//~ if = 1.8.9 '(graphics)' -> '()'
                clearDepth(graphics)
                *///?}
                //? if >= 1.21.8 {
                val pose = graphics.pose()
                pose.pushMatrix()
                try {
                    pose.translate(hud.frameX, hud.frameY)
                    if (hudScale != 1f) pose.scale(hudScale, hudScale)
                    hud.render(graphics)
                } finally {
                    pose.popMatrix()
                }
                //? } elif > 1.8.9 {
                /*val pose = graphics.pose()
                pose.pushPose()
                try {
                    pose.translate(hud.frameX.toDouble(), hud.frameY.toDouble(), 0.0)
                    if (hudScale != 1f) pose.scale(hudScale, hudScale, 1f)
                    hud.render(graphics)
                } finally {
                    pose.popPose()
                }
                *///?} else {
                /*GlStateManager.pushMatrix()
                try {
                    GlStateManager.translatef(hud.frameX, hud.frameY, 0f)
                    if (hudScale != 1f) GlStateManager.scalef(hudScale, hudScale, 1f)
                    hud.render()
                } finally {
                    GlStateManager.popMatrix()
                }
                *///?}
            } catch (e: Throwable) {
                reportFailure(hud, e)
            }
        }
        frame.clear()
    }

    //? if < 1.21.8 {
    /*/** Vanilla HUD layers and items leave depth behind, which would decide what is on top instead of the drawing order */
    //~ if = 1.8.9 '(graphics: GuiGraphicsExtractor)' -> '()'
    internal fun clearDepth(graphics: GuiGraphicsExtractor) {
        //? if > 1.8.9 {
        graphics.flush()
        GlStateManager._clear(GL11.GL_DEPTH_BUFFER_BIT, Minecraft.ON_OSX)
        //?} else
        //GlStateManager.clear(GL11.GL_DEPTH_BUFFER_BIT)
    }
    *///?}

    private fun setShown(hud: LegacyHud, shown: Boolean) {
        if (hud.isVisible.value != shown) Snapshot.withMutableSnapshot { hud.isVisible.value = shown }
    }
}
