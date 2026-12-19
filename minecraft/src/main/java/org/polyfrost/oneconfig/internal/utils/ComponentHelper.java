package org.polyfrost.oneconfig.internal.utils;

import java.util.List;
import java.util.Optional;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;

public class ComponentHelper {

    private static final String baselineIndent = indent(4);

    public static String prettyPrint(Component component) {
        if (component == null) {
            return "null";
        }

        StringBuilder sb = new StringBuilder();
        prettyPrintHelper(component, sb, 0);
        return sb.toString();
    }

    private static void prettyPrintHelper(Component component, StringBuilder sb, int indent) {
        String indentation = indent(indent);
        sb.append(indentation).append(component.getClass().getSimpleName()).append(" {\n");

        StringBuilder textBuilder = new StringBuilder();
        //~ if >= 26.4 '.visit(' -> '.visitUnbounded('
        component.getContents().visitUnbounded((content) -> {
            textBuilder.append(content);
            return Optional.empty();
        });

        String text = textBuilder.toString();
        if (!text.isEmpty()) {
            sb.append(indentation).append(baselineIndent).append("text: ").append('"').append(text).append('"').append("\n");
        }

        Style style = component.getStyle();
        if (style != null) {
            sb.append(indentation)
                    .append(baselineIndent)
                    .append("style: {\n");

            sb.append(indentation)
                    .append(baselineIndent)
                    .append(baselineIndent)
                    .append("color: ")
                    //~ if = 1.8.9 '.serialize()' -> '.getName()'
                    .append(style.getColor() != null ? style.getColor().serialize() : "null")
                    .append("\n");

            sb.append(indentation)
                    .append(baselineIndent)
                    .append(baselineIndent)
                    .append("bold: ")
                    .append(style.isBold())
                    .append("\n");

            sb.append(indentation)
                    .append(baselineIndent)
                    .append(baselineIndent)
                    .append("italic: ")
                    .append(style.isItalic())
                    .append("\n");

            sb.append(indentation)
                    .append(baselineIndent)
                    .append(baselineIndent)
                    .append("underlined: ")
                    .append(style.isUnderlined())
                    .append("\n");

            sb.append(indentation)
                    .append(baselineIndent)
                    .append(baselineIndent)
                    .append("strikethrough: ")
                    .append(style.isStrikethrough())
                    .append("\n");

            sb.append(indentation)
                    .append(baselineIndent)
                    .append(baselineIndent)
                    .append("obfuscated: ")
                    .append(style.isObfuscated())
                    .append("\n");

            sb.append(indentation)
                    .append(baselineIndent)
                    .append("}")
                    .append("\n");
        }

        @SuppressWarnings("unchecked") // see the note on Component
        List<Component> siblings = component.getSiblings();
        if (!siblings.isEmpty()) {
            sb.append(indentation)
                    .append(baselineIndent)
                    .append("siblings: [\n");

            for (Component sibling : siblings) {
                prettyPrintHelper(sibling, sb, indent + 8);
            }

            sb.append(indentation)
                    .append(baselineIndent)
                    .append("]\n");
        }

        sb.append(indentation).append("}\n");
    }

    private static String indent(int level) {
        return " ".repeat(Math.max(0, level));
    }

}
