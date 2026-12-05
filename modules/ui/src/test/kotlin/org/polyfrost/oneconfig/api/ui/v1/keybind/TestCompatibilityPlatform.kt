package org.polyfrost.oneconfig.api.ui.v1.keybind

import net.kyori.adventure.text.Component
import org.polyfrost.oneconfig.api.platform.v1.CompatibilityPlatform
import org.polyfrost.oneconfig.api.platform.v1.Keys
import org.polyfrost.oneconfig.api.platform.v1.ModInfo
import org.polyfrost.oneconfig.api.platform.v1.Options

class TestCompatibilityPlatform : CompatibilityPlatform {
    override fun displayChatMessage(text: Component) = Unit
    override fun getMods(): Set<ModInfo> = emptySet()
    override fun isDevelopment() = true
    override fun version() = "test"
    override fun loader() = "test"
    override fun options(): Options = throw UnsupportedOperationException("no game options in tests")
    override fun keys(): Keys = throw UnsupportedOperationException("no game keys in tests")
    override fun windowHandle() = 0L
    override fun fps() = 0
    override fun resolveComponent(component: Component) = component.toString()
    override fun wrapPlatformComponent(component: Any) = component
}
