package org.polyfrost.oneconfig.internal.mixin.compat.toggle;

import com.llamalad7.mixinextras.sugar.Local;
import org.polyfrost.lint.annotations.AllowInjector;
import org.polyfrost.oneconfig.api.toggle.v1.ModToggle;
import org.polyfrost.oneconfig.api.ui.v1.ModToggles;
import org.polyfrost.oneconfig.internal.compat.toggle.ModGates;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "dev.isxander.zoomify.Zoomify", remap = false)
public class Mixin_Toggle_Zoomify {
    @Unique
    private static final ModToggle oneconfig$toggle = ModToggles.handle("zoomify");

    @AllowInjector.CancellableInject(reason = "ToggleHooks only fit-checks @Inject and @ModifyReturnValue hooks against the installed mod")
    @Inject(method = "tick", at = @At("HEAD"), cancellable = true, require = 0)
    private void oneconfig$stopZooming(CallbackInfo ci) {
        if (oneconfig$toggle.isEnabled()) return;
        ModGates.resetZoomify();
        ci.cancel();
    }

    @AllowInjector.CancellableInject(reason = "The mod's body must not run while off, and ToggleHooks can't fit-check a @WrapMethod")
    @Inject(method = "getZoomDivisor", at = @At("HEAD"), cancellable = true, require = 0)
    private static void oneconfig$noZoom(CallbackInfoReturnable<Float> cir) {
        if (!oneconfig$toggle.isEnabled()) cir.setReturnValue(1.0F);
    }

    @AllowInjector.CancellableInject(reason = "The mod's body must not run while off, and ToggleHooks can't fit-check a @WrapMethod")
    @Inject(method = "shouldRenderOverlay", at = @At("HEAD"), cancellable = true, require = 0)
    private static void oneconfig$vanillaSpyglass(CallbackInfoReturnable<Boolean> cir, @Local(argsOnly = true) boolean scoping) {
        if (!oneconfig$toggle.isEnabled()) cir.setReturnValue(scoping);
    }
}
