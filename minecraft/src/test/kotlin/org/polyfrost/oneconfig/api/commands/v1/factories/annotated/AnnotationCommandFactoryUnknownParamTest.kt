package org.polyfrost.oneconfig.api.commands.v1.factories.annotated

import com.mojang.brigadier.CommandDispatcher
import com.mojang.brigadier.exceptions.CommandSyntaxException
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test
import org.polyfrost.oneconfig.api.commands.v1.ClientCommandSource

class AnnotationCommandFactoryUnknownParamTest {
    @Test
    fun handlerWithAnUnknownLaterParameterIsNotRegistered() {
        val command = TestCommand()
        val dispatcher = CommandDispatcher<ClientCommandSource>()
        requireNotNull(AnnotationCommandFactory().create(command)).filterNotNull().forEach(dispatcher.root::addChild)

        dispatcher.execute("unknownparam known 1", null)
        assertEquals("1", command.received)
        assertThrows(CommandSyntaxException::class.java) { dispatcher.execute("unknownparam broken 1", null) }
    }

    @Command("unknownparam")
    class TestCommand {
        var received: String? = null

        @Handler
        fun known(a: Int) {
            received = "$a"
        }

        @Handler
        fun broken(a: Int, b: Any) {
            received = "$a $b"
        }
    }
}
