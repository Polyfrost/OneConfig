package org.polyfrost.oneconfig.internal.ui.components.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.neverEqualPolicy
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import net.kyori.adventure.text.Component
import net.kyori.adventure.text.ComponentLike
import org.polyfrost.compose.render.PolyColor
import org.polyfrost.design.ui.a11y.Motion
import org.polyfrost.design.ui.components.Checkbox
import org.polyfrost.design.ui.components.ControlDefaults
import org.polyfrost.design.ui.components.ControlSize
import org.polyfrost.design.ui.components.MenuAction
import org.polyfrost.design.ui.components.MenuCustomItem
import org.polyfrost.design.ui.components.MenuEntry
import org.polyfrost.design.ui.components.MenuSeparator
import org.polyfrost.design.ui.components.MoreButton
import org.polyfrost.design.ui.components.Switch
import org.polyfrost.design.ui.components.Text
import org.polyfrost.design.ui.components.contextMenu
import org.polyfrost.design.ui.internal.components.blockInteraction
import org.polyfrost.design.ui.internal.components.componentText
import org.polyfrost.design.ui.internal.components.legacyText
import org.polyfrost.design.ui.internal.themes.Accent
import org.polyfrost.design.ui.internal.themes.LocalTheme
import org.polyfrost.design.ui.internal.themes.updateAccent
import org.polyfrost.design.ui.theme.PolyTheme
import org.polyfrost.oneconfig.api.config.v1.Config
import org.polyfrost.oneconfig.api.config.v1.MetaKeys
import org.polyfrost.oneconfig.api.config.v1.Property
import org.polyfrost.oneconfig.api.config.v1.Tree
import org.polyfrost.oneconfig.api.config.v1.TreeList
import org.polyfrost.oneconfig.api.config.v1.Visualizer
import org.polyfrost.oneconfig.api.config.v1.get
import org.polyfrost.oneconfig.api.platform.v1.Platform
import org.polyfrost.oneconfig.api.ui.v1.menu.OptionMenuContributors
import org.polyfrost.oneconfig.internal.ui.api.settings.BooleanOptionData
import org.polyfrost.oneconfig.internal.ui.api.shown
import org.polyfrost.oneconfig.internal.ui.components.asRenderText
import org.polyfrost.oneconfig.internal.ui.components.translated
import java.util.Collections
import java.util.IdentityHashMap
import java.util.concurrent.ConcurrentHashMap
import java.util.function.Consumer
import java.util.function.Predicate

val LocalOptionWidth = compositionLocalOf { 300.dp }

val LocalOptionWidthOrNull = compositionLocalOf<Dp?> { null }
internal val OptionControlHeight = ControlDefaults.metrics(ControlSize.Regular).height

internal val LocalOptionEnabled = compositionLocalOf { true }

private val LegacyCodePattern = Regex("§[0-9a-fk-orA-FK-OR]")

internal fun Any.asPlainLabel(): String = asRenderText().replace(LegacyCodePattern, "")

internal fun Any.hasStyledText(): Boolean = when (val wrapped = Platform.compatibility().wrapPlatformComponent(this)) {
    is String -> wrapped.indexOf('§') >= 0
    is Component -> wrapped.hasStyle()
    is ComponentLike -> wrapped.asComponent().hasStyle()
    else -> false
}

private fun Component.hasStyle(): Boolean = !style().isEmpty || children().any { it.hasStyle() }

internal fun Any.asStyledLabel(): AnnotatedString = when (val wrapped = Platform.compatibility().wrapPlatformComponent(this)) {
    is String -> legacyText(wrapped)
    is Component -> componentText(wrapped)
    is ComponentLike -> componentText(wrapped.asComponent())
    else -> legacyText(wrapped.toString())
}

internal fun List<Any>.styledLabelsOrNull(): List<AnnotatedString>? =
    if (any { it.hasStyledText() }) map { it.asStyledLabel() } else null

internal fun languageStamp(): String = Platform.i18n().translateString("language.code")

internal val enabledAwareVisualizers: MutableSet<Visualizer> = ConcurrentHashMap.newKeySet()

/**
 * Per-property reset counters
 *
 * Bumping a counter recomposes the visualizer subtree with a fresh [key] so controls re-read the reset
 * value instead of their cached state
 */
private val resetEpochs = mutableStateMapOf<Int, Int>()

/** True if [prop] has a captured default value that can be restored */
fun optionHasDefault(prop: Property<*>, seen: MutableSet<Property<*>> = identitySet()): Boolean =
    seen.add(prop) && ((TreeList.of(prop)?.canReset ?: (prop.getMetadata<Any?>("default") != null || (prop.getMetadata<Boolean>("defaultNull") == true && !prop.isValueless()))) ||
        prop.getMetadata<Collection<Property<*>>>("resetWith")?.any { optionHasDefault(it, seen) } == true)

private fun Property<*>.isValueless(): Boolean = type == Void.TYPE || type == Void::class.java

internal fun identitySet(): MutableSet<Property<*>> = Collections.newSetFromMap(IdentityHashMap())

fun bumpResetEpoch(prop: Property<*>) {
    resetEpochs[System.identityHashCode(prop)] = (resetEpochs[System.identityHashCode(prop)] ?: 0) + 1
}

/**
 * Restore [prop] to the default value captured at config initialization and refresh its UI.
 * Properties listed in its `resetWith` metadata are reset too, for custom visualizers that draw
 * several hidden properties in one row
 */
// metadata is stored untyped, and the caller names the type it stored
@Suppress("UNCHECKED_CAST")
fun resetOption(prop: Property<*>, seen: MutableSet<Property<*>> = identitySet()) {
    if (!seen.add(prop)) return
    val treeList = TreeList.of(prop)
    if (treeList != null) {
        val reset = treeList.reset()
        prop.getMetadata<Collection<Property<*>>>("resetWith")?.forEach { resetOption(it, seen) }
        if (reset) bumpResetEpoch(prop)
        return
    }
    val def = prop.getMetadata<Any?>("default")
    val nullDefault = def == null && prop.getMetadata<Boolean>("defaultNull") == true
    if (def != null) {
        (prop as Property<Any?>).setAsReferential(Config.copyDefault(prop.type, def))
        if (prop.type == PolyColor::class.java) updateAccent()
    } else if (nullDefault) {
        (prop as Property<Any?>).setAsReferential(null)
    }
    val linked = prop.getMetadata<Collection<Property<*>>>("resetWith")
    linked?.forEach { resetOption(it, seen) }
    if (def != null || nullDefault || linked != null) bumpResetEpoch(prop)
}

internal fun treeHasDefault(tree: Tree, seen: MutableSet<Property<*>> = identitySet()): Boolean = tree.map.values.any { node ->
    when (node) {
        is Property<*> -> optionHasDefault(node, seen)
        is Tree -> treeHasDefault(node, seen)
        else -> false
    }
}

internal fun resetTree(tree: Tree, seen: MutableSet<Property<*>> = identitySet()) {
    for (node in tree.map.values) {
        when (node) {
            is Property<*> -> if (!node.isKeybind()) resetOption(node, seen) else if (optionHasDefault(node, seen)) resetKeybindOption(node)
            is Tree -> resetTree(node, seen)
        }
    }
}

@Composable
fun Option(prop: Property<*>) {
    val vis = remember(System.identityHashCode(prop)) {
        when (val raw = prop[MetaKeys.VISUALIZER]) {
            is Visualizer -> raw
            is Class<*> -> (raw.getDeclaredConstructor().newInstance() as? Visualizer)
            else -> null
        }
    }
    // read outside the branch so the plain-text fallback also redraws after a reset
    val epoch = resetEpochs[System.identityHashCode(prop)] ?: 0
    if (vis != null) {
        val aware = remember(vis) { vis in enabledAwareVisualizers || Visualizer[vis.javaClass]?.let { it in enabledAwareVisualizers } == true }
        key(System.identityHashCode(prop), epoch) {
            if (aware) {
                vis.visualize(prop)
            } else {
                val enabled = LocalOptionEnabled.current
                val disabledAlpha = PolyTheme.current.disabledAlpha
                Box(
                    (if (enabled) Modifier else Modifier.graphicsLayer { alpha = disabledAlpha })
                        .blockInteraction(!enabled, keyboard = true),
                    propagateMinConstraints = true,
                ) {
                    vis.visualize(prop)
                }
            }
        }
        return
    }
    val value = prop.shown()
    Text(
        when {
            prop.getMetadata<Any?>("secure") == true -> AnnotatedString("••••••")
            value is Boolean -> AnnotatedString(if (value) translated("oneconfig.control.on", "On") else translated("oneconfig.control.off", "Off"))
            value == null -> AnnotatedString("—")
            else -> value.asStyledLabel()
        },
        color = LocalTheme.current.textColorSecondary,
        style = LocalTheme.current.typography.body,
    )
}

@Composable
fun BooleanOption(data: BooleanOptionData) {
    BooleanOption(data, true)
}

@Composable
fun BooleanOption(data: BooleanOptionData, enabled: Boolean) {
    var checked by remember(data.prop) { mutableStateOf(data.boolProp.shown() == true) }
    // the same option can be flipped from elsewhere on screen, a mod's card for its master switch for one
    DisposableEffect(data.prop) {
        val listener = Predicate<Boolean> { value -> checked = value == true; false }
        // whatever locks an option can also change what it shows in place of the value
        val displayListener = Consumer<Property.Display> { checked = data.boolProp.shown() == true }
        data.boolProp.addCallback(listener)
        data.boolProp.addDisplayListener(displayListener)
        onDispose {
            data.boolProp.removeCallback(listener)
            data.boolProp.removeDisplayListener(displayListener)
        }
    }
    when (data.style) {
        BooleanOptionData.Style.Switch -> Switch(checked, { checked = it; data.boolProp.set(it) }, enabled = enabled, stateLabel = false)
        BooleanOptionData.Style.Checkbox -> Checkbox(checked, { checked = it; data.boolProp.set(it) }, enabled = enabled, stateLabel = false)
    }
}

fun optionMenuEntries(
    prop: Property<*>,
    onReset: (() -> Unit)? = null,
    resetEnabled: Boolean? = null,
    onUnbind: (() -> Unit)? = null,
): List<MenuEntry> {
    val isKeybind = prop.isKeybind()
    val reset = onReset ?: { if (isKeybind) resetKeybindOption(prop) else resetOption(prop) }
    val builtIn = OptionMenuContributors.builtInEntries(prop, onReset = reset)
    val canReset = resetEnabled ?: optionHasDefault(prop)
    val entries = ArrayList<MenuEntry>(builtIn.size + 4)
    builtIn.forEachIndexed { index, entry ->
        entries += if (index == 0 && entry is MenuAction) entry.resetEntry(canReset, if (onReset == null) optionDefaultLabel(prop) else null) else entry
    }
    if (isKeybind || onUnbind != null) {
        entries += MenuAction(
            translated("oneconfig.menu.option.unbind", "Unbind"),
            onUnbind ?: { unbindKeybindOption(prop) },
            icon = "close",
            enabled = prop.display != Property.Display.DISABLED,
        )
    }
    val contributed = OptionMenuContributors.entriesFor(prop)
    if (contributed.isNotEmpty()) {
        entries += MenuSeparator
        entries += contributed
    }
    return entries
}

private fun MenuAction.resetEntry(canReset: Boolean, defaultLabel: String?): MenuAction = MenuAction(
    label,
    onClick,
    icon = icon,
    painter = painter,
    detail = detail ?: defaultLabel,
    style = style,
    enabled = enabled && canReset,
    disabledReason = disabledReason,
    checked = checked,
    shortcutHint = shortcutHint,
    badge = badge,
    size = size,
    leading = leading,
    children = children,
)

@Stable
class OptionMenuState internal constructor(private val prop: Property<*>) {
    private var openCount by mutableIntStateOf(0)

    internal var onReset: (() -> Unit)? = null
    internal var resetEnabled: Boolean? = null
    internal var openPage: ((Property<*>) -> Unit)? = null
    internal var extraEntries: (() -> List<MenuEntry>)? = null

    private val tracker = MenuCustomItem { TrackOpen() }

    internal var buttonEntries: List<MenuEntry> by mutableStateOf(deferredEntries(), neverEqualPolicy())
        private set

    val isOpen: Boolean get() = openCount > 0

    fun entries(): List<MenuEntry> {
        val extras = extraEntries?.invoke().orEmpty()
        return jumpEntries() + optionMenuEntries(prop, onReset, resetEnabled) + (if (extras.isEmpty()) emptyList() else listOf(MenuSeparator) + extras) + tracker
    }

    private fun jumpEntries(): List<MenuEntry> {
        val open = openPage ?: return emptyList()
        return listOf(MenuAction(translated("oneconfig.search.jump_to_option", "Jump to option"), { open(prop) }, icon = "external-link"), MenuSeparator)
    }

    private fun deferredEntries(): List<MenuEntry> = DeferredMenuEntries(::entries)

    @Composable
    private fun TrackOpen() {
        DisposableEffect(Unit) {
            openCount++
            onDispose {
                openCount--
                buttonEntries = deferredEntries()
            }
        }
    }
}

private class DeferredMenuEntries(compute: () -> List<MenuEntry>) : AbstractList<MenuEntry>() {
    private val entries by lazy(LazyThreadSafetyMode.NONE, compute)

    override val size: Int get() = entries.size

    override fun get(index: Int): MenuEntry = entries[index]

    override fun equals(other: Any?): Boolean = other === this

    override fun hashCode(): Int = System.identityHashCode(this)
}

/** Opens the full page of an option shown away from it, such as in search results, from its context menu */
val LocalOpenOptionPage = staticCompositionLocalOf<((Property<*>) -> Unit)?> { null }

@Composable
fun rememberOptionMenu(prop: Property<*>, onReset: (() -> Unit)? = null, resetEnabled: Boolean? = null): OptionMenuState {
    val state = remember(System.identityHashCode(prop)) { OptionMenuState(prop) }
    state.onReset = onReset
    state.resetEnabled = resetEnabled
    state.openPage = LocalOpenOptionPage.current
    return state
}

fun Modifier.optionContextMenu(menu: OptionMenuState, enabled: Boolean = true): Modifier =
    contextMenu(enabled) { menu.entries() }

@Composable
fun OptionMoreButton(
    menu: OptionMenuState,
    hovered: Boolean,
    modifier: Modifier = Modifier,
    changed: Boolean = false,
    enabled: Boolean = true,
) {
    val emphasis by Motion.animateFloatAsState(if (hovered && enabled || menu.isOpen) 1f else MORE_REST_ALPHA)
    val description = if (changed) {
        translated("oneconfig.option.more_actions.changed", "More actions. Changed from default. Right-click option as shortcut.")
    } else {
        translated("oneconfig.option.more_actions", "More actions. Right-click option as shortcut.")
    }
    Box(modifier) {
        MoreButton(
            menu.buttonEntries,
            Modifier.graphicsLayer { alpha = emphasis }.blockInteraction(!enabled, keyboard = true),
            contentDescription = description,
        )
        if (changed) {
            Box(
                Modifier.align(Alignment.TopEnd)
                    .offset(x = (-3).dp, y = 3.dp)
                    .size(CHANGED_DOT_SIZE)
                    .background(Accent, LocalTheme.current.circleShape),
            )
        }
    }
}

private const val MORE_REST_ALPHA = 0.6f
private val CHANGED_DOT_SIZE = 6.dp

@Composable
fun rememberChangedFromDefault(prop: Property<*>): Boolean {
    val epoch = resetEpochs[System.identityHashCode(prop)] ?: 0
    return key(System.identityHashCode(prop)) {
        var revision by remember { mutableIntStateOf(0) }
        DisposableEffect(Unit) {
            val property = Property.recast<Any?>(prop)
            val listener = Predicate<Any?> { revision++; false }
            property.addCallback(listener)
            onDispose { property.removeCallback(listener) }
        }
        remember(revision, epoch) { optionDiffersFromDefault(prop) }
    }
}
