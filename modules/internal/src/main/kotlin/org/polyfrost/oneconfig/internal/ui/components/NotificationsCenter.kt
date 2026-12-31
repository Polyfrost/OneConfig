package org.polyfrost.oneconfig.internal.ui.components

import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import org.polyfrost.compose.host.controller.Controllers
import org.polyfrost.design.ui.a11y.Motion
import org.polyfrost.design.ui.a11y.focusRing
import org.polyfrost.design.ui.components.BadgeTone
import org.polyfrost.design.ui.components.ControlSize
import org.polyfrost.design.ui.components.ControlStyle
import org.polyfrost.design.ui.components.Divider
import org.polyfrost.design.ui.components.MenuAction
import org.polyfrost.design.ui.components.MenuEntry
import org.polyfrost.design.ui.components.MenuSeparator
import org.polyfrost.design.ui.components.PanelHeader
import org.polyfrost.design.ui.components.ProgressBar
import org.polyfrost.design.ui.components.ScrollContainer
import org.polyfrost.design.ui.components.StatusDot
import org.polyfrost.design.ui.components.SurfaceKind
import org.polyfrost.design.ui.components.TextButton
import org.polyfrost.design.ui.components.contextMenu
import org.polyfrost.design.ui.components.control
import org.polyfrost.design.ui.components.themedSurface
import org.polyfrost.design.ui.internal.components.Icon
import org.polyfrost.design.ui.internal.components.fadingEdges
import org.polyfrost.design.ui.internal.components.rememberInteractionSource
import org.polyfrost.design.ui.internal.themes.Accent
import org.polyfrost.design.ui.internal.themes.LocalTheme
import org.polyfrost.oneconfig.api.notifications.v1.Notification
import org.polyfrost.oneconfig.api.notifications.v1.NotificationAction
import org.polyfrost.oneconfig.api.notifications.v1.NotificationState
import org.polyfrost.oneconfig.api.notifications.v1.NotificationType
import org.polyfrost.oneconfig.api.notifications.v1.NotificationsManager
import org.polyfrost.oneconfig.utils.v1.ClipboardHelper
import org.polyfrost.oneconfig.utils.v1.Formatters
import java.time.Instant

private val PanelWidth = 368.dp
private val ButtonShape @Composable @ReadOnlyComposable get() = LocalTheme.current.buttonShape

@Composable
fun NotificationsCenter() {
    val theme = LocalTheme.current
    val history = NotificationsManager.history

    Column(
        modifier = Modifier
            .width(PanelWidth)
            .themedSurface(SurfaceKind.Popup)
            .padding(horizontal = 14.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        PanelHeader(translated("oneconfig.sidebar.notifications", "Notifications"))

        if (history.isEmpty()) {
            Text(
                translated("oneconfig.notifications.empty", "You're all caught up."),
                color = theme.textColorSecondary,
                fontSize = theme.typography.small.fontSize,
                modifier = Modifier.padding(vertical = 8.dp),
            )
        } else {
            ScrollContainer(rememberScrollState(), Modifier.heightIn(max = 420.dp), fadingEdges = true) {
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    history.forEachIndexed { index, notification ->
                        NotificationRow(notification)
                        if (index != history.lastIndex) Divider()
                    }
                }
            }
        }

        Divider()

        Footer()
    }
}

@Composable
private fun NotificationRow(notification: Notification) {
    val theme = LocalTheme.current
    val state = notification.state
    val accent = accentFor(state.type)

    Row(
        modifier = Modifier
            .contextMenu { notificationMenu(notification) }
            .then(
                if (notification.actions.none { it.enabled }) {
                    Modifier.focusProperties { canFocus = Controllers.isActive }.focusRing(ButtonShape).focusable()
                } else {
                    Modifier
                },
            ),
        horizontalArrangement = Arrangement.spacedBy(13.dp),
    ) {
        Box(Modifier.size(32.dp).padding(4.dp), contentAlignment = Alignment.Center) {
            Icon(notification.iconName ?: state.type.iconName, color = accent, modifier = Modifier.size(24.dp))
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    state.title,
                    color = accent,
                    fontSize = theme.typography.body.fontSize,
                    lineHeight = 20.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f).padding(end = 8.dp),
                )
                Text(
                    Formatters.relativeTime(Instant.ofEpochMilli(notification.createdAt)),
                    color = theme.textColorSecondary,
                    fontSize = theme.typography.caption.fontSize,
                )
                if (!state.read) {
                    StatusDot(BadgeTone.Accent, Modifier.padding(start = 6.dp), contentDescription = translated("oneconfig.notifications.unread", "Unread"))
                }
            }
            if (state.message.isNotEmpty()) {
                Text(
                    state.message,
                    color = theme.textColorSecondary,
                    fontSize = theme.typography.small.fontSize,
                    lineHeight = 21.sp,
                )
            }

            val progress = liveProgress(notification, state)
            if (progress != null) {
                ProgressBar(progress, Modifier.padding(top = 8.dp), ControlSize.Regular)
            }

            if (notification.actions.isNotEmpty()) {
                Row(
                    modifier = Modifier.padding(top = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    for (action in notification.actions) ActionButton(notification, action, state.type)
                }
            }
        }
    }
}

@Composable
private fun ActionButton(notification: Notification, action: NotificationAction, type: NotificationType) {
    TextButton(
        action.label,
        {
            action.onClick.run()
            if (action.dismissOnClick) NotificationsManager.remove(notification)
        },
        style = when {
            !action.primary -> ControlStyle.Secondary
            type == NotificationType.ERROR -> ControlStyle.DangerFilled
            else -> ControlStyle.Primary
        },
        size = ControlSize.Compact,
        enabled = action.enabled,
    )
}

private fun notificationMenu(notification: Notification): List<MenuEntry> = listOf(
    MenuAction(translated("oneconfig.notifications.dismiss", "Dismiss"), { NotificationsManager.remove(notification) }, icon = "close"),
    MenuAction(
        translated("oneconfig.notifications.copy", "Copy text"),
        { ClipboardHelper.setString(notification.state.let { listOf(it.title, it.message) }.filter { it.isNotEmpty() }.joinToString("\n")) },
        icon = "copy",
    ),
    MenuSeparator,
    MenuAction(
        translated("oneconfig.notifications.clear_all", "Clear all notifications"),
        { NotificationsManager.clearHistory() },
        icon = "trash",
        danger = true,
    ),
)

@Composable
private fun Footer() {
    val theme = LocalTheme.current
    val source = rememberInteractionSource()
    val isHovered by source.collectIsHoveredAsState()
    val color by Motion.animateColorAsState(if (isHovered) theme.textColor else theme.textColor.copy(0.85f))
    val label = translated("oneconfig.notifications.clear_all", "Clear all notifications")

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = Modifier
                .focusRing(ButtonShape)
                .clip(ButtonShape)
                .control(label, { NotificationsManager.clearHistory() }, indication = false, interactionSource = source, focusRing = false)
                .pointerHoverIcon(PointerIcon.Hand),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon("trash", color = color, modifier = Modifier.size(18.dp))
            Text(label, theme.typography.smallMedium, color = color)
        }
    }
}

@Composable
@ReadOnlyComposable
private fun accentFor(type: NotificationType): Color = when (type) {
    NotificationType.INFO -> LocalTheme.current.textColor
    NotificationType.SUCCESS -> LocalTheme.current.success
    NotificationType.ERROR -> LocalTheme.current.error
    NotificationType.WARNING -> LocalTheme.current.warning
    NotificationType.PROGRESS -> Accent
}

@Composable
private fun liveProgress(notification: Notification, state: NotificationState): Float? {
    var observed by remember(notification.id) { mutableStateOf<Float?>(null) }
    val progress = observed.let { notification.progressOrNull(state) }
    if (progress != null && progress < 1f && notification.progress != null) {
        LaunchedEffect(notification.id) {
            while (true) {
                delay(PROGRESS_POLL_MILLIS)
                val next = notification.progressOrNull(notification.state)
                if (next != observed) observed = next
            }
        }
    }
    return progress
}

private const val PROGRESS_POLL_MILLIS = 50L
