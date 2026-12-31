/*
 * This file is part of OneConfig.
 * OneConfig - Next Generation Config Library for Minecraft: Java Edition
 * Copyright (C) 2021~2026 Polyfrost.
 *   <https://polyfrost.org> <https://github.com/Polyfrost/>
 *
 * DO NOT ALTER OR REMOVE COPYRIGHT NOTICES OR THIS FILE HEADER.
 *
 *   OneConfig is licensed under the terms of version 3 of the GNU Lesser
 * General Public License as published by the Free Software Foundation, AND
 * under the Additional Terms Applicable to OneConfig, as published by Polyfrost,
 * either version 1.0 of the Additional Terms, or (at your option) any later
 * version.
 *
 *   This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the GNU
 * Lesser General Public License for more details.
 *
 *   You should have received a copy of the GNU Lesser General Public
 * License.  If not, see <https://www.gnu.org/licenses/>. You should
 * have also received a copy of the Additional Terms Applicable
 * to OneConfig, as published by Polyfrost. If not, see
 * <https://polyfrost.org/legal/oneconfig/additional-terms>
 */

package org.polyfrost.oneconfig.api.config.v1

import org.jetbrains.annotations.ApiStatus
import org.polyfrost.oneconfig.api.config.v1.serialize.ObjectSerializer
import org.polyfrost.oneconfig.api.config.v1.serialize.adapter.Adapter
import org.polyfrost.oneconfig.utils.v1.MHUtils.setAccessible
import org.polyfrost.oneconfig.utils.v1.OverwriteMergeable
import org.polyfrost.oneconfig.utils.v1.WrappingUtils
import java.io.Serializable
import java.lang.ref.WeakReference
import java.util.Arrays
import java.util.Objects
import java.util.concurrent.atomic.AtomicInteger
import java.util.function.Consumer
import java.util.function.Predicate
import java.util.function.Supplier
import kotlin.OverloadResolutionByLambdaReturnType
import kotlin.experimental.ExperimentalTypeInference
import kotlin.reflect.KMutableProperty0
import java.lang.reflect.Array as ReflectArray

/**
 * Class which represents a property in a tree
 *
 * to actually create a property see the [Properties] class
 */
// public members are used by mods outside OneConfig
// hashCode is final in Node, and nothing relies on a fixed serial form
@Suppress("unused", "EqualsWithHashCodeExist", "SerialVersionUIDInSerializableClass")
public abstract class Property<T> protected constructor(
    id: String?,
    title: Any?,
    description: Any?,
    type: Class<T>,
) : Node(id, title, description), Serializable {
    /**
     * This is the type of the property and is used for casting
     * Note that this is not `Class<T>` because it holds the unwrapped type of the stored value
     */
    @Transient @JvmField public val type: Class<*> = WrappingUtils.getUnwrapped(type)
    @Transient @JvmField protected var callbacks: MutableList<Predicate<T>>? = null
    @Transient private var displayCallback: Consumer<Display>? = null
    @Transient private var displayListeners: MutableList<Consumer<Display>>? = null
    /**
     * Return the current display state of this property which is controlled by [conditions]
     *
     * @see addDisplayCondition
     */
    @Transient public var display: Display = Display.SHOWN
        private set
    @Transient private var conditions: MutableList<Supplier<Display>>? = null
    @Transient private var conditionFailed = false
    @Transient private var dependents: MutableList<WeakReference<Property<*>>>? = null
    // the stored value and a snapshot of the one used instead, set together as saves may run on another thread
    @Transient @Volatile private var unapplied: Pair<Any, Any?>? = null

    /**
     * Whether this only holds a value that was read from a file, for which no option has been declared. Nothing is
     * known about such a value, so it may be a secret
     */
    @ApiStatus.Internal
    @Transient public var isStoredOnly: Boolean = false

    /**
     * This is used by the frontend to know if this property is able to be displayed which is controlled by [conditions]
     *
     * @see addDisplayCondition
     */
    public fun canDisplay(): Boolean = display == Display.SHOWN

    public open fun onDisplayChange(callback: Consumer<Display>?) {
        this.displayCallback = callback
        if (callback != null && display != Display.SHOWN) callback.accept(display)
    }

    /**
     * Add a listener which is called whenever the display state of this property changes
     *
     * Unlike [onDisplayChange] any amount of listeners can be registered at once
     *
     * Remember to [remove][removeDisplayListener] the listener when it is no longer needed
     */
    public fun addDisplayListener(listener: Consumer<Display>) {
        val listeners = displayListeners ?: ArrayList<Consumer<Display>>(2).also { displayListeners = it }
        listeners.add(listener)
        if (display != Display.SHOWN) listener.accept(display)
    }

    public fun removeDisplayListener(listener: Consumer<Display>): Boolean {
        return displayListeners?.remove(listener) ?: false
    }

    public fun addDisplayCondition(condition: Supplier<Display>): Property<T> {
        val conditions = conditions ?: ArrayList<Supplier<Display>>(3).also { this.conditions = it }
        conditions.add(condition)
        revaluateDisplay()
        return this
    }

    public fun addDisplayCondition(condition: Property<Boolean>, hides: Boolean): Property<T> {
        // asm: weak ref to avoid a potential memory leak if we are discarded for any reason
        val ref = WeakReference<Property<T>>(this)
        condition.addCallback { _ ->
            ref.get()?.revaluateDisplay()
            false
        }
        if (hides) {
            this.addDisplayCondition { if (false == condition.get()) Display.HIDDEN else Display.SHOWN }
        } else {
            this.addDisplayCondition { if (false == condition.get()) Display.DISABLED else Display.SHOWN }
        }
        return this
    }

    @SafeVarargs
    public fun addDisplayCondition(vararg conditions: Supplier<Display>): Property<T> = addDisplayCondition(conditions.asList())

    public fun addDisplayCondition(conditions: Collection<@JvmSuppressWildcards Supplier<Display>>): Property<T> {
        val existing = this.conditions
        if (existing == null) this.conditions = ArrayList(conditions)
        else existing.addAll(conditions)
        revaluateDisplay()
        return this
    }

    public open fun revaluateDisplay() {
        var d = Display.SHOWN
        val conditions = conditions
        if (conditions != null) {
            for (s in conditions) {
                val out: Display
                try {
                    out = s.get()
                } catch (t: Throwable) {
                    if (!conditionFailed) {
                        conditionFailed = true
                        LOGGER.error("display condition {} of property {} failed, ignoring it", s, this.id, t)
                    }
                    continue
                }
                if (out == Display.HIDDEN) {
                    d = Display.HIDDEN
                    break
                }
                if (out == Display.DISABLED) {
                    d = Display.DISABLED
                }
            }
        }
        if (d != display) {
            // asm: assign before dispatching so listeners which read canDisplay()/getDisplay() see the new state
            display = d
            displayCallback?.accept(d)
            val listeners = displayListeners
            if (listeners != null) {
                for (l in ArrayList(listeners)) l.accept(d)
            }
        }
    }

    @ApiStatus.Experimental
    public fun addDependent(dependent: Property<*>) {
        val dependents = dependents ?: ArrayList<WeakReference<Property<*>>>(2).also { dependents = it }
        for (ref in dependents) {
            if (ref.get() === dependent) return
        }
        dependents.add(WeakReference<Property<*>>(dependent))
    }

    @ApiStatus.Experimental
    public fun removeDependent(dependent: Property<*>): Boolean = dependents?.removeIf { ref ->
        val p = ref.get()
        p == null || p === dependent
    } ?: false

    private fun notifyDependents() {
        val dependents = dependents ?: return
        for (ref in ArrayList<WeakReference<Property<*>>>(dependents)) {
            val p = ref.get()
            if (p == null) dependents.remove(ref)
            else p.revaluateDisplay()
        }
    }

    protected fun clearDisplayConditions() {
        conditions = null
        display = Display.SHOWN
    }

    /**
     * Add a callback to this property which is called when the value changes
     *
     * @param callback the callback to add
     *
     *                 The new value is passed to the callback
     *
     *                 Return true if you wish to cancel the setting of the property
     */
    // lets Kotlin callers pick the overload by what their lambda returns, with nothing stable that does the same
    @OptIn(ExperimentalTypeInference::class)
    @OverloadResolutionByLambdaReturnType
    public fun addCallback(callback: Predicate<T>): Property<T> {
        val callbacks = callbacks ?: ArrayList<Predicate<T>>(2).also { callbacks = it }
        callbacks.add(callback)
        return this
    }

    // lets Kotlin callers pick the overload by what their lambda returns, with nothing stable that does the same
    @OptIn(ExperimentalTypeInference::class)
    @OverloadResolutionByLambdaReturnType
    @SafeVarargs
    public fun addCallback(vararg callbacks: Predicate<T>): Property<T> = addCallback(callbacks.asList())

    // lets Kotlin callers pick the overload by what their lambda returns, with nothing stable that does the same
    @OptIn(ExperimentalTypeInference::class)
    @OverloadResolutionByLambdaReturnType
    public fun addCallback(callbacks: Collection<@JvmSuppressWildcards Predicate<T>>): Property<T> {
        val existing = this.callbacks
        if (existing == null) this.callbacks = ArrayList(callbacks)
        else existing.addAll(callbacks)
        return this
    }

    public fun removeCallback(callback: Predicate<T>): Boolean {
        return callbacks?.remove(callback) ?: false
    }

    @ApiStatus.Experimental
    public fun removeCallbackIf(filter: Predicate<in Predicate<T>>): Boolean = callbacks?.removeIf(filter) ?: false

    @ApiStatus.Experimental
    public fun removeDisplayConditionIf(filter: Predicate<in Supplier<Display>>): Boolean {
        if (conditions?.removeIf(filter) != true) return false
        revaluateDisplay()
        return true
    }

    @Suppress("UNCHECKED_CAST") // the other node is an option of the same type, so its callbacks fit
    override fun overwrite(with: Node, preserveMissingOptions: Boolean, skipOverwritten: Boolean, root: Tree?) {
        require(with is Property<*>) { "Cannot overwrite a property with a non-property" }
        require(!skipOverwritten || root != null) { "Cannot mark overwritten without a root tree!" }
        var overwritten: Node? = null
        if (root != null) {
            overwritten = root.get("reserved:overwritten")
        }
        if (skipOverwritten && overwritten is Tree && overwritten.get(with.id) != null) {
            return
        }
        if (!with.isStoredOnly) isStoredOnly = false
        val unbuilt = with.getMetadata<Pair<Any, () -> Map<String, Any?>>>(UNBUILT)
        val stored: Any? = if (unbuilt == null) with.get() else build(unbuilt.second())
        if (unbuilt != null && stored == null) {
            // still holds the previous profile's value on a profile switch
            if (isImmutableScalar(type)) getMetadata<T>("default")?.let { set(it) }
            // other types already got a copy of their default then, but their callbacks don't know yet
            else setReferential(get())
            unapplied = unbuilt.first to snapshot()
        } else {
            if (unbuilt == null) this.addMetadata(with.metadata)
            if (stored != null) {
                val coerced = coerceLegacy(stored)
                val current = this.get()
                this.setAsReferential(if (current is OverwriteMergeable) current.mergeOverwrite(coerced) else coerced)
            }
        }
        with.conditions?.let { addDisplayCondition(it) }
        (with.callbacks as Collection<Predicate<T>>?)?.let { addCallback(it) }
        val withDependents = with.dependents
        if (withDependents != null) {
            for (ref in withDependents) {
                val p = ref.get()
                if (p != null) addDependent(p)
            }
        }
        if (root != null) {
            root.getOrPutChild("reserved:overwritten").put(Tree(with.id, null, null, null))
        }
    }

    // this option's type decides what a stored object may become, never the file
    private fun build(saved: Map<String, Any?>): Any? {
        val problem = try {
            val current = get()
            val family = if (current is OverwriteMergeable) ObjectSerializer.INSTANCE.getAdapter(type)?.getTargetClass() else null
            val named = family?.let { ObjectSerializer.runningClass.apply(saved["class"] as String) }?.takeIf(family::isAssignableFrom)
            if (named != null) {
                // it keeps its own kind and only takes over the content, so the adapter for the named one is enough
                val read = ObjectSerializer.INSTANCE.getAdapter(named)?.getTargetClass() ?: family
                return ObjectSerializer.INSTANCE.deserializeAs(saved + ("class" to ObjectSerializer.savedName.apply(read)), read)
            }
            // any class would fit an option of type Any, so of those that need a type it only gets the one it holds now or by default
            val held = if (type == Any::class.java) {
                listOfNotNull(current, getMetadata<Any>("default")).firstOrNull { ObjectSerializer.savedName.apply(it.javaClass) == saved["class"] }?.javaClass
            } else null
            return ObjectSerializer.INSTANCE.deserialize(saved, held ?: WrappingUtils.getWrapped(type))
        } catch (e: Exception) {
            e
        } catch (e: LinkageError) {
            // the class is there, but one it needs is not
            e
        }
        // messages can have the value in them
        val reason = if (getMetadata<Any?>("secure") == true) problem.javaClass.name else problem.toString()
        LOGGER.warn("could not load the stored value of option '{}' as {}, skipping it but keeping it in the file: {}", id, saved["class"], reason)
        return null
    }

    // legacy values are coerced to whatever type this property has
    @Suppress("UNCHECKED_CAST")
    private fun coerceLegacy(`in`: Any): Any {
        if (WrappingUtils.getWrapped(type).isInstance(`in`)) return `in`
        if ((`in` is String || `in` is Number) && Enum::class.java.isAssignableFrom(type)) {
            val constants = (if (type.isEnum) type else type.superclass).enumConstants ?: return `in`
            if (`in` is Number) {
                val ordinal = `in`.toDouble()
                return if (ordinal >= 0 && ordinal < constants.size && ordinal == Math.rint(ordinal)) constants[ordinal.toInt()] else `in`
            }
            var loose: Any? = null
            for (constant in constants) {
                val name = (constant as Enum<*>).name
                if (name == `in`) return constant
                if (loose == null && name.equals(`in` as String, ignoreCase = true)) loose = constant
            }
            return loose ?: `in`
        }
        if (`in` is Number || `in` is String) {
            val adapter = ObjectSerializer.INSTANCE.getAdapter(type)
            if (adapter != null) {
                try {
                    val out = (adapter as Adapter<*, Any?>).deserialize(WrappingUtils.richCast(`in`, adapter.getOutputClass()))
                    if (out != null) return out
                } catch (e: RuntimeException) {
                    LOGGER.debug("failed to coerce the legacy value of property {}: {}", this.id, e.javaClass.name)
                }
            }
        }
        return `in`
    }

    protected fun clearCallbacks() {
        callbacks = null
    }

    /**
     * Set the value of this property and call all callbacks
     *
     * The value is only set and the callbacks only called if the value differs from the previous value using [Objects.equals]
     */
    public fun set(value: T?): Boolean {
        if (this.get() == value) return false
        return setReferential(value)
    }

    /**
     * Set the value of this property and call all callbacks
     *
     * Unlike [set] this will always set the value even if it is the same as the previous value
     *
     * Use this method with caution
     */
    // T may be nullable, which is how callbacks get to see null
    @Suppress("UNCHECKED_CAST")
    public open fun setReferential(value: T?): Boolean {
        var cancelled = false
        val callbacks = callbacks
        if (callbacks != null) {
            val prev = get()
            val restore = contentRestorer()
            set0(value)
            for (p in callbacks) {
                try {
                    if (p.test(value as T)) {
                        LOGGER.info("property {} set cancelled by {}", this.id, p)
                        restore?.run()
                        set0(prev)
                        cancelled = true
                        break
                    }
                } catch (t: Throwable) {
                    LOGGER.error("failed to call cancellable callback {} on property {}", p, this.id, t)
                }
            }
        } else set0(value)
        if (!cancelled) {
            unapplied = null
            removeMetadata(UNBUILT)
        }
        notifyDependents()
        return cancelled
    }

    protected abstract fun set0(value: T?)

    // puts the content of the current value back, for options that write new values into the same object
    internal open fun contentRestorer(): Runnable? = null

    @get:ApiStatus.Internal
    public val unappliedStoredValue: Any?
        get() {
            val kept = unapplied ?: return getMetadata<Pair<Any, Any?>>(UNBUILT)?.first
            if (snapshot() == kept.second) return kept.first
            if (unapplied === kept) unapplied = null
            return null
        }

    // called from Tree, which is Java
    @JvmName("keepUnappliedStoredValue")
    internal fun keepUnappliedStoredValue(stored: Node): Boolean {
        if (stored !is Property<*>) return false
        val unbuilt = stored.getMetadata<Pair<Any, Any?>>(UNBUILT)
        if (unbuilt != null) {
            unapplied = unbuilt.first to snapshot()
            return true
        }
        if (!isImmutableScalar(type)) return false
        val raw = stored.get()
        if (raw == null || !isImmutableScalar(raw.javaClass)) return false
        unapplied = raw to snapshot()
        return true
    }

    // mods may change the object itself without setting this property
    private fun snapshot(): Any? = detached(ObjectSerializer.INSTANCE.serialize(get(), true))

    final override fun toString(): String = "$id: ${get()}"

    public abstract fun get(): T?

    /**
     * Get the value of this property cast to the specified type
     *
     * This method is unsafe and will throw a [ClassCastException] if the value is not of the correct type
     */
    // callers name the type they know the property holds
    @Suppress("UNCHECKED_CAST")
    public fun <V> getAs(): V = get() as V

    /**
     * Set the value of this property and call all callbacks
     *
     * This method is unsafe and will throw a [ClassCastException] if the value is not of the correct type
     */
    // richCast converts the value to this property's type
    @Suppress("UNCHECKED_CAST")
    public fun <V> setAs(value: V): Boolean = set(WrappingUtils.richCast(value, type) as T?)

    /**
     * Set the value of this property and call all callbacks
     *
     * Unlike [setAs] this will always set the value even if it is the same as the previous value
     *
     * Use this method with caution
     */
    // richCast converts the value to this property's type
    @Suppress("UNCHECKED_CAST")
    public fun <V> setAsReferential(value: V): Boolean = setReferential(WrappingUtils.richCast(value, type) as T?)

    // richCast converts the value to this property's type
    @Suppress("UNCHECKED_CAST")
    public fun <V> setAsSilently(value: V) {
        set0(WrappingUtils.richCast(value, type) as T?)
    }

    /**
     * Deep equals for a property meaning it checks [equals] and the value of this property against the given obj
     *
     * In pretty much every case you should use [equals] instead
     *
     * This is used for testing
     *
     * Note that primitive arrays are not checked
     */
    override fun deepEquals(other: Any?): Boolean {
        if (!equals(other)) return false
        if (!this.isArray || this.isPrimitive) return false
        val that = other as Property<*>
        return Arrays.equals(this.get() as Array<*>?, that.get() as Array<*>?)
    }

    final override fun equals(other: Any?): Boolean {
        if (other == null) return false
        if (other === this) return true
        if (other !is Property<*>) return false
        if (this.type !== WrappingUtils.getUnwrapped(other.type)) return false
        return this.id == other.id && this.get() == other.get()
    }

    /**
     * Returns whether the value is a primitive or a primitive array.
     */
    public val isPrimitive: Boolean
        get() = type.isPrimitive || (type.isArray && type.componentType.isPrimitive)

    public val isArray: Boolean
        get() = type.isArray

    public enum class Display {
        SHOWN,
        DISABLED,
        HIDDEN
    }

    // classes are package-private so that NO internal implementation details are leaked to the user
    // they can only see the Property<T> type
    // getClass() drops the type argument
    @Suppress("UNCHECKED_CAST")
    internal class Simple<T>(
        id: String?,
        title: Any?,
        description: Any?,
        private var value: T?,
        type: Class<T>?,
    ) : Property<T>(id, title, description, if (type == null) Objects.requireNonNull<Any>(value).javaClass as Class<T> else type) {

        override fun set0(value: T?) {
            this.value = value
        }

        override fun get(): T? = value
    }

    // getClass() drops the type argument, and T may be nullable
    @Suppress("UNCHECKED_CAST")
    internal class Functional<T>(
        id: String?,
        title: Any?,
        description: Any?,
        private val setter: Consumer<T>,
        private val getter: Supplier<T>,
        type: Class<T>?,
    ) : Property<T>(id, title, description, if (type == null) (getter.get() as Any).javaClass as Class<T> else type) {

        override fun set0(value: T?) {
            setter.accept(value as T)
        }

        override fun get(): T? = getter.get()
    }

    // the field's declared type is T, which Field.getType() can't say
    @Suppress("UNCHECKED_CAST")
    internal class Field<T>(
        title: String?,
        description: String?,
        private val field: java.lang.reflect.Field,
        private val owner: Any?,
    ) : Property<T>(field.name, title, description, field.type as Class<T>) {
        private val complex: Boolean

        init {
            field.setAccessible()
            this.complex = !WrappingUtils.isSimpleClass(type)
        }

        override fun set0(value: T?) {
            try {
                val it = get()
                if (it is OverwriteMergeable && value != null) {
                    field.set(owner, it.mergeOverwrite(value))
                    return
                }
                if (it != null && value != null && complex && !ObjectSerializer.isImmutable(it.javaClass)) {
                    try {
                        ObjectSerializer.overwrite(it, value)
                    } catch (_: Throwable) {
                        field.set(owner, value)
                    }
                } else field.set(owner, value)
            } catch (e: IllegalAccessException) {
                throw IllegalStateException(e)
            }
        }

        override fun contentRestorer(): Runnable? {
            if (!complex) return null
            val current = get()
            val content = if (current == null || ObjectSerializer.isImmutable(current.javaClass)) null else ObjectSerializer.contentRestorer(current)
            return Runnable {
                content?.run()
                // set0 would keep a new object instead of going back to null, and final fields can't be set
                if (get() !== current) field.set(owner, current)
            }
        }

        override fun get(): T? {
            try {
                return field.get(owner) as T?
            } catch (e: IllegalAccessException) {
                throw IllegalStateException(e)
            }
        }
    }

    @Deprecated("Use Properties.ktProperty")
    public class KtProperty<T>(
        title: String?,
        description: String?,
        private val ref: KMutableProperty0<T>,
        type: Class<T>,
    ) : Property<T>(ref.name, title, description, type) {

        override fun get(): T? = ref.get()

        // T may be nullable
        @Suppress("UNCHECKED_CAST")
        override fun set0(value: T?) {
            ref.set(value as T)
        }
    }

    // the value type is Void, which is part of the API of Properties.dummy
    @Suppress("ForbiddenVoid")
    internal class Dummy(id: String?, title: String?, description: String?) :
        Property<Void>(id ?: ("dummy\$" + r.incrementAndGet()), title, description, Void.TYPE) {

        @Deprecated("A dummy has no value")
        override fun get(): Void? = null

        @Deprecated("A dummy has no value")
        override fun setReferential(value: Void?): Boolean = false

        override fun set0(value: Void?) {
        }

        private companion object {
            private val r = AtomicInteger(0)
        }
    }

    public companion object {

        // the option's value type is only known at runtime
        @Suppress("UNCHECKED_CAST")
        @JvmStatic
        public fun <T> recast(prop: Property<*>): Property<T> = prop as Property<T>

        // set by serializers on a stored object, to the data to save again and what makes a map to build it from
        private const val UNBUILT = "reserved:unbuilt"

        // serializing hands back collections of simple values as they are, and adapters return arrays
        private fun detached(value: Any?): Any? = when {
            value is Map<*, *> -> value.mapValues { detached(it.value) }
            value is Collection<*> -> value.map(::detached)
            value != null && value.javaClass.isArray -> List(ReflectArray.getLength(value)) { detached(ReflectArray.get(value, it)) }
            else -> value
        }

        private fun isImmutableScalar(c: Class<*>): Boolean = c.isEnum || c.isPrimitive || c === String::class.java || c === Boolean::class.javaObjectType || c === Char::class.javaObjectType ||
                c === Byte::class.javaObjectType || c === Short::class.javaObjectType || c === Int::class.javaObjectType || c === Long::class.javaObjectType || c === Float::class.javaObjectType || c === Double::class.javaObjectType
    }
}
