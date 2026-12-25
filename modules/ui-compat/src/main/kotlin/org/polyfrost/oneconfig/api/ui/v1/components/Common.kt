// keeps the deprecated UI kit working on top of design-ui
@file:Suppress("DEPRECATION")

package org.polyfrost.oneconfig.api.ui.v1.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import org.polyfrost.design.ui.components.UiSound
import org.polyfrost.design.ui.components.playUiSound
import org.polyfrost.design.ui.internal.components.keepSearchFocus
import org.polyfrost.oneconfig.api.ui.v1.ExperimentalOneConfigUiApi
import org.polyfrost.design.ui.components.rememberInteractionSource as kitRememberInteractionSource

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.rememberInteractionSource. This will be removed in a later release.", ReplaceWith("rememberInteractionSource()", "org.polyfrost.design.ui.components.rememberInteractionSource"))
@ExperimentalOneConfigUiApi
@Composable
public fun rememberInteractionSource(): MutableInteractionSource = kitRememberInteractionSource()

@Deprecated(
    "Use control, which adds the accessibility label and role. This will be removed in a later release.",
    ReplaceWith("control(null, onClick, indication = false, interactionSource = interactionSource)", "org.polyfrost.design.ui.components.control"),
)
@ExperimentalOneConfigUiApi
public fun Modifier.onClick(interactionSource: MutableInteractionSource, onClick: () -> Unit): Modifier =
    clickWithSound(interactionSource, true, onClick)

@Deprecated(
    "Use control, which adds the accessibility label and role. This will be removed in a later release.",
    ReplaceWith("control(null, onClick, enabled = enabled, indication = false, interactionSource = interactionSource)", "org.polyfrost.design.ui.components.control"),
)
@ExperimentalOneConfigUiApi
public fun Modifier.onClick(interactionSource: MutableInteractionSource, enabled: Boolean, onClick: () -> Unit): Modifier =
    clickWithSound(interactionSource, enabled, onClick)

private fun Modifier.clickWithSound(interactionSource: MutableInteractionSource, enabled: Boolean, onClick: () -> Unit): Modifier =
    (if (enabled) keepSearchFocus() else this).clickable(
        interactionSource = interactionSource,
        indication = null,
        enabled = enabled,
        onClick = {
            playUiSound(UiSound.Click)
            onClick()
        },
    )
