package org.polyfrost.oneconfig.internal.ui.components.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import org.polyfrost.oneconfig.api.config.v1.Property
import org.polyfrost.oneconfig.internal.ui.api.shown
import java.util.function.Consumer
import java.util.function.Predicate

/**
 * Tells an option row what to show when [prop] is changed by anything but the row itself
 *
 * The row has to write through [set], as its own value may be stored rounded and must not come back mid drag
 */
internal class PropertyWatch<T>(private val prop: Property<T>, private val onChange: (T?) -> Unit) {
    private var writing = false
    private var ownChanges = 0

    private val callback = Predicate<T> {
        // another callback may have stored something else since, so the value given here can be outdated
        if (writing) ownChanges++ else onChange(prop.shown())
        false
    }

    // whatever locks an option can also change what it shows in place of the value
    private val displayListener = Consumer<Property.Display> { onChange(prop.shown()) }

    fun start() {
        prop.addCallback(callback)
        prop.addDisplayListener(displayListener)
    }

    fun stop() {
        prop.removeCallback(callback)
        prop.removeDisplayListener(displayListener)
    }

    fun set(value: T?) = writing { prop.set(value) }

    /**
     * [write] returns whether the change was cancelled
     *
     * The row goes to the stored value if it was, or if another callback replaced what was written
     */
    fun writing(write: () -> Boolean) {
        writing = true
        ownChanges = 0
        val cancelled = try {
            write()
        } finally {
            writing = false
        }
        if (cancelled || ownChanges > 1) onChange(prop.shown())
    }
}

@Composable
internal fun <T> rememberPropertyWatch(prop: Property<T>, onChange: (T?) -> Unit): PropertyWatch<T> {
    val latest by rememberUpdatedState(onChange)
    val watch = remember(System.identityHashCode(prop)) { PropertyWatch(prop) { latest(it) } }
    DisposableEffect(watch) {
        watch.start()
        onDispose { watch.stop() }
    }
    return watch
}

/**
 * The value behind a field, where a change from elsewhere waits until the field loses focus
 *
 * It would replace what is being typed, and a number field writes its draft again on blur if the value moved
 */
internal class FieldValue<T : Any>(initial: T) {
    var value by mutableStateOf(initial)
        private set
    private var focused = false
    private var waiting: T? = null

    fun edit(next: T, stored: Boolean = true) {
        value = next
        if (stored) waiting = null
    }

    fun changedElsewhere(next: T) {
        if (focused) waiting = next else value = next
    }

    fun focus(hasFocus: Boolean) {
        focused = hasFocus
        if (hasFocus) return
        waiting?.let { value = it }
        waiting = null
    }
}
