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

package org.polyfrost.oneconfig.utils.v1

import org.apache.logging.log4j.LogManager
import org.apache.logging.log4j.Logger
import org.jetbrains.annotations.ApiStatus
import sun.misc.Unsafe
import java.lang.invoke.LambdaMetafactory
import java.lang.invoke.MethodHandle
import java.lang.invoke.MethodHandles
import java.lang.invoke.MethodType
import java.lang.invoke.MethodType.methodType
import java.lang.invoke.WrongMethodTypeException
import java.lang.reflect.AccessibleObject
import java.lang.reflect.Constructor
import java.lang.reflect.Field
import java.lang.reflect.Method
import java.lang.reflect.Modifier
import java.lang.reflect.Proxy
import java.util.function.Consumer
import java.util.function.Function
import java.util.function.Predicate

/**
 * A collection of (naughty) MethodHandle utilities
 *
 * This class allows for Java 8 and below style reflection-type methods in modern Java versions
 * It works by way of a simple exploit to get the trusted method handle lookup instance
 *
 * MethodHandles are also "directly supported by the VM" and "more efficient than the equivalent reflective operations" according to the documentation
 *
 * This class is split into two main parts
 * - direct access methods [getFieldInHierarchy] [setField] [invoke] and friends which use reflection and [setAccessible] to directly access fields and methods
 * - method handle methods [getFieldGetter] [getFieldSetter] [getMethodHandle] and friends which use the trusted lookup to get method handles for fields and methods
 * - method handles from that second group are reusable
 *
 * ## note that these methods are inherently unsafe and in general bad
 * ## use with caution
 */
// public API that mods already use, so it keeps its shape
@Suppress("unused")
@ApiStatus.Internal
public object MHUtils {
    private val LOGGER: Logger = LogManager.getLogger("OneConfig/MHUtils")

    // a successful result always holds a T, and the accessors are inline so callers skip the call
    @Suppress("UNCHECKED_CAST", "NOTHING_TO_INLINE")
    public class Result<T>(@PublishedApi @JvmSynthetic internal val value: Any?) {
        public inline val isSuccess: Boolean get() = value !is Failure
        public inline val isFailure: Boolean get() = value is Failure

        public inline fun getOrThrow(): T = if (isSuccess) value as T else throw (value as Failure).t
        public inline fun getOrNull(): T? = if (isSuccess) value as T else null
        public inline fun getOrElse(default: T): T = if (isSuccess) value as T else default

        public fun logIfErr(): Result<T> {
            if (isFailure) LOGGER.warn((value as Failure).t)
            return this
        }


        public companion object {
            @JvmStatic
            public fun <T> success(value: T): Result<T> = Result<T>(value)

            @JvmStatic
            public fun <T> failure(e: Throwable): Result<T> = Result<T>(Failure(e))
        }

        @PublishedApi
        internal class Failure(@JvmSynthetic val t: Throwable)
    }

    private val theUnsafe = try {
        val f = Unsafe::class.java.getDeclaredField("theUnsafe")
        f.isAccessible = true
        f.get(null) as Unsafe
    } catch (e: Exception) {
        throw IllegalStateException("Failed to get unsafe instance!", e)
    }

    /**
     * A reference to the trusted IMPL_LOOKUP field in [MethodHandles.Lookup]
     *
     * this field was extracted using unsupported methods which breaks Java security checks
     * please be careful with it
     */
    @ApiStatus.Internal
    @JvmField
    // IMPL_LOOKUP is private to the JDK, and Unsafe is the only way to read it without opening java.base
    @Suppress("DEPRECATION")
    public val trustedLookup: MethodHandles.Lookup = try {
        // tee hee
        val implLookup = MethodHandles.Lookup::class.java.getDeclaredField("IMPL_LOOKUP")
        theUnsafe.getObject(theUnsafe.staticFieldBase(implLookup), theUnsafe.staticFieldOffset(implLookup)) as MethodHandles.Lookup
    } catch (e: Exception) {
        LOGGER.error("Failed to get trusted lookup, things may break!", e)
        MethodHandles.lookup()
    }


    /**
     * Return a field handle by using reflection to get the field then unreflecting it
     *
     * @param owner the owner of the field
     * @return a field handle or null if it failed
     */
    @JvmStatic
    public fun getFieldGetter(fieldName: String, owner: Any): Result<MethodHandle> = try {
        val f = getFieldGetter(owner.javaClass.getDeclaredField(fieldName), owner)
        Result.success(f.getOrThrow())
    } catch (e: Exception) {
        Result.failure(ReflectiveOperationException("Failed to get field getter for $fieldName from $owner", e))
    }

    /**
     * Return a field handle by unreflecting the field
     *
     * @param owner the owner of the field
     * If the field is static this can be null
     * @return a field handle or null if it failed
     */
    @JvmStatic
    public fun getFieldGetter(f: Field, owner: Any?): Result<MethodHandle> = try {
        Result.success(
            if (Modifier.isStatic(f.modifiers)) trustedLookup.unreflectGetter(f)
            else trustedLookup.unreflectGetter(f).bindTo(owner)
        )
    } catch (e: Exception) {
        Result.failure(ReflectiveOperationException("Failed to get field getter for $f from $owner", e))
    }

    /**
     * Return a field handle using the trusted lookup
     *
     * @return a field handle or null if it failed
     */
    @JvmStatic
    public fun getFieldGetter(owner: Class<*>, fieldName: String, type: Class<*>): Result<MethodHandle> = try {
        Result.success(trustedLookup.findGetter(owner, fieldName, type))
    } catch (e: Exception) {
        Result.failure(ReflectiveOperationException("Failed to get field getter for $fieldName from $owner", e))
    }


    /**
     * Return a static field handle using the trusted lookup
     *
     * @return a field handle or null if it failed
     */
    @JvmStatic
    public fun getStaticFieldGetter(owner: Class<*>, fieldName: String, type: Class<*>): Result<MethodHandle> = try {
        Result.success(trustedLookup.findStaticGetter(owner, fieldName, type))
    } catch (e: Exception) {
        Result.failure(ReflectiveOperationException("Failed to get static field getter for $fieldName from $owner", e))
    }


    /**
     * Return a field setter by using reflection to get the field then unreflecting it
     *
     * @param owner the owner of the field
     * @return a field setter or null if it failed
     */
    @JvmStatic
    public fun getFieldSetter(fieldName: String, owner: Any): Result<MethodHandle> = try {
        val f = getFieldSetter(owner.javaClass.getDeclaredField(fieldName), owner)
        Result.success(f.getOrThrow())
    } catch (e: Exception) {
        Result.failure(ReflectiveOperationException("Failed to get field setter for $fieldName from $owner", e))
    }

    /**
     * Return a field setter by unreflecting the field
     *
     * @param owner the owner of the field
     * If the field is static this can be null
     * @return a field setter or null if it failed
     */
    @JvmStatic
    public fun getFieldSetter(f: Field, owner: Any): Result<MethodHandle> = try {
        Result.success(
            if (Modifier.isStatic(f.modifiers)) trustedLookup.unreflectSetter(f)
            else trustedLookup.unreflectSetter(f).bindTo(owner)
        )
    } catch (e: Exception) {
        Result.failure(ReflectiveOperationException("Failed to get field setter for $f from $owner", e))
    }

    /**
     * Return a field setter using the trusted lookup
     *
     * @return a field setter or null if it failed
     */
    @JvmStatic
    public fun getFieldSetter(owner: Class<*>, fieldName: String, type: Class<*>): Result<MethodHandle> = try {
        Result.success(trustedLookup.findSetter(owner, fieldName, type))
    } catch (e: Exception) {
        Result.failure(ReflectiveOperationException("Failed to get field setter for $fieldName from $owner", e))
    }

    /**
     * Return a static field setter using the trusted lookup
     *
     * @return a field setter or null if it failed
     */
    @JvmStatic
    public fun getStaticFieldSetter(owner: Class<*>, fieldName: String, type: Class<*>): Result<MethodHandle> = try {
        Result.success(trustedLookup.findStaticSetter(owner, fieldName, type))
    } catch (e: Exception) {
        Result.failure(ReflectiveOperationException("Failed to get static field setter for $fieldName from $owner", e))
    }


    /**
     * Return a method handle using the trusted lookup
     *
     * @param owner the object instance where the method is located
     * @return a method handle or null if it failed
     */
    @JvmStatic
    public fun getMethodHandle(owner: Any, methodName: String, returnType: Class<*>, vararg params: Class<*>?): Result<MethodHandle> = try {
        Result.success(trustedLookup.findVirtual(owner.javaClass, methodName, methodType(returnType, params)).bindTo(owner))
    } catch (e: Exception) {
        Result.failure(ReflectiveOperationException("Failed to get method handle for $methodName from $owner", e))
    }

    /**
     * Return a method handle using the trusted lookup
     *
     * @param owner the class where the method is located
     * @return a method handle or null if it failed
     */
    @JvmStatic
    public fun getMethodHandle(owner: Class<*>, methodName: String, returnType: Class<*>, vararg params: Class<*>?): Result<MethodHandle> = try {
        Result.success(trustedLookup.findVirtual(owner, methodName, methodType(returnType, params)))
    } catch (e: Exception) {
        Result.failure(ReflectiveOperationException("Failed to get method handle for $methodName from $owner", e))
    }

    /**
     * Return a static method handle using the trusted lookup
     *
     * @return a method handle or null if it failed
     */
    @JvmStatic
    public fun getStaticMethodHandle(owner: Class<*>, methodName: String, returnType: Class<*>, vararg params: Class<*>?): Result<MethodHandle> = try {
        Result.success(trustedLookup.findStatic(owner, methodName, methodType(returnType, params)))
    } catch (e: Exception) {
        Result.failure(ReflectiveOperationException("Failed to get static method handle for $methodName from $owner", e))
    }

    /**
     * Return a method handle by unreflecting the method
     *
     * @param owner the object instance where the method is located
     * @return a method handle or null if it failed
     */
    @JvmStatic
    public fun getMethodHandle(m: Method, owner: Any): Result<MethodHandle> = try {
        Result.success(
            if (Modifier.isStatic(m.modifiers)) trustedLookup.unreflect(m)
            else trustedLookup.unreflect(m).bindTo(owner)
        )
    } catch (e: Exception) {
        Result.failure(ReflectiveOperationException("Failed to get method handle for $m from $owner", e))
    }


    /**
     * Return a constructor handle using the trusted lookup
     *
     * @return a constructor handle or null if it failed
     */
    @JvmStatic
    public fun getConstructorHandle(owner: Class<*>, vararg params: Class<*>?): Result<MethodHandle> = try {
        Result.success(trustedLookup.findConstructor(owner, methodType(Void.TYPE, params)))
    } catch (e: Exception) {
        Result.failure(ReflectiveOperationException("Failed to get constructor handle for $owner", e))
    }

    /**
     * Return a constructor handle by unreflecting the constructor
     *
     * @return a constructor handle or null if it failed
     */
    @JvmStatic
    public fun getConstructorHandle(ctor: Constructor<*>): Result<MethodHandle> = try {
        Result.success(trustedLookup.unreflectConstructor(ctor))
    } catch (e: Exception) {
        Result.failure(ReflectiveOperationException("Failed to get constructor handle for $ctor", e))
    }

    /**
     * create and return a LMF call-site to the given method which **must conform to the interface [T]**
     * @param it the object on which the method is located
     * if it is static pass a class instance here
     * @param methodName the name of the method to wrap
     * @param interfaceFuncName the name of the interface function to wrap
     * @param type the method type of the method (**AND INTERFACE FUNCTION**) to wrap
     */
    // the metafactory just implemented classOfT, which is what T stands for
    @Suppress("UNCHECKED_CAST")
    public fun <T> lmf(it: Any, classOfT: Class<T>, methodName: String, interfaceFuncName: String, type: MethodType): Result<T> = try {
        val isStatic = it is Class<*>
        val cls = if (isStatic) it else it.javaClass
        val mh = if (isStatic) trustedLookup.findStatic(cls, methodName, type) else trustedLookup.findVirtual(cls, methodName, type)
        val target = LambdaMetafactory.metafactory(
            // asm: due to the fact we use the trusted lookup, the only visible classes are ones on the bootstrap class loader,
            // as it is the lookup of java.lang.Object. therefore to access the object's class, we must make sure the lookup
            // has the access to the classloader of the object to avoid NoDefErrors, unfortunately meaning we have to lookup.in(cls)
            // fortunately we keep all privileges thanks to the short path of lookup.in(cls) so it still works
            // https://stackoverflow.com/questions/60144712/noclassdeffounderror-for-my-own-class-when-creating-callsite-with-lambdametafact
            trustedLookup.`in`(cls),
            interfaceFuncName,
            if (isStatic) methodType(classOfT) else methodType(classOfT, cls),
            type.erase(),
            mh,
            type
        ).target
        Result.success((if (isStatic) target.invoke() as T else target.invoke(it) as T))
    } catch (e: Throwable) {
        Result.failure(ReflectiveOperationException("Failed to get wrapped method handle for $methodName from $it", e))
    }

    public inline fun <reified T> lmf(it: Any, methodName: String, interfaceFuncName: String, type: MethodType): Result<T> = lmf(it, T::class.java, methodName, interfaceFuncName, type)


    /**
     * Returns a direct fast lambda call site to the given consumer type method
     * the method must look like void method(Object param)
     *
     * @param it the object on which the method is located
     * if it is static pass a class instance here
     * @return a fast wrapped method handle or null if it failed
     */
    @JvmStatic
    public fun <T> getConsumerHandle(it: Any, methodName: String, paramType: Class<T>): Result<Consumer<T>> = lmf<Consumer<T>>(it, methodName, "accept", methodType(Void.TYPE, paramType))


    /**
     * Returns a direct fast lambda call site to the given one arg object returning method
     *
     * @param it the object on which the method is located
     * if it is static pass a class instance here
     * @return a fast wrapped method handle or null if it failed
     */
    @JvmStatic
    public fun <T, R> getFunctionHandle(it: Any, methodName: String, returnType: Class<R>, paramType: Class<T>): Result<Function<T, R>> = lmf<Function<T, R>>(it, methodName, "apply", methodType(returnType, paramType))

    @JvmStatic
    public fun <T> getPredicateHandle(it: Any, methodName: String, typeOfT: Class<T>): Result<Predicate<T>> = lmf<Predicate<T>>(it, methodName, "test", methodType(Boolean::class.java, typeOfT))

    /**
     * Return a field value using reflection and the trusted lookup
     *
     * @param owner the object instance where the field is located
     * @return a field value or null if it failed
     */
    @JvmStatic
    // reflection only hands out Object
    @Suppress("UNCHECKED_CAST")
    public fun <T> getField(owner: Any, fieldName: String): Result<T> = try {
        Result.success(owner.javaClass.getDeclaredField(fieldName).setAccessible().get(owner) as T)
    } catch (e: Throwable) {
        Result.failure(ReflectiveOperationException("Failed to get field value for $fieldName from $owner", e))
    }

    @JvmStatic
    // reflection only hands out Object
    @Suppress("UNCHECKED_CAST")
    public fun <T> getFieldInHierarchy(clz: Class<*>, owner: Any, fieldName: String): Result<T> = try {
        Result.success(clz.getDeclaredField(fieldName).setAccessible().get(owner) as T)
    } catch (e: Throwable) {
        Result.failure(ReflectiveOperationException("Failed to get field value for $fieldName from $owner", e))
    }

    /**
     * Return a static field value using reflection
     *
     * @return a field value or null if it failed
     */
    @JvmStatic
    // reflection only hands out Object
    @Suppress("UNCHECKED_CAST")
    public fun <T> getStatic(cls: Class<*>, fieldName: String): Result<T> = try {
        Result.success(cls.getDeclaredField(fieldName).setAccessible().get(null) as T)
    } catch (e: Throwable) {
        Result.failure(ReflectiveOperationException("Failed to get static field value for $fieldName from $cls", e))
    }

    /**
     * Set a field value using reflection
     *
     * @param owner the object instance where the field is located
     * @return true if it succeeded
     */
    @JvmStatic
    public fun setField(owner: Any, fieldName: String, value: Any?): Boolean = try {
        owner.javaClass.getDeclaredField(fieldName).setAccessible().set(owner, value)
        true
    } catch (e: Throwable) {
        LOGGER.debug("Failed to set field {} on {}", fieldName, owner.javaClass, e)
        false
    }

    /**
     * Set a static field value
     *
     * @return true if it succeeded
     */
    @JvmStatic
    public fun setStatic(cls: Class<*>, fieldName: String, value: Any): Boolean = try {
        cls.getDeclaredField(fieldName).setAccessible().set(null, value)
        true
    } catch (e: Throwable) {
        LOGGER.debug("Failed to set static field {} on {}", fieldName, cls, e)
        false
    }

    /**
     * Invoke a method using reflection
     *
     * @param owner the object instance where the method is located
     * @return the return value of the method or null if it failed
     */
    @JvmStatic
    // reflection only hands out Object
    @Suppress("UNCHECKED_CAST")
    public fun <T> invoke(owner: Any, methodName: String, vararg params: Any): Result<T> = try {
        val classes = Array<Class<*>>(params.size) { params[it].javaClass }
        Result.success(owner.javaClass.getDeclaredMethod(methodName, *classes).setAccessible().invoke(owner, *params) as T)
    } catch (e: Throwable) {
        Result.failure(ReflectiveOperationException("Failed to invoke method $methodName from $owner", e))
    }

    /**
     * Invoke a static method using reflection
     *
     * @return the return value of the method or null if it failed
     */
    @JvmStatic
    // reflection only hands out Object
    @Suppress("UNCHECKED_CAST")
    public fun <T> invokeStatic(owner: Class<*>, methodName: String, vararg params: Any): Result<T> = try {
        val classes = Array<Class<*>>(params.size) { params[it].javaClass }
        Result.success(owner.getDeclaredMethod(methodName, *classes).setAccessible().invoke(null, *params) as T)
    } catch (e: Throwable) {
        Result.failure(ReflectiveOperationException("Failed to invoke static method $methodName from $owner", e))
    }

    /**
     * Instantiate a class using the ctor matching the given params
     */
    @JvmStatic
    public fun <T> instantiate(cls: Class<T>, vararg params: Any): Result<T> = try {
        val classes = Array<Class<*>>(params.size) { params[it].javaClass }
        Result.success(cls.getDeclaredConstructor(*classes).setAccessible().newInstance(*params) as T)
    } catch (e: Throwable) {
        Result.failure(ReflectiveOperationException("Failed to instantiate $cls", e))
    }

    /**
     * Instantiate a class using the no-args ctor
     * If allocateAnyway is true and there is no no-args ctor it will be allocated using the unsafe
     */
    @JvmStatic
    // the instance was created from Class<T>
    @Suppress("UNCHECKED_CAST")
    public fun <T> instantiate(cls: Class<T>, allocateAnyway: Boolean): Result<T> = try {
        Result.success(cls.getDeclaredConstructor().setAccessible().newInstance() as T)
    } catch (e: Throwable) {
        if (!allocateAnyway) {
            Result.failure(ReflectiveOperationException("Failed to instantiate $cls", e))
        } else try {
            Result.success(theUnsafe.allocateInstance(cls) as T)
        } catch (ee: Exception) {
            Result.failure(ReflectiveOperationException("Failed to Unsafe allocate $cls", ee.initCause(e)))
        }
    }


    // reflection only hands out Object
    @Suppress("UNCHECKED_CAST")
    @JvmStatic
    public fun <T> invokeCatching(mh: MethodHandle, vararg args: Any?): Result<T> = try {
        Result.success(mh.invokeWithArguments(*args) as T)
    } catch (e: Throwable) {
        Result.failure(ReflectiveOperationException("Failed to invoke method handle $mh", e))
    }

    /**
     * Like [invokeCatching], but without any argument or return type conversions. Since [args] are untyped, [mh] must be
     * of the all-`Object` [generic type][MethodType.genericMethodType] for their count.
     */
    // reflection only hands out Object
    @Suppress("UNCHECKED_CAST")
    @JvmStatic
    public fun <T> invokeExactCatching(mh: MethodHandle, vararg args: Any?): Result<T> = try {
        val callSite = MethodType.genericMethodType(args.size)
        if (mh.type() != callSite) throw WrongMethodTypeException("handle's method type ${mh.type()} but found $callSite")
        Result.success(mh.invokeWithArguments(*args) as T)
    } catch (e: Throwable) {
        Result.failure(ReflectiveOperationException("Failed to invoke exact method handle $mh", e))
    }

    private val accessibleSetter = trustedLookup.findSetter(AccessibleObject::class.java, "override", Boolean::class.java)

    /**
     * are you tired of **cringe** access checks ruining your reflection fun
     * well this method is for you
     */
    // isAccessible is the only check that works for static members too
    @Suppress("DEPRECATION")
    @JvmStatic
    public fun <T : AccessibleObject> T.setAccessible(): T = try {
        accessibleSetter.invoke(this, true)
        require(isAccessible) { "Failed to set accessible for $this" }
        this
    } catch (e: Throwable) {
        LOGGER.debug("Failed to make {} accessible", this, e)
        this
    }

    /**
     * remove the filters that normally prevent you from reflectively accessing internal classes to the JVM
     * this operation is permanent
     *
     * # this is a very dangerous operation and should only be used in a controlled environment
     *
     * may also minorly increase performance of reflective get member operations
     */
    @JvmStatic
    @ApiStatus.Experimental
    public fun removeReflectionFilters(): Boolean {
        return try {
            val cls = Class.forName("jdk.internal.reflect.Reflection")
            trustedLookup.findStaticSetter(cls, "fieldFilterMap", Map::class.java).invoke(null)
            trustedLookup.findStaticSetter(cls, "methodFilterMap", Map::class.java).invoke(null)
            true
        } catch (e: Throwable) {
            LOGGER.error("Failed to remove reflection filters", e)
            false
        }
    }


    private val gav: MethodHandle by lazy {
        trustedLookup.unreflectGetter(Proxy.getInvocationHandler(Deprecated::class.java.getAnnotation(Target::class.java)).javaClass.getDeclaredField("memberValues"))
    }

    /**
     * Return a map of all values attached to this annotation
     *
     * This method is considerably faster than reflection
     */
    // reflection only hands out Object
    @Suppress("UNCHECKED_CAST")
    @JvmStatic
    public fun getAnnotationValues(a: Annotation?): Result<Map<String, Any>> = try {
        Result.success(gav.invoke(Proxy.getInvocationHandler(a)) as Map<String, Any>)
    } catch (e: Throwable) {
        Result.failure(ReflectiveOperationException("Failed to get annotation values for $a", e))
    }

}
