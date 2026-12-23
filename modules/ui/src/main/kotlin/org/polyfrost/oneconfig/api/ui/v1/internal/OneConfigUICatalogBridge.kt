package org.polyfrost.oneconfig.api.ui.v1.internal

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import org.polyfrost.compose.render.PolyBitmap
import org.polyfrost.oneconfig.api.ui.v1.ExperimentalOneConfigUiApi
import org.polyfrost.oneconfig.api.ui.v1.InternalOneConfigUiApi
import org.polyfrost.oneconfig.api.ui.v1.catalog.EffectDescriptor
import org.polyfrost.oneconfig.api.ui.v1.catalog.ItemDescriptor
import org.polyfrost.oneconfig.api.ui.v1.catalog.ItemIconHandle

@ExperimentalOneConfigUiApi
@InternalOneConfigUiApi
public interface OneConfigUICatalogBridge {
    public fun effects(): List<EffectDescriptor>

    public fun effectIcon(id: String): PolyBitmap?

    public fun items(): List<ItemDescriptor>

    @Composable
    public fun rememberEffectCatalog(key: Any?): List<EffectDescriptor>

    @Composable
    public fun EffectIcon(id: String, modifier: Modifier, alpha: Float, placeholder: String)

    @Composable
    public fun rememberItemCatalog(key: Any?): List<ItemDescriptor>

    @Composable
    public fun rememberItemIconHandle(id: String): ItemIconHandle?

    @Composable
    public fun <T : ItemIconHandle> rememberItemIconHandle(key: Any?, open: () -> T?): T?

    @Composable
    public fun ItemIcon(itemIcon: ItemIconHandle?, modifier: Modifier, framed: Boolean, alpha: Float, placeholder: String)
}

@ExperimentalOneConfigUiApi
private val loadedCatalogBridge: OneConfigUICatalogBridge? by lazy {
    loadBridge(OneConfigUICatalogBridge::class.java, "OneConfig effect and item catalogs cannot be used")
}

@ExperimentalOneConfigUiApi
internal fun catalogBridge(): OneConfigUICatalogBridge =
    loadedCatalogBridge ?: error("No OneConfigUICatalogBridge is available; OneConfig effect and item catalogs cannot be used")
