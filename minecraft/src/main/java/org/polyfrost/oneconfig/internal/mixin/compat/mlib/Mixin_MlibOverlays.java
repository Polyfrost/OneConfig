package org.polyfrost.oneconfig.internal.mixin.compat.mlib;

//? if mlib_compat {
/*import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import me.owdding.lib.overlays.Overlay;
import me.owdding.lib.overlays.Overlays;
import org.polyfrost.oneconfig.internal.compat.MlibCompat;
import org.polyfrost.oneconfig.internal.ui.hud.CompatOverlayRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import tech.thatgravyboat.skyblockapi.api.events.render.RenderHudEvent;

@Pseudo
@Mixin(Overlays.class)
public class Mixin_MlibOverlays {

    @Inject(method = "register", at = @At("TAIL"), require = 0)
    private void oneconfig$registerHudCompat(Overlay overlay, CallbackInfo ci) {
        MlibCompat.onRegister(overlay);
    }

    @WrapMethod(method = "onHudRender", require = 0)
    private void oneconfig$inline$suppressWhileEditing(RenderHudEvent event, Operation<Void> original) {
        if (!CompatOverlayRenderer.oneConfigScreenOpen()) {
            original.call(event);
        }
    }
}
*///? }
