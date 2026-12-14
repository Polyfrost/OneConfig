package org.polyfrost.oneconfig.internal.mixin.render;

//? if > 1.8.9 && < 26.4 {
/*import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.world.item.CreativeModeTab;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(CreativeModeInventoryScreen.class)
public interface CreativeScreenAccessor {
    @Invoker("checkTabClicked")
    boolean oneconfig$checkTabClicked(CreativeModeTab tab, double x, double y);
}
*///?}
