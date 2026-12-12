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

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import org.polyfrost.compose.composables.NodeBox
import org.polyfrost.compose.composables.NodeCanvas
import org.polyfrost.compose.composables.NodeColumn
import org.polyfrost.compose.composables.NodeRow
import org.polyfrost.compose.composables.NodeText
import org.polyfrost.compose.composables.PolyModifier
import org.polyfrost.compose.composables.align
import org.polyfrost.compose.composables.background
import org.polyfrost.compose.composables.border
import org.polyfrost.compose.composables.fade
import org.polyfrost.compose.composables.height
import org.polyfrost.compose.composables.margin
import org.polyfrost.compose.composables.padding
import org.polyfrost.compose.composables.size
import org.polyfrost.compose.composables.tag
import org.polyfrost.compose.composables.width
import org.polyfrost.compose.layout.PolyAlign
import org.polyfrost.compose.render.PolyBitmap
import org.polyfrost.compose.render.PolyFont

private const val CARD_WIDTH = 340f
private const val CARD_PAD_H = 14f
private const val CARD_PAD_V = 16f
private const val CONTENT_WIDTH = CARD_WIDTH - CARD_PAD_H * 2f
private const val ICON_SIZE = 24f
private const val ICON_GAP = 12f
private const val SCREEN_MARGIN = 16f
private const val SOURCE_SIZE = 10f

private const val TITLE_SIZE = 14f
private const val MESSAGE_SIZE = 12f

private const val ICON_RASTER_SCALE = 2f

internal sealed interface ToastHit {
    val notification: Notification

    data class Body(override val notification: Notification) : ToastHit
    data class Action(override val notification: Notification, val action: NotificationAction) : ToastHit
}

private const val ENTER_NANOS = 220_000_000L
private const val EXIT_NANOS = 220_000_000L
private const val PROGRESS_LINGER_NANOS = 600_000_000L

internal object ToastViewport {
    var width by mutableStateOf(0f)
    var height by mutableStateOf(0f)
    var scale by mutableStateOf(1f)
    var insetTop by mutableStateOf(0f)
    var insetRight by mutableStateOf(0f)
}

@Composable
public fun NotificationToasts() {
    val w = ToastViewport.width
    val h = ToastViewport.height
    if (w <= 0f || h <= 0f) return

    val scale = ToastViewport.scale.takeIf { it > 0f } ?: 1f
    val top = if (ToastViewport.insetTop > 0f) ToastViewport.insetTop / scale else SCREEN_MARGIN
    val right = if (ToastViewport.insetRight > 0f) ToastViewport.insetRight / scale else SCREEN_MARGIN
    val active = NotificationsManager.active

    NodeBox(modifier = PolyModifier.width(w).height(h)) {
        ToastStack(active, NotificationPosition.TOP_CENTER, PolyModifier.align(PolyAlign.Top).margin(top = top))
        ToastStack(active, NotificationPosition.TOP_RIGHT, PolyModifier.align(PolyAlign.TopRight).margin(top = top, right = right))
        ToastStack(active, NotificationPosition.BOTTOM_RIGHT, PolyModifier.align(PolyAlign.BottomRight).margin(SCREEN_MARGIN))
    }
}

@Composable
private fun ToastStack(active: List<Notification>, position: NotificationPosition, modifier: PolyModifier) {
    if (active.none { it.position == position }) return
    NodeColumn(gap = 12f, modifier = modifier) {
        for (notification in active) {
            if (notification.position != position) continue
            key(notification.id) { Toast(notification) }
        }
    }
}

@Composable
private fun Toast(notification: Notification) {
    var appear by remember { mutableStateOf(0f) }
    val opaque by remember { derivedStateOf { appear >= 1f } }
    val timeFraction = remember { mutableStateOf(1f) }
    val progressValue = remember { mutableStateOf(quantize(notification.progressOrNull() ?: 0f)) }

    LaunchedEffect(notification.id) {
        val enterStart = withFrameNanos { it }
        while (true) {
            val now = withFrameNanos { it }
            val t = ((now - enterStart).coerceAtLeast(0L).toFloat() / ENTER_NANOS).coerceIn(0f, 1f)
            appear = easeOutCubic(t)
            notification.progressOrNull()?.let { progressValue.value = quantize(it) }
            if (t >= 1f) break
        }
        appear = 1f

        var revision = notification.revision
        var remaining = durationNanos(notification)
        var completedAt = -1L
        var last = withFrameNanos { it }
        while (!notification.dismissRequested) {
            val now = withFrameNanos { it }
            val dt = now - last
            last = now
            val state = notification.state
            if (state.revision != revision) {
                revision = state.revision
                remaining = durationNanos(notification)
                completedAt = -1L
            }
            if (notification.tracksProgress(state)) {
                val progress = notification.progressOrNull(state)
                if (progress != null) progressValue.value = quantize(progress)
                if (progress == null || progress < 1f) {
                    completedAt = -1L
                } else {
                    if (completedAt < 0L) completedAt = now
                    if (now - completedAt >= PROGRESS_LINGER_NANOS) break
                }
                continue
            }
            completedAt = -1L
            if (notification.persistent) continue
            if (!state.hovered) remaining -= dt
            timeFraction.value = quantize((remaining.toFloat() / durationNanos(notification)).coerceIn(0f, 1f))
            if (remaining <= 0L) break
        }
        timeFraction.value = 0f

        val exitStart = withFrameNanos { it }
        while (true) {
            val now = withFrameNanos { it }
            val t = ((now - exitStart).coerceAtLeast(0L).toFloat() / EXIT_NANOS).coerceIn(0f, 1f)
            appear = 1f - easeInCubic(t)
            if (t >= 1f) break
        }
        NotificationsManager.dismiss(notification)
    }

    val state = notification.state
    val hasProgress = notification.tracksProgress(state)
    val bgBase = if (state.hovered) NotificationTheme.background.lighten(0.06f) else NotificationTheme.background

    NodeColumn(
        gap = 12f,
        modifier = PolyModifier
            .width(CARD_WIDTH)
            .background(bgBase, NotificationTheme.radiusCard)
            .border(NotificationTheme.border, 1f, NotificationTheme.radiusCard)
            .padding(horizontal = CARD_PAD_H, vertical = CARD_PAD_V)
            .tag(ToastHit.Body(notification))
            .fade(if (opaque) null else ({ appear })),
    ) {
        NodeRow(gap = ICON_GAP) {
            ToastIcon(notification, state.type)
            NodeColumn(gap = 4f) {
                notification.source?.let { SourceLine(it, notification.sourceIcon) }
                NodeText(state.title, color = NotificationTheme.accentFor(state.type), fontSize = TITLE_SIZE, font = NotificationTheme.fontTitle)
                val bodyFont = messageFont()
                val message = state.message
                val lines = remember(message, bodyFont) {
                    wrapText(message, TEXT_WIDTH, bodyFont)
                }
                for (line in lines) {
                    NodeText(line, color = NotificationTheme.textSecondary, fontSize = MESSAGE_SIZE, font = NotificationTheme.fontBody)
                }
            }
        }

        val showTimer = !hasProgress && !notification.persistent && notification.actions.isEmpty()
        if (hasProgress) {
            ProgressBar { progressValue.value }
        } else if (showTimer) {
            ProgressBar { timeFraction.value }
        }

        if (notification.actions.isNotEmpty()) {
            NodeRow(gap = 16f) {
                for (action in notification.actions) {
                    ActionButton(notification, action, state.type)
                }
            }
        }
    }
}

private fun durationNanos(notification: Notification): Long =
    notification.durationMillis.coerceIn(1L, Long.MAX_VALUE / 1_000_000L) * 1_000_000L

private fun quantize(value: Float): Float {
    val barPixels = (CONTENT_WIDTH * ToastViewport.scale).coerceAtLeast(1f)
    return Math.round(value * barPixels) / barPixels
}

@Composable
private fun ProgressBar(progress: () -> Float) {
    val accent = NotificationTheme.accent
    NodeBox(
        modifier = PolyModifier
            .width(CONTENT_WIDTH)
            .height(6f)
            .background(NotificationTheme.progressTrackColor(), NotificationTheme.radiusProgress),
    ) {
        NodeCanvas(PolyModifier.width(CONTENT_WIDTH).height(6f), live = true) { x, y, _, h ->
            val fillWidth = (CONTENT_WIDTH * progress()).coerceIn(0f, CONTENT_WIDTH)
            if (fillWidth > 0f) rect(x, y, fillWidth, h, accent, NotificationTheme.radiusProgress)
        }
    }
}

@Composable
private fun ActionButton(notification: Notification, action: NotificationAction, type: NotificationType) {
    val hovered = action.enabled && ToastInput.hoveredAction === action
    val base = if (action.primary) NotificationTheme.actionFillFor(type) else NotificationTheme.subtleButton
    val fill = if (hovered) base.lighten(0.12f) else base
    val textColor = if (action.primary) NotificationTheme.onActionFillFor(type) else NotificationTheme.actionSubtleText
    NodeBox(
        modifier = PolyModifier
            .background(if (action.enabled) fill else fill.multiplyAlpha(NotificationTheme.disabledAlpha), NotificationTheme.radiusButton)
            .padding(horizontal = 12f, vertical = 6f)
            .tag(ToastHit.Action(notification, action)),
    ) {
        NodeText(action.label, color = if (action.enabled) textColor else textColor.multiplyAlpha(NotificationTheme.disabledAlpha), fontSize = MESSAGE_SIZE, font = NotificationTheme.fontTitle)
    }
}

@Composable
private fun SourceLine(source: String, icon: PolyBitmap?) {
    NodeRow(gap = 4f) {
        if (icon != null) {
            NodeCanvas(modifier = PolyModifier.size(SOURCE_SIZE, SOURCE_SIZE).align(PolyAlign.Center)) { x, y, w, h ->
                val s = minOf(w / icon.width, h / icon.height)
                image(icon, x + (w - icon.width * s) / 2f, y + (h - icon.height * s) / 2f, icon.width * s, icon.height * s)
            }
        }
        NodeText(source, color = NotificationTheme.textSecondary, fontSize = SOURCE_SIZE, font = NotificationTheme.fontBody)
    }
}

@Composable
private fun ToastIcon(notification: Notification, type: NotificationType) {
    val custom = notification.icon
    if (custom != null) {
        NodeCanvas(modifier = PolyModifier.size(ICON_SIZE, ICON_SIZE).align(PolyAlign.Top)) { x, y, w, h ->
            val s = minOf(w / custom.width, h / custom.height)
            image(custom, x + (w - custom.width * s) / 2f, y + (h - custom.height * s) / 2f, custom.width * s, custom.height * s)
        }
    } else {
        val accent = notification.iconTint ?: NotificationTheme.accentFor(type)
        val iconFolder = NotificationTheme.iconFolder
        val name = notification.iconName ?: type.iconName
        NodeCanvas(modifier = PolyModifier.size(ICON_SIZE, ICON_SIZE).align(PolyAlign.Top)) { x, y, w, h ->
            val pixelSize = Math.ceil((w * ToastViewport.scale * ICON_RASTER_SCALE).toDouble()).toInt()
            // white masks tinted when drawn, so animating theme colours don't rasterize and cache a mask per colour
            val img = if (name.endsWith(".svg")) {
                SvgMask.get(if (name.startsWith("/")) name else "/$name", pixelSize, WHITE)
            } else {
                iconFolder?.let { SvgMask.get("/assets/oneconfig/ico/$it/$name.svg", pixelSize, WHITE) }
                    ?: SvgMask.get("/assets/oneconfig/ico/$name.svg", pixelSize, WHITE)
            }
            if (img != null) image(img, x, y, w, h, 0f, 0f, 1f, 1f, accent)
        }
    }
}

private const val TEXT_WIDTH = CONTENT_WIDTH - ICON_SIZE - ICON_GAP
private const val WHITE = -1

private fun messageFont(): PolyFont = NotificationTheme.fontBody?.let { PolyFont(it, MESSAGE_SIZE) } ?: PolyFont.default(MESSAGE_SIZE)

private fun wrapText(text: String, maxWidth: Float, font: PolyFont): List<String> {
    if (text.isEmpty()) return emptyList()
    if (font.measureTextWidth(text) <= maxWidth) return listOf(text)
    val lines = ArrayList<String>()
    var current = StringBuilder()
    for (word in text.split(' ')) {
        val candidate = if (current.isEmpty()) word else "$current $word"
        if (font.measureTextWidth(candidate) <= maxWidth) {
            current = StringBuilder(candidate)
        } else {
            if (current.isNotEmpty()) lines.add(current.toString())
            current = StringBuilder(word)
        }
    }
    if (current.isNotEmpty()) lines.add(current.toString())
    return lines
}

private fun easeOutCubic(t: Float): Float {
    val x = 1f - t
    return 1f - x * x * x
}

private fun easeInCubic(t: Float): Float = t * t * t
