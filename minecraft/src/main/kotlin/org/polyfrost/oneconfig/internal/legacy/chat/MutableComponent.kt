package org.polyfrost.oneconfig.internal.legacy.chat

//? if = 1.8.9 {
/*import com.google.common.collect.Lists
import java.util.Optional
import net.ornithemc.osl.text.impl.Locale

// getSiblings is a list of vanilla components, whereas every sibling here is known to be one of these
@Suppress("UNCHECKED_CAST")
class MutableComponent internal constructor(
    override val contents: ComponentContents,
    private val siblings: MutableList<Component>,
    private var style: Style,
) : Component {
    private var orderText = FormattedCharSequence.EMPTY
    private var decomposedWith: Locale? = null

    override fun getSiblings(): List<Component> = this.siblings

    fun setStyle(style: Style): MutableComponent {
        this.style = style
        return this
    }

    override fun setStyle(style: net.minecraft.network.chat.Style?): MutableComponent {
        this.style = Style.fromLegacy(style)
        return this
    }

    override fun getStyle(): Style = this.style

    override fun append(text: String): MutableComponent = if (text.isEmpty()) this else this.append(Component.literal(text))

    fun append(component: Component): MutableComponent {
        this.siblings.add(component)
        return this
    }

    override fun append(text: net.minecraft.network.chat.Component): MutableComponent {
        if (text is Component) {
            return this.append(text)
        }

        return this.append(Component.literal(text.string).setStyle(text.style))
    }

    fun withStyle(patch: Style): MutableComponent {
        this.setStyle(patch.applyTo(this.getStyle()))
        return this
    }

    fun withStyle(format: ChatFormatting): MutableComponent {
        this.setStyle(this.getStyle().applyFormat(format))
        return this
    }


    override val visualOrderText: FormattedCharSequence
        get() {
            val currentLocale = Locale.find()
            if (this.decomposedWith !== currentLocale) {
                this.orderText = FormattedCharSequence.forward(this.getString(), this.getStyle())
                this.decomposedWith = currentLocale
            }

            return this.orderText
        }

    override fun getContent(): String {
        val builder = StringBuilder()
        this.contents.visit { contents ->
            builder.append(contents)
            Optional.empty<Any?>()
        }
        return builder.toString()
    }

    override fun getFormattedString(): String {
        val builder = StringBuilder()
        this.visit({ style, contents ->
            if (contents.isNotEmpty()) {
                builder.append(style.asString()).append(contents).append(ChatFormatting.RESET)
            }
            Optional.empty<Any?>()
        }, Style.EMPTY)
        return builder.toString()
    }

    // vanilla consumers such as chat line wrapping read each part's own style, so inherited styles must already be applied
    override fun iterator(): MutableIterator<net.minecraft.network.chat.Component> {
        val parts = ArrayList<net.minecraft.network.chat.Component>()
        this.visit({ style, contents ->
            parts.add(Component.literal(contents).setStyle(style))
            Optional.empty<Any?>()
        }, Style.EMPTY)
        return parts.iterator()
    }

    override fun equals(other: Any?): Boolean = if (this === other) {
        true
    } else {
        other is MutableComponent && this.contents == other.contents && this.style == other.style && this.siblings == other.siblings
    }

    override fun hashCode(): Int {
        var result = 1
        result = 31 * result + this.contents.hashCode()
        result = 31 * result + this.style.hashCode()
        return 31 * result + this.siblings.hashCode()
    }

    override fun toString(): String {
        val result = StringBuilder(this.contents.toString())
        val hasStyle = !this.style.isEmpty()
        val hasSiblings = this.siblings.isNotEmpty()
        if (hasStyle || hasSiblings) {
            result.append('[')
            if (hasStyle) {
                result.append("style=")
                result.append(this.style)
            }

            if (hasStyle && hasSiblings) {
                result.append(", ")
            }

            if (hasSiblings) {
                result.append("siblings=")
                result.append(this.siblings)
            }

            result.append(']')
        }

        return result.toString()
    }

    companion object {

        @JvmStatic
        fun create(contents: ComponentContents): MutableComponent = MutableComponent(contents, Lists.newArrayList<Component>(), Style())
    }
}
*///?}
