package org.polyfrost.oneconfig.internal.mixin.events;

import io.netty.channel.ChannelHandlerContext;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.Packet;
import org.polyfrost.oneconfig.api.event.v1.EventManager;
import org.polyfrost.oneconfig.api.event.v1.events.PacketEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

//? if > 1.8.9 {
import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBundlePacket;
import java.util.ArrayList;
import java.util.List;
//?}

@Mixin(Connection.class)
public class Mixin_ReceivePacketEvent {
    @Inject(method = "channelRead0(Lio/netty/channel/ChannelHandlerContext;Lnet/minecraft/network/protocol/Packet;)V", at = @At("HEAD"), cancellable = true)
    //? if > 1.8.9 {
    private void oneconfig$packetReceiveCallback(ChannelHandlerContext ctx, Packet<?> packet, CallbackInfo ci, @Local(argsOnly = true) LocalRef<Packet<?>> handled) {
    //?} else
    //private void oneconfig$packetReceiveCallback(ChannelHandlerContext ctx, Packet<?> packet, CallbackInfo ci) {
        if (!EventManager.INSTANCE.hasListeners(PacketEvent.Receive.class)) return;
        if (oneconfig$post(packet)) {
            ci.cancel();
            return;
        }
        //? if > 1.8.9 {
        if (packet instanceof ClientboundBundlePacket bundle) {
            List<Packet<? super ClientGamePacketListener>> kept = new ArrayList<>();
            boolean dropped = false;
            for (Packet<? super ClientGamePacketListener> bundled : bundle.subPackets()) {
                if (oneconfig$post(bundled)) dropped = true;
                else kept.add(bundled);
            }
            if (dropped) handled.set(new ClientboundBundlePacket(kept));
        }
        //?}
    }

    @Unique
    private static boolean oneconfig$post(Packet<?> packet) {
        PacketEvent.Receive event = new PacketEvent.Receive(packet);
        EventManager.INSTANCE.post(event);
        return event.cancelled;
    }
}
