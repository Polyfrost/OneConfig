package org.polyfrost.oneconfig.internal.mixin.fixes;

//? if >= 26.1 {
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import org.jspecify.annotations.Nullable;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.io.IOException;
import java.nio.file.Files;

@Mixin(Minecraft.class)
public class Mixin_KeepExclusiveFullscreen {
    @Shadow
    @Final
    public Options options;

    @Unique
    @Nullable
    private Boolean oneconfig$savedExclusive;

    @Inject(method = "<init>", at = @At(value = "FIELD", target = "Lnet/minecraft/client/Minecraft;options:Lnet/minecraft/client/Options;", opcode = Opcodes.PUTFIELD, shift = At.Shift.AFTER))
    private void oneconfig$rememberExclusive(CallbackInfo ci) {
        try {
            if (Files.readString(options.getFile().toPath()).lines().anyMatch(line -> line.startsWith("exclusiveFullscreen:"))) {
                oneconfig$savedExclusive = options.exclusiveFullscreen().get();
            }
        } catch (IOException ignored) {
            // without a readable options file there is no saved value to keep
        }
    }

    @Inject(method = "<init>", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Options;save()V", ordinal = 0))
    private void oneconfig$restoreAfterSodium(CallbackInfo ci) {
        oneconfig$restoreExclusive();
    }

    //? if < 26.3 {
    /*@Inject(method = "<init>", at = @At(value = "FIELD", target = "Lnet/minecraft/client/Minecraft;window:Lcom/mojang/blaze3d/platform/Window;", opcode = Opcodes.PUTFIELD, shift = At.Shift.AFTER))
    private void oneconfig$restoreAfterWindow(CallbackInfo ci) {
        oneconfig$restoreExclusive();
    }
    *///?}

    @Unique
    private void oneconfig$restoreExclusive() {
        if (oneconfig$savedExclusive != null) options.exclusiveFullscreen().set(oneconfig$savedExclusive);
    }
}
//?}
