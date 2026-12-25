@file:OptIn(ExperimentalOneConfigUiApi::class)
// keeps the deprecated UI kit working on top of design-ui
@file:Suppress("DEPRECATION")

package org.polyfrost.oneconfig.api.ui.v1.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import org.polyfrost.oneconfig.api.notifications.v1.NotificationType
import org.polyfrost.oneconfig.api.ui.v1.ExperimentalOneConfigUiApi
import org.polyfrost.oneconfig.api.ui.v1.internal.compat.toKit
import org.polyfrost.oneconfig.api.ui.v1.internal.compat.toOld
import org.polyfrost.design.ui.components.ToastDefaults as KitToastDefaults
import org.polyfrost.design.ui.components.ToastHandle as KitToastHandle
import org.polyfrost.design.ui.components.ToastHost as KitToastHost
import org.polyfrost.design.ui.components.Toasts as KitToasts

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.Toasts. This will be removed in a later release.", ReplaceWith("Toasts", "org.polyfrost.design.ui.components.Toasts"))
@ExperimentalOneConfigUiApi
public object Toasts {
    @JvmStatic
    public fun show(text: String, type: NotificationType = NotificationType.INFO, durationMillis: Long = 4000L): ToastHandle =
        show(text, type, durationMillis, null)

    @JvmStatic
    public fun show(text: String, type: NotificationType = NotificationType.INFO, durationMillis: Long = 4000L, style: ToastStyle?): ToastHandle =
        KitToasts.show(text, type.toKit(), durationMillis, style?.toKit()).toOld()

    @JvmStatic
    public fun dismissAll() {
        KitToasts.dismissAll()
    }
}

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.ToastHandle. This will be removed in a later release.", ReplaceWith("ToastHandle", "org.polyfrost.design.ui.components.ToastHandle"))
@ExperimentalOneConfigUiApi
public class ToastHandle private constructor(
    internal val kit: KitToastHandle,
    // the marker only tells this constructor apart from the public one
    @Suppress("UNUSED_PARAMETER") marker: Unit,
) {
    internal constructor(kit: KitToastHandle) : this(kit, Unit)

    public val isShowing: Boolean
         get() = kit.isShowing

    public fun dismiss() {
        kit.dismiss()
    }
}

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.ToastStyle. This will be removed in a later release.", ReplaceWith("ToastStyle", "org.polyfrost.design.ui.components.ToastStyle"))
@ExperimentalOneConfigUiApi
public class ToastStyle(
    public val icon: String? = null,
    public val iconColor: Color = Color.Unspecified,
    public val borderColor: Color = Color.Unspecified,
) {
    override fun equals(other: Any?): Boolean =
        other is ToastStyle && other.icon == icon && other.iconColor == iconColor && other.borderColor == borderColor

    override fun hashCode(): Int = ((icon?.hashCode() ?: 0) * 31 + iconColor.hashCode()) * 31 + borderColor.hashCode()
}

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.ToastDefaults. This will be removed in a later release.", ReplaceWith("ToastDefaults", "org.polyfrost.design.ui.components.ToastDefaults"))
@ExperimentalOneConfigUiApi
public object ToastDefaults {
    public const val maxVisible: Int = 3

    public val maxWidth: Dp
        get() = KitToastDefaults.maxWidth

    public val margin: Dp
        get() = KitToastDefaults.margin

    public val alignment: Alignment
        get() = KitToastDefaults.alignment

    public val borderWidth: Dp
        get() = KitToastDefaults.borderWidth
}

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.ToastHost. This will be removed in a later release.", ReplaceWith("ToastHost(modifier = modifier, alignment = alignment, inPlace = inPlace, margin = margin)", "org.polyfrost.design.ui.components.ToastHost"))
@ExperimentalOneConfigUiApi
@Composable
public fun ToastHost(
    modifier: Modifier = Modifier,
    alignment: Alignment = ToastDefaults.alignment,
    inPlace: Boolean = false,
    margin: Dp = ToastDefaults.margin,
) {
    KitToastHost(modifier = modifier, alignment = alignment, inPlace = inPlace, margin = margin)
}
