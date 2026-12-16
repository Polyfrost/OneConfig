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

//~ gui_graphics
package org.polyfrost.oneconfig.internal;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.function.BooleanSupplier;
import com.mojang.brigadier.Command;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.scores.Scoreboard;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.polyfrost.compose.host.controller.ControllerButton;
import org.polyfrost.compose.host.controller.Controllers;
import org.polyfrost.oneconfig.api.commands.v1.CommandManager;
import org.polyfrost.oneconfig.api.config.v1.CompatSnapshots;
import org.polyfrost.oneconfig.api.config.v1.ConfigManager;
import org.polyfrost.oneconfig.api.event.v1.EventManager;
import org.polyfrost.oneconfig.api.event.v1.events.InitializationEvent;
import org.polyfrost.oneconfig.api.event.v1.events.ResourceFinishedLoading;
import org.polyfrost.oneconfig.api.event.v1.events.ScreenOpenEvent;
import org.polyfrost.oneconfig.api.event.v1.events.ShutdownEvent;
import org.polyfrost.oneconfig.api.event.v1.events.WorldEvent;
import org.polyfrost.oneconfig.api.hud.v1.HudManager;
import org.polyfrost.oneconfig.api.hud.v1.HudViewport;
import org.polyfrost.oneconfig.api.hud.v1.events.HudEditorToggleEvent;
import org.polyfrost.oneconfig.api.hypixel.v1.HypixelUtils;
import org.polyfrost.oneconfig.api.notifications.v1.Notification;
import org.polyfrost.oneconfig.api.notifications.v1.Notifications;
import org.polyfrost.oneconfig.api.platform.v1.ModInfo;
import org.polyfrost.oneconfig.api.platform.v1.Platform;
import org.polyfrost.oneconfig.api.platform.v1.ScreenPlatform;
import org.polyfrost.oneconfig.internal.compat.CompatLoader;
import org.polyfrost.oneconfig.internal.compat.ConfigEntrypoints;
import org.polyfrost.oneconfig.internal.compat.HotwireLifecycle;
import org.polyfrost.oneconfig.internal.compat.KaleidoCompat;
import org.polyfrost.oneconfig.internal.compat.toggle.ModGates;
import org.polyfrost.oneconfig.internal.ui.api.ConfigRegistry;
import org.polyfrost.oneconfig.internal.ui.api.ConfigSource;
import org.polyfrost.oneconfig.internal.ui.api.ThirdPartyModCategories;
import org.polyfrost.oneconfig.internal.ui.compose.McFontService;
import org.polyfrost.oneconfig.internal.ui.compose.OneConfigComposeHooks;
//? if >= 1.21.8
import org.polyfrost.compose.minecraft.render.blaze.BlazeHud;
//? if >= 1.21.8
import org.polyfrost.compose.minecraft.render.blaze.BlazeHudLayer;
import org.polyfrost.compose.minecraft.render.gl.GlHost;
import org.polyfrost.compose.minecraft.mc.McItemIcons;
import org.polyfrost.oneconfig.internal.ui.compose.impls.HudEditorUIScreen;
import org.polyfrost.oneconfig.internal.ui.compose.impls.OneConfigUIScreen;
import org.polyfrost.oneconfig.internal.ui.hud.BuiltinHudRegistrar;
import org.polyfrost.oneconfig.internal.ui.hud.LegacyHudRenderer;
import org.polyfrost.oneconfig.internal.ui.keybind.KeybindConflicts;
import org.polyfrost.oneconfig.internal.ui.keybind.KeybindProviderRegistry;
import org.polyfrost.oneconfig.internal.ui.keybind.MinecraftKeybindProfiles;
import org.polyfrost.oneconfig.internal.ui.keybind.ProfileKeybinds;
import org.polyfrost.oneconfig.internal.ui.keybind.MinecraftKeybindProvider;
import org.polyfrost.oneconfig.internal.ui.navigation.BuiltinPages;
import org.polyfrost.oneconfig.internal.ui.navigation.graph.CreditsGraph;
import org.polyfrost.oneconfig.internal.ui.navigation.graph.KeybindsGraph;
import org.polyfrost.oneconfig.internal.ui.search.SearchCorpus;
import org.polyfrost.oneconfig.internal.ui.sound.ExternalSounds;
import org.polyfrost.oneconfig.internal.ui.themes.ThemeRegistry;
import org.polyfrost.oneconfig.test.TestMod_Test;

//? if > 1.8.9 {
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.scores.DisplaySlot;
import org.polyfrost.oneconfig.internal.compat.ArmorHudCompat;
import org.polyfrost.oneconfig.internal.compat.PauseMenuButton;
//?}

//? if fabric {
import org.polyfrost.oneconfig.internal.compat.ModMenuShimLoader;
//?}

//? if fabric && >= 1.21.11
import org.polyfrost.oneconfig.internal.compat.GnetumUnderChatElement;

//? if < 1.21.8 {
/*import kotlin.Unit;
*///?}

//? if wwaypoints_compat {
import org.polyfrost.oneconfig.internal.compat.WWaypointsCompat;
//?}


public class OneConfig implements ClientModInitializer {
    public static final OneConfig INSTANCE = new OneConfig();
    private static final Logger LOGGER = LogManager.getLogger("OneConfig");
    private static final String CONTROLLER_CATEGORY = "oneconfig.controller.category";
    private static boolean initialized = false;
    private static final boolean HUD_CACHE_LOADED = FabricLoader.getInstance().isModLoaded("gnetum");
    private static final Field HUD_CACHE_RENDERING = HUD_CACHE_LOADED ? findHudCacheRendering() : null;
    private static final MethodHandle HUD_CACHE_DEFERS = HUD_CACHE_RENDERING != null ? findHudCacheDefers() : null;
    private static final MethodHandle HUD_CACHE_ELEMENT_UNCACHED = HUD_CACHE_DEFERS != null ? findHudCacheElementUncached() : null;
    private static boolean hudSubmitted = false;
    private static boolean hudSubmittedDeferred = false;
    private static boolean hudLayersSplit = false;
    //? if >= 1.21.8 {
    private static BlazeHudLayer underChatHud;
    //?} else
    //private static GlHost.HudLayer underChatHud;

    public static boolean isInitialized() {
        return initialized;
    }

    private static void registerCommands() {
        Command<FabricClientCommandSource> executor = (c) -> {
            OneConfigUIScreen.openLastSession();
            return Command.SINGLE_SUCCESS;
        };

        var node = CommandManager.literal("oneconfig")
                .executes(executor)
                .then(CommandManager.literal("hud")
                        .executes((ctx) -> {
                            HudManager.INSTANCE.openEditor();
                            return Command.SINGLE_SUCCESS;
                        })
                )
                .then(CommandManager.literal("credits")
                        .executes((ctx) -> {
                            Platform.screen().display(OneConfigUIScreen.forRoute(CreditsGraph.INSTANCE));
                            return Command.SINGLE_SUCCESS;
                        })
                )
                .then(CommandManager.literal("keybinds")
                        .executes((ctx) -> {
                            Platform.screen().display(OneConfigUIScreen.forRoute(KeybindsGraph.INSTANCE));
                            return Command.SINGLE_SUCCESS;
                        })
                )
                .build();
        CommandManager.INSTANCE.register(node);
        CommandManager.INSTANCE.register(CommandManager.literal("ocfg").executes(executor).redirect(node));
    }

    private static void registerKeybinds() {
        // the action lives here rather than on the keybind because it references platform classes and
        // is lost when the keybind is deserialized
        OneConfigConfig.setOpenAction(pressed -> openFromKeybind(pressed, OneConfig::openFromMainKeybind));
        OneConfigConfig.setMinimalOpenAction(pressed -> openFromKeybind(pressed, () -> Platform.screen().display(OneConfigUIScreen.minimal())));
        Controllers.register("oneconfig:open_menu", "oneconfig.controller.open_menu", ControllerButton.NONE, CONTROLLER_CATEGORY, true)
                .onPress(() -> openFromKeybind(true, OneConfigUIScreen::openLastSession));
        Controllers.register("oneconfig:open_hud_editor", "oneconfig.controller.open_hud_editor", ControllerButton.NONE, CONTROLLER_CATEGORY, true)
                .onPress(() -> openFromKeybind(true, HudManager.INSTANCE::openEditor));
    }

    private static void openFromMainKeybind() {
        if (OneConfigConfig.hudFirst) {
            HudManager.INSTANCE.openEditor();
        } else {
            OneConfigUIScreen.openLastSession();
        }
    }

    private static boolean openFromKeybind(boolean pressed, Runnable open) {
        if (!pressed) {
            return true;
        }
        // the screen may have closed itself on this very press (see notifyKeybindClosedGui) so
        // reopening here would make the keybind look like it does nothing
        if (OneConfigConfig.consumeKeybindClose()) {
            return true;
        }
        Object screen = Platform.screen().current();
        if (screen != null && !(Platform.compatibility().isDevelopment() && screen instanceof TitleScreen)) {
            return true;
        }
        if (Minecraft.getInstance().level == null && !Platform.compatibility().isDevelopment()) {
            return true;
        }
        try {
            open.run();
        } catch (Throwable t) {
            //~ if >= 26.2 'gui.getChat' -> 'gui.hud.getChat'
            Minecraft.getInstance().gui.hud.getChat()
                    //~ if >= 26.1 'addMessage' -> 'addClientSystemMessage'
                    .addClientSystemMessage(Component.literal("Failed to open OneConfig UI: " + t.getMessage() + ". Please report this!")
                            .withStyle(
                                    ChatFormatting.RED));
            throw t;
        }
        return true;
    }

    /**
     * Mirrors vanilla's tab list visibility check which is more than the keybind being held
     * <p>
     * In a single player world with no other listed players and no LIST scoreboard objective the
     * tab list stays hidden even while the key is down
     */
    private static boolean isHudEditor(Object screen) {
        return screen instanceof HudEditorUIScreen;
    }

    private static boolean isTabListVisible() {
        BooleanSupplier override = HudManager.tabListVisibility;
        if (override != null) return override.getAsBoolean();
        Minecraft minecraft = Minecraft.getInstance();
        if (!minecraft.options.keyPlayerList.isDown()) return false;
        if (minecraft.level == null || minecraft.player == null) return false;
        if (!minecraft.isLocalServer()) return true;

        Scoreboard scoreboard = minecraft.level.getScoreboard();
        //~ if = 1.8.9 'player.connection.getListedOnlinePlayers' -> 'getNetworkHandler().getOnlinePlayers'
        return minecraft.player.connection.getListedOnlinePlayers().size() > 1
                //~ if = 1.8.9 'DisplaySlot.LIST' -> '0'
                || scoreboard.getDisplayObjective(DisplaySlot.LIST) != null;
    }

    public static boolean isDebugScreenVisible() {
        Minecraft minecraft = Minecraft.getInstance();
        //? if >= 1.21.9 {
        if (!minecraft.debugEntries.isOverlayVisible()) return false;
        //?}
        return minecraft.getDebugOverlay().showDebugScreen();
    }


    public static void render(
            //? if > 1.8.9
            GuiGraphicsExtractor graphics
    ) {
        prepareHud();
        //~ if = 1.8.9 '(graphics)' -> '()'
        submitHud(graphics);
    }

    /**
     * Runs the offscreen passes before vanilla extracts the HUD to maintain compatibility with Gnetum
     */
    public static void prepareHud() {
        hudSubmitted = false;
        if (GlHost.INSTANCE.unavailableReason() != null) return;

        ScreenPlatform screen = Platform.screen();
        HudViewport viewport = HudManager.viewport;
        float sw = viewport != null ? viewport.getGuiWidth() : screen.guiWidth();
        float sh = viewport != null ? viewport.getGuiHeight() : screen.guiHeight();
        // guiWidth()/guiHeight() are already GUI-scaled so do not divide by guiScale again
        HudManager.guiScreenWidth = sw;
        HudManager.guiScreenHeight = sh;

        //? if >= 26.2 {
        HudManager.isGuiHidden = Minecraft.getInstance().gui.hud.isHidden();
        //? } else {
        /*HudManager.isGuiHidden = Minecraft.getInstance().options.hideGui;
        *///? }
        HudManager.isDebugScreenVisible = isDebugScreenVisible();
        HudManager.isTabListVisible = isTabListVisible();
        Object current = screen.current();
        HudManager.isGuiScreenOpen = current != null;
        HudManager.isChatScreenOpen = current instanceof ChatScreen;
        HudManager.inWorld = true;
        HudManager.targetPixelWidth = screen.viewportWidth();
        HudManager.targetPixelHeight = screen.viewportHeight();

        if (HudManager.isConfigUiOpen) {
            HudManager.INSTANCE.prepare(sw, sh);
            McItemIcons.renderPending();
            HudManager.invalidate();
            return;
        }
        //? if >= 1.21.8 {
        boolean dirty = HudManager.INSTANCE.beginFrame(sw, sh, McItemIcons::renderPending, true, true);
        //?} else {
        /*//~ if = 1.8.9 'GlHost.vanillaPipeline' -> 'true'
        boolean dirty = HudManager.INSTANCE.beginFrame(sw, sh, McItemIcons::renderPending, false, GlHost.vanillaPipeline);
        *///?}
        boolean split = HudManager.getHasUnderChatHuds() && !(HUD_CACHE_LOADED && HUD_CACHE_DEFERS == null);
        if (split != hudLayersSplit) {
            hudLayersSplit = split;
            HudManager.setChatLayersSplit(split);
            dirty = true;
        }
        if (!dirty) return;
        //? if >= 1.21.8 {
        BlazeHud.markDirty();
        if (underChatHud != null) underChatHud.markDirty();
        //?} else {
        /*if (split) {
            underChatHud().draw((ctx, volatileCtx) -> {
                HudManager.INSTANCE.render(ctx, sw, sh, volatileCtx, HudManager.LAYER_UNDER_CHAT);
                return Unit.INSTANCE;
            });
        }
        int layer = split ? HudManager.LAYER_OVER_CHAT : HudManager.LAYER_ALL;
        GlHost.INSTANCE.drawHudGl((ctx, volatileCtx) -> {
            HudManager.INSTANCE.render(ctx, sw, sh, volatileCtx, layer);
            return Unit.INSTANCE;
        });
        *///?}
    }

    //? if >= 1.21.8 {
    private static int defaultHudLayer = HudManager.LAYER_ALL;

    public static void renderDefaultHud(GuiGraphicsExtractor graphics, int layer) {
        if (layer != defaultHudLayer) {
            defaultHudLayer = layer;
            BlazeHud.markDirty();
        }
        BlazeHud.render(graphics, layer == HudManager.LAYER_OVER_CHAT ? OneConfigComposeHooks.drawHudsOverChat : OneConfigComposeHooks.drawHuds);
    }

    private static BlazeHudLayer underChatHud() {
        if (underChatHud == null) underChatHud = new BlazeHudLayer();
        return underChatHud;
    }
    //?} else {
    /*private static GlHost.HudLayer underChatHud() {
        if (underChatHud == null) underChatHud = GlHost.INSTANCE.newHudLayer();
        return underChatHud;
    }
    *///?}

    public static void submitHudBelowChat(
            //? if > 1.8.9
            GuiGraphicsExtractor graphics
    ) {
        if (!hudLayersSplit || HudManager.INSTANCE.isEditorOpen()) return;
        boolean deferred = isHudCacheRendering();
        if (deferred && isHudCachedWithChat()) {
            hudSubmitted = true;
            hudSubmittedDeferred = true;
            return;
        }
        if (deferred && !isHudCacheDeferring()) return;
        if (hudSubmitted && (deferred || !hudSubmittedDeferred)) return;
        hudSubmitted = true;
        hudSubmittedDeferred = deferred;
        //? if > 1.8.9 {
        submitHudLayer(graphics, HudManager.LAYER_UNDER_CHAT);
        //?} else
        //submitHudLayer(HudManager.LAYER_UNDER_CHAT);
    }

    private static Field findHudCacheRendering() {
        //? if >= 1.21.10 {
        try {
            Field field = Class.forName("me.decce.gnetum.Gnetum").getField("rendering");
            if (field.getType() == boolean.class && Modifier.isStatic(field.getModifiers())) return field;
        } catch (ReflectiveOperationException | LinkageError e) {
            LOGGER.warn("Gnetum is loaded but its render state is unavailable, HUDs stay above chat", e);
        }
        //?}
        return null;
    }

    private static MethodHandle findHudCacheDefers() {
        try {
            return MethodHandles.publicLookup().findStatic(Class.forName("me.decce.gnetum.Gnetum"),
                    "isCurrentElementUncached", MethodType.methodType(boolean.class));
        } catch (ReflectiveOperationException | LinkageError e) {
            LOGGER.warn("Gnetum is loaded but its element state is unavailable, HUDs stay above chat", e);
            return null;
        }
    }

    public static void submitHudUnderChatElement(
            //? if > 1.8.9
            GuiGraphicsExtractor graphics
    ) {
        if (!hudLayersSplit || HudManager.INSTANCE.isEditorOpen() || !isHudCacheRendering() || !isHudCachedWithChat()) return;
        //? if > 1.8.9 {
        submitHudLayer(graphics, HudManager.LAYER_UNDER_CHAT);
        //?} else
        //submitHudLayer(HudManager.LAYER_UNDER_CHAT);
    }

    private static MethodHandle findHudCacheElementUncached() {
        //? if fabric && >= 1.21.11 {
        try {
            Class<?> element = Class.forName("me.decce.gnetum.CachedElement");
            MethodHandles.Lookup lookup = MethodHandles.publicLookup();
            MethodHandle get = lookup.findStatic(Class.forName("me.decce.gnetum.Gnetum"), "getElement", MethodType.methodType(element, String.class));
            MethodHandle uncached = lookup.findVirtual(element, "isUncached", MethodType.methodType(boolean.class));
            return MethodHandles.filterReturnValue(get, uncached);
        } catch (ReflectiveOperationException | LinkageError e) {
            LOGGER.warn("Gnetum is loaded but its elements are unavailable, HUDs under chat stay outside its cache", e);
        }
        //?}
        return null;
    }

    private static boolean isHudCachedWithChat() {
        if (HUD_CACHE_ELEMENT_UNCACHED == null) return false;
        try {
            return !(boolean) HUD_CACHE_ELEMENT_UNCACHED.invokeExact("hand") && !(boolean) HUD_CACHE_ELEMENT_UNCACHED.invokeExact("chat");
        } catch (Throwable e) {
            return false;
        }
    }

    private static boolean isHudCacheDeferring() {
        try {
            return (boolean) HUD_CACHE_DEFERS.invokeExact();
        } catch (Throwable e) {
            return false;
        }
    }

    private static boolean isHudCacheRendering() {
        if (HUD_CACHE_RENDERING == null) return false;
        try {
            return HUD_CACHE_RENDERING.getBoolean(null);
        } catch (IllegalAccessException e) {
            return false;
        }
    }

    public static void submitHudAfterVanilla(
            //? if > 1.8.9
            GuiGraphicsExtractor graphics
    ) {
        if (hudSubmitted) {
            hudSubmitted = false;
            //? if > 1.8.9 {
            if (hudLayersSplit) submitHudLayer(graphics, HudManager.LAYER_OVER_CHAT);
            //?} else
            //if (hudLayersSplit) submitHudLayer(HudManager.LAYER_OVER_CHAT);
            return;
        }
        //~ if = 1.8.9 '(graphics)' -> '()'
        submitHud(graphics);
    }

    //? if = 1.8.9 {
    /*private static boolean hudPrepared = false;

    public static void renderBelowChat() {
        if (!HudManager.getHasUnderChatHuds()) return;
        prepareHud();
        hudPrepared = true;
        submitHudBelowChat();
    }

    public static void renderAfterVanilla() {
        if (!hudPrepared) prepareHud();
        hudPrepared = false;
        submitHudAfterVanilla();
    }
    *///?}

    /** Submits the legacy HUDs (unless the OneConfig menu draws them) and the GlHost HUD blit into the vanilla HUD */
    public static void submitHud(
            //? if > 1.8.9
            GuiGraphicsExtractor graphics
    ) {
        //? if > 1.8.9 {
        if (hudLayersSplit) submitHudLayer(graphics, HudManager.LAYER_UNDER_CHAT);
        submitHudLayer(graphics, hudLayersSplit ? HudManager.LAYER_OVER_CHAT : HudManager.LAYER_ALL);
        //?} else {
        /*if (hudLayersSplit) submitHudLayer(HudManager.LAYER_UNDER_CHAT);
        submitHudLayer(hudLayersSplit ? HudManager.LAYER_OVER_CHAT : HudManager.LAYER_ALL);
        *///?}
    }

    private static void submitHudLayer(
            //? if > 1.8.9
            GuiGraphicsExtractor graphics,
            int layer
    ) {
        boolean under = layer == HudManager.LAYER_UNDER_CHAT;
        if (!under && (!HudManager.isConfigUiOpen || !GlHost.INSTANCE.getDrawsGuiOverScreen())) {
            //~ if = 1.8.9 '(graphics)' -> '()'
            LegacyHudRenderer.INSTANCE.renderLive(graphics);
        }
        if (GlHost.INSTANCE.unavailableReason() != null || HudManager.isConfigUiOpen) return;
        // a HudViewport is in framebuffer pixels, so drop the pose the caller drew the vanilla HUD with
        //? if >= 1.21.8 {
        boolean absolute = HudManager.viewport != null;
        if (absolute) graphics.pose().pushMatrix().identity();
        try {
            if (under) underChatHud().render(graphics, OneConfigComposeHooks.drawHudsUnderChat);
            else renderDefaultHud(graphics, layer);
        } finally {
            if (absolute) graphics.pose().popMatrix();
        }
        //?} elif > 1.8.9 {
        /*boolean absolute = HudManager.viewport != null;
        if (absolute) {
            graphics.pose().pushPose();
            graphics.pose().setIdentity();
        }
        try {
            if (under) underChatHud().blit(graphics);
            else GlHost.INSTANCE.blitHud(graphics);
        } finally {
            if (absolute) graphics.pose().popPose();
        }
        *///?} else {
        /*if (under) underChatHud().blit();
        else GlHost.INSTANCE.blitHud();
        *///?}
    }

    private static void registerEventHandlers() {
        EventManager.register(ShutdownEvent.class, e -> MinecraftKeybindProfiles.shutdown());
        EventManager.register(InitializationEvent.class, e -> {
            HudManager.INSTANCE.setProfileReloadDispatcher(r -> {
                Minecraft mc = Minecraft.getInstance();
                if (mc != null && !mc.isSameThread()) mc.execute(r);
                else r.run();
            });
            HudManager.INSTANCE.initialize();
        });
        EventManager.register(
                HudEditorToggleEvent.class, e -> {
                    if (e.open) {
                        if (!isHudEditor(Platform.screen().current())) {
                            Platform.screen().display(HudEditorUIScreen.open(Platform.screen().current() instanceof OneConfigUIScreen));
                        }
                    } else if (!e.screenAlreadyGone) {
                        if (isHudEditor(Platform.screen().current())) {
                            Platform.screen().display(null, 0);
                        }
                    }
                });
        // resets the editing flag if another screen replaces the HUD editor without going through
        // HudManager.closeEditor() and null opens are ignored because commands close chat first
        // closeEditor() would re-enter setScreen(null) mid-switch, which 26.2+ rejects during disconnect
        EventManager.register(
                ScreenOpenEvent.class, e -> {
                    if (HudManager.INSTANCE.isEditorOpen() && e.getScreen() != null && !isHudEditor(e.getScreen())) {
                        HudManager.INSTANCE.onEditorScreenRemoved();
                    }
                });
        EventManager.register(
                InitializationEvent.class, e -> {
                    try {
                        ConfigManager.setProfileSwitchDispatcher(Platform.screen()::runOnUiThread);
                        try {
                            ConfigEntrypoints.registerAll();
                        } catch (Throwable t) {
                            LOGGER.error("Failed to run the OneConfig config entrypoints", t);
                        }
                        ConfigManager.initialize();
                    } finally {
                        // compat stays queued until this runs
                        ConfigEntrypoints.finishRegistration();
                    }
                    KeybindConflicts.unbindMinecraftKeybinds();
                    CompatSnapshots.setDispatcher(r -> {
                        Minecraft mc = Minecraft.getInstance();
                        if (mc != null && !mc.isSameThread()) mc.execute(r);
                        else r.run();
                    });
                    MinecraftKeybindProfiles.init();
                    ProfileKeybinds.init();
                    ConfigRegistry.INSTANCE.loadFrom(ConfigManager.active(), ConfigSource.OC);
                    BuiltinHudRegistrar.register();
                    ModGates.register();
                    //? if > 1.8.9
                    ArmorHudCompat.register();
                    //? if wwaypoints_compat
                    WWaypointsCompat.register();
                    ThemeRegistry.INSTANCE.loadFromConfig();
                    // names Hotwire's types, so it cannot be loaded without Hotwire
                    if (FabricLoader.getInstance().isModLoaded("hotwire")) HotwireLifecycle.register();
                });
        EventManager.register(WorldEvent.Load.class, e -> {
            showFirstLaunchNotification();
        });
        EventManager.register(WorldEvent.Unload.class, e -> HudManager.resetVisibilityKeys());
        // after loading finishes so translation keys are available
        EventManager.register(ResourceFinishedLoading.class, e -> SearchCorpus.INSTANCE.init());
        EventManager.register(ResourceFinishedLoading.class, e -> CompatLoader.INSTANCE.onResourcesLoaded());
    }

    private static Notification firstLaunchToast;

    private static void showFirstLaunchNotification() {
        if (!OneConfigConfig.showFirstLaunchMessage) {
            return;
        }
        OneConfigConfig.markFirstLaunchShown();
        String keyName = OneConfigConfig.oneConfigKeybind.displayName();
        String title = Platform.i18n().translateString("oneconfig.notification.first_launch.title");
        String message = Controllers.isActive()
                ? Platform.i18n().translateString("oneconfig.notification.first_launch.message_controller")
                : Platform.i18n().translateString("oneconfig.notification.first_launch.message", keyName);
        firstLaunchToast = Notifications.builder(title, message)
                .icon(Notifications.icon("/assets/oneconfig/brand/oneconfig-icon.svg", 64))
                .persistent()
                .onClick(OneConfigUIScreen::openLastSession)
                .send();
    }

    public static void dismissFirstLaunchToast() {
        if (firstLaunchToast != null) {
            Notifications.dismiss(firstLaunchToast);
            firstLaunchToast = null;
        }
    }

    @Override
    public void onInitializeClient() {
        init();
    }

    private void init() {
        if (initialized) {
            LOGGER.error("Attempted to initialize oneconfig twice! this will be ignored");
            return;
        }

        // to enable RenderDoc set these JVM arguments
        // -Drenderdoc.enabled=true
        // (Windows) -Drenderdoc.path="C:\Program Files\RenderDoc\renderdoc.dll" (or wherever you installed RenderDoc)
        // (Linux) ensure librenderdoc.so is available in your LD_PRELOAD (TODO)
        //RenderDoc.init();

        if (Boolean.getBoolean("oneconfig.test")) {
            try {
                TestMod_Test.initialize();
            } catch (Throwable e) {
                e.printStackTrace();
            }
        }

        long t1 = System.nanoTime();
        ModInfo self = Platform.compatibility()
                .getMods()
                .stream()
                .filter(it -> "oneconfig".equals(it.getId()))
                .findFirst()
                .orElse(null);
        String v = self == null ? "LOCAL" : self.getVersion();
        LOGGER.info("Loading OneConfig v{}", v);
        McFontService.INSTANCE.init();
        OneConfigComposeHooks.INSTANCE.install();
        ThirdPartyModCategories.INSTANCE.init();
        BuiltinPages.register();
        // force class-load so the hello/disconnect handlers are armed before joining any server
        HypixelUtils.isHypixel();
        ExternalSounds.INSTANCE.ensureDownloaded();

        KeybindProviderRegistry.INSTANCE.register(MinecraftKeybindProvider.INSTANCE);
        registerKeybinds();
        new OneConfigConfig();
        new ThemeConfig();
        registerCommands();
        registerEventHandlers();
        MainMenuFpsSampler.init();
        ClassPreloader.init();
        //? if fabric
        ModMenuShimLoader.enable();
        //? if fabric && >= 1.21.11
        if (HUD_CACHE_ELEMENT_UNCACHED != null) GnetumUnderChatElement.register();
        KaleidoCompat.enable();
        //? if > 1.8.9
        PauseMenuButton.register();

        initialized = true;
        LOGGER.info("OneConfig initialization took {}ms", (System.nanoTime() - t1) / 1_000_000.0);
    }

}
