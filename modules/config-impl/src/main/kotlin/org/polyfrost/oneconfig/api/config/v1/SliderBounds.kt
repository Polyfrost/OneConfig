package org.polyfrost.oneconfig.api.config.v1

@JvmDefaultWithoutCompatibility
public interface SliderBounds {
    public fun min(annotatedMin: Float): Float = annotatedMin

    public fun max(annotatedMax: Float): Float = annotatedMax
}
