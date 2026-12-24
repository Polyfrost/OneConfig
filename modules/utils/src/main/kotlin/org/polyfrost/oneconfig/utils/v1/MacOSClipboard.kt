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

import ca.weblite.objc.Client
import org.jetbrains.annotations.ApiStatus

/**
 * macOS clipboard via NSPasteboard
 *
 * Loaded only on macOS through [ClipboardHelper]
 */
@ApiStatus.Internal
public object MacOSClipboard {

    private const val PLAIN_TEXT_TYPE = "public.utf8-plain-text"

    @JvmStatic
    public fun getString(): String? {
        val client = Client.getInstance()
        val pasteboard = client.sendProxy("NSPasteboard", "generalPasteboard")
        return pasteboard.sendString("stringForType:", PLAIN_TEXT_TYPE)
    }

    @JvmStatic
    public fun setString(value: String): Boolean {
        val client = Client.getInstance()
        val pasteboard = client.sendProxy("NSPasteboard", "generalPasteboard")
        pasteboard.send("clearContents")
        return pasteboard.sendBoolean("setString:forType:", value, PLAIN_TEXT_TYPE)
    }

    @JvmStatic
    public fun copyImageFromPath(path: String): Boolean {
        val client = Client.getInstance()
        val url = client.sendProxy("NSURL", "fileURLWithPath:", path)
        var image = client.sendProxy("NSImage", "alloc")
        image = image.sendProxy("initWithContentsOfURL:", url)
        var array = client.sendProxy("NSArray", "array")
        array = array.sendProxy("arrayByAddingObject:", image)
        val pasteboard = client.sendProxy("NSPasteboard", "generalPasteboard")
        pasteboard.send("clearContents")
        return pasteboard.sendBoolean("writeObjects:", array)
    }

    @JvmStatic
    public fun clear(): Boolean {
        val client = Client.getInstance()
        val pasteboard = client.sendProxy("NSPasteboard", "generalPasteboard")
        pasteboard.send("clearContents")
        return true
    }
}
