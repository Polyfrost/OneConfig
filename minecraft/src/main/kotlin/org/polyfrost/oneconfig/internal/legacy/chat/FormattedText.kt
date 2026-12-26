package org.polyfrost.oneconfig.internal.legacy.chat

//? if = 1.8.9 {
/*import java.util.Optional

@JvmDefaultWithoutCompatibility
interface FormattedText {

    fun <T : Any> visit(output: FormattedText.ContentConsumer<T>): Optional<T>

    fun <T : Any> visit(output: FormattedText.StyledContentConsumer<T>, parentStyle: Style): Optional<T>

    fun getString(): String {
        val builder = StringBuilder()
        this.visit { contents ->
            builder.append(contents)
            Optional.empty<Any?>()
        }
        return builder.toString()
    }

    fun interface ContentConsumer<T : Any> {
        fun accept(contents: String): Optional<T>
    }

    fun interface StyledContentConsumer<T : Any> {
        fun accept(style: Style, contents: String): Optional<T>
    }

    companion object {

        @JvmField val STOP_ITERATION: Optional<Unit> = Optional.of(Unit.INSTANCE)

        @JvmStatic
        fun of(text: String): FormattedText = object : FormattedText {
            override fun <T : Any> visit(output: FormattedText.ContentConsumer<T>): Optional<T> = output.accept(text)

            override fun <T : Any> visit(output: FormattedText.StyledContentConsumer<T>, parentStyle: Style): Optional<T> = output.accept(parentStyle, text)
        }

        @JvmStatic
        fun of(text: String, style: Style): FormattedText = object : FormattedText {
            override fun <T : Any> visit(output: FormattedText.ContentConsumer<T>): Optional<T> = output.accept(text)

            override fun <T : Any> visit(output: FormattedText.StyledContentConsumer<T>, parentStyle: Style): Optional<T> = output.accept(style.applyTo(parentStyle), text)
        }
    }
}
*///?}
