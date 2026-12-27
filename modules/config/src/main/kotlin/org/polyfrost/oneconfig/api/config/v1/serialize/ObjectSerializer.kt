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

package org.polyfrost.oneconfig.api.config.v1.serialize

import org.apache.logging.log4j.LogManager
import org.jetbrains.annotations.ApiStatus
import org.polyfrost.oneconfig.api.config.v1.exceptions.SerializationException
import org.polyfrost.oneconfig.api.config.v1.serialize.adapter.Adapter
import org.polyfrost.oneconfig.api.config.v1.serialize.adapter.impl.ColorAdapter
import org.polyfrost.oneconfig.utils.v1.MHUtils
import org.polyfrost.oneconfig.utils.v1.MHUtils.setAccessible
import org.polyfrost.oneconfig.utils.v1.WrappingUtils.getWrapped
import org.polyfrost.oneconfig.utils.v1.WrappingUtils.isSimpleClass
import org.polyfrost.oneconfig.utils.v1.WrappingUtils.isSimpleObject
import org.polyfrost.oneconfig.utils.v1.WrappingUtils.richCast
import java.lang.reflect.Field
import java.lang.reflect.Modifier
import java.util.Arrays
import java.util.Collections
import java.util.IdentityHashMap
import java.util.function.Function
import java.util.stream.Stream
import java.lang.reflect.Array as ReflectArray

public open class ObjectSerializer private constructor() {

    private val adapters = HashMap<Class<*>, Adapter<Any, Any>>()

    // adapters are keyed by their target class, so the one found fits the type
    @Suppress("UNCHECKED_CAST")
    public open fun registerTypeAdapter(adapter: Adapter<*, *>) {
        if (this.adapters.put(adapter.getTargetClass(), adapter as Adapter<Any, Any>) != null) {
            LOGGER.warn("Failed to register type adapter: An adapter for type {} is already registered", adapter.getTargetClass())
        }
    }

    public open fun registerTypeAdapter(vararg adapters: Adapter<*, *>) {
        for (a in adapters) {
            registerTypeAdapter(a)
        }
    }

    public open fun serialize(`in`: Any?): Any? = serialize(`in`, false, false)

    public open fun serialize(`in`: Any?, useLists: Boolean): Any? = serialize(`in`, useLists, false)

    // adapters are keyed by their target class, so the one found fits the type
    @Suppress("UNCHECKED_CAST")
    public open fun <T> getAdapter(cls: Class<T>): Adapter<T, *>? {
        var cl: Class<*> = cls
        var ad: Adapter<*, *>? = adapters[cl]
        while (ad == null) {
            cl = cl.superclass ?: break
            ad = adapters[cl]
        }
        return ad as Adapter<T, *>?
    }

    /**
     * Convert the given object into a series of simple values that should be supported by most backend serializers
     *
     * @param in        the object
     * @param useLists  if your serializer uses lists instead of arrays for collections of items
     * @param boxArrays if your serializer requires boxed primitive arrays
     * @return the source object in a simple form
     * @see Adapter.serialize
     */
    // adapters are keyed by their target class, so the one found fits the type
    @Suppress("UNCHECKED_CAST")
    public open fun serialize(`in`: Any?, useLists: Boolean, boxArrays: Boolean): Any? {
        if (`in` == null) return null
        val cls = `in`.javaClass
        if (!isSerializable(`in`)) return null

        if (isSimpleObject(`in`)) {
            return `in`
        }

        // instanceof rather than cls.isEnum() so constants with a class body are still packed
        if (`in` is Enum<*>) {
            val enumMap = HashMap<String, Any>(2, 1f)
            enumMap["class"] = savedName.apply(`in`.declaringJavaClass)
            enumMap["value"] = `in`.name
            return enumMap
        }

        if (cls.isArray) {
            return serializeArray(`in`, cls.componentType, useLists, boxArrays)
        }
        if (`in` is Collection<*>) {
            return serializeCollection(`in`, useLists, boxArrays)
        }

        if (`in` is Map<*, *>) {
            if (`in`.isEmpty()) return Collections.emptyMap<Any, Any>()
            val iter = `in`.entries.iterator()
            val first = iter.next()
            val keysSimple = isSimpleObject(first.key)
            if (keysSimple && isSimpleObject(first.value)) {
                return `in`
            }
            val out = HashMap<Any?, Any?>(`in`.size, 1f)
            if (keysSimple) {
                out[first.key] = serialize(first.value, useLists, boxArrays)
                while (iter.hasNext()) {
                    val e = iter.next()
                    out[e.key] = serialize(e.value, useLists, boxArrays)
                }
            } else {
                out[serialize(first.key, useLists, boxArrays)] = serialize(first.value, useLists, boxArrays)
                while (iter.hasNext()) {
                    val e = iter.next()
                    out[serialize(e.key, useLists, boxArrays)] = serialize(e.value, useLists, boxArrays)
                }
            }
            return out
        }

        val ad = getAdapter(cls) as Adapter<Any, Any?>?
        if (ad != null) {
            val out = ad.serialize(`in`)
                ?: throw SerializationException("Failed to serialize " + `in` + ": adapter for it (" + cls.name + ") returned null")
            // the adapter made the map for us, and its keys are Strings (the doc explains required types)
            @Suppress("DontDowncastCollectionTypes")
            val outMap = if (out is Map<*, *>) out as MutableMap<String, Any> else HashMap<String, Any>(2, 1f)
            if (out !is Map<*, *>) {
                outMap["value"] = out
            } else {
                require(outMap["class"] == null) { "Failed to serialize " + out + ": 'class' is a reserved key!" }
                require(outMap["value"] == null) { "Failed to serialize " + out + ": 'value' is a reserved key!" }
            }
            outMap["class"] = savedName.apply(cls)
            return outMap
        }

        val seen = IN_PROGRESS.get()
        // already serializing this object further up the stack so drop the cyclic reference
        if (!seen.add(`in`)) return null
        try {
            val cfg = HashMap<String, Any>()
            cfg["class"] = savedName.apply(cls)
            serializeFields(cls, `in`, cfg, useLists, boxArrays)
            return cfg
        } finally {
            seen.remove(`in`)
            if (seen.isEmpty()) IN_PROGRESS.remove()
        }
    }

    private fun serializeArray(`in`: Any, cType: Class<*>, useLists: Boolean, boxArrays: Boolean): Any {
        if (cType.isPrimitive) {
            if (boxArrays || useLists) {
                val a = ReflectArray.newInstance(getWrapped(cType), ReflectArray.getLength(`in`))
                for (i in 0 until ReflectArray.getLength(`in`)) {
                    ReflectArray.set(a, i, ReflectArray.get(`in`, i))
                }
                return if (useLists) (a as Array<*>).asList() else a
            } else return `in`
        }
        val arr = `in` as Array<*>
        if (isSimpleClass(cType)) {
            return if (useLists) arr.asList() else arr
        }
        if (useLists) {
            val out = ArrayList<Any?>(arr.size)
            for (o in arr) {
                out.add(serialize(o, true, boxArrays))
            }
            return out
        } else {
            val out = arrayOfNulls<Any>(arr.size)
            for (i in arr.indices) {
                out[i] = serialize(arr[i], false, boxArrays)
            }
            return out
        }
    }

    private fun serializeCollection(c: Collection<*>, useLists: Boolean, boxArrays: Boolean): Any {
        if (c.isEmpty()) return if (useLists) c else arrayOfNulls<Any>(0)
        val iter = c.iterator()
        val first = iter.next()
        if (isSimpleObject(first)) {
            return if (useLists) c else c.toTypedArray()
        }
        if (useLists) {
            val out = ArrayList<Any?>(c.size)
            out.add(serialize(first, true, boxArrays))
            while (iter.hasNext()) {
                out.add(serialize(iter.next(), true, boxArrays))
            }
            return out
        } else {
            val out = arrayOfNulls<Any>(c.size)
            out[0] = serialize(first, false, boxArrays)
            var i = 1
            while (iter.hasNext()) {
                out[i] = serialize(iter.next(), false, boxArrays)
                i++
            }
            return out
        }
    }

    /**
     * Simple object serializer
     *
     * Serializes the non-synthetic and non-transient and non-static fields of the object and its parent classes
     */
    // a field still holding its default instance is skipped
    private fun serializeFields(cls: Class<*>, value: Any, cfg: MutableMap<String, Any>, useLists: Boolean, boxArrays: Boolean) {
        for (f in cls.declaredFields) {
            if ((f.modifiers and FIELD_SKIP_MODIFIERS) != 0) continue
            try {
                val o = f.setAccessible().get(value)
                if (o === value) continue
                if (o == null) continue
                if (o is Number && o.toDouble() == 0.0) continue
                // null means unserializable or a cycle we broke so do not write it out
                val s = serialize(o, useLists, boxArrays) ?: continue
                cfg[f.name] = s
            } catch (e: Throwable) {
                throw SerializationException("Failed to serialize object " + value + ": no detail message (potential field access issue, try making " + f + " public?)", e)
            }
        }
        if (cls.superclass != null) {
            serializeFields(cls.superclass, value, cfg, useLists, boxArrays)
        }
    }

    /**
     * Deserialize the given complex object map without knowing the type it is meant for
     *
     * Only enums and types with a registered [Adapter] are built, any other object is returned as the given map
     * so that it can be built with [deserialize] once its type is known
     *
     * @param in the map, which must contain the class field
     * @return the completed object, or the given map if it cannot be built yet
     */
    public open fun deserialize(`in`: Map<String, @JvmSuppressWildcards Any?>?): Any? = deserialize(`in`, null)

    /**
     * Deserialize the given complex object map into a value of the given type
     *
     * The class named by the map is neither initialized nor built unless it is a subtype of `type`. As every class
     * is a subtype of [Any], that type only gets enums and types with a registered [Adapter]
     *
     * @param in   the map, which must contain the class field
     * @param type the type the value is for, or null if it is not known yet (see the overload without it)
     * @return the completed object, or the given map if `type` is null and it cannot be built yet
     * @throws SerializationException if the class does not exist or does not fit `type`
     */
    public open fun deserialize(`in`: Map<String, @JvmSuppressWildcards Any?>?, type: Class<*>?): Any? {
        if (`in` == null) return null
        val clsName = `in`["class"] as String?
        if (clsName == null) {
            LOGGER.error("Offending map: {}", `in`)
            stderrMap(`in`)
            throw SerializationException("Cannot deserialize object: missing class field (internal error)!")
        }
        val cls = runningClass.apply(clsName)
        if (cls == null) {
            if (type == null) return `in`
            throw SerializationException("Failed to deserialize object: Class " + clsName + " not found, potential classloading issue?")
        }
        // the name comes from the file, so nothing of the class may run before it is known to be wanted
        if (!allows(type ?: Any::class.java, cls)) {
            if (type == null) return `in`
            throw SerializationException("Failed to deserialize object: " + clsName + " is not a " + type.name)
        }
        if (type == null || type == Any::class.java) return build(`in`, cls)
        val out = deserializeAs(`in`, cls)
        // a subtype without an adapter of its own is read by its parent's
        if (!declared(type).isInstance(out)) throw SerializationException("Failed to deserialize object: " + out.javaClass.name + " is not a " + type.name)
        return out
    }

    /**
     * Deserialize the given complex object map as the given class, whatever its class field names, for a caller that
     * has checked that class or knows it without the map
     */
    @ApiStatus.Internal
    public open fun deserializeAs(`in`: Map<String, @JvmSuppressWildcards Any?>, cls: Class<*>): Any {
        try {
            // only found so far, and initializing it may be what registers its adapter
            Class.forName(cls.name, true, cls.classLoader)
        } catch (e: ClassNotFoundException) {
            throw SerializationException("Failed to deserialize object: Class " + cls.name + " not found, potential classloading issue?", e)
        }
        return build(`in`, cls)
    }

    @Suppress("UNCHECKED_CAST") // serialized config data is untyped
    private fun build(`in`: Map<String, Any?>, cls: Class<*>): Any {
        val ad = getAdapter(cls) as Adapter<Any, Any?>?
        if (ad != null) {
            val value = `in`["value"] ?: `in`
            val out: Any? = ad.deserialize(richCast(value, ad.getOutputClass()))
            if (out == null) throw SerializationException("Failed to deserialize " + value + ": adapter for it (" + cls + ") returned null")
            return out
        }
        return deserializeFields(`in`, cls)
    }

    private fun allows(type: Class<*>, cls: Class<*>): Boolean =
        if (type == Any::class.java) getAdapter(cls) != null || Enum::class.java.isAssignableFrom(cls)
        else declared(type).isAssignableFrom(cls)

    // a constant with a body has a class of its own, but is saved under its enum's
    private fun declared(type: Class<*>): Class<*> = type.superclass?.takeIf { it.isEnum } ?: type

    // serialized config data is untyped, and enum classes found at runtime are raw
    @Suppress("UNCHECKED_CAST")
    private fun deserializeFields(`in`: Map<String, Any?>, cls: Class<*>): Any {
        if (cls.isArray) {
            throw SerializationException("Failed to deserialize object: Cannot deserialize into an array type " + cls.name)
        }
        if (Enum::class.java.isAssignableFrom(cls)) {
            val declaring = if (cls.isEnum) cls else cls.superclass
            return java.lang.Enum.valueOf(declaring as Class<Nothing>, `in`["value"] as String)
        }
        val o = MHUtils.instantiate(cls, true).getOrNull()
            ?: throw SerializationException("Failed to deserialize object: Failed to instantiate " + cls.name + " for a stored " + `in`["class"])
        return deserializeFields(`in`, o, cls as Class<Any>)
    }

    // serialized config data is untyped
    @Suppress("UNCHECKED_CAST")
    private fun <T> deserializeFields(`in`: Map<String, Any?>, theObject: T, cls: Class<T>): T {
        // asm: much faster to iterate every field and look it up in the map than the other way around
        fieldStream(cls).forEach { f ->
            val value = `in`[f.name] ?: return@forEach
            try {
                f.setAccessible()
                if (value is Map<*, *>) {
                    val m = value as Map<String, Any?>
                    var adapted: Any? = null
                    if (m["class"] is String && getAdapter(f.type) != null) {
                        try {
                            adapted = deserialize(m, f.type)
                        } catch (e: Exception) {
                            LOGGER.warn("Failed to read field {} of {} through its adapter", f.name, cls.name, e)
                        }
                    }
                    f.set(theObject, if (adapted != null && f.type.isInstance(adapted)) adapted else deserializeFields(m, f.type))
                } else {
                    val out = richCast(value, f.type)
                    f.set(theObject, out)
                }
            } catch (e: Throwable) {
                val detail = e.message ?: "no detail message (potential field access issue?)"
                throw SerializationException("Failed to deserialize " + cls.name + ": " + detail, e)
            }
        }
        return theObject
    }

    public companion object {
        @JvmField public val INSTANCE: ObjectSerializer = ObjectSerializer()
        /**
         * Modifier.SYNTHETIC | Modifier.TRANSIENT | Modifier.STATIC
         */
        public const val FIELD_SKIP_MODIFIERS: Int = Modifier.STATIC or Modifier.TRANSIENT or 0x00001000

        /**
         * The name a class is saved under, which is not its own while Hotwire runs an update of a mod as a copy with its
         * classes renamed
         */
        @ApiStatus.Internal @Volatile @JvmField public var savedName: Function<Class<*>, String> = Function { it.name }

        /**
         * The class that a name from [savedName] runs as now, not initialized, or null if there is none
         */
        @ApiStatus.Internal @Volatile @JvmField public var runningClass: Function<String, Class<*>?> = Function { name ->
            try {
                Class.forName(name, false, ObjectSerializer::class.java.classLoader)
            } catch (_: ClassNotFoundException) {
                null
            }
        }
        private val LOGGER = LogManager.getLogger("OneConfig/Config")
        private val CLASS_FIELD_CACHE = IdentityHashMap<Class<*>, Array<Field>>(32)
        private val IMMUTABLE_CACHE = IdentityHashMap<Class<*>, Boolean>(32)
        /**
         * objects currently being reflectively serialized on this thread used to break reference cycles
         * such as Minecraft Item -> Holder.Reference -> Item which would otherwise blow the stack
         */
        private val IN_PROGRESS = ThreadLocal.withInitial { Collections.newSetFromMap(IdentityHashMap<Any, Boolean>()) }

        init {
            INSTANCE.registerTypeAdapter(ColorAdapter())
        }

        @JvmStatic
        public fun isSerializable(`in`: Any?): Boolean {
            if (`in` == null) return true
            val cls = `in`.javaClass
            // these classes are never serializable
            return !cls.isSynthetic &&
                    !Runnable::class.java.isAssignableFrom(cls) &&
                    !Thread::class.java.isAssignableFrom(cls) &&
                    !ClassLoader::class.java.isAssignableFrom(cls) &&
                    !cls.name.startsWith("java.util.function")
        }

        @JvmStatic
        public fun getAllFields(cls: Class<*>): Array<Field> = CLASS_FIELD_CACHE.computeIfAbsent(cls) { k ->
            val all = ArrayList<Field>()
            var current: Class<*>? = k
            while (current != null && current !== Any::class.java) {
                for (f in current.declaredFields) {
                    if ((f.modifiers and FIELD_SKIP_MODIFIERS) == 0) {
                        all.add(f)
                    }
                }
                current = current.superclass
            }
            all.toTypedArray()
        }

        /**
         * true if no instance field of this class can be assigned meaning the class is a value type
         *
         * Such objects can only be replaced and never mutated in place
         */
        @JvmStatic
        public fun isImmutable(cls: Class<*>?): Boolean {
            if (cls == null || cls.isArray) return false
            return IMMUTABLE_CACHE.computeIfAbsent(cls) { k ->
                val fields = getAllFields(k)
                if (fields.isEmpty()) return@computeIfAbsent true
                for (f in fields) {
                    if (!Modifier.isFinal(f.modifiers)) return@computeIfAbsent false
                }
                true
            }
        }

        @JvmStatic
        public fun fieldStream(cls: Class<*>): Stream<Field> = Arrays.stream(getAllFields(cls))

        private fun stderrMap(map: Map<String, Any?>) {
            for (e in map.entries) {
                LOGGER.error("  {}: {}", e.key, e.value)
            }
        }

        // serialized config data is untyped, and each throw is a different reason to replace the value instead
        @Suppress("UNCHECKED_CAST", "ThrowsCount")
        @JvmStatic
        public fun <T> overwrite(self: T?, input: T?): T? {
            if (self == null) return null
            if (input == null) return self
            if (self === input) return self
            val cls = self.javaClass
            require(cls.isAssignableFrom(input.javaClass)) { "Cannot merge two objects of different classes: " + cls.name + " and " + input.javaClass.name }
            if (isImmutable(cls)) {
                // value types cannot be written through so the caller must replace the reference instead
                throw SerializationException("Cannot overwrite immutable type " + cls.name + " in place")
            }
            if (cls.isArray) {
                // arrays have no declared fields to iterate so copy elements in place to preserve the reference
                val len = ReflectArray.getLength(input)
                if (ReflectArray.getLength(self) != len) {
                    // cannot resize in place so the caller must replace the reference
                    throw SerializationException("Cannot overwrite array of length " + ReflectArray.getLength(self) + " with array of length " + len)
                }
                //noinspection SuspiciousSystemArraycopy
                System.arraycopy(input, 0, self, 0, len)
                return self
            }
            if (self is Collection<*>) {
                // Kotlin's read-only collections fail the cast instead of clear()
                val target = self as? MutableCollection<Any?>
                    ?: throw SerializationException("Cannot overwrite unmodifiable collection " + cls.name + " in place")
                val source = input as Collection<Any?>
                val copy = ArrayList<Any?>(source)
                try {
                    target.clear()
                    target.addAll(copy)
                } catch (e: UnsupportedOperationException) {
                    throw SerializationException("Cannot overwrite unmodifiable collection " + cls.name + " in place", e)
                }
                return self
            }
            if (self is Map<*, *>) {
                val target = self as? MutableMap<Any?, Any?>
                    ?: throw SerializationException("Cannot overwrite unmodifiable map " + cls.name + " in place")
                val source = input as Map<Any?, Any?>
                val copy = LinkedHashMap<Any?, Any?>(source)
                try {
                    target.clear()
                    target.putAll(copy)
                } catch (e: UnsupportedOperationException) {
                    throw SerializationException("Cannot overwrite unmodifiable map " + cls.name + " in place", e)
                }
                return self
            }
            fieldStream(cls).forEach { f ->
                try {
                    f.setAccessible()
                    val newIn = f.get(input) ?: return@forEach
                    f.set(self, newIn)
                } catch (e: Throwable) {
                    val detail = e.message ?: "no detail message (potential field access issue?)"
                    throw SerializationException("Failed to overwrite " + cls.name + ": " + detail, e)
                }
            }

            return self
        }

        /** Remembers what [overwrite] can change in [value], or returns null if it can't change it */
        @Suppress("UNCHECKED_CAST") // the elements come from the same collection or map
        internal fun contentRestorer(value: Any): Runnable? = when {
            value.javaClass.isArray -> {
                val length = ReflectArray.getLength(value)
                val copy = ReflectArray.newInstance(value.javaClass.componentType, length)
                System.arraycopy(value, 0, copy, 0, length)
                Runnable { System.arraycopy(copy, 0, value, 0, length) }
            }
            // unmodifiable ones still have their content
            value is MutableCollection<*> -> ArrayList(value).let { copy ->
                Runnable { if (ArrayList(value) != copy) (value as MutableCollection<Any?>).run { clear(); addAll(copy) } }
            }
            value is MutableMap<*, *> -> LinkedHashMap(value).let { copy ->
                Runnable { if (value != copy) (value as MutableMap<Any?, Any?>).run { clear(); putAll(copy) } }
            }
            else -> try {
                // also transient ones, which a merge can change
                val fields = generateSequence<Class<*>>(value.javaClass) { it.superclass }.flatMap { it.declaredFields.asSequence() }
                    .filterNot { Modifier.isStatic(it.modifiers) }
                    .associateWith { it.setAccessible().get(value) }
                Runnable { for ((field, content) in fields) if (field.get(value) !== content) field.set(value, content) }
            } catch (_: Exception) {
                null
            }
        }
    }
}
