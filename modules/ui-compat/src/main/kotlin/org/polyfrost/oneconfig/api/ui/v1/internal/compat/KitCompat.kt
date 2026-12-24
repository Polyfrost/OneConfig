// keeps the deprecated UI kit working on top of design-ui
@file:Suppress("DEPRECATION")

package org.polyfrost.oneconfig.api.ui.v1.internal.compat

import java.lang.ref.WeakReference
import java.util.Collections
import java.util.WeakHashMap

@Deprecated("Part of the old OneConfig UI kit. This will be removed in a later release.")
public object KitCompat {
    private val kits: MutableMap<Any, WeakReference<Any>> = Collections.synchronizedMap(WeakHashMap())
    private val olds: MutableMap<Any, WeakReference<Any>> = Collections.synchronizedMap(WeakHashMap())

    // each object is cached with the counterpart it was created for
    @Suppress("UNCHECKED_CAST")
    public fun <T : Any> kit(old: Any, create: () -> T): T {
        kits[old]?.get()?.let { return it as T }
        val made = create()
        kits[old] = WeakReference(made)
        olds[made] = WeakReference(old)
        return made
    }

    // each object is cached with the counterpart it was created for
    @Suppress("UNCHECKED_CAST")
    public fun <T : Any> old(kit: Any, create: () -> T): T {
        olds[kit]?.get()?.let { return it as T }
        val made = create()
        olds[kit] = WeakReference(made)
        kits[made] = WeakReference(kit)
        return made
    }
}
