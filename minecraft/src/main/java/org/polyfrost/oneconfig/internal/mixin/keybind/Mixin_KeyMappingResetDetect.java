package org.polyfrost.oneconfig.internal.mixin.keybind;

import org.polyfrost.lint.annotations.AllowInjector;

import net.minecraft.client.KeyMapping;
import org.polyfrost.oneconfig.api.ui.v1.keybind.internal.MinecraftKeybindBridgeImpl;
import org.polyfrost.oneconfig.internal.ui.keybind.VanillaKeyMappingProperties;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

//? if > 1.8.9
import com.mojang.blaze3d.platform.InputConstants;

@Mixin(KeyMapping.class)
public class Mixin_KeyMappingResetDetect {
    @AllowInjector(reason = "This hook must keep its place in the injector order on setKey so other mods' setKey handlers still see a menu reset cancelled the way they did.")
    //~ if = 1.8.9 'setKey' -> 'setKeyCode'
    @Inject(method = "setKey", at = @At("HEAD"), cancellable = true)
    //~ if = 1.8.9 'InputConstants.Key key' -> 'int keyCode'
    private void oneconfig$restoreFullDefault(InputConstants.Key key, CallbackInfo ci) {
        MinecraftKeybindBridgeImpl bridge = MinecraftKeybindBridgeImpl.instance();
        if (bridge == null || bridge.isInternalSetKey()) return;
        KeyMapping self = (KeyMapping) (Object) this;
        if (bridge.bindFor(self) == null) return;
        //~ if = 1.8.9 '!key.equals(self.getDefaultKey())' -> 'keyCode != self.getDefaultKeyCode()'
        if (!key.equals(self.getDefaultKey())) return;
        if (bridge.menuReset(self)) ci.cancel();
    }

    //~ if = 1.8.9 'setKey' -> 'setKeyCode'
    @Inject(method = "setKey", at = @At("RETURN"))
    //~ if = 1.8.9 'InputConstants.Key key' -> 'int keyCode'
    private void oneconfig$syncVanillaProperty(InputConstants.Key key, CallbackInfo ci) {
        VanillaKeyMappingProperties.onKeyChanged((KeyMapping) (Object) this);
    }
}
