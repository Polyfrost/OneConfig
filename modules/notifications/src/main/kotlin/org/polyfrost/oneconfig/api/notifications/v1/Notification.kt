/*
 * This file is part of OneConfig.
 * OneConfig - Next Generation Config Library for Minecraft: Java Edition
 * Copyright (C) 2021~2026 Polyfrost.
 *   <https://polyfrost.org> <https://github.com/Polyfrost/>
 *
 * DO NOT ALTER OR REMOVE COPYRIGHT NOTICES OR THIS FILE HEADER.
 *
 *   OneConfig is licensed under the terms of version 3 of the GNU Lesser
 * General Public License as published by the Free Software Foundation, AND
 * under the Additional Terms Applicable to OneConfig, as published by Polyfrost,
 * either version 1.0 of the Additional Terms, or (at your option) any later
 * version.
 *
 *   This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the GNU
 * Lesser General Public License for more details.
 *
 *   You should have received a copy of the GNU Lesser General Public
 * License.  If not, see <https://www.gnu.org/licenses/>. You should
 * have also received a copy of the Additional Terms Applicable
 * to OneConfig, as published by Polyfrost. If not, see
 * <https://polyfrost.org/legal/oneconfig/additional-terms>
 */

package org.polyfrost.oneconfig.api.notifications.v1

import org.jetbrains.annotations.ApiStatus
import org.jetbrains.skia.Image
import org.polyfrost.compose.render.PolyBitmap
import org.polyfrost.compose.render.PolyColor
import java.util.concurrent.Callable
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong

/**
 * A labeled button rendered underneath a notification body
 *
 * Clicking it runs [onClick]
 *
 * @param label    the text shown on the button
 * @param primary  whether this is the emphasised accent-coloured action as opposed to a subtle one
 * @param onClick  invoked when the button is pressed
 */
public class NotificationAction @JvmOverloads constructor(
    public val label: String,
    public val primary: Boolean = false,
    @get:ApiStatus.Experimental
    public val dismissOnClick: Boolean = true,
    @get:ApiStatus.Experimental
    public val enabled: Boolean = true,
    public val onClick: Runnable = Runnable {},
) {
    public constructor(label: String, primary: Boolean = false, onClick: Runnable = Runnable {}) : this(label, primary, true, true, onClick)
}

/**
 * A single notification
 *
 * Prefer creating these through [Notifications] rather than directly
 *
 * @param title       the bold heading
 * @param message     the supporting body text wrapped to the notification width
 * @param type        the visual [NotificationType] which defaults to [NotificationType.INFO]
 * @param icon        an optional icon drawn to the left of the text and null for none
 * @param duration    how long in milliseconds the toast stays on screen
 *                    Values `<= 0` keep it on screen until it is dismissed manually
 *                    or when a [progress] bar is present until that bar reaches `1`
 * @param progress    an optional supplier returning `0..1`
 *                    When present a progress bar is drawn
 *                    and the toast auto-dismisses once it reports `>= 1`
 * @param actions     optional action buttons drawn below the body
 * @param onClick     optional callback run when the body of the notification is clicked
 */
public class Notification @JvmOverloads constructor(
    title: String,
    message: String,
    type: NotificationType = NotificationType.INFO,
    icon: PolyBitmap? = null,
    @get:ApiStatus.Experimental
    public val iconName: String? = null,
    @get:ApiStatus.Experimental
    public val durationMillis: Long = DEFAULT_DURATION_MILLIS,
    public val persistent: Boolean = false,
    public val progress: Callable<Float>? = null,
    public val actions: List<NotificationAction> = emptyList(),
    public val onClick: Runnable? = null,
    @get:ApiStatus.Experimental
    public val onDismiss: Runnable? = null,
) : NotificationHandle {
    @ApiStatus.Experimental
    public constructor(
        title: String,
        message: String,
        type: NotificationType,
        icon: PolyBitmap?,
        iconName: String?,
        durationMillis: Long,
        persistent: Boolean,
        progress: Callable<Float>?,
        actions: List<NotificationAction>,
        onClick: Runnable?,
        onDismiss: Runnable?,
        source: String?,
        sourceIcon: PolyBitmap?,
    ) : this(title, message, type, icon, iconName, durationMillis, persistent, progress, actions, onClick, onDismiss) {
        this.source = source
        this.sourceIcon = sourceIcon
    }

    @get:ApiStatus.Experimental
    public var source: String? = null
        private set

    @get:ApiStatus.Experimental
    public var sourceIcon: PolyBitmap? = null
        private set

    @get:ApiStatus.Experimental
    public var position: NotificationPosition = NotificationPosition.BOTTOM_RIGHT
        internal set

    @get:ApiStatus.Experimental
    public var iconTint: PolyColor? = null
        internal set

    @Deprecated("Kept for binary compatibility", level = DeprecationLevel.HIDDEN)
    public constructor(
        title: String,
        message: String,
        type: NotificationType = NotificationType.INFO,
        icon: PolyBitmap? = null,
        duration: Float = LEGACY_DURATION,
        progress: Callable<Float>? = null,
        actions: List<NotificationAction> = emptyList(),
        onClick: Runnable? = null,
    ) : this(title, message, type, icon, null, legacyMillis(duration), legacyPersistent(duration, progress), progress, actions, onClick, null) {
        legacyDuration = duration
    }

    @Deprecated("Use the constructor taking durationMillis: Long and persistent")
    public constructor(title: String, message: String, type: NotificationType, icon: PolyBitmap?, duration: Float) :
        this(title, message, type, icon, null, legacyMillis(duration), legacyPersistent(duration, null), null, emptyList(), null, null) {
        legacyDuration = duration
    }

    @Deprecated("Use the constructor taking durationMillis: Long and persistent")
    public constructor(title: String, message: String, type: NotificationType, icon: PolyBitmap?, duration: Float, progress: Callable<Float>?) :
        this(title, message, type, icon, null, legacyMillis(duration), legacyPersistent(duration, progress), progress, emptyList(), null, null) {
        legacyDuration = duration
    }

    @Deprecated("Use the constructor taking durationMillis: Long and persistent")
    public constructor(title: String, message: String, type: NotificationType, icon: PolyBitmap?, duration: Float, progress: Callable<Float>?, actions: List<NotificationAction>) :
        this(title, message, type, icon, null, legacyMillis(duration), legacyPersistent(duration, progress), progress, actions, null, null) {
        legacyDuration = duration
    }

    @Deprecated("Skia images are no longer supported", level = DeprecationLevel.HIDDEN)
    public constructor(
        title: String,
        message: String,
        type: NotificationType = NotificationType.INFO,
        icon: Image? = null,
        duration: Float = LEGACY_DURATION,
        progress: Callable<Float>? = null,
        actions: List<NotificationAction> = emptyList(),
        onClick: Runnable? = null,
    ) : this(title, message, type, null, null, legacyMillis(duration), legacyPersistent(duration, progress), progress, actions, onClick, null) {
        legacyDuration = duration
    }

    @Deprecated("Skia images are no longer supported", level = DeprecationLevel.HIDDEN)
    public constructor(title: String, message: String, type: NotificationType, icon: Image?) :
        this(title, message, type, null as PolyBitmap?)

    @Deprecated("Skia images are no longer supported", level = DeprecationLevel.HIDDEN)
    public constructor(title: String, message: String, type: NotificationType, icon: Image?, duration: Float) :
        this(title, message, type, null, null, legacyMillis(duration), legacyPersistent(duration, null), null, emptyList(), null, null) {
        legacyDuration = duration
    }

    @Deprecated("Skia images are no longer supported", level = DeprecationLevel.HIDDEN)
    public constructor(title: String, message: String, type: NotificationType, icon: Image?, duration: Float, progress: Callable<Float>?) :
        this(title, message, type, null, null, legacyMillis(duration), legacyPersistent(duration, progress), progress, emptyList(), null, null) {
        legacyDuration = duration
    }

    @Deprecated("Skia images are no longer supported", level = DeprecationLevel.HIDDEN)
    public constructor(title: String, message: String, type: NotificationType, icon: Image?, duration: Float, progress: Callable<Float>?, actions: List<NotificationAction>) :
        this(title, message, type, null, null, legacyMillis(duration), legacyPersistent(duration, progress), progress, actions, null, null) {
        legacyDuration = duration
    }

    @Deprecated("Skia images are no longer supported", level = DeprecationLevel.HIDDEN)
    @get:JvmName("getIcon")
    public val skiaIcon: Image? get() = null

    @Volatile
    private var fields = NotificationState(title, message, type, icon = icon)

    @get:ApiStatus.Internal
    public val state: NotificationState
        get() {
            NotificationsManager.revision
            return fields
        }

    public val title: String get() = state.title

    public val message: String get() = state.message

    public val type: NotificationType get() = state.type

    public val icon: PolyBitmap? get() = state.icon

    @Deprecated("Use durationMillis and persistent")
    public val duration: Float get() = legacyDuration ?: if (persistent) -1f else durationMillis.toFloat()

    internal var legacyDuration: Float? = null

    public val id: Long = COUNTER.incrementAndGet()

    public val createdAt: Long = System.currentTimeMillis()

    internal var hovered: Boolean
        get() = state.hovered
        set(value) {
            fields = fields.copy(hovered = value)
        }

    internal var dismissRequested: Boolean
        get() = state.dismissRequested
        set(value) {
            fields = fields.copy(dismissRequested = value)
        }

    internal val revision: Int get() = state.revision

    private val dismissFired = AtomicBoolean(false)

    /**
     * Whether this notification has been seen in the notifications center
     */
    public var read: Boolean
        get() = state.read
        internal set(value) {
            fields = fields.copy(read = value)
        }

    internal val tracksProgress: Boolean get() = tracksProgress(state)

    internal fun tracksProgress(state: NotificationState): Boolean =
        !state.progressEnded && (state.progressValue != null || progress != null)

    public fun progressOrNull(): Float? = progressOrNull(state)

    @ApiStatus.Internal
    public fun progressOrNull(state: NotificationState): Float? {
        if (state.progressEnded) return null
        state.progressValue?.let { return it.coerceIn(0f, 1f) }
        val p = progress ?: return null
        return runCatching { p.call() }.getOrNull()?.coerceIn(0f, 1f)
    }

    @ApiStatus.Experimental
    override fun update(title: String?, message: String?, type: NotificationType?, progress: Float?) {
        NotificationsManager.mutate {
            val old = fields
            fields = old.copy(
                title = title ?: old.title,
                message = message ?: old.message,
                type = type ?: old.type,
                progressValue = progress?.coerceIn(0f, 1f) ?: old.progressValue,
                progressEnded = when {
                    progress != null -> false
                    type != null && type != NotificationType.PROGRESS && type != old.type -> true
                    else -> old.progressEnded
                },
                read = old.read && title == null && message == null && type == null,
                revision = old.revision + 1,
            )
        }
    }

    @ApiStatus.Experimental
    public fun updateIcon(icon: PolyBitmap?) {
        NotificationsManager.mutate { fields = fields.copy(icon = icon) }
    }

    @ApiStatus.Experimental
    override fun dismiss() {
        NotificationsManager.mutate { dismissRequested = true }
    }

    internal fun startProgress() {
        fields = fields.copy(progressValue = 0f)
    }

    internal fun fireDismissed(): Runnable? = if (dismissFired.compareAndSet(false, true)) onDismiss else null

    public companion object {
        @Deprecated("Use DEFAULT_DURATION_MILLIS", ReplaceWith("Notification.DEFAULT_DURATION_MILLIS"))
        public const val DEFAULT_DURATION: Float = 4000f

        @ApiStatus.Experimental
        public const val DEFAULT_DURATION_MILLIS: Long = 4000L

        private const val LEGACY_DURATION = 4000f

        private val COUNTER = AtomicLong()

        private fun legacyMillis(duration: Float): Long = if (duration > 0f) duration.toLong() else DEFAULT_DURATION_MILLIS

        private fun legacyPersistent(duration: Float, progress: Callable<Float>?): Boolean = duration <= 0f && progress == null
    }
}

@ApiStatus.Internal
public data class NotificationState(
    public val title: String,
    public val message: String,
    public val type: NotificationType,
    public val read: Boolean = false,
    public val hovered: Boolean = false,
    public val dismissRequested: Boolean = false,
    public val revision: Int = 0,
    public val progressValue: Float? = null,
    public val progressEnded: Boolean = false,
    public val icon: PolyBitmap? = null,
)

internal fun legacyNotification(
    title: String,
    message: String,
    type: NotificationType,
    icon: PolyBitmap?,
    duration: Float,
    progress: Callable<Float>?,
    actions: List<NotificationAction>,
    onClick: Runnable?,
): Notification = Notification(
    title, message, type, icon, null,
    if (duration > 0f) duration.toLong() else Notification.DEFAULT_DURATION_MILLIS,
    duration <= 0f && progress == null,
    progress, actions, onClick, null,
).also { it.legacyDuration = duration }
