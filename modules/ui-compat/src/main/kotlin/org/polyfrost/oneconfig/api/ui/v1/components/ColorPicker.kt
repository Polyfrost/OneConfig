@file:OptIn(ExperimentalOneConfigUiApi::class, InternalOneConfigUiApi::class)
// keeps the deprecated UI kit working on top of design-ui
@file:Suppress("DEPRECATION")

package org.polyfrost.oneconfig.api.ui.v1.components

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.type
import org.polyfrost.compose.render.PolyColor
import org.polyfrost.oneconfig.api.ui.v1.ExperimentalOneConfigUiApi
import org.polyfrost.oneconfig.api.ui.v1.InternalOneConfigUiApi
import org.polyfrost.oneconfig.api.ui.v1.internal.compat.KitCompat
import org.polyfrost.oneconfig.api.ui.v1.internal.compat.MappedList
import org.polyfrost.oneconfig.api.ui.v1.internal.compat.toKit
import org.polyfrost.oneconfig.api.ui.v1.internal.compat.toOld
import org.polyfrost.design.ui.components.ColorPickerModel as KitColorPickerModel
import org.polyfrost.design.ui.components.ColorPickerPopup as KitColorPickerPopup
import org.polyfrost.design.ui.components.ColorSwatchButton as KitColorSwatchButton
import org.polyfrost.design.ui.components.colorSwatchMenu as kitColorSwatchMenu
import org.polyfrost.design.ui.components.colorToHex as kitColorToHex
import org.polyfrost.design.ui.components.rememberColorPickerModel as kitRememberColorPickerModel
import org.polyfrost.design.ui.components.toPolyColor as kitToPolyColor
import org.polyfrost.design.ui.internal.components.ColorPickerPanel as KitColorPickerPanel

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.ColorPickerModel. This will be removed in a later release.", ReplaceWith("ColorPickerModel", "org.polyfrost.design.ui.components.ColorPickerModel"))
@ExperimentalOneConfigUiApi
public open class ColorPickerModel private constructor(
    private val delegate: KitColorPickerModel?,
    // the marker only tells this constructor apart from the protected one
    @Suppress("UNUSED_PARAMETER") marker: Unit,
) {
    protected constructor() : this(null, Unit)

    internal constructor(kit: KitColorPickerModel) : this(kit, Unit)

    public constructor(initialColor: Color, hasAlpha: Boolean) : this(KitColorPickerModel(initialColor, hasAlpha), Unit)

    public constructor(initialColor: Color) : this(initialColor, true)

    public open val color: Color get() = requireNotNull(delegate).color

    public open val chroma: Boolean get() = requireNotNull(delegate).chroma

    public open val chromaSpeed: Float get() = requireNotNull(delegate).chromaSpeed

    public open val gradient: Color? get() = requireNotNull(delegate).gradient

    public open fun set(color: Color) {
        requireNotNull(delegate).set(color)
    }

    @InternalOneConfigUiApi
    public val implementation: ColorPickerModel get() = this

    internal fun kitModel(): KitColorPickerModel =
        delegate?.takeUnless { overridesModel.get(javaClass) } ?: KitCompat.kit(this) { OldColorPickerModel(this) }
}

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.rememberColorPickerModel. This will be removed in a later release.", ReplaceWith("rememberColorPickerModel(initial = initial, hasAlpha = hasAlpha)", "org.polyfrost.design.ui.components.rememberColorPickerModel"))
@ExperimentalOneConfigUiApi
@Composable
public fun rememberColorPickerModel(
    initial: Color,
    hasAlpha: Boolean = true,
): ColorPickerModel = kitRememberColorPickerModel(initial = initial, hasAlpha = hasAlpha).toOld()

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.rememberColorPickerModel. This will be removed in a later release.", ReplaceWith("rememberColorPickerModel(initial = initial, hasAlpha = hasAlpha)", "org.polyfrost.design.ui.components.rememberColorPickerModel"))
@ExperimentalOneConfigUiApi
@Composable
public fun rememberColorPickerModel(
    initial: PolyColor,
    hasAlpha: Boolean = true,
): ColorPickerModel = kitRememberColorPickerModel(initial = initial, hasAlpha = hasAlpha).toOld()

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.toPolyColor. This will be removed in a later release.", ReplaceWith("this.toPolyColor()", "org.polyfrost.design.ui.components.toPolyColor"))
@ExperimentalOneConfigUiApi
public fun ColorPickerModel.toPolyColor(): PolyColor = this.toKit().kitToPolyColor()

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.ColorPickerPopup. This will be removed in a later release.", ReplaceWith("ColorPickerPopup(model = model, onColorChanged = onColorChanged, onDismiss = onDismiss, modifier = modifier, placement = placement, chromaCapable = chromaCapable, gradientCapable = gradientCapable, onCommit = onCommit)", "org.polyfrost.design.ui.components.ColorPickerPopup"))
@ExperimentalOneConfigUiApi
@Composable
public fun ColorPickerPopup(
    model: ColorPickerModel,
    onColorChanged: (Color) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    placement: Placement = Placement.BelowStart,
    chromaCapable: Boolean = false,
    gradientCapable: Boolean = false,
    onCommit: ((Color) -> Unit)? = null,
) {
    KitColorPickerPopup(model = model.toKit(), onColorChanged = onColorChanged, onDismiss = onDismiss, modifier = modifier, placement = placement.toKit(), chromaCapable = chromaCapable, gradientCapable = gradientCapable, onCommit = onCommit)
}

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.ColorSwatchButton. This will be removed in a later release.", ReplaceWith("ColorSwatchButton(color = color, onColorChanged = onColorChanged, modifier = modifier, label = label, hasAlpha = hasAlpha, chromaCapable = chromaCapable, enabled = enabled, interactionSource = interactionSource, onReset = onReset, menu = menu)", "org.polyfrost.design.ui.components.ColorSwatchButton"))
@ExperimentalOneConfigUiApi
@Composable
public fun ColorSwatchButton(
    color: Color,
    onColorChanged: (Color) -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    hasAlpha: Boolean = true,
    chromaCapable: Boolean = false,
    enabled: Boolean = true,
    interactionSource: MutableInteractionSource? = null,
    onReset: (() -> Unit)? = null,
    menu: (List<MenuEntry>) -> List<MenuEntry> = { it },
) {
    KitColorSwatchButton(color = color, onColorChanged = onColorChanged, modifier = modifier, label = label, hasAlpha = hasAlpha, chromaCapable = chromaCapable, enabled = enabled, interactionSource = interactionSource, onReset = onReset, menu = { a0 -> MappedList(menu(a0.map { it.toOld() })) { it.toKit() } })
}

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.ColorSwatchButton. This will be removed in a later release.", ReplaceWith("ColorSwatchButton(color = color, onColorChanged = onColorChanged, modifier = modifier, label = label, hasAlpha = hasAlpha, chromaCapable = chromaCapable, gradientCapable = gradientCapable, enabled = enabled, interactionSource = interactionSource, onReset = onReset, menu = menu)", "org.polyfrost.design.ui.components.ColorSwatchButton"))
@ExperimentalOneConfigUiApi
@Composable
public fun ColorSwatchButton(
    color: PolyColor,
    onColorChanged: (PolyColor) -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    hasAlpha: Boolean = true,
    chromaCapable: Boolean = true,
    gradientCapable: Boolean = false,
    enabled: Boolean = true,
    interactionSource: MutableInteractionSource? = null,
    onReset: (() -> Unit)? = null,
    menu: (List<MenuEntry>) -> List<MenuEntry> = { it },
) {
    KitColorSwatchButton(color = color, onColorChanged = onColorChanged, modifier = modifier, label = label, hasAlpha = hasAlpha, chromaCapable = chromaCapable, gradientCapable = gradientCapable, enabled = enabled, interactionSource = interactionSource, onReset = onReset, menu = { a0 -> MappedList(menu(a0.map { it.toOld() })) { it.toKit() } })
}

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.colorSwatchMenu. This will be removed in a later release.", ReplaceWith("colorSwatchMenu(model = model, hasAlpha = hasAlpha, onPaste = onPaste, onReset = onReset, color = color)", "org.polyfrost.design.ui.components.colorSwatchMenu"))
@ExperimentalOneConfigUiApi
public fun colorSwatchMenu(
    model: ColorPickerModel,
    hasAlpha: Boolean,
    onPaste: (Color) -> Unit,
    onReset: (() -> Unit)? = null,
    color: Color = model.color,
): List<MenuEntry> = kitColorSwatchMenu(model = model.toKit(), hasAlpha = hasAlpha, onPaste = onPaste, onReset = onReset, color = color).map { it.toOld() }

@Deprecated("Kept for binary compatibility", level = DeprecationLevel.HIDDEN)
@ExperimentalOneConfigUiApi
@Composable
public fun ColorPickerPopup(model: ColorPickerModel, onColorChanged: (Color) -> Unit, onClose: () -> Unit) {
    KitColorPickerPanel(model.kitModel(), onColorChanged, onClose, Modifier, true, false)
}

@Deprecated("Kept for binary compatibility", level = DeprecationLevel.HIDDEN)
@ExperimentalOneConfigUiApi
@Composable
public fun ColorPickerPopup(model: ColorPickerModel, onColorChanged: (Color) -> Unit, onClose: () -> Unit, chromaCapable: Boolean) {
    KitColorPickerPanel(model.kitModel(), onColorChanged, onClose, Modifier, chromaCapable, false)
}

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.colorToHex. This will be removed in a later release.", ReplaceWith("colorToHex(color = color)", "org.polyfrost.design.ui.components.colorToHex"))
@ExperimentalOneConfigUiApi
public fun colorToHex(
    color: Color,
): String = kitColorToHex(color = color)

private val modelMembers = setOf("getColor", "getChroma", "getChromaSpeed", "getGradient", "set")

private val overridesModel = object : ClassValue<Boolean>() {
    override fun computeValue(type: Class<*>): Boolean =
        generateSequence(type) { it.superclass }
            .takeWhile { it != ColorPickerModel::class.java }
            .any { owner -> owner.declaredMethods.any { !it.isSynthetic && !it.isBridge && it.name.substringBefore('-') in modelMembers } }
}

private class OldColorPickerModel(private val old: ColorPickerModel) : KitColorPickerModel() {
    override val color: Color get() = old.color

    override val chroma: Boolean get() = old.chroma

    override val chromaSpeed: Float get() = old.chromaSpeed

    override val gradient: Color? get() = old.gradient

    override fun set(color: Color) {
        old.set(color)
    }
}
