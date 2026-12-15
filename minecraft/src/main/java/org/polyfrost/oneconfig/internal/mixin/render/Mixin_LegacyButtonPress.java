package org.polyfrost.oneconfig.internal.mixin.render;

//? if = 1.8.9 {
/*import net.minecraft.client.gui.screens.Screen;
import org.objectweb.asm.Opcodes;
import org.polyfrost.oneconfig.internal.ui.hud.ScreenWidgetHit;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Screen.class)
public abstract class Mixin_LegacyButtonPress {
    @Inject(method = "mouseClicked", at = @At("HEAD"))
    private void oneconfig$resetButtonPress(int mouseX, int mouseY, int button, CallbackInfo ci) {
        ScreenWidgetHit.legacyButtonPressed = false;
    }

    @Inject(method = "mouseClicked", at = @At(value = "FIELD", target = "Lnet/minecraft/client/gui/screen/Screen;lastClickedButton:Lnet/minecraft/client/gui/widget/ButtonWidget;", opcode = Opcodes.PUTFIELD))
    private void oneconfig$buttonTakesPress(int mouseX, int mouseY, int button, CallbackInfo ci) {
        ScreenWidgetHit.legacyButtonPressed = true;
    }
}
*///?}
