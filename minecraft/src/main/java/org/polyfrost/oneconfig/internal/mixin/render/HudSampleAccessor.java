package org.polyfrost.oneconfig.internal.mixin.render;

//? if > 1.8.9 {
//? if < 26.4
//import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.components.BossHealthOverlay;
//? if < 1.21.11
//import net.minecraft.client.gui.components.SubtitleOverlay;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.scores.Objective;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

//? if >= 26.2 {
import net.minecraft.client.gui.Hud;
//?} else {
/*import net.minecraft.client.gui.Gui;
*///?}
//? if >= 26.1 {
import net.minecraft.client.gui.GuiGraphicsExtractor;
//?} else {
/*import net.minecraft.client.gui.GuiGraphics;
*///?}

//? if >= 26.2 {
@Mixin(Hud.class)
//?} else
//@Mixin(Gui.class)
public interface HudSampleAccessor {
    @Accessor("bossOverlay")
    BossHealthOverlay oneconfig$bossOverlay();

    @Accessor("overlayMessageString")
    Component oneconfig$overlayMessage();

    @Accessor("overlayMessageString")
    void oneconfig$setOverlayMessage(Component message);

    @Accessor("overlayMessageTime")
    int oneconfig$overlayMessageTime();

    @Accessor("overlayMessageTime")
    void oneconfig$setOverlayMessageTime(int time);

    @Accessor("animateOverlayMessageColor")
    boolean oneconfig$animateOverlayMessage();

    @Accessor("animateOverlayMessageColor")
    void oneconfig$setAnimateOverlayMessage(boolean animate);

    @Accessor("title")
    Component oneconfig$title();

    @Accessor("title")
    void oneconfig$setTitle(Component title);

    @Accessor("subtitle")
    Component oneconfig$subtitle();

    @Accessor("subtitle")
    void oneconfig$setSubtitle(Component subtitle);

    @Accessor("titleTime")
    int oneconfig$titleTime();

    @Accessor("titleTime")
    void oneconfig$setTitleTime(int time);

    @Accessor("titleFadeInTime")
    int oneconfig$titleFadeIn();

    @Accessor("titleFadeInTime")
    void oneconfig$setTitleFadeIn(int time);

    @Accessor("titleStayTime")
    int oneconfig$titleStay();

    @Accessor("titleStayTime")
    void oneconfig$setTitleStay(int time);

    @Accessor("titleFadeOutTime")
    int oneconfig$titleFadeOut();

    @Accessor("titleFadeOutTime")
    void oneconfig$setTitleFadeOut(int time);

    //? if >= 26.1 {
    @Invoker("extractBossOverlay")
    //~ if >= 26.4 'graphics, DeltaTracker deltaTracker)' -> 'graphics)'
    void oneconfig$drawBossOverlay(GuiGraphicsExtractor graphics);

    @Invoker("extractOverlayMessage")
    //~ if >= 26.4 'graphics, DeltaTracker deltaTracker)' -> 'graphics)'
    void oneconfig$drawOverlayMessage(GuiGraphicsExtractor graphics);

    @Invoker("extractTitle")
    //~ if >= 26.4 'graphics, DeltaTracker deltaTracker)' -> 'graphics)'
    void oneconfig$drawTitle(GuiGraphicsExtractor graphics);

    @Invoker("displayScoreboardSidebar")
    void oneconfig$drawSidebar(GuiGraphicsExtractor graphics, Objective objective);
    //?} else {
    /*//? if >= 1.21.8 {
    @Invoker("renderBossOverlay")
    void oneconfig$drawBossOverlay(GuiGraphics graphics, DeltaTracker deltaTracker);
    //?}

    @Invoker("renderOverlayMessage")
    void oneconfig$drawOverlayMessage(GuiGraphics graphics, DeltaTracker deltaTracker);

    @Invoker("renderTitle")
    void oneconfig$drawTitle(GuiGraphics graphics, DeltaTracker deltaTracker);

    @Invoker("displayScoreboardSidebar")
    void oneconfig$drawSidebar(GuiGraphics graphics, Objective objective);
    *///?}

    @Accessor("lastToolHighlight")
    ItemStack oneconfig$lastToolHighlight();

    @Accessor("lastToolHighlight")
    void oneconfig$setLastToolHighlight(ItemStack stack);

    @Accessor("toolHighlightTimer")
    int oneconfig$toolHighlightTimer();

    @Accessor("toolHighlightTimer")
    void oneconfig$setToolHighlightTimer(int timer);

    //? if >= 26.1 {
    @Invoker("extractEffects")
    //~ if >= 26.4 'graphics, DeltaTracker deltaTracker)' -> 'graphics)'
    void oneconfig$drawEffects(GuiGraphicsExtractor graphics);

    @Invoker("extractSelectedItemName")
    void oneconfig$drawSelectedItemName(GuiGraphicsExtractor graphics);

    @Invoker("extractScoreboardSidebar")
    //~ if >= 26.4 'graphics, DeltaTracker deltaTracker)' -> 'graphics)'
    void oneconfig$drawScoreboard(GuiGraphicsExtractor graphics);

    @Invoker("extractSubtitleOverlay")
    void oneconfig$drawSubtitles(GuiGraphicsExtractor graphics, boolean deferRendering);
    //?} else {
    /*@Invoker("renderEffects")
    void oneconfig$drawEffects(GuiGraphics graphics, DeltaTracker deltaTracker);

    @Invoker("renderSelectedItemName")
    void oneconfig$drawSelectedItemName(GuiGraphics graphics);

    @Invoker("renderScoreboardSidebar")
    void oneconfig$drawScoreboard(GuiGraphics graphics, DeltaTracker deltaTracker);

    //? if >= 1.21.11 {
    @Invoker("renderSubtitleOverlay")
    void oneconfig$drawSubtitles(GuiGraphics graphics, boolean deferRendering);
    //?} else {
    /^@Accessor("subtitleOverlay")
    SubtitleOverlay oneconfig$subtitleOverlay();

    @Invoker("renderChat")
    void oneconfig$drawChat(GuiGraphics graphics, DeltaTracker deltaTracker);
    ^///?}
    *///?}

    //? if >= 26.1 && < 26.4 {
    /*@Invoker("extractTabList")
    void oneconfig$drawTabList(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker);
    *///?} else if < 26.1 {
    /*@Invoker("renderTabList")
    void oneconfig$drawTabList(GuiGraphics graphics, DeltaTracker deltaTracker);
    *///?}
}
//?}
