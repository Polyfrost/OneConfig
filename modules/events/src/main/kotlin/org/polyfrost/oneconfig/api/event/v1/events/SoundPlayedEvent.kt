package org.polyfrost.oneconfig.api.event.v1.events

public open class SoundPlayedEvent public constructor(public open val name: String, private val category: Any?, private var sound: Any) : Event {

    // the event is shared by every Minecraft version, so the caller names the type
    @Suppress("UNCHECKED_CAST")
    public open fun <T> getCategory(): T? = category as T?

    // the event is shared by every Minecraft version, so the caller names the type
    @Suppress("UNCHECKED_CAST")
    public open fun <T> getSound(): T = sound as T

    public open fun setSound(sound: Any) {
        this.sound = sound
    }
}
