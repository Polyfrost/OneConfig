package org.polyfrost.oneconfig.internal.mixin.render;

//? if > 1.8.9 {
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(AbstractContainerScreen.class)
public interface ContainerScreenAccessor {
    @Accessor("leftPos")
    int oneconfig$leftPos();

    @Accessor("topPos")
    int oneconfig$topPos();

    //? if >= 26.4 {
    @Invoker("hasClickedOutside")
    boolean oneconfig$hasClickedOutside(double mouseX, double mouseY);
    //?} else if >= 1.21.9 {
    /*@Invoker("hasClickedOutside")
    boolean oneconfig$hasClickedOutside(double mouseX, double mouseY, int left, int top);
    *///?} else {
    /*@Invoker("hasClickedOutside")
    boolean oneconfig$hasClickedOutside(double mouseX, double mouseY, int left, int top, int button);
    *///?}
}
//?}
