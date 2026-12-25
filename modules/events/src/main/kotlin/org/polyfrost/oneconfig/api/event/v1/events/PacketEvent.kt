package org.polyfrost.oneconfig.api.event.v1.events

// abstract so that nobody posts it directly
@Suppress("AbstractClassCanBeConcreteClass")
public abstract class PacketEvent public constructor(private val packet: Any) : Event.Cancellable() {

    public class Send public constructor(packet: Any) : PacketEvent(packet)

    public class Receive public constructor(packet: Any) : PacketEvent(packet)

    /**
     * This is a Duck method because Minecraft versions differ
     * It returns the `Packet` of the running Minecraft version
     */
    // the event is shared by every Minecraft version, so the caller names the type
    @Suppress("UNCHECKED_CAST")
    public open fun <T> getPacket(): T = packet as T

    public open operator fun component1(): Any = packet
}
