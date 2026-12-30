package org.polyfrost.oneconfig.utils.v1

import net.kyori.adventure.text.Component
import org.polyfrost.oneconfig.api.platform.v1.CompatibilityPlatform
import org.polyfrost.oneconfig.api.platform.v1.Keys
import org.polyfrost.oneconfig.api.platform.v1.ModInfo
import org.polyfrost.oneconfig.api.platform.v1.Options

// Minimal ServiceLoader-provided platform; tests fill mods before the first ModInfo.loadedMods access.
class TestCompatibilityPlatform : CompatibilityPlatform {
    override fun displayChatMessage(text: Component) = Unit
    override val mods: Set<ModInfo> get() = MODS
    override val isDevelopment = false
    override fun version() = "test"
    override fun loader() = "test"
    override fun options(): Options = throw UnsupportedOperationException("not available in tests")
    override fun keys(): Keys = throw UnsupportedOperationException("not available in tests")
    override fun windowHandle() = 0L
    override fun fps() = 0
    override fun resolveComponent(component: Component) = component.toString()
    override fun wrapPlatformComponent(component: Any) = component

    companion object {
        val MODS = HashSet<ModInfo>()
    }
}
