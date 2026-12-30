package org.polyfrost.oneconfig.internal.ui.hud.screens

import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout

/**
 * Fades a toolbar and takes no clicks once it is fully faded out
 *
 * It stays composed since removing a toolbar that holds the keyboard focus would leave the editor without any
 */
internal fun Modifier.hudToolbarAlpha(alpha: () -> Float): Modifier = layout { measurable, constraints ->
    val placeable = measurable.measure(constraints)
    layout(placeable.width, placeable.height) {
        if (alpha() > 0f) placeable.placeWithLayer(0, 0) { this.alpha = alpha() }
    }
}
