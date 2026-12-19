package org.polyfrost.oneconfig.internal.mixin.compat.skyblocker;

//? if skyblocker_compat {
/*import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import de.hysky.skyblocker.skyblock.tabhud.screenbuilder.LayerBuilder;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.polyfrost.oneconfig.internal.compat.SkyblockerWidgetCompat;
import org.polyfrost.oneconfig.internal.ui.hud.CompatOverlayRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;

@Pseudo
@Mixin(LayerBuilder.class)
public class Mixin_SkyblockerLayerBuilder {

    @WrapMethod(method = "extractRenderStates", require = 0)
    private void oneconfig$inline$suppressWhileEditing(GuiGraphicsExtractor graphics, int screenWidth, int screenHeight, boolean config, Operation<Void> original) {
        if (!CompatOverlayRenderer.oneConfigScreenOpen() || SkyblockerWidgetCompat.isRedrawing()) {
            original.call(graphics, screenWidth, screenHeight, config);
        }
    }
}
*///? }
