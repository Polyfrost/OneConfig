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

import com.google.gson.JsonElement
import com.google.gson.JsonParseException
import com.google.gson.JsonParser
import com.google.gson.JsonSyntaxException
import com.google.gson.internal.Streams
import com.google.gson.stream.JsonReader
import java.io.StringReader
import java.util.function.Consumer

public object JsonUtils {
    @Deprecated("The parser accepts invalid JSON, use parse instead")
    @JvmField public val PARSER: JsonParser = JsonParser()

    @Throws(JsonSyntaxException::class)
    @JvmStatic
    public fun parse(json: String): JsonElement = Streams.parse(JsonReader(StringReader(json)))

    @JvmStatic
    public fun parseOrNull(json: String?): JsonElement? {
        if (json == null) return null
        try {
            return parse(json)
        } catch (_: JsonParseException) {
            return null
        }
    }

    @JvmStatic
    public fun parse(json: String?, action: Consumer<JsonElement>) {
        val res = parseOrNull(json)
        if (res != null) action.accept(res)
    }

    @JvmStatic
    public fun parseFromUrl(url: String): JsonElement? = parseOrNull(NetworkUtils.getString(url))

    @JvmStatic
    public fun parseFromUrl(url: String, action: Consumer<JsonElement>) {
        val res = parseFromUrl(url)
        if (res != null) action.accept(res)
    }

    @JvmStatic
    public fun parseFromUrlAsync(url: String, action: Consumer<JsonElement>) {
        Multithreading.submit { parseFromUrl(url, action) }
    }
}
