package org.polyfrost.oneconfig.internal.mixin.compat.toggle;

import org.polyfrost.lint.annotations.AllowInjector;

import org.polyfrost.oneconfig.api.ui.v1.ModToggles;
import org.polyfrost.oneconfig.internal.compat.toggle.ModGates;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(
    targets = {"dev.isxander.controlify.Controlify", "dev.isxander.controlify.impl.Controlify"},
    remap = false
)
public class Mixin_Toggle_Controlify {

    @AllowInjector(reason = "ToggleHooks only fit-checks @Inject and @ModifyReturnValue hooks against the installed build of the mod, so a @WrapMethod here would skip the check that keeps a mismatched build from failing its whole target class.")
    @Inject(method = {"tick", "update"}, at = @At("HEAD"), cancellable = true, require = 0)
    private void oneconfig$noController(CallbackInfo ci) {
        if (ModToggles.isEnabled("controlify")) return;
        ModGates.dropController(this);
        ci.cancel();
    }

    @Inject(method = {"tick", "update"}, at = @At("TAIL"), require = 0)
    private void oneconfig$controllerBack(CallbackInfo ci) {
        ModGates.restoreController(this);
    }

    @Inject(method = {"fixedUpdate", "postUpdate"}, at = @At("HEAD"), cancellable = true, require = 0)
    private void oneconfig$noControllerUpdates(CallbackInfo ci) {
        if (!ModToggles.isEnabled("controlify")) ci.cancel();
    }
}
