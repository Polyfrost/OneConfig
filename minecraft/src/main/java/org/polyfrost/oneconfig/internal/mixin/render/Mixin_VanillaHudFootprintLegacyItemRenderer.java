package org.polyfrost.oneconfig.internal.mixin.render;

//? if = 1.8.9 {
/*import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.client.render.entity.ItemRenderer;
import net.minecraft.world.item.ItemStack;
import org.polyfrost.oneconfig.internal.LegacyVanillaHudSampler;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(ItemRenderer.class)
public abstract class Mixin_VanillaHudFootprintLegacyItemRenderer {
    @WrapMethod(method = "renderGuiItemModel")
    private void oneconfig$inline$measureItem(ItemStack item, int x, int y, Operation<Void> original) {
        if (!LegacyVanillaHudSampler.isMeasuring() || !LegacyVanillaHudSampler.record(x, y, x + 16, y + 16)) original.call(item, x, y);
    }
}
*///?}
