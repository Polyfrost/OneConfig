package org.polyfrost.oneconfig.internal.mixin.compat.toggle;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import org.polyfrost.lint.annotations.AllowInjector;

import org.polyfrost.oneconfig.api.toggle.v1.ModToggle;
import org.polyfrost.oneconfig.api.ui.v1.ModToggles;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "io.github.sjouwer.gammautils.config.ModConfig$GammaSettings", remap = false)
public class Mixin_Toggle_GammaUtilsGamma {
    @Unique
    private static final ModToggle oneconfig$toggle = ModToggles.handle("gammautils");

    @AllowInjector(reason = "The mod's own method body must not run while it is switched off, which rules out @ModifyReturnValue, and ToggleHooks only fit-checks @Inject and @ModifyReturnValue hooks, so a @WrapMethod would go onto the installed build unchecked.")
    @Inject(method = {"isDynamicEnabled", "isStatusEffectEnabled"}, at = @At("HEAD"), cancellable = true, require = 0)
    private void oneconfig$force1(CallbackInfoReturnable<Boolean> cir) {
        if (!oneconfig$toggle.isEnabled()) cir.setReturnValue(false);
    }

    @ModifyReturnValue(method = "getValue", at = @At("RETURN"), require = 0)
    private double oneconfig$vanillaRange(double original) {
        if (oneconfig$toggle.isEnabled()) return original;
        return Math.max(0.0, Math.min(1.0, original));
    }
}
