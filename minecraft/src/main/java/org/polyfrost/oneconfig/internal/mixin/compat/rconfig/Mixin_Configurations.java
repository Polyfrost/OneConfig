package org.polyfrost.oneconfig.internal.mixin.compat.rconfig;

//? if rconfig_compat {
/*import com.llamalad7.mixinextras.sugar.Local;
import com.teamresourceful.resourcefulconfig.api.types.ResourcefulConfig;
import com.teamresourceful.resourcefulconfig.common.config.Configurations;
import org.polyfrost.oneconfig.internal.compat.RConfigCompat;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(Configurations.class)
public class Mixin_Configurations {

    @Inject(at = @At("HEAD"), method = "<clinit>", require = 0)
    private static void oneconfig$clinit(CallbackInfo ci) {
        RConfigCompat.enable();
    }

    @Inject(method = "addConfig", at = @At("HEAD"), require = 0)
    private void oneconfig$addConfig(CallbackInfo ci, @Local(argsOnly = true) ResourcefulConfig config) {
        RConfigCompat.addConfig(config);
    }

}
*///? }
