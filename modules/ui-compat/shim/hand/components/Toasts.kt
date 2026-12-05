package org.polyfrost.oneconfig.api.ui.v1.components

import org.polyfrost.oneconfig.api.notifications.v1.NotificationType
import org.polyfrost.oneconfig.api.ui.v1.ExperimentalOneConfigUiApi
import org.polyfrost.oneconfig.api.ui.v1.internal.compat.toKit
import org.polyfrost.oneconfig.api.ui.v1.internal.compat.toOld
import org.polyfrost.design.ui.components.Toasts as KitToasts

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
