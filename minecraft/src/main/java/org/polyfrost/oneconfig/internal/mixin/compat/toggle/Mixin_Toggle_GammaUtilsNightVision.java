package org.polyfrost.oneconfig.internal.mixin.compat.toggle;

import org.polyfrost.lint.annotations.AllowInjector;
import org.polyfrost.oneconfig.api.ui.v1.ModToggles;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "io.github.sjouwer.gammautils.config.ModConfig$NightVisionSettings", remap = false)
public class Mixin_Toggle_GammaUtilsNightVision {
    @AllowInjector.CancellableInject(reason = "The mod's body must not run while off, and ToggleHooks can't fit-check a @WrapMethod")
    @Inject(method = {"isEnabled", "isDynamicEnabled"}, at = @At("HEAD"), cancellable = true, require = 0)
    private void oneconfig$force1(CallbackInfoReturnable<Boolean> cir) {
        if (!ModToggles.isEnabled("gammautils")) cir.setReturnValue(false);
    }
}
