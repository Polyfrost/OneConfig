package org.polyfrost.oneconfig.api.platform.v1.internal;

import org.polyfrost.compose.minecraft.platform.McWindow;
import org.polyfrost.oneconfig.api.platform.v1.Options;

public class OptionsImpl implements Options {
    @Override
    public float getGuiScale() {
        // must match the scale PolyCompose draws the HUD at: options.guiScale() can be 0 (Auto), and Window.getGuiScale()
        // is rounded when another mod sets a fractional scale, and either one misplaces and mis-sizes every HUD
        return McWindow.effectiveGuiScale();
    }
}
