@file:OptIn(ExperimentalOneConfigUiApi::class)
// keeps the deprecated UI kit working on top of design-ui
@file:Suppress("DEPRECATION")

package org.polyfrost.oneconfig.api.ui.v1.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.ui.Modifier
import org.polyfrost.oneconfig.api.notifications.v1.NotificationType
import org.polyfrost.oneconfig.api.ui.v1.ExperimentalOneConfigUiApi
import org.polyfrost.oneconfig.api.ui.v1.internal.compat.toKit
import org.polyfrost.oneconfig.api.ui.v1.internal.compat.toOld
import org.polyfrost.design.ui.components.StatusMessage as KitStatusMessage
import org.polyfrost.design.ui.components.StatusText as KitStatusText
import org.polyfrost.design.ui.components.rememberStatusMessage as kitRememberStatusMessage

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.StatusMessage. This will be removed in a later release.", ReplaceWith("StatusMessage", "org.polyfrost.design.ui.components.StatusMessage"))
@ExperimentalOneConfigUiApi
@Stable
public class StatusMessage internal constructor(
    internal val kit: KitStatusMessage,
) {
    public val text: String? get() = kit.text

    public val type: NotificationType get() = kit.tone.toOld()

    public fun show(text: String, type: NotificationType = NotificationType.INFO) {
        kit.show(text, type.toKit())
    }

    public fun clear() {
        kit.clear()
    }
}

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.rememberStatusMessage. This will be removed in a later release.", ReplaceWith("rememberStatusMessage(durationMillis = durationMillis)", "org.polyfrost.design.ui.components.rememberStatusMessage"))
@ExperimentalOneConfigUiApi
@Composable
public fun rememberStatusMessage(
    durationMillis: Long = 2000L,
): StatusMessage = kitRememberStatusMessage(durationMillis = durationMillis).toOld()

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.StatusText. This will be removed in a later release.", ReplaceWith("StatusText(state = state, modifier = modifier)", "org.polyfrost.design.ui.components.StatusText"))
@ExperimentalOneConfigUiApi
@Composable
public fun StatusText(
    state: StatusMessage,
    modifier: Modifier = Modifier,
) {
    KitStatusText(state = state.toKit(), modifier = modifier)
}
