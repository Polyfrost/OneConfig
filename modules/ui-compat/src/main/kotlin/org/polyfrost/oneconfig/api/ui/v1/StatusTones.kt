// keeps the deprecated UI kit working on top of design-ui
@file:Suppress("DEPRECATION")

package org.polyfrost.oneconfig.api.ui.v1

import org.polyfrost.design.ui.components.StatusTone
import org.polyfrost.oneconfig.api.notifications.v1.NotificationType
import org.polyfrost.oneconfig.api.ui.v1.internal.compat.toKit
import org.polyfrost.oneconfig.api.ui.v1.internal.compat.toOld

@Deprecated("Part of the old OneConfig UI kit. This will be removed in a later release.")
@InternalOneConfigUiApi
public fun NotificationType.toStatusTone(): StatusTone = toKit()

@Deprecated("Part of the old OneConfig UI kit. This will be removed in a later release.")
@InternalOneConfigUiApi
public fun StatusTone.toNotificationType(): NotificationType = toOld()
