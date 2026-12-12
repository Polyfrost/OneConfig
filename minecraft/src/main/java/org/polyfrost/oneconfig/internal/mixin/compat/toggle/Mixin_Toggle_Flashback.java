package org.polyfrost.oneconfig.internal.mixin.compat.toggle;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import org.polyfrost.oneconfig.api.ui.v1.ModToggles;
import org.polyfrost.oneconfig.internal.compat.toggle.ModGates;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "com.moulberry.flashback.Flashback", remap = false)
public class Mixin_Toggle_Flashback {

    @Inject(method = {"startRecordingReplay()V", "openReplayWorld"}, at = @At("HEAD"), cancellable = true, require = 0)
    private static void oneconfig$skip1(CallbackInfo ci) {
        if (ModToggles.isEnabled("flashback")) return;
        ci.cancel();
        ModGates.flashbackBlocked();
    }

    @WrapOperation(
            method = "name=/^lambda\\$onInitializeClient\\$\\d+$/ desc=/^\\(Ljava\\/util\\/concurrent\\/atomic\\/AtomicBoolean;Ljava\\/util\\/concurrent\\/atomic\\/AtomicReference;L[^;]+;\\)V$/",
            at = @At(value = "INVOKE", target = "Lcom/moulberry/flashback/Flashback;startRecordingReplay()V"),
            require = 0
    )
    private static void oneconfig$skipAutoStart(Operation<Void> original) {
        if (ModToggles.isEnabled("flashback")) original.call();
    }
}
