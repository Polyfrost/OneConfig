package org.polyfrost.oneconfig.api.ui.v1.internal

import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.Dp
import org.polyfrost.oneconfig.api.ui.v1.InternalOneConfigUiApi

@InternalOneConfigUiApi
public interface OneConfigUIShellBridge {
    @Composable
    public fun optionWidth(): Dp

    @Composable
    public fun pageSearchQuery(): String

    @Composable
    public fun optionWidthOrNull(): Dp?

    @Composable
    public fun ProvideOptionWidth(width: Dp, content: @Composable () -> Unit)

    @Composable
    public fun pageSearchQueryOrNull(): String?
}

private val loadedShellBridge: OneConfigUIShellBridge? by lazy {
    loadBridge(OneConfigUIShellBridge::class.java, "OneConfig option layout cannot be used")
}

internal fun shellBridge(): OneConfigUIShellBridge =
    loadedShellBridge ?: error("No OneConfigUIShellBridge is available; OneConfig option layout cannot be used")
