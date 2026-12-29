package org.polyfrost.oneconfig.api.ui.v1.keybind

import org.apache.logging.log4j.LogManager
import org.polyfrost.oneconfig.api.event.v1.eventHandler
import org.polyfrost.oneconfig.api.event.v1.events.FramebufferRenderEvent
import org.polyfrost.oneconfig.api.event.v1.events.KeyInputEvent
import org.polyfrost.oneconfig.api.event.v1.events.MouseInputEvent
import org.polyfrost.oneconfig.api.event.v1.events.ScreenOpenEvent
import org.polyfrost.oneconfig.api.event.v1.events.TickEvent
import org.polyfrost.oneconfig.api.event.v1.events.WindowFocusEvent
import org.polyfrost.oneconfig.api.ui.v1.ExperimentalOneConfigUiApi
import org.polyfrost.oneconfig.api.ui.v1.internal.keybindBridge
import org.polyfrost.oneconfig.api.ui.v1.internal.loadBridge
import java.util.Collections
import java.util.concurrent.CopyOnWriteArrayList
import java.util.function.BooleanSupplier
import kotlin.experimental.or

public object KeybindManager {
    private val LOGGER = LogManager.getLogger("OneConfig/Keybinds")
    private const val TICK_NANOS = 50_000_000L

    private val binds = CopyOnWriteArrayList<OneConfigKeybind>()
    private val activeBinds = HashSet<OneConfigKeybind>()
    private val heldNanos = HashMap<OneConfigKeybind, Long>()

    /**
     * Bridge into Minecraft's native Controls menu if present
     */
    private val bridge: MinecraftKeybindBridge? by lazy {
        loadBridge(MinecraftKeybindBridge::class.java, "OneConfig keybinds will not appear in the Controls menu")
    }

    /** Listeners notified when a keybind is rebound from Minecraft's Controls menu */
    private val rebindListeners = ArrayList<(OneConfigKeybind, OneConfigKeybind) -> Unit>()

    /** Listeners notified when a keybind is edited in-place from Minecraft's Controls menu (same instance) */
    private val menuEditListeners = ArrayList<(OneConfigKeybind) -> Unit>()

    private val inputCaptures = CopyOnWriteArrayList<BooleanSupplier>()

    private val downKeys = HashSet<Int>()
    private val downMouse = HashSet<Int>()
    // presses since the last check or release
    private val tappedKeys = HashSet<Int>()
    private val tappedMouse = HashSet<Int>()
    private val missedPresses = ArrayList<MissedPress>()
    private var inputChanged = false

    init {
        eventHandler { (key, _, state): KeyInputEvent ->
            // key == 0 marks a character event not a coded key press and it never reports a release
            // so tracking it in downKeys would leave 0 stuck and match any keybind bound to code 0
            if (key == 0) return@eventHandler
            if (state == KeyInputEvent.REPEAT) return@eventHandler
            if (state == KeyInputEvent.PRESSED) {
                downKeys += key
                tappedKeys += key
            } else {
                keepMissedPress()
                downKeys -= key
            }
            inputChanged = true
        }

        eventHandler { (btn, state): MouseInputEvent ->
            if (state == 1) {
                downMouse += btn
                tappedMouse += btn
            } else {
                keepMissedPress()
                downMouse -= btn
            }
            inputChanged = true
        }

        eventHandler { _: TickEvent.End ->
            checkBinds(TICK_NANOS)
        }

        eventHandler { _: FramebufferRenderEvent.End ->
            if (inputChanged) checkBinds(0L)
        }

        eventHandler { (screen): ScreenOpenEvent ->
            if (screen == null) {
                TextInputFocus.clear()
                clearState()
            }
        }

        eventHandler { _: WindowFocusEvent.Lost ->
            clearState()
        }
    }

    @OptIn(ExperimentalOneConfigUiApi::class)
    @JvmStatic
    public fun register(bind: OneConfigKeybind): OneConfigKeybind {
        if (bind !in binds) binds.add(bind)
        bind.registered = true
        if (bind.mirrorToVanilla) bridge?.register(bind)
        return bind
    }

    @JvmStatic
    public fun unregister(bind: OneConfigKeybind) {
        binds.remove(bind)
        bind.registered = false
        activeBinds.remove(bind)
        heldNanos.remove(bind)
        bridge?.unregister(bind)
    }

    @JvmStatic
    public fun isRegistered(bind: OneConfigKeybind): Boolean = bind in binds

    /**
     * Re-push an already-registered keybind to the Minecraft Controls menu
     *
     * Use after mutating a keybind's [OneConfigKeybind.name]/[OneConfigKeybind.category] so the vanilla
     * mapping picks up the new metadata
     */
    @OptIn(ExperimentalOneConfigUiApi::class)
    @JvmStatic
    public fun refreshMinecraftBinding(bind: OneConfigKeybind) {
        if (bind !in binds) return
        if (bind.mirrorToVanilla) bridge?.register(bind) else bridge?.unregister(bind)
    }

    /**
     * Swap a registered keybind for a new one while preserving its registration
     *
     * Setting the config property may either mutate [old] in place (so [old] and [new] are the same instance and
     * already registered) or hand back a fresh instance in which case the stale one is swapped out here
     *
     * Nothing happens if [old] was never registered
     */
    @OptIn(ExperimentalOneConfigUiApi::class)
    @JvmStatic
    public fun replace(old: OneConfigKeybind?, new: OneConfigKeybind): OneConfigKeybind {
        if (old != null && new !== old) {
            if (new.name == null) new.name = old.name
            if (new.category == null) new.category = old.category
            if (new.defaultKeybind == null) new.defaultKeybind = old.defaultKeybind
            if (!old.mirrorToVanilla) new.mirrorToVanilla = false
        }
        if (old === new) {
            bridge?.sync(new)
            return new
        }
        if (old == null || old !in binds) return new
        unregister(old)
        register(new)
        return new
    }

    @JvmStatic
    public fun addRebindListener(listener: (OneConfigKeybind, OneConfigKeybind) -> Unit) {
        rebindListeners.add(listener)
    }

    @JvmStatic
    public fun addMenuEditListener(listener: (OneConfigKeybind) -> Unit) {
        menuEditListeners.add(listener)
    }

    /**
     * Notify that [bind] was mutated in place by Minecraft's Controls menu (rebind/unbind/reset)
     *
     * Re-syncs the vanilla mapping and notifies [menuEditListeners]
     */
    @JvmStatic
    public fun notifyMenuEdit(bind: OneConfigKeybind) {
        for (listener in menuEditListeners) {
            try {
                listener(bind)
            } catch (t: Throwable) {
                LOGGER.error("Keybind menu-edit listener threw an exception", t)
            }
        }
    }

    @JvmStatic
    @JvmOverloads
    public fun rebindFromMinecraft(
        old: OneConfigKeybind,
        keyCodes: IntArray?,
        mouseBtns: IntArray? = null,
        mods: Byte = KeyModifiers.NONE,
    ): OneConfigKeybind {
        old.keyCodes = keyCodes
        old.mouseBtns = mouseBtns
        old.mods = mods
        old.unresolvedKeyInputs = null
        old.unresolvedMouseInputs = null
        bridge?.sync(old)
        notifyMenuEdit(old)
        for (listener in rebindListeners) {
            try {
                listener(old, old)
            } catch (t: Throwable) {
                LOGGER.error("Keybind rebind listener threw an exception", t)
            }
        }
        return old
    }

    @JvmStatic
    public fun findConflicts(bind: OneConfigKeybind): List<OneConfigKeybind> {
        if (!bind.isBound) return emptyList()
        return binds.filter { it.conflictsWith(bind) }
    }

    @ExperimentalOneConfigUiApi
    @JvmStatic
    public fun configKeybinds(): List<ConfigKeybind> = keybindBridge()?.configKeybinds() ?: emptyList()

    @ExperimentalOneConfigUiApi
    @JvmStatic
    public fun addInputCapture(capture: BooleanSupplier) {
        if (!inputCaptures.addIfAbsent(capture)) LOGGER.debug("Ignoring input capture {} that is already registered", capture.javaClass.name)
    }

    @ExperimentalOneConfigUiApi
    @JvmStatic
    public fun removeInputCapture(capture: BooleanSupplier): Boolean = inputCaptures.remove(capture)

    @ExperimentalOneConfigUiApi
    @JvmStatic
    public fun isInputCaptured(): Boolean = inputCaptures.any { capture ->
        try {
            capture.asBoolean
        } catch (t: Throwable) {
            LOGGER.error("Input capture {} failed", capture.javaClass.name, t)
            false
        }
    }

    /** True when a registered keybind containing [button] matches the current input state */
    @JvmStatic
    public fun hasTriggeredMouseBind(button: Int): Boolean = binds.any { isTriggeredByMouse(it, button) }

    /** True when [bind] contains [button] and matches the current input state */
    @JvmStatic
    public fun isTriggeredByMouse(bind: OneConfigKeybind, button: Int): Boolean =
        bind.mouseBtns?.contains(button) == true && bind.test(downKeys, downMouse, modsOf(downKeys))

    /** True when [bind] contains [key] and matches the current input state */
    @JvmStatic
    public fun isTriggeredByKey(bind: OneConfigKeybind, key: Int): Boolean =
        bind.keyCodes?.contains(key) == true && bind.test(downKeys, downMouse, modsOf(downKeys))

    /** Keys held down right now, including ones pressed before the current screen opened */
    @JvmStatic
    public val heldKeys: Set<Int> = Collections.unmodifiableSet(downKeys)

    @JvmStatic
    public fun builder(): KeybindHelper = KeybindHelper()

    private fun modsOf(keys: Set<Int>) = keys.fold(KeyModifiers.NONE) { acc, key -> acc or KeyModifiers.of(key) }

    private fun keepMissedPress() {
        if (tappedKeys.isEmpty() && tappedMouse.isEmpty()) return
        missedPresses += MissedPress(tappedKeys.toSet(), tappedMouse.toSet(), downKeys.toSet(), downMouse.toSet())
        tappedKeys.clear()
        tappedMouse.clear()
    }

    @OptIn(ExperimentalOneConfigUiApi::class)
    private fun checkBinds(elapsedNanos: Long) {
        inputChanged = false
        val keys = downKeys.toSet()
        val mouse = downMouse.toSet()
        val mods = modsOf(keys)
        val missed = missedPresses.toList()
        missedPresses.clear()
        tappedKeys.clear()
        tappedMouse.clear()
        val typing = TextInputFocus.isTyping
        val captured = isInputCaptured()
        for (bind in binds) {
            // action is @Transient, so deserializers that skip the constructor (e.g. Gson) leave it null
            @Suppress("SENSELESS_COMPARISON")
            if (bind.action == null) continue
            val triggered = !captured && (!typing || bind.firesWhileTyping) &&
                (missed.any { it.triggers(bind) } || bind.test(keys, mouse, mods))
            val wasActive = bind in activeBinds
            if (!triggered) heldNanos.remove(bind)
            try {
                if (triggered && !wasActive) {
                    val held = heldNanos.getOrDefault(bind, 0L) + elapsedNanos
                    if (held < bind.durationNanos) {
                        heldNanos[bind] = held
                        continue
                    }
                    heldNanos.remove(bind)
                    activeBinds.add(bind)
                    bind.action(true)
                } else if (!triggered && wasActive) {
                    activeBinds.remove(bind)
                    bind.action(false)
                }
            } catch (t: Throwable) {
                LOGGER.error("Keybind action threw an exception", t)
            }
        }
    }

    private fun clearState() {
        for (bind in activeBinds) {
            try { bind.action(false) } catch (_: Throwable) {}
        }
        activeBinds.clear()
        heldNanos.clear()
        downKeys.clear()
        downMouse.clear()
        tappedKeys.clear()
        tappedMouse.clear()
        missedPresses.clear()
    }

    /**
     * What was held when [pressedKeys] and [pressedMouse] were down, kept because something was released before the
     * next check, so quick taps still fire and with the modifiers they were pressed with.
     */
    private class MissedPress(
        private val pressedKeys: Set<Int>,
        private val pressedMouse: Set<Int>,
        private val keys: Set<Int>,
        private val mouse: Set<Int>,
    ) {
        private val mods = modsOf(keys)

        fun triggers(bind: OneConfigKeybind): Boolean {
            val pressed = bind.keyCodes?.any { it in pressedKeys } == true || bind.mouseBtns?.any { it in pressedMouse } == true
            return pressed && bind.test(keys, mouse, mods)
        }
    }
}
