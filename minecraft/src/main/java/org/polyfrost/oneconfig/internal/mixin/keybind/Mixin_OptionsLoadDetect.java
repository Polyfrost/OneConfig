package org.polyfrost.oneconfig.internal.mixin.keybind;

import java.io.File;
import net.minecraft.client.Options;
import org.polyfrost.oneconfig.internal.ui.keybind.KeybindConflicts;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

//? if > 1.8.9
import org.spongepowered.asm.mixin.Final;

@Mixin(Options.class)
public class Mixin_OptionsLoadDetect {
    //? if = 1.8.9 {
    /*@Shadow private File file;
    *///?} else {
    @Shadow @Final private File optionsFile;
    //?}

    @Inject(method = "load", at = @At("HEAD"))
    private void oneconfig$readSavedKeybinds(CallbackInfo ci) {
        //~ if = 1.8.9 'optionsFile' -> 'file'
        KeybindConflicts.readSavedKeybinds(optionsFile);
    }
}
