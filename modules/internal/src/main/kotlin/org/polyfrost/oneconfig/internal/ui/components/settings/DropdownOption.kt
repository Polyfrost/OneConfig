package org.polyfrost.oneconfig.internal.ui.components.settings

import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import org.polyfrost.design.ui.components.ControlSize
import org.polyfrost.design.ui.components.Select
import org.polyfrost.design.ui.components.TabItem
import org.polyfrost.design.ui.components.TabRow
import org.polyfrost.design.ui.components.TabStyle
import org.polyfrost.oneconfig.api.config.v1.Property
import org.polyfrost.oneconfig.internal.ui.api.settings.DropdownOptionData
import org.polyfrost.oneconfig.internal.ui.api.shown
import org.polyfrost.oneconfig.internal.ui.components.translated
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
        null -> NOTHING_SELECTED
        is Enum<*> -> values.indexOf(value).takeIf { it >= 0 } ?: 0
        is String -> optionValues.indexOf(value).takeIf { it >= 0 } ?: 0
        else -> value as? Int ?: 0
    }

    var selectedIdx by remember(data.prop) { mutableStateOf(indexOf(data.prop.shown())) }
    val watch = rememberPropertyWatch(Property.recast<Any>(data.prop)) { selectedIdx = indexOf(it) }

    val select: (Int) -> Unit = { index ->
        selectedIdx = index
        if (enumClass != null) {
            watch.set(values[index])
        } else if (data.prop.type == String::class.java) {
            watch.set(optionValues.getOrElse(index) { options[index] })
        } else {
            watch.set(index)
        }
    }
    if (LocalChoiceButtons.current && options.fitAsButtons()) {
        ChoiceButtons(options, selectedIdx, select, enabled)
    } else {
        Dropdown(options, selectedIdx, select, LocalOptionWidth.current, enabled, mixed = selectedIdx == NOTHING_SELECTED)
    }
}

/** What a dropdown standing for several options has selected while they differ */
private const val NOTHING_SELECTED = -1

/** Whether a dropdown with a few short choices shows them all as buttons instead */
internal val LocalChoiceButtons = staticCompositionLocalOf { false }

private const val MAX_CHOICE_BUTTONS = 5
private const val MAX_CHOICE_LETTERS = 40

private fun List<Any>.fitAsButtons(): Boolean =
    size in 2..MAX_CHOICE_BUTTONS && sumOf { it.asPlainLabel().length } <= MAX_CHOICE_LETTERS

@Composable
private fun ChoiceButtons(options: List<Any>, selected: Int, onSelect: (Int) -> Unit, enabled: Boolean) {
    TabRow(
        options.mapIndexed { index, option -> TabItem(index, option.asPlainLabel()) },
        selected,
        { if (it != selected) onSelect(it) },
        style = TabStyle.Segmented,
        size = ControlSize.Regular,
        fill = false,
        enabled = enabled,
    )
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
        placeholder = if (mixed) translated("oneconfig.control.mixed", "Mixed") else "—",
        styledLabel = styled?.let { list -> { list[it] } },
    )
}
