package org.polyfrost.oneconfig.internal.ui.fonts

import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.node.CompositionLocalConsumerModifierNode
import androidx.compose.ui.node.GlobalPositionAwareModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.currentValueOf
import org.polyfrost.compose.state.LocalTickActivity
import org.polyfrost.oneconfig.api.platform.v1.Platform
import org.polyfrost.oneconfig.api.platform.v1.ScreenPlatform
import java.nio.file.Path
import java.util.Locale
import java.util.ServiceConfigurationError

internal fun Modifier.fontFileDrop(onFiles: (List<Path>) -> Unit): Modifier = this then FontDropElement(onFiles)

private val FONT_EXTENSIONS = setOf("ttf", "otf", "ttc")

internal fun isFontFile(path: Path): Boolean {
    val name = path.fileName?.toString() ?: return false
    val dot = name.lastIndexOf('.')
    return dot >= 0 && name.substring(dot + 1).lowercase(Locale.ROOT) in FONT_EXTENSIONS
}

internal class FontDropTargets {
    inner class Target internal constructor(
        private val visible: () -> Boolean,
        internal val onFiles: (List<Path>) -> Unit,
    ) {
        var bounds: Rect? = null

        internal fun accepts(x: Float, y: Float): Boolean = bounds?.contains(Offset(x, y)) == true && visible()
    }

    private val targets = ArrayList<Target>()

    fun register(visible: () -> Boolean, onFiles: (List<Path>) -> Unit): Target = Target(visible, onFiles).also { targets += it }

    fun unregister(target: Target) {
        targets.remove(target)
    }

    fun dispatch(paths: List<Path>, x: Float, y: Float): Boolean {
        val target = targets.lastOrNull { it.accepts(x, y) } ?: return false
        val fonts = paths.filter(::isFontFile)
        if (fonts.isEmpty()) return false
        target.onFiles(fonts)
        return true
    }
}

private object FontDrops {
    val targets = FontDropTargets()

    private var listening = false

    fun register(visible: () -> Boolean, onFiles: (List<Path>) -> Unit): FontDropTargets.Target {
        if (!listening) listen()
        return targets.register(visible, onFiles)
    }

    private fun listen() {
        val screen: ScreenPlatform = try {
            Platform.screen()
        } catch (_: NoSuchElementException) {
            return
        } catch (_: ServiceConfigurationError) {
            return
        }
        screen.addFileDropListener { paths, x, y -> screen.runOnUiThread { targets.dispatch(paths, x, y) } }
        listening = true
    }
}

private data class FontDropElement(val onFiles: (List<Path>) -> Unit) : ModifierNodeElement<FontDropNode>() {
    override fun create(): FontDropNode = FontDropNode(onFiles)

    override fun update(node: FontDropNode) {
        node.onFiles = onFiles
    }
}

private class FontDropNode(var onFiles: (List<Path>) -> Unit) :
    Modifier.Node(),
    GlobalPositionAwareModifierNode,
    CompositionLocalConsumerModifierNode {
    private var target: FontDropTargets.Target? = null

    override fun onAttach() {
        val activity = currentValueOf(LocalTickActivity)
        target = FontDrops.register({ activity?.active ?: true }) { onFiles(it) }
    }

    override fun onDetach() {
        target?.let(FontDrops.targets::unregister)
        target = null
    }

    override fun onGloballyPositioned(coordinates: LayoutCoordinates) {
        target?.bounds = if (coordinates.isAttached) coordinates.boundsInWindow() else null
    }
}
