package org.polyfrost.oneconfig.api.event.v1.events

// abstract so that nobody posts it directly
@Suppress("AbstractClassCanBeConcreteClass")
public abstract class RenderLivingEvent public constructor(
    public open val entity: Any,
    public open val partialTicks: Float,
    public open val x: Double,
    public open val y: Double,
    public open val z: Double,
) : Event.Cancellable() {

    public open class Pre public constructor(entity: Any, partialTicks: Float, x: Double, y: Double, z: Double) : RenderLivingEvent(entity, partialTicks, x, y, z)

    public open class Post public constructor(entity: Any, partialTicks: Float, x: Double, y: Double, z: Double) : RenderLivingEvent(entity, partialTicks, x, y, z)
}
