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

package org.polyfrost.oneconfig.internal;

import java.io.InputStream;
import java.util.List;
import java.util.Set;
import org.apache.logging.log4j.LogManager;
import org.jspecify.annotations.Nullable;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodNode;
import org.polyfrost.oneconfig.internal.compat.toggle.ToggleHooks;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;
import org.spongepowered.asm.util.Annotations;

public class OneConfigMixinInit implements IMixinConfigPlugin {

    @Override
    public void onLoad(String mixinPackage) {
    }

    @Override
    @Nullable
    public String getRefMapperConfig() {
        return null;
    }

    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        // resolving a target that is not installed logs a warning even for @Pseudo
        if (!exists(targetClassName) && isPseudo(mixinClassName)) return false;
        return !ToggleHooks.isToggleMixin(mixinClassName) || ToggleHooks.fits(targetClassName, mixinClassName);
    }

    @Override
    public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {
    }

    // Fletching Table registers every other mixin; which FancyStatusBars mixin fits depends on the installed Skyblocker
    @Override
    @Nullable
    public List<String> getMixins() {
        //? if skyblocker_compat {
        /*Boolean skyblockerSingleton = declaresStaticMethod("de.hysky.skyblocker.skyblock.fancybars.FancyStatusBars", "initStatic");
        if (skyblockerSingleton != null) {
            return List.of(skyblockerSingleton
                    ? "compat.skyblocker.Mixin_SkyblockerFancyStatusBarsInstance"
                    : "compat.skyblocker.Mixin_SkyblockerFancyStatusBarsStatic");
        }
        *///? }
        return null;
    }

    private static boolean exists(String className) {
        return OneConfigMixinInit.class.getClassLoader().getResource(className.replace('.', '/') + ".class") != null;
    }

    private static boolean isPseudo(String mixinClassName) {
        try (InputStream in = OneConfigMixinInit.class.getClassLoader()
                .getResourceAsStream(mixinClassName.replace('.', '/') + ".class")) {
            if (in == null) return false;
            ClassNode node = new ClassNode();
            new ClassReader(in).accept(node, ClassReader.SKIP_CODE | ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
            return Annotations.getInvisible(node, Pseudo.class) != null;
        } catch (Throwable t) {
            return false;
        }
    }

    //? if skyblocker_compat {
    /*@Nullable
    private static Boolean declaresStaticMethod(String className, String methodName) {
        try (InputStream in = OneConfigMixinInit.class.getClassLoader()
                .getResourceAsStream(className.replace('.', '/') + ".class")) {
            if (in == null) return null;
            ClassNode node = new ClassNode();
            new ClassReader(in).accept(node, ClassReader.SKIP_CODE | ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
            for (MethodNode method : node.methods) {
                if (method.name.equals(methodName) && (method.access & Opcodes.ACC_STATIC) != 0) return Boolean.TRUE;
            }
            return Boolean.FALSE;
        } catch (Throwable t) {
            LogManager.getLogger(OneConfigMixinInit.class)
                    .warn("could not read {} to pick a mixin shape, skipping the mixins that depend on it", className, t);
            return null;
        }
    }
    *///?}

    @Override
    public void preApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
    }

    @Override
    public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
    }

}
