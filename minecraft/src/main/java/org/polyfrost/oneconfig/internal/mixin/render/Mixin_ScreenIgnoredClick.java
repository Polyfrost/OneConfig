package org.polyfrost.oneconfig.internal.mixin.render;

//? if > 1.8.9 {
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.MouseHandler;
import org.polyfrost.oneconfig.api.ui.v1.platform.HudFrameHooks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
//? if >= 1.21.10 {
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.input.MouseButtonInfo;
//?} else {
/*import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
*///?}

@Mixin(MouseHandler.class)
public class Mixin_ScreenIgnoredClick {
    //? if >= 1.21.10 {
    @ModifyExpressionValue(method = "onButton", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/Screen;mouseClicked(Lnet/minecraft/client/input/MouseButtonEvent;Z)Z"))
    private boolean oneconfig$screenIgnoredClick(boolean handled, @Local(argsOnly = true) MouseButtonInfo button) {
        if (!handled) HudFrameHooks.screenIgnoredPress(button.button());
        return handled;
    }
    //?} else {
    /*@Inject(method = "onPress", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/Screen;wrapScreenError(Ljava/lang/Runnable;Ljava/lang/String;Ljava/lang/String;)V", ordinal = 0, shift = At.Shift.AFTER))
    private void oneconfig$screenIgnoredClick(long window, int button, int action, int mods, CallbackInfo ci, @Local boolean[] handled) {
        if (!handled[0]) HudFrameHooks.screenIgnoredPress(button);
    }
    *///?}
}
//?}
