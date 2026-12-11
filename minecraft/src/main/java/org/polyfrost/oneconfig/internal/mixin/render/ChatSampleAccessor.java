package org.polyfrost.oneconfig.internal.mixin.render;

import java.util.List;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
//? if >= 26.1 {
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.client.multiplayer.chat.GuiMessage;
//?} else if > 1.8.9 {
/*import net.minecraft.client.GuiMessage;
import net.minecraft.client.gui.components.ChatComponent;
*///?} else {
/*import net.minecraft.client.gui.ChatMessage;
import net.minecraft.client.gui.chat.ChatGui;
*///?}

//? if > 1.8.9 {
@Mixin(ChatComponent.class)
public interface ChatSampleAccessor {
    @Accessor("trimmedMessages")
    List<GuiMessage.Line> oneconfig$trimmedMessages();
}
//?} else {
/*@Mixin(ChatGui.class)
public interface ChatSampleAccessor {
    @Accessor("trimmedMessages")
    List<ChatMessage> oneconfig$trimmedMessages();
}
*///?}
