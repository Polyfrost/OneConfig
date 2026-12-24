// keeps the deprecated UI kit working on top of design-ui
@file:Suppress("DEPRECATION")

package org.polyfrost.oneconfig.api.ui.v1.theme

import androidx.compose.ui.graphics.Color
import org.polyfrost.oneconfig.api.ui.v1.ExperimentalOneConfigUiApi
import org.polyfrost.design.ui.theme.ThemeBuilder as KitThemeBuilder

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.theme.ThemeBuilder. This will be removed in a later release.", ReplaceWith("ThemeBuilder", "org.polyfrost.design.ui.theme.ThemeBuilder"))
@ExperimentalOneConfigUiApi
public class ThemeBuilder private constructor(
    internal val kit: KitThemeBuilder,
    // the marker only tells this constructor apart from the public one
    @Suppress("UNUSED_PARAMETER") marker: Unit,
) {
    internal constructor(kit: KitThemeBuilder) : this(kit, Unit)

    public var pageBackground: Color?
        get() = kit.pageBackground
        set(value) {
            kit.pageBackground = value
        }

    public var sidebarBackground: Color?
        get() = kit.sidebarBackground
        set(value) {
            kit.sidebarBackground = value
        }

    public var chipBackground: Color?
        get() = kit.chipBackground
        set(value) {
            kit.chipBackground = value
        }

    public var modCardBackground: Color?
        get() = kit.modCardBackground
        set(value) {
            kit.modCardBackground = value
        }

    public var componentBackground: Color?
        get() = kit.componentBackground
        set(value) {
            kit.componentBackground = value
        }

    public var popupBackground: Color?
        get() = kit.popupBackground
        set(value) {
            kit.popupBackground = value
        }

    public var borderColor: Color?
        get() = kit.borderColor
        set(value) {
            kit.borderColor = value
        }

    public var textColor: Color?
        get() = kit.textColor
        set(value) {
            kit.textColor = value
        }

    public var textColorSecondary: Color?
        get() = kit.textColorSecondary
        set(value) {
            kit.textColorSecondary = value
        }

    public var accentTextColor: Color?
        get() = kit.accentTextColor
        set(value) {
            kit.accentTextColor = value
        }

    public var shadowColor: Color?
        get() = kit.shadowColor
        set(value) {
            kit.shadowColor = value
        }

    public var controlThumbColor: Color?
        get() = kit.controlThumbColor
        set(value) {
            kit.controlThumbColor = value
        }

    public var favoriteColor: Color?
        get() = kit.favoriteColor
        set(value) {
            kit.favoriteColor = value
        }

    public var controlTrackColor: Color?
        get() = kit.controlTrackColor
        set(value) {
            kit.controlTrackColor = value
        }

    public var shadowEnabled: Boolean?
        get() = kit.shadowEnabled
        set(value) {
            kit.shadowEnabled = value
        }
}
