package org.polyfrost.oneconfig.api.ui.v1.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.painter.Painter
import org.polyfrost.oneconfig.api.ui.v1.ExperimentalOneConfigUiApi
import org.polyfrost.oneconfig.api.ui.v1.internal.compat.toKit
import org.polyfrost.oneconfig.api.ui.v1.page.PageText
import org.polyfrost.oneconfig.api.ui.v1.page.resolve
import org.polyfrost.design.ui.components.EmptyState as KitEmptyState

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.LoadState. This will be removed in a later release.", ReplaceWith("LoadState", "org.polyfrost.design.ui.components.LoadState"))
@ExperimentalOneConfigUiApi
// a sealed class keeps the old kit's API shape
@Suppress("AbstractClassCanBeInterface")
public sealed class LoadState {
    public data object Idle : LoadState()

    public data object Loading : LoadState()

    public data class Error(
        public val message: String,
    ) : LoadState() 
}
