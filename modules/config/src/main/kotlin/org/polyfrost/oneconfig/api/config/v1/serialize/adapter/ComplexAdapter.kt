package org.polyfrost.oneconfig.api.config.v1.serialize.adapter

public abstract class ComplexAdapter<Type> : Adapter<Type, Map<String, @JvmSuppressWildcards Any>>() {
    // a class literal can't carry type arguments
    @Suppress("UNCHECKED_CAST")
    final override val outputClass: Class<Map<String, @JvmSuppressWildcards Any>>
        get() = Map::class.java as Class<*> as Class<Map<String, @JvmSuppressWildcards Any>>
}
