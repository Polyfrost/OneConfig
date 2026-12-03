package org.polyfrost.oneconfig.internal.mixin.compat.blur;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Blur+ registers this class as both its main and client entrypoint, so MidnightConfig.init runs a second
 * time and takes the values loaded from disk as the defaults, which breaks reset to default. The main
 * entrypoint always runs first on Fabric, so the client one has nothing left to do
 */
@Pseudo
@Mixin(targets = "eu.midnightdust.blur.Blur$BlurFabric", remap = false)
public class Mixin_BlurFabricInitOnce {
    @Inject(method = "onInitializeClient", at = @At("HEAD"), cancellable = true, require = 0)
    private void oneconfig$skipSecondInit(CallbackInfo ci) {
        ci.cancel();
    }
}
