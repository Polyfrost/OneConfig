package org.polyfrost.oneconfig.internal.mixin.events;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.polyfrost.oneconfig.api.event.v1.EventManager;
import org.polyfrost.oneconfig.api.event.v1.events.ChatEvent;
import org.polyfrost.oneconfig.internal.utils.ComponentConverter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

//? if >= 26.1 {
import net.minecraft.client.multiplayer.chat.GuiMessageSource;
import net.minecraft.client.multiplayer.chat.GuiMessageTag;
//?}

//? if > 1.8.9 {
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MessageSignature;
//?}

//? if < 26.1 && > 1.8.9 {
/*import net.minecraft.client.GuiMessageTag;
*///?}

//? if = 1.8.9 {
/*import net.kyori.adventure.text.Component;
import net.minecraft.client.gui.chat.ChatGui;
import net.minecraft.text.Text;
*///?}

//~ if = 1.8.9 'ChatComponent' -> 'ChatGui'
@Mixin(ChatComponent.class)
public abstract class Mixin_ChatReceiveEvent {
    @Unique private static volatile boolean ocfg$warned;
    @Unique private ChatEvent.Receive ocfg$chatEvent;
    @Unique private boolean ocfg$readOnly;
    //~ if = 1.8.9 'Component' -> 'Text'
    @Unique private Component ocfg$nativeMessage;
    //~ if = 1.8.9 'net.kyori.adventure.text.Component' -> 'Component'
    @Unique private net.kyori.adventure.text.Component ocfg$postedMessage;

    @Inject(
            //? if >= 26.1 {
            method = "addMessage(Lnet/minecraft/network/chat/Component;Lnet/minecraft/network/chat/MessageSignature;Lnet/minecraft/client/multiplayer/chat/GuiMessageSource;Lnet/minecraft/client/multiplayer/chat/GuiMessageTag;)V",
            //?} elif > 1.8.9 {
            /*method = "addMessage(Lnet/minecraft/network/chat/Component;Lnet/minecraft/network/chat/MessageSignature;Lnet/minecraft/client/GuiMessageTag;)V",
            *///?} else
            //method = "addMessage(Lnet/minecraft/text/Text;I)V",
            at = @At("HEAD"),
            cancellable = true
    )
    //? if >= 26.1 {
    public void chatReceiveCallback(Component message, MessageSignature signature, GuiMessageSource source, GuiMessageTag tag, CallbackInfo ci) {
    //?} elif > 1.8.9 {
    /*public void chatReceiveCallback(Component message, MessageSignature signature, GuiMessageTag tag, CallbackInfo ci) {
    *///?} else
    //private void chatReceiveCallback(Text message, int id, CallbackInfo ci) {
        if (ocfg$post(message)) {
            ci.cancel();
        }
    }

    @ModifyVariable(
            //? if >= 26.1 {
            method = "addMessage(Lnet/minecraft/network/chat/Component;Lnet/minecraft/network/chat/MessageSignature;Lnet/minecraft/client/multiplayer/chat/GuiMessageSource;Lnet/minecraft/client/multiplayer/chat/GuiMessageTag;)V",
            //?} elif > 1.8.9 {
            /*method = "addMessage(Lnet/minecraft/network/chat/Component;Lnet/minecraft/network/chat/MessageSignature;Lnet/minecraft/client/GuiMessageTag;)V",
            *///?} else
            //method = "addMessage(Lnet/minecraft/text/Text;I)V",
            at = @At("HEAD"),
            ordinal = 0,
            argsOnly = true
    )
    //~ if = 1.8.9 'Component' -> 'Text'
    public Component modifyMessage(Component message) {
        return ocfg$consume(message);
    }

    @Unique
    //~ if = 1.8.9 'Component' -> 'Text'
    private boolean ocfg$post(Component message) {
        ocfg$chatEvent = null;
        ocfg$readOnly = false;
        ocfg$nativeMessage = message;
        ocfg$postedMessage = null;

        if (!EventManager.INSTANCE.hasListeners(ChatEvent.Receive.class)) {
            return false;
        }

        //~ if = 1.8.9 'net.kyori.adventure.text.Component' -> 'Component'
        net.kyori.adventure.text.Component adventure;
        try {
            adventure = ocfg$toAdventure(message);
        } catch (Throwable t) {
            ocfg$warn("Failed to convert a chat message for ChatEvent.Receive; passing it through unchanged", t);
            return false;
        }

        boolean readOnly = ocfg$readOnly;
        ChatEvent.Receive event = new ChatEvent.Receive(adventure);
        EventManager.INSTANCE.post(event);

        ocfg$chatEvent = event;
        ocfg$readOnly = readOnly;
        ocfg$nativeMessage = message;
        ocfg$postedMessage = adventure;
        return event.cancelled;
    }

    /**
     * Applies the message the listeners left behind then drops the references so a later call cannot
     * pick up a stale event if the two HEAD injectors apply in the opposite order
     */
    @Unique
    //~ if = 1.8.9 'Component' -> 'Text'
    private Component ocfg$consume(Component message) {
        ChatEvent.Receive event = ocfg$chatEvent;
        //~ if = 1.8.9 'net.kyori.adventure.text.Component' -> 'Component'
        net.kyori.adventure.text.Component posted = ocfg$postedMessage;
        //~ if = 1.8.9 'Component' -> 'Text'
        Component original = ocfg$nativeMessage;
        ocfg$chatEvent = null;
        boolean readOnly = ocfg$readOnly;
        ocfg$postedMessage = null;
        ocfg$nativeMessage = null;
        ocfg$readOnly = false;

        if (event == null) return message;
        //~ if = 1.8.9 'net.kyori.adventure.text.Component' -> 'Component'
        net.kyori.adventure.text.Component result = event.getMessage();
        if (result == posted || result.equals(posted)) return original != null ? original : message;
        if (readOnly) {
            ocfg$logger().debug("Ignoring a ChatEvent.Receive edit of a message with click events Adventure cannot represent");
            return original != null ? original : message;
        }
        try {
            return ComponentConverter.toNative(result);
        } catch (Throwable t) {
            ocfg$warn("Failed to convert a chat message edited by a ChatEvent.Receive listener", t);
            return original != null ? original : message;
        }
    }

    @Unique
    //~ if = 1.8.9 'net.kyori.adventure.text.Component' -> 'Component', 'Component message' -> 'Text message'
    private net.kyori.adventure.text.Component ocfg$toAdventure(Component message) {
        //? if > 1.8.9 {
        try {
            return ComponentConverter.toAdventure(message);
        } catch (RuntimeException e) {
            ocfg$readOnly = true;
            return ComponentConverter.toAdventureWithoutBrokenClickEvents(message);
        }
        //?} else
        //return ComponentConverter.toAdventure(message);
    }

    @Unique
    private static Logger ocfg$logger() {
        return LogManager.getLogger("OneConfig/Chat");
    }

    @Unique
    private static void ocfg$warn(String message, Throwable t) {
        if (ocfg$warned) {
            ocfg$logger().debug(message, t);
        } else {
            ocfg$warned = true;
            ocfg$logger().warn(message + " (further failures are only logged at debug level)", t);
        }
    }
}
