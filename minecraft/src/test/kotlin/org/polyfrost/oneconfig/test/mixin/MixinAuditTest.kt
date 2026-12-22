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

package org.polyfrost.oneconfig.test.mixin

import java.util.TreeSet
import net.minecraft.server.Bootstrap
import org.junit.jupiter.api.Assertions.fail
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.Test
import org.polyfrost.oneconfig.test.mixin.MixinAuditErrorCollector.Failure
import org.spongepowered.asm.mixin.MixinEnvironment
import org.spongepowered.asm.mixin.Mixins
import org.spongepowered.asm.mixin.transformer.IMixinTransformer
import org.spongepowered.asm.service.IClassProvider
import org.spongepowered.asm.service.MixinService

import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertInstanceOf
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Assertions.assertTrue

//? if > 1.8.9 {
import net.minecraft.SharedConstants

//?}

class MixinAuditTest {

    private enum class LoadResult {
        TRANSFORMED,
        ABSENT,
        ERRORED
    }

    @Test
    fun auditMixins() {
        val environment = MixinEnvironment.getCurrentEnvironment()

        assertInstanceOf(IMixinTransformer::class.java, environment.activeTransformer,
            "No active mixin transformer - Fabric Loader did not boot properly")

        val provider = classProvider()
        val declared = MixinTargetScanner.scan(MOD_ID, MixinAuditTest::class.java.classLoader, provider)

        println("[mixin-audit] configs           : " + declared.configNames.joinToString())
        println("[mixin-audit] mixins declared   : " + declared.mixinClasses.size)
        println("[mixin-audit] mixins missing    : " + declared.missingMixinClasses.size)
        println("[mixin-audit] mixins untargeted : " + declared.untargetedMixins.size)
        println("[mixin-audit] targets declared  : " + declared.targets.size)
        for (untargeted in declared.untargetedMixins) {
            println("[mixin-audit]   untargeted: " + untargeted)
        }

        assertFalse(declared.mixinClasses.isEmpty(), "OneConfig's mixin configs declared no mixins at all")
        assertFalse(declared.targets.isEmpty(), "OneConfig's mixins declared no targets at all")

        val absent = TreeSet<String>()
        var transformed = 0
        for (target in declared.targets) {
            when (load(target, provider)) {
                LoadResult.TRANSFORMED -> transformed++
                LoadResult.ABSENT -> absent.add(target)
                LoadResult.ERRORED -> {} // already recorded under CLASSLOAD_PHASE
            }
        }

        println("[mixin-audit] transformed       : " + transformed)
        println("[mixin-audit] skipped (absent)  : " + absent.size)
        for (target in absent) {
            println("[mixin-audit]   - " + target)
        }

        for (missing in declared.missingMixinClasses) {
            MixinAuditErrorCollector.record("PREPARE", OWN_CONFIG_PREFIX, missing, null,
                ClassNotFoundException("Declared mixin class is not on the classpath"))
        }
        val own = ArrayList<Failure>()
        var foreign = 0
        for (failure in MixinAuditErrorCollector.failures()) {
            if (failure.configName()?.startsWith(OWN_CONFIG_PREFIX) == true) {
                own.add(failure)
            } else {
                foreign++
            }
        }

        val fatal = own.filter { it.phase() != CLASSLOAD_PHASE }
        for (failure in own) {
            if (CLASSLOAD_PHASE == failure.phase()) {
                println("[mixin-audit] non-fatal class-load problem:\n" + failure.render())
            }
        }
        if (fatal.isEmpty()) {
            assertTrue(transformed > 0, "No declared target could be loaded")
            return
        }

        val report = StringBuilder()
        report.append(fatal.size).append(" OneConfig mixin(s) failed on this version:\n\n")
        var index = 1
        for (failure in fatal) {
            report.append('[').append(index++).append("]\n").append(failure.render()).append('\n')
        }
        if (foreign > 0) {
            report.append("(").append(foreign)
                .append(" further failure(s) from third-party mixin configs were ignored.)\n")
        }
        fail<Any>(report.toString())
    }

    companion object {

        private const val MOD_ID = "oneconfig"

        private const val OWN_CONFIG_PREFIX = "mixins.oneconfigv1"

        private const val CLASSLOAD_PHASE = "<classload>"

        @BeforeAll
        @JvmStatic
        fun setUpEnvironment() {
            MixinAuditErrorCollector.reset()

            val collectorName = MixinAuditErrorCollector::class.java.name
            Mixins.registerErrorHandlerClass(collectorName)

            val resolved = try {
                classProvider().findClass(collectorName, false)
            } catch (e: ClassNotFoundException) {
                throw AssertionError("Mixin's class provider cannot see " + collectorName +
                    ", the error handler would never record anything", e)
            }
            assertSame(MixinAuditErrorCollector::class.java, resolved,
                "Error handler resolved to a different class than the test uses, failures would go unrecorded")

            try {
                //? if > 1.8.9
                SharedConstants.tryDetectVersion()
                Bootstrap.bootStrap()
            } catch (t: Throwable) {
                println("[mixin-audit] Minecraft bootstrap did not complete, continuing anyway:")
                println(t.stackTraceToString())
            }
        }

        private fun classProvider(): IClassProvider = MixinService.getService().classProvider

        private fun load(binaryName: String, provider: IClassProvider): LoadResult {
            try {
                provider.findClass(binaryName, false)
                return LoadResult.TRANSFORMED
            } catch (_: ClassNotFoundException) {
                return LoadResult.ABSENT
            } catch (_: NoClassDefFoundError) {
                return LoadResult.ABSENT
            } catch (t: Throwable) {
                MixinAuditErrorCollector.record(CLASSLOAD_PHASE, OWN_CONFIG_PREFIX, "<unknown>", binaryName, t)
                return LoadResult.ERRORED
            }
        }
    }
}
