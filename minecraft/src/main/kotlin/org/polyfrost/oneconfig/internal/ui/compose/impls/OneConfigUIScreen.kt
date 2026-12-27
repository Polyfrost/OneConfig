package org.polyfrost.oneconfig.internal.ui.compose.impls

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalWindowInfo
import com.mojang.blaze3d.platform.InputConstants
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.pow
import net.minecraft.client.Minecraft
import org.apache.logging.log4j.LogManager
import org.polyfrost.compose.host.controller.Controllers
import org.polyfrost.compose.minecraft.mc.McItemIcons
import org.polyfrost.compose.render.PolyBitmap
import org.polyfrost.compose.render.PolyGlyphPage
import org.polyfrost.compose.render.PolyRenderer
import org.polyfrost.compose.render.PolyTessellator
import org.polyfrost.oneconfig.api.config.v1.ConfigManager
import org.polyfrost.oneconfig.api.config.v1.Tree
import org.polyfrost.oneconfig.api.hud.v1.HudManager
import org.polyfrost.oneconfig.api.platform.v1.Platform
import org.polyfrost.oneconfig.api.ui.v1.keybind.KeybindManager
import org.polyfrost.oneconfig.api.ui.v1.platform.OneConfigComposeOptions
import org.polyfrost.oneconfig.internal.ClassPreloader
import org.polyfrost.oneconfig.internal.MainMenuFpsSampler
import org.polyfrost.oneconfig.internal.OneConfig
import org.polyfrost.oneconfig.internal.OneConfigConfig
import org.polyfrost.oneconfig.internal.ThemeConfig
import org.polyfrost.oneconfig.internal.ui.OneConfigInterface
import org.polyfrost.oneconfig.internal.ui.UiErrors
import org.polyfrost.oneconfig.internal.ui.api.ConfigRegistry
import org.polyfrost.oneconfig.internal.ui.api.ConfigSource
import org.polyfrost.oneconfig.api.ui.v1.ExperimentalOneConfigUiApi
import org.polyfrost.oneconfig.api.ui.v1.OneConfigScreenOptions
import org.polyfrost.oneconfig.internal.ui.api.HotwireBridge
import org.polyfrost.compose.minecraft.screen.ComposeScreen
import org.polyfrost.compose.minecraft.screen.ComposeSupport
import org.polyfrost.oneconfig.internal.ui.compose.ConfigPreviewContent
import org.polyfrost.oneconfig.internal.ui.compose.OneConfigComposeHooks
import org.polyfrost.oneconfig.internal.ui.guiCloseAnimationMillis
import org.polyfrost.oneconfig.internal.ui.hud.LegacyHudRenderer
import org.polyfrost.oneconfig.internal.ui.hud.screens.HudEditorViewport
import org.polyfrost.oneconfig.internal.ui.keybind.KeybindRecordingBus
import org.polyfrost.oneconfig.internal.ui.navigation.graph.ModConfigRoute
import org.polyfrost.oneconfig.internal.ui.navigation.graph.ModsGraph
import org.polyfrost.oneconfig.internal.ui.screens.ConfigPreviewHost
import org.polyfrost.oneconfig.internal.ui.shell.HudEditorRoute
import org.polyfrost.oneconfig.internal.ui.shell.SearchFocus
import org.polyfrost.oneconfig.internal.ui.shell.ShellController
import org.polyfrost.oneconfig.internal.ui.sound.UiSoundEvent
import org.polyfrost.oneconfig.internal.ui.sound.UiSounds
import org.polyfrost.design.ui.internal.themes.updateAccent
import org.polyfrost.oneconfig.utils.v1.Multithreading

//? if > 1.8.9 {
import java.nio.file.Path
import net.minecraft.client.gui.GuiGraphicsExtractor
import org.polyfrost.oneconfig.api.platform.v1.internal.ScreenPlatformImpl
//?}

//? if < 1.21.11 && > 1.8.9 {
/*import org.lwjgl.glfw.GLFW
*///?}

@OptIn(ExperimentalOneConfigUiApi::class)
class OneConfigUIScreen @JvmOverloads constructor(
    private val initialTreeId: String? = null,
    private val initialCategory: String? = null,
    private val initialTree: Tree? = null,
) : ComposeScreen(options = OneConfigComposeOptions) {
    private var initialRoute: Any? = null

    override val retainsScene: Boolean get() = this === sharedScreen

    // over the blur, legacy HUDs stay as sharp as the HUD previews next to them
    override val underlay get() = LegacyHudRenderer.liveDraw.takeIf { client.level != null }

    override fun blurAlpha(): Float {
        if (!ThemeConfig.enableBackgroundBlur || ThemeConfig.reduceTransparency) return 0f
        if (!ThemeConfig.animations) return if (closeRequested) 0f else 1f
        val now = System.currentTimeMillis()
        val progress = if (closeRequested) {
            if (closeAnimationMs <= 0L) 0f
            else 1f - easeOutExpo((now - closeRequestedAt).toFloat() / closeAnimationMs)
        } else {
            (now - openedAt).toFloat() / OPEN_ANIMATION_MS
        }
        return progress.coerceIn(0f, 1f)
    }

    companion object {
        private val LOGGER = LogManager.getLogger("OneConfig/UI")

        private val shell: ShellController = ShellController.shared

        init {
            ConfigPreviewHost.content = ConfigPreviewContent.content
        }

        private var sharedScreen: OneConfigUIScreen? = null

        private var opened = false

        private fun shared(): OneConfigUIScreen {
            if (!opened) {
                opened = true
                ClassPreloader.recordFirstOpen()
                dropPrerasteredLater()
            }
            return sharedScreen ?: OneConfigUIScreen().also { sharedScreen = it }
        }

        @JvmStatic
        fun forRoute(route: Any?): OneConfigUIScreen = shared().also {
            it.initialRoute = route
            it.resumeNext = false
            it.minimalNext = false
            it.screenOptions = OneConfigScreenOptions.FULL
        }

        /** Opens as a search bar only, which expands into the full menu once a result navigates */
        @JvmStatic
        fun minimal(): OneConfigUIScreen = forRoute(ModsGraph).also { it.minimalNext = true }

        @JvmStatic
        fun open(): OneConfigUIScreen = forRoute(null)

        /** For returning from a HUD editor opened from the OneConfig menu */
        @JvmStatic
        fun resume(): OneConfigUIScreen =
            if (shell.layout.minimal) minimal() else forRoute(null).also {
                it.resumeNext = true
                it.screenOptions = shell.layout.options
            }

        private const val OPEN_ANIMATION_MS = 250L

        /** Serialized so two closes in quick succession cannot write the same files at once */
        private val SAVE_EXECUTOR = Executors.newSingleThreadExecutor { r ->
            Thread(r, "OneConfig-ConfigSave").apply { isDaemon = true }
        }

        private val savePending = AtomicBoolean(false)

        internal fun scheduleSave() {
            if (!savePending.compareAndSet(false, true)) return
            SAVE_EXECUTOR.execute {
                savePending.set(false)
                try {
                    ConfigManager.active().saveAll()
                } catch (t: Throwable) {
                    LOGGER.error("Failed to save configs on OneConfig UI close", t)
                }
            }
        }

        /** [restored] marks a route that puts the user back where they were rather than opening a fixed page */
        private data class OpeningRoute(val route: Any, val restored: Boolean = false)

        private fun resolveOpeningRoute(): OpeningRoute {
            val route = shell.navigation.lastRoute
            // "Reopen HUD editor" is off by default so the editor is never restored as a page
            if (route == null || !OneConfigConfig.remembersPageClosedAt(shell.session.lastClosedAt) ||
                (route === HudEditorRoute && !OneConfigConfig.restoreHudEditor)
            ) return OpeningRoute(ModsGraph)
            return OpeningRoute(route, restored = true)
        }

        private const val WARM_FRAMES = 8

        private const val CPU_FRAMES = 1

        private const val REOPEN_FRAME = 4

        private const val HUD_BUDGET_NANOS = 4_000_000L

        private const val PRERASTER_DROP_DELAY_S = 5L

        private var warmFrames = 0

        private var nextHud = 0

        @Volatile
        private var warmStopped = false

        private var warmNanos = 0L

        private var warmDeferred = false

        @JvmStatic
        fun warmBusy(): Boolean = !warmStopped && !warmDeferred

        @JvmStatic
        fun warmStep(allowed: Boolean): Boolean {
            warmDeferred = !warmStopped && !allowed
            if (warmDeferred) return false
            if (!warmStopped && MainMenuFpsSampler.isAnySampling()) return false
            if (!warmStopped) {
                if (Platform.screen().windowWidth() <= 0 || Platform.screen().windowHeight() <= 0) return false
                val start = System.nanoTime()
                val more = try {
                    prepareShared()
                } catch (t: Throwable) {
                    LOGGER.warn("Failed to warm the OneConfig UI after {} frames; it will start cold", warmFrames, t)
                    false
                }
                warmNanos += System.nanoTime() - start
                if (more) return false
                if (warmFrames >= WARM_FRAMES) LOGGER.info("Warmed the OneConfig UI ({} frames) in {}ms", warmFrames, warmNanos / 1_000_000L)
            }
            stopWarmUp()
            return true
        }

        private fun prepareShared(): Boolean {
            if (java.lang.Boolean.getBoolean("oneconfig.debug.noWarmCompose") || !ComposeSupport.isAvailable) return false
            if (nextHud >= 0 && Minecraft.getInstance().level == null) {
                prepareNextHuds()
                return true
            }
            val screen = sharedScreen ?: run {
                updateAccent()
                ConfigRegistry.loadFrom(ConfigManager.active(), ConfigSource.OC)
                OneConfigUIScreen().also { sharedScreen = it }
            }
            shell.session.resume()
            updateSessionLabels()
            // opening a built menu again replays its open animation, which has its own first-use cost
            if (warmFrames == REOPEN_FRAME) screen.openRevision++
            // the first frame only does the CPU side of drawing, so the GPU side lands in a later one
            val renderer = if (warmFrames <= CPU_FRAMES) WarmRenderer() else null
            HudManager.isConfigUiOpen = true
            try {
                if (Minecraft.getInstance().level == null) prepareHudsOffWorld()
                if (!screen.prepare(renderer)) return false
            } finally {
                HudManager.isConfigUiOpen = false
            }
            return ++warmFrames <= WARM_FRAMES
        }

        private fun updateSessionLabels() {
            try {
                shell.session.updatePlayerName(Platform.player().displayName())
            } catch (t: Throwable) {
                UiErrors.warn("Failed to read the player name for the OneConfig UI", t)
                shell.session.updatePlayerName("Player")
            }
            try {
                val loaderStr = Platform.loader().loaderString
                val parts = loaderStr.split("-", limit = 2)
                if (parts.size == 2) {
                    shell.session.updateVersionLabel("${parts[1].replaceFirstChar { it.uppercase() }} ${parts[0]}")
                } else {
                    shell.session.updateVersionLabel(loaderStr)
                }
            } catch (t: Throwable) {
                UiErrors.warn("Failed to build the version label for the OneConfig UI", t)
                shell.session.updateVersionLabel("OneConfig")
            }
        }

        private fun prepareNextHuds() {
            enterHudsOffWorld()
            HudManager.isConfigUiOpen = true
            try {
                nextHud = HudManager.preparePreviews(nextHud, HudManager.guiScreenWidth, HudManager.guiScreenHeight, HUD_BUDGET_NANOS)
            } finally {
                HudManager.isConfigUiOpen = false
            }
        }

        private fun enterHudsOffWorld() {
            HudManager.inWorld = false
            HudManager.guiScreenWidth = Platform.screen().guiWidth().toFloat()
            HudManager.guiScreenHeight = Platform.screen().guiHeight().toFloat()
        }

        /** Prepares this frame's HUD previews when there's no world, whose HUD pass would otherwise do it */
        private fun prepareHudsOffWorld() {
            enterHudsOffWorld()
            HudManager.prepare(HudManager.guiScreenWidth, HudManager.guiScreenHeight)
            McItemIcons.renderPending()
        }

        @JvmStatic
        fun stopWarmUp() {
            if (!warmStopped && warmFrames > 0) shell.session.stop()
            if (!warmStopped) HudManager.resetFailedPreviews()
            warmStopped = true
        }

        private fun dropPrerasteredLater() {
            Multithreading.schedule({
                LOGGER.info("Dropped {} unused prerasterized glyphs", PolyGlyphPage.dropPrerastered())
            }, PRERASTER_DROP_DELAY_S, TimeUnit.SECONDS)
        }

        @JvmStatic
        fun openLastSession() {
            if (resolveOpeningRoute().route === HudEditorRoute) HudManager.openEditor()
            else Platform.screen().display(open())
        }
    }

    @Volatile private var closeRequested = false

    @Volatile private var closeRequestedAt = 0L

    @Volatile private var closeAnimationMs = 0L

    @Volatile private var openedAt = 0L

    private fun beginClose() {
        if (closeRequested) return
        closeRequested = true
        closeRequestedAt = System.currentTimeMillis()
        closeAnimationMs = guiCloseAnimationMillis()
        UiSounds.play(UiSoundEvent.CLOSE)
        UiSounds.releaseAmbience()
    }

    private fun cancelClose(): Boolean {
        if (!closeRequested) return false

        // Resume the opening blur animation from current blur intensity
        val now = System.currentTimeMillis()
        val blurProgress = if (closeAnimationMs <= 0L) 0f
        else 1f - easeOutExpo((now - closeRequestedAt).toFloat() / closeAnimationMs)
        openedAt = now - (blurProgress.coerceIn(0f, 1f) * OPEN_ANIMATION_MS).toLong()

        closeRequested = false
        requestOpenCallback?.invoke()
        UiSounds.play(UiSoundEvent.OPEN)
        if (screenOptions.ambience) UiSounds.acquireAmbience()
        return true
    }

    /** The page this screen is showing which survives the scene being disposed and rebuilt */
    private var route: Any? by mutableStateOf(null)

    /** True when [route] is a page being put back rather than a page being opened */
    private var restoring by mutableStateOf(false)

    private var resumeNext = false

    private var minimalNext = false

    internal var screenOptions = OneConfigScreenOptions.FULL

    private var openRevision by mutableIntStateOf(0)

    @Volatile private var everOpened = false

    private fun markClosed() {
        shell.session.markClosed(System.currentTimeMillis())
    }

    override fun init() {
        stopWarmUp()
        OneConfig.dismissFirstLaunchToast()
        updateAccent()
        ConfigRegistry.loadFrom(ConfigManager.active(), ConfigSource.OC)
        initialTree?.let { ConfigRegistry.registerTree(it, ConfigSource.OC) }
        // what Hotwire's own screen changed, such as an update it queued for the next launch, tells the Hotwire pages nothing
        HotwireBridge.invalidate()

        val isResume = resumeNext
        resumeNext = false
        shell.layout.updateMinimal(minimalNext)
        minimalNext = false
        shell.layout.updateOptions(screenOptions)
        val (target, targetRestoring) = when {
            isResume -> (shell.navigation.lastRoute?.takeIf { it !== HudEditorRoute } ?: ModsGraph) to true

            initialRoute != null -> initialRoute to false

            initialTreeId != null -> ModConfigRoute(initialTreeId, initialCategory) to false

            else -> {
                val opening = resolveOpeningRoute()
                val resolved = opening.route.takeIf { it !== HudEditorRoute } ?: ModsGraph
                resolved to (opening.restored && resolved === opening.route)
            }
        }
        route = target
        restoring = targetRestoring
        openRevision++
        if (!shell.layout.minimal) shell.navigation.recordLastRoute(target)

        updateSessionLabels()
        val keepFocus = if (shell.search.fieldFocused) SearchFocus.Focus else SearchFocus.Unfocus
        shell.search.requestFocus(
            when {
                shell.layout.minimal -> SearchFocus.SelectAll
                isResume -> keepFocus
                OneConfigConfig.instantSearch -> SearchFocus.SelectAll
                targetRestoring -> keepFocus
                else -> SearchFocus.Unfocus
            }
        )

        HudManager.overrideShowInScreens = true
        HudManager.isConfigUiOpen = true
        HudManager.hideInMenu = OneConfigConfig.hideHudInMenu

        closeRequested = false
        closeRequestedAt = 0L
        closeAnimationMs = 0L

        everOpened = true
        openedAt = System.currentTimeMillis()
        UiSounds.play(UiSoundEvent.OPEN)
        if (screenOptions.ambience) UiSounds.acquireAmbience()
        shell.session.resume()
        super.init()
        requestOpenCallback?.invoke()
    }

    /**
     * A scene that failed mid-frame is thrown away and rebuilt while the menu stays open so the
     * rebuild is treated as coming back from another screen which stops the GUI hanging
     */
    override fun onSceneRebuilding() {
        shell.navigation.lastRoute?.takeIf { it !== HudEditorRoute }?.let { route = it }
        restoring = true
        if (shell.search.fieldFocused) shell.search.requestFocus(SearchFocus.Focus)
    }

    override fun removed() {
        HudManager.overrideShowInScreens = false
        HudManager.isConfigUiOpen = false
        shell.layout.updateShellBounds(null)
        shell.session.stop()
        UiSounds.releaseAmbience()
        // writing every registered tree hitches and Minecraft only re-grabs the cursor once this returns
        scheduleSave()
        super.removed()
    }

    override fun isPauseScreen(): Boolean = OneConfigConfig.pauseGame

    //? if > 1.8.9 {
    override fun onFilesDrop(paths: List<Path>) {
        (Platform.screen() as ScreenPlatformImpl).dispatchFileDrop(paths)
    }
    //?}

    private fun handleOneConfigKeybind(onRelease: Boolean = false): Boolean {
        if (closeRequested) return cancelClose()
        if (OneConfigConfig.keybindClosesGui) {
            if (!onRelease) OneConfigConfig.notifyKeybindClosedGui()
            beginClose()
            requestCloseCallback?.invoke()
        } else {
            HudManager.openEditor()
        }
        return true
    }

    override fun handleKeyPressed(key: Int, modifiers: Int): Boolean {
        if (key == InputConstants.KEY_ESCAPE) {
            if (Controllers.isDispatching && !closeRequested && shell.navigation.isReady && !shell.layout.minimal && shell.navigation.canGoBack()) {
                UiSounds.play(UiSoundEvent.CLICK)
                shell.navigation.back()
                return true
            }
            if (!closeRequested) {
                beginClose()
                requestCloseCallback?.invoke()
            }
            return true
        }
        if (!KeybindRecordingBus.isRecording && !isModifierTapBind && KeybindManager.isTriggeredByKey(OneConfigConfig.oneConfigKeybind, key)) {
            return handleOneConfigKeybind()
        }
        return false
    }

    override val modifierTapKeys: Set<Int>? get() = OneConfigComposeHooks.modifierTapKeys

    override fun handleModifierTapped() {
        handleOneConfigKeybind(onRelease = true)
    }

    /** Mouse side buttons navigate the page history like a browser */
    override fun handleMouseClicked(button: Int): Boolean {
        if (KeybindRecordingBus.isRecording) return false
        // Only side and extra mouse buttons can trigger the OneConfig keybind
        //~ if < 1.21.11 && > 1.8.9 'InputConstants.MOUSE_BUTTON_4' -> 'GLFW.GLFW_MOUSE_BUTTON_4'
        if (button >= InputConstants.MOUSE_BUTTON_4 &&
            KeybindManager.isTriggeredByMouse(OneConfigConfig.oneConfigKeybind, button)
        ) {
            return handleOneConfigKeybind()
        }
        if (!closeRequested && shell.navigation.isReady && !shell.layout.minimal) {
            when (button) {
                //~ if < 1.21.11 && > 1.8.9 'InputConstants.MOUSE_BUTTON_4' -> 'GLFW.GLFW_MOUSE_BUTTON_4'
                InputConstants.MOUSE_BUTTON_4 -> {
                    if (KeybindManager.hasTriggeredMouseBind(button)) return true
                    UiSounds.play(UiSoundEvent.CLICK)
                    shell.navigation.back()
                    return true
                }

                //~ if < 1.21.11 && > 1.8.9 'InputConstants.MOUSE_BUTTON_5' -> 'GLFW.GLFW_MOUSE_BUTTON_5'
                InputConstants.MOUSE_BUTTON_5 -> {
                    if (KeybindManager.hasTriggeredMouseBind(button)) return true
                    UiSounds.play(UiSoundEvent.CLICK)
                    shell.navigation.forward()
                    return true
                }
            }
        }
        return false
    }

    //? if >= 26.4 {
    override fun extractRenderState(ctx: GuiGraphicsExtractor) {
        val mouseX = ctx.mouseX()
        val mouseY = ctx.mouseY()
    //?} elif > 1.8.9 {
    /*//~ if >= 26.1 'render' -> 'extractRenderState'
    override fun extractRenderState(ctx: GuiGraphicsExtractor, mouseX: Int, mouseY: Int, tickDelta: Float) {
    *///?} else {
    /*override fun render(mouseX: Int, mouseY: Int, tickDelta: Float) {
    *///?}
        // tcdcommons-based screens like Better Statistics Screen render their parent by hand each frame
        // and that would queue a fullscreen blur which smears over the popup so bail unless we are current
        if (Platform.screen().current<Any?>() !== this) return
        HudManager.hideInMenu = OneConfigConfig.hideHudInMenu
        if (closeRequested && System.currentTimeMillis() - closeRequestedAt >= closeAnimationMs) {
            markClosed()
            //? if < 1.21.8 && > 1.8.9
            //renderBackground(ctx, mouseX, mouseY, tickDelta)
            Platform.screen().close()
            return
        }
        if (client.level == null) prepareHudsOffWorld()
        HudEditorViewport.update(Platform.screen().windowWidth(), Platform.screen().windowHeight())
        //? if >= 26.4 {
        super.extractRenderState(ctx)
        //?} elif > 1.8.9 {
        /*//~ if >= 26.1 'render' -> 'extractRenderState'
        super.extractRenderState(ctx, mouseX, mouseY, tickDelta)
        *///?} else
        //super.render(mouseX, mouseY, tickDelta)
        ConfigPreviewContent.mouseX = mouseX
        ConfigPreviewContent.mouseY = mouseY
        //? if <= 1.8.9
        //ConfigPreviewContent.screenPartialTick = tickDelta
    }

    private fun easeOutExpo(progress: Float): Float {
        return if (progress >= 1f) 1f else 1f - 2f.pow(-10f * progress)
    }

    /** Holds a reference to the close-animation trigger from Compose */
    private var requestCloseCallback: (() -> Unit)? = null
    private var requestOpenCallback: (() -> Unit)? = null

    @Composable
    override fun compose() {
        val initialRoute = route ?: ModsGraph

        val containerSize = LocalWindowInfo.current.containerSize
        OneConfigInterface(
            containerSize.width.toFloat(),
            containerSize.height.toFloat(),
            initialRoute = initialRoute,
            restoring = restoring,
            openRevision = openRevision,
            onCloseRequest = { beginClose() },
            onCloseReady = { closeRequest ->
                requestCloseCallback = closeRequest
            },
            onOpenReady = { openRequest ->
                requestOpenCallback = openRequest
            },
        ) { }
    }
}

private class WarmRenderer : PolyTessellator() {
    override val cpuOnly: Boolean get() = true

    override fun submit(texture: Any, premultiplied: Boolean, nearest: Boolean, verts: FloatArray, colors: IntArray, bounds: FloatArray) {}

    override fun bitmapTexture(bitmap: PolyBitmap): Any = bitmap

    override fun live(draw: (PolyRenderer) -> Unit) = draw(this)
}
