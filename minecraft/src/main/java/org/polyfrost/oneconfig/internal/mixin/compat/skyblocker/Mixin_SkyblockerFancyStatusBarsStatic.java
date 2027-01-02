package org.polyfrost.oneconfig.internal.mixin.compat.skyblocker;

//? if skyblocker_compat {
/*import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import de.hysky.skyblocker.skyblock.fancybars.FancyStatusBars;
import de.hysky.skyblocker.skyblock.fancybars.StatusBar;
import dev.kikugie.fletching_table.mixin.MixinIgnore;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.polyfrost.oneconfig.internal.compat.SkyblockerCompat;
import org.polyfrost.oneconfig.internal.ui.hud.CompatOverlayRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// OneConfigMixinInit picks the one of these that fits the installed Skyblocker
@MixinIgnore
@Pseudo
@Mixin(FancyStatusBars.class)
public class Mixin_SkyblockerFancyStatusBarsStatic {

    @Inject(method = "init", at = @At("TAIL"), require = 0, expect = 0)
    private static void oneconfig$registerHudCompat(CallbackInfo ci) {
        SkyblockerCompat.initialize();
    }

    @Inject(method = "extractRenderState", at = @At("HEAD"), cancellable = true, require = 0, expect = 0)
    private static void oneconfig$suppressWhileEditing(CallbackInfoReturnable<Boolean> cir) {
        if (CompatOverlayRenderer.oneConfigScreenOpen() && !SkyblockerCompat.isRedrawing() && SkyblockerCompat.isActive()) {
            cir.setReturnValue(false);
        }
    }

    // only the drawing is skipped, since the method goes on to update what the bars show and where they are
    @WrapWithCondition(
            method = "extractRenderState",
            at = {
                    @At(value = "INVOKE", target = "Lde/hysky/skyblocker/skyblock/fancybars/StatusBar;extractBar(Lnet/minecraft/client/gui/GuiGraphicsExtractor;)V"),
                    @At(value = "INVOKE", target = "Lde/hysky/skyblocker/skyblock/fancybars/StatusBar;extractText(Lnet/minecraft/client/gui/GuiGraphicsExtractor;)V")
            },
            require = 0,
            expect = 0
    )
    private static boolean oneconfig$skipLeftOutBars(StatusBar bar, GuiGraphicsExtractor graphics) {
        return !SkyblockerCompat.isLeftOut(bar);
    }
}
*///? }
