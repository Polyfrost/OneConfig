package org.polyfrost.oneconfig.internal.utils

import java.lang.invoke.MethodHandle
import java.lang.invoke.MethodHandles
import java.lang.invoke.MethodType

// Kotlin compiles method handle calls as ones that return an object, which invokeExact would reject
object ArgentumFullscreen {
    private val IS_EXCLUSIVE: MethodHandle?
    private val SET_EXCLUSIVE: MethodHandle?

    init {
        var get: MethodHandle? = null
        var set: MethodHandle? = null
        try {
            val api = Class.forName("dev.rdh.argentum.api.config.FullscreenSettings")
            val lookup = MethodHandles.publicLookup()
            get = lookup.findStatic(api, "isExclusive", MethodType.methodType(Boolean::class.javaPrimitiveType))
            set = lookup.findStatic(api, "setExclusive", MethodType.methodType(Void.TYPE, Boolean::class.javaPrimitiveType))
        } catch (_: ReflectiveOperationException) {
            // Argentum is not installed or has no fullscreen API
        } catch (_: LinkageError) {
            // Argentum is not installed or has no fullscreen API
        }
        IS_EXCLUSIVE = get
        SET_EXCLUSIVE = set
    }

    @JvmStatic
    fun isExclusive(): Boolean? {
        if (IS_EXCLUSIVE == null) return null
        try {
            return IS_EXCLUSIVE.invoke() as Boolean?
        } catch (_: Throwable) {
            return null
        }
    }

    @JvmStatic
    fun setExclusive(exclusive: Boolean) {
        if (SET_EXCLUSIVE == null) return
        try {
            SET_EXCLUSIVE.invoke(exclusive)
        } catch (_: Throwable) {
            // the setting stays as Argentum has it
        }
    }
}
