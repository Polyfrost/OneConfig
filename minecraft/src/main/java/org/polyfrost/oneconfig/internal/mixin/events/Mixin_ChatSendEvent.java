package org.polyfrost.oneconfig.internal.mixin.events;

import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import org.polyfrost.oneconfig.api.event.v1.EventManager;
import org.polyfrost.oneconfig.api.event.v1.events.ChatEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

//? if > 1.8.9 {
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.util.StringUtil;
import org.spongepowered.asm.mixin.Shadow;
//?}

//? if = 1.8.9 {
/*import net.minecraft.SharedConstants;
import net.minecraft.client.player.LocalPlayer;
import org.polyfrost.oneconfig.internal.legacy.command.ClientCommandInternals;
*///?}

//~ if = 1.8.9 'ClientPacketListener' -> 'LocalPlayer'
@Mixin(ClientPacketListener.class)
public abstract class Mixin_ChatSendEvent {
    //? if > 1.8.9 {
    @Shadow
    public abstract void sendCommand(String command);
    //?}

    // at HEAD, so an edited message is the one that gets signed
    @Inject(
            method = "sendChat",
            at = @At("HEAD"),
            cancellable = true
    )
    public void oneconfig$chatCallback(String message, CallbackInfo ci, @Local(argsOnly = true) LocalRef<String> sent) {
        ChatEvent.Send event = new ChatEvent.Send(message);
        EventManager.INSTANCE.post(event);

        if (event.cancelled) {
            ci.cancel();
            return;
        }

        String edited = event.message;
        boolean changed = !message.equals(edited);
        if (changed) {
            // the server disconnects players for characters that can't be typed
            //~ if = 1.8.9 'StringUtil.filterText' -> 'SharedConstants.stripInvalidChars'
            edited = edited == null ? "" : StringUtil.filterText(edited);
            if (edited.isBlank()) {
                ci.cancel();
                return;
            }
        }

        //? if > 1.8.9 {
        if (!changed) return;
        if (edited.startsWith("/")) {
            // the server would show it to everyone as a chat message
            ci.cancel();
            sendCommand(edited.substring(1));
            return;
        }
        // a longer message can't be encoded, which disconnects the player
        sent.set(StringUtil.trimChatMessage(edited));
        //?} else {
        /*if (edited.startsWith("/") && ClientCommandInternals.executeCommand(edited.substring(1))) {
            ci.cancel();
            return;
        }
        sent.set(edited);
        *///?}
    }
}
