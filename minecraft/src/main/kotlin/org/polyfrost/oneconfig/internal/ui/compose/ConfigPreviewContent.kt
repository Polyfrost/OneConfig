@file:OptIn(ExperimentalOneConfigUiApi::class)

package org.polyfrost.oneconfig.internal.ui.compose

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.findRootCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.unit.dp
import com.mojang.blaze3d.pipeline.RenderTarget
import kotlin.math.ceil
import kotlin.math.roundToInt
import net.minecraft.client.Minecraft
import org.apache.logging.log4j.LogManager
import org.polyfrost.compose.backend.drawPoly
import org.polyfrost.compose.minecraft.canvas.PolyOffscreen
import org.polyfrost.compose.minecraft.platform.McWindow
import org.polyfrost.compose.minecraft.preview.McFrameHooks
import org.polyfrost.oneconfig.api.ui.v1.ExperimentalOneConfigUiApi
import org.polyfrost.oneconfig.api.ui.v1.platform.ConfigPreview

//? if > 1.8.9 {
import net.minecraft.client.gui.GuiGraphicsExtractor
import org.polyfrost.compose.minecraft.render.GuiTargetRedirect
//?}

//? if < 1.21.8
//import org.polyfrost.compose.minecraft.render.withGuiProjection

//? if >= 1.21.8 {
import org.polyfrost.compose.minecraft.mixin.render.GameRendererAccessor
import org.polyfrost.compose.minecraft.mixin.render.GuiRendererAccessor
//?}

//? if >= 26.1 {
import net.minecraft.client.renderer.state.gui.GuiRenderState
//?} elif >= 1.21.8
//import net.minecraft.client.gui.render.state.GuiRenderState

//? if >= 1.21.8 && < 26.2
//import net.minecraft.client.renderer.fog.FogRenderer

internal object ConfigPreviewContent {
    private val LOGGER = LogManager.getLogger("OneConfig/UI")

    @JvmField var mouseX = 0

    @JvmField var mouseY = 0

    //? if <= 1.8.9
    //@JvmField var screenPartialTick = 1f

    //? if >= 1.21.8
    private var state: GuiRenderState? = null

    val content: @Composable (Any, Float, Shape, Modifier) -> Unit = { callback, glow, shape, modifier -> Content(callback, glow, shape, modifier) }

    @Composable
    private fun Content(callback: Any, glow: Float, shape: Shape, modifier: Modifier) {
        val preview = callback as? ConfigPreview
        if (preview == null) {
            LaunchedEffect(callback) { LOGGER.warn("Config preview is a {}, not a ConfigPreview; it can't be drawn", callback.javaClass.name) }
            return
        }
        val surface = remember(preview) { PreviewSurface(preview) }
        DisposableEffect(surface) {
            register(surface)
            onDispose { unregister(surface) }
        }
        Box(modifier.onGloballyPositioned(surface::measure)) {
            if (glow > 0f) Box(Modifier.matchParentSize().blur(glow.dp, BlurredEdgeTreatment(shape)).drawBehind { surface.draw(this) })
            Box(Modifier.matchParentSize().drawBehind { surface.draw(this) })
        }
    }

    private val surfaces = ArrayList<PreviewSurface>()
    private var hook: AutoCloseable? = null

    private fun register(surface: PreviewSurface) {
        surfaces += surface
        //? if >= 26.1 {
        if (hook == null) hook = McFrameHooks.beforeExtract { for (s in surfaces.toTypedArray()) s.tick() }
        //?} else
        //if (hook == null) hook = McFrameHooks.beforeUi { for (s in surfaces.toTypedArray()) s.tick() }
    }

    private fun unregister(surface: PreviewSurface) {
        surfaces -= surface
        surface.close()
        if (surfaces.isEmpty()) {
            hook?.close()
            hook = null
        }
    }

    private class PreviewSurface(private val preview: ConfigPreview) {
        // bump after each render for redraw
        private val rendered = mutableLongStateOf(0L)
        private var lastDrawNanos = 0L
        private var bumpedAt = 0L
        private var fractionW = 0f
        private var fractionH = 0f

        val origin = FloatArray(2)
        private var offscreen: PolyOffscreen? = null
        private var failed = false

        fun measure(coordinates: LayoutCoordinates) {
            val root = coordinates.findRootCoordinates().size
            if (root.width <= 0 || root.height <= 0) return
            val at = coordinates.localToRoot(Offset.Zero)
            origin[0] = at.x / root.width
            origin[1] = at.y / root.height
            fractionW = coordinates.size.width.toFloat() / root.width
            fractionH = coordinates.size.height.toFloat() / root.height
        }

        fun draw(scope: DrawScope) {
            rendered.longValue
            lastDrawNanos = System.nanoTime()
            val target = offscreen ?: return
            val w = scope.size.width
            val h = scope.size.height
            scope.drawPoly { with(target) { it.blit(0f, 0f, w, h) } }
        }

        fun tick() {
            if (failed) return
            val now = System.nanoTime()
            //bump so rendering is caught up
            if (now - lastDrawNanos > IDLE_NANOS) {
                if (now - lastDrawNanos > RELEASE_NANOS) close()
                if (now - bumpedAt > HEARTBEAT_NANOS) {
                    bumpedAt = now
                    rendered.longValue++
                }
                return
            }
            val width = ceil(fractionW * McWindow.viewportWidth()).toInt()
            val height = ceil(fractionH * McWindow.viewportHeight()).toInt()
            if (width <= 0 || height <= 0) return
            val target = offscreen ?: PolyOffscreen(width, height).also { offscreen = it }
            target.resize(width, height)
            try {
                var drawn = false
                target.render { target.renderTarget?.let { drawn = render(preview, it, width, height, origin) } }
                if (drawn && target.hasContent) rendered.longValue++
            } catch (t: Throwable) {
                failed = true
                LOGGER.error("Config preview failed; hiding it", t)
            }
        }

        fun close() {
            offscreen?.close()
            offscreen = null
        }
    }

    private const val IDLE_NANOS = 250_000_000L
    private const val HEARTBEAT_NANOS = 100_000_000L
    private const val RELEASE_NANOS = 1_000_000_000L

    private fun render(preview: ConfigPreview, target: RenderTarget, width: Int, height: Int, origin: FloatArray): Boolean {
        val scale = McWindow.guiScale().coerceAtLeast(1)
        val guiWidth = width / scale
        val guiHeight = height / scale
        if (guiWidth <= 0 || guiHeight <= 0) return false
        val mx = mouseX - (origin[0] * McWindow.guiWidth()).roundToInt()
        val my = mouseY - (origin[1] * McWindow.guiHeight()).roundToInt()
        val tickDelta = partialTick()

        //? if > 1.8.9 {
        val previousTarget = GuiTargetRedirect.target
        val previousScissor = GuiTargetRedirect.scissorTransform
        //?}
        try {
            //? if >= 1.21.8 {
            val mc = Minecraft.getInstance()
            val gameRenderer = mc.gameRenderer as GameRendererAccessor
            val renderer = gameRenderer.`polycompose$getGuiRenderer`()
            val state = state ?: GuiRenderState().also { this.state = it }
            //? if >= 1.21.11 {
            val graphics = GuiGraphicsExtractor(mc, state, mx, my)
            //?} else
            //val graphics = GuiGraphicsExtractor(mc, state)
            GuiTargetRedirect.target = target
            GuiTargetRedirect.scissorTransform = GuiTargetRedirect.ScissorTransform { left, top, right, bottom ->
                intArrayOf(left * scale, target.height - bottom * scale, (right - left) * scale, (bottom - top) * scale)
            }
            val accessor = renderer as GuiRendererAccessor
            val previous = accessor.`polycompose$getRenderState`()
            accessor.`polycompose$setRenderState`(state)
            try {
                preview.render(graphics, guiWidth, guiHeight, mx, my, tickDelta)
                //? if >= 26.1 {
                graphics.extractDeferredElements(mx, my, tickDelta)
                //?} elif >= 1.21.10 {
                /*graphics.renderDeferredElements()
                *///?} else
                //graphics.renderDeferredTooltip()
                //? if >= 26.2 {
                renderer.render()
                //?} else
                //renderer.render(gameRenderer.`polycompose$getFogRenderer`().getBuffer(FogRenderer.FogMode.NONE))
            } finally {
                accessor.`polycompose$setRenderState`(previous)
                state.reset()
            }
            //?} elif > 1.8.9 {
            /*GuiTargetRedirect.target = target
            GuiTargetRedirect.scissorTransform = GuiTargetRedirect.ScissorTransform { left, top, right, bottom ->
                intArrayOf(left * scale, target.height - bottom * scale, (right - left) * scale, (bottom - top) * scale)
            }
            withGuiProjection(guiWidth, guiHeight) {
                //? if < 1.21.5
                //target.bindWrite(true)
                val mc = Minecraft.getInstance()
                val graphics = GuiGraphicsExtractor(mc, mc.renderBuffers().bufferSource())
                preview.render(graphics, guiWidth, guiHeight, mx, my, tickDelta)
                graphics.flush()
            }
            *///?} else {
            /*withGuiProjection(guiWidth, guiHeight) {
                target.bindWrite(true)
                preview.render(guiWidth, guiHeight, mx, my, tickDelta)
            }
            *///?}
        } finally {
            //? if > 1.8.9 {
            GuiTargetRedirect.scissorTransform = previousScissor
            GuiTargetRedirect.target = previousTarget
            //?}
        }
        return true
    }

    private fun partialTick(): Float {
        //? if >= 1.21.4 {
        return Minecraft.getInstance().deltaTracker.getGameTimeDeltaPartialTick(false)
        //?} elif > 1.8.9 {
        /*return Minecraft.getInstance().timer.getGameTimeDeltaPartialTick(false)
        *///?} else
        //return screenPartialTick
    }
}
