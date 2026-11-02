package org.polyfrost.oneconfig.api.commands.v1.factories.annotated

import com.mojang.brigadier.CommandDispatcher
import com.mojang.brigadier.exceptions.CommandSyntaxException
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test
import org.polyfrost.oneconfig.api.commands.v1.ClientCommandSource

private var lastCall: String? = null

class AnnotationCommandFactoryTest {
    private val dispatcher = CommandDispatcher<ClientCommandSource>().apply {
        requireNotNull(AnnotationCommandFactory().create(TestCommand())).filterNotNull().forEach(root::addChild)
    }

    private fun run(input: String): String? {
        lastCall = null
        dispatcher.execute(input, null)
        return lastCall
    }

    @Test
    fun handlerArgumentsAreChainedInOrder() {
        assertEquals("3 hi", run("ann sum 1 2 hi"))
        assertThrows(CommandSyntaxException::class.java) { run("ann sum 1") }
    }

    @Test
    fun aliasRunsTheRootHandlerAndStillRedirects() {
        assertEquals("root", run("a"))
        assertEquals("3 hi", run("a sum 1 2 hi"))
    }

    @Command("ann", "a")
    class TestCommand {
        @Handler
        fun root() {
            lastCall = "root"
        }

        @Handler
        fun sum(a: Int, b: Int, c: String) {
            lastCall = "${a + b} $c"
        }
    }
}
