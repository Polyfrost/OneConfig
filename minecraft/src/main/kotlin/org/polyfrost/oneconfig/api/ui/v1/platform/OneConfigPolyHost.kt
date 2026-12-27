@file:OptIn(ExperimentalOneConfigUiApi::class, ExperimentalDesignUiApi::class, InternalDesignUiApi::class)

package org.polyfrost.oneconfig.api.ui.v1.platform

import androidx.compose.ui.graphics.Color
import net.kyori.adventure.text.Component
import org.polyfrost.design.ui.ExperimentalDesignUiApi
import org.polyfrost.design.ui.InternalDesignUiApi
import org.polyfrost.oneconfig.api.notifications.v1.Notification
import org.polyfrost.oneconfig.api.notifications.v1.NotificationType
import org.polyfrost.oneconfig.api.notifications.v1.Notifications
import org.polyfrost.oneconfig.api.notifications.v1.NotificationsManager
import org.polyfrost.oneconfig.api.platform.v1.DesktopHelper
import org.polyfrost.oneconfig.api.platform.v1.Platform
import org.polyfrost.oneconfig.api.ui.v1.ExperimentalOneConfigUiApi
import org.polyfrost.oneconfig.api.ui.v1.OneConfigPrefs
import org.polyfrost.design.ui.components.StatusTone
import org.polyfrost.design.ui.components.UiSound
import org.polyfrost.design.ui.host.PolyAccent
import org.polyfrost.design.ui.host.PolyHost
import org.polyfrost.design.ui.host.PolyPrefs
import org.polyfrost.design.ui.host.PolyToast
import org.polyfrost.design.ui.internal.themes.UITheme
import org.polyfrost.oneconfig.api.ui.v1.keybind.KeybindManager
import org.polyfrost.oneconfig.api.ui.v1.keybind.TextInputFocus
import org.polyfrost.oneconfig.internal.ThemeConfig
import org.polyfrost.oneconfig.internal.ui.keybind.KeybindRecordingBus
import org.polyfrost.oneconfig.internal.ui.sound.UiSoundEvent
import org.polyfrost.oneconfig.internal.ui.sound.UiSounds
import org.polyfrost.oneconfig.internal.ui.themes.ThemeRegistry
import org.polyfrost.oneconfig.internal.ui.themes.siblingTheme
import org.polyfrost.oneconfig.internal.ui.themes.syncNotificationTheme
import org.polyfrost.oneconfig.utils.v1.ClipboardHelper
import org.polyfrost.oneconfig.utils.v1.Multithreading
import java.net.URI
import java.util.function.BooleanSupplier

object OneConfigPolyHost : PolyHost {
    override val narratorActive: Boolean get() = Platform.screen().narratorActive()

    override fun narrate(text: String, interrupt: Boolean) = Platform.screen().narrate(text, interrupt)

    override fun translate(key: String, vararg args: Any?): String? = Platform.i18n().translateString(key, *args).takeIf { it != key }

    override fun wrapPlatformText(value: Any): Any? = Platform.compatibility().wrapPlatformComponent(value)

    override fun resolveComponent(component: Component): String = Platform.compatibility().resolveComponent(component)

    override fun openLink(url: String): Boolean = DesktopHelper.browse(URI(url))

    override fun clipboardText(): String? = ClipboardHelper.getString()

    override fun setClipboardText(text: String) {
        ClipboardHelper.setString(text)
    }

    override fun keyName(key: Int): String = Platform.compatibility().keys().keyName(key)

    override fun mouseName(button: Int): String = Platform.compatibility().keys().mouseName(button)

    override val isMac: Boolean get() = DesktopHelper.isMac

    override val isWindows: Boolean get() = DesktopHelper.isWindows

    override val supportsBackdropGlass: Boolean get() = Platform.screen().supportsBackdropGlass()

    override val pixelRatio: Float get() = Platform.screen().pixelRatio()

    override val surfaceRatio: Float get() = Platform.screen().surfaceRatio()

    override val prefs: PolyPrefs get() = Prefs

    override fun showToast(text: String, tone: StatusTone, durationMillis: Long): PolyToast {
        val notification = Notifications.send(
            text,
            "",
            tone.notificationType(),
            durationMillis = if (durationMillis > 0L) durationMillis else Notification.DEFAULT_DURATION_MILLIS,
            persistent = durationMillis <= 0L,
        )
        return NotificationToast(notification)
    }

    override fun screenKey(): Any? = Platform.screen().current<Any?>()

    override fun playSound(sound: UiSound) {
        UiSounds.play(
            when (sound) {
                UiSound.Click -> UiSoundEvent.CLICK
                UiSound.Open -> UiSoundEvent.OPEN
                UiSound.Close -> UiSoundEvent.CLOSE
                UiSound.SliderTick -> UiSoundEvent.SLIDER_TICK
                UiSound.HudSelect -> UiSoundEvent.HUD_SELECT
                UiSound.HudDragStart -> UiSoundEvent.HUD_DRAG_START
                UiSound.HudDragEnd -> UiSoundEvent.HUD_DRAG_END
                UiSound.HudResizeStart -> UiSoundEvent.HUD_RESIZE_START
                UiSound.HudResizeEnd -> UiSoundEvent.HUD_RESIZE_END
            },
        )
    }

    override val accent: PolyAccent
        get() {
            val color = ThemeConfig.accentColor
            val end = if (color.gradientEnabled) Color(color.gradientArgb) else null
            return PolyAccent(Color(color.argb), end, color.chroma)
        }

    override val activeTheme: UITheme? get() = ThemeRegistry.activeTheme

    override fun activateTheme(theme: UITheme) = ThemeRegistry.activate(theme)

    override fun ensureThemeLoaded() {
        ThemeRegistry.init()
        if (ThemeRegistry.activeTheme == null) ThemeRegistry.loadFromConfig()
    }

    override fun themeShown(theme: UITheme) = syncNotificationTheme(theme)

    override fun themeSibling(theme: UITheme, light: Boolean): UITheme = siblingTheme(theme, light)

    override val isCapturingInput: Boolean get() = KeybindRecordingBus.isRecording

    override fun addInputCapture(capture: BooleanSupplier): AutoCloseable {
        KeybindManager.addInputCapture(capture)
        return AutoCloseable { KeybindManager.removeInputCapture(capture) }
    }

    override fun onTextInputFocus(owner: Any, focused: Boolean) {
        if (focused) TextInputFocus.acquire(owner) else TextInputFocus.release(owner)
    }

    override fun runAsync(task: Runnable) {
        Multithreading.submit(task)
    }

    private object Prefs : PolyPrefs {
        override val animationsEnabled: Boolean get() = OneConfigPrefs.animationsEnabled

        override val reducedMotion: Boolean get() = OneConfigPrefs.reducedMotion

        override val reduceTransparency: Boolean get() = OneConfigPrefs.reduceTransparency

        override val backgroundBlur: Boolean get() = OneConfigPrefs.backgroundBlur

        override val uiScale: Float get() = OneConfigPrefs.uiScale
    }

    private class NotificationToast(private val notification: Notification) : PolyToast {
        override val isShowing: Boolean get() = NotificationsManager.active.any { it === notification }

        override fun dismiss() = Notifications.dismiss(notification)
    }
}

/** Ignores input captures while [screen] is not showing, as a menu that keeps its scene when removed never drops focus */
internal class ScreenPolyHost(private val screen: Any) : PolyHost by OneConfigPolyHost {
    override fun addInputCapture(capture: BooleanSupplier): AutoCloseable =
        OneConfigPolyHost.addInputCapture { screenKey() === screen && capture.asBoolean }
}

private fun StatusTone.notificationType(): NotificationType = when (this) {
    StatusTone.Info -> NotificationType.INFO
    StatusTone.Success -> NotificationType.SUCCESS
    StatusTone.Danger -> NotificationType.ERROR
    StatusTone.Warning -> NotificationType.WARNING
    StatusTone.Neutral -> NotificationType.PROGRESS
}
