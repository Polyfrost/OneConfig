package org.polyfrost.oneconfig.internal.ui.components

import org.polyfrost.oneconfig.api.config.v1.Node
import org.polyfrost.oneconfig.api.platform.v1.Platform
import org.polyfrost.oneconfig.api.ui.v1.page.PageText

internal fun translationKeyOrNull(value: Any?): String? {
    val text = (value as? String)?.trim()?.takeIf { it.isNotEmpty() } ?: return null
    if (text.indexOf('.') < 0 || text.any { it.isWhitespace() }) return null
    return if (Platform.i18n().hasTranslation(text)) text else null
}

fun translated(key: String, fallback: String): String =
    if (Platform.i18n().hasTranslation(key)) Platform.i18n().translateString(key) else fallback

fun localizedText(key: String?, fallback: Any?): Any {
    val translationKey = key?.trim()?.takeIf { it.isNotEmpty() }
        ?: return translationKeyOrNull(fallback)?.let { Platform.i18n().translate(it) } ?: fallback ?: ""
    return Platform.i18n().translate(translationKey, fallback ?: translationKey)
}

fun localizedString(key: String?, fallback: Any?): String {
    val translationKey = key?.trim()?.takeIf { it.isNotEmpty() }
    if (translationKey != null && Platform.i18n().hasTranslation(translationKey)) {
        return Platform.i18n().translateString(translationKey)
    }
    translationKeyOrNull(fallback)?.let { return Platform.i18n().translateString(it) }
    return fallback?.asRenderText() ?: translationKey.orEmpty()
}

/**
 * Translates [value] when it is a bare translation key such as `some.mod.option` and otherwise returns it
 * unchanged
 *
 * Use at any display site reading a raw string that mods may have filled with a translation key
 */
fun localizedValue(value: Any?): Any? =
    translationKeyOrNull(value)?.let { Platform.i18n().translate(it) } ?: value

/** [localizedValue] for sites which need a plain string */
fun localizedLabel(text: String?): String? =
    translationKeyOrNull(text)?.let { Platform.i18n().translateString(it) } ?: text

fun Node.localizedTitle(): Any = localizedText(getMetadata("titleKey"), title ?: id ?: "")

fun Node.localizedDescription(): Any? {
    val key = getMetadata<String>("descriptionKey")
    if (key.isNullOrBlank() && description == null) return null
    return localizedText(key, description)
}

fun Node.localizedGroup(metadataKey: String, keyMetadataKey: String, default: String): String {
    val args = formatArgs(getMetadata<Any?>("${metadataKey}Args"))
        ?: return localizedString(getMetadata(keyMetadataKey), getMetadata<String>(metadataKey) ?: default)
    val fallback = getMetadata<String>(metadataKey) ?: default
    val key = getMetadata<String>(keyMetadataKey)?.trim()?.takeIf { it.isNotEmpty() } ?: translationKeyOrNull(fallback)
    return runCatching { translated(key.orEmpty(), fallback, *args) }.getOrDefault(fallback)
}

private fun formatArgs(value: Any?): Array<Any?>? = when (value) {
    null -> null
    is Array<*> -> arrayOf(*value)
    is Iterable<*> -> value.toList().toTypedArray()
    else -> arrayOf(value)
}

fun translated(key: String, fallback: String, vararg args: Any?): String =
    if (Platform.i18n().hasTranslation(key)) Platform.i18n().translateString(key, *args)
    else if (args.isEmpty()) fallback
    else fallback.format(*args)

fun translated(key: String, fallback: String, vararg values: Pair<String, Any?>): String =
    Platform.i18n().translateNamed(key, fallback, values.toMap())

fun PageText.resolve(): String {
    val key = key ?: return fallback
    return translated(key, fallback)
}
