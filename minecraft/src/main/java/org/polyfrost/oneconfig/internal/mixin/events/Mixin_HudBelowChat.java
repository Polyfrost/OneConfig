package org.polyfrost.oneconfig.internal.mixin.events;

import org.polyfrost.oneconfig.internal.OneConfig;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

//? if > 1.8.9 && < 26.4 {
/*import net.minecraft.client.DeltaTracker;
*///?} elif = 1.8.9 {
/*import org.spongepowered.asm.mixin.injection.Slice;
*///?}

//? if >= 26.1 {
import net.minecraft.client.gui.GuiGraphicsExtractor;
//?} elif > 1.8.9 {
/*import net.minecraft.client.gui.GuiGraphics;
*///?}

//? if >= 26.2 {
import net.minecraft.client.gui.Hud;
//?} elif > 1.8.9 {
/*import net.minecraft.client.gui.Gui;
*///?} else {
/*import net.minecraft.client.gui.GameGui;
*///?}

//? if >= 26.2 {
@Mixin(Hud.class)
//?} elif > 1.8.9 {
/*@Mixin(Gui.class)
*///?} else
//@Mixin(GameGui.class)
public class Mixin_HudBelowChat {
    //? if >= 26.4 {
    @Inject(method = "extractRenderState", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/Hud;extractChat(Lnet/minecraft/client/gui/GuiGraphicsExtractor;)V"))
    private void oneconfig$submitHudBelowChat(GuiGraphicsExtractor graphics, CallbackInfo ci) {
        OneConfig.submitHudBelowChat(graphics);
    }
    //?} elif >= 26.2 {
    /*@Inject(method = "extractRenderState", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/Hud;extractChat(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/client/DeltaTracker;)V"))
    private void oneconfig$submitHudBelowChat(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker, CallbackInfo ci) {
        OneConfig.submitHudBelowChat(graphics);
    }
    *///?} elif >= 26.1 {
    /*@Inject(method = "extractRenderState", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/Gui;extractChat(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/client/DeltaTracker;)V"))
    private void oneconfig$submitHudBelowChat(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker, CallbackInfo ci) {
        OneConfig.submitHudBelowChat(graphics);
    }
    *///?} elif >= 1.21.8 {
    /*@Inject(method = "render", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/Gui;renderChat(Lnet/minecraft/client/gui/GuiGraphics;Lnet/minecraft/client/DeltaTracker;)V"))
    private void oneconfig$submitHudBelowChat(GuiGraphics graphics, DeltaTracker deltaTracker, CallbackInfo ci) {
        OneConfig.submitHudBelowChat(graphics);
    }
    *///?} elif > 1.8.9 {
    /*@Inject(method = "renderChat", at = @At("HEAD"))
    private void oneconfig$submitHudBelowChat(GuiGraphics graphics, DeltaTracker deltaTracker, CallbackInfo ci) {
        OneConfig.submitHudBelowChat(graphics);
    }
    *///?} else {
    /*@Inject(
            method = "render(F)V",
            slice = @Slice(
                    from = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GameGui;renderScoreboardObjective(Lnet/minecraft/world/scores/Objective;Lnet/minecraft/client/render/Window;)V"),
                    to = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/chat/ChatGui;render(I)V")
            ),
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/platform/GlStateManager;pushMatrix()V", ordinal = 0)
    )
    private void oneconfig$submitHudBelowChat(float tickDelta, CallbackInfo ci) {
        OneConfig.renderBelowChat();
    }
    *///?}
}
