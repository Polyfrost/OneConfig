package org.polyfrost.oneconfig.api.event.v1.events

import org.jetbrains.annotations.ApiStatus

@ApiStatus.Experimental
public open class PlayerTurnEvent public constructor(public open val yawDelta: Double, public open val pitchDelta: Double) : Event.Cancellable() {

    public open operator fun component1(): Double = yawDelta

    public open operator fun component2(): Double = pitchDelta
}
