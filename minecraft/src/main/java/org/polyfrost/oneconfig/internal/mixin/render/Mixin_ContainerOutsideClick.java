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
//?} else {
/*import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screen.game.inventory.InventoryMenuScreen;
import org.polyfrost.oneconfig.api.ui.v1.platform.HudFrameHooks;
import org.polyfrost.oneconfig.internal.ui.hud.ScreenWidgetHit;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(InventoryMenuScreen.class)
public abstract class Mixin_ContainerOutsideClick {
    // ordinal 1 = vanilla's clicked-outside flag (ordinal 0 is the pick-block flag); Screen.mouseClicked has already run the buttons
    @ModifyVariable(method = "mouseClicked", at = @At("STORE"), ordinal = 1)
    private boolean oneconfig$hudTakesOutsideClick(boolean outside, int mouseX, int mouseY, int button) {
        if (!outside || ScreenWidgetHit.legacyButtonPressed) return outside;
        return !(Minecraft.getInstance().player.inventory.getCursorItem() == null && HudFrameHooks.screenIgnoredPress(button));
    }
}
*///?}
