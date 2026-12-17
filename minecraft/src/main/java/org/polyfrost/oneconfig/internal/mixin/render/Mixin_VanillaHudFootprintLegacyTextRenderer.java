package org.polyfrost.oneconfig.internal.mixin.render;

//? if = 1.8.9 {
/*import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.client.render.TextRenderer;
import org.polyfrost.oneconfig.internal.LegacyVanillaHudSampler;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(TextRenderer.class)
public abstract class Mixin_VanillaHudFootprintLegacyTextRenderer {
    @WrapMethod(method = "draw(Ljava/lang/String;FFIZ)I")
    private int oneconfig$inline$measureText(String text, float x, float y, int color, boolean shadow, Operation<Integer> original) {
        if (text != null && LegacyVanillaHudSampler.isMeasuring()) {
            int width = ((TextRenderer) (Object) this).width(text);
            if (LegacyVanillaHudSampler.record(x, y, x + width, y + 9)) return (int) x + width;
        }
        return original.call(text, x, y, color, shadow);
    }
}
*///?}
