package org.polyfrost.oneconfig.internal.ui.components.effect

import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.snapshots.Snapshot
import org.polyfrost.compose.render.PolyBitmap
import org.polyfrost.oneconfig.api.ui.v1.catalog.EffectDescriptor
import org.polyfrost.oneconfig.api.ui.v1.catalog.normalizeEffectId
import java.util.ServiceLoader

interface EffectCatalogService {
    fun effects(): List<EffectDescriptor>

    fun icon(id: String): PolyBitmap?
}

object EffectCatalog {
    private val service: EffectCatalogService? by lazy {
        runCatching {
            ServiceLoader.load(EffectCatalogService::class.java, EffectCatalogService::class.java.classLoader)
                .iterator()
                .let { if (it.hasNext()) it.next() else null }
        }.getOrNull()
    }

    private val _revision = mutableIntStateOf(0)

    val revision: Int get() = _revision.intValue

    fun platformService(): EffectCatalogService? = service

    fun effects(): List<EffectDescriptor> = service?.effects().orEmpty()

    fun icon(id: String): PolyBitmap? = service?.icon(normalizeEffectId(id))

    fun invalidate() {
        Snapshot.withMutableSnapshot { _revision.intValue++ }
    }
}
