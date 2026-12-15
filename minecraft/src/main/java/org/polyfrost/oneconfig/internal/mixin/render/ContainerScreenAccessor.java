package org.polyfrost.oneconfig.internal.mixin.render;

//? if > 1.8.9 {
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
//? if < 26.4
//import net.minecraft.world.inventory.Slot;

@Mixin(AbstractContainerScreen.class)
public interface ContainerScreenAccessor {
    @Accessor("leftPos")
    int oneconfig$leftPos();

    @Accessor("topPos")
    int oneconfig$topPos();

    @Accessor("imageWidth")
    int oneconfig$imageWidth();

    @Accessor("imageHeight")
    int oneconfig$imageHeight();

    //? if < 26.4 {
    /*@Accessor("hoveredSlot")
    Slot oneconfig$hoveredSlot();
    *///?}
}
//?}
