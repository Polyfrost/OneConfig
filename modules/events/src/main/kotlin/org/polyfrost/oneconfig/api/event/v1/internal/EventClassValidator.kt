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

package org.polyfrost.oneconfig.api.event.v1.internal

import org.jetbrains.annotations.ApiStatus
import org.polyfrost.oneconfig.api.event.v1.events.Event
import java.lang.reflect.Modifier
import java.util.StringJoiner

/**
 * Validates that a class handlers are registered for is a concrete event type that can actually be posted.
 * Abstract parent types such as `TickEvent` are never posted directly, so handlers for them would
 * silently never fire.
 */
@ApiStatus.Internal
public object EventClassValidator {

    @JvmStatic
    public fun validate(cls: Class<*>) {
        val problem = describeProblem(cls)
        require(problem == null) { problem.orEmpty() }
    }

    @JvmStatic
    public fun describeProblem(cls: Class<*>?): String? {
        if (cls == null) {
            return "event class must not be null"
        }
        if (!Event::class.java.isAssignableFrom(cls)) {
            return cls.name + " does not implement Event"
        }
        if (!Modifier.isAbstract(cls.modifiers)) {
            return null
        }
        val subtypes = StringJoiner(", ")
        for (inner in cls.classes) {
            if (cls.isAssignableFrom(inner) && !Modifier.isAbstract(inner.modifiers)) {
                subtypes.add(cls.simpleName + '.' + inner.simpleName)
            }
        }
        val advice = if (subtypes.length() == 0) {
            "register for one of its concrete subtypes instead"
        } else {
            "register for one of its concrete subtypes instead: " + subtypes
        }
        return cls.name + " is abstract and never posted directly, so handlers for it would never be called; " + advice
    }
}
