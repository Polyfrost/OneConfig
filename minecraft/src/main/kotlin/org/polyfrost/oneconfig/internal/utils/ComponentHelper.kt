package org.polyfrost.oneconfig.internal.utils

import net.minecraft.network.chat.Component
import net.minecraft.network.chat.Style
import java.util.Optional
import kotlin.math.max

object ComponentHelper {

    private val BASELINE_INDENT = indent(4)

    @JvmStatic
    fun prettyPrint(component: Component?): String {
        if (component == null) {
            return "null"
        }

        val sb = StringBuilder()
        prettyPrintHelper(component, sb, 0)
        return sb.toString()
    }

    private fun prettyPrintHelper(component: Component, sb: StringBuilder, indent: Int) {
        val indentation = indent(indent)
        sb.append(indentation).append(component.javaClass.simpleName).append(" {\n")

        val textBuilder = StringBuilder()
        //~ if >= 26.4 '.visit {' -> '.visitUnbounded {'
        component.contents.visitUnbounded { content ->
            textBuilder.append(content)
            Optional.empty<Any?>()
        }

        val text = textBuilder.toString()
        if (text.isNotEmpty()) {
            sb.append(indentation).append(BASELINE_INDENT).append("text: ").append('"').append(text).append('"').append("\n")
        }

        val style = component.style
        sb.append(indentation)
            .append(BASELINE_INDENT)
            .append("style: {\n")

        sb.append(indentation)
            .append(BASELINE_INDENT)
            .append(BASELINE_INDENT)
            .append("color: ")
            //~ if = 1.8.9 '.serialize()' -> '.name'
            .append(style.color?.serialize() ?: "null")
            .append("\n")

        sb.append(indentation)
            .append(BASELINE_INDENT)
            .append(BASELINE_INDENT)
            .append("bold: ")
            .append(style.isBold)
            .append("\n")

        sb.append(indentation)
            .append(BASELINE_INDENT)
            .append(BASELINE_INDENT)
            .append("italic: ")
            .append(style.isItalic)
            .append("\n")

        sb.append(indentation)
            .append(BASELINE_INDENT)
            .append(BASELINE_INDENT)
            .append("underlined: ")
            .append(style.isUnderlined)
            .append("\n")

        sb.append(indentation)
            .append(BASELINE_INDENT)
            .append(BASELINE_INDENT)
            .append("strikethrough: ")
            .append(style.isStrikethrough)
            .append("\n")

        sb.append(indentation)
            .append(BASELINE_INDENT)
            .append(BASELINE_INDENT)
            .append("obfuscated: ")
            .append(style.isObfuscated)
            .append("\n")

        sb.append(indentation)
            .append(BASELINE_INDENT)
            .append("}")
            .append("\n")

        val siblings = component.siblings
        if (siblings.isNotEmpty()) {
            sb.append(indentation)
                .append(BASELINE_INDENT)
                .append("siblings: [\n")

            for (sibling in siblings) {
                prettyPrintHelper(sibling, sb, indent + 8)
            }

            sb.append(indentation)
                .append(BASELINE_INDENT)
                .append("]\n")
        }

        sb.append(indentation).append("}\n")
    }

    private fun indent(level: Int): String = " ".repeat(max(0, level))
}
