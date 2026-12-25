package org.polyfrost.oneconfig.internal.legacy.chat

//? if = 1.8.9 {
/*object StringDecomposer {
    private const val REPLACEMENT_CHAR = '�'

    private fun feedChar(style: Style, output: FormattedCharSink, pos: Int, ch: Char): Boolean = if (Character.isSurrogate(ch)) output.accept(pos, style, REPLACEMENT_CHAR.code) else output.accept(pos, style, ch.code)

    @JvmStatic
    fun iterate(string: String, style: Style, output: FormattedCharSink): Boolean {
        val size = string.length

        var i = 0
        while (i < size) {
            val ch = string[i]
            if (Character.isHighSurrogate(ch)) {
                if (i + 1 >= size) {
                    if (!output.accept(i, style, REPLACEMENT_CHAR.code)) {
                        return false
                    }
                    break
                }

                val low = string[i + 1]
                if (Character.isLowSurrogate(low)) {
                    if (!output.accept(i, style, Character.toCodePoint(ch, low))) {
                        return false
                    }

                    i++
                } else if (!output.accept(i, style, REPLACEMENT_CHAR.code)) {
                    return false
                }
            } else if (!feedChar(style, output, i, ch)) {
                return false
            }
            i++
        }

        return true
    }

    @JvmStatic
    fun iterateBackwards(string: String, style: Style, output: FormattedCharSink): Boolean {
        val size = string.length

        var i = size - 1
        while (i >= 0) {
            val ch = string[i]
            if (Character.isLowSurrogate(ch)) {
                if (i - 1 < 0) {
                    if (!output.accept(0, style, REPLACEMENT_CHAR.code)) {
                        return false
                    }
                    break
                }

                val high = string[i - 1]
                if (Character.isHighSurrogate(high)) {
                    if (!output.accept(--i, style, Character.toCodePoint(high, ch))) {
                        return false
                    }
                } else if (!output.accept(i, style, REPLACEMENT_CHAR.code)) {
                    return false
                }
            } else if (!feedChar(style, output, i, ch)) {
                return false
            }
            i--
        }

        return true
    }

    @JvmStatic
    fun iterateFormatted(string: String, style: Style, output: FormattedCharSink): Boolean = iterateFormatted(string, 0, style, output)

    @JvmStatic
    fun iterateFormatted(string: String, offset: Int, style: Style, output: FormattedCharSink): Boolean = iterateFormatted(string, offset, style, style, output)

    @JvmStatic
    fun iterateFormatted(string: String, offset: Int, currentStyle: Style, resetStyle: Style, output: FormattedCharSink): Boolean {
        val size = string.length
        var style = currentStyle

        var i = offset
        while (i < size) {
            val ch = string[i]
            if (ch.code == 167) {
                if (i + 1 >= size) {
                    break
                }

                val code = string[i + 1]
                val formatting = ChatFormatting.getByCode(code)
                if (formatting != null) {
                    style = if (formatting == ChatFormatting.RESET) resetStyle else style.applyLegacyFormat(formatting)
                }

                i++
            } else if (Character.isHighSurrogate(ch)) {
                if (i + 1 >= size) {
                    if (!output.accept(i, style, REPLACEMENT_CHAR.code)) {
                        return false
                    }
                    break
                }

                val low = string[i + 1]
                if (Character.isLowSurrogate(low)) {
                    if (!output.accept(i, style, Character.toCodePoint(ch, low))) {
                        return false
                    }

                    i++
                } else if (!output.accept(i, style, REPLACEMENT_CHAR.code)) {
                    return false
                }
            } else if (!feedChar(style, output, i, ch)) {
                return false
            }
            i++
        }

        return true
    }
}
*///?}
