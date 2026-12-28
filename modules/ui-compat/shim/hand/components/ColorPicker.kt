package org.polyfrost.oneconfig.api.ui.v1.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import org.polyfrost.oneconfig.api.ui.v1.ExperimentalOneConfigUiApi
import org.polyfrost.oneconfig.api.ui.v1.InternalOneConfigUiApi
import org.polyfrost.oneconfig.api.ui.v1.internal.compat.KitCompat
import org.polyfrost.design.ui.components.ColorPickerModel as KitColorPickerModel
import org.polyfrost.design.ui.internal.components.ColorPickerPanel as KitColorPickerPanel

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
