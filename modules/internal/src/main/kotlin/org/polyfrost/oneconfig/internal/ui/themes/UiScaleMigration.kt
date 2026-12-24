package org.polyfrost.oneconfig.internal.ui.themes

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import org.polyfrost.compose.host.LocalMaxDensity
import org.polyfrost.design.ui.internal.themes.DESIGN_HEIGHT_DP
import org.polyfrost.design.ui.internal.themes.DESIGN_WIDTH_DP
import org.polyfrost.design.ui.internal.themes.EDGE_MARGIN_FRACTION
import org.polyfrost.design.ui.internal.themes.pixelGridScale
import org.polyfrost.oneconfig.internal.ThemeConfig
import kotlin.math.roundToInt

private const val PIXEL_GRID_AUTO = 0

/** Observable because the UI stays composed between opens, so a profile switch has to recompose [MigrateUiScale]. */
var uiScaleMigrationPending by mutableStateOf(false)

/**
 * Converts a custom UI scale saved while 100% meant the exact window fit, so the menu keeps its size now that 100%
 * means the pixel grid fit. Call it right before the scaled theme, as the conversion depends on the window.
 */
@Composable
fun MigrateUiScale() {
    if (!uiScaleMigrationPending) return
    val theme = ThemeRegistry.activeTheme ?: return
    val density = LocalDensity.current.density
    val window = LocalWindowInfo.current.containerSize
    if (window.width <= 0 || window.height <= 0) return
    val exactFit = minOf(
        window.width * EDGE_MARGIN_FRACTION / (DESIGN_WIDTH_DP * density),
        window.height * EDGE_MARGIN_FRACTION / (DESIGN_HEIGHT_DP * density),
        LocalMaxDensity.current / density,
    )
    val gridFit = pixelGridScale(1f, exactFit)
    val usedExactFit = ThemeConfig.pixelGrid == PIXEL_GRID_AUTO && !theme.isMinecraftStyle && !theme.pixelFont
    migratedUiScale(ThemeConfig.uiScale, exactFit, gridFit, usedExactFit)?.let(ThemeConfig::finishUiScaleMigration)
}

/**
 * 100% is kept on purpose, so the menu is the same size in every theme for anyone who never changed it.
 * Returns null while both fits match, as a small window can't tell how much the menu shrinks in a bigger one.
 */
internal fun migratedUiScale(percent: Float, exactFit: Float, gridFit: Float, usedExactFit: Boolean): Float? = when {
    percent == 100f || !usedExactFit -> percent
    gridFit == exactFit -> null
    else -> ((percent * exactFit / gridFit / 5f).roundToInt() * 5f).coerceIn(50f, 200f)
}
