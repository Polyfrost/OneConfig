package org.polyfrost.oneconfig.internal.mixin.compat.toggle;

import org.polyfrost.lint.annotations.AllowInjector;

import org.polyfrost.oneconfig.internal.compat.toggle.ModGates;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "eu.midnightdust.lib.config.MidnightConfig", remap = false)
// on its own so that nothing else in here failing to fit can take the save guard down with it
public class Mixin_Toggle_MidnightSave {

    @AllowInjector(reason = "ToggleHooks only fit-checks @Inject and @ModifyReturnValue hooks against the installed build of the mod, so a @WrapMethod here would skip the check that keeps a mismatched build from failing its whole target class.")
    @Inject(method = "write", at = @At("HEAD"), cancellable = true, require = 0)
    private static void oneconfig$keepMaskOffDisk(String modid, CallbackInfo ci) {
        if (ModGates.blocksSave(modid)) ci.cancel();
    }
}
