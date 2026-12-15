package org.polyfrost.oneconfig.internal.mixin.compat.toggle;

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
@Mixin(targets = "eu.midnightdust.blur.animations.AbstractAnimationHandler", remap = false)
public class Mixin_Toggle_BlurAnimation {
    @Unique
    private static final ModToggle oneconfig$toggle = ModToggles.handle("blur");

    @AllowInjector(reason = "The mod's own method body must not run while it is switched off, which rules out @ModifyReturnValue, and ToggleHooks only fit-checks @Inject and @ModifyReturnValue hooks, so a @WrapMethod would go onto the installed build unchecked.")
    @Inject(method = "getCurrentValue", at = @At("HEAD"), cancellable = true, require = 0)
    private void oneconfig$fullRadius(CallbackInfoReturnable<Float> cir) {
        if (oneconfig$toggle.isEnabled()) return;
        if (((Object) this).getClass().getName().endsWith("BlurRadiusAnimationHandler")) cir.setReturnValue(1.0F);
    }
}
