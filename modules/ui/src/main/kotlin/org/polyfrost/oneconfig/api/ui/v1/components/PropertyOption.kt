package org.polyfrost.oneconfig.api.ui.v1.components

import androidx.compose.runtime.Composable
import org.polyfrost.oneconfig.api.config.v1.Property
import org.polyfrost.oneconfig.api.ui.v1.ExperimentalOneConfigUiApi
import org.polyfrost.oneconfig.api.ui.v1.internal.optionBridge

/**
 * Draws the control OneConfig shows for [property] in its own settings pages, without the title row around it.
 *
 * The control comes from the property's `visualizer` metadata, so it matches what the same property would
 * look like in a config page. A property without a visualizer is drawn as a read-only value.
 * Resetting the property from OneConfig's menus redraws the control, and the control follows the
 * enabled state of the option row it is placed in. It is also disabled while the property's display
 * condition (such as `@DependsOn`) disables or hides it.
 */
@ExperimentalOneConfigUiApi
@Composable
public fun PropertyOption(property: Property<*>) {
    optionBridge().PropertyOption(property)
}
