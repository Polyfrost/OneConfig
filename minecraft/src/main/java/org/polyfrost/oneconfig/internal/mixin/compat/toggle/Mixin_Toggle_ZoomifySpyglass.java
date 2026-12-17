package org.polyfrost.oneconfig.internal.mixin.compat.toggle;

//? if >= 1.21.1 {
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import org.polyfrost.oneconfig.api.toggle.v1.ModToggle;
import org.polyfrost.oneconfig.api.ui.v1.ModToggles;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(AbstractClientPlayer.class)
public class Mixin_Toggle_ZoomifySpyglass {
    @Unique
    private static final ModToggle oneconfig$toggle = ModToggles.handle("zoomify");

    // Zoomify takes the spyglass's own zoom out from a mixin in here to do the zooming itself, which leaves
    // nothing of the mod to hook, so the value vanilla is about to return is handed back ahead of it
    @WrapMethod(method = "getFieldOfViewModifier", require = 0)
    //? if >= 1.21.2 {
    private float oneconfig$inline$vanillaSpyglassZoom(boolean firstPerson, float fovEffectScale, Operation<Float> original) {
    //?} else
    //private float oneconfig$inline$vanillaSpyglassZoom(Operation<Float> original) {
        if (!oneconfig$toggle.isEnabled() && Minecraft.getInstance().options.getCameraType().isFirstPerson() && ((AbstractClientPlayer) (Object) this).isScoping()) {
            return 0.1F;
        }
        //? if >= 1.21.2 {
        return original.call(firstPerson, fovEffectScale);
        //?} else
        //return original.call();
    }
}
//?}
