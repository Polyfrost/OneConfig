package org.polyfrost.oneconfig.api.event.v1.events

// abstract so that nobody posts it directly
@Suppress("AbstractClassCanBeConcreteClass")
public abstract class WorldEvent private constructor(private val world: Any) : Event {

    public class Load public constructor(world: Any) : WorldEvent(world)

    public class Unload public constructor(world: Any) : WorldEvent(world)

    /**
     * This is a Duck method because Minecraft versions differ
     * It returns the client world of the running Minecraft version (`ClientLevel` in Mojang mappings)
     */
    // the event is shared by every Minecraft version, so the caller names the type
    @Suppress("UNCHECKED_CAST")
    public open fun <T> getWorld(): T = world as T

    public open operator fun component1(): Any = world
}
