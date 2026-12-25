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

package org.polyfrost.oneconfig.api.config.v1.collect.impl

import org.apache.logging.log4j.LogManager
import org.apache.logging.log4j.Logger
import org.polyfrost.oneconfig.api.config.v1.Tree
import org.polyfrost.oneconfig.api.config.v1.collect.PropertyCollector
import java.lang.reflect.Field
import java.lang.reflect.Method

public abstract class ReflectiveCollector public constructor(@JvmField protected val maxDepth: Int) : PropertyCollector {

    override fun collect(src: Any): Tree? {
        val b = Tree.tree()
        handle(b, src, 0)
        return b
    }

    protected abstract fun handleField(f: Field, src: Any, tree: Tree)

    protected abstract fun handleMethod(m: Method, src: Any, tree: Tree)

    protected abstract fun handleInnerClass(c: Class<*>, src: Any, depth: Int, tree: Tree)

    public open fun handle(tree: Tree?, src: Any?, depth: Int) {
        if (tree == null) {
            LOGGER.error("Failed to collect properties from object {} as the tree was null", src)
            return
        }
        if (src == null) {
            LOGGER.error("Failed to collect properties for {} as the object was null", tree.id)
            return
        }
        val cls = src.javaClass
        for (f in cls.declaredFields) {
            handleField(f, src, tree)
        }
        for (m in cls.declaredMethods) {
            handleMethod(m, src, tree)
        }
        var superClass: Class<*>? = cls.superclass
        while (superClass != null && superClass !== Any::class.java) {
            for (f in superClass.declaredFields) {
                handleField(f, src, tree)
            }
            for (m in superClass.declaredMethods) {
                handleMethod(m, src, tree)
            }
            superClass = superClass.superclass
        }
        for (sub in if (depth >= maxDepth) cls.declaredClasses else DeclarationOrder.sort(cls.declaredClasses)) {
            if (depth >= maxDepth) {
                LOGGER.warn("Reached max depth for tree {} ignoring further subclasses!", tree.id)
                return
            }
            handleInnerClass(sub, src, depth + 1, tree)
        }
    }

    public companion object {
        @JvmField protected val LOGGER: Logger = LogManager.getLogger("OneConfig/Config")
    }
}
