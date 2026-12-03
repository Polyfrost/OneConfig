//~ gui_graphics
package org.polyfrost.oneconfig.internal.mixin.compat.blur;

//? if >= 1.21.8 {
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.polyfrost.oneconfig.api.platform.v1.Platform;
import org.polyfrost.oneconfig.internal.OneConfigConfig;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
//? if >= 26.2 {
import net.minecraft.client.gui.Hud;
//?} else
//import net.minecraft.client.gui.Gui;

/** The HUD kept sharp above a menu would otherwise leave the crosshair in the middle of it */
//? if >= 26.2 {
@Mixin(Hud.class)
//?} else
//@Mixin(Gui.class)
public class Mixin_BlurHideCrosshair {
    //~ if >= 26.1 'renderCrosshair' -> 'extractCrosshair'
    @Inject(method = "extractCrosshair", at = @At("HEAD"), cancellable = true)
    private void oneconfig$hideBehindScreen(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker, CallbackInfo ci) {
        if (OneConfigConfig.blurHudCompat && OneConfigConfig.keepHudSharpBehindBlur && Platform.screen().current() != null) ci.cancel();
    }
}
//?}
