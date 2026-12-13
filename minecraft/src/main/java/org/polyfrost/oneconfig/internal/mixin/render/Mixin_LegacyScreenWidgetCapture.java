package org.polyfrost.oneconfig.internal.mixin.render;

//? if = 1.8.9 {
/*import java.util.ArrayList;
import java.util.List;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import org.polyfrost.oneconfig.internal.ui.hud.LegacyScreenWidgetList;
import org.polyfrost.oneconfig.internal.ui.hud.ScreenWidgetHit;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(Screen.class)
public abstract class Mixin_LegacyScreenWidgetCapture implements LegacyScreenWidgetList {
    @Unique
    private final List<Object> oneconfig$widgets = new ArrayList<>();

    @Override
    public List<Object> oneconfig$widgets() {
        return oneconfig$widgets;
    }

    @WrapMethod(method = "init(Lnet/minecraft/client/Minecraft;II)V")
    private void oneconfig$captureWidgets(Minecraft minecraft, int width, int height, Operation<Void> original) {
        oneconfig$widgets.clear();
        LegacyScreenWidgetList previous = ScreenWidgetHit.beginInit(this);
        try {
            original.call(minecraft, width, height);
        } finally {
            ScreenWidgetHit.endInit(previous);
        }
    }
}
*///?}
