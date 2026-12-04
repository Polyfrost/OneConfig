package org.polyfrost.oneconfig.internal.mixin.keybind;

import net.minecraft.client.KeyMapping;
import org.polyfrost.oneconfig.api.ui.v1.keybind.internal.MinecraftKeybindBridgeImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

//? if = 1.8.9 {
/*import com.llamalad7.mixinextras.expression.Definition;
import com.llamalad7.mixinextras.expression.Expression;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Shadow;
*///?}

//? if > 1.8.9 {
@Mixin(KeyMapping.class)
public class Mixin_KeybindConflictDetect {
    @Inject(method = "same", at = @At("HEAD"), cancellable = true)
    private void oneconfig$comboAwareConflict(KeyMapping other, CallbackInfoReturnable<Boolean> cir) {
        KeyMapping self = (KeyMapping) (Object) this;
        if (!oneconfig$context(self).equals(oneconfig$context(other))) {
            cir.setReturnValue(false);
            return;
        }
        MinecraftKeybindBridgeImpl bridge = MinecraftKeybindBridgeImpl.instance();
        if (bridge == null) return;
        if (bridge.bindFor(self) == null && bridge.bindFor(other) == null) return;
        cir.setReturnValue(bridge.menuConflict(self, other));
    }

    /**
     * Debug keys only fire while F3 is held and spectator keys only in spectator mode, so they never
     * clash with regular keys even when they share a key. {@code same} is only used to flag clashes in
     * keybind screens, so this also covers Controlling's list
     */
    @Unique
    private static String oneconfig$context(KeyMapping mapping) {
        String name = mapping.getName();
        if (name.startsWith("key.debug.") && !name.equals("key.debug.overlay")) return "debug";
        if (name.startsWith("key.spectator") || name.equals("key.toggleSpectatorShaderEffects")) return "spectator";
        return "";
    }
}
//?} else {
/*@Mixin(targets = "net.minecraft.client.gui.screens.options.controls.KeyBindsList$KeyEntry")
public class Mixin_KeybindConflictDetect {
    @Final
    @Shadow
    private KeyMapping keyBinding;

    @Definition(id = "getKeyCode", method = "Lnet/minecraft/client/KeyMapping;getKeyCode()I")
    @Definition(
            id = "keyBinding",
            field = "Lnet/minecraft/client/gui/screens/options/controls/KeyBindsList$KeyEntry;keyBinding:Lnet/minecraft/client/KeyMapping;"
    )
    @Expression("?.getKeyCode() == this.keyBinding.getKeyCode()")
    @ModifyExpressionValue(method = "render", at = @At("MIXINEXTRAS:EXPRESSION"))
    private boolean oneconfig$conflict(boolean original, @Local KeyMapping other) {
        MinecraftKeybindBridgeImpl bridge = MinecraftKeybindBridgeImpl.instance();
        if (bridge == null || (bridge.bindFor(this.keyBinding) == null && bridge.bindFor(other) == null)) {
            return original;
        }
        return bridge.menuConflict(this.keyBinding, other);
    }
}
*///?}
