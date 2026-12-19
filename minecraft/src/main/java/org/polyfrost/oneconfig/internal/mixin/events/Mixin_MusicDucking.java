package org.polyfrost.oneconfig.internal.mixin.events;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;

//~ if = 1.8.9 'sounds.SoundEngine' -> 'sound.system.SoundEngine'
import net.minecraft.client.sounds.SoundEngine;
import net.minecraft.sounds.SoundSource;
import org.polyfrost.oneconfig.internal.ui.sound.UiSoundDucking;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

//? if = 1.8.9 {
/*import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sound.Sound;
*///?}

@Mixin(SoundEngine.class)
public class Mixin_MusicDucking {
    //~ if = 1.8.9 'calculateVolume(FLnet/minecraft/sounds/SoundSource;)F' -> 'getVolume(Lnet/minecraft/client/sound/instance/SoundInstance;Lnet/minecraft/client/sound/Sound;Lnet/minecraft/client/sound/SoundCategory;)F'
    @ModifyReturnValue(method = "calculateVolume(FLnet/minecraft/sounds/SoundSource;)F", at = @At("RETURN"))
    //? if = 1.8.9 {
    /*private float oneconfig$duckMusic(float original, SoundInstance instance, Sound sound, SoundCategory source) {
    *///?} else
    private float oneconfig$duckMusic(float original, float volume, SoundSource source) {
        //~ if = 1.8.9 'SoundSource.MUSIC' -> 'SoundCategory.MUSIC'
        if (source != SoundSource.MUSIC) return original;
        float multiplier = UiSoundDucking.musicVolumeMultiplier();
        if (multiplier < 1f) {
            return original * multiplier;
        }
        return original;
    }
}
