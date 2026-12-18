package org.polyfrost.oneconfig.api.ui.v1.internal

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.key
import org.polyfrost.oneconfig.api.config.v1.Property
import org.polyfrost.oneconfig.internal.ui.components.settings.LocalOptionEnabled
import org.polyfrost.oneconfig.internal.ui.components.settings.Option
import org.polyfrost.oneconfig.internal.ui.screens.rememberDisplay

class OneConfigUIOptionBridgeImpl : OneConfigUIOptionBridge {
    @Composable
    override fun PropertyOption(property: Property<*>) {
        val enabled = LocalOptionEnabled.current && rememberDisplay(property) == Property.Display.SHOWN
        // remount on change so popups opened from the control close once it is disabled
        key(enabled) {
            CompositionLocalProvider(LocalOptionEnabled provides enabled) { Option(property) }
        }
    }
}
