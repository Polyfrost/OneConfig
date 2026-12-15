package org.polyfrost.oneconfig.internal.mixin.render;

//? if = 1.8.9 {
/*import java.util.List;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(Screen.class)
public interface LegacyScreenWidgetsAccessor {
    @Accessor("buttons")
    List<ButtonWidget> oneconfig$buttons();

    @Accessor("lastClickedButton")
    ButtonWidget oneconfig$lastClickedButton();
}
*///?}
