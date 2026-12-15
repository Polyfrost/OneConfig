package org.polyfrost.oneconfig.internal.mixin.compat.toggle;

import org.polyfrost.lint.annotations.AllowInjector;

import org.polyfrost.oneconfig.api.toggle.v1.ModToggle;
import org.polyfrost.oneconfig.api.ui.v1.ModToggles;
import org.polyfrost.oneconfig.internal.compat.toggle.ModGates;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "dev.lambdaurora.lambdynlights.DynamicLightsConfig", remap = false)
public class Mixin_Toggle_LambDynamicLights {
    @Unique
    private static final ModToggle oneconfig$toggle = ModToggles.handle("lambdynlights");

    @AllowInjector(reason = "The mod's own method body must not run while it is switched off, which rules out @ModifyReturnValue, and ToggleHooks only fit-checks @Inject and @ModifyReturnValue hooks, so a @WrapMethod would go onto the installed build unchecked.")
    @Inject(method = "getDynamicLightsMode", at = @At("HEAD"), cancellable = true, require = 0)
    private void oneconfig$off(CallbackInfoReturnable<Object> cir) {
        if (oneconfig$toggle.isEnabled()) return;
        Object off = ModGates.enumConstant("dev.lambdaurora.lambdynlights.DynamicLightsMode", "OFF");
        if (off != null) cir.setReturnValue(off);
    }
}
