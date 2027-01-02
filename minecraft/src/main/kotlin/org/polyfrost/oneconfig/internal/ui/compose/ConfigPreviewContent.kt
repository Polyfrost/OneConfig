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

//? if = 1.21.1
//import com.mojang.blaze3d.systems.RenderSystem

//? if >= 1.21.8 {
import org.polyfrost.compose.minecraft.mixin.render.GameRendererAccessor
import org.polyfrost.compose.minecraft.mixin.render.GuiRendererAccessor
//?}

//? if >= 26.1 {
import net.minecraft.client.renderer.ProjectionMatrixBuffer
import net.minecraft.client.renderer.state.gui.GuiRenderState
//?} elif >= 1.21.8 {
/*import net.minecraft.client.gui.render.state.GuiRenderState
import net.minecraft.client.renderer.CachedOrthoProjectionMatrixBuffer
*///?}

//? if >= 1.21.8 && < 26.2
//import net.minecraft.client.renderer.fog.FogRenderer

internal fun previewGuiSize(layoutSize: Int, viewportWidth: Int, windowWidth: Int, guiScale: Int): Int {
    val pixels = layoutSize.toLong() * viewportWidth
    val unit = windowWidth.toLong() * guiScale
    return ((pixels + unit - 1) / unit).toInt()
}

internal object ConfigPreviewContent {
    private val LOGGER = LogManager.getLogger("OneConfig/UI")

    @JvmField var mouseX = 0

    @JvmField var mouseY = 0

    //? if <= 1.8.9
    //@JvmField var screenPartialTick = 1f

    //? if >= 1.21.8
    private var state: GuiRenderState? = null

    // VulkanMod uploads buffers before anything it draws in a frame, so sharing the GUI's projection would draw the
    // preview with the size of the window
    //? if >= 26.1 {
    private val projection by lazy { ProjectionMatrixBuffer("oneconfig_preview") }
    //?} elif >= 1.21.8
    //private val projection by lazy { CachedOrthoProjectionMatrixBuffer("oneconfig_preview", 1000f, 11000f, true) }

    val content: @Composable (Any, Float, Shape, Modifier) -> Unit = { callback, glow, shape, modifier -> Content(callback, glow, shape, modifier) }

    @Composable
    private fun Content(callback: Any, glow: Float, shape: Shape, modifier: Modifier = Modifier) {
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
        private val rendered = mutableLongStateOf(0L)

        // game frames since the UI last drew this preview, which it only does while the preview is visible
        private var undrawnFrames = RELEASE_FRAMES
        private var layoutWidth = 0
        private var layoutHeight = 0
        private var sizeChanged = false
        private var pixelRatio = 0f
        private var guiScale = 0
        private var guiWidth = 0
        private var guiHeight = 0
        private var blitWidth = 0f
        private var blitHeight = 0f

        val origin = FloatArray(2)
        private var offscreen: PolyOffscreen? = null
        private var failed = false

        fun measure(coordinates: LayoutCoordinates) {
            val root = coordinates.findRootCoordinates().size
            if (root.width <= 0 || root.height <= 0) return
            val at = coordinates.localToRoot(Offset.Zero)
            origin[0] = at.x / root.width
            origin[1] = at.y / root.height
            val size = coordinates.size
            if (size.width == layoutWidth && size.height == layoutHeight) return
            layoutWidth = size.width
            layoutHeight = size.height
            sizeChanged = true
        }

        fun draw(scope: DrawScope) {
            rendered.longValue
            // tick skipped this frame because the preview wasn't visible in the one before
            if (undrawnFrames > 1) {
                //? if = 1.21.1 {
                /*// PolyOffscreen and withGuiProjection save the projection into the same slot, so the GUI's own is lost
                val projection = RenderSystem.getProjectionMatrix()
                val sorting = RenderSystem.getVertexSorting()
                *///?}
                renderPreview()
                //? if = 1.21.1
                //RenderSystem.setProjectionMatrix(projection, sorting)
            }
            undrawnFrames = 0
            val target = offscreen ?: return
            scope.drawPoly { with(target) { it.blit(0f, 0f, blitWidth, blitHeight) } }
        }

        fun tick() {
            if (failed) return
            if (undrawnFrames > 0) {
                if (undrawnFrames < RELEASE_FRAMES && ++undrawnFrames == RELEASE_FRAMES) close()
                return
            }
            undrawnFrames = 1
            renderPreview()
            // the UI has to draw again to show the new frame
            rendered.longValue++
        }

        private fun renderPreview() {
            val viewportWidth = McWindow.viewportWidth()
            val windowWidth = McWindow.windowWidth()
            if (layoutWidth <= 0 || layoutHeight <= 0 || viewportWidth <= 0 || windowWidth <= 0) return
            val ratio = viewportWidth.toFloat() / windowWidth
            val scale = McWindow.guiScale().coerceAtLeast(1)
            if (sizeChanged || ratio != pixelRatio || scale != guiScale) {
                sizeChanged = false
                pixelRatio = ratio
                guiScale = scale
                guiWidth = previewGuiSize(layoutWidth, viewportWidth, windowWidth, scale)
                guiHeight = previewGuiSize(layoutHeight, viewportWidth, windowWidth, scale)
                blitWidth = guiWidth * scale / ratio
                blitHeight = guiHeight * scale / ratio
            }
            val width = guiWidth * scale
            val height = guiHeight * scale
            val target = offscreen ?: PolyOffscreen(width, height).also { offscreen = it }
            target.resize(width, height)
            try {
                target.render { target.renderTarget?.let { render(preview, it, guiWidth, guiHeight, scale, origin) } }
            } catch (t: Throwable) {
                failed = true
                LOGGER.error("Config preview failed; hiding it", t)
                close()
            }
        }

        fun close() {
            offscreen?.close()
            offscreen = null
        }
    }

    private const val RELEASE_FRAMES = 60

    private fun render(preview: ConfigPreview, target: RenderTarget, guiWidth: Int, guiHeight: Int, scale: Int, origin: FloatArray) {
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
            val graphics = GuiGraphicsExtractor(mc, state, mx, my)
            GuiTargetRedirect.target = target
            GuiTargetRedirect.scissorTransform = GuiTargetRedirect.ScissorTransform { left, top, right, bottom ->
                intArrayOf(left * scale, target.height - bottom * scale, (right - left) * scale, (bottom - top) * scale)
            }
            val accessor = renderer as GuiRendererAccessor
            val previous = accessor.`polycompose$getRenderState`()
            accessor.`polycompose$setRenderState`(state)
            val guiProjection = renderer.guiProjectionMatrixBuffer
            renderer.guiProjectionMatrixBuffer = projection
            try {
                preview.render(graphics, guiWidth, guiHeight, mx, my, tickDelta)
                //? if >= 26.1 {
                //~ if >= 26.4 '(mx, my, tickDelta)' -> '()'
                graphics.extractDeferredElements()
                //?} else {
                /*graphics.renderDeferredElements()
                *///?}
                //? if >= 26.2 {
                renderer.render()
                //?} else
                //renderer.render(gameRenderer.`polycompose$getFogRenderer`().getBuffer(FogRenderer.FogMode.NONE))
            } finally {
                renderer.guiProjectionMatrixBuffer = guiProjection
                accessor.`polycompose$setRenderState`(previous)
                state.reset()
            }
            //?} elif > 1.8.9 {
            /*GuiTargetRedirect.target = target
            GuiTargetRedirect.scissorTransform = GuiTargetRedirect.ScissorTransform { left, top, right, bottom ->
                intArrayOf(left * scale, target.height - bottom * scale, (right - left) * scale, (bottom - top) * scale)
            }
            withGuiProjection(guiWidth, guiHeight) {
                target.bindWrite(true)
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
