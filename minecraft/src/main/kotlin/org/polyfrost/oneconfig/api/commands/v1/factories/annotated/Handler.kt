package org.polyfrost.oneconfig.api.commands.v1.factories.annotated

/**
 * Marks a method as an executor inside a (sub)command
 */
@Target(AnnotationTarget.FUNCTION, AnnotationTarget.PROPERTY_GETTER, AnnotationTarget.PROPERTY_SETTER)
@Retention(AnnotationRetention.RUNTIME)
annotation class Handler(

    /**
     * Overrides the name this executor is given in the command tree
     *
     * Defaults to the method name
     */
    vararg val value: String = [],

    val description: String = "",
)
