package org.polyfrost.oneconfig.api.ui.v1.keybind

import net.kyori.adventure.text.Component
import org.polyfrost.oneconfig.api.platform.v1.CompatibilityPlatform
import org.polyfrost.oneconfig.api.platform.v1.Keys
import org.polyfrost.oneconfig.api.platform.v1.ModInfo
import org.polyfrost.oneconfig.api.platform.v1.Options
import java.lang.reflect.Proxy

class TestCompatibilityPlatform : CompatibilityPlatform {
    override fun displayChatMessage(text: Component) = Unit
    override fun getMods(): Set<ModInfo> = emptySet()
    override fun isDevelopment() = true
    override fun version() = "test"
    override fun loader() = "test"
    override fun options(): Options = throw UnsupportedOperationException("no game options in tests")
    override fun keys(): Keys = TestKeys
    override fun windowHandle() = 0L
    override fun fps() = 0
    override fun resolveComponent(component: Component) = component.toString()
    override fun wrapPlatformComponent(component: Any) = component
}

object TestKeys : Keys by modifierOnlyKeys() {
    override fun keyName(key: Int) = when (key) {
        keyLeftControl -> "Left Control"
        keyRightControl -> "Right Control"
        else -> key.toChar().toString()
    }
}

// only the GLFW modifier codes KeyModifiers reads, so new Keys members don't need stubbing here
private fun modifierOnlyKeys() = Proxy.newProxyInstance(Keys::class.java.classLoader, arrayOf(Keys::class.java)) { _, method, _ ->
    when (method.name) {
        "getKeyLeftShift" -> 340
        "getKeyLeftControl" -> 341
        "getKeyLeftAlt" -> 342
        "getKeyLeftSuper" -> 343
        "getKeyRightShift" -> 344
        "getKeyRightControl" -> 345
        "getKeyRightAlt" -> 346
        "getKeyRightSuper" -> 347
        else -> throw UnsupportedOperationException("${method.name} is not available in tests")
    }
} as Keys
