package org.polyfrost.oneconfig.internal.mixin.keybind;

//? if >= 26.4-alpha {
/*import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.screens.Screen;
import org.polyfrost.oneconfig.internal.ui.keybind.OneConfigKeybindRecorder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// KeyBindsScreen inherits its per-frame update, which only the declaring class can inject into
@Mixin(Screen.class)
public class Mixin_KeybindRebindPoll {
    @Inject(method = "update", at = @At("HEAD"))
    private void oneconfig$poll(DeltaTracker deltaTracker, CallbackInfo ci) {
        if ((Object) this instanceof OneConfigKeybindRecorder recorder) recorder.oneconfig$pollInputs();
    }
}
*///?}
