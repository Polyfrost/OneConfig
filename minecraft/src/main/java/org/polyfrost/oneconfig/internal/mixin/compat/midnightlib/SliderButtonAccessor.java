package org.polyfrost.oneconfig.internal.mixin.compat.midnightlib;

//? if midnightlib_compat && < 1.21.11 {
/*import net.minecraft.client.gui.components.AbstractSliderButton;
import org.polyfrost.lint.annotations.AllowInjector;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(AbstractSliderButton.class)
public interface SliderButtonAccessor {
    @AllowInjector.VanillaAccessor(reason = "setValue is private before 1.21.11, and widening it there also makes it final")
    @Invoker("setValue")
    void oneconfig$setValue(double value);
}
*///?}
