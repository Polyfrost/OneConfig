package org.polyfrost.oneconfig.internal.mixin.render;

//? if = 1.8.9 {
/*import net.minecraft.client.gui.widget.ListWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import org.polyfrost.oneconfig.internal.ui.hud.ScreenWidgetHit;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({TextFieldWidget.class, ListWidget.class})
public abstract class Mixin_LegacyWidgetCapture {
    @Inject(method = "<init>*", at = @At("RETURN"))
    private void oneconfig$capture(CallbackInfo ci) {
        ScreenWidgetHit.created(this);
    }
}
*///?}
