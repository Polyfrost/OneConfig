package org.polyfrost.oneconfig.internal.legacy.chat

//? if = 1.8.9 {
/*import com.google.common.collect.Lists
import com.mojang.brigadier.Message
import java.net.URI
import java.util.Collections
import java.util.Date
import java.util.Optional
import java.util.UUID

import net.minecraft.resources.ResourceLocation
import net.kyori.adventure.text.format.TextColor
import net.kyori.adventure.text.format.TextDecoration

@JvmDefaultWithoutCompatibility
interface Component : Message, FormattedText, net.minecraft.network.chat.Component {
    override fun getStyle(): Style

    val contents: ComponentContents

    override fun getString(): String = super<FormattedText>.getString()

    fun asComponent(): net.kyori.adventure.text.Component {
        var result: net.kyori.adventure.text.Component = net.kyori.adventure.text.Component.empty()
        for (part in this.toFlatList()) {
            val style = part.getStyle()
            val adventureStyle = net.kyori.adventure.text.format.Style.style()
            val color = style.rgbColor
            if (color != null) {
                adventureStyle.color(TextColor.color(color))
            }
            adventureStyle.decoration(TextDecoration.BOLD, style.isBold())
            adventureStyle.decoration(TextDecoration.ITALIC, style.isItalic())
            adventureStyle.decoration(TextDecoration.UNDERLINED, style.isUnderlined())
            adventureStyle.decoration(TextDecoration.STRIKETHROUGH, style.isStrikethrough())
            adventureStyle.decoration(TextDecoration.OBFUSCATED, style.isObfuscated())
            if (style.getInsertion() != null) {
                adventureStyle.insertion(style.getInsertion())
            }
            result = result.append(net.kyori.adventure.text.Component.text(part.getString(), adventureStyle.build()))
        }
        return result
    }

    fun getString(limit: Int): String {
        val builder = StringBuilder()
        this.visit { contents ->
            val remaining = limit - builder.length
            if (remaining <= 0) {
                return@visit FormattedText.STOP_ITERATION
            } else {
                builder.append(if (contents.length <= remaining) contents else contents.substring(0, remaining))
                return@visit Optional.empty<Unit>()
            }
        }
        return builder.toString()
    }

    override fun getSiblings(): List<Component>

    fun tryCollapseToString(): String? = if (this.getSiblings().isEmpty() && this.getStyle().isEmpty()) (this.contents as? PlainTextContents)?.text() else null

    fun plainCopy(): MutableComponent = MutableComponent.create(this.contents)

    override fun copy(): MutableComponent = MutableComponent(this.contents, ArrayList<Component>(this.getSiblings()), this.getStyle())

    val visualOrderText: FormattedCharSequence

    override fun <T : Any> visit(output: FormattedText.StyledContentConsumer<T>, parentStyle: Style): Optional<T> {
        val selfStyle = this.getStyle().applyTo(parentStyle)
        val selfResult = this.contents.visit(output, selfStyle)
        if (selfResult.isPresent) {
            return selfResult
        } else {
            for (sibling in this.getSiblings()) {
                val result = sibling.visit(output, selfStyle)
                if (result.isPresent) {
                    return result
                }
            }

            return Optional.empty<T>()
        }
    }

    override fun <T : Any> visit(output: FormattedText.ContentConsumer<T>): Optional<T> {
        val selfResult = this.contents.visit(output)
        if (selfResult.isPresent) {
            return selfResult
        } else {
            for (sibling in this.getSiblings()) {
                val result = sibling.visit(output)
                if (result.isPresent) {
                    return result
                }
            }

            return Optional.empty<T>()
        }
    }

    fun toFlatList(): List<Component> = this.toFlatList(Style())

    fun toFlatList(rootStyle: Style): List<Component> {
        val result = Lists.newArrayList<Component>()
        this.visit({ style, contents ->
            if (contents.isNotEmpty()) {
                result.add(literal(contents).withStyle(style))
            }

            Optional.empty<Any?>()
        }, rootStyle)
        return result
    }

    operator fun contains(other: Component): Boolean {
        if (this == other) {
            return true
        } else {
            val flat = this.toFlatList()
            val otherFlat = other.toFlatList(this.getStyle())
            return Collections.indexOfSubList(flat, otherFlat) != -1
        }
    }

    companion object {

        @JvmStatic
        fun nullToEmpty(text: String?): Component = if (text != null) literal(text) else empty()

        @JvmStatic
        fun literal(text: String): MutableComponent = MutableComponent.create(PlainTextContents.create(text))

        // the loop skips the code after the section sign, and colors come first in ChatFormatting
        @JvmStatic
        fun fromLegacy(text: String): MutableComponent {
            if (text.indexOf(ChatFormatting.PREFIX_CODE) < 0) {
                return literal(text)
            }

            val result = empty()
            var style = Style.EMPTY
            var start = 0

            var i = 0
            while (i < text.length - 1) {
                val formatting = if (text[i] == ChatFormatting.PREFIX_CODE) ChatFormatting.getByCode(text[i + 1]) else null
                if (formatting == null) {
                    i++
                    continue
                }

                if (start < i) {
                    result.append(literal(text.substring(start, i)).setStyle(style))
                }

                if (formatting == ChatFormatting.RESET) {
                    style = Style.EMPTY
                } else if (formatting.ordinal <= ChatFormatting.WHITE.ordinal) {
                    // Legacy color codes reset decorations before applying the new color.
                    style = Style.EMPTY.applyFormat(formatting)
                } else {
                    style = style.applyFormat(formatting)
                }

                i++
                start = i + 1
                i++
            }

            if (start < text.length) {
                result.append(literal(text.substring(start)).setStyle(style))
            }

            return result
        }

        @JvmStatic
        fun translatable(key: String): MutableComponent = MutableComponent.create(TranslatableContents(key, null, TranslatableContents.NO_ARGS))

        @JvmStatic
        fun translatable(key: String, vararg args: Any?): MutableComponent = MutableComponent.create(TranslatableContents(key, null, args))

        @JvmStatic
        fun translatableEscape(key: String, vararg args: Any?): MutableComponent {
            val escaped = Array(args.size) {
                val arg = args[it]
                if (TranslatableContents.isAllowedPrimitiveArgument(arg) || arg is Component) arg else arg.toString()
            }

            return translatable(key, *escaped)
        }

        @JvmStatic
        fun translatableWithFallback(key: String, fallback: String?): MutableComponent = MutableComponent.create(TranslatableContents(key, fallback, TranslatableContents.NO_ARGS))

        @JvmStatic
        fun translatableWithFallback(key: String, fallback: String?, vararg args: Any?): MutableComponent = MutableComponent.create(TranslatableContents(key, fallback, args))

        @JvmStatic
        fun empty(): MutableComponent = MutableComponent.create(PlainTextContents.EMPTY)

        // mirrors vanilla's Component.translationArg(Date)
        @JvmStatic
        fun translationArg(date: Date): Component = literal(date.toString())

        @JvmStatic
        fun translationArg(message: Message): Component = if (message is Component) message else literal(message.string)

        @JvmStatic
        fun translationArg(uuid: UUID): Component = literal(uuid.toString())

        @JvmStatic
        fun translationArg(id: ResourceLocation): Component = literal(id.toString())

        @JvmStatic
        fun translationArg(uri: URI): Component = literal(uri.toString())
    }
}
*///?}
