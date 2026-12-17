package org.polyfrost.oneconfig.internal.mixin.events;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import io.netty.channel.ChannelHandlerContext;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.Packet;
import org.polyfrost.oneconfig.api.event.v1.EventManager;
import org.polyfrost.oneconfig.api.event.v1.events.PacketEvent;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(Connection.class)
public class Mixin_ReceivePacketEvent {
    //~ if = 1.8.9 'protocol/Packet' -> 'packet/Packet'
    @WrapMethod(method = "channelRead0(Lio/netty/channel/ChannelHandlerContext;Lnet/minecraft/network/protocol/Packet;)V")
    private void oneconfig$inline$packetReceiveCallback(ChannelHandlerContext ctx, Packet<?> packet, Operation<Void> original) {
        if (EventManager.INSTANCE.hasListeners(PacketEvent.Receive.class)) {
            PacketEvent.Receive event = new PacketEvent.Receive(packet);
            EventManager.INSTANCE.post(event);
            if (event.cancelled) return;
        }
        original.call(ctx, packet);
    }
}
