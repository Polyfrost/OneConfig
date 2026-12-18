package org.polyfrost.oneconfig.api.ui.v1.catalog

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import org.polyfrost.compose.render.PolyBitmap
import org.polyfrost.oneconfig.api.ui.v1.ExperimentalOneConfigUiApi
import org.polyfrost.oneconfig.api.ui.v1.components.PickerEntry
import org.polyfrost.oneconfig.api.ui.v1.internal.catalogBridge
import java.util.Collections
import java.util.Locale

@ExperimentalOneConfigUiApi
public enum class EffectCategory { BENEFICIAL, NEUTRAL, HARMFUL }

/** A status effect, identified by its registry ID such as `minecraft:speed`, with the localized name players see. */
@ExperimentalOneConfigUiApi
public data class EffectDescriptor(
    override val id: String,
    override val displayName: String,
    val category: EffectCategory,
) : PickerEntry

/**
 * The status effects the running game knows about. Empty on platforms that cannot list them.
 *
 * The list is read from the registry on first use and kept, so do not call this before the game has started.
 */
@ExperimentalOneConfigUiApi
public object EffectCatalog {
    public fun effects(): List<EffectDescriptor> =
        Collections.unmodifiableList(catalogBridge().effects())

    /**
     * The icon for [id], or `null` when the effect is unknown or its icons are not loaded.
     * The bitmap is shared with OneConfig's icon cache, so copy its pixels before changing them.
     */
    public fun icon(id: String): PolyBitmap? = catalogBridge().effectIcon(id)
}

/**
 * The effect catalog without duplicates, sorted by name so tiles keep their place between recompositions.
 * It is read again when resources reload and whenever [key] changes.
 */
@ExperimentalOneConfigUiApi
@Composable
public fun rememberEffectCatalog(key: Any? = Unit): List<EffectDescriptor> = catalogBridge().rememberEffectCatalog(key)

/** The icon for the effect [id], or the [placeholder] icon while it is unknown. */
@ExperimentalOneConfigUiApi
@Composable
public fun EffectIcon(
    id: String,
    modifier: Modifier = Modifier,
    alpha: Float = 1f,
    placeholder: String = "eye-off",
) {
    catalogBridge().EffectIcon(id, modifier, alpha, placeholder)
}

/** Lowercases and trims [id], and puts bare IDs such as `speed` in the `minecraft` namespace. */
@ExperimentalOneConfigUiApi
public fun normalizeEffectId(id: String): String {
    val trimmed = id.trim().lowercase(Locale.ROOT)
    return if (trimmed.isEmpty() || ':' in trimmed) trimmed else "minecraft:$trimmed"
}

/** Applies [normalizeEffectId] to each ID, keeping the order and dropping blank and repeated IDs. */
@ExperimentalOneConfigUiApi
public fun normalizeEffectIds(ids: Iterable<String>): List<String> =
    ids.map(::normalizeEffectId).filter(String::isNotEmpty).distinct()
