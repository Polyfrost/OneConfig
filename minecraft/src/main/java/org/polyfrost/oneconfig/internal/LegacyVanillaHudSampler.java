package org.polyfrost.oneconfig.internal;

//? if = 1.8.9 {
/*import com.mojang.blaze3d.platform.GlStateManager;
import java.nio.FloatBuffer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.BossBar;
import net.minecraft.client.gui.ChatMessage;
import net.minecraft.client.gui.GameGui;
import net.minecraft.client.gui.GuiElement;
import net.minecraft.client.gui.chat.ChatGui;
import net.minecraft.client.render.TextRenderer;
import net.minecraft.client.render.Window;
import net.minecraft.resource.Identifier;
import net.minecraft.scoreboard.criterion.ScoreboardCriterion;
import net.minecraft.text.LiteralText;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.Scoreboard;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;
import org.polyfrost.oneconfig.api.hud.v1.HudManager;
import org.polyfrost.oneconfig.api.ui.v1.platform.VanillaHudElement;
import org.polyfrost.oneconfig.api.ui.v1.platform.VanillaHudHooks;
import org.polyfrost.oneconfig.internal.mixin.render.ChatSampleAccessor;
import org.polyfrost.oneconfig.internal.mixin.render.LegacyHudSampleAccessor;
import org.polyfrost.oneconfig.internal.ui.hud.VanillaHudFootprint;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class LegacyVanillaHudSampler {
    private static final Logger LOGGER = LoggerFactory.getLogger("OneConfig/LegacyVanillaHudSampler");
    private static final int SAMPLE_INTERVAL = 10;
    private static final int SIDEBAR_LINES = 6;
    private static final int MAX_INLINE_RECTS = 256;
    private static final FloatBuffer MODELVIEW = BufferUtils.createFloatBuffer(16);
    private static final Identifier WIDGETS = new Identifier("textures/gui/widgets.png");
    private static final int CHAT_FADE_TICKS = 200;
    private static final String[] SAMPLE_CHAT = {"Chat message 1", "Chat message 2", "Chat message 3"};

    private static int frame;
    private static Objective sampleObjective;
    private static boolean warned;
    private static List<ChatMessage> sampleChatLines = Collections.emptyList();
    private static int sampleChatTicks;

    private static boolean inlineArmed;
    private static boolean inlineRecording;
    private static float[] inlineRects = new float[32 * 4];
    private static int inlineCount;

    private static boolean actionBarFaked;
    private static String savedOverlayMessage;
    private static int savedOverlayCooldown;
    private static boolean savedOverlayTinted;

    private LegacyVanillaHudSampler() {
    }

    public static boolean isMeasuring() {
        return inlineRecording || VanillaHudFootprint.isCapturing() && HudManager.INSTANCE.isEditorOpen();
    }

    public static boolean record(float x1, float y1, float x2, float y2) {
        FloatBuffer m = MODELVIEW;
        m.clear();
        GL11.glGetFloatv(GL11.GL_MODELVIEW_MATRIX, m);
        float a = m.get(0), b = m.get(1), c = m.get(4), d = m.get(5), tx = m.get(12), ty = m.get(13);
        float ax = a * x1 + c * y1 + tx, ay = b * x1 + d * y1 + ty;
        float bx = a * x2 + c * y1 + tx, by = b * x2 + d * y1 + ty;
        float cx = a * x1 + c * y2 + tx, cy = b * x1 + d * y2 + ty;
        float dx = a * x2 + c * y2 + tx, dy = b * x2 + d * y2 + ty;
        float left = Math.min(Math.min(ax, bx), Math.min(cx, dx));
        float top = Math.min(Math.min(ay, by), Math.min(cy, dy));
        float right = Math.max(Math.max(ax, bx), Math.max(cx, dx));
        float bottom = Math.max(Math.max(ay, by), Math.max(cy, dy));
        if (inlineRecording) {
            storeInline(left, top, right, bottom);
            return true;
        }
        VanillaHudFootprint.add(left, top, right, bottom);
        return VanillaHudFootprint.isSampling();
    }

    private static void storeInline(float left, float top, float right, float bottom) {
        if (inlineCount >= MAX_INLINE_RECTS) return;
        int i = inlineCount * 4;
        if (i + 4 > inlineRects.length) inlineRects = Arrays.copyOf(inlineRects, inlineRects.length * 2);
        inlineRects[i] = left;
        inlineRects[i + 1] = top;
        inlineRects[i + 2] = right;
        inlineRects[i + 3] = bottom;
        inlineCount++;
    }

    public static void beginInlineActionBar(Object gameGui) {
        LegacyHudSampleAccessor accessor = (LegacyHudSampleAccessor) gameGui;
        restoreInline(accessor);
        inlineCount = 0;
        inlineArmed = HudManager.INSTANCE.isEditorOpen() && frame % SAMPLE_INTERVAL == 0;
        if (!inlineArmed || accessor.oneconfig$overlayMessageCooldown() > 0) return;
        savedOverlayMessage = accessor.oneconfig$overlayMessage();
        savedOverlayCooldown = accessor.oneconfig$overlayMessageCooldown();
        savedOverlayTinted = accessor.oneconfig$overlayMessageTinted();
        accessor.oneconfig$setOverlayMessage("Action bar message");
        accessor.oneconfig$setOverlayMessageCooldown(60);
        accessor.oneconfig$setOverlayMessageTinted(false);
        actionBarFaked = true;
        inlineRecording = true;
        HudManager.isSamplingVanilla = true;
    }

    public static void endInlineActionBar(Object gameGui) {
        restoreActionBar((LegacyHudSampleAccessor) gameGui);
        inlineRecording = false;
        HudManager.isSamplingVanilla = false;
    }

    public static void endInline(Object gameGui) {
        restoreInline((LegacyHudSampleAccessor) gameGui);
    }

    private static void restoreInline(LegacyHudSampleAccessor accessor) {
        inlineRecording = false;
        HudManager.isSamplingVanilla = false;
        restoreActionBar(accessor);
    }

    private static void restoreActionBar(LegacyHudSampleAccessor accessor) {
        if (!actionBarFaked) return;
        actionBarFaked = false;
        accessor.oneconfig$setOverlayMessage(savedOverlayMessage);
        accessor.oneconfig$setOverlayMessageCooldown(savedOverlayCooldown);
        accessor.oneconfig$setOverlayMessageTinted(savedOverlayTinted);
        savedOverlayMessage = null;
    }

    public static void sample(Object gameGui) {
        if (!HudManager.INSTANCE.isEditorOpen()) {
            inlineCount = 0;
            VanillaHudFootprint.clearSamples();
            return;
        }
        if (frame++ % SAMPLE_INTERVAL != 0) return;
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null || minecraft.player == null || !(gameGui instanceof LegacyHudSampleAccessor)) return;
        final LegacyHudSampleAccessor accessor = (LegacyHudSampleAccessor) gameGui;
        restoreInline(accessor);
        VanillaHudFootprint.begin(true);
        HudManager.isSamplingVanilla = true;
        try {
            if (inlineArmed) {
                for (int k = 0; k < inlineCount; k++) {
                    int i = k * 4;
                    VanillaHudFootprint.add(inlineRects[i], inlineRects[i + 1], inlineRects[i + 2], inlineRects[i + 3]);
                }
            }
            run(() -> sampleBossBar(accessor));
            run(() -> sampleSidebar(accessor, minecraft));
        } finally {
            HudManager.isSamplingVanilla = false;
            inlineArmed = false;
            inlineCount = 0;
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

    private static void sampleBossBar(LegacyHudSampleAccessor accessor) {
        String name = BossBar.name;
        float health = BossBar.health;
        int timer = BossBar.timer;
        if (name != null && timer > 0) return;
        BossBar.name = "Boss bar";
        BossBar.health = 1f;
        BossBar.timer = 100;
        try {
            accessor.oneconfig$renderBossBars();
        } finally {
            BossBar.name = name;
            BossBar.health = health;
            BossBar.timer = timer;
        }
    }

    private static void sampleSidebar(LegacyHudSampleAccessor accessor, Minecraft minecraft) {
        Scoreboard scoreboard = minecraft.level.getScoreboard();
        if (scoreboard.getDisplayObjective(1) != null) return;
        PlayerTeam team = scoreboard.getTeamOfMember(minecraft.player.getName());
        if (team != null) {
            int color = team.getColor().getId();
            if (color >= 0 && scoreboard.getDisplayObjective(3 + color) != null) return;
        }
        accessor.oneconfig$renderScoreboardObjective(sampleObjective(), new Window(minecraft));
    }

    public static void drawOffWorld() {
        Minecraft minecraft = Minecraft.getInstance();
        if (!(minecraft.gui instanceof LegacyHudSampleAccessor)) return;
        final LegacyHudSampleAccessor accessor = (LegacyHudSampleAccessor) minecraft.gui;
        final GameGui gui = minecraft.gui;
        final Window window = new Window(minecraft);
        final int width = window.getWidth();
        final int height = window.getHeight();
        VanillaHudFootprint.begin();
        try {
            GlStateManager.enableBlend();
            GlStateManager.color4f(1f, 1f, 1f, 1f);
            run(() -> drawStatusBars(minecraft, gui, width, height));
            run(() -> {
                minecraft.getTextureManager().bind(GuiElement.ICONS_LOCATION);
                sampleBossBar(accessor);
            });
            run(() -> VanillaHudHooks.preview(VanillaHudElement.SCOREBOARD, null, () -> accessor.oneconfig$renderScoreboardObjective(sampleObjective(), window)));
            run(() -> drawTexts(minecraft.font, width, height));
            run(() -> {
                GlStateManager.pushMatrix();
                GlStateManager.translatef(0f, height - 48f, 0f);
                try {
                    drawChat(gui);
                } finally {
                    GlStateManager.popMatrix();
                }
            });
        } finally {
            GlStateManager.color4f(1f, 1f, 1f, 1f);
            VanillaHudFootprint.end(width, height);
        }
    }

    private static void drawChat(GameGui gui) {
        ChatGui chat = gui.getChat();
        int ticks = gui.getTicks();
        List<ChatMessage> lines = ((ChatSampleAccessor) chat).oneconfig$trimmedMessages();
        for (ChatMessage line : lines) {
            if (ticks - line.getTimeOfCreation() < CHAT_FADE_TICKS) {
                chat.render(ticks);
                return;
            }
        }
        if (sampleChatLines.isEmpty() || sampleChatTicks != ticks) {
            List<ChatMessage> sample = new ArrayList<>(SAMPLE_CHAT.length);
            for (int i = SAMPLE_CHAT.length - 1; i >= 0; i--) {
                sample.add(new ChatMessage(ticks, new LiteralText(SAMPLE_CHAT[i]), 0));
            }
            sampleChatLines = sample;
            sampleChatTicks = ticks;
        }
        lines.addAll(0, sampleChatLines);
        try {
            chat.render(ticks);
        } finally {
            lines.subList(0, SAMPLE_CHAT.length).clear();
        }
    }

    private static void drawStatusBars(Minecraft minecraft, GameGui gui, int width, int height) {
        int left = width / 2 - 91;
        VanillaHudHooks.preview(VanillaHudElement.HOTBAR, null, () -> {
            minecraft.getTextureManager().bind(WIDGETS);
            gui.drawTexture(left, height - 22, 0, 0, 182, 22);
            gui.drawTexture(left - 1, height - 23, 0, 22, 24, 22);
        });
        VanillaHudHooks.preview(VanillaHudElement.EXPERIENCE, null, () -> {
            minecraft.getTextureManager().bind(GuiElement.ICONS_LOCATION);
            gui.drawTexture(left, height - 29, 0, 64, 182, 5);
        });
        int statsY = height - 39;
        VanillaHudHooks.preview(VanillaHudElement.HEALTH, null, () -> {
            minecraft.getTextureManager().bind(GuiElement.ICONS_LOCATION);
            for (int i = 0; i < 10; i++) {
                gui.drawTexture(left + i * 8, statsY, 16, 0, 9, 9);
                gui.drawTexture(left + i * 8, statsY, 52, 0, 9, 9);
            }
        });
        VanillaHudHooks.preview(VanillaHudElement.FOOD, null, () -> {
            minecraft.getTextureManager().bind(GuiElement.ICONS_LOCATION);
            for (int i = 0; i < 10; i++) {
                int foodX = width / 2 + 91 - i * 8 - 9;
                gui.drawTexture(foodX, statsY, 16, 27, 9, 9);
                gui.drawTexture(foodX, statsY, 52, 27, 9, 9);
            }
        });
        minecraft.getTextureManager().bind(GuiElement.ICONS_LOCATION);
        VanillaHudHooks.Claim crosshair = VanillaHudHooks.INSTANCE.top(VanillaHudElement.CROSSHAIR);
        if (crosshair != null && crosshair.getIntercept() == null) return;
        GlStateManager.blendFuncSeparate(775, 769, 1, 0);
        gui.drawTexture(width / 2 - 7, height / 2 - 7, 0, 0, 16, 16);
        GlStateManager.blendFuncSeparate(770, 771, 1, 0);
    }

    private static void drawTexts(TextRenderer font, int width, int height) {
        VanillaHudHooks.preview(VanillaHudElement.HELD_ITEM_NAME, null, () -> {
            String item = "Diamond Sword";
            font.draw(item, (width - font.width(item)) / 2f, height - 59f, 0xFFFFFFFF, true);
        });
        VanillaHudHooks.preview(VanillaHudElement.ACTION_BAR, null, () -> {
            String message = "Action bar message";
            GlStateManager.pushMatrix();
            GlStateManager.translatef(width / 2f, height - 68f, 0f);
            font.draw(message, -font.width(message) / 2f, -4f, 0xFFFFFFFF, false);
            GlStateManager.popMatrix();
        });
        VanillaHudHooks.preview(VanillaHudElement.TITLE, null, () -> drawTitle(font, width, height));
    }

    private static void drawTitle(TextRenderer font, int width, int height) {
        String title = "Title";
        String subtitle = "Subtitle";
        GlStateManager.pushMatrix();
        GlStateManager.translatef(width / 2f, height / 2f, 0f);
        GlStateManager.pushMatrix();
        GlStateManager.scalef(4f, 4f, 4f);
        font.draw(title, -font.width(title) / 2f, -10f, 0xFFFFFFFF, true);
        GlStateManager.popMatrix();
        GlStateManager.pushMatrix();
        GlStateManager.scalef(2f, 2f, 2f);
        font.draw(subtitle, -font.width(subtitle) / 2f, 5f, 0xFFFFFFFF, true);
        GlStateManager.popMatrix();
        GlStateManager.popMatrix();
    }

    private static Objective sampleObjective() {
        if (sampleObjective != null) return sampleObjective;
        Scoreboard scoreboard = new Scoreboard();
        Objective objective = scoreboard.createObjective("oneconfig_sample", ScoreboardCriterion.DUMMY);
        objective.setDisplayName("Scoreboard");
        for (int i = 1; i <= SIDEBAR_LINES; i++) {
            scoreboard.getScore("Scoreboard line " + i, objective).set(SIDEBAR_LINES - i);
        }
        sampleObjective = objective;
        return objective;
    }
}
*///?}
