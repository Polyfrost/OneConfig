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

package org.polyfrost.oneconfig.api.platform.v1.internal

import net.minecraft.ChatFormatting
import net.minecraft.client.resources.language.I18n
import net.minecraft.network.chat.Component
import net.minecraft.network.chat.FormattedText
import net.minecraft.util.FormattedCharSequence
import org.polyfrost.oneconfig.api.platform.v1.I18nPlatform
import org.polyfrost.oneconfig.api.platform.v1.Platform
import org.polyfrost.oneconfig.internal.ComponentUtil

//? if >= 26.2 {
import net.minecraft.locale.Language

//?}

open class I18nPlatformImpl : I18nPlatform {
    @Suppress("UNCHECKED_CAST") // Minecraft prints a missing argument as "null"
    override fun translate(key: String, fallback: String?, vararg args: Any?): Any = Component.translatableWithFallback(key, fallback, *(args as Array<out Any>))

    @Suppress("UNCHECKED_CAST") // Minecraft prints a missing argument as "null"
    override fun translateString(key: String, vararg args: Any?): String {
        //~ if = 1.8.9 'I18n.get(' -> 'L10n.get('
        return I18n.get(key, *(args as Array<out Any>))
    }

    override fun hasTranslation(key: String): Boolean {
        //? if >= 26.2 {
        return Language.getInstance().has(key)
        //?} elif > 1.8.9 {
        /*return I18n.exists(key)
        *///?} else
        //return L10n.has(key)
    }

    override fun getUnformattedText(component: Any?): String {
        val s = when (component) {
            is Component -> component.string

            is FormattedText -> {
                val componentUtil = ComponentUtil.toStringFormattedTextContentConsumer()
                //~ if >= 26.4 '.visit(' -> '.visitUnbounded('
                component.visitUnbounded(componentUtil.first)
                componentUtil.second.invoke()
            }

            is FormattedCharSequence -> {
                val componentUtil = ComponentUtil.toComponentCharSink()
                component.accept(componentUtil.first)
                componentUtil.second.invoke().string
            }

            is net.kyori.adventure.text.Component -> Platform.compatibility().resolveComponent(component)

            else -> component?.toString()
        }
        return ChatFormatting.stripFormatting(s).orEmpty()
    }
}
