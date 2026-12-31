@file:OptIn(ExperimentalOneConfigUiApi::class)
// keeps the deprecated UI kit working on top of design-ui
@file:Suppress("DEPRECATION")

package org.polyfrost.oneconfig.api.ui.v1.a11y

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import org.jetbrains.annotations.ApiStatus
import org.polyfrost.oneconfig.api.ui.v1.ExperimentalOneConfigUiApi
import org.polyfrost.oneconfig.api.ui.v1.internal.compat.toKit
import org.polyfrost.design.ui.a11y.A11y as KitA11y
import org.polyfrost.design.ui.a11y.Announce as KitAnnounce
import org.polyfrost.design.ui.a11y.a11y as kitA11y
import org.polyfrost.design.ui.a11y.a11yField as kitA11yField
import org.polyfrost.design.ui.a11y.focusRing as kitFocusRing
import org.polyfrost.design.ui.a11y.isKeyboardMode as kitIsKeyboardMode
import org.polyfrost.design.ui.a11y.notFocusable as kitNotFocusable

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.a11y.A11yRole. This will be removed in a later release.", ReplaceWith("A11yRole", "org.polyfrost.design.ui.a11y.A11yRole"))
@ExperimentalOneConfigUiApi
public enum class A11yRole {
    Button,
    Tab,
    Checkbox,
    Switch,
    Option,
    Link,
    TextField,
    Slider,
    RadioButton,
    MenuItem,
    Dialog,
    Heading,
    Image,
    ProgressBar;

    public val spoken: String
        get() = toKit().spoken
}

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.a11y.A11y. This will be removed in a later release.", ReplaceWith("A11y", "org.polyfrost.design.ui.a11y.A11y"))
@ExperimentalOneConfigUiApi
public object A11y {
    @JvmStatic
    public val keyboardMode: Boolean
         get() = KitA11y.keyboardMode

    @ApiStatus.Internal
    @JvmStatic
    public fun reportInput(
        keyboard: Boolean,
    ) {
        KitA11y.reportInput(keyboard = keyboard)
    }

    @JvmStatic
    public fun narratorActive(): Boolean = KitA11y.narratorActive()

    @JvmStatic
    public fun say(
        text: String,
    ) {
        KitA11y.say(text = text)
    }

    @JvmStatic
    public fun say(
        text: String,
        interrupt: Boolean,
    ) {
        KitA11y.say(text = text, interrupt = interrupt)
    }

    @JvmStatic
    public fun announce(
        text: String,
    ) {
        KitA11y.announce(text = text)
    }

    @JvmStatic
    public fun describe(
        label: String,
        role: A11yRole,
    ): String = KitA11y.describe(label = label, role = role.toKit())

    @JvmStatic
    public fun describe(
        label: String,
        role: A11yRole,
        selected: Boolean?,
        checked: Boolean?,
    ): String = KitA11y.describe(label = label, role = role.toKit(), selected = selected, checked = checked)

    @JvmStatic
    public fun focused(
        label: String?,
        role: A11yRole,
        selected: Boolean?,
        checked: Boolean?,
    ) {
        KitA11y.focused(label = label, role = role.toKit(), selected = selected, checked = checked)
    }
}

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.a11y.isKeyboardMode. This will be removed in a later release.", ReplaceWith("isKeyboardMode()", "org.polyfrost.design.ui.a11y.isKeyboardMode"))
@ExperimentalOneConfigUiApi
@Composable
public fun isKeyboardMode(): Boolean = kitIsKeyboardMode()

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.a11y.Announce. This will be removed in a later release.", ReplaceWith("Announce(text = text)", "org.polyfrost.design.ui.a11y.Announce"))
@ExperimentalOneConfigUiApi
@Composable
public fun Announce(
    text: String?,
) {
    KitAnnounce(text = text)
}

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.a11y.focusRing. This will be removed in a later release.", ReplaceWith("this.focusRing()", "org.polyfrost.design.ui.a11y.focusRing"))
@ExperimentalOneConfigUiApi
public fun Modifier.focusRing(): Modifier = this.kitFocusRing()

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.a11y.focusRing. This will be removed in a later release.", ReplaceWith("this.focusRing(shape = shape)", "org.polyfrost.design.ui.a11y.focusRing"))
@ExperimentalOneConfigUiApi
public fun Modifier.focusRing(
    shape: Shape?,
): Modifier = this.kitFocusRing(shape = shape)

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.a11y.focusRing. This will be removed in a later release.", ReplaceWith("this.focusRing(shape = shape, visible = visible)", "org.polyfrost.design.ui.a11y.focusRing"))
@ExperimentalOneConfigUiApi
public fun Modifier.focusRing(
    shape: Shape?,
    visible: Boolean,
): Modifier = this.kitFocusRing(shape = shape, visible = visible)

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.a11y.a11y. This will be removed in a later release.", ReplaceWith("this.a11y(label = label, role = role)", "org.polyfrost.design.ui.a11y.a11y"))
@ExperimentalOneConfigUiApi
public fun Modifier.a11y(
    label: String?,
    role: A11yRole,
): Modifier = this.kitA11y(label = label, role = role.toKit())

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.a11y.a11y. This will be removed in a later release.", ReplaceWith("this.a11y(label = label, role = role, selected = selected, checked = checked, shape = shape, ring = ring)", "org.polyfrost.design.ui.a11y.a11y"))
@ExperimentalOneConfigUiApi
public fun Modifier.a11y(
    label: String?,
    role: A11yRole,
    selected: Boolean?,
    checked: Boolean?,
    shape: Shape?,
    ring: Boolean,
): Modifier = this.kitA11y(label = label, role = role.toKit(), selected = selected, checked = checked, shape = shape, ring = ring)

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.a11y.a11yField. This will be removed in a later release.", ReplaceWith("this.a11yField(label = label)", "org.polyfrost.design.ui.a11y.a11yField"))
@ExperimentalOneConfigUiApi
public fun Modifier.a11yField(
    label: String?,
): Modifier = this.kitA11yField(label = label)

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.a11y.notFocusable. This will be removed in a later release.", ReplaceWith("this.notFocusable()", "org.polyfrost.design.ui.a11y.notFocusable"))
@ExperimentalOneConfigUiApi
public fun Modifier.notFocusable(): Modifier = this.kitNotFocusable()
