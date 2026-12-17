package org.polyfrost.oneconfig.internal.mixin.render;

//? if = 1.8.9 {
/*import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.client.gui.GuiElement;
import net.minecraft.client.renderer.texture.AbstractTextureAtlasSprite;
import org.polyfrost.oneconfig.internal.LegacyVanillaHudSampler;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(GuiElement.class)
public abstract class Mixin_VanillaHudFootprintLegacyGuiElement {
    @WrapMethod(method = "fill")
    private static void oneconfig$inline$measureFill(int x1, int y1, int x2, int y2, int color, Operation<Void> original) {
        if (!LegacyVanillaHudSampler.isMeasuring() || !LegacyVanillaHudSampler.record(x1, y1, x2, y2)) original.call(x1, y1, x2, y2, color);
    }

    @WrapMethod(method = "fillGradient")
    private void oneconfig$inline$measureGradient(int x1, int y1, int x2, int y2, int color1, int color2, Operation<Void> original) {
        if (!LegacyVanillaHudSampler.isMeasuring() || !LegacyVanillaHudSampler.record(x1, y1, x2, y2)) original.call(x1, y1, x2, y2, color1, color2);
    }

    @WrapMethod(method = "drawTexture(IIIIII)V")
    private void oneconfig$inline$measureTexture(int x, int y, int u, int v, int width, int height, Operation<Void> original) {
        if (!LegacyVanillaHudSampler.isMeasuring() || !LegacyVanillaHudSampler.record(x, y, x + width, y + height)) original.call(x, y, u, v, width, height);
    }

    @WrapMethod(method = "drawTexture(FFIIII)V")
    private void oneconfig$inline$measureTextureFloat(float x, float y, int u, int v, int width, int height, Operation<Void> original) {
        if (!LegacyVanillaHudSampler.isMeasuring() || !LegacyVanillaHudSampler.record(x, y, x + width, y + height)) original.call(x, y, u, v, width, height);
    }

    @WrapMethod(method = "drawSprite")
    private void oneconfig$inline$measureSprite(int x, int y, TextureAtlasSprite sprite, int width, int height, Operation<Void> original) {
        if (!LegacyVanillaHudSampler.isMeasuring() || !LegacyVanillaHudSampler.record(x, y, x + width, y + height)) original.call(x, y, sprite, width, height);
    }

    @WrapMethod(method = "drawTexture(IIFFIIFF)V")
    private static void oneconfig$inline$measureScaledTexture(int x, int y, float u, float v, int width, int height, float scaleU, float scaleV, Operation<Void> original) {
        if (!LegacyVanillaHudSampler.isMeasuring() || !LegacyVanillaHudSampler.record(x, y, x + width, y + height)) original.call(x, y, u, v, width, height, scaleU, scaleV);
    }

    @WrapMethod(method = "drawTexture(IIFFIIIIFF)V")
    private static void oneconfig$inline$measureRegionTexture(int x, int y, float u, float v, int textureWidth, int textureHeight, int width, int height, float scaleU, float scaleV, Operation<Void> original) {
        if (!LegacyVanillaHudSampler.isMeasuring() || !LegacyVanillaHudSampler.record(x, y, x + width, y + height)) original.call(x, y, u, v, textureWidth, textureHeight, width, height, scaleU, scaleV);
    }
}
*///?}
