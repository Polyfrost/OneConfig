package org.polyfrost.oneconfig.internal.mixin.keybind;

import net.minecraft.client.KeyMapping;
import org.polyfrost.oneconfig.api.ui.v1.keybind.internal.MinecraftKeybindBridgeImpl;
import org.spongepowered.asm.mixin.Mixin;

//? if > 1.8.9 {
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
//?}

//? if = 1.8.9 {
/*import com.llamalad7.mixinextras.expression.Definition;
import com.llamalad7.mixinextras.expression.Expression;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
*///?}

//? if > 1.8.9 {
@Mixin(KeyMapping.class)
public class Mixin_KeybindConflictDetect {
    @WrapMethod(method = "same")
    private boolean oneconfig$inline$comboAwareConflict(KeyMapping other, Operation<Boolean> original) {
        MinecraftKeybindBridgeImpl bridge = MinecraftKeybindBridgeImpl.instance();
        KeyMapping self = (KeyMapping) (Object) this;
        if (bridge != null && (bridge.bindFor(self) != null || bridge.bindFor(other) != null)) {
            return bridge.menuConflict(self, other);
        }
        return original.call(other);
    }
}
//?} else {
/*@Mixin(targets = "net.minecraft.client.gui.screen.menu.options.ControlsListWidget$KeyBindingEntry")
public class Mixin_KeybindConflictDetect {
    @Final
    @Shadow
    private KeyMapping keyBinding;

    @Definition(id = "getKeyCode", method = "Lnet/minecraft/client/KeyMapping;getKeyCode()I")
    @Definition(
            id = "keyBinding",
            field = "Lnet/minecraft/client/gui/screen/menu/options/ControlsListWidget$KeyBindingEntry;keyBinding:Lnet/minecraft/client/KeyMapping;"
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
