package org.polyfrost.oneconfig.internal.mixin.keybind;

//? if >=1.21.10 {
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.client.KeyMapping;
import net.minecraft.network.chat.Component;
import org.polyfrost.oneconfig.api.ui.v1.keybind.internal.MinecraftKeybindBridgeImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(KeyMapping.Category.class)
public class Mixin_KeybindCategoryLabel {
    @ModifyReturnValue(method = "label", at = @At("RETURN"))
    private Component oneconfig$label(Component original) {
        String label = MinecraftKeybindBridgeImpl.categoryLabel(((KeyMapping.Category) (Object) this).id());
        return label != null ? Component.literal(label) : original;
    }
}
//?}
