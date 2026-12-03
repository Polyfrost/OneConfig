package org.polyfrost.oneconfig.api.ui.v1.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import org.polyfrost.oneconfig.api.ui.v1.ExperimentalOneConfigUiApi
import org.polyfrost.oneconfig.api.ui.v1.InternalOneConfigUiApi
import org.polyfrost.oneconfig.api.ui.v1.internal.compat.KitCompat
import org.polyfrost.design.ui.components.ColorPickerModel as KitColorPickerModel

@ExperimentalOneConfigUiApi
public open class ColorPickerModel private constructor(private val delegate: KitColorPickerModel?, @Suppress("UNUSED_PARAMETER") marker: Unit) {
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

    internal fun kitModel(): KitColorPickerModel = delegate ?: KitCompat.kit(this) { OldColorPickerModel(this) }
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

@Deprecated("Kept for binary compatibility", level = DeprecationLevel.HIDDEN)
@ExperimentalOneConfigUiApi
@Composable
public fun ColorPickerPopup(model: ColorPickerModel, onColorChanged: (Color) -> Unit, onClose: () -> Unit) {
    ColorPickerPopup(model, onColorChanged, onClose, Modifier, chromaCapable = true)
}

@Deprecated("Kept for binary compatibility", level = DeprecationLevel.HIDDEN)
@ExperimentalOneConfigUiApi
@Composable
public fun ColorPickerPopup(model: ColorPickerModel, onColorChanged: (Color) -> Unit, onClose: () -> Unit, chromaCapable: Boolean) {
    ColorPickerPopup(model, onColorChanged, onClose, Modifier, chromaCapable = chromaCapable)
}
