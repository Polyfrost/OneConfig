package org.polyfrost.oneconfig.internal.mixin.compat.armorhud;

//? if > 1.8.9 {
import org.polyfrost.lint.annotations.AllowInjector;
import org.polyfrost.oneconfig.internal.compat.ArmorHudCompat;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "ru.berdinskiybear.armorhud.config.ArmorHudConfig", remap = false)
public class Mixin_ArmorHudWidgetShown {

    @AllowInjector.CancellableInject(reason = "getWidgetShown returns an ArmorHud enum that is not on the compile classpath")
    @Inject(method = "getWidgetShown", at = @At("HEAD"), cancellable = true, require = 0)
    // the return type is an ArmorHud enum that is not on the compile classpath, so the callback stays raw
    @SuppressWarnings({"rawtypes", "unchecked"})
    private void oneconfig$exampleWhileEditing(CallbackInfoReturnable cir) {
        try {
            Object forced = ArmorHudCompat.forcedWidgetShown(this);
            if (forced != null) cir.setReturnValue(forced);
        } catch (Throwable ignored) {
            // a broken compat layer must not break the mod it hooks into
        }
    }
}
//?}
