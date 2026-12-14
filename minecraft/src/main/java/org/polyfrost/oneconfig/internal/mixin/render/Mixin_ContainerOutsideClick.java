package org.polyfrost.oneconfig.internal.mixin.render;

//? if > 1.8.9 {
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.AbstractContainerMenu;
import org.polyfrost.oneconfig.api.ui.v1.platform.HudFrameHooks;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
//? if >= 1.21.9
import net.minecraft.client.input.MouseButtonEvent;

@Mixin(AbstractContainerScreen.class)
public abstract class Mixin_ContainerOutsideClick {
    @Shadow
    @Final
    protected AbstractContainerMenu menu;

    //? if >= 1.21.9 {
    @ModifyExpressionValue(method = "mouseClicked", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/inventory/AbstractContainerScreen;hasClickedOutside"))
    private boolean oneconfig$hudTakesOutsideClick(boolean outside, @Local(argsOnly = true) MouseButtonEvent event) {
        return outside && !(menu.getCarried().isEmpty() && HudFrameHooks.screenIgnoredPress(event.button()));
    }
    //?} else {
    /*@ModifyExpressionValue(method = "mouseClicked", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/inventory/AbstractContainerScreen;hasClickedOutside"))
    private boolean oneconfig$hudTakesOutsideClick(boolean outside, @Local(argsOnly = true) int button) {
        return outside && !(menu.getCarried().isEmpty() && HudFrameHooks.screenIgnoredPress(button));
    }
    *///?}
}
//?}
