package org.polyfrost.oneconfig.api.event.v1.events

public open class ResourceFinishedLoading private constructor() : Event {

    public companion object {
        @JvmField public val INSTANCE: ResourceFinishedLoading = ResourceFinishedLoading()
    }
}
