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

package org.polyfrost.oneconfig.api.config.v1.serialize.impl

import com.electronwill.nightconfig.core.Config

/** NaN and infinity, which JSON can't hold. */
internal object NonFiniteNumbers {
    fun isIn(value: Any?): Boolean = when (value) {
        is Float -> !value.isFinite()
        is Double -> !value.isFinite()
        is FloatArray -> value.any { !it.isFinite() }
        is DoubleArray -> value.any { !it.isFinite() }
        is Array<*> -> value.any(::isIn)
        is Collection<*> -> value.any(::isIn)
        is Config -> value.entrySet().any { isIn(it.getRawValue<Any>()) }
        else -> false
    }

    /** Removes the fields of objects that hold one. Returns false if [value] still has one and can't be stored. */
    fun removeFrom(value: Any?): Boolean = when (value) {
        is Config -> {
            val broken = value.entrySet().filter { !removeFrom(it.getRawValue<Any>()) }.map { it.key }
            for (key in broken) value.remove<Any?>(listOf(key))
            true
        }
        is Collection<*> -> value.all(::removeFrom)
        else -> !isIn(value)
    }
}
