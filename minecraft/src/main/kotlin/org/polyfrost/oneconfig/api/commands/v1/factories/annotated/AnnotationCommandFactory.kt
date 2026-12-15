package org.polyfrost.oneconfig.api.commands.v1.factories.annotated

import com.mojang.brigadier.Command as BrigadierCommand
import com.mojang.brigadier.arguments.ArgumentType
import com.mojang.brigadier.builder.ArgumentBuilder
import com.mojang.brigadier.builder.LiteralArgumentBuilder
import com.mojang.brigadier.context.CommandContext
import com.mojang.brigadier.tree.LiteralCommandNode
import kotlin.math.max
import net.minecraft.network.chat.Component
import org.apache.logging.log4j.LogManager
import org.apache.logging.log4j.Logger
import org.polyfrost.oneconfig.api.commands.v1.ClientCommandSource
import org.polyfrost.oneconfig.api.commands.v1.CommandManager
import org.polyfrost.oneconfig.api.commands.v1.CommandManager.argument
import org.polyfrost.oneconfig.api.commands.v1.CommandManager.getArgumentType
import org.polyfrost.oneconfig.api.commands.v1.factories.CommandFactory
import org.polyfrost.oneconfig.utils.v1.MHUtils

class AnnotationCommandFactory : CommandFactory {
    override fun create(obj: Any): Array<LiteralCommandNode<ClientCommandSource>?>? {
        val cls: Class<*> = obj.javaClass
        val command = cls.getAnnotation(Command::class.java) ?: return null

        val help = StringBuilder()
        val primaryName = if (command.value.isEmpty()) cls.getSimpleName() else command.value[0]
        help.append("Help for /").append(primaryName)
        if (command.value.isNotEmpty()) {
            help.append(" (")
            val aliases: Array<String> = command.value
            for (i in aliases.indices) {
                help.append(aliases[i])
                if (i < aliases.size - 1) {
                    help.append(", ")
                }
            }

            help.append(')')
        }

        val builder: LiteralArgumentBuilder<ClientCommandSource> = CommandManager.literal(primaryName)
        setup(true, builder, obj, help, "  /$primaryName")

        val nodes: Array<LiteralCommandNode<ClientCommandSource>?> = arrayOfNulls(max(1, command.value.size))

        builder.then(
            CommandManager.literal("help").executes { ctx: CommandContext<ClientCommandSource> ->
                ctx.getSource().sendFeedback(Component.literal(help.toString()))
                return@executes 1
            }
        )

        nodes[0] = builder.build()
        for (i in 1..<command.value.size) {
            nodes[i] = CommandManager.literal(command.value[i]).executes(builder.command).redirect(nodes[0]).build()
        }

        return nodes
    }

    private fun setup(
        isRoot: Boolean,
        tree: LiteralArgumentBuilder<ClientCommandSource>,
        obj: Any,
        help: StringBuilder,
        stem: String?,
    ) {
        // deferred so the help header is only emitted once a subcommand actually exists
        var isRootFormattingSetup = false

        // the root command is the tree itself rather than a subcommand so it can only be defined once
        var isRootCommandSetup = false

        for (clz in obj.javaClass.declaredClasses) {
            val command =
                clz.getAnnotation<Command?>(Command::class.java) ?: continue

            val aliases: Array<String> = command.value
            val primaryName: String = if (aliases.isEmpty()) clz.getSimpleName() else aliases[0]

            val subTree: LiteralArgumentBuilder<ClientCommandSource> = CommandManager.literal(primaryName)
            setup(false, subTree, MHUtils.instantiate(clz, true).getOrThrow(), help, "$stem $primaryName")

            val subNode = subTree.build()
            tree.then(subNode)
            for (i in 1..<aliases.size) {
                tree.then(CommandManager.literal(aliases[i]).executes(subNode.command).redirect(subNode))
            }
        }

        for (method in obj.javaClass.declaredMethods) {
            val handler = method.getAnnotation<Handler?>(Handler::class.java) ?: continue

            val argumentTypes: List<ArgumentType<*>> = method.parameterTypes.mapNotNull { getArgumentType(it) }
            if (argumentTypes.size != method.parameterCount) {
                LOGGER.error(
                    "Failed to find argument type for parameter {} of method {} in class {}",
                    method.parameters.first { getArgumentType(it.type) == null }.name,
                    method.name,
                    obj.javaClass.name
                )
                continue
            }

            method.setAccessible(true)

            val aliases = handler.value
            val primaryName = if (aliases.isEmpty()) method.name else aliases[0]

            var isSectionApplied = false
            val currentSection = StringBuilder()
            currentSection.append(stem).append(' ')
                .append(primaryName)

            if (method.parameterCount > 0) {
                val paramNames = arrayOfNulls<String>(method.parameterCount)
                val paramTypes = method.parameterTypes
                val params = method.parameters
                val name = params[0].name
                paramNames[0] = name

                val argumentType = argumentTypes[0]

                val chain = mutableListOf<ArgumentBuilder<ClientCommandSource, *>>(argument(name, argumentType))

                if (!isRootFormattingSetup && isRoot) {
                    help.append(':').append('\n')
                    isRootFormattingSetup = true
                }

                isSectionApplied = true
                help.append(currentSection)
                help.append('<')
                help.append(paramNames[0])

                var annotation = params[0].getAnnotation<Param?>(Param::class.java)
                if (annotation != null) {
                    help.append(": ").append(annotation.value)
                }

                for (i in 1..<paramNames.size) {
                    val paramType = argumentTypes[i]
                    val p = params[i]
                    val name = p.getName()
                    help.append(", ").append(name)
                    annotation = p.getAnnotation<Param?>(Param::class.java)
                    if (annotation != null) {
                        help.append(": ").append(annotation.value)
                    }

                    paramNames[i] = name
                    chain += argument(name, paramType)
                }

                help.append('>')
                chain.last().executes { ctx: CommandContext<ClientCommandSource> ->
                    val args = arrayOfNulls<Any>(paramTypes.size)
                    for (i in paramTypes.indices) {
                        args[i] = ctx.getArgument(paramNames[i], paramTypes[i])
                    }
                    try {
                        method.invoke(obj, *args)
                        return@executes 1
                    } catch (e: Exception) {
                        LOGGER.error("Failed to execute command!", e)
                        @Suppress("TooGenericExceptionThrown")
                        throw RuntimeException(e)
                    }
                }

                // then() builds its argument immediately, so the chain has to be linked from the last argument back
                for (i in chain.lastIndex downTo 1) chain[i - 1].then(chain[i])
                val theMethod = chain[0]

                tree.then(CommandManager.literal(method.name).then(theMethod))
                for (s in handler.value) {
                    tree.then(CommandManager.literal(s).then(theMethod))
                }
            } else {
                if (!isRootCommandSetup && aliases.isEmpty()) {
                    isRootCommandSetup = true

                    // the root command gets no help entry of its own
                    tree.executes {
                        try {
                            method.invoke(obj)
                            return@executes 1
                        } catch (e: Exception) {
                            LOGGER.error("Failed to execute command!", e)
                            @Suppress("TooGenericExceptionThrown")
                            throw RuntimeException(e)
                        }
                    }
                } else {
                    if (!isRootFormattingSetup && isRoot) {
                        help.append(':').append('\n')
                        isRootFormattingSetup = true
                    }

                    isSectionApplied = true
                    help.append(currentSection)

                    val executor = BrigadierCommand<ClientCommandSource> {
                        try {
                            method.invoke(obj)
                            return@BrigadierCommand 1
                        } catch (e: Exception) {
                            LOGGER.error("Failed to execute command!", e)
                            @Suppress("TooGenericExceptionThrown")
                            throw RuntimeException(e)
                        }
                    }

                    tree.then(CommandManager.literal(method.name).executes(executor))
                    for (s in aliases) {
                        tree.then(CommandManager.literal(s).executes(executor))
                    }
                }
            }

            if (isSectionApplied) {
                val description = handler.description
                if (!description.isEmpty()) {
                    help.append(": ").append(description)
                } else {
                    help.append(" (no description provided)")
                }

                help.append('\n')
            }
        }
    }

    companion object {
        private val LOGGER: Logger = LogManager.getLogger("OneConfig/BrigaiderTranslator")
    }
}
