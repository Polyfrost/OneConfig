package org.polyfrost.oneconfig.internal;

//? if > 1.8.9 {
import java.util.Map;
import java.util.UUID;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.LerpingBossEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.BossEvent;
import net.minecraft.world.scores.DisplaySlot;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.ScoreHolder;
import net.minecraft.world.scores.Scoreboard;
import net.minecraft.world.scores.criteria.ObjectiveCriteria;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.polyfrost.oneconfig.api.hud.v1.HudManager;
import org.polyfrost.oneconfig.internal.mixin.render.BossHealthOverlayAccessor;
import org.polyfrost.oneconfig.internal.mixin.render.HudSampleAccessor;
import org.polyfrost.oneconfig.internal.ui.hud.VanillaHudFootprint;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.client.gui.components.ChatComponent;
import org.polyfrost.oneconfig.internal.mixin.render.ChatSampleAccessor;
//? if >= 26.1 {
import net.minecraft.client.multiplayer.chat.GuiMessage;
import net.minecraft.client.multiplayer.chat.GuiMessageSource;
//?} else
//import net.minecraft.client.GuiMessage;
//? if >= 26.2 {
import net.minecraft.client.gui.Hud;
//?} else {
/*import net.minecraft.client.gui.Gui;
*///?}
//? if >= 26.1 {
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
//?} else if >= 1.21.8 {
/*import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.render.state.GuiRenderState;
*///?} else {
/*import net.minecraft.client.gui.GuiGraphics;
*///?}

public final class VanillaHudSampler {
    private static final Logger LOGGER = LogManager.getLogger("OneConfig/VanillaHudSampler");
    private static final int SAMPLE_INTERVAL = 10;
    private static final int SIDEBAR_LINES = 6;
    private static final UUID SAMPLE_BOSS = UUID.fromString("6f6e6563-6f6e-6669-6773-616d706c6521");
    private static final int CHAT_FADE_TICKS = 200;
    private static final List<Component> SAMPLE_CHAT = List.of(
        Component.literal("Chat message 3"), Component.literal("Chat message 2"), Component.literal("Chat message 1")
    );
    private static final Component SAMPLE_TITLE = Component.literal("Title");
    private static final Component SAMPLE_SUBTITLE = Component.literal("Subtitle");

    private static int frame;
    private static Objective sampleObjective;
    private static boolean warned;
    private static boolean drawingOffWorld;
    private static List<MobEffectInstance> sampleEffects;
    private static ItemStack sampleItem;
    private static List<GuiMessage.Line> sampleChatLines = List.of();
    private static int sampleChatTicks;

    private VanillaHudSampler() {
    }

    public static void sample(Object hud) {
        if (!HudManager.INSTANCE.isEditorOpen()) {
            VanillaHudFootprint.clearSamples();
            return;
        }
        if (frame++ % SAMPLE_INTERVAL != 0) return;
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null || !(hud instanceof HudSampleAccessor accessor)) return;
        //? if >= 26.1 {
        GuiGraphicsExtractor graphics = new GuiGraphicsExtractor(minecraft, new GuiRenderState(), -1, -1);
        //?} else if >= 1.21.11 {
        /*GuiGraphics graphics = new GuiGraphics(minecraft, new GuiRenderState(), -1, -1);
        *///?} else {
        /*GuiGraphics graphics = new GuiGraphics(minecraft, minecraft.renderBuffers().bufferSource());
        *///?}
        //? if >= 1.21.4 {
        DeltaTracker deltaTracker = minecraft.getDeltaTracker();
        //?} else
        //DeltaTracker deltaTracker = minecraft.getTimer();
        VanillaHudFootprint.begin(true);
        HudManager.isSamplingVanilla = true;
        try {
            run(() -> sampleBossBar(accessor, graphics, deltaTracker));
            run(() -> sampleSidebar(accessor, graphics, minecraft));
            run(() -> sampleActionBar(accessor, graphics, deltaTracker, false));
        } finally {
            HudManager.isSamplingVanilla = false;
            VanillaHudFootprint.end(HudManager.guiScreenWidth, HudManager.guiScreenHeight);
        }
    }

    private static void run(Runnable step) {
        try {
            step.run();
        } catch (Throwable t) {
            if (!warned) {
                warned = true;
                LOGGER.warn("Failed to sample a vanilla HUD element for the HUD editor", t);
            }
        }
    }

    //? if >= 26.1 {
    private static void sampleBossBar(HudSampleAccessor accessor, GuiGraphicsExtractor graphics, DeltaTracker deltaTracker) {
    //?} else
    //private static void sampleBossBar(HudSampleAccessor accessor, GuiGraphics graphics, DeltaTracker deltaTracker) {
        Map<UUID, LerpingBossEvent> events = ((BossHealthOverlayAccessor) accessor.oneconfig$bossOverlay()).oneconfig$events();
        if (!events.isEmpty()) return;
        events.put(SAMPLE_BOSS, new LerpingBossEvent(
            SAMPLE_BOSS, Component.literal("Boss bar"), 1f,
            BossEvent.BossBarColor.PURPLE, BossEvent.BossBarOverlay.PROGRESS, false, false, false
        ));
        try {
            //? if >= 1.21.8 {
            //~ if >= 26.4 '(graphics, deltaTracker)' -> '(graphics)'
            accessor.oneconfig$drawBossOverlay(graphics);
            //?} else
            //accessor.oneconfig$bossOverlay().render(graphics);
        } finally {
            events.remove(SAMPLE_BOSS);
        }
    }

    //? if >= 26.1 {
    private static void sampleSidebar(HudSampleAccessor accessor, GuiGraphicsExtractor graphics, Minecraft minecraft) {
    //?} else
    //private static void sampleSidebar(HudSampleAccessor accessor, GuiGraphics graphics, Minecraft minecraft) {
        if (minecraft.level.getScoreboard().getDisplayObjective(DisplaySlot.SIDEBAR) != null) return;
        accessor.oneconfig$drawSidebar(graphics, sampleObjective());
    }

    private static Objective sampleObjective() {
        if (sampleObjective != null) return sampleObjective;
        Scoreboard scoreboard = new Scoreboard();
        Objective objective = scoreboard.addObjective(
            "oneconfig_sample", ObjectiveCriteria.DUMMY, Component.literal("Scoreboard"),
            ObjectiveCriteria.RenderType.INTEGER, false, null
        );
        for (int i = 1; i <= SIDEBAR_LINES; i++) {
            scoreboard.getOrCreatePlayerScore(ScoreHolder.forNameOnly("Scoreboard line " + i), objective).set(SIDEBAR_LINES - i);
        }
        scoreboard.setDisplayObjective(DisplaySlot.SIDEBAR, objective);
        sampleObjective = objective;
        return objective;
    }

    //? if >= 26.1 {
    private static void sampleActionBar(HudSampleAccessor accessor, GuiGraphicsExtractor graphics, DeltaTracker deltaTracker, boolean force) {
    //?} else
    //private static void sampleActionBar(HudSampleAccessor accessor, GuiGraphics graphics, DeltaTracker deltaTracker, boolean force) {
        if (!force && accessor.oneconfig$overlayMessageTime() > 0) return;
        Component message = accessor.oneconfig$overlayMessage();
        int time = accessor.oneconfig$overlayMessageTime();
        boolean animate = accessor.oneconfig$animateOverlayMessage();
        accessor.oneconfig$setOverlayMessage(Component.literal("Action bar message"));
        accessor.oneconfig$setOverlayMessageTime(60);
        accessor.oneconfig$setAnimateOverlayMessage(false);
        try {
            //~ if >= 26.4 '(graphics, deltaTracker)' -> '(graphics)'
            accessor.oneconfig$drawOverlayMessage(graphics);
        } finally {
            accessor.oneconfig$setOverlayMessage(message);
            accessor.oneconfig$setOverlayMessageTime(time);
            accessor.oneconfig$setAnimateOverlayMessage(animate);
        }
    }
    //? if >= 26.1 {
    public static void drawOffWorld(GuiGraphicsExtractor graphics) {
    //?} else
    //public static void drawOffWorld(GuiGraphics graphics) {
        Minecraft minecraft = Minecraft.getInstance();
        //? if >= 26.2 {
        Hud hud = minecraft.gui.hud;
        //?} else
        //Gui hud = minecraft.gui;
        if (!(hud instanceof HudSampleAccessor accessor)) return;
        //? if >= 1.21.4 {
        DeltaTracker deltaTracker = minecraft.getDeltaTracker();
        //?} else
        //DeltaTracker deltaTracker = minecraft.getTimer();
        drawingOffWorld = true;
        try {
            run(() -> sampleSelectedItemName(accessor, graphics));
            //~ if >= 26.4 '(graphics, deltaTracker)' -> '(graphics)'
            run(() -> accessor.oneconfig$drawEffects(graphics));
            run(() -> sampleBossBar(accessor, graphics, deltaTracker));
            //~ if >= 26.4 '(graphics, deltaTracker)' -> '(graphics)'
            run(() -> accessor.oneconfig$drawScoreboard(graphics));
            run(() -> sampleActionBar(accessor, graphics, deltaTracker, true));
            run(() -> sampleTitle(accessor, graphics, deltaTracker));
            //? if >= 26.1 {
            run(() -> withSampleChat(hud.getChat(), hud.getGuiTicks(), () -> sampleChat(minecraft, hud.getChat(), hud.getGuiTicks(), graphics)));
            //?} else
            //run(() -> withSampleChat(hud.getChat(), hud.getGuiTicks(), () -> accessor.oneconfig$drawChat(graphics, deltaTracker)));
            //? if >= 26.4 {
            run(() -> hud.getTabList().extractRenderState(graphics));
            //?} else
            //run(() -> accessor.oneconfig$drawTabList(graphics, deltaTracker));
            //? if >= 1.21.11 {
            run(() -> accessor.oneconfig$drawSubtitles(graphics, false));
            //?} else
            //run(() -> accessor.oneconfig$subtitleOverlay().render(graphics));
        } finally {
            drawingOffWorld = false;
        }
    }

    public static boolean isDrawingOffWorld() {
        return drawingOffWorld;
    }

    public static Scoreboard sampleScoreboard() {
        return sampleObjective().getScoreboard();
    }

    public static List<MobEffectInstance> sampleEffects() {
        if (sampleEffects == null) {
            //~ if < 1.21.5 'SPEED' -> 'MOVEMENT_SPEED'
            sampleEffects = List.of(new MobEffectInstance(MobEffects.SPEED, 1200), new MobEffectInstance(MobEffects.POISON, 1200));
        }
        return sampleEffects;
    }

    @SuppressWarnings("deprecation")
    //? if >= 26.1 {
    private static void sampleSelectedItemName(HudSampleAccessor accessor, GuiGraphicsExtractor graphics) {
    //?} else
    //private static void sampleSelectedItemName(HudSampleAccessor accessor, GuiGraphics graphics) {
        if (sampleItem == null) {
            //? if >= 26.1
            if (!Items.DIAMOND_SWORD.builtInRegistryHolder().areComponentsBound()) return;
            sampleItem = new ItemStack(Items.DIAMOND_SWORD);
        }
        ItemStack item = accessor.oneconfig$lastToolHighlight();
        int timer = accessor.oneconfig$toolHighlightTimer();
        accessor.oneconfig$setLastToolHighlight(sampleItem);
        accessor.oneconfig$setToolHighlightTimer(40);
        try {
            accessor.oneconfig$drawSelectedItemName(graphics);
        } finally {
            accessor.oneconfig$setLastToolHighlight(item);
            accessor.oneconfig$setToolHighlightTimer(timer);
        }
    }

    //? if >= 26.1 {
    private static void sampleTitle(HudSampleAccessor accessor, GuiGraphicsExtractor graphics, DeltaTracker deltaTracker) {
    //?} else
    //private static void sampleTitle(HudSampleAccessor accessor, GuiGraphics graphics, DeltaTracker deltaTracker) {
        Component title = accessor.oneconfig$title();
        Component subtitle = accessor.oneconfig$subtitle();
        int time = accessor.oneconfig$titleTime();
        int fadeIn = accessor.oneconfig$titleFadeIn();
        int stay = accessor.oneconfig$titleStay();
        int fadeOut = accessor.oneconfig$titleFadeOut();
        accessor.oneconfig$setTitle(SAMPLE_TITLE);
        accessor.oneconfig$setSubtitle(SAMPLE_SUBTITLE);
        accessor.oneconfig$setTitleFadeIn(10);
        accessor.oneconfig$setTitleStay(70);
        accessor.oneconfig$setTitleFadeOut(20);
        accessor.oneconfig$setTitleTime(90);
        try {
            //~ if >= 26.4 '(graphics, deltaTracker)' -> '(graphics)'
            accessor.oneconfig$drawTitle(graphics);
        } finally {
            accessor.oneconfig$setTitle(title);
            accessor.oneconfig$setSubtitle(subtitle);
            accessor.oneconfig$setTitleTime(time);
            accessor.oneconfig$setTitleFadeIn(fadeIn);
            accessor.oneconfig$setTitleStay(stay);
            accessor.oneconfig$setTitleFadeOut(fadeOut);
        }
    }

    private static void withSampleChat(ChatComponent chat, int ticks, Runnable draw) {
        List<GuiMessage.Line> lines = ((ChatSampleAccessor) chat).oneconfig$trimmedMessages();
        for (GuiMessage.Line line : lines) {
            if (ticks - line.addedTime() < CHAT_FADE_TICKS) {
                draw.run();
                return;
            }
        }
        if (sampleChatLines.isEmpty() || sampleChatTicks != ticks) {
            List<GuiMessage.Line> sample = new ArrayList<>(SAMPLE_CHAT.size());
            for (Component message : SAMPLE_CHAT) {
                //? if >= 26.1 {
                GuiMessage parent = new GuiMessage(ticks, message, null, GuiMessageSource.SYSTEM_CLIENT, null);
                sample.add(new GuiMessage.Line(parent, message.getVisualOrderText(), true));
                //?} else
                //sample.add(new GuiMessage.Line(ticks, message.getVisualOrderText(), null, true));
            }
            sampleChatLines = sample;
            sampleChatTicks = ticks;
        }
        lines.addAll(0, sampleChatLines);
        try {
            draw.run();
        } finally {
            lines.subList(0, SAMPLE_CHAT.size()).clear();
        }
    }

    //? if >= 26.1 {
    private static void sampleChat(Minecraft minecraft, ChatComponent chat, int ticks, GuiGraphicsExtractor graphics) {
        if (chat.isChatFocused()) return;
        graphics.nextStratum();
        //? if >= 26.4 {
        chat.extractRenderState(graphics, minecraft.font, ticks, ChatComponent.DisplayMode.BACKGROUND, false);
        //?} else
        //chat.extractRenderState(graphics, minecraft.font, ticks, 0, 0, ChatComponent.DisplayMode.BACKGROUND, false);
    }
    //?}
}
//?}
