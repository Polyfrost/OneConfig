//~ gui_graphics
package org.polyfrost.oneconfig.internal.mixin.events;

import org.polyfrost.oneconfig.api.hud.v1.HudManager;
//? if = 1.8.9 {
/*import org.polyfrost.oneconfig.api.ui.v1.platform.HudFrameHooks;
import org.polyfrost.oneconfig.internal.LegacyVanillaHudSampler;
import org.polyfrost.oneconfig.internal.OneConfig;
*///?}
import org.polyfrost.oneconfig.internal.ui.hud.VanillaHudFootprint;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

//? if >= 26.2 {
import net.minecraft.client.gui.Hud;
//?}

//? if > 1.8.9 {
//? if < 26.4
//import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.GuiGraphicsExtractor;
//?}

//? if < 26.2 && > 1.8.9 {
/*import net.minecraft.client.gui.Gui;
*///?}

//? if = 1.8.9 {
/*import net.minecraft.client.gui.GameGui;
*///?}

//? if >= 26.2 {
@Mixin(Hud.class)
//?} elif > 1.8.9 {
/*@Mixin(Gui.class)
*///?} else
//@Mixin(GameGui.class)
public class Mixin_HudRenderEvent {

    //~ if >= 26.1 'render' -> 'extractRenderState'
    @Inject(method = "extractRenderState", at = @At("HEAD"), cancellable = true)
    //~ if = 1.8.9 '(GuiGraphicsExtractor ctx, DeltaTracker deltaTracker' -> '(float partialTicks'
    private void hideForMenu(GuiGraphicsExtractor ctx, DeltaTracker deltaTracker, CallbackInfo ci) {
        if (!HudManager.isHiddenByMenu()) return;
        //? if = 1.8.9
        //OneConfig.render();
        ci.cancel();
    }

    //~ if >= 26.1 'render' -> 'extractRenderState'
    @Inject(method = "extractRenderState", at = @At("HEAD"))
    private void beginVanillaFootprint(
            //? if > 1.8.9 {
            GuiGraphicsExtractor ctx,
            //? if < 26.4
            //DeltaTracker deltaTracker,
            //?} else
            //float partialTicks,
            CallbackInfo ci
    ) {
        //? if = 1.8.9 {
        /*HudFrameHooks.beginFrame(partialTicks);
        OneConfig.prepareHud();
        *///?}
        if (HudManager.INSTANCE.isEditorOpen()) VanillaHudFootprint.begin();
    }

    //~ if >= 26.1 'render' -> 'extractRenderState'
    @Inject(method = "extractRenderState", at = @At("TAIL"))
    //~ if = 1.8.9 '(GuiGraphics ctx, DeltaTracker deltaTracker' -> '(float partialTicks'
    private void renderHudCallback(
            //? if > 1.8.9 {
            GuiGraphicsExtractor ctx,
            //? if < 26.4
            //DeltaTracker deltaTracker,
            //?} else
            //float partialTicks,
            CallbackInfo ci
    ) {
        VanillaHudFootprint.end(HudManager.guiScreenWidth, HudManager.guiScreenHeight);
        // newer versions submit from Mixin_HudBelowChat or Mixin_HudPrepareEvent, after HUD caching mods like Gnetum composite their output
        //? if = 1.8.9 {
        /*LegacyVanillaHudSampler.sample(this);
        OneConfig.submitHudAfterVanilla();
        *///?}
    }

}
