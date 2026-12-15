package org.polyfrost.oneconfig.internal.mixin.compat.gammautils;

//? if > 1.8.9 {
import org.polyfrost.lint.annotations.AllowInjector;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "io.github.sjouwer.gammautils.config.ModConfig$GammaSettings", remap = false)
public class Mixin_GammaUtilsStepGuard {
    @AllowInjector(reason = "Gamma Utils is not on the compile classpath and this hook has no ToggleHooks fit check, so a @ModifyReturnValue that guessed the return type of getStep wrong would fail the whole class, while a CallbackInfoReturnable handler fits int and Integer alike.")
    @Inject(method = "getStep", at = @At("RETURN"), cancellable = true, require = 0)
    private void oneconfig$positiveStep(CallbackInfoReturnable<Integer> cir) {
        if (cir.getReturnValue() <= 0) cir.setReturnValue(1);
    }
}
//?}
