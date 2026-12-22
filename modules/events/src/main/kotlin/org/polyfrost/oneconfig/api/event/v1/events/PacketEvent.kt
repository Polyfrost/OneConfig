package org.polyfrost.oneconfig.api.event.v1.events

// abstract so that nobody posts it directly
@Suppress("AbstractClassCanBeConcreteClass")
public abstract class PacketEvent public constructor(private val packet: Any) : Event.Cancellable() {

    /**
     * Posted once for every packet the client sends, right before it goes out. Packets sent by the
     * integrated server are not included.
     *
     * Handlers run on the thread that sends the packet. That is usually the client thread, but login
     * packets and keep-alive replies, for example, can be sent from network threads.
     *
     * Cancelling drops the packet, and a callback passed along with it never runs. Packets the
     * connection depends on are still posted, but cancelling them has no effect:
     * - everything sent before the player joins or while the server reconfigures the client
     * - replies to keep-alives, pings, and rejected inventory clicks
     * - on versions above 1.8.9, chat messages, signed commands, and chat and chunk acknowledgements,
     *   because the server tracks these in order
     *
     * To stop a chat message on any version, cancel [ChatEvent.Send] instead. It is posted before the
     * message is signed.
     */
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
