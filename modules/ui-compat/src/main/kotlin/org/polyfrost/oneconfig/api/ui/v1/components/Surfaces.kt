@file:OptIn(ExperimentalOneConfigUiApi::class, InternalOneConfigUiApi::class)
// keeps the deprecated UI kit working on top of design-ui
@file:Suppress("DEPRECATION")

package org.polyfrost.oneconfig.api.ui.v1.components

import androidx.compose.foundation.border
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import org.polyfrost.oneconfig.api.ui.v1.ExperimentalOneConfigUiApi
import org.polyfrost.oneconfig.api.ui.v1.InternalOneConfigUiApi
import org.polyfrost.oneconfig.api.ui.v1.internal.compat.toKit
import org.polyfrost.design.ui.components.ProvideThemeVariant as KitProvideThemeVariant
import org.polyfrost.design.ui.components.cardSurface as kitCardSurface
import org.polyfrost.design.ui.components.polyGlassSurface as kitPolyGlassSurface
import org.polyfrost.design.ui.components.popupSurface as kitPopupSurface
import org.polyfrost.design.ui.components.surfaceLayers as kitSurfaceLayers
import org.polyfrost.design.ui.components.themedSurface as kitThemedSurface

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.SurfaceKind. This will be removed in a later release.", ReplaceWith("SurfaceKind", "org.polyfrost.design.ui.components.SurfaceKind"))
@ExperimentalOneConfigUiApi
public enum class SurfaceKind {
    Panel,
    Popup,
    Card,
    Field;
}

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.CardBorder. This will be removed in a later release.", ReplaceWith("CardBorder", "org.polyfrost.design.ui.components.CardBorder"))
@ExperimentalOneConfigUiApi
public enum class CardBorder {
    Gradient,
    Solid,
    None;
}

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.themedSurface. This will be removed in a later release.", ReplaceWith("this.themedSurface(kind = kind, shape = shape, selected = selected, hoverGlow = hoverGlow, border = border, borderColor = borderColor, glass = glass)", "org.polyfrost.design.ui.components.themedSurface"))
@ExperimentalOneConfigUiApi
@Composable
public fun Modifier.themedSurface(
    kind: SurfaceKind = SurfaceKind.Panel,
    shape: Shape? = null,
    selected: Boolean = false,
    hoverGlow: Boolean = false,
    border: CardBorder = CardBorder.Solid,
    borderColor: Color? = null,
    glass: Boolean = true,
): Modifier = this.kitThemedSurface(kind = kind.toKit(), shape = shape, selected = selected, hoverGlow = hoverGlow, border = border.toKit(), borderColor = borderColor, glass = glass)

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.popupSurface. This will be removed in a later release.", ReplaceWith("this.popupSurface(shape = shape, blur = blur)", "org.polyfrost.design.ui.components.popupSurface"))
@ExperimentalOneConfigUiApi
@Composable
public fun Modifier.popupSurface(
    shape: Shape? = null,
    blur: Boolean = true,
): Modifier = this.kitPopupSurface(shape = shape, blur = blur)

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.surfaceLayers. This will be removed in a later release.", ReplaceWith("this.surfaceLayers(kind = kind, shape = shape, selected = selected, hoverGlow = hoverGlow, border = border, borderColor = borderColor, blur = blur, glass = glass)", "org.polyfrost.design.ui.components.surfaceLayers"))
@InternalOneConfigUiApi
@ExperimentalOneConfigUiApi
@Composable
public fun Modifier.surfaceLayers(
    kind: SurfaceKind,
    shape: Shape?,
    selected: Boolean,
    hoverGlow: Boolean = false,
    border: CardBorder = CardBorder.Solid,
    borderColor: Color? = null,
    blur: Boolean = true,
    glass: Boolean = true,
): Modifier = this.kitSurfaceLayers(kind = kind.toKit(), shape = shape, selected = selected, hoverGlow = hoverGlow, border = border.toKit(), borderColor = borderColor, blur = blur, glass = glass)

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.cardSurface. This will be removed in a later release.", ReplaceWith("this.cardSurface(shape = shape, hoverGlow = hoverGlow, border = border, borderColor = borderColor)", "org.polyfrost.design.ui.components.cardSurface"))
@ExperimentalOneConfigUiApi
@Composable
public fun Modifier.cardSurface(
    shape: Shape? = null,
    hoverGlow: Boolean = true,
    border: CardBorder = CardBorder.Gradient,
    borderColor: Color? = null,
): Modifier = this.kitCardSurface(shape = shape, hoverGlow = hoverGlow, border = border.toKit(), borderColor = borderColor)

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.polyGlassSurface. This will be removed in a later release.", ReplaceWith("this.polyGlassSurface(shape = shape, frosted = frosted)", "org.polyfrost.design.ui.components.polyGlassSurface"))
@ExperimentalOneConfigUiApi
@Composable
public fun Modifier.liquidGlass(
    shape: Shape,
    frosted: Boolean = true,
): Modifier = this.kitPolyGlassSurface(shape = shape, frosted = frosted)

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.ProvideThemeVariant. This will be removed in a later release.", ReplaceWith("ProvideThemeVariant(dark = dark, keepAccent = keepAccent, content = content)", "org.polyfrost.design.ui.components.ProvideThemeVariant"))
@ExperimentalOneConfigUiApi
@Composable
public fun ProvideThemeVariant(
    dark: Boolean,
    keepAccent: Boolean = true,
    content: @Composable () -> Unit,
) {
    KitProvideThemeVariant(dark = dark, keepAccent = keepAccent, content = content)
}
