package org.polyfrost.oneconfig.internal

import net.fabricmc.loader.api.entrypoint.PreLaunchEntrypoint
import org.polyfrost.compose.render.PolyBitmap
import org.polyfrost.design.ui.InternalDesignUiApi
import org.polyfrost.design.ui.host.DesignUi
import org.polyfrost.oneconfig.api.ui.v1.platform.OneConfigPolyHost
import org.slf4j.LoggerFactory

@OptIn(InternalDesignUiApi::class) // the host has to be set before anything uses the UI kit
class OneConfigPreLaunch : PreLaunchEntrypoint {
    override fun onPreLaunch() {
        DesignUi.host = OneConfigPolyHost
        try {
            PolyBitmap.registerImageReaders()
        } catch (t: Throwable) {
            LoggerFactory.getLogger(OneConfigPreLaunch::class.java).error("Failed to register WebP/ICO image readers; AWT is unavailable", t)
        }
    }
}
