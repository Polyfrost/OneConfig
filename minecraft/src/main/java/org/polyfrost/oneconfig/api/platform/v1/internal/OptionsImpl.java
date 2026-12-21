package org.polyfrost.oneconfig.api.platform.v1.internal;

import org.polyfrost.compose.minecraft.platform.McWindow;
import org.polyfrost.oneconfig.api.platform.v1.Options;

public class OptionsImpl implements Options {
    @Override
    public float getGuiScale() {
        return McWindow.effectiveGuiScale();
    }
}
