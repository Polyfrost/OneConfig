@file:OptIn(ExperimentalOneConfigUiApi::class)
// keeps the deprecated UI kit working on top of design-ui
@file:Suppress("DEPRECATION")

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

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.EmptyState. This will be removed in a later release.", ReplaceWith("EmptyState(title = title, modifier = modifier, icon = icon, text = text, state = state, onRetry = onRetry, action = action)", "org.polyfrost.design.ui.components.EmptyState"))
@ExperimentalOneConfigUiApi
@Composable
public fun EmptyState(
    title: String,
    modifier: Modifier = Modifier,
    icon: String? = null,
    text: String? = null,
    state: LoadState = LoadState.Idle,
    onRetry: (() -> Unit)? = null,
    action: (@Composable () -> Unit)? = null,
) {
    KitEmptyState(title = title, modifier = modifier, icon = icon, text = text, state = state.toKit(), onRetry = onRetry, action = action)
}

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.EmptyState. This will be removed in a later release.", ReplaceWith("EmptyState(title = title, icon = icon, modifier = modifier, text = text, state = state, onRetry = onRetry, action = action)", "org.polyfrost.design.ui.components.EmptyState"))
@ExperimentalOneConfigUiApi
@Composable
public fun EmptyState(
    title: String,
    icon: Painter,
    modifier: Modifier = Modifier,
    text: String? = null,
    state: LoadState = LoadState.Idle,
    onRetry: (() -> Unit)? = null,
    action: (@Composable () -> Unit)? = null,
) {
    KitEmptyState(title = title, icon = icon, modifier = modifier, text = text, state = state.toKit(), onRetry = onRetry, action = action)
}

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.EmptyState. This will be removed in a later release.", ReplaceWith("EmptyState(title = title, modifier = modifier, icon = icon, text = text, state = state, onRetry = onRetry, action = action)", "org.polyfrost.design.ui.components.EmptyState"))
@ExperimentalOneConfigUiApi
@Composable
public fun EmptyState(
    title: PageText,
    modifier: Modifier = Modifier,
    icon: String? = null,
    text: PageText? = null,
    state: LoadState = LoadState.Idle,
    onRetry: (() -> Unit)? = null,
    action: (@Composable () -> Unit)? = null,
) {
    EmptyState(title.resolve(), modifier, icon, text?.resolve(), state, onRetry, action)
}

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.EmptyState. This will be removed in a later release.", ReplaceWith("EmptyState(title = title, icon = icon, modifier = modifier, text = text, state = state, onRetry = onRetry, action = action)", "org.polyfrost.design.ui.components.EmptyState"))
@ExperimentalOneConfigUiApi
@Composable
public fun EmptyState(
    title: PageText,
    icon: Painter,
    modifier: Modifier = Modifier,
    text: PageText? = null,
    state: LoadState = LoadState.Idle,
    onRetry: (() -> Unit)? = null,
    action: (@Composable () -> Unit)? = null,
) {
    EmptyState(title.resolve(), icon, modifier, text?.resolve(), state, onRetry, action)
}
