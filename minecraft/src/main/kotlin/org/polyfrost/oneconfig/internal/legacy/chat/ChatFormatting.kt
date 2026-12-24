package org.polyfrost.oneconfig.internal.legacy.chat

//? if = 1.8.9 {
/*import java.util.regex.Pattern
import org.jetbrains.annotations.Contract

enum class ChatFormatting(private val code: Char) {
    BLACK('0'),
    DARK_BLUE('1'),
    DARK_GREEN('2'),
    DARK_AQUA('3'),
    DARK_RED('4'),
    DARK_PURPLE('5'),
    GOLD('6'),
    GRAY('7'),
    DARK_GRAY('8'),
    BLUE('9'),
    GREEN('a'),
    AQUA('b'),
    RED('c'),
    LIGHT_PURPLE('d'),
    YELLOW('e'),
    WHITE('f'),
    OBFUSCATED('k'),
    BOLD('l'),
    STRIKETHROUGH('m'),
    UNDERLINE('n'),
    ITALIC('o'),
    RESET('r');

    private val toString: String

    init {
        this.toString = "§" + code.toString()
    }

    override fun toString(): String = this.toString

    companion object {

        const val PREFIX_CODE: Char = '§'
        private val STRIP_FORMATTING_PATTERN = Pattern.compile("(?i)§[0-9A-FK-OR]")

        @Contract("!null->!null;_->_")
        @JvmStatic
        fun stripFormatting(input: String?): String? = if (input == null) null else STRIP_FORMATTING_PATTERN.matcher(input).replaceAll("")

        @JvmStatic
        fun getByCode(code: Char): ChatFormatting? {
            val sanitized = Character.toLowerCase(code)

            for (format in values()) {
                if (format.code == sanitized) {
                    return format
                }
            }

            return null
        }
    }
}
*///?}
