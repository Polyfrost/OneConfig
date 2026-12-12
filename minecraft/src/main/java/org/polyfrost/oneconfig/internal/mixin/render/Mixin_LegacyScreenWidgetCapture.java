package org.polyfrost.oneconfig.internal.mixin.render;

//? if = 1.8.9 {
/*import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.screens.Screen;
import org.polyfrost.oneconfig.internal.ui.hud.LegacyScreenWidgetList;
import org.polyfrost.oneconfig.internal.ui.hud.ScreenWidgetHit;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Screen.class)
public abstract class Mixin_LegacyScreenWidgetCapture implements LegacyScreenWidgetList {
    @Unique
    private final List<Object> oneconfig$widgets = new ArrayList<>();

    @Override
    public List<Object> oneconfig$widgets() {
        return oneconfig$widgets;
    }

    @Inject(method = "init(Lnet/minecraft/client/Minecraft;II)V", at = @At("HEAD"))
    private void oneconfig$beginWidgets(CallbackInfo ci) {
        oneconfig$widgets.clear();
        ScreenWidgetHit.beginInit(this);
    }

    @Inject(method = "init(Lnet/minecraft/client/Minecraft;II)V", at = @At("RETURN"))
    private void oneconfig$endWidgets(CallbackInfo ci) {
        ScreenWidgetHit.endInit();
    }
}
*///?}
