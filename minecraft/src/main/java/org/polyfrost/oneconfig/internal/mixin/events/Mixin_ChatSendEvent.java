package org.polyfrost.oneconfig.internal.mixin.events;

import org.polyfrost.lint.annotations.AllowInjector;

import org.polyfrost.oneconfig.api.event.v1.EventManager;
import org.polyfrost.oneconfig.api.event.v1.events.ChatEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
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
    @Unique
    private ChatEvent.Send oneconfig$chatEvent;

    @AllowInjector(reason = "This event hook must keep its place in the injector order on sendChat so other mods' handlers there still see cancelled and edited chat messages the way they did.")
    @Inject(
            method = "sendChat",
            at = @At("HEAD"),
            cancellable = true
    )
    public void oneconfig$chatCallback(String message, CallbackInfo ci) {
        oneconfig$chatEvent = new ChatEvent.Send(message);
        EventManager.INSTANCE.post(oneconfig$chatEvent);

        if (oneconfig$chatEvent.cancelled) {
            ci.cancel();
            return;
        }

        //? if = 1.8.9 {
        /*String commandMessage = oneconfig$chatEvent.message;
        if (commandMessage.startsWith("/") && ClientCommandInternals.executeCommand(commandMessage.substring(1))) {
            ci.cancel();
        }
        *///?}
    }

    @ModifyVariable(
            method = "sendChat",
            at = @At("HEAD"),
            ordinal = 0,
            argsOnly = true
    )
    public String oneconfig$modifyMessage(String message) {
        return oneconfig$chatEvent != null ? oneconfig$chatEvent.message : message;
    }
}
