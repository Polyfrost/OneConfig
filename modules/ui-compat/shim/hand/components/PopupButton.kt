package org.polyfrost.oneconfig.api.ui.v1.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import org.polyfrost.oneconfig.api.ui.v1.ExperimentalOneConfigUiApi
import org.polyfrost.design.ui.components.ProvidePopupSounds as KitProvidePopupSounds

@ExperimentalOneConfigUiApi
@Composable
public fun ProvidePopupSounds(
    enabled: Boolean,
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(LocalPopupSounds provides enabled) {
        KitProvidePopupSounds(enabled = enabled, content = content)
    }
}
