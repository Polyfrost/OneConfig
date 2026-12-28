package org.polyfrost.oneconfig.api.event.v1.events

import org.jetbrains.annotations.ApiStatus

@ApiStatus.Experimental
public open class PlaceBlockEvent public constructor(
    private val player: Any,
    private val level: Any,
    private val pos: Any,
    private val state: Any,
) : Event {

    // the event is shared by every Minecraft version, so the caller names the type
    @Suppress("UNCHECKED_CAST")
    public open fun <T> getPlayer(): T = player as T

    // the event is shared by every Minecraft version, so the caller names the type
    @Suppress("UNCHECKED_CAST")
    public open fun <T> getLevel(): T = level as T

    // the event is shared by every Minecraft version, so the caller names the type
    @Suppress("UNCHECKED_CAST")
    public open fun <T> getPos(): T = pos as T

    // the event is shared by every Minecraft version, so the caller names the type
    @Suppress("UNCHECKED_CAST")
    public open fun <T> getState(): T = state as T
}
