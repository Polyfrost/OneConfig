package org.polyfrost.oneconfig.api.ui.v1.internal

import androidx.compose.runtime.Composable
import org.polyfrost.oneconfig.api.config.v1.Property
import org.polyfrost.oneconfig.internal.ui.components.settings.Option

class OneConfigUIOptionBridgeImpl : OneConfigUIOptionBridge {
    @Composable
    override fun PropertyOption(property: Property<*>) = Option(property)
}
