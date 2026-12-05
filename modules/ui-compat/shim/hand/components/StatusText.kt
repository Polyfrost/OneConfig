package org.polyfrost.oneconfig.api.ui.v1.components

import androidx.compose.runtime.Stable
import org.polyfrost.oneconfig.api.notifications.v1.NotificationType
import org.polyfrost.oneconfig.api.ui.v1.ExperimentalOneConfigUiApi
import org.polyfrost.oneconfig.api.ui.v1.internal.compat.toKit
import org.polyfrost.oneconfig.api.ui.v1.internal.compat.toOld
import org.polyfrost.design.ui.components.StatusMessage as KitStatusMessage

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
