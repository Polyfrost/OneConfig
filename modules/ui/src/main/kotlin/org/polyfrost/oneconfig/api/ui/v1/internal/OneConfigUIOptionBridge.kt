package org.polyfrost.oneconfig.api.ui.v1.internal

import androidx.compose.runtime.Composable
import org.polyfrost.oneconfig.api.config.v1.Property
import org.polyfrost.oneconfig.api.ui.v1.ExperimentalOneConfigUiApi
import org.polyfrost.oneconfig.api.ui.v1.InternalOneConfigUiApi

@ExperimentalOneConfigUiApi
@InternalOneConfigUiApi
public interface OneConfigUIOptionBridge {
    @Composable
    public fun PropertyOption(property: Property<*>)
}

@ExperimentalOneConfigUiApi
private val loadedOptionBridge: OneConfigUIOptionBridge? by lazy {
    loadBridge(OneConfigUIOptionBridge::class.java, "OneConfig options cannot be drawn")
}

@ExperimentalOneConfigUiApi
internal fun optionBridge(): OneConfigUIOptionBridge =
    loadedOptionBridge ?: error("No OneConfigUIOptionBridge is available; OneConfig options cannot be drawn")
