@file:OptIn(ExperimentalOneConfigUiApi::class)
// keeps the deprecated UI kit working on top of design-ui
@file:Suppress("DEPRECATION")

package org.polyfrost.oneconfig.api.ui.v1.components

import androidx.compose.foundation.gestures.Orientation
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import org.polyfrost.oneconfig.api.ui.v1.ExperimentalOneConfigUiApi
import org.polyfrost.oneconfig.api.ui.v1.internal.compat.toKit
import org.polyfrost.oneconfig.api.ui.v1.theme.OneConfigUITheme
import org.polyfrost.design.ui.components.ProgressBar as KitProgressBar
import org.polyfrost.design.ui.components.ProgressBarDefaults as KitProgressBarDefaults

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.ProgressBarDefaults. This will be removed in a later release.", ReplaceWith("ProgressBarDefaults", "org.polyfrost.design.ui.components.ProgressBarDefaults"))
@ExperimentalOneConfigUiApi
public object ProgressBarDefaults {
    public const val INDETERMINATE_MILLIS: Int = 1200

    public fun trackColor(
        theme: OneConfigUITheme,
    ): Color = KitProgressBarDefaults.trackColor(theme = theme.toKit())

    public fun thickness(
        size: ControlSize,
    ): Dp = KitProgressBarDefaults.thickness(size = size.toKit())
}

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.ProgressBar. This will be removed in a later release.", ReplaceWith("ProgressBar(progress = progress, modifier = modifier, size = size, tint = tint, trackColor = trackColor, thickness = thickness, orientation = orientation)", "org.polyfrost.design.ui.components.ProgressBar"))
@ExperimentalOneConfigUiApi
@Composable
public fun ProgressBar(
    progress: Float?,
    modifier: Modifier = Modifier,
    size: ControlSize = ControlSize.Compact,
    tint: Color = Color.Unspecified,
    trackColor: Color = Color.Unspecified,
    thickness: Dp = Dp.Unspecified,
    orientation: Orientation = Orientation.Horizontal,
) {
    KitProgressBar(progress = progress, modifier = modifier, size = size.toKit(), tint = tint, trackColor = trackColor, thickness = thickness, orientation = orientation)
}
