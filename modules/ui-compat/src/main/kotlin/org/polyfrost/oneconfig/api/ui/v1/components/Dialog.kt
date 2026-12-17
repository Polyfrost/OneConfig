@file:OptIn(ExperimentalOneConfigUiApi::class, ExperimentalVersionOverloading::class)
// keeps the deprecated UI kit working on top of design-ui
@file:Suppress("DEPRECATION")

package org.polyfrost.oneconfig.api.ui.v1.components

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.isSpecified
import org.polyfrost.oneconfig.api.ui.v1.ExperimentalOneConfigUiApi
import org.polyfrost.oneconfig.api.ui.v1.internal.compat.toKit
import org.polyfrost.design.ui.components.ConfirmDialog as KitConfirmDialog
import org.polyfrost.design.ui.components.DialogButtons as KitDialogButtons
import org.polyfrost.design.ui.components.DialogDefaults as KitDialogDefaults
import org.polyfrost.design.ui.components.DialogTitle as KitDialogTitle
import org.polyfrost.design.ui.components.LocalAnnounceTitles as KitLocalAnnounceTitles
import org.polyfrost.design.ui.components.ModalDialog as KitModalDialog
import org.polyfrost.design.ui.components.ModalPanel as KitModalPanel

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.LocalAnnounceTitles. This will be removed in a later release.", ReplaceWith("LocalAnnounceTitles", "org.polyfrost.design.ui.components.LocalAnnounceTitles"))
@ExperimentalOneConfigUiApi
public val LocalAnnounceTitles: ProvidableCompositionLocal<Boolean>
    get() = KitLocalAnnounceTitles

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.DialogDefaults. This will be removed in a later release.", ReplaceWith("DialogDefaults", "org.polyfrost.design.ui.components.DialogDefaults"))
@ExperimentalOneConfigUiApi
public object DialogDefaults {
    public val width: Dp
        get() = KitDialogDefaults.width

    public val padding: PaddingValues
        get() = KitDialogDefaults.padding

    public val spacing: Dp
        get() = KitDialogDefaults.spacing

    public val buttonSpacing: Dp
        get() = KitDialogDefaults.buttonSpacing

    public val cancelLabel: String
         get() = KitDialogDefaults.cancelLabel

    public val saveLabel: String
         get() = KitDialogDefaults.saveLabel
}

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.DialogButtonLayout. This will be removed in a later release.", ReplaceWith("DialogButtonLayout", "org.polyfrost.design.ui.components.DialogButtonLayout"))
@ExperimentalOneConfigUiApi
public enum class DialogButtonLayout {
    End,
    Fill;
}

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.ModalDialog. This will be removed in a later release.", ReplaceWith("ModalDialog(onDismiss = onDismiss, modifier = modifier, width = width, title = title, buttons = buttons, dismissOnScrim = dismissOnScrim, dismissOnEscape = dismissOnEscape, padding = padding, spacing = spacing, scrimColor = scrimColor, buttonLayout = buttonLayout, scrollBody = scrollBody, content = content)", "org.polyfrost.design.ui.components.ModalDialog"))
@ExperimentalOneConfigUiApi
@Composable
public fun ModalDialog(
    onDismiss: () -> Unit,
    @IntroducedAt("1.8.0") modifier: Modifier = Modifier,
    @IntroducedAt("1.8.0") width: Dp = DialogDefaults.width,
    @IntroducedAt("1.8.0") title: (@Composable () -> Unit)? = null,
    @IntroducedAt("1.8.0") buttons: (@Composable RowScope.() -> Unit)? = null,
    @IntroducedAt("1.8.0") dismissOnScrim: Boolean = true,
    @IntroducedAt("1.8.0") dismissOnEscape: Boolean = true,
    @IntroducedAt("1.8.0") padding: PaddingValues = DialogDefaults.padding,
    @IntroducedAt("1.8.0") spacing: Dp = DialogDefaults.spacing,
    @IntroducedAt("1.8.0") scrimColor: Color = Color.Unspecified,
    @IntroducedAt("1.8.0") buttonLayout: DialogButtonLayout = DialogButtonLayout.End,
    @IntroducedAt("1.8.0") scrollBody: Boolean = true,
    content: @Composable ColumnScope.() -> Unit,
) {
    KitModalDialog(onDismiss = onDismiss, modifier = modifier, width = width, title = title, buttons = buttons, dismissOnScrim = dismissOnScrim, dismissOnEscape = dismissOnEscape, padding = padding, spacing = spacing, scrimColor = scrimColor, buttonLayout = buttonLayout.toKit(), scrollBody = scrollBody, content = content)
}

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.ModalDialog. This will be removed in a later release.", ReplaceWith("ModalDialog(visible = visible, onDismiss = onDismiss, modifier = modifier, width = width, title = title, buttons = buttons, dismissOnScrim = dismissOnScrim, dismissOnEscape = dismissOnEscape, padding = padding, spacing = spacing, scrimColor = scrimColor, buttonLayout = buttonLayout, scrollBody = scrollBody, content = content)", "org.polyfrost.design.ui.components.ModalDialog"))
@ExperimentalOneConfigUiApi
@Composable
public fun ModalDialog(
    visible: Boolean,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    width: Dp = DialogDefaults.width,
    title: (@Composable () -> Unit)? = null,
    buttons: (@Composable RowScope.() -> Unit)? = null,
    dismissOnScrim: Boolean = true,
    dismissOnEscape: Boolean = true,
    padding: PaddingValues = DialogDefaults.padding,
    spacing: Dp = DialogDefaults.spacing,
    scrimColor: Color = Color.Unspecified,
    buttonLayout: DialogButtonLayout = DialogButtonLayout.End,
    scrollBody: Boolean = true,
    content: @Composable ColumnScope.() -> Unit,
) {
    KitModalDialog(visible = visible, onDismiss = onDismiss, modifier = modifier, width = width, title = title, buttons = buttons, dismissOnScrim = dismissOnScrim, dismissOnEscape = dismissOnEscape, padding = padding, spacing = spacing, scrimColor = scrimColor, buttonLayout = buttonLayout.toKit(), scrollBody = scrollBody, content = content)
}

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.ModalPanel. This will be removed in a later release.", ReplaceWith("ModalPanel(modifier = modifier, width = width, height = height, padding = padding, spacing = spacing, content = content)", "org.polyfrost.design.ui.components.ModalPanel"))
@ExperimentalOneConfigUiApi
@Composable
public fun ModalPanel(
    modifier: Modifier = Modifier,
    width: Dp = DialogDefaults.width,
    height: Dp = Dp.Unspecified,
    padding: PaddingValues = DialogDefaults.padding,
    spacing: Dp = DialogDefaults.spacing,
    content: @Composable ColumnScope.() -> Unit,
) {
    KitModalPanel(modifier = modifier, width = width, height = height, padding = padding, spacing = spacing, content = content)
}

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.DialogTitle. This will be removed in a later release.", ReplaceWith("DialogTitle(text = text, modifier = modifier)", "org.polyfrost.design.ui.components.DialogTitle"))
@ExperimentalOneConfigUiApi
@Composable
public fun DialogTitle(
    text: String,
    @IntroducedAt("1.8.0") modifier: Modifier = Modifier,
) {
    KitDialogTitle(text = text, modifier = modifier)
}

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.DialogButtons. This will be removed in a later release.", ReplaceWith("DialogButtons(modifier = modifier, content = content)", "org.polyfrost.design.ui.components.DialogButtons"))
@ExperimentalOneConfigUiApi
@Composable
public fun DialogButtons(
    @IntroducedAt("1.8.0") modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit,
) {
    KitDialogButtons(modifier = modifier, content = content)
}

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.DialogButtons. This will be removed in a later release.", ReplaceWith("DialogButtons(modifier = modifier, layout = layout, content = content)", "org.polyfrost.design.ui.components.DialogButtons"))
@ExperimentalOneConfigUiApi
@Composable
public fun DialogButtons(
    modifier: Modifier,
    layout: DialogButtonLayout,
    content: @Composable RowScope.() -> Unit,
) {
    KitDialogButtons(modifier = modifier, layout = layout.toKit(), content = content)
}

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.ConfirmDialog. This will be removed in a later release.", ReplaceWith("ConfirmDialog(title = title, text = text, confirmLabel = confirmLabel, onConfirm = onConfirm, onDismiss = onDismiss, modifier = modifier, dismissLabel = dismissLabel, style = style, danger = danger, icon = icon, confirmEnabled = confirmEnabled)", "org.polyfrost.design.ui.components.ConfirmDialog"))
@ExperimentalOneConfigUiApi
@Composable
public fun ConfirmDialog(
    title: String,
    text: String,
    confirmLabel: String?,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    @IntroducedAt("1.8.0") modifier: Modifier = Modifier,
    @IntroducedAt("1.8.0") dismissLabel: String = DialogDefaults.cancelLabel,
    @IntroducedAt("1.8.0") style: ControlStyle = ControlStyle.Primary,
    @IntroducedAt("1.8.0") danger: Boolean = false,
    @IntroducedAt("1.8.0") icon: String? = null,
    @IntroducedAt("1.8.0") confirmEnabled: Boolean = true,
) {
    KitConfirmDialog(title = title, text = text, confirmLabel = confirmLabel, onConfirm = onConfirm, onDismiss = onDismiss, modifier = modifier, dismissLabel = dismissLabel, style = style.toKit(), danger = danger, icon = icon, confirmEnabled = confirmEnabled)
}

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.ConfirmDialog. This will be removed in a later release.", ReplaceWith("ConfirmDialog(visible = visible, title = title, text = text, confirmLabel = confirmLabel, onConfirm = onConfirm, onDismiss = onDismiss, modifier = modifier, dismissLabel = dismissLabel, style = style, danger = danger, icon = icon, confirmEnabled = confirmEnabled)", "org.polyfrost.design.ui.components.ConfirmDialog"))
@ExperimentalOneConfigUiApi
@Composable
public fun ConfirmDialog(
    visible: Boolean,
    title: String,
    text: String,
    confirmLabel: String?,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    dismissLabel: String = DialogDefaults.cancelLabel,
    style: ControlStyle = ControlStyle.Primary,
    danger: Boolean = false,
    icon: String? = null,
    confirmEnabled: Boolean = true,
) {
    KitConfirmDialog(visible = visible, title = title, text = text, confirmLabel = confirmLabel, onConfirm = onConfirm, onDismiss = onDismiss, modifier = modifier, dismissLabel = dismissLabel, style = style.toKit(), danger = danger, icon = icon, confirmEnabled = confirmEnabled)
}

@Deprecated("Kept for binary compatibility", level = DeprecationLevel.HIDDEN)
@ExperimentalOneConfigUiApi
@Composable
public fun ModalDialog(onDismiss: () -> Unit, width: Dp, dismissOnScrim: Boolean, content: @Composable ColumnScope.() -> Unit) {
    ModalDialog(onDismiss, Modifier, width, dismissOnScrim = dismissOnScrim, content = content)
}

@Deprecated("Kept for binary compatibility", level = DeprecationLevel.HIDDEN)
@ExperimentalOneConfigUiApi
@Composable
public fun ModalDialog(
    onDismiss: () -> Unit,
    width: Dp,
    height: Dp,
    padding: PaddingValues,
    spacing: Dp,
    dismissOnScrim: Boolean,
    content: @Composable ColumnScope.() -> Unit,
) {
    ModalDialog(
        onDismiss,
        if (height.isSpecified) Modifier.height(height) else Modifier,
        width,
        dismissOnScrim = dismissOnScrim,
        padding = padding,
        spacing = spacing,
        scrollBody = false,
        content = content,
    )
}

@Deprecated("Kept for binary compatibility", level = DeprecationLevel.HIDDEN)
@ExperimentalOneConfigUiApi
@Composable
public fun ModalPanel(width: Dp, modifier: Modifier, content: @Composable ColumnScope.() -> Unit) {
    ModalPanel(modifier, width, content = content)
}

@Deprecated("Kept for binary compatibility", level = DeprecationLevel.HIDDEN)
@ExperimentalOneConfigUiApi
@Composable
public fun ModalPanel(
    width: Dp,
    height: Dp,
    padding: PaddingValues,
    spacing: Dp,
    modifier: Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    ModalPanel(modifier, width, height, padding, spacing, content)
}

@Deprecated("Kept for binary compatibility", level = DeprecationLevel.HIDDEN)
@ExperimentalOneConfigUiApi
@Composable
public fun ConfirmDialog(
    title: String,
    text: String,
    confirmLabel: String?,
    dismissLabel: String,
    icon: String?,
    danger: Boolean,
    confirmEnabled: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    ConfirmDialog(title, text, confirmLabel, onConfirm, onDismiss, Modifier, dismissLabel, ControlStyle.Primary, danger, icon, confirmEnabled)
}
