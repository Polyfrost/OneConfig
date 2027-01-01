/*
 * This file is part of OneConfig.
 * OneConfig - Next Generation Config Library for Minecraft: Java Edition
 * Copyright (C) 2021~2026 Polyfrost.
 *   <https://polyfrost.org> <https://github.com/Polyfrost/>
 *
 * DO NOT ALTER OR REMOVE COPYRIGHT NOTICES OR THIS FILE HEADER.
 *
 *   OneConfig is licensed under the terms of version 3 of the GNU Lesser
 * General Public License as published by the Free Software Foundation, AND
 * under the Additional Terms Applicable to OneConfig, as published by Polyfrost,
 * either version 1.0 of the Additional Terms, or (at your option) any later
 * version.
 *
 *   This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the GNU
 * Lesser General Public License for more details.
 *
 *   You should have received a copy of the GNU Lesser General Public
 * License.  If not, see <https://www.gnu.org/licenses/>. You should
 * have also received a copy of the Additional Terms Applicable
 * to OneConfig, as published by Polyfrost. If not, see
 * <https://polyfrost.org/legal/oneconfig/additional-terms>
 */

package org.polyfrost.oneconfig.internal

import java.lang.invoke.MethodHandle
import java.lang.invoke.MethodHandles
import java.lang.invoke.MethodType
import java.lang.reflect.Field
import java.lang.reflect.Modifier
import java.util.function.BooleanSupplier
import com.mojang.brigadier.Command
import net.fabricmc.api.ClientModInitializer
import net.fabricmc.loader.api.FabricLoader
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource
import net.minecraft.ChatFormatting
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.screens.ChatScreen
import net.minecraft.client.gui.screens.TitleScreen
import net.minecraft.network.chat.Component
import net.minecraft.world.scores.Scoreboard
import org.apache.logging.log4j.LogManager
import org.apache.logging.log4j.Logger
import org.polyfrost.compose.host.controller.ControllerButton
import org.polyfrost.compose.host.controller.Controllers
import org.polyfrost.oneconfig.api.commands.v1.CommandManager
import org.polyfrost.oneconfig.api.config.v1.CompatSnapshots
import org.polyfrost.oneconfig.api.config.v1.ConfigManager
import org.polyfrost.oneconfig.api.event.v1.EventManager
import org.polyfrost.oneconfig.api.event.v1.events.InitializationEvent
import org.polyfrost.oneconfig.api.event.v1.events.ResourceFinishedLoading
import org.polyfrost.oneconfig.api.event.v1.events.ScreenOpenEvent
import org.polyfrost.oneconfig.api.event.v1.events.ShutdownEvent
//? if = 1.8.9
//import org.polyfrost.oneconfig.api.event.v1.events.TickEvent
import org.polyfrost.oneconfig.api.event.v1.events.WorldEvent
import org.polyfrost.oneconfig.api.hud.v1.HudClickInput
import org.polyfrost.oneconfig.api.hud.v1.HudManager
import org.polyfrost.oneconfig.api.hud.v1.HudViewport
import org.polyfrost.oneconfig.api.hud.v1.events.HudEditorToggleEvent
import org.polyfrost.oneconfig.api.hypixel.v1.HypixelUtils
import org.polyfrost.oneconfig.api.notifications.v1.Notification
import org.polyfrost.oneconfig.api.notifications.v1.Notifications
import org.polyfrost.oneconfig.api.platform.v1.ModInfo
import org.polyfrost.oneconfig.api.platform.v1.Platform
import org.polyfrost.oneconfig.api.platform.v1.ScreenPlatform
import org.polyfrost.oneconfig.api.ui.v1.ExperimentalOneConfigUiApi
import org.polyfrost.oneconfig.internal.compat.CompatLoader
import org.polyfrost.oneconfig.internal.compat.ConfigEntrypoints
import org.polyfrost.oneconfig.internal.compat.HotwireLifecycle
import org.polyfrost.oneconfig.internal.compat.KaleidoCompat
import org.polyfrost.oneconfig.internal.compat.toggle.ModGates
import org.polyfrost.oneconfig.internal.l10n.CommunityTranslations
import org.polyfrost.oneconfig.internal.ui.api.ConfigRegistry
import org.polyfrost.oneconfig.internal.ui.api.ConfigSource
import org.polyfrost.oneconfig.internal.ui.api.ThirdPartyModCategories
import org.polyfrost.oneconfig.internal.ui.compose.McFontService
import org.polyfrost.oneconfig.internal.ui.compose.OneConfigComposeHooks
//? if >= 1.21.8
import org.polyfrost.compose.minecraft.render.blaze.BlazeHud
//? if >= 1.21.8
import org.polyfrost.compose.minecraft.render.blaze.BlazeHudLayer
import org.polyfrost.compose.minecraft.render.gl.GlHost
import org.polyfrost.compose.minecraft.mc.McItemIcons
import org.polyfrost.compose.minecraft.mc.McPlayerFaces
import org.polyfrost.oneconfig.internal.ui.compose.impls.HudEditorUIScreen
import org.polyfrost.oneconfig.internal.ui.compose.impls.OneConfigUIScreen
import org.polyfrost.oneconfig.internal.ui.hud.BuiltinHudRegistrar
import org.polyfrost.oneconfig.internal.ui.hud.LegacyHudRenderer
import org.polyfrost.oneconfig.internal.ui.hud.VanillaHudFootprint
import org.polyfrost.oneconfig.internal.ui.keybind.KeybindConflicts
import org.polyfrost.oneconfig.internal.ui.keybind.KeybindProviderRegistry
import org.polyfrost.oneconfig.internal.ui.keybind.MinecraftKeybindProfiles
import org.polyfrost.oneconfig.internal.ui.keybind.ProfileKeybinds
import org.polyfrost.oneconfig.internal.ui.keybind.MinecraftKeybindProvider
import org.polyfrost.oneconfig.internal.ui.navigation.BuiltinPages
import org.polyfrost.oneconfig.internal.ui.navigation.graph.CreditsGraph
import org.polyfrost.oneconfig.internal.ui.navigation.graph.KeybindsGraph
import org.polyfrost.oneconfig.internal.ui.search.SearchCorpus
import org.polyfrost.oneconfig.internal.ui.sound.ExternalSounds
import org.polyfrost.oneconfig.internal.ui.themes.ThemeRegistry
import org.polyfrost.oneconfig.test.TestMod_Test

//? if > 1.8.9 {
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.world.scores.DisplaySlot
import org.polyfrost.oneconfig.internal.compat.ArmorHudCompat
import org.polyfrost.oneconfig.internal.compat.PauseMenuButton
//?}

//? if fabric {
import org.polyfrost.oneconfig.internal.compat.ModMenuShimLoader
//?}

open class OneConfig : ClientModInitializer {

    override fun onInitializeClient() {
        init()
    }

    private fun init() {
        if (initialized) {
            LOGGER.error("Attempted to initialize oneconfig twice! this will be ignored")
            return
        }

        // to enable RenderDoc set these JVM arguments
        // -Drenderdoc.enabled=true
        // (Windows) -Drenderdoc.path="C:\Program Files\RenderDoc\renderdoc.dll" (or wherever you installed RenderDoc)
        // (Linux) ensure librenderdoc.so is available in your LD_PRELOAD (TODO)
        //RenderDoc.init()

        if (java.lang.Boolean.getBoolean("oneconfig.test")) {
            try {
                TestMod_Test.initialize()
            } catch (e: Throwable) {
                LOGGER.error("Failed to initialize the OneConfig test mod", e)
            }
        }

        val t1 = System.nanoTime()
        val v = Platform.compatibility().mods.firstOrNull { it.id == "oneconfig" }?.version ?: "LOCAL"
        LOGGER.info("Loading OneConfig v{}", v)
        McFontService.init()
        OneConfigComposeHooks.install()
        BuiltinPages.register()
        // force class-load so the hello/disconnect handlers are armed before joining any server
        HypixelUtils.isHypixel()
        ExternalSounds.preparePack()

        KeybindProviderRegistry.register(MinecraftKeybindProvider)
        registerKeybinds()
        OneConfigConfig()
        OneConfigConfig.firstLaunchMessageAvailable = SHOWS_FIRST_LAUNCH_MESSAGE
        ThemeConfig()
        registerCommands()
        registerEventHandlers()
        MainMenuFpsSampler.init()
        ClassPreloader.init()
        //? if fabric
        ModMenuShimLoader.enable()
        KaleidoCompat.enable()
        //? if > 1.8.9
        PauseMenuButton.register()

        initialized = true
        LOGGER.info("OneConfig initialization took {}ms", (System.nanoTime() - t1) / 1_000_000.0)
    }

    companion object {
        @JvmField val INSTANCE: OneConfig = OneConfig()
        private val LOGGER = LogManager.getLogger("OneConfig")
        private const val CONTROLLER_CATEGORY = "oneconfig.controller.category"
        private var initialized = false
        private val HUD_CACHE_LOADED = FabricLoader.getInstance().isModLoaded("gnetum")

        //? if >= 1.21.10 {
        private val HUD_CACHE_RENDERING: Field? = if (HUD_CACHE_LOADED) findHudCacheField("rendering", Boolean::class.javaPrimitiveType) else null

        //?} else {
        /*private val HUD_CACHE_RENDERING: Field? = null
        private val HUD_CACHE_INJECTING: Field? = if (HUD_CACHE_LOADED) findHudCacheField("renderingGuiInjection", Boolean::class.javaPrimitiveType) else null
        *///?}
        private val HUD_CACHE_PASS: Field? = if (HUD_CACHE_LOADED) findHudCacheField("pass", Int::class.javaPrimitiveType) else null
        private val HUD_CACHE_DEFERS: MethodHandle? = if (HUD_CACHE_RENDERING != null) findHudCacheDefers() else null
        private var hudSubmitted = false
        private var hudSubmittedDeferred = false
        private var hudLayersSplit = false

        //? if >= 1.21.8 {
        private var underChatHud: BlazeHudLayer? = null
        //?} else
        //private var underChatHud: GlHost.HudLayer? = null

        @JvmStatic
        fun isInitialized(): Boolean = initialized

        private fun registerCommands() {
            val executor = Command<FabricClientCommandSource> { _ ->
                OneConfigUIScreen.openLastSession()
                Command.SINGLE_SUCCESS
            }

            val node = CommandManager.literal("oneconfig")
                .executes(executor)
                .then(CommandManager.literal("hud")
                    .executes { _ ->
                        HudManager.openEditor()
                        Command.SINGLE_SUCCESS
                    }
                )
                .then(CommandManager.literal("credits")
                    .executes { _ ->
                        Platform.screen().display(OneConfigUIScreen.forRoute(CreditsGraph))
                        Command.SINGLE_SUCCESS
                    }
                )
                .then(CommandManager.literal("keybinds")
                    .executes { _ ->
                        Platform.screen().display(OneConfigUIScreen.forRoute(KeybindsGraph))
                        Command.SINGLE_SUCCESS
                    }
                )
                .build()
            CommandManager.register(node)
            CommandManager.register(CommandManager.literal("ocfg").executes(executor).redirect(node))
        }

        private fun registerKeybinds() {
            // the action lives here rather than on the keybind because it references platform classes and
            // is lost when the keybind is deserialized
            OneConfigConfig.setOpenAction { pressed -> openFromKeybind(pressed, OneConfig::openFromMainKeybind) }
            OneConfigConfig.setMinimalOpenAction { pressed -> openFromKeybind(pressed) { Platform.screen().display(OneConfigUIScreen.minimal()) } }
            Controllers.register("oneconfig:open_menu", "oneconfig.controller.open_menu", ControllerButton.NONE, CONTROLLER_CATEGORY, true)
                .onPress { openFromKeybind(true, OneConfigUIScreen::openLastSession) }
            Controllers.register("oneconfig:open_hud_editor", "oneconfig.controller.open_hud_editor", ControllerButton.NONE, CONTROLLER_CATEGORY, true)
                .onPress { openFromKeybind(true, HudManager::openEditor) }
        }

        private fun openFromMainKeybind() {
            if (OneConfigConfig.hudFirst) {
                HudManager.openEditor()
            } else {
                OneConfigUIScreen.openLastSession()
            }
        }

        private fun openFromKeybind(pressed: Boolean, open: Runnable): Boolean {
            if (!pressed) {
                return true
            }
            // the screen may have closed itself on this very press (see notifyKeybindClosedGui) so
            // reopening here would make the keybind look like it does nothing
            if (OneConfigConfig.consumeKeybindClose()) {
                return true
            }
            val screen: Any? = Platform.screen().current<Any>()
            val onTitleScreen = screen is TitleScreen && !MainMenuFpsSampler.hasOverlay()
            if (!onTitleScreen && (screen != null || Minecraft.getInstance().level == null)) {
                return true
            }
            try {
                open.run()
            } catch (t: Throwable) {
                //~ if >= 26.2 'gui.chat' -> 'gui.hud.chat'
                Minecraft.getInstance().gui.hud.chat
                    //~ if >= 26.1 'addMessage' -> 'addClientSystemMessage'
                    .addClientSystemMessage(Component.literal("Failed to open OneConfig UI: " + t.message + ". Please report this!")
                        .withStyle(ChatFormatting.RED))
                throw t
            }
            return true
        }

        private fun isHudEditor(screen: Any?): Boolean = screen is HudEditorUIScreen

        /**
         * Mirrors vanilla's tab list visibility check which is more than the keybind being held
         *
         * In a single player world with no other listed players and no LIST scoreboard objective the
         * tab list stays hidden even while the key is down
         */
        private fun isTabListVisible(): Boolean {
            val override = HudManager.tabListVisibility
            if (override != null) return override.asBoolean
            val minecraft = Minecraft.getInstance()
            if (!minecraft.options.keyPlayerList.isDown) return false
            val level = minecraft.level ?: return false
            if (minecraft.player == null) return false
            if (!minecraft.isLocalServer) return true

            //~ if = 1.8.9 'player?.connection?.listedOnlinePlayers' -> 'connection?.onlinePlayers'
            val listed = minecraft.player?.connection?.listedOnlinePlayers
            if (listed != null && listed.size > 1) return true
            //~ if = 1.8.9 'DisplaySlot.LIST' -> '0'
            return level.scoreboard.getDisplayObjective(DisplaySlot.LIST) != null
        }

        @JvmStatic
        fun isDebugScreenVisible(): Boolean {
            val minecraft = Minecraft.getInstance()
            //? if >= 1.21.9 {
            if (!minecraft.debugEntries.isOverlayVisible) return false
            //?}
            return minecraft.debugOverlay.showDebugScreen()
        }

        @JvmStatic
        fun render(
            //? if > 1.8.9
            graphics: GuiGraphicsExtractor,
        ) {
            prepareHud()
            //~ if = 1.8.9 '(graphics)' -> '()'
            submitHud(graphics)
        }

        /**
         * Runs the offscreen passes before vanilla extracts the HUD to maintain compatibility with Gnetum
         */
        @JvmStatic
        @OptIn(ExperimentalOneConfigUiApi::class) // clicks on HUDs are still experimental
        fun prepareHud() {
            HudClickInput.markDrawn()
            hudSubmitted = false
            if (GlHost.unavailableReason() != null) return

            val screen = Platform.screen()
            val viewport = HudManager.viewport
            val sw = if (viewport != null) viewport.guiWidth else screen.guiWidth().toFloat()
            val sh = if (viewport != null) viewport.guiHeight else screen.guiHeight().toFloat()
            // guiWidth()/guiHeight() are already GUI-scaled so do not divide by guiScale again
            HudManager.guiScreenWidth = sw
            HudManager.guiScreenHeight = sh

            //? if >= 26.2 {
            HudManager.isGuiHidden = Minecraft.getInstance().gui.hud.isHidden
            //? } else {
            /*HudManager.isGuiHidden = Minecraft.getInstance().options.hideGui
            *///? }
            HudManager.isDebugScreenVisible = isDebugScreenVisible()
            HudManager.isTabListVisible = isTabListVisible()
            val current: Any? = screen.current<Any>()
            HudManager.isGuiScreenOpen = current != null
            HudManager.isChatScreenOpen = current is ChatScreen
            HudManager.inWorld = true
            HudManager.targetPixelWidth = screen.viewportWidth()
            HudManager.targetPixelHeight = screen.viewportHeight()

            if (HudManager.isConfigUiOpen) {
                HudManager.prepare(sw, sh)
                McItemIcons.renderPending()
                HudManager.invalidate()
                return
            }
            //? if >= 1.21.8 {
            var dirty = HudManager.beginFrame(sw, sh, { McItemIcons.renderPending() }, true, true)
            //?} else {
            /*//~ if = 1.8.9 'GlHost.vanillaPipeline' -> 'true'
            var dirty = HudManager.beginFrame(sw, sh, { McItemIcons.renderPending() }, false, GlHost.vanillaPipeline)
            *///?}
            val split = HudManager.hasUnderChatHuds && !(HUD_CACHE_LOADED && HUD_CACHE_DEFERS == null)
            if (split != hudLayersSplit) {
                hudLayersSplit = split
                HudManager.chatLayersSplit = split
                dirty = true
                // it holds on to the images it last drew
                //? if >= 1.21.8
                if (!split) underChatHud = null
            }
            if (!dirty) return
            //? if >= 1.21.8 {
            BlazeHud.markDirty()
            underChatHud?.markDirty()
            //?} else {
            /*if (split) {
                underChatHud().draw { ctx, volatileCtx -> HudManager.render(ctx, sw, sh, volatileCtx, HudManager.LAYER_UNDER_CHAT) }
            }
            val layer = if (split) HudManager.LAYER_OVER_CHAT else HudManager.LAYER_ALL
            GlHost.drawHudGl { ctx, volatileCtx -> HudManager.render(ctx, sw, sh, volatileCtx, layer) }
            *///?}
        }

        //? if >= 1.21.8 {
        private var defaultHudLayer = HudManager.LAYER_ALL

        @JvmStatic
        fun renderDefaultHud(graphics: GuiGraphicsExtractor, layer: Int) {
            if (layer != defaultHudLayer) {
                defaultHudLayer = layer
                BlazeHud.markDirty()
            }
            BlazeHud.render(graphics, if (layer == HudManager.LAYER_OVER_CHAT) OneConfigComposeHooks.drawHudsOverChat else OneConfigComposeHooks.drawHuds)
        }

        private fun underChatHud(): BlazeHudLayer = underChatHud ?: BlazeHudLayer().also { underChatHud = it }
        //?} else {
        /*private fun underChatHud(): GlHost.HudLayer = underChatHud ?: GlHost.newHudLayer().also { underChatHud = it }
        *///?}

        @JvmStatic
        fun submitHudBelowChat(
            //? if > 1.8.9
            graphics: GuiGraphicsExtractor,
        ) {
            if (!hudLayersSplit || HudManager.isEditorOpen) return
            val deferred = isHudCacheRendering()
            if (deferred && !isHudCacheDeferring()) return
            if (hudSubmitted && (deferred || !hudSubmittedDeferred)) return
            hudSubmitted = true
            hudSubmittedDeferred = deferred
            //? if > 1.8.9 {
            submitHudLayer(graphics, HudManager.LAYER_UNDER_CHAT)
            //?} else
            //submitHudLayer(HudManager.LAYER_UNDER_CHAT)
        }

        private fun findHudCacheField(name: String, type: Class<*>?): Field? {
            try {
                val field = Class.forName("me.decce.gnetum.Gnetum").getField(name)
                if (field.type === type && Modifier.isStatic(field.modifiers)) return field
            } catch (e: ReflectiveOperationException) {
                LOGGER.warn("Gnetum is loaded but its {} state is unavailable, HUDs may draw above chat or lose their outlines in the editor", name, e)
            } catch (e: LinkageError) {
                LOGGER.warn("Gnetum is loaded but its {} state is unavailable, HUDs may draw above chat or lose their outlines in the editor", name, e)
            }
            return null
        }

        private fun findHudCacheDefers(): MethodHandle? {
            try {
                return MethodHandles.publicLookup().findStatic(Class.forName("me.decce.gnetum.Gnetum"),
                    "isCurrentElementUncached", MethodType.methodType(Boolean::class.javaPrimitiveType))
            } catch (e: ReflectiveOperationException) {
                LOGGER.warn("Gnetum is loaded but its element state is unavailable, HUDs stay above chat", e)
                return null
            } catch (e: LinkageError) {
                LOGGER.warn("Gnetum is loaded but its element state is unavailable, HUDs stay above chat", e)
                return null
            }
        }

        private fun isHudCacheDeferring(): Boolean {
            try {
                // Kotlin compiles this as a call that returns an object, which invokeExact would reject
                return HUD_CACHE_DEFERS?.invoke() == true
            } catch (_: Throwable) {
                return false
            }
        }

        private fun isHudCacheRendering(): Boolean = readHudCacheFlag(HUD_CACHE_RENDERING)

        private fun readHudCacheFlag(field: Field?): Boolean {
            try {
                return field != null && field.getBoolean(null)
            } catch (_: IllegalAccessException) {
                return false
            }
        }

        private fun hudCachePass(): Int {
            try {
                return HUD_CACHE_PASS?.getInt(null) ?: VanillaHudFootprint.FULL_CAPTURE
            } catch (_: IllegalAccessException) {
                return VanillaHudFootprint.FULL_CAPTURE
            }
        }

        //? if < 1.21.10 {
        /*@JvmStatic
        fun beginHudCacheCapture() {
            if (HUD_CACHE_PASS == null || HUD_CACHE_INJECTING == null || !HudManager.isEditorOpen) return
            VanillaHudFootprint.begin(false, hudCachePass())
        }
        *///?}

        @JvmStatic
        fun beginVanillaHudCapture() {
            if (!HudManager.isEditorOpen) return
            //? if >= 1.21.10 {
            VanillaHudFootprint.begin(false, if (isHudCacheRendering()) hudCachePass() else VanillaHudFootprint.FULL_CAPTURE)
            //?} else {
            /*if (readHudCacheFlag(HUD_CACHE_INJECTING)) return
            VanillaHudFootprint.begin()
            *///?}
        }

        @JvmStatic
        fun endVanillaHudCapture() {
            if (!VanillaHudFootprint.isCapturing()) return
            //? if < 1.21.10
            //if (readHudCacheFlag(HUD_CACHE_INJECTING)) return
            VanillaHudFootprint.end(HudManager.guiScreenWidth, HudManager.guiScreenHeight)
        }

        @JvmStatic
        fun submitHudAfterVanilla(
            //? if > 1.8.9
            graphics: GuiGraphicsExtractor,
        ) {
            if (hudSubmitted) {
                hudSubmitted = false
                //? if > 1.8.9 {
                if (hudLayersSplit) submitHudLayer(graphics, HudManager.LAYER_OVER_CHAT)
                //?} else
                //if (hudLayersSplit) submitHudLayer(HudManager.LAYER_OVER_CHAT)
                return
            }
            //~ if = 1.8.9 '(graphics)' -> '()'
            submitHud(graphics)
        }

        /**
         * Submits the legacy HUDs (unless the OneConfig menu draws them) and the GlHost HUD blit into the vanilla HUD
         */
        @JvmStatic
        fun submitHud(
            //? if > 1.8.9
            graphics: GuiGraphicsExtractor,
        ) {
            //? if > 1.8.9 {
            if (hudLayersSplit) submitHudLayer(graphics, HudManager.LAYER_UNDER_CHAT)
            submitHudLayer(graphics, if (hudLayersSplit) HudManager.LAYER_OVER_CHAT else HudManager.LAYER_ALL)
            //?} else {
            /*if (hudLayersSplit) submitHudLayer(HudManager.LAYER_UNDER_CHAT)
            submitHudLayer(if (hudLayersSplit) HudManager.LAYER_OVER_CHAT else HudManager.LAYER_ALL)
            *///?}
        }

        private fun submitHudLayer(
            //? if > 1.8.9
            graphics: GuiGraphicsExtractor,
            layer: Int,
        ) {
            val under = layer == HudManager.LAYER_UNDER_CHAT
            val composeDrawn = GlHost.unavailableReason() == null && !HudManager.isConfigUiOpen
            if (composeDrawn) {
                //~ if = 1.8.9 '(graphics, ' -> '('
                LegacyHudRenderer.renderLive(graphics, layer, false)
            } else if (!under && (!HudManager.isConfigUiOpen || !GlHost.drawsGuiOverScreen)) {
                //~ if = 1.8.9 '(graphics)' -> '()'
                LegacyHudRenderer.renderLive(graphics)
            }
            if (!composeDrawn) return
            // a HudViewport is in framebuffer pixels, so drop the pose the caller drew the vanilla HUD with
            //? if >= 1.21.8 {
            // PolyCompose only places the first element of a layer over what is already drawn, the rest could end up behind it
            graphics.nextStratum()
            val absolute = HudManager.viewport != null
            if (absolute) graphics.pose().pushMatrix().identity()
            try {
                if (under) underChatHud().render(graphics, OneConfigComposeHooks.drawHudsUnderChat)
                else renderDefaultHud(graphics, layer)
            } finally {
                if (absolute) graphics.pose().popMatrix()
            }
            //?} elif > 1.8.9 {
            /*LegacyHudRenderer.clearDepth(graphics)
            val absolute = HudManager.viewport != null
            if (absolute) {
                graphics.pose().pushPose()
                graphics.pose().setIdentity()
            }
            try {
                if (under) underChatHud().blit(graphics)
                else GlHost.blitHud(graphics)
            } finally {
                if (absolute) graphics.pose().popPose()
            }
            *///?} else {
            /*LegacyHudRenderer.clearDepth()
            if (under) underChatHud().blit()
            else GlHost.blitHud()
            *///?}
            //~ if = 1.8.9 '(graphics, ' -> '('
            LegacyHudRenderer.renderLive(graphics, layer, true)
            //? if < 1.21.8 {
            /*//~ if = 1.8.9 '(graphics)' -> '()'
            if (under) LegacyHudRenderer.clearDepth(graphics)
            *///?}
        }

        private fun startNetworkTasks() {
            ThirdPartyModCategories.init()
            CommunityTranslations.retryPending()
            McPlayerFaces.remoteFetchAllowed = OneConfigConfig.networkAllowed()
        }

        private fun registerEventHandlers() {
            EventManager.register(ShutdownEvent::class.java) { _ -> MinecraftKeybindProfiles.shutdown() }
            EventManager.register(InitializationEvent::class.java) { _ ->
                HudManager.setProfileReloadDispatcher { r ->
                    val mc = Minecraft.getInstance()
                    if (mc != null && !mc.isSameThread) mc.execute(r)
                    else r.run()
                }
                HudManager.initialize()
            }
            EventManager.register(HudEditorToggleEvent::class.java) { e ->
                if (e.open) {
                    VanillaHudFootprint.reset()
                    if (!isHudEditor(Platform.screen().current<Any>())) {
                        Platform.screen().display(HudEditorUIScreen.open(Platform.screen().current<Any>() is OneConfigUIScreen))
                    }
                } else if (!e.screenAlreadyGone) {
                    if (isHudEditor(Platform.screen().current<Any>())) {
                        Platform.screen().display(null, 0)
                    }
                }
            }
            // resets the editing flag if another screen replaces the HUD editor without going through
            // HudManager.closeEditor() and null opens are ignored because commands close chat first
            // closeEditor() would re-enter setScreen(null) mid-switch, which 26.2+ rejects during disconnect
            EventManager.register(ScreenOpenEvent::class.java) { e ->
                if (HudManager.isEditorOpen && e.getScreen<Any>() != null && !isHudEditor(e.getScreen<Any>())) {
                    HudManager.onEditorScreenRemoved()
                }
            }
            EventManager.register(InitializationEvent::class.java) { _ ->
                try {
                    ConfigManager.setProfileSwitchDispatcher(Platform.screen()::runOnUiThread)
                    try {
                        ConfigEntrypoints.registerAll()
                    } catch (t: Throwable) {
                        LOGGER.error("Failed to run the OneConfig config entrypoints", t)
                    }
                    ConfigManager.initialize()
                } finally {
                    // compat stays queued until this runs
                    ConfigEntrypoints.finishRegistration()
                }
                // after the configs load so these see the stored network preference
                startNetworkTasks()
                KeybindConflicts.unbindMinecraftKeybinds()
                CompatSnapshots.setDispatcher { r ->
                    val mc = Minecraft.getInstance()
                    if (mc != null && !mc.isSameThread) mc.execute(r)
                    else r.run()
                }
                MinecraftKeybindProfiles.init()
                ProfileKeybinds.init()
                ConfigRegistry.loadFrom(ConfigManager.active(), ConfigSource.OC)
                BuiltinHudRegistrar.register()
                ModGates.register()
                //? if > 1.8.9
                ArmorHudCompat.register()
                ThemeRegistry.loadFromConfig()
                // names Hotwire's types, so it cannot be loaded without Hotwire
                if (FabricLoader.getInstance().isModLoaded("hotwire")) HotwireLifecycle.register()
            }
            EventManager.register(WorldEvent.Load::class.java) { _ ->
                showFirstLaunchNotification()
            }
            EventManager.register(WorldEvent.Unload::class.java) { _ -> HudManager.resetVisibilityKeys() }
            // vanilla skips the HUD while F1 hides it, so prepareHud never gets to set this
            //? if = 1.8.9
            //EventManager.register(TickEvent.End::class.java) { _ -> HudManager.isGuiHidden = Minecraft.getInstance().options.hideGui }
            // after loading finishes so translation keys are available
            EventManager.register(ResourceFinishedLoading::class.java) { _ -> SearchCorpus.init() }
            EventManager.register(ResourceFinishedLoading::class.java) { _ -> CompatLoader.onResourcesLoaded() }
        }

        private val SHOWS_FIRST_LAUNCH_MESSAGE = FabricLoader.getInstance().isModLoaded("polyplus")
        private var firstLaunchToast: Notification? = null

        private fun showFirstLaunchNotification() {
            if (!SHOWS_FIRST_LAUNCH_MESSAGE || !OneConfigConfig.showFirstLaunchMessage) {
                return
            }
            OneConfigConfig.markFirstLaunchShown()
            val keyName = OneConfigConfig.oneConfigKeybind.displayName()
            val title = Platform.i18n().translateString("oneconfig.notification.first_launch.title")
            val message = if (Controllers.isActive) {
                Platform.i18n().translateString("oneconfig.notification.first_launch.message_controller")
            } else {
                Platform.i18n().translateString("oneconfig.notification.first_launch.message", keyName)
            }
            firstLaunchToast = Notifications.builder(title, message)
                .icon(Notifications.icon("/assets/oneconfig/brand/oneconfig-icon.svg", 64))
                .persistent()
                .onClick(OneConfigUIScreen::openLastSession)
                .send()
        }

        @JvmStatic
        fun dismissFirstLaunchToast() {
            firstLaunchToast?.let(Notifications::dismiss)
            firstLaunchToast = null
        }
    }
}
