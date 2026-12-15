package org.polyfrost.oneconfig.internal.mixin.compat.armorhud;

//? if > 1.8.9 {
import org.polyfrost.lint.annotations.AllowInjector;
import org.polyfrost.oneconfig.internal.compat.ArmorHudCompat;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@SuppressWarnings({"rawtypes", "unchecked"})
@Pseudo
@Mixin(targets = "ru.berdinskiybear.armorhud.config.ArmorHudConfig", remap = false)
public class Mixin_ArmorHudWidgetShown {

    @SuppressWarnings("EmptyCatch")
    @AllowInjector(reason = "getWidgetShown returns an ArmorHud enum that is not on the compile classpath, so a @WrapMethod or @ModifyReturnValue handler cannot name its return type.")
    @Inject(method = "getWidgetShown", at = @At("HEAD"), cancellable = true, require = 0)
    private void oneconfig$exampleWhileEditing(CallbackInfoReturnable cir) {
        try {
            Object forced = ArmorHudCompat.forcedWidgetShown(this);
            if (forced != null) cir.setReturnValue(forced);
        } catch (Throwable ignored) {
        }
    }
}
//?}
