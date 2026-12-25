package org.polyfrost.oneconfig.internal.mixin.events;

import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.Packet;
import org.polyfrost.oneconfig.api.event.v1.EventManager;
import org.polyfrost.oneconfig.api.event.v1.events.PacketEvent;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

//? if > 1.8.9 {
import net.minecraft.network.ConnectionProtocol;
import net.minecraft.network.PacketListener;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.common.ServerboundKeepAlivePacket;
import net.minecraft.network.protocol.common.ServerboundPongPacket;
import net.minecraft.network.protocol.game.ServerboundAcceptTeleportationPacket;
import net.minecraft.network.protocol.game.ServerboundChatAckPacket;
import net.minecraft.network.protocol.game.ServerboundChatCommandSignedPacket;
import net.minecraft.network.protocol.game.ServerboundChatPacket;
import net.minecraft.network.protocol.game.ServerboundChatSessionUpdatePacket;
import net.minecraft.network.protocol.game.ServerboundChunkBatchReceivedPacket;
//? if >= 1.21.11 {
import net.minecraft.network.protocol.game.ServerboundClientTickEndPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket;
//?}
//?} else {
/*import net.minecraft.network.NetworkProtocol;
import net.minecraft.network.PacketFlow;
import net.minecraft.network.packet.c2s.play.InventoryMenuConfirmC2SPacket;
import net.minecraft.network.packet.c2s.play.KeepAliveC2SPacket;
*///?}

@Mixin(Connection.class)
public abstract class Mixin_SendPacketEvent {

    //~ if = 1.8.9 'receiving' -> 'flow'
    @Shadow @Final private PacketFlow receiving;

    //? if > 1.8.9
    @Shadow private volatile PacketListener packetListener;

    // the public overloads call each other and queue packets until connected, but all of them end up here once
    //~ if = 1.8.9 'sendPacket' -> 'doSend'
    @Inject(method = "sendPacket", at = @At("HEAD"), cancellable = true)
    private void oneconfig$packetSendCallback(CallbackInfo ci, @Local(argsOnly = true) Packet<?> packet) {
        //? if > 1.8.9
        if (oneconfig$isOrderedChat(packet)) return;
        if (oneconfig$post(packet) && !oneconfig$isRequired(packet)) {
            ci.cancel();
        }
    }

    //? if > 1.8.9 {
    // a handler may send chat itself, which the server rejects if it overtakes the chat it was created after
    @Inject(method = "sendPacket", at = @At("TAIL"))
    private void oneconfig$chatPacketSendCallback(CallbackInfo ci, @Local(argsOnly = true) Packet<?> packet) {
        if (oneconfig$isOrderedChat(packet)) oneconfig$post(packet);
    }

    @Unique
    private static boolean oneconfig$isOrderedChat(Packet<?> packet) {
        return packet instanceof ServerboundChatPacket
                || packet instanceof ServerboundChatCommandSignedPacket
                || packet instanceof ServerboundChatAckPacket
                || packet instanceof ServerboundChatSessionUpdatePacket;
    }
    //?}

    @Unique
    private boolean oneconfig$post(Packet<?> packet) {
        // the integrated server sends through this class too
        //~ if = 1.8.9 'receiving' -> 'flow'
        if (receiving != PacketFlow.CLIENTBOUND || !EventManager.INSTANCE.hasListeners(PacketEvent.Send.class)) return false;
        PacketEvent.Send event = new PacketEvent.Send(packet);
        EventManager.INSTANCE.post(event);
        return event.cancelled;
    }

    // without these the server stops responding, ignores the player's input, or kicks the player
    @Unique
    private boolean oneconfig$isRequired(Packet<?> packet) {
        //? if > 1.8.9 {
        return packetListener == null || packetListener.protocol() != ConnectionProtocol.PLAY
                || packet.isTerminal()
                //? if >= 1.21.11 {
                || packet instanceof ServerboundPlayerLoadedPacket
                || packet instanceof ServerboundClientTickEndPacket
                //?}
                || packet instanceof ServerboundKeepAlivePacket
                || packet instanceof ServerboundPongPacket
                || packet instanceof ServerboundAcceptTeleportationPacket
                || packet instanceof ServerboundChunkBatchReceivedPacket;
        //?} else {
        /*return NetworkProtocol.byPacket(packet) != NetworkProtocol.PLAY
                || packet instanceof KeepAliveC2SPacket
                || packet instanceof InventoryMenuConfirmC2SPacket;
        *///?}
    }

}
