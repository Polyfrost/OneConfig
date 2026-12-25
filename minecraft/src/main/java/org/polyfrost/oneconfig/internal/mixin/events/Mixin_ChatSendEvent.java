package org.polyfrost.oneconfig.internal.mixin.events;

import org.polyfrost.oneconfig.api.event.v1.EventManager;
import org.polyfrost.oneconfig.api.event.v1.events.ChatEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

//? if > 1.8.9 {
import net.minecraft.client.multiplayer.ClientPacketListener;
//?}

//? if = 1.8.9 {
/*import net.minecraft.client.player.LocalPlayer;
import org.polyfrost.oneconfig.internal.legacy.command.ClientCommandInternals;
*///?}

//~ if = 1.8.9 'ClientPacketListener' -> 'LocalPlayer'
@Mixin(ClientPacketListener.class)
public abstract class Mixin_ChatSendEvent {
    @Inject(
            method = "sendChat",
            at = @At("HEAD"),
            cancellable = true
    )
    public void oneconfig$chatCallback(String message, CallbackInfo ci) {
        ChatEvent.Send event = new ChatEvent.Send(message);
        EventManager.INSTANCE.post(event);

        if (event.cancelled) {
            ci.cancel();
            return;
        }

        //? if = 1.8.9 {
        /*if (message.startsWith("/") && ClientCommandInternals.executeCommand(message.substring(1))) {
            ci.cancel();
        }
        *///?}
    }
}
