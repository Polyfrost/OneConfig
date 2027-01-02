package org.polyfrost.oneconfig.api.event.v1

import net.kyori.adventure.text.Component
import org.polyfrost.oneconfig.api.platform.v1.CompatibilityPlatform
import org.polyfrost.oneconfig.api.platform.v1.Keys
import org.polyfrost.oneconfig.api.platform.v1.ModInfo
import org.polyfrost.oneconfig.api.platform.v1.Options
import java.util.Collections

// Minimal ServiceLoader-provided platform so EventManager can initialize in unit tests.
class TestCompatibilityPlatform : CompatibilityPlatform {
    override fun displayChatMessage(text: Component) {
    }

    override val mods: Set<ModInfo>
        get() = Collections.emptySet()

    override val isDevelopment: Boolean
        get() = false

    override fun version(): String = "test"

    override fun loader(): String = "test"

    override fun options(): Options {
        throw UnsupportedOperationException("not available in tests")
    }

    override fun keys(): Keys {
        throw UnsupportedOperationException("not available in tests")
    }

    override fun windowHandle(): Long = 0L

    override fun fps(): Int = 0

    override fun resolveComponent(component: Component): String = component.toString()

    override fun wrapPlatformComponent(component: Any): Any = component
}
