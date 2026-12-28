/*
 * Copyright (c) 2016, 2017, 2018, 2019 FabricMC
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package org.polyfrost.oneconfig.internal.legacy.command

//? if = 1.8.9 {
/*import com.mojang.brigadier.AmbiguityConsumer
import com.mojang.brigadier.CommandDispatcher
import com.mojang.brigadier.exceptions.BuiltInExceptionProvider
import com.mojang.brigadier.exceptions.CommandExceptionType
import com.mojang.brigadier.exceptions.CommandSyntaxException
import com.mojang.brigadier.suggestion.Suggestion
import com.mojang.brigadier.suggestion.Suggestions
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import org.polyfrost.oneconfig.internal.legacy.chat.Component

import java.util.Locale
import java.util.concurrent.CompletableFuture

object ClientCommandInternals {
    private val LOGGER = LoggerFactory.getLogger(ClientCommandInternals::class.java)
    private var activeDispatcher = CommandDispatcher<FabricClientCommandSource>()

    @JvmStatic
    fun initializeDispatcher() {
        val dispatcher = CommandDispatcher<FabricClientCommandSource>()
        activeDispatcher = dispatcher
        ClientCommandRegistrationCallback.EVENT.invoke(dispatcher, null)
        finalizeInit()
    }

    /^*
     * Executes a client-sided command. Callers should ensure that this is only called
     * on slash-prefixed messages and the slash needs to be removed before calling.
     *
     * @param command the command with slash removed
     * @return true if the command should not be sent to the server, false otherwise
     ^/
    @JvmStatic
    fun executeCommand(command: String): Boolean {
        val source = object : FabricClientCommandSource {}

        try {
            // shortcut: a client command hides a server command of the same name, parse against the server's commands first if they ever clash
            activeDispatcher.execute(command, source)
            return true
        } catch (e: CommandSyntaxException) {
            val ignored = isIgnoredException(e.type)

            if (ignored) {
                LOGGER.debug("Syntax exception for client-sided command '{}'", command, e)
                return false
            }

            LOGGER.warn("Syntax exception for client-sided command '{}'", command, e)
            source.sendError(getErrorMessage(e))
            return true
        } catch (e: Exception) {
            LOGGER.warn("Error while executing client-sided command '{}'", command, e)
            source.sendError(Component.nullToEmpty(e.message))
            return true
        }
    }

    @JvmStatic
    fun getCompletions(text: String): CompletableFuture<Array<String>> {
        if (!text.startsWith("/")) {
            return CompletableFuture.completedFuture(emptyArray<String>())
        }

        val command = text.substring(1)
        val source = object : FabricClientCommandSource {}
        return activeDispatcher.getCompletionSuggestions(activeDispatcher.parse(command, source))
                .thenApply { suggestions -> convertSuggestions(activeDispatcher, source, command, suggestions) }
    }

    @JvmStatic
    fun mergeSuggestions(serverSuggestions: Array<String>, clientSuggestions: Array<String>): Array<String> {
        if (clientSuggestions.size == 0) return serverSuggestions

        val merged = LinkedHashMap<String, String>()
        for (suggestion in clientSuggestions) merged[suggestion.lowercase(Locale.ROOT)] = suggestion
        for (suggestion in serverSuggestions) merged.putIfAbsent(suggestion.lowercase(Locale.ROOT), suggestion)
        return merged.values.toTypedArray()
    }

    private fun convertSuggestions(
        dispatcher: CommandDispatcher<FabricClientCommandSource>,
        source: FabricClientCommandSource,
        command: String,
        suggestions: Suggestions,
    ): Array<String> {
        val converted = ArrayList<String>()
        val wordStart = command.lastIndexOf(' ') + 1
        val root = wordStart == 0
        for (suggestion in suggestions.list) {
            val applied = suggestion.apply(command)
            // 1.8.9 can only replace the current word
            if (!command.regionMatches(0, applied, 0, wordStart)) continue
            val child = dispatcher.root.getChild(applied)
            if (root && (child == null || !child.canUse(source))) continue

            val replacement = if (root) "/" + applied else applied.substring(wordStart)
            if (replacement.indexOf(' ') < 0) converted.add(replacement)
        }
        return converted.toTypedArray()
    }

    /^*
     * Tests whether a command syntax exception with the type
     * should be ignored and the command sent to the server.
     *
     * @param type the exception type
     * @return true if ignored, false otherwise
     ^/
    // Brigadier's built-in exception types are singletons
    private fun isIgnoredException(type: CommandExceptionType): Boolean {
        val builtins = CommandSyntaxException.BUILT_IN_EXCEPTIONS

        // Only ignore unknown commands and node parse exceptions.
        // The argument-related dispatcher exceptions are not ignored because
        // they will only happen if the user enters a correct command.
        return type === builtins.dispatcherUnknownCommand() || type === builtins.dispatcherParseException()
    }

    private fun getErrorMessage(e: CommandSyntaxException): Component = Component.literal(e.message.orEmpty())

    /^*
     * Runs final initialization tasks such as [CommandDispatcher.findAmbiguities]
     * on the command dispatcher.
     ^/
    @JvmStatic
    fun finalizeInit() {
        // noinspection CodeBlock2Expr
        activeDispatcher.findAmbiguities { _, child, sibling, inputs ->
            LOGGER.warn("Ambiguity between arguments {} and {} with inputs: {}", activeDispatcher.getPath(child), activeDispatcher.getPath(sibling), inputs)
        }
    }
}
*///?}
