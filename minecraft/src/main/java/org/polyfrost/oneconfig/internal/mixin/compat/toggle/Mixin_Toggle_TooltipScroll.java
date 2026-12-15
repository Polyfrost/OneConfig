package org.polyfrost.oneconfig.internal.mixin.compat.toggle;

import org.polyfrost.lint.annotations.AllowInjector;

import org.polyfrost.oneconfig.api.toggle.v1.ModToggle;
import org.polyfrost.oneconfig.api.ui.v1.ModToggles;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "com.provismet.tooltipscroll.ScrollTracker", remap = false)
public class Mixin_Toggle_TooltipScroll {
    @Unique
    private static final ModToggle oneconfig$toggle = ModToggles.handle("tooltipscroll");

    @AllowInjector(reason = "ToggleHooks only fit-checks @Inject and @ModifyReturnValue hooks against the installed build of the mod, so a @WrapMethod here would skip the check that keeps a mismatched build from failing its whole target class.")
    @Inject(method = {"update", "alignToTop"}, at = @At("HEAD"), cancellable = true, require = 0)
    private static void oneconfig$skip1(CallbackInfo ci) {
        if (!oneconfig$toggle.isEnabled()) ci.cancel();
    }

    @AllowInjector(reason = "The mod's own method body must not run while it is switched off, which rules out @ModifyReturnValue, and ToggleHooks only fit-checks @Inject and @ModifyReturnValue hooks, so a @WrapMethod would go onto the installed build unchecked.")
    @Inject(method = {"getXOffset", "getYOffset"}, at = @At("HEAD"), cancellable = true, require = 0)
    private static void oneconfig$noOffset(CallbackInfoReturnable<Integer> cir) {
        if (!oneconfig$toggle.isEnabled()) cir.setReturnValue(0);
    }

    @AllowInjector(reason = "The mod's own method body must not run while it is switched off, which rules out @ModifyReturnValue, and ToggleHooks only fit-checks @Inject and @ModifyReturnValue hooks, so a @WrapMethod would go onto the installed build unchecked.")
    @Inject(method = "hasMoved", at = @At("HEAD"), cancellable = true, require = 0)
    private static void oneconfig$leaveTooltipInPlace(CallbackInfoReturnable<Boolean> cir) {
        if (!oneconfig$toggle.isEnabled()) cir.setReturnValue(true);
    }
}
