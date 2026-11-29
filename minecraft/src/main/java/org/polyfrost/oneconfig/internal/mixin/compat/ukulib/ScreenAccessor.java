package org.polyfrost.oneconfig.internal.mixin.compat.ukulib;

//? if ukulib_compat {
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(Screen.class)
public interface ScreenAccessor {
    @Accessor("minecraft")
    Minecraft oneconfig$getMinecraft();

    @Mutable
    @Accessor("minecraft")
    void oneconfig$setMinecraft(Minecraft minecraft);
}
//? }
