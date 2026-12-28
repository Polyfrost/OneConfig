package org.polyfrost.oneconfig.internal.ui.components.settings

import androidx.compose.foundation.layout.RowScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import org.polyfrost.design.ui.components.TextField
import org.polyfrost.design.ui.internal.themes.LocalTheme
import org.polyfrost.oneconfig.internal.ui.api.settings.TextListOptionData

@Composable
fun TextListOption(data: TextListOptionData) {
    val regex = remember(data.regex) { data.regex?.let { runCatching { Regex(it) }.getOrNull() } }
    fun isValid(value: String) = value.isEmpty() || regex == null || regex.matches(value)

    val state = rememberListEntries(data.prop, { data.strings() }) { values ->
        data.setElements(values.filter { it.isNotBlank() && isValid(it) })
        // a value may be rejected until it is typed out, so the rows keep it
        false
    }

    ListOptionContainer(
        state = state,
        reorderable = data.reorderable,
        maxEntries = data.maxEntries,
        addText = data.addText,
        onAdd = { state.add("") },
        invalid = { !isValid(it) },
    ) { entry, ctx ->
        EntryTextField(
            value = entry.value,
            placeholder = data.placeholder,
            ctx = ctx,
            onValueChange = { state.update(entry.id, it) },
        )
    }
}

@Composable
internal fun RowScope.EntryTextField(
    value: String,
    placeholder: String?,
    ctx: ListRowContext,
    onValueChange: (String) -> Unit,
) {
    TextField(
        value,
        onValueChange,
        Modifier.weight(1f),
        placeholder = placeholder,
        framed = false,
        fontSize = LocalTheme.current.typography.label.fontSize,
        interactionSource = ctx.fieldInteraction,
    )
}
