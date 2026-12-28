// the TODO marks a known gap in the color picker
@file:Suppress("ForbiddenComment")

package org.polyfrost.oneconfig.internal.ui.components.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import org.polyfrost.compose.render.PolyColor
import org.polyfrost.design.ui.a11y.Motion
import org.polyfrost.design.ui.components.ColorSwatchButton
import org.polyfrost.design.ui.components.MenuEntry
import org.polyfrost.design.ui.components.MenuSeparator
import org.polyfrost.design.ui.components.colorSwatchMenu
import org.polyfrost.design.ui.components.contextMenu
import org.polyfrost.design.ui.components.control
import org.polyfrost.design.ui.components.toPolyColor
import org.polyfrost.design.ui.internal.components.ChromaColorAnimation
import org.polyfrost.design.ui.internal.components.ColorPickerModel
import org.polyfrost.design.ui.internal.components.Icon
import org.polyfrost.design.ui.internal.components.animatedFrame
import org.polyfrost.design.ui.internal.components.colorToHex
import org.polyfrost.design.ui.internal.components.rememberInteractionSource
import org.polyfrost.design.ui.internal.themes.LocalTheme
import org.polyfrost.design.ui.internal.themes.readableOn
import org.polyfrost.design.ui.internal.themes.updateAccent
import org.polyfrost.design.ui.theme.PolyTheme
import org.polyfrost.oneconfig.api.config.v1.Property
import org.polyfrost.oneconfig.api.ui.v1.menu.OptionMenuContributors
import org.polyfrost.oneconfig.internal.ui.api.settings.ColorOptionData
import org.polyfrost.oneconfig.internal.ui.api.shown
import org.polyfrost.oneconfig.internal.ui.components.Text
import org.polyfrost.oneconfig.internal.ui.components.translated
import org.polyfrost.design.ui.components.ColorPickerPopup as KitColorPickerPopup
import org.polyfrost.design.ui.components.Placement as KitPlacement

// TODO: make this design accurate

@Composable
fun ColorOption(data: ColorOptionData) {
    ColorOption(data, true)
}

@Composable
fun ColorOption(data: ColorOptionData, enabled: Boolean) {
    val initialValue = remember(data.prop) { data.prop.shown() }
    val initialColor = remember(data.prop, initialValue) { shownColor(initialValue, data.alpha) }
    var currentColor by remember(data.prop) { mutableStateOf(initialColor) }
    val pickerModel = remember(data.prop, initialValue) {
        ColorPickerModel(initialColor, data.alpha).apply {
            val color = initialValue as? PolyColor
            chromaEnabled = color?.chroma == true
            chromaSpeed = color?.chromaSpeed ?: 1f
            gradientEnabled = color?.gradientEnabled == true
            if (color != null) gradientColor = Color(color.gradientArgb)
        }
    }
    val watch = rememberPropertyWatch(Property.recast<Any>(data.prop)) { value ->
        val color = shownColor(value, data.alpha)
        if (value is PolyColor) pickerModel.adopt(value, color) else pickerModel.set(color)
        currentColor = pickerModel.currentColor()
    }
    fun persistColor(color: Color) {
        currentColor = pickerModel.currentColor()
        when {
            data.prop.type == Int::class.javaObjectType || data.prop.type == Int::class.javaPrimitiveType ->
                watch.set(color.toArgb())

            data.prop.type == PolyColor::class.java -> {
                watch.set(
                    PolyColor(color.toArgb(), pickerModel.chromaEnabled, pickerModel.chromaSpeed)
                        .withGradient(data.gradient && pickerModel.gradientEnabled, pickerModel.gradientColor.toArgb())
                )
                updateAccent()
            }

            data.prop.type == java.awt.Color::class.java -> {
                val argb = color.toArgb()
                watch.set(java.awt.Color(argb, true))
            }

            else -> watch.set(color)
        }
    }

    ChromaColorAnimation(pickerModel) {
        currentColor = it
        if (data.prop.type == PolyColor::class.java) updateAccent()
    }

    val polyColor = data.prop.type == PolyColor::class.java
    val onReset: (() -> Unit)? = if (optionHasDefault(data.prop)) ({ resetOption(data.prop) }) else null
    val extraEntries = { OptionMenuContributors.entriesFor(data.prop) }

    if (data.swatch) {
        val menu: (List<MenuEntry>) -> List<MenuEntry> = { base ->
            val extra = extraEntries()
            if (extra.isEmpty()) base else base + MenuSeparator + extra
        }
        if (polyColor) {
            ColorSwatchButton(
                color = pickerModel.toPolyColor(),
                onColorChanged = { picked ->
                    pickerModel.adopt(picked)
                    persistColor(pickerModel.savedColor())
                },
                hasAlpha = data.alpha,
                chromaCapable = true,
                gradientCapable = data.gradient,
                enabled = enabled,
                onReset = onReset,
                menu = menu,
            )
        } else {
            ColorSwatchButton(
                color = pickerModel.savedColor(),
                onColorChanged = { picked ->
                    pickerModel.set(picked)
                    persistColor(picked)
                },
                hasAlpha = data.alpha,
                enabled = enabled,
                onReset = onReset,
                menu = menu,
            )
        }
        return
    }

    ColorPicker(
        pickerModel,
        currentColor,
        onColorChange = ::persistColor,
        chromaCapable = polyColor,
        gradientCapable = data.gradient && polyColor,
        enabled = enabled,
        onReset = onReset,
        extraEntries = extraEntries,
    )
}

private fun shownColor(value: Any?, alpha: Boolean): Color = when (value) {
    is Color -> value
    is PolyColor -> Color(value.rawArgb).let { if (alpha) it else it.copy(alpha = 1f) }
    is Int -> Color(value).let { if (alpha) it else it.copy(alpha = 1f) }
    is java.awt.Color -> Color(
        value.red / 255f,
        value.green / 255f,
        value.blue / 255f,
        if (alpha) value.alpha / 255f else 1f
    )

    else -> Color.White
}

private fun ColorPickerModel.adopt(color: PolyColor, base: Color = Color(color.rawArgb)) {
    chromaEnabled = false
    set(base)
    chromaSpeed = color.chromaSpeed
    chromaEnabled = color.chroma
    gradientEnabled = color.gradientEnabled
    if (color.gradientEnabled) gradientColor = Color(color.gradientArgb)
}

@Composable
internal fun ColorPicker(
    model: ColorPickerModel,
    color: Color,
    onColorChange: (Color) -> Unit,
    chromaCapable: Boolean,
    gradientCapable: Boolean,
    enabled: Boolean,
    onReset: (() -> Unit)?,
    extraEntries: () -> List<MenuEntry>,
) {
    val theme = LocalTheme.current
    val interactionSource = rememberInteractionSource()
    val isHovered by interactionSource.collectIsHoveredAsState()
    var expanded by remember { mutableStateOf(false) }
    val latestOnColorChanged by rememberUpdatedState(onColorChange)
    val latestOnReset by rememberUpdatedState(onReset)

    val textColor = Motion.animateColorAsState(readableOn(color))

    val borderColor = Motion.animateColorAsState(
        if (enabled && (isHovered || expanded)) theme.textColor.copy(0.3f) else theme.borderColor
    )

    val showGradient = gradientCapable && model.gradientEnabled && !model.chromaEnabled
    val fill = if (showGradient) Brush.horizontalGradient(listOf(color, model.gradientColor)) else SolidColor(color)
    val hex = colorToHex(color)
    val spoken = "${translated("oneconfig.colour", "Colour")} #$hex"
    val disabledAlpha = PolyTheme.current.disabledAlpha

    Box(
        Modifier
            .graphicsLayer { alpha = if (enabled) 1f else disabledAlpha }
            .contextMenu(enabled) {
                val base = colorSwatchMenu(
                    model,
                    model.alphaEnabled,
                    onPaste = { pasted ->
                        model.set(pasted)
                        latestOnColorChanged(model.savedColor())
                    },
                    onReset = latestOnReset,
                )
                val extra = extraEntries()
                if (extra.isEmpty()) base else base + MenuSeparator + extra
            },
    ) {
        Row(
            modifier = Modifier
                .heightIn(min = OptionControlHeight)
                .control(
                    label = spoken,
                    onClick = { expanded = !expanded },
                    enabled = enabled,
                    shape = LocalTheme.current.shapes.field,
                    indication = false,
                    interactionSource = interactionSource,
                )
                .graphicsLayer {}
                .background(fill, LocalTheme.current.shapes.field)
                .animatedFrame(LocalTheme.current.shapes.field, border = { borderColor.value })
                .padding(horizontal = 12.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon("paintbrush", tint = { textColor.value }, modifier = Modifier.size(14.dp))
            Text(
                if (showGradient) "#$hex → #${colorToHex(model.gradientColor)}" else "#$hex",
                color = Color.Unspecified,
                fontSize = theme.typography.label.fontSize,
                colorProducer = { textColor.value },
            )
        }

        if (expanded && enabled) {
            KitColorPickerPopup(
                model,
                onColorChange,
                { expanded = false },
                placement = KitPlacement.BelowEnd,
                chromaCapable = chromaCapable,
                gradientCapable = gradientCapable,
            )
        }
    }
}
