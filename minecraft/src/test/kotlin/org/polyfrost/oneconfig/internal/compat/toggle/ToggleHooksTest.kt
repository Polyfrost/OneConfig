package org.polyfrost.oneconfig.internal.compat.toggle

import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.spongepowered.asm.mixin.injection.At
import org.spongepowered.asm.mixin.injection.Inject
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable

// the nested classes are only read as bytecode by ToggleHooks
@Suppress("EmptyFunctionBlock", "FunctionOnlyReturningConstant", "UnusedParameter", "UnusedPrivateFunction")
class ToggleHooksTest {

    @Test
    fun everyListedMixinExists() {
        for (mixin in ToggleHooks.mixins()) {
            val path = "org/polyfrost/oneconfig/internal/mixin/" + mixin.replace('.', '/') + ".class"
            assertNotNull(ToggleHooks::class.java.classLoader.getResource(path), mixin)
        }
    }

    @Test
    fun hooksThatMatchOrFindNothingFit() {
        assertTrue(ToggleHooks.fits(Target::class.java.name, Fitting::class.java.name))
        assertTrue(ToggleHooks.fits(Target::class.java.name, FindsNothing::class.java.name))
    }

    @Test
    fun hooksOfTheWrongShapeDoNotFit() {
        assertFalse(ToggleHooks.fits(Target::class.java.name, InstanceOntoStatic::class.java.name))
        assertFalse(ToggleHooks.fits(Target::class.java.name, WrongReturnType::class.java.name))
        assertFalse(ToggleHooks.fits(Target::class.java.name, ReturnsNothing::class.java.name))
    }

    @Test
    fun oneBadHookTakesItsWholeMixinDown() {
        assertFalse(ToggleHooks.fits(Target::class.java.name, OneOfTwoFits::class.java.name))
    }

    class Target {

        fun tick() {
        }

        companion object {
            @JvmStatic
            fun isEnabled(): Boolean = true
        }
    }

    class Fitting {

        @Inject(method = ["tick", "update"], at = [At("HEAD")], require = 0)
        private fun tick(ci: CallbackInfo) {
        }

        private companion object {
            @Inject(method = ["isEnabled"], at = [At("HEAD")], require = 0)
            @JvmStatic
            private fun enabled(cir: CallbackInfoReturnable<Boolean>) {
            }
        }
    }

    class FindsNothing {
        @Inject(method = ["renamed"], at = [At("HEAD")], require = 0)
        private fun renamed(ci: CallbackInfo) {
        }
    }

    class InstanceOntoStatic {
        @Inject(method = ["isEnabled"], at = [At("HEAD")], require = 0)
        private fun enabled(cir: CallbackInfoReturnable<Boolean>) {
        }
    }

    object WrongReturnType {
        @Inject(method = ["isEnabled"], at = [At("HEAD")], require = 0)
        @JvmStatic
        private fun enabled(cir: CallbackInfoReturnable<Float>) {
        }
    }

    class ReturnsNothing {
        @Inject(method = ["tick"], at = [At("HEAD")], require = 0)
        private fun tick(cir: CallbackInfoReturnable<Boolean>) {
        }
    }

    class OneOfTwoFits {
        @Inject(method = ["tick"], at = [At("HEAD")], require = 0)
        private fun tick(ci: CallbackInfo) {
        }

        @Inject(method = ["isEnabled"], at = [At("HEAD")], require = 0)
        private fun enabled(cir: CallbackInfoReturnable<Boolean>) {
        }
    }
}
