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

package org.polyfrost.oneconfig.api.config.v1.serialize.adapter

import org.polyfrost.oneconfig.api.config.v1.serialize.ObjectSerializer

/**
 * The Config API is equipped with an automatic deserializer (see [ObjectSerializer.serialize])
 *
 * It is not perfect and may produce ugly looking results
 * For this reason the Adapter API exists where you can create your own custom serializer for an object into a map of "simple" objects and string keys
 *
 * @param Type   the type of this adapter
 * @param Output the output type of this adapter used to avoid unsafe casts for prettier code
 * @see Adapter.serialize
 */
public abstract class Adapter<Type, Output> {
    /**
     * Deserialize your object
     *
     * The form will be identical to what you made in the [serialize] method
     *
     * @param in the object (same as deserialize) to create your object from
     * @return the complete object
     */
    public abstract fun deserialize(`in`: Output): Type

    /**
     * Convert the given object into a serializable form
     *
     * The following types can be returned by this method and nothing more
     *
     *     - Primitive wrappers (any [Number] or [Character] or [Boolean])
     *     - A [String] literal or any class implementing [CharSequence]
     *     - An [Enum]
     *     - An array of the above types including primitives such as `byte[]` and `int[]`
     *     - A [List] of the above types
     *     - A [Map]`<`[String]`, `[Object]`>` of the above types mapped to Strings which are used as keys Note that 'class' and 'value' are reserved keys and cannot be used
     *     - Lists containing lists or maps containing maps (or lists) are also supported
     *
     *
     * @param in the object to serialize
     */
    public abstract fun serialize(`in`: Type): Output

    /**
     * Due to Java type erasure this method is used to get the type of the adapter
     * This is used internally to get what type adapter to use
     */
    public abstract fun getTargetClass(): Class<Type>

    /**
     * Due to Java type erasure this method is used to get the type of the adapter
     * This is used internally to get what type adapter to use
     */
    public abstract fun getOutputClass(): Class<Output>

    final override fun equals(other: Any?): Boolean {
        if (other is Adapter<*, *>) {
            return other.getTargetClass() === this.getTargetClass()
        }
        return false
    }

    final override fun hashCode(): Int = getTargetClass().hashCode()
}
