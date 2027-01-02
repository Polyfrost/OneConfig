package org.polyfrost.oneconfig.internal.legacy.chat

//? if = 1.8.9 {
/*import java.util.Objects

open class Style : net.minecraft.network.chat.Style {

    private val parent: Style?
    private val color: ChatFormatting?
    private val ownRgbColor: Int?
    private val bold: Boolean?
    private val italic: Boolean?
    private val underlined: Boolean?
    private val strikethrough: Boolean?
    private val obfuscated: Boolean?
    private val insertion: String?

    constructor() : this(null, null, null, null, null, null, null, null, null)

    private constructor(
        parent: Style?,
        color: ChatFormatting?,
        rgbColor: Int?,
        bold: Boolean?,
        italic: Boolean?,
        underlined: Boolean?,
        strikethrough: Boolean?,
        obfuscated: Boolean?,
        insertion: String?,
    ) {
        this.parent = parent
        this.color = color
        this.ownRgbColor = rgbColor
        this.bold = bold
        this.italic = italic
        this.underlined = underlined
        this.strikethrough = strikethrough
        this.obfuscated = obfuscated
        this.insertion = insertion
    }

    // EMPTY is a shared sentinel
    open fun applyTo(base: Style): Style {
        if (this === EMPTY) {
            return base
        }

        return Style(
                base.parent,
                if (this.color != null) this.color else base.color,
                if (this.ownRgbColor != null) this.ownRgbColor else base.ownRgbColor,
                if (this.bold != null) this.bold else base.bold,
                if (this.italic != null) this.italic else base.italic,
                if (this.underlined != null) this.underlined else base.underlined,
                if (this.strikethrough != null) this.strikethrough else base.strikethrough,
                if (this.obfuscated != null) this.obfuscated else base.obfuscated,
                if (this.insertion != null) this.insertion else base.insertion
        )
    }

    open fun applyFormats(vararg formats: ChatFormatting): Style {
        var result = this

        for (format in formats) {
            result = result.applyFormat(format)
        }

        return result
    }

    open fun applyFormat(format: ChatFormatting): Style {
        if (format == ChatFormatting.RESET) {
            return EMPTY
        }

        if (isColor(format)) {
            return Style(
                    this.parent,
                    format,
                    getColor(format),
                    this.bold,
                    this.italic,
                    this.underlined,
                    this.strikethrough,
                    this.obfuscated,
                    this.insertion
            )
        }

        if (format == ChatFormatting.BOLD) {
            return this.withBold(true)
        }

        if (format == ChatFormatting.ITALIC) {
            return this.withItalic(true)
        }

        if (format == ChatFormatting.UNDERLINE) {
            return this.withUnderlined(true)
        }

        if (format == ChatFormatting.STRIKETHROUGH) {
            return this.withStrikethrough(true)
        }

        if (format == ChatFormatting.OBFUSCATED) {
            return this.withObfuscated(true)
        }

        return this
    }

    open fun applyLegacyFormat(format: ChatFormatting): Style {
        var color: ChatFormatting? = this.color
        var rgbColor: Int? = this.ownRgbColor
        var bold: Boolean? = this.bold
        var italic: Boolean? = this.italic
        var underlined: Boolean? = this.underlined
        var strikethrough: Boolean? = this.strikethrough
        var obfuscated: Boolean? = this.obfuscated

        when (format) {
            ChatFormatting.OBFUSCATED -> obfuscated = true
            ChatFormatting.BOLD -> bold = true
            ChatFormatting.STRIKETHROUGH -> strikethrough = true
            ChatFormatting.UNDERLINE -> underlined = true
            ChatFormatting.ITALIC -> italic = true
            ChatFormatting.RESET -> {
                return EMPTY
            }
            else -> {
                obfuscated = false
                bold = false
                italic = false
                underlined = false
                strikethrough = false
                color = format
                rgbColor = getColor(format)
            }
        }

        return Style(
                this.parent,
                color,
                rgbColor,
                bold,
                italic,
                underlined,
                strikethrough,
                obfuscated,
                this.insertion
        )
    }

    open fun withColor(color: Int): Style = Style(
            this.parent,
            null,
            color,
            this.bold,
            this.italic,
            this.underlined,
            this.strikethrough,
            this.obfuscated,
            this.insertion
    )

    open fun withColor(color: ChatFormatting?): Style = Style(
            this.parent,
            color,
            getColor(color),
            this.bold,
            this.italic,
            this.underlined,
            this.strikethrough,
            this.obfuscated,
            this.insertion
    )

    open fun withBold(bold: Boolean?): Style = Style(this.parent, this.color, this.ownRgbColor, bold, this.italic, this.underlined, this.strikethrough, this.obfuscated, this.insertion)

    open fun withItalic(italic: Boolean?): Style = Style(this.parent, this.color, this.ownRgbColor, this.bold, italic, this.underlined, this.strikethrough, this.obfuscated, this.insertion)

    open fun withUnderlined(underlined: Boolean?): Style = Style(this.parent, this.color, this.ownRgbColor, this.bold, this.italic, underlined, this.strikethrough, this.obfuscated, this.insertion)

    open fun withStrikethrough(strikethrough: Boolean?): Style = Style(this.parent, this.color, this.ownRgbColor, this.bold, this.italic, this.underlined, strikethrough, this.obfuscated, this.insertion)

    open fun withObfuscated(obfuscated: Boolean?): Style = Style(this.parent, this.color, this.ownRgbColor, this.bold, this.italic, this.underlined, this.strikethrough, obfuscated, this.insertion)

    open fun withInsertion(insertion: String?): Style = Style(this.parent, this.color, this.ownRgbColor, this.bold, this.italic, this.underlined, this.strikethrough, this.obfuscated, insertion)

    open fun withoutShadow(): Style = this

    override fun setParent(parent: net.minecraft.network.chat.Style?): Style = Style(
            if (parent is Style) parent else fromLegacy(parent),
            this.color,
            this.ownRgbColor,
            this.bold,
            this.italic,
            this.underlined,
            this.strikethrough,
            this.obfuscated,
            this.insertion
    )

    override fun setColor(color: net.minecraft.ChatFormatting?): Style = this.withColor(fromLegacy(color))

    override fun setBold(bold: Boolean?): Style = this.withBold(bold)

    override fun setItalic(italic: Boolean?): Style = this.withItalic(italic)

    override fun setUnderlined(underlined: Boolean?): Style = this.withUnderlined(underlined)

    override fun setStrikethrough(strikethrough: Boolean?): Style = this.withStrikethrough(strikethrough)

    override fun setObfuscated(obfuscated: Boolean?): Style = this.withObfuscated(obfuscated)

    override fun setInsertion(insertion: String?): Style = this.withInsertion(insertion)

    override fun copy(): Style = this

    override fun deepCopy(): Style = this

    override fun asString(): String {
        val builder = StringBuilder()

        val color = this.getColor()
        if (color != null) builder.append(color)

        if (this.isBold()) builder.append(net.minecraft.ChatFormatting.BOLD)
        if (this.isItalic()) builder.append(net.minecraft.ChatFormatting.ITALIC)
        if (this.isUnderlined()) builder.append(net.minecraft.ChatFormatting.UNDERLINE)
        if (this.isStrikethrough()) builder.append(net.minecraft.ChatFormatting.STRIKETHROUGH)
        if (this.isObfuscated()) builder.append(net.minecraft.ChatFormatting.OBFUSCATED)

        return builder.toString()
    }

    override fun isEmpty(): Boolean = this.parent == null &&
            this.color == null &&
            this.ownRgbColor == null &&
            this.bold == null &&
            this.italic == null &&
            this.underlined == null &&
            this.strikethrough == null &&
            this.obfuscated == null &&
            this.insertion == null

    override fun getColor(): net.minecraft.ChatFormatting? {
        if (this.color != null) {
            return toLegacy(this.color)
        }

        return if (this.parent == null) null else this.parent.getColor()
    }

    open val rgbColor: Int?
        get() {
            if (this.ownRgbColor != null) {
                return this.ownRgbColor
            }

            return if (this.parent == null) null else this.parent.rgbColor
        }

    override fun isBold(): Boolean {
        if (this.bold != null) {
            return this.bold
        }

        return this.parent != null && this.parent.isBold()
    }

    override fun isItalic(): Boolean {
        if (this.italic != null) {
            return this.italic
        }

        return this.parent != null && this.parent.isItalic()
    }

    override fun isUnderlined(): Boolean {
        if (this.underlined != null) {
            return this.underlined
        }

        return this.parent != null && this.parent.isUnderlined()
    }

    override fun isStrikethrough(): Boolean {
        if (this.strikethrough != null) {
            return this.strikethrough
        }

        return this.parent != null && this.parent.isStrikethrough()
    }

    override fun isObfuscated(): Boolean {
        if (this.obfuscated != null) {
            return this.obfuscated
        }

        return this.parent != null && this.parent.isObfuscated()
    }

    override fun getInsertion(): String? {
        if (this.insertion != null) {
            return this.insertion
        }

        return if (this.parent == null) null else this.parent.getInsertion()
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) {
            return true
        }

        if (other !is Style) {
            return false
        }

        return this.parent == other.parent &&
                this.color == other.color &&
                this.ownRgbColor == other.rgbColor &&
                this.bold == other.bold &&
                this.italic == other.italic &&
                this.underlined == other.underlined &&
                this.strikethrough == other.strikethrough &&
                this.obfuscated == other.obfuscated &&
                this.insertion == other.insertion
    }

    override fun hashCode(): Int = Objects.hash(
            this.parent,
            this.color,
            this.ownRgbColor,
            this.bold,
            this.italic,
            this.underlined,
            this.strikethrough,
            this.obfuscated,
            this.insertion
    )

    companion object {
        @JvmField val EMPTY: Style = Style(
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null
        )

        @JvmStatic
        fun fromLegacy(style: net.minecraft.network.chat.Style?): Style {
            if (style == null) {
                return EMPTY
            }

            if (style is Style) {
                return style
            }

            return EMPTY
                    .withColor(fromLegacy(style.color))
                    .withBold(if (style.isBold) true else null)
                    .withItalic(if (style.isItalic) true else null)
                    .withUnderlined(if (style.isUnderlined) true else null)
                    .withStrikethrough(if (style.isStrikethrough) true else null)
                    .withObfuscated(if (style.isObfuscated) true else null)
                    .withInsertion(style.insertion)
        }

        // colors come first in ChatFormatting, as in vanilla
        private fun isColor(formatting: ChatFormatting?): Boolean = formatting != null && formatting.ordinal <= ChatFormatting.WHITE.ordinal

        private fun getColor(formatting: ChatFormatting?): Int? {
            if (formatting == null) {
                return null
            }

            return when (formatting) {
                ChatFormatting.BLACK -> 0x000000
                ChatFormatting.DARK_BLUE -> 0x0000AA
                ChatFormatting.DARK_GREEN -> 0x00AA00
                ChatFormatting.DARK_AQUA -> 0x00AAAA
                ChatFormatting.DARK_RED -> 0xAA0000
                ChatFormatting.DARK_PURPLE -> 0xAA00AA
                ChatFormatting.GOLD -> 0xFFAA00
                ChatFormatting.GRAY -> 0xAAAAAA
                ChatFormatting.DARK_GRAY -> 0x555555
                ChatFormatting.BLUE -> 0x5555FF
                ChatFormatting.GREEN -> 0x55FF55
                ChatFormatting.AQUA -> 0x55FFFF
                ChatFormatting.RED -> 0xFF5555
                ChatFormatting.LIGHT_PURPLE -> 0xFF55FF
                ChatFormatting.YELLOW -> 0xFFFF55
                ChatFormatting.WHITE -> 0xFFFFFF
                else -> null
            }
        }

        private fun toLegacy(formatting: ChatFormatting?): net.minecraft.ChatFormatting? = if (formatting == null) null else net.minecraft.ChatFormatting.valueOf(formatting.name)

        private fun fromLegacy(formatting: net.minecraft.ChatFormatting?): ChatFormatting? = if (formatting == null) null else ChatFormatting.valueOf(formatting.name)
    }
}
*///?}
