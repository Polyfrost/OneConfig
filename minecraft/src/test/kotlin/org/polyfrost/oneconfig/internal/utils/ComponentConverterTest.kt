package org.polyfrost.oneconfig.internal.utils

//? if > 1.8.9 {
import net.minecraft.network.chat.ClickEvent
import net.minecraft.network.chat.Component
import net.minecraft.network.chat.contents.TranslatableContents
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class ComponentConverterTest {
    @Test
    fun keepsOnlyClickEventsThatConvert() {
        val nested = Component.literal("arg").withStyle { it.withClickEvent(openFile()) }
        val message = Component.translatable("key", nested).withStyle { it.withClickEvent(suggestCommand()) }
            .append(Component.literal("child").withStyle { it.withClickEvent(openFile()) })

        val stripped = ComponentConverter.withoutBrokenClickEvents(message) { it != openFile() }

        assertEquals(suggestCommand(), stripped.style.clickEvent)
        assertNull(stripped.siblings[0].style.clickEvent)
        val arg = (stripped.contents as TranslatableContents).args[0] as Component
        assertNull(arg.style.clickEvent)
        assertEquals("child", stripped.siblings[0].string)
    }

    private fun openFile(): ClickEvent {
        //? if >= 1.21.5 {
        return ClickEvent.OpenFile("x")
        //?} else
        //return ClickEvent(ClickEvent.Action.OPEN_FILE, "x")
    }

    private fun suggestCommand(): ClickEvent {
        //? if >= 1.21.5 {
        return ClickEvent.SuggestCommand("/x")
        //?} else
        //return ClickEvent(ClickEvent.Action.SUGGEST_COMMAND, "/x")
    }
}
//?}
