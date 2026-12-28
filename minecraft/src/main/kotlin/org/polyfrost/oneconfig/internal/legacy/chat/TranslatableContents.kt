package org.polyfrost.oneconfig.internal.legacy.chat

//? if = 1.8.9 {
/*import com.google.common.collect.ImmutableList
import java.util.Arrays
import java.util.Objects
import java.util.Optional
import java.util.function.Consumer
import java.util.regex.Matcher
import java.util.regex.Pattern

import net.ornithemc.osl.text.impl.Locale

open class TranslatableContents(open val key: String, private val fallback: String?, private val args: Array<out Any?>) : ComponentContents {
    private var decomposedWith: Locale? = null
    private var decomposedParts: List<FormattedText> = ImmutableList.of<FormattedText>()

    // the locale instance says which language the text was split for
    private fun decompose() {
        val currentLocale = Locale.find()
        if (currentLocale !== this.decomposedWith) {
            this.decomposedWith = currentLocale
            val translated = currentLocale.get(this.key)
            val format: String?
            if (translated == null || translated == this.key) {
                format = if (this.fallback != null) this.fallback else this.key
            } else {
                format = translated
            }

            try {
                val parts: ImmutableList.Builder<FormattedText> = ImmutableList.builder<FormattedText>()
                this.decomposeTemplate(format, parts::add)
                this.decomposedParts = parts.build()
            } catch (_: TranslatableFormatException) {
                this.decomposedParts = ImmutableList.of(FormattedText.of(format))
            }
        }
    }

    private fun decomposeTemplate(template: String, decomposedParts: Consumer<FormattedText>) {
        val matcher = FORMAT_PATTERN.matcher(template)

        try {
            var replacementIndex = 0
            var current = 0

            while (matcher.find(current)) {
                val start = matcher.start()
                val end = matcher.end()
                if (start > current) {
                    val prefix = template.substring(current, start)
                    require('%' !in prefix) { "Unmatched % in '$prefix'" }

                    decomposedParts.accept(FormattedText.of(prefix))
                }

                val formatType = matcher.group(2)
                val formatString = template.substring(start, end)
                if ("%" == formatType && "%%" == formatString) {
                    decomposedParts.accept(TEXT_PERCENT)
                } else {
                    if ("s" != formatType) {
                        throw TranslatableFormatException(this, "Unsupported format: '" + formatString + "'")
                    }

                    val possiblePositionIndex = matcher.group(1)
                    val index = if (possiblePositionIndex != null) possiblePositionIndex.toInt() - 1 else replacementIndex++
                    decomposedParts.accept(this.getArgument(index))
                }

                current = end
            }

            if (current < template.length) {
                val tail = template.substring(current)
                require('%' !in tail) { "Unmatched % in '$tail'" }

                decomposedParts.accept(FormattedText.of(tail))
            }
        } catch (e: IllegalArgumentException) {
            throw TranslatableFormatException(this, e)
        }
    }

    private fun getArgument(index: Int): FormattedText {
        if (index >= 0 && index < this.args.size) {
            val arg = this.args[index]
            if (arg is Component) {
                return arg
            } else {
                return if (arg == null) TEXT_NULL else FormattedText.of(arg.toString())
            }
        } else {
            throw TranslatableFormatException(this, index)
        }
    }

    override fun <T : Any> visit(output: FormattedText.StyledContentConsumer<T>, currentStyle: Style): Optional<T> {
        this.decompose()

        for (part in this.decomposedParts) {
            val result = part.visit(output, currentStyle)
            if (result.isPresent) {
                return result
            }
        }

        return Optional.empty<T>()
    }

    override fun <T : Any> visit(output: FormattedText.ContentConsumer<T>): Optional<T> {
        this.decompose()

        for (part in this.decomposedParts) {
            val result = part.visit(output)
            if (result.isPresent) {
                return result
            }
        }

        return Optional.empty<T>()
    }

    override fun equals(other: Any?): Boolean = if (this === other) {
        true
    } else {
        other is TranslatableContents &&
              this.key == other.key &&
              this.fallback == other.fallback &&
              Arrays.equals(this.args, other.args)
    }

    override fun hashCode(): Int {
        var result = Objects.hashCode(this.key)
        result = 31 * result + Objects.hashCode(this.fallback)
        return 31 * result + Arrays.hashCode(this.args)
    }

    override fun toString(): String = "translation{key='" +
            this.key +
            "'" +
            (if (this.fallback != null) ", fallback='" + this.fallback + "'" else "") +
            ", args=" +
            Arrays.toString(this.args) +
            "}"

    companion object {
        @JvmField val NO_ARGS: Array<Any?> = emptyArray()
        private val TEXT_PERCENT = FormattedText.of("%")
        private val TEXT_NULL = FormattedText.of("null")
        private val FORMAT_PATTERN = Pattern.compile("%(?:(\\d+)\\\$)?([A-Za-z%]|\$)")

        @JvmStatic
        fun isAllowedPrimitiveArgument(`object`: Any?): Boolean = `object` is Number || `object` is Boolean || `object` is String
    }
}
*///?}
