package org.polyfrost.oneconfig.api.platform.v1

import org.polyfrost.oneconfig.api.platform.v1.Platform
import java.awt.Desktop
import java.io.File
import java.net.URI

/**
 * Originally based on code from UniversalCraft under LGPL-3.0.
 *
 * [LICENSE](https://github.com/SparkUniverse/UniversalCraft/blob/master/LICENSE)
 */
public object DesktopHelper {

    @JvmStatic
    public var isLinux: Boolean = false
        private set

    @JvmStatic
    public var isXdg: Boolean = false
        private set

    @JvmStatic
    public var isKde: Boolean = false
        private set

    @JvmStatic
    public var isGnome: Boolean = false
        private set

    @JvmStatic
    public var isMac: Boolean = false
        private set

    @JvmStatic
    public var isWindows: Boolean = false
        private set

    init {
        val osName = try {
            System.getProperty("os.name")
        } catch (_: SecurityException) {
            null
        }

        isLinux = osName != null && (osName.startsWith("Linux") || osName.startsWith("LINUX"))
        isMac = osName != null && osName.startsWith("Mac")
        isWindows = osName != null && osName.startsWith("Windows")

        if (isLinux) {
            System.getenv("XDG_SESSION_ID")?.let { isXdg = it.isNotEmpty() }
            System.getenv("GDMSESSION")?.lowercase()?.let {
                isGnome = "gnome" in it
                isKde = "kde" in it
            }
        } else {
            isXdg = false
            isKde = false
            isGnome = false
        }
    }

    /**
     * Opens [uri] on a background thread.
     */
    @JvmStatic
    public fun browse(uri: URI): Boolean {
        return Platform.desktop().browse(uri)
    }

    /**
     * Opens [file] on a background thread.
     */
    @JvmStatic
    public fun open(file: File): Boolean {
        return browse(file.toPath().normalize().toUri())
    }

    @Deprecated("Use open(File) instead", ReplaceWith("open(file)"), DeprecationLevel.HIDDEN)
    @JvmStatic
    public fun edit(file: File): Boolean = open(file)

    // hidden from new code but kept for mods compiled against it
    @Suppress("unused")
    @Deprecated("Use browse(URI), open(File) instead", ReplaceWith("browse(uri) || open(file)"),
        DeprecationLevel.HIDDEN)
    public fun executeIfDesktop(action: Desktop.Action, runnable: (Desktop) -> Unit): Boolean = false
}
