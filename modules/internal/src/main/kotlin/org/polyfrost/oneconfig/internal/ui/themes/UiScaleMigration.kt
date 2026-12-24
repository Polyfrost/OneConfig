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
import org.polyfrost.design.ui.internal.themes.UITheme
import org.polyfrost.design.ui.internal.themes.pixelGridMode
import org.polyfrost.design.ui.internal.themes.pixelGridScale
import org.polyfrost.oneconfig.internal.ThemeConfig
import kotlin.math.abs
import kotlin.math.roundToInt

private const val PIXEL_GRID_AUTO = 0
private const val UI_SCALE_STEP = 5f

/** Observable because the UI stays composed between opens, so a profile switch has to recompose [MigrateUiScale]. */
var uiScaleMigrationPending by mutableStateOf(false)

private fun usedExactFit(theme: UITheme) =
    pixelGridMode == PIXEL_GRID_AUTO && !theme.isMinecraftStyle && !theme.pixelFont

/**
 * Decides once from the [saved] theme whether this profile converts, so trying another theme while it waits changes nothing.
 * 100% is kept on purpose, so the menu is the same size in every theme for anyone who never changed it.
 */
internal fun startUiScaleMigration(saved: UITheme) {
    if (!ThemeConfig.preferencesMigrated || ThemeConfig.uiScaleMigration == ThemeConfig.UI_SCALE_DONE) return
    val waiting = ThemeConfig.uiScaleMigration == ThemeConfig.UI_SCALE_WAITING
    if (ThemeConfig.uiScale != 100f && (waiting || usedExactFit(saved))) ThemeConfig.waitForUiScaleMigration()
    else ThemeConfig.finishUiScaleMigration(ThemeConfig.uiScale)
}

/**
 * Converts a custom UI scale saved while 100% meant the exact window fit, so the menu keeps its size now that 100%
 * means the pixel grid fit. Call it right before the scaled theme, as the conversion depends on the window.
 */
@Composable
fun MigrateUiScale() {
    if (!uiScaleMigrationPending || ThemeRegistry.activeTheme?.let(::usedExactFit) != true) return
    val density = LocalDensity.current.density
    val window = LocalWindowInfo.current.containerSize
    if (window.width <= 0 || window.height <= 0) return
    val exactFit = minOf(
        window.width * EDGE_MARGIN_FRACTION / (DESIGN_WIDTH_DP * density),
        window.height * EDGE_MARGIN_FRACTION / (DESIGN_HEIGHT_DP * density),
        LocalMaxDensity.current / density,
    )
    val gridFit = pixelGridScale(1f, exactFit)
    migratedUiScale(ThemeConfig.uiScale, exactFit, gridFit)?.let(ThemeConfig::finishUiScaleMigration)
}

/** Returns null while the menu keeps its size to within half a slider step, as it can still shrink in another window. */
internal fun migratedUiScale(percent: Float, exactFit: Float, gridFit: Float): Float? {
    val target = percent * exactFit / gridFit
    if (abs(target - percent) < UI_SCALE_STEP / 2) return null
    return ((target / UI_SCALE_STEP).roundToInt() * UI_SCALE_STEP).coerceIn(50f, 200f)
}
