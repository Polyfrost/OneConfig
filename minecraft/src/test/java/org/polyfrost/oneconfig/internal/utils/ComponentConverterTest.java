package org.polyfrost.oneconfig.internal.utils;

//? if > 1.8.9 {
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.contents.TranslatableContents;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class ComponentConverterTest {
    @Test
    void keepsOnlyClickEventsThatConvert() {
        MutableComponent nested = Component.literal("arg").withStyle(style -> style.withClickEvent(openFile()));
        MutableComponent message = Component.translatable("key", nested).withStyle(style -> style.withClickEvent(suggestCommand()))
                .append(Component.literal("child").withStyle(style -> style.withClickEvent(openFile())));

        Component stripped = ComponentConverter.withoutBrokenClickEvents(message, click -> !openFile().equals(click));

        assertEquals(suggestCommand(), stripped.getStyle().getClickEvent());
        assertNull(stripped.getSiblings().get(0).getStyle().getClickEvent());
        Component arg = (Component) ((TranslatableContents) stripped.getContents()).getArgs()[0];
        assertNull(arg.getStyle().getClickEvent());
        assertEquals("child", stripped.getSiblings().get(0).getString());
    }

    private static ClickEvent openFile() {
        //? if >= 1.21.5 {
        return new ClickEvent.OpenFile("x");
        //?} else
        //return new ClickEvent(ClickEvent.Action.OPEN_FILE, "x");
    }

    private static ClickEvent suggestCommand() {
        //? if >= 1.21.5 {
        return new ClickEvent.SuggestCommand("/x");
        //?} else
        //return new ClickEvent(ClickEvent.Action.SUGGEST_COMMAND, "/x");
    }
}
//?}
