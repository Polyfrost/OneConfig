package org.polyfrost.oneconfig.api.event.v1.events

// abstract so that nobody posts it directly
@Suppress("AbstractClassCanBeConcreteClass")
public abstract class HudEvent private constructor(@JvmField public val opened: Boolean) : Event {

    public class Tab private constructor(opened: Boolean) : HudEvent(opened) {

        public companion object {
            @JvmField public val OPENED: Tab = Tab(true)
            @JvmField public val CLOSED: Tab = Tab(false)
        }
    }

    public class Debug private constructor(opened: Boolean) : HudEvent(opened) {

        public companion object {
            @JvmField public val OPENED: Debug = Debug(true)
            @JvmField public val CLOSED: Debug = Debug(false)
        }
    }

    public open operator fun component1(): Boolean = opened
}
