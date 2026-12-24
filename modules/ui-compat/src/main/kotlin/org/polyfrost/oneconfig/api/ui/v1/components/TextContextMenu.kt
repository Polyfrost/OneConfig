@file:OptIn(ExperimentalOneConfigUiApi::class, ExperimentalFoundationApi::class)
// keeps the deprecated UI kit working on top of design-ui
@file:Suppress("DEPRECATION")

package org.polyfrost.oneconfig.api.ui.v1.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.runtime.Composable
import org.polyfrost.oneconfig.api.ui.v1.ExperimentalOneConfigUiApi
import org.polyfrost.design.ui.components.ProvideTextContextMenu as KitProvideTextContextMenu

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.ProvideTextContextMenu. This will be removed in a later release.", ReplaceWith("ProvideTextContextMenu(content = content)", "org.polyfrost.design.ui.components.ProvideTextContextMenu"))
@ExperimentalOneConfigUiApi
@Composable
public fun ProvideOneConfigTextContextMenu(
    content: @Composable () -> Unit,
) {
    KitProvideTextContextMenu(content = content)
}
