package org.polyfrost.oneconfig.api.commands.v1.factories.annotated

import com.mojang.brigadier.CommandDispatcher
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.polyfrost.oneconfig.api.commands.v1.ClientCommandSource

private var lastCall: String? = null

class AnnotationCommandFactorySubcommandTest {
    private val dispatcher = CommandDispatcher<ClientCommandSource>().apply {
        requireNotNull(AnnotationCommandFactory().create(TestCommand())).filterNotNull().forEach(root::addChild)
    }

    private fun run(input: String): String? {
        lastCall = null
        dispatcher.execute(input, null)
        return lastCall
    }

    @Test
    fun nestedCommandClassHandlersRun() {
        assertEquals("sub", run("ann sub"))
        assertEquals("echo hi", run("ann sub echo hi"))
    }

    @Test
    fun nestedCommandClassAliasRedirects() {
        assertEquals("echo hi", run("ann s echo hi"))
    }

    @Command("ann")
    class TestCommand {
        @Command("sub", "s")
        class Sub {
            @Handler
            fun main() {
                lastCall = "sub"
            }

            @Handler
            fun echo(text: String) {
                lastCall = "echo $text"
            }
        }
    }
}
