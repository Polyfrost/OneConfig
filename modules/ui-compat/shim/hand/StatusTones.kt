package org.polyfrost.oneconfig.api.ui.v1

import org.polyfrost.design.ui.components.StatusTone
import org.polyfrost.oneconfig.api.notifications.v1.NotificationType
import org.polyfrost.oneconfig.api.ui.v1.internal.compat.toKit
import org.polyfrost.oneconfig.api.ui.v1.internal.compat.toOld

@InternalOneConfigUiApi
public fun NotificationType.toStatusTone(): StatusTone = toKit()

@InternalOneConfigUiApi
public fun StatusTone.toNotificationType(): NotificationType = toOld()
