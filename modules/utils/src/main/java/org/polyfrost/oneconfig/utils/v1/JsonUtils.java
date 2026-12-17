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

package org.polyfrost.oneconfig.utils.v1;

import com.google.gson.JsonElement;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import com.google.gson.JsonSyntaxException;
import com.google.gson.internal.Streams;
import com.google.gson.stream.JsonReader;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.StringReader;
import java.util.function.Consumer;

public final class JsonUtils {
    /**
     * @deprecated The json parser by default accepts non-json compliant formats
     * <p>
     * This allows invalid json to be parsed and may cause undesired behaviour
     */
    @Deprecated
    public static final JsonParser PARSER = new JsonParser();

    private JsonUtils() {
    }

    @NotNull
    public static JsonElement parse(@NotNull String json) throws JsonSyntaxException {
        return Streams.parse(new JsonReader(new StringReader(json)));
    }

    @Nullable
    public static JsonElement parseOrNull(@Nullable String json) {
        if (json == null) return null;
        try {
            return parse(json);
        } catch (JsonParseException e) {
            return null;
        }
    }

    public static void parse(@Nullable String json, Consumer<@NotNull JsonElement> action) {
        JsonElement res = parseOrNull(json);
        if (res != null) action.accept(res);
    }

    @Nullable
    public static JsonElement parseFromUrl(String url) {
        return parseOrNull(NetworkUtils.getString(url));
    }

    public static void parseFromUrl(String url, Consumer<@NotNull JsonElement> action) {
        JsonElement res = parseFromUrl(url);
        if (res != null) action.accept(res);
    }

    // the result goes to the callback, so the future is not needed
    @SuppressWarnings("FutureReturnValueIgnored")
    public static void parseFromUrlAsync(String url, Consumer<@NotNull JsonElement> action) {
        Multithreading.submit(() -> parseFromUrl(url, action));
    }
}
