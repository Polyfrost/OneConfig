package org.polyfrost.oneconfig.api.ui.v1.internal

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.unit.Dp
import org.polyfrost.oneconfig.internal.ui.components.settings.LocalOptionWidth
import org.polyfrost.oneconfig.internal.ui.components.settings.LocalOptionWidthOrNull
import org.polyfrost.oneconfig.internal.ui.shell.pageSearchQuery as shellPageSearchQuery
import org.polyfrost.oneconfig.internal.ui.shell.pageSearchQueryOrNull as shellPageSearchQueryOrNull

class OneConfigUIShellBridgeImpl : OneConfigUIShellBridge {
    @Composable
    override fun optionWidth(): Dp = LocalOptionWidth.current

    @Composable
    override fun pageSearchQuery(): String = shellPageSearchQuery()

    @Composable
    override fun optionWidthOrNull(): Dp? = LocalOptionWidthOrNull.current

    @Composable
    override fun ProvideOptionWidth(width: Dp, content: @Composable () -> Unit) {
        CompositionLocalProvider(LocalOptionWidth provides width, LocalOptionWidthOrNull provides width, content = content)
    }

    @Composable
    override fun pageSearchQueryOrNull(): String? = shellPageSearchQueryOrNull()
}
