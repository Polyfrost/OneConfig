package org.polyfrost.oneconfig.api.ui.v1

import org.polyfrost.oneconfig.api.toggle.v1.ModToggle as ModToggleNew

@Deprecated(
    "Moved to the mod-toggles module",
    ReplaceWith("ModToggle", "org.polyfrost.oneconfig.api.toggle.v1.ModToggle"),
)
public interface ModToggle : ModToggleNew {
    override fun needsSetup(): Boolean = false
}
