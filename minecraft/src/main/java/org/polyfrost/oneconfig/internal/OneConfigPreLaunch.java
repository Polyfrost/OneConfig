package org.polyfrost.oneconfig.internal;

import net.fabricmc.loader.api.entrypoint.PreLaunchEntrypoint;
import org.polyfrost.compose.render.PolyBitmap;
import org.polyfrost.design.ui.host.DesignUi;
import org.polyfrost.oneconfig.api.ui.v1.platform.OneConfigPolyHost;
import org.polyfrost.oneconfig.internal.l10n.OneConfigTranslations;
import org.slf4j.LoggerFactory;

public final class OneConfigPreLaunch implements PreLaunchEntrypoint {
    @Override
    public void onPreLaunch() {
        OneConfigTranslations.init();
        DesignUi.setHost(OneConfigPolyHost.INSTANCE);
        try {
            PolyBitmap.registerImageReaders();
        } catch (Throwable t) {
            LoggerFactory.getLogger(OneConfigPreLaunch.class).error("Failed to register WebP/ICO image readers; AWT is unavailable", t);
        }
    }
}
