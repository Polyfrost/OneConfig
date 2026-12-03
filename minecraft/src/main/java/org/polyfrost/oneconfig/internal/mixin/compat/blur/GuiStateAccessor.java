//~ gui_graphics
package org.polyfrost.oneconfig.internal.mixin.compat.blur;

//? if >= 1.21.8 {
import net.minecraft.client.gui.GuiGraphicsExtractor;
//? if >= 26.1 {
import net.minecraft.client.renderer.state.gui.GuiRenderState;
//?} else
//import net.minecraft.client.gui.render.state.GuiRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(GuiGraphicsExtractor.class)
public interface GuiStateAccessor {
    @Accessor("guiRenderState")
    GuiRenderState oneconfig$guiRenderState();
}
//?}
