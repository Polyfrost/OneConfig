package org.polyfrost.oneconfig.internal.legacy.chat

//? if = 1.8.9 {
/*fun interface FormattedCharSequence {

    fun accept(output: FormattedCharSink): Boolean

    companion object {
        @JvmField val EMPTY: FormattedCharSequence = FormattedCharSequence { _ -> true }

        @JvmStatic
        fun forward(plainText: String, style: Style): FormattedCharSequence = if (plainText.isEmpty()) EMPTY else FormattedCharSequence { output -> StringDecomposer.iterate(plainText, style, output) }
    }
}
*///?}
