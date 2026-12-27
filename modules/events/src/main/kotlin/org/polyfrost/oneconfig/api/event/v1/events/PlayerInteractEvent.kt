package org.polyfrost.oneconfig.api.event.v1.events

public open class PlayerInteractEvent public constructor(private val player: Any, public open val action: Action, public open val type: Type) : Event.Cancellable() {

    public enum class Action {
        LEFT,
        RIGHT
    }

    public enum class Type {
        BLOCK,
        ENTITY,
        AIR
    }

    // the event is shared by every Minecraft version, so the caller names the type
    @Suppress("UNCHECKED_CAST")
    public open fun <T> getPlayer(): T = player as T
}
