package org.polyfrost.oneconfig.internal.mixin.keybind;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;

//? if >= 1.21.10 {
import net.minecraft.client.Options;
import net.minecraft.client.input.KeyEvent;
import org.polyfrost.lint.annotations.AllowInjector;
import org.polyfrost.oneconfig.internal.ui.keybind.OneConfigKeybindRecorder;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
//?}

@Pseudo
@Mixin(targets = "com.blamejared.controlling.platform.IPlatformHelper")
public interface Mixin_ControllingKeyRecord {
    //? if >=1.21.10 {
    @Inject(method = "handleKeyPress", at = @At("HEAD"), cancellable = true, remap = false)
    @AllowInjector(reason = "Controlling's screen type is not on the compile classpath, so the screen parameter needs @Coerce, which @WrapMethod does not support.")
    private void oneconfig$recordKeys(@Coerce Object screen, Options options, KeyEvent event, CallbackInfo ci) {
        if (!(screen instanceof OneConfigKeybindRecorder rec) || !rec.oneconfig$isOurs()) return;
        if (event.isEscape()) rec.oneconfig$recordEscape();
        else rec.oneconfig$recordKey(event.key());
        ci.cancel();
    }
    //?}
}
