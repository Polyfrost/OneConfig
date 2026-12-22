package org.polyfrost.oneconfig.internal.mixin.fixes;

//? if > 1.8.9 {
import com.mojang.blaze3d.platform.VideoMode;
import org.jspecify.annotations.Nullable;
import org.polyfrost.oneconfig.internal.utils.LegacyVideoModeFormat;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(VideoMode.class)
public class Mixin_LegacyVideoModeFormat {
    @ModifyVariable(method = "read", at = @At("HEAD"), argsOnly = true)
    @Nullable
    private static String oneconfig$readLegacyFormat(@Nullable String mode) {
        //? if >= 26.3 {
        return LegacyVideoModeFormat.toJson(mode);
        //?} else
        //return LegacyVideoModeFormat.toLegacy(mode);
    }
}
//?}
