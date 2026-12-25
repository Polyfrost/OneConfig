package org.polyfrost.oneconfig.internal.compat

import net.fabricmc.loader.api.ModContainer
import net.fabricmc.loader.api.metadata.ModMetadata
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.polyfrost.oneconfig.api.config.v1.Config
import java.lang.reflect.Proxy

class ConfigEntrypointsTest {

    @Test
    fun depthIsTheOutermostConstructorFrame() {
        val frames: Array<StackTraceElement> = arrayOf(LISTENER, SUBMIT, init(Config::class.java), init(Base::class.java), ENTRYPOINT, BOTTOM)
        // counted from the bottom, so the frame of Base.<init> sits two above it
        assertEquals(2, ConfigEntrypoints.constructorDepth(Base::class.java, frames))
    }

    @Test
    fun depthFollowsTheWholeConstructorChain() {
        val frames: Array<StackTraceElement> = arrayOf(LISTENER, SUBMIT, init(Config::class.java), init(Base::class.java), init(Derived::class.java), ENTRYPOINT, BOTTOM)
        assertEquals(2, ConfigEntrypoints.constructorDepth(Derived::class.java, frames))
    }

    @Test
    fun delegatingConstructorsCountAsOneConstruction() {
        val frames: Array<StackTraceElement> = arrayOf(LISTENER, SUBMIT, init(Config::class.java), init(Base::class.java), init(Base::class.java), ENTRYPOINT, BOTTOM)
        assertEquals(2, ConfigEntrypoints.constructorDepth(Base::class.java, frames))
    }

    @Test
    fun anInstanceBuiltInsideAnotherConstructorGetsItsOwnDepth() {
        val frames: Array<StackTraceElement> = arrayOf(LISTENER, SUBMIT, init(Config::class.java), init(Base::class.java), HELPER, init(Derived::class.java), ENTRYPOINT, BOTTOM)
        assertEquals(4, ConfigEntrypoints.constructorDepth(Base::class.java, frames))
    }

    @Test
    fun notBeingConstructedHasNoDepth() {
        val frames: Array<StackTraceElement> = arrayOf(LISTENER, SUBMIT, ENTRYPOINT, BOTTOM)
        assertEquals(-1, ConfigEntrypoints.constructorDepth(Base::class.java, frames))
    }

    @Test
    fun anExceptionFromTheConstructorAtThatDepthFailsIt() {
        val t = thrown(HELPER, init(Base::class.java), ENTRYPOINT, BOTTOM)
        assertTrue(ConfigEntrypoints.constructorFailed(t, Base::class.java, at(2, ENTRYPOINT)))
    }

    @Test
    fun anExceptionAfterTheConstructorReturnedDoesNotFailIt() {
        val t = thrown(HELPER, ENTRYPOINT, BOTTOM)
        assertFalse(ConfigEntrypoints.constructorFailed(t, Base::class.java, at(2, ENTRYPOINT)))
    }

    @Test
    fun anotherInstanceFailingAtADifferentDepthDoesNotFailThisOne() {
        // the failing Base is built from a helper, one frame further from the bottom than the one recorded
        val t = thrown(init(Base::class.java), HELPER, ENTRYPOINT, BOTTOM)
        assertFalse(ConfigEntrypoints.constructorFailed(t, Base::class.java, at(1, ENTRYPOINT)))
        assertTrue(ConfigEntrypoints.constructorFailed(t, Base::class.java, at(3, HELPER)))
    }

    @Test
    fun wrappedCausesAreChecked() {
        val cause = thrown(HELPER, init(Base::class.java), ENTRYPOINT, BOTTOM)
        val wrapper = ExceptionInInitializerError(cause)
        wrapper.stackTrace = arrayOf(ENTRYPOINT, BOTTOM)
        assertTrue(ConfigEntrypoints.constructorFailed(wrapper, Base::class.java, at(2, ENTRYPOINT)))
    }

    @Test
    fun anEmptyStackTraceDoesNotFailIt() {
        assertFalse(ConfigEntrypoints.constructorFailed(thrown(), Base::class.java, at(2, ENTRYPOINT)))
    }

    @Test
    fun theConstructionRecordsTheCallerOfTheOutermostConstructor() {
        val frames: Array<StackTraceElement> = arrayOf(LISTENER, SUBMIT, init(Config::class.java), init(Base::class.java), ENTRYPOINT, BOTTOM)
        assertEquals(at(2, ENTRYPOINT), ConfigEntrypoints.construction(Base::class.java, frames))
    }

    @Test
    fun aConstructionAtTheBottomOfTheStackHasNoCaller() {
        val frames: Array<StackTraceElement> = arrayOf(LISTENER, SUBMIT, init(Config::class.java), init(Base::class.java))
        assertEquals(at(0, null), ConfigEntrypoints.construction(Base::class.java, frames))
    }

    @Test
    fun notBeingConstructedHasNoConstruction() {
        assertNull(ConfigEntrypoints.construction(Base::class.java, arrayOf(LISTENER, SUBMIT, ENTRYPOINT, BOTTOM)))
    }

    @Test
    fun anotherInstanceFailingFromAnotherLineAtTheSameDepthDoesNotFailThisOne() {
        // the next instance threw before it reached Config, so this one was never replaced in the map
        val t = thrown(HELPER, init(Base::class.java), line(ENTRYPOINT, 11), BOTTOM)
        assertFalse(ConfigEntrypoints.constructorFailed(t, Base::class.java, at(2, line(ENTRYPOINT, 10))))
        assertTrue(ConfigEntrypoints.constructorFailed(t, Base::class.java, at(2, line(ENTRYPOINT, 11))))
    }

    @Test
    fun aTraceMissingItsBottomFramesIsCountedFromRegister() {
        val submitted: Array<StackTraceElement> = arrayOf(LISTENER, SUBMIT, init(Config::class.java), init(Base::class.java), ENTRYPOINT, REGISTER, HELPER, BOTTOM)
        val construction = requireNotNull(ConfigEntrypoints.construction(Base::class.java, submitted))
        assertEquals(ConfigEntrypoints.Construction(2, ENTRYPOINT, true), construction)
        // the JVM dropped the bottom of this trace, so it ends earlier than the one recorded
        val t = thrown(HELPER, HELPER, init(Base::class.java), ENTRYPOINT, REGISTER)
        assertTrue(ConfigEntrypoints.constructorFailed(t, Base::class.java, construction))
    }

    @Test
    fun aTraceCutOffAboveRegisterIsNotLinedUp() {
        val construction = ConfigEntrypoints.Construction(2, ENTRYPOINT, true)
        // a StackOverflowError keeps only the top of the stack, so register() and everything below is gone
        val t = thrown(init(Base::class.java), ENTRYPOINT, HELPER)
        assertFalse(ConfigEntrypoints.constructorFailed(t, Base::class.java, construction))
    }

    @Test
    fun aModNestedInACopyGoesByTheModItStandsInFor() {
        val parent = mod("parent_live1", mod("kid_live1", mod("lib")))
        val copies = mapOf("parent_live1" to "parent", "kid_live1" to "kid")
        assertEquals(mapOf("kid" to "parent", "lib" to "parent"), ConfigEntrypoints.nestedIds(mapOf("parent" to parent), copies))
    }

    @Test
    fun aNestedCopyWithAnEntrypointOfItsOwnStaysItsOwnProvider() {
        val kid = mod("kid_live1")
        val providers = mapOf("parent" to mod("parent_live1", kid), "kid" to kid)
        val copies = mapOf("parent_live1" to "parent", "kid_live1" to "kid")
        assertEquals(emptyMap<String, String>(), ConfigEntrypoints.nestedIds(providers, copies))
    }

    // never constructed, only their class hierarchy is read
    open class Base : Config("base", "Base", Category.OTHER)

    class Derived : Base()

    private companion object {
        private val LISTENER = frame(ConfigEntrypoints::class.java, "onConfigSubmitted")
        private val SUBMIT = frame(Any::class.java, "submitForInitialization")
        private val ENTRYPOINT = frame(Any::class.java, "registerConfigs")
        private val BOTTOM = frame(Thread::class.java, "run")
        private val HELPER = frame(Any::class.java, "helper")
        private val REGISTER = frame(ConfigEntrypoints::class.java, "register")

        private fun mod(id: String, vararg nested: ModContainer): ModContainer {
            val metadata = stub(ModMetadata::class.java, mapOf("getId" to id))
            return stub(ModContainer::class.java, mapOf("getMetadata" to metadata, "getContainedMods" to nested.toList()))
        }

        // answers the named methods and throws for any other
        private fun <T> stub(type: Class<T>, answers: Map<String, Any>): T = type.cast(Proxy.newProxyInstance(type.classLoader, arrayOf<Class<*>>(type)) { _, method, _ ->
            if (!answers.containsKey(method.name)) throw UnsupportedOperationException(method.name)
            answers[method.name]
        })

        private fun thrown(vararg frames: StackTraceElement): Throwable {
            val t = RuntimeException("test")
            t.stackTrace = frames
            return t
        }

        private fun at(depth: Int, caller: StackTraceElement?): ConfigEntrypoints.Construction = ConfigEntrypoints.Construction(depth, caller)

        private fun line(frame: StackTraceElement, line: Int): StackTraceElement = StackTraceElement(frame.className, frame.methodName, "Test.java", line)

        private fun init(type: Class<*>): StackTraceElement = frame(type, "<init>")

        private fun frame(type: Class<*>, method: String): StackTraceElement = StackTraceElement(type.name, method, null, -1)
    }
}
