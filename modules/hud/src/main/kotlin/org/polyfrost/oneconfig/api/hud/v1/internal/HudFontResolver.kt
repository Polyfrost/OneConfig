package org.polyfrost.oneconfig.api.hud.v1.internal

public fun interface HudFontResolver {
    public fun resolve(family: String, weight: Int, italic: Boolean): String?

    public fun onChange(listener: () -> Unit) {}
}
