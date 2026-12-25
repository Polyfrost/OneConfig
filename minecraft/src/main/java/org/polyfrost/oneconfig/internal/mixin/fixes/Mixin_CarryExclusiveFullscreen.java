package org.polyfrost.oneconfig.internal.mixin.fixes;

//? if > 1.8.9 && < 26.1 {
/*import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.Options;
import net.minecraft.nbt.CompoundTag;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Options.class)
public class Mixin_CarryExclusiveFullscreen {
    @Unique @Nullable private String oneconfig$exclusiveFullscreen;

    @ModifyExpressionValue(method = "load", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Options;dataFix(Lnet/minecraft/nbt/CompoundTag;)Lnet/minecraft/nbt/CompoundTag;"))
    private CompoundTag oneconfig$readExclusive(CompoundTag options) {
        //? if >= 1.21.5 {
        oneconfig$exclusiveFullscreen = options.getString("exclusiveFullscreen").orElse(null);
        //?} else
        //oneconfig$exclusiveFullscreen = options.contains("exclusiveFullscreen") ? options.getString("exclusiveFullscreen") : null;
        return options;
    }

    @Inject(method = "processOptions", at = @At("TAIL"))
    private void oneconfig$writeExclusive(Options.FieldAccess access, CallbackInfo ci) {
        if (oneconfig$exclusiveFullscreen != null) access.process("exclusiveFullscreen", oneconfig$exclusiveFullscreen);
    }
}
*///?}
