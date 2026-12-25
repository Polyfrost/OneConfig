@file:OptIn(ExperimentalVersionOverloading::class)
// keeps the deprecated UI kit working on top of design-ui
@file:Suppress("DEPRECATION")

package org.polyfrost.oneconfig.api.ui.v1.theme

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import org.polyfrost.oneconfig.api.ui.v1.ExperimentalOneConfigUiApi
import org.polyfrost.oneconfig.api.ui.v1.internal.compat.toKit
import org.polyfrost.oneconfig.api.ui.v1.internal.compat.toOld
import org.polyfrost.design.ui.theme.PolyTheme as KitPolyTheme
import org.polyfrost.design.ui.theme.ProvidePolyTheme as KitProvidePolyTheme

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.theme.PolyTheme. This will be removed in a later release.", ReplaceWith("PolyTheme", "org.polyfrost.design.ui.theme.PolyTheme"))
@ExperimentalOneConfigUiApi
public object OneConfigTheme {
    @JvmStatic
    public val POLYFROSTED_DARK: OneConfigUITheme
        get() = KitPolyTheme.POLYFROSTED_DARK.toOld()

    @JvmStatic
    public val POLYFROSTED_LIGHT: OneConfigUITheme
        get() = KitPolyTheme.POLYFROSTED_LIGHT.toOld()

    @JvmStatic
    public val GLASS_DARK: OneConfigUITheme
        get() = KitPolyTheme.GLASS_DARK.toOld()

    @JvmStatic
    public val GLASS_LIGHT: OneConfigUITheme
        get() = KitPolyTheme.GLASS_LIGHT.toOld()

    @JvmStatic
    @Deprecated("Renamed to Polyfrosted", ReplaceWith("PolyTheme.POLYFROSTED_DARK", "org.polyfrost.design.ui.theme.PolyTheme"))
    public val POLY_GLASS_DARK: OneConfigUITheme get() = POLYFROSTED_DARK

    @JvmStatic
    @Deprecated("Renamed to Polyfrosted", ReplaceWith("PolyTheme.POLYFROSTED_LIGHT", "org.polyfrost.design.ui.theme.PolyTheme"))
    public val POLY_GLASS_LIGHT: OneConfigUITheme get() = POLYFROSTED_LIGHT

    @JvmStatic
    public val MINECRAFT_DARK: OneConfigUITheme
        get() = KitPolyTheme.MINECRAFT_DARK.toOld()

    @JvmStatic
    public val MINECRAFT_LIGHT: OneConfigUITheme
        get() = KitPolyTheme.MINECRAFT_LIGHT.toOld()

    public val current: OneConfigUITheme
        @Composable get() = KitPolyTheme.current.toOld()

    public val typography: OneConfigTypography
        @Composable get() = KitPolyTheme.typography.toOld()

    public val shapes: OneConfigShapes
        @Composable get() = KitPolyTheme.shapes.toOld()

    public val spacing: OneConfigSpacing
        @Composable get() = KitPolyTheme.spacing.toOld()

    public val accent: Color
        @Composable get() = KitPolyTheme.accent

    @JvmStatic
    public val active: OneConfigUITheme?
         get() = KitPolyTheme.active?.toOld()

    @JvmStatic
    public fun builtIn(): List<OneConfigUITheme> = KitPolyTheme.builtIn().map { it.toOld() }

    @JvmStatic
    public fun activate(
        theme: OneConfigUITheme,
    ) {
        KitPolyTheme.activate(theme = theme.toKit())
    }

    @JvmStatic
    public fun ensureLoaded() {
        KitPolyTheme.ensureLoaded()
    }

    @Composable
    public fun shape(
        radius: Dp,
    ): Shape = KitPolyTheme.shape(radius = radius)

    @Composable
    public fun icon(
        name: String,
    ): String = KitPolyTheme.icon(name = name)

    @JvmStatic
    public fun registerPixelIcon(
        icon: String,
        pixelIcon: String,
    ) {
        KitPolyTheme.registerPixelIcon(icon = icon, pixelIcon = pixelIcon)
    }

    @JvmStatic
    public fun registerPixelIcons(
        icons: Map<String, String>,
    ) {
        KitPolyTheme.registerPixelIcons(icons = icons)
    }

    @JvmStatic
    public fun custom(
        base: OneConfigUITheme,
        id: String,
        name: String,
        block: ThemeBuilder.() -> Unit,
    ): OneConfigUITheme = KitPolyTheme.custom(base = base.toKit(), id = id, name = name, block = { block(this.toOld()) }).toOld()

    @JvmStatic
    public val logoOverride: String?
        get() = KitPolyTheme.logoOverride

    @JvmStatic
    public fun overrideLogo(
        path: String?,
    ) {
        KitPolyTheme.overrideLogo(path = path)
    }

    @JvmStatic
    public val brandIconOverride: String?
        get() = KitPolyTheme.brandIconOverride

    @JvmStatic
    public fun overrideBrandIcon(
        path: String?,
    ) {
        KitPolyTheme.overrideBrandIcon(path = path)
    }
}

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.theme.ProvidePolyTheme. This will be removed in a later release.", ReplaceWith("ProvidePolyTheme(theme = theme, scaleToUi = scaleToUi, content = content)", "org.polyfrost.design.ui.theme.ProvidePolyTheme"))
@ExperimentalOneConfigUiApi
@Composable
public fun ProvideOneConfigTheme(
    @IntroducedAt("1.8.0") theme: OneConfigUITheme? = null,
    @IntroducedAt("1.8.0") scaleToUi: Boolean = false,
    content: @Composable () -> Unit,
) {
    KitProvidePolyTheme(theme = theme?.toKit(), scaleToUi = scaleToUi, content = content)
}
