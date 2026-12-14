package org.polyfrost.oneconfig.internal.ui.compose.impls

import androidx.compose.animation.core.EaseIn
import androidx.compose.animation.core.EaseOutCubic
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import com.mojang.blaze3d.platform.InputConstants
import org.apache.logging.log4j.LogManager
import org.polyfrost.oneconfig.api.hud.v1.HudManager
import org.polyfrost.oneconfig.api.platform.v1.Platform
import org.polyfrost.oneconfig.api.ui.v1.keybind.KeybindManager
import org.polyfrost.oneconfig.api.ui.v1.platform.OneConfigComposeOptions
import org.polyfrost.oneconfig.internal.OneConfig
import org.polyfrost.oneconfig.internal.OneConfigConfig
import org.polyfrost.oneconfig.internal.ThemeConfig
import org.polyfrost.design.ui.internal.components.BackdropUsers
import org.polyfrost.design.ui.internal.components.RetainedVisibility
import org.polyfrost.compose.minecraft.mc.McItemIcons
import org.polyfrost.compose.minecraft.screen.ComposeScreen
import org.polyfrost.oneconfig.internal.ui.compose.OneConfigComposeHooks
//? if >= 1.21.8
import org.polyfrost.compose.minecraft.render.blaze.BlazeHud
//? if < 1.21.8 {
/*import org.polyfrost.compose.minecraft.render.gl.GuiDraw
import org.polyfrost.compose.render.RenderContext
*///?}
import org.polyfrost.oneconfig.internal.ui.guiCloseAnimationMillis
import org.polyfrost.oneconfig.internal.ui.hud.screens.HudDesignStudio
import org.polyfrost.oneconfig.internal.ui.hud.screens.HudEditorViewport
import org.polyfrost.oneconfig.internal.ui.keybind.KeybindRecordingBus
import org.polyfrost.oneconfig.internal.ui.shell.HudEditorRoute
import org.polyfrost.oneconfig.internal.ui.shell.LocalShell
import org.polyfrost.oneconfig.internal.ui.shell.ShellController
import org.polyfrost.oneconfig.internal.ui.sound.UiSoundEvent
import org.polyfrost.oneconfig.internal.ui.sound.UiSounds
import org.polyfrost.design.ui.internal.themes.Theme
import org.polyfrost.design.ui.internal.themes.updateAccent

//? if > 1.8.9 {
import java.nio.file.Path
import net.minecraft.client.gui.GuiGraphicsExtractor
import org.polyfrost.oneconfig.api.platform.v1.internal.ScreenPlatformImpl
//?}

//? if < 1.21.11 && > 1.8.9 {
/*import org.lwjgl.glfw.GLFW
*///?}

private val LOGGER = LogManager.getLogger("OneConfig/HudEditor")

class HudEditorUIScreen private constructor() : ComposeScreen(options = OneConfigComposeOptions) {
    companion object {
        private var instance: HudEditorUIScreen? = null

        @JvmStatic
        fun open(fromOneConfig: Boolean): HudEditorUIScreen {
            val screen = instance ?: HudEditorUIScreen().also { instance = it }
            screen.enteredFromOneConfig = fromOneConfig
            return screen
        }

        /**
         * Makes the editor build its scene anew at its next open, as the one it keeps is of the HUD kinds it was
         * built with, as is what it can undo
         */
        @JvmStatic
        fun forgetScene() {
            instance?.disposeRetainedScene()
        }
    }

    @Volatile private var everOpened = false

    override val retainsScene: Boolean get() = true

    override fun wantsBackdrop(): Boolean =
        ThemeConfig.enableBackgroundBlur && !ThemeConfig.reduceTransparency && BackdropUsers.count > 0

    /** Prepares this frame's HUDs when there's no world, whose HUD pass would otherwise do it */
    private fun prepareHudsOffWorld(): Boolean {
        val sw = Platform.screen().guiWidth().toFloat()
        val sh = Platform.screen().guiHeight().toFloat()
        HudManager.inWorld = false
        HudManager.guiScreenWidth = sw
        HudManager.guiScreenHeight = sh
        return HudManager.beginFrame(sw, sh, McItemIcons::renderPending, true, true)
    }

    // in a world the game's HUD pass draws the HUDs before the blur, so off it they're drawn the same way here
    //? if >= 1.21.8 {
    override fun extractBeneathBlur(ctx: GuiGraphicsExtractor): Boolean {
        if (client.level != null) return false
        if (prepareHudsOffWorld()) BlazeHud.markDirty()
        if (HudEditorViewport.vanillaGhostsEnabled) VanillaHudPreview.extract(ctx, Platform.screen().guiWidth(), Platform.screen().guiHeight())
        OneConfig.renderDefaultHud(ctx, HudManager.LAYER_ALL)
        return true
    }
    //?} else {
    /*private val drawHuds: (RenderContext) -> Unit = { ctx ->
        HudManager.render(ctx, HudManager.guiScreenWidth, HudManager.guiScreenHeight)
    }

    override val beneathBlur: ((RenderContext) -> Unit)?
        get() = if (client.level != null) null else drawHuds

    override val beneathBlurGui: GuiDraw?
        get() = if (client.level != null || !HudEditorViewport.vanillaGhostsEnabled) null else drawVanillaPreview
    *///?}

    //? if > 1.8.9 && < 1.21.8 {
    /*private val drawVanillaPreview: GuiDraw = { ctx ->
        VanillaHudPreview.extract(ctx, Platform.screen().guiWidth(), Platform.screen().guiHeight())
    }
    *///?} elif = 1.8.9 {
    /*private val drawVanillaPreview: GuiDraw = {
        VanillaHudPreview.extract(Platform.screen().guiWidth(), Platform.screen().guiHeight())
    }
    *///?}

    @Volatile private var closeRequested = false
    @Volatile private var closeRequestedAt = 0L
    @Volatile private var closeAnimationMs = 0L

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
        closeRequested = false
        requestOpenCallback?.invoke()
        UiSounds.play(UiSoundEvent.OPEN)
        UiSounds.acquireAmbience()
        return true
    }

    @Volatile private var returningToOneConfig = false

    private var enteredFromOneConfig by mutableStateOf(false)

    private fun returnToOneConfig() {
        returningToOneConfig = true
        Platform.screen().display(if (enteredFromOneConfig) OneConfigUIScreen.resume() else OneConfigUIScreen.open())
    }

    private var requestCloseCallback: (() -> Unit)? = null
    private var requestOpenCallback: (() -> Unit)? = null

    override fun init() {
        everOpened = true
        updateAccent()
        HudManager.onEditorScreenAdded()
        HudManager.editorOpenRevision.intValue++
        closeRequested = false
        closeRequestedAt = 0L
        closeAnimationMs = 0L
        returningToOneConfig = false
        UiSounds.acquireAmbience()
        ShellController.shared.session.resume()
        super.init()
        requestOpenCallback?.invoke()
    }

    override fun removed() {
        if (!returningToOneConfig) {
            // off by default so closing the editor leaves the last config page as the route to come back to
            if (OneConfigConfig.restoreHudEditor) ShellController.shared.navigation.recordLastRoute(HudEditorRoute)
            ShellController.shared.session.markClosed(System.currentTimeMillis())
        }
        UiSounds.releaseAmbience()
        ShellController.shared.session.stop()
        HudManager.onEditorScreenRemoved()
        OneConfigUIScreen.scheduleSave()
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
            returnToOneConfig()
        }
        return true
    }

    override fun handleKeyPressed(key: Int, modifiers: Int): Boolean {
        if (key == InputConstants.KEY_ESCAPE) {
            if (!closeRequested) {
                beginClose()
                requestCloseCallback?.invoke()
            }
            return true
        }
        val toggleKey = OneConfigConfig.oneConfigKeybind.keyCodes?.firstOrNull()
        if (toggleKey != null && key == toggleKey && !KeybindRecordingBus.isRecording && !isModifierTapBind) {
            return handleOneConfigKeybind()
        }
        return false
    }

    override val modifierTapKeys: Set<Int>? get() = OneConfigComposeHooks.modifierTapKeys

    override fun handleModifierTapped() {
        handleOneConfigKeybind(onRelease = true)
    }

    override fun handleMouseClicked(button: Int): Boolean {
        if (KeybindRecordingBus.isRecording) return false
        // Only side and extra mouse buttons can trigger the OneConfig keybind
        //~ if < 1.21.11 && > 1.8.9 'InputConstants.MOUSE_BUTTON_4' -> 'GLFW.GLFW_MOUSE_BUTTON_4'
        if (button >= InputConstants.MOUSE_BUTTON_4 &&
            KeybindManager.isTriggeredByMouse(OneConfigConfig.oneConfigKeybind, button)
        ) {
            return handleOneConfigKeybind()
        }
        return false
    }

    //? if >= 26.4 {
    override fun extractRenderState(ctx: GuiGraphicsExtractor) {
    //?} elif > 1.8.9 {
    /*//~ if >= 26.1 'render' -> 'extractRenderState'
    override fun extractRenderState(ctx: GuiGraphicsExtractor, mouseX: Int, mouseY: Int, tickDelta: Float) {
    *///?} else {
    /*override fun render(mouseX: Int, mouseY: Int, tickDelta: Float) {
    *///?}
        // a screen drawn over this one may render it as its parent so skip that pass or it closes the screen above us
        if (Platform.screen().current<Any?>() !== this) return
        if (closeRequested && System.currentTimeMillis() - closeRequestedAt >= closeAnimationMs) {
            //? if < 1.21.8 && > 1.8.9
            //renderBackground(ctx, mouseX, mouseY, tickDelta)
            Platform.screen().close()
            return
        }
        // newer versions prepare them in extractBeneathBlur, as the background is drawn first
        //? if < 1.21.8
        //if (client.level == null) prepareHudsOffWorld()
        HudEditorViewport.update(Platform.screen().windowWidth(), Platform.screen().windowHeight())
        //? if >= 26.4 {
        super.extractRenderState(ctx)
        //?} elif > 1.8.9 {
        /*//~ if >= 26.1 'render' -> 'extractRenderState'
        super.extractRenderState(ctx, mouseX, mouseY, tickDelta)
        *///?} else
        //super.render(mouseX, mouseY, tickDelta)
    }

    @Composable
    override fun compose() {
        DisposableEffect(Unit) {
            // a failed scene is disposed and rebuilt while the screen stays open, which is not a close
            onDispose {
                if (Platform.screen().current<Any?>() !== this@HudEditorUIScreen) {
                    HudManager.onEditorScreenRemoved()
                }
            }
        }

        var visible by remember { mutableStateOf(false) }
        LaunchedEffect(Unit) { visible = true }

        val requestClose: () -> Unit = { visible = false }
        val requestOpen: () -> Unit = { visible = true }
        SideEffect {
            requestCloseCallback = requestClose
            requestOpenCallback = requestOpen
        }

        val exitMs = guiCloseAnimationMillis().toInt().coerceAtLeast(1)
        RetainedVisibility(
            visible = visible,
            enter = tween(200, easing = EaseOutCubic),
            exit = tween(exitMs, easing = EaseIn),
            modifier = Modifier.fillMaxSize(),
            hiddenScale = 1f,
            openKey = HudManager.editorOpenRevision.intValue,
        ) { _ ->
            CompositionLocalProvider(
                LocalLifecycleOwner provides ShellController.shared.session,
                LocalViewModelStoreOwner provides ShellController.shared.session,
                LocalShell provides ShellController.shared,
            ) {
                Theme(pixelGrid = true) {
                    HudDesignStudio(visible, showLauncher = !enteredFromOneConfig)
                }
            }
        }
    }
}
