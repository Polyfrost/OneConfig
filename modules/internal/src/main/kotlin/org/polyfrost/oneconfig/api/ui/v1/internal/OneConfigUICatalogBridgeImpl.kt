package org.polyfrost.oneconfig.api.ui.v1.internal

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import org.polyfrost.compose.render.PolyBitmap
import org.polyfrost.oneconfig.api.ui.v1.catalog.EffectDescriptor
import org.polyfrost.oneconfig.api.ui.v1.catalog.ItemDescriptor
import org.polyfrost.oneconfig.api.ui.v1.catalog.ItemIconHandle
import org.polyfrost.oneconfig.internal.ui.components.effect.EffectCatalog
import org.polyfrost.oneconfig.internal.ui.components.item.ItemCatalog
import org.polyfrost.oneconfig.internal.ui.components.effect.EffectIcon as InternalEffectIcon
import org.polyfrost.oneconfig.internal.ui.components.effect.rememberEffectCatalog as internalRememberEffectCatalog
import org.polyfrost.oneconfig.internal.ui.components.item.ItemIcon as InternalItemIcon
import org.polyfrost.oneconfig.internal.ui.components.item.rememberItemCatalog as internalRememberItemCatalog
import org.polyfrost.oneconfig.internal.ui.components.item.rememberItemIconHandle as internalRememberItemIconHandle

class OneConfigUICatalogBridgeImpl : OneConfigUICatalogBridge {
    override fun effects(): List<EffectDescriptor> = EffectCatalog.effects()

    override fun effectIcon(id: String): PolyBitmap? = EffectCatalog.icon(id)

    override fun items(): List<ItemDescriptor> = ItemCatalog.items()

    @Composable
    override fun rememberEffectCatalog(key: Any?): List<EffectDescriptor> = internalRememberEffectCatalog(key)

    @Composable
    override fun EffectIcon(id: String, modifier: Modifier, alpha: Float, placeholder: String) =
        InternalEffectIcon(id, modifier, alpha, placeholder)

    @Composable
    override fun rememberItemCatalog(key: Any?): List<ItemDescriptor> = internalRememberItemCatalog(key)

    @Composable
    override fun rememberItemIconHandle(id: String): ItemIconHandle? = internalRememberItemIconHandle(id)

    @Composable
    override fun <T : ItemIconHandle> rememberItemIconHandle(key: Any?, open: () -> T?): T? =
        internalRememberItemIconHandle(key, open)

    @Composable
    override fun ItemIcon(itemIcon: ItemIconHandle?, modifier: Modifier, framed: Boolean, alpha: Float, placeholder: String) =
        InternalItemIcon(itemIcon, modifier, framed, alpha, placeholder)
}
