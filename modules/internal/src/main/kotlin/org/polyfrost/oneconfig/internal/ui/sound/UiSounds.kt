package org.polyfrost.oneconfig.internal.ui.sound

import org.polyfrost.oneconfig.internal.OneConfigConfig
import java.util.ServiceLoader

object UiSounds {
    private val service: UiSoundService? by lazy { loadService() }

    private var ambienceActive = false

    private var ambienceTheme: UiSoundTheme? = null

    private fun loadService(): UiSoundService? = try {
        val it = ServiceLoader.load(UiSoundService::class.java, UiSoundService::class.java.classLoader).iterator()
        if (it.hasNext()) it.next() else null
    } catch (_: Throwable) {
        null
    }

    private fun soundVolume(): Float = (OneConfigConfig.uiSoundVolume / 100f).coerceIn(0f, 1f)

    private fun ambienceVolume(): Float = (OneConfigConfig.uiAmbienceVolume / 100f).coerceIn(0f, 1f)

    fun play(event: UiSoundEvent) {
        if (!OneConfigConfig.enableUISounds) return
        val v = soundVolume()
        if (v <= 0f) return
        service?.play(event, UiSoundTheme.current(), v)
    }

    /** At volume 0 it counts as off, since silent ambience would still mute the game's music */
    private fun ambienceEnabled(): Boolean = OneConfigConfig.enableUIAmbience && ambienceVolume() > 0f

    @JvmStatic
    @Synchronized
    fun acquireAmbience() {
        if (ambienceActive) return
        ambienceActive = true
        startAmbienceIfEnabled()
    }

    @JvmStatic
    @Synchronized
    fun releaseAmbience() {
        if (!ambienceActive) return
        ambienceActive = false
        service?.stopAmbience(false)
    }

    @JvmStatic
    @Synchronized
    fun refreshAmbience() {
        if (!ambienceActive) return
        if (!ambienceEnabled()) {
            service?.stopAmbience(false)
            return
        }
        // the old theme's loop would keep playing if the new theme's sounds can't be downloaded
        if (ambienceTheme != UiSoundTheme.current()) service?.stopAmbience(true)
        startAmbienceIfEnabled()
    }

    @JvmStatic
    @JvmOverloads
    @Synchronized
    fun onSoundThemeChanged(preview: UiSoundEvent = UiSoundEvent.OPEN) {
        play(preview)
        if (ambienceActive && ambienceEnabled()) {
            service?.stopAmbience(true)
            startAmbienceIfEnabled()
        }
    }

    @JvmStatic
    @Synchronized
    fun syncAmbienceTheme() {
        if (!ambienceActive || !ambienceEnabled()) return
        if (ambienceTheme == UiSoundTheme.current()) return
        service?.stopAmbience(true)
        startAmbienceIfEnabled()
    }

    private fun startAmbienceIfEnabled() {
        if (!ambienceEnabled()) return
        val theme = UiSoundTheme.current()
        ambienceTheme = theme
        service?.startAmbience(theme, ambienceVolume())
    }
}
