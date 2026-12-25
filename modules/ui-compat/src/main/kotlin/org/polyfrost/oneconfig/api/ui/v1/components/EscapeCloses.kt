@file:OptIn(ExperimentalOneConfigUiApi::class, ExperimentalFoundationApi::class)
// keeps the deprecated UI kit working on top of design-ui
@file:Suppress("DEPRECATION")

package org.polyfrost.oneconfig.api.ui.v1.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import org.polyfrost.oneconfig.api.ui.v1.ExperimentalOneConfigUiApi
import org.polyfrost.design.ui.components.EscapeAwareTextMenus as KitEscapeAwareTextMenus
import org.polyfrost.design.ui.components.EscapeCloses as KitEscapeCloses
import org.polyfrost.design.ui.components.handleEscapeStack as kitHandleEscapeStack

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.handleEscapeStack. This will be removed in a later release.", ReplaceWith("this.handleEscapeStack()", "org.polyfrost.design.ui.components.handleEscapeStack"))
@ExperimentalOneConfigUiApi
public fun Modifier.handleEscapeStack(): Modifier = this.kitHandleEscapeStack()

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.EscapeCloses. This will be removed in a later release.", ReplaceWith("EscapeCloses(onClose = onClose)", "org.polyfrost.design.ui.components.EscapeCloses"))
@ExperimentalOneConfigUiApi
@Composable
public fun EscapeCloses(
    onClose: () -> Unit,
) {
    KitEscapeCloses(onClose = onClose)
}

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.EscapeAwareTextMenus. This will be removed in a later release.", ReplaceWith("EscapeAwareTextMenus(content = content)", "org.polyfrost.design.ui.components.EscapeAwareTextMenus"))
@ExperimentalOneConfigUiApi
@Composable
public fun EscapeAwareTextMenus(
    content: @Composable () -> Unit,
) {
    KitEscapeAwareTextMenus(content = content)
}
