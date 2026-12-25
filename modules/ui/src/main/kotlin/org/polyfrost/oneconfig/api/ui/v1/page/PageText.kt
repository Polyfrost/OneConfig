@file:OptIn(ExperimentalOneConfigUiApi::class)

package org.polyfrost.oneconfig.api.ui.v1.page

import androidx.compose.runtime.Composable
import org.polyfrost.design.ui.host.DesignUi
import org.polyfrost.oneconfig.api.ui.v1.ExperimentalOneConfigUiApi
import org.polyfrost.oneconfig.api.ui.v1.InternalOneConfigUiApi
import java.util.Locale
import org.polyfrost.design.ui.components.UiText as KitUiText

@ExperimentalOneConfigUiApi
public class PageText internal constructor(public val key: String?, public val fallback: String) {
    override fun equals(other: Any?): Boolean =
        this === other || (other is PageText && other.key == key && other.fallback == fallback)

    override fun hashCode(): Int = 31 * (key?.hashCode() ?: 0) + fallback.hashCode()

    override fun toString(): String = "PageText(key=$key, fallback=$fallback)"

    public companion object {
        @JvmStatic
        public fun translatable(key: String, fallback: String): PageText {
            require(key.isNotBlank()) { "Translation key must not be blank" }
            return PageText(key, fallback)
        }

        @JvmStatic
        public fun literal(text: String): PageText = PageText(null, text)
    }
}

@ExperimentalOneConfigUiApi
// public API that stays composable for callers
@Suppress("UnnecessaryComposable")
@Composable
public fun PageText.resolve(): String = translate()

@InternalOneConfigUiApi
public fun PageText.translate(): String {
    val key = key ?: return fallback
    return runCatching { DesignUi.host.translate(key) }.getOrNull() ?: fallback
}

@InternalOneConfigUiApi
public fun PageText.toUiText(): KitUiText {
    val key = key ?: return KitUiText.literal(fallback)
    return KitUiText.translatable(key, fallback)
}

@InternalOneConfigUiApi
public fun KitUiText.toPageText(): PageText {
    val key = key
    val value = value
    return when {
        value == null && key == null -> PageText.literal(fallback)
        value == null && key != null && args.isEmpty() -> PageText.translatable(key, fallback)
        value != null -> PageText.literal(runCatching { DesignUi.host.resolveText(value) }.getOrNull() ?: fallback)
        else -> {
            val translated = key?.let { runCatching { DesignUi.host.translate(it, *args.toTypedArray()) }.getOrNull() }
            PageText.literal(translated ?: runCatching { fallback.format(Locale.getDefault(Locale.Category.FORMAT), *args.toTypedArray()) }.getOrDefault(fallback))
        }
    }
}
