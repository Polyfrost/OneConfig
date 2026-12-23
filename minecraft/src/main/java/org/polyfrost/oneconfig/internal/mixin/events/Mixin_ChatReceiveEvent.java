package org.polyfrost.oneconfig.internal.mixin.events;

import dev.deftu.textile.Text;
import dev.deftu.textile.minecraft.platform.VanillaText;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.polyfrost.oneconfig.api.event.v1.EventManager;
import org.polyfrost.oneconfig.api.event.v1.events.ChatEvent;
import org.polyfrost.oneconfig.api.platform.v1.Platform;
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
/*import net.minecraft.client.gui.chat.ChatGui;
*///?}

//~ if = 1.8.9 'ChatComponent' -> 'ChatGui'
@Mixin(ChatComponent.class)
public abstract class Mixin_ChatReceiveEvent {
    @Unique private static volatile boolean ocfg$warned;
    @Unique private ChatEvent.Receive ocfg$chatEvent;
    //~ if = 1.8.9 'Component' -> 'net.minecraft.text.Text'
    @Unique private Component ocfg$nativeMessage;
    @Unique private Text ocfg$postedText;
    @Unique private int ocfg$postedHash;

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
    //private void chatReceiveCallback(net.minecraft.text.Text message, int id, CallbackInfo ci) {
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
    //~ if = 1.8.9 'Component' -> 'net.minecraft.text.Text'
    public Component modifyMessage(Component message) {
        return ocfg$consume(message);
    }

    @Unique
    //~ if = 1.8.9 'Component' -> 'net.minecraft.text.Text'
    private boolean ocfg$post(Component message) {
        ocfg$chatEvent = null;
        ocfg$nativeMessage = message;
        ocfg$postedText = null;

        if (!EventManager.INSTANCE.hasListeners(ChatEvent.Receive.class)) {
            return false;
        }

        Text text;
        int hash;
        try {
            text = (Text) Platform.compatibility().wrapPlatformText(message);
            hash = text.hashCode();
        } catch (Throwable t) {
            ocfg$warn("Failed to convert a chat message for ChatEvent.Receive; passing it through unchanged", t);
            return false;
        }

        ChatEvent.Receive event = new ChatEvent.Receive(text);
        EventManager.INSTANCE.post(event);

        ocfg$chatEvent = event;
        ocfg$nativeMessage = message;
        ocfg$postedText = text;
        ocfg$postedHash = hash;
        return event.cancelled;
    }

    /**
     * Applies the message the listeners left behind then drops the references so a later call cannot
     * pick up a stale event if the two HEAD injectors apply in the opposite order
     */
    @Unique
    //~ if = 1.8.9 'Component' -> 'net.minecraft.text.Text'
    private Component ocfg$consume(Component message) {
        ChatEvent.Receive event = ocfg$chatEvent;
        Text posted = ocfg$postedText;
        //~ if = 1.8.9 'Component' -> 'net.minecraft.text.Text'
        Component original = ocfg$nativeMessage;
        ocfg$chatEvent = null;
        ocfg$postedText = null;
        ocfg$nativeMessage = null;

        if (event == null) return message;
        try {
            Text result = event.getText();
            boolean unchanged = (result == posted || result.equals(posted)) && result.hashCode() == ocfg$postedHash;
            if (!unchanged) return VanillaText.convert(result);
        } catch (Throwable t) {
            ocfg$warn("Failed to convert a chat message edited by a ChatEvent.Receive listener", t);
        }
        return original != null ? original : message;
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
