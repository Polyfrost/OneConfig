package org.polyfrost.oneconfig.api.ui.v1.keybind

import dev.deftu.textile.Text
import net.kyori.adventure.text.Component
import org.polyfrost.oneconfig.api.platform.v1.CompatibilityPlatform
import org.polyfrost.oneconfig.api.platform.v1.Keys
import org.polyfrost.oneconfig.api.platform.v1.ModInfo
import org.polyfrost.oneconfig.api.platform.v1.Options
import java.lang.reflect.Proxy

class TestCompatibilityPlatform : CompatibilityPlatform {
    override fun displayChatMessage(text: Text) = Unit
    override fun getMods(): Set<ModInfo> = emptySet()
    override fun isDevelopment() = true
    override fun version() = "test"
    override fun loader() = "test"
    override fun options(): Options = throw UnsupportedOperationException("no game options in tests")
    override fun keys(): Keys = TestKeys
    override fun windowHandle() = 0L
    override fun fps() = 0
    override fun wrapPlatformText(text: Any) = text
    override fun fromAdventure(component: Component): Text = Text.literal(component.toString())
    override fun toAdventure(text: Text): Component = Component.text(text.string)
}

object TestKeys : Keys by modifierOnlyKeys()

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
