package org.polyfrost.oneconfig.internal.legacy.chat

//? if = 1.8.9 {
/*import java.util.Optional

fun interface PlainTextContents : ComponentContents {

    fun text(): String

    data class LiteralContents(private val text: String) : PlainTextContents {
        override fun text(): String = this.text

        override fun <T : Any> visit(output: FormattedText.ContentConsumer<T>): Optional<T> = output.accept(this.text)

        override fun <T : Any> visit(output: FormattedText.StyledContentConsumer<T>, currentStyle: Style): Optional<T> = output.accept(currentStyle, this.text)

        override fun toString(): String = "literal{" + this.text + "}"
    }

    companion object {
        @JvmField val EMPTY: PlainTextContents = object : PlainTextContents {
            override fun toString(): String = "empty"

            override fun text(): String = ""
        }

        @JvmStatic
        fun create(text: String): PlainTextContents = if (text.isEmpty()) EMPTY else LiteralContents(text)
    }
}
*///?}
