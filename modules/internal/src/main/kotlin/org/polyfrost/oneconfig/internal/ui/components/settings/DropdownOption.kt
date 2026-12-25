package org.polyfrost.oneconfig.internal.ui.components.settings

import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import org.polyfrost.design.ui.components.Select
import org.polyfrost.oneconfig.api.config.v1.Property
import org.polyfrost.oneconfig.internal.ui.api.settings.DropdownOptionData
import org.polyfrost.oneconfig.internal.ui.api.shown
import org.polyfrost.oneconfig.internal.ui.components.Text

@Composable
fun DropdownOption(data: DropdownOptionData) {
    DropdownOption(data, true)
}

@Composable
fun DropdownOption(data: DropdownOptionData, enabled: Boolean) {
    val enumClass = when {
        data.prop.type.isEnum -> data.prop.type
        data.prop.type.superclass?.isEnum == true -> data.prop.type.superclass
        else -> null
    }
    val values: List<Any?> = when {
        enumClass != null -> data.optionValues?.takeIf { it.isNotEmpty() } ?: enumClass.enumConstants.toList()
        else -> emptyList()
    }
    val languageStamp = languageStamp()
    val options: List<Any> = remember(data.prop, languageStamp) {
        when {
            enumClass != null -> values.mapIndexed { index, value ->
                data.options?.getOrNull(index) ?: (value as Enum<*>).name
            }
            else -> data.options ?: emptyList()
        }
    }
    val optionValues = data.optionValues ?: options

    fun indexOf(value: Any?): Int = when (value) {
        is Enum<*> -> values.indexOf(value).takeIf { it >= 0 } ?: 0
        is String -> optionValues.indexOf(value).takeIf { it >= 0 } ?: 0
        else -> value as? Int ?: 0
    }

    var selectedIdx by remember(data.prop) { mutableStateOf(indexOf(data.prop.shown())) }
    val watch = rememberPropertyWatch(Property.recast<Any>(data.prop)) { selectedIdx = indexOf(it) }

    Dropdown(options, selectedIdx, { index ->
        selectedIdx = index
        if (enumClass != null) {
            watch.set(values[index])
        } else if (data.prop.type == String::class.java) {
            watch.set(optionValues.getOrElse(index) { options[index] })
        } else {
            watch.set(index)
        }
    }, LocalOptionWidth.current, enabled)
}

/** [options] can be anything [Text] can show, such as translated text */
@Composable
fun Dropdown(
    options: List<Any>,
    selected: Int,
    onSelect: (Int) -> Unit,
    width: Dp = LocalOptionWidth.current,
    enabled: Boolean = true,
    mixed: Boolean = false,
) {
    val stamp = languageStamp()
    val labels = remember(options, stamp) { options.map { it.asPlainLabel() } }
    val styled = remember(options, stamp) { options.styledLabelsOrNull() }
    Select(
        selected = if (mixed) -1 else selected,
        options = labels.indices.toList(),
        onSelect = onSelect,
        modifier = Modifier.width(width).heightIn(min = OptionControlHeight),
        label = { labels[it] },
        enabled = enabled,
        placeholder = if (mixed) "Mixed" else "—",
        styledLabel = styled?.let { list -> { list[it] } },
    )
}
