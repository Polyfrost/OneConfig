package org.polyfrost.oneconfig.internal.mixin.render;

//? if = 1.8.9 {
/*import net.minecraft.client.gui.screen.game.BookEditScreen;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(BookEditScreen.class)
public interface LegacyBookScreenAccessor {
    @Invoker("getHoveredText")
    Text oneconfig$getHoveredText(int x, int y);
}
*///?}
