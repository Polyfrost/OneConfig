@file:OptIn(ExperimentalOneConfigUiApi::class)
// keeps the deprecated UI kit working on top of design-ui
@file:Suppress("DEPRECATION")

package org.polyfrost.oneconfig.api.ui.v1.components

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.Dp
import org.polyfrost.oneconfig.api.ui.v1.ExperimentalOneConfigUiApi
import org.polyfrost.oneconfig.api.ui.v1.internal.compat.toKit
import org.polyfrost.oneconfig.api.ui.v1.internal.compat.toOld
import org.polyfrost.design.ui.components.AnchoredConfirm as KitAnchoredConfirm
import org.polyfrost.design.ui.components.ArmedConfirmButton as KitArmedConfirmButton
import org.polyfrost.design.ui.components.Confirm as KitConfirm
import org.polyfrost.design.ui.components.ConfirmDefaults as KitConfirmDefaults
import org.polyfrost.design.ui.components.ConfirmPopover as KitConfirmPopover
import org.polyfrost.design.ui.components.ConfirmPopoverDefaults as KitConfirmPopoverDefaults
import org.polyfrost.design.ui.components.ConfirmRequest as KitConfirmRequest

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.ConfirmRequest. This will be removed in a later release.", ReplaceWith("ConfirmRequest", "org.polyfrost.design.ui.components.ConfirmRequest"))
@ExperimentalOneConfigUiApi
public class ConfirmRequest private constructor(
    internal val kit: KitConfirmRequest,
    // the marker only tells this constructor apart from the public one
    @Suppress("UNUSED_PARAMETER") marker: Unit,
) {
    internal constructor(kit: KitConfirmRequest) : this(kit, Unit)

    public val title: String
        get() = kit.title

    public val text: String
        get() = kit.text

    public val confirmLabel: String
        get() = kit.confirmLabel

    public val style: ControlStyle
        get() = kit.style.toOld()

    public val icon: String?
        get() = kit.icon

    public val isPending: Boolean
         get() = kit.isPending

    public fun confirm(): Boolean = kit.confirm()

    public fun cancel(): Boolean = kit.cancel()
}

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.Confirm. This will be removed in a later release.", ReplaceWith("Confirm", "org.polyfrost.design.ui.components.Confirm"))
@ExperimentalOneConfigUiApi
public object Confirm {
    @JvmStatic
    public val hasPending: Boolean
         get() = KitConfirm.hasPending

    @JvmStatic
    public fun ask(
        title: String,
        text: String,
        confirmLabel: String,
        onConfirm: () -> Unit,
        style: ControlStyle = ControlStyle.Danger,
        icon: String? = null,
        onCancel: () -> Unit = {},
    ): ConfirmRequest = KitConfirm.ask(title = title, text = text, confirmLabel = confirmLabel, onConfirm = onConfirm, style = style.toKit(), icon = icon, onCancel = onCancel).toOld()

    @JvmStatic
    public fun cancel(
        request: ConfirmRequest,
    ): Boolean = KitConfirm.cancel(request = request.toKit())

    @JvmStatic
    public fun cancelAll() {
        KitConfirm.cancelAll()
    }
}

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.ConfirmDefaults. This will be removed in a later release.", ReplaceWith("ConfirmDefaults", "org.polyfrost.design.ui.components.ConfirmDefaults"))
@ExperimentalOneConfigUiApi
public object ConfirmDefaults {
    public const val timeoutMillis: Long = 3000L

    public const val armDelayMillis: Long = 400L

    @JvmStatic
    public fun armedText(
        text: String,
    ): String = KitConfirmDefaults.armedText(text = text)
}

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.ConfirmPopoverDefaults. This will be removed in a later release.", ReplaceWith("ConfirmPopoverDefaults", "org.polyfrost.design.ui.components.ConfirmPopoverDefaults"))
@ExperimentalOneConfigUiApi
public object ConfirmPopoverDefaults {
    public val width: Dp
        get() = KitConfirmPopoverDefaults.width

    public val padding: PaddingValues
        get() = KitConfirmPopoverDefaults.padding

    public val spacing: Dp
        get() = KitConfirmPopoverDefaults.spacing

    public val gap: Dp
        get() = KitConfirmPopoverDefaults.gap
}

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.ConfirmPopover. This will be removed in a later release.", ReplaceWith("ConfirmPopover(text = text, confirmLabel = confirmLabel, onConfirm = onConfirm, onDismiss = onDismiss, modifier = modifier, title = title, dismissLabel = dismissLabel, style = style, icon = icon, width = width, padding = padding, spacing = spacing, size = size)", "org.polyfrost.design.ui.components.ConfirmPopover"))
@ExperimentalOneConfigUiApi
@Composable
public fun ConfirmPopover(
    text: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    title: String? = null,
    dismissLabel: String = DialogDefaults.cancelLabel,
    style: ControlStyle = ControlStyle.Danger,
    icon: String? = null,
    width: Dp = ConfirmPopoverDefaults.width,
    padding: PaddingValues = ConfirmPopoverDefaults.padding,
    spacing: Dp = ConfirmPopoverDefaults.spacing,
    size: ControlSize = ControlSize.Compact,
) {
    KitConfirmPopover(text = text, confirmLabel = confirmLabel, onConfirm = onConfirm, onDismiss = onDismiss, modifier = modifier, title = title, dismissLabel = dismissLabel, style = style.toKit(), icon = icon, width = width, padding = padding, spacing = spacing, size = size.toKit())
}

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.AnchoredConfirm. This will be removed in a later release.", ReplaceWith("AnchoredConfirm(expanded = expanded, onDismiss = onDismiss, text = text, confirmLabel = confirmLabel, onConfirm = onConfirm, modifier = modifier, title = title, dismissLabel = dismissLabel, style = style, icon = icon, placement = placement, gap = gap, width = width, popupSounds = popupSounds)", "org.polyfrost.design.ui.components.AnchoredConfirm"))
@ExperimentalOneConfigUiApi
@Composable
public fun AnchoredConfirm(
    expanded: Boolean,
    onDismiss: () -> Unit,
    text: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    modifier: Modifier = Modifier,
    title: String? = null,
    dismissLabel: String = DialogDefaults.cancelLabel,
    style: ControlStyle = ControlStyle.Danger,
    icon: String? = null,
    placement: Placement = Placement.BelowEnd,
    gap: Dp = ConfirmPopoverDefaults.gap,
    width: Dp = ConfirmPopoverDefaults.width,
    popupSounds: Boolean = LocalPopupSounds.current,
) {
    KitAnchoredConfirm(expanded = expanded, onDismiss = onDismiss, text = text, confirmLabel = confirmLabel, onConfirm = onConfirm, modifier = modifier, title = title, dismissLabel = dismissLabel, style = style.toKit(), icon = icon, placement = placement.toKit(), gap = gap, width = width, popupSounds = popupSounds)
}

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.ArmedConfirmButton. This will be removed in a later release.", ReplaceWith("ArmedConfirmButton(text = text, onConfirm = onConfirm, modifier = modifier, armedText = armedText, timeoutMillis = timeoutMillis, style = style, size = size, enabled = enabled, interactionSource = interactionSource)", "org.polyfrost.design.ui.components.ArmedConfirmButton"))
@ExperimentalOneConfigUiApi
@Composable
public fun ArmedConfirmButton(
    text: String,
    onConfirm: () -> Unit,
    modifier: Modifier = Modifier,
    armedText: String = ConfirmDefaults.armedText(text),
    timeoutMillis: Long = ConfirmDefaults.timeoutMillis,
    style: ControlStyle = ControlStyle.Danger,
    size: ControlSize = ControlSize.Regular,
    enabled: Boolean = true,
    interactionSource: MutableInteractionSource? = null,
) {
    KitArmedConfirmButton(text = text, onConfirm = onConfirm, modifier = modifier, armedText = armedText, timeoutMillis = timeoutMillis, style = style.toKit(), size = size.toKit(), enabled = enabled, interactionSource = interactionSource)
}

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.ArmedConfirmButton. This will be removed in a later release.", ReplaceWith("ArmedConfirmButton(text = text, onConfirm = onConfirm, modifier = modifier, armedText = armedText, timeoutMillis = timeoutMillis, style = style, size = size, enabled = enabled, interactionSource = interactionSource)", "org.polyfrost.design.ui.components.ArmedConfirmButton"))
@ExperimentalOneConfigUiApi
@Composable
public fun ArmedConfirmButton(
    text: AnnotatedString,
    onConfirm: () -> Unit,
    modifier: Modifier = Modifier,
    armedText: AnnotatedString = AnnotatedString(ConfirmDefaults.armedText(text.text)),
    timeoutMillis: Long = ConfirmDefaults.timeoutMillis,
    style: ControlStyle = ControlStyle.Danger,
    size: ControlSize = ControlSize.Regular,
    enabled: Boolean = true,
    interactionSource: MutableInteractionSource? = null,
) {
    KitArmedConfirmButton(text = text, onConfirm = onConfirm, modifier = modifier, armedText = armedText, timeoutMillis = timeoutMillis, style = style.toKit(), size = size.toKit(), enabled = enabled, interactionSource = interactionSource)
}

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.ArmedConfirmButton. This will be removed in a later release.", ReplaceWith("ArmedConfirmButton(text = text, icon = icon, onConfirm = onConfirm, modifier = modifier, armedText = armedText, timeoutMillis = timeoutMillis, style = style, size = size, enabled = enabled, interactionSource = interactionSource)", "org.polyfrost.design.ui.components.ArmedConfirmButton"))
@ExperimentalOneConfigUiApi
@Composable
public fun ArmedConfirmButton(
    text: String,
    icon: String,
    onConfirm: () -> Unit,
    modifier: Modifier = Modifier,
    armedText: String = ConfirmDefaults.armedText(text),
    timeoutMillis: Long = ConfirmDefaults.timeoutMillis,
    style: ControlStyle = ControlStyle.Danger,
    size: ControlSize = ControlSize.Regular,
    enabled: Boolean = true,
    interactionSource: MutableInteractionSource? = null,
) {
    KitArmedConfirmButton(text = text, icon = icon, onConfirm = onConfirm, modifier = modifier, armedText = armedText, timeoutMillis = timeoutMillis, style = style.toKit(), size = size.toKit(), enabled = enabled, interactionSource = interactionSource)
}

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.ArmedConfirmButton. This will be removed in a later release.", ReplaceWith("ArmedConfirmButton(text = text, icon = icon, onConfirm = onConfirm, modifier = modifier, armedText = armedText, timeoutMillis = timeoutMillis, style = style, size = size, enabled = enabled, interactionSource = interactionSource)", "org.polyfrost.design.ui.components.ArmedConfirmButton"))
@ExperimentalOneConfigUiApi
@Composable
public fun ArmedConfirmButton(
    text: AnnotatedString,
    icon: String,
    onConfirm: () -> Unit,
    modifier: Modifier = Modifier,
    armedText: AnnotatedString = AnnotatedString(ConfirmDefaults.armedText(text.text)),
    timeoutMillis: Long = ConfirmDefaults.timeoutMillis,
    style: ControlStyle = ControlStyle.Danger,
    size: ControlSize = ControlSize.Regular,
    enabled: Boolean = true,
    interactionSource: MutableInteractionSource? = null,
) {
    KitArmedConfirmButton(text = text, icon = icon, onConfirm = onConfirm, modifier = modifier, armedText = armedText, timeoutMillis = timeoutMillis, style = style.toKit(), size = size.toKit(), enabled = enabled, interactionSource = interactionSource)
}
