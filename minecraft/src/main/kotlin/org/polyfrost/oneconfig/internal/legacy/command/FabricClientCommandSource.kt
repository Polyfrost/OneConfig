package org.polyfrost.oneconfig.internal.legacy.command

//? if = 1.8.9 {
/*import net.minecraft.client.Minecraft
import org.polyfrost.oneconfig.internal.legacy.chat.ChatFormatting
import org.polyfrost.oneconfig.internal.legacy.chat.Component

@JvmDefaultWithoutCompatibility
interface FabricClientCommandSource {
    val client: Minecraft
        get() = Minecraft.getInstance()

    fun sendFeedback(message: Component) {
        client.gui.chat.addMessage(message)
    }

    fun sendError(message: Component) {
        sendFeedback(Component.empty().append(message).withStyle(ChatFormatting.RED))
    }
}
*///?}
