package org.polyfrost.oneconfig.api.config.v1.annotations

@Retention(AnnotationRetention.RUNTIME)
@Target(AnnotationTarget.FUNCTION, AnnotationTarget.PROPERTY_GETTER, AnnotationTarget.PROPERTY_SETTER)
@MustBeDocumented
public annotation class TranslatedDefault(
    public val value: String,
)
