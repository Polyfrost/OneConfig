package org.polyfrost.oneconfig.internal.compat;

//? if fabric && >= 1.21.11 {
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.resources.Identifier;
import org.polyfrost.oneconfig.internal.OneConfig;

public final class GnetumUnderChatElement {
    private GnetumUnderChatElement() {
    }

    public static void register() {
        HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT, Identifier.fromNamespaceAndPath("oneconfig", "under_chat"),
                //? if >= 26.4 {
                OneConfig::submitHudUnderChatElement
                //?} else
                //(graphics, deltaTracker) -> OneConfig.submitHudUnderChatElement(graphics)
        );
    }
}
//?}
