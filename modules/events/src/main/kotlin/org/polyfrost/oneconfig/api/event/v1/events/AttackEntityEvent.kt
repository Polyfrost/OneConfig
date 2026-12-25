package org.polyfrost.oneconfig.api.event.v1.events

import org.jetbrains.annotations.ApiStatus

@ApiStatus.Experimental
public open class AttackEntityEvent public constructor(private val player: Any, private val target: Any) : Event.Cancellable() {

    // the event is shared by every Minecraft version, so the caller names the type
    @Suppress("UNCHECKED_CAST")
    public open fun <T> getPlayer(): T = player as T

    // the event is shared by every Minecraft version, so the caller names the type
    @Suppress("UNCHECKED_CAST")
    public open fun <T> getTarget(): T = target as T
}
