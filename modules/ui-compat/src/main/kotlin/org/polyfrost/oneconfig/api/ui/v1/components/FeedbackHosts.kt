@file:OptIn(ExperimentalOneConfigUiApi::class)
// keeps the deprecated UI kit working on top of design-ui
@file:Suppress("DEPRECATION")

package org.polyfrost.oneconfig.api.ui.v1.components

import androidx.compose.runtime.Composable
import org.polyfrost.oneconfig.api.ui.v1.ExperimentalOneConfigUiApi
import org.polyfrost.oneconfig.api.ui.v1.InternalOneConfigUiApi
import org.polyfrost.design.ui.components.FeedbackHosts as KitFeedbackHosts
import org.polyfrost.design.ui.components.WithoutFeedbackHosts as KitWithoutFeedbackHosts
import org.polyfrost.design.ui.components.releaseFeedback as kitReleaseFeedback

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.FeedbackHosts. This will be removed in a later release.", ReplaceWith("FeedbackHosts(content = content)", "org.polyfrost.design.ui.components.FeedbackHosts"))
@InternalOneConfigUiApi
@ExperimentalOneConfigUiApi
@Composable
public fun FeedbackHosts(
    content: @Composable () -> Unit,
) {
    KitFeedbackHosts(content = content)
}

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.FeedbackHosts. This will be removed in a later release.", ReplaceWith("FeedbackHosts(owner = owner, content = content)", "org.polyfrost.design.ui.components.FeedbackHosts"))
@InternalOneConfigUiApi
@ExperimentalOneConfigUiApi
@Composable
public fun FeedbackHosts(
    owner: Any?,
    content: @Composable () -> Unit,
) {
    KitFeedbackHosts(owner = owner, content = content)
}

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.WithoutFeedbackHosts. This will be removed in a later release.", ReplaceWith("WithoutFeedbackHosts(content = content)", "org.polyfrost.design.ui.components.WithoutFeedbackHosts"))
@InternalOneConfigUiApi
@ExperimentalOneConfigUiApi
@Composable
public fun WithoutFeedbackHosts(
    content: @Composable () -> Unit,
) {
    KitWithoutFeedbackHosts(content = content)
}

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.releaseFeedback. This will be removed in a later release.", ReplaceWith("releaseFeedback(owner = owner)", "org.polyfrost.design.ui.components.releaseFeedback"))
@InternalOneConfigUiApi
@ExperimentalOneConfigUiApi
public fun releaseFeedback(
    owner: Any,
) {
    kitReleaseFeedback(owner = owner)
}
