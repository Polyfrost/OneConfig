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
/*import com.mojang.brigadier.CommandDispatcher
import net.ornithemc.osl.commands.api.client.ClientCommandEvents

/^*
 * Callback for when client commands are registered to the dispatcher.
 *
 * To register some commands, you would register an event listener and implement the callback.
 *
 * See [ClientCommands] for more details and an example.
 ^/
fun interface ClientCommandRegistrationCallback {

    /^*
     * Called when registering client commands.
     *
     * @param dispatcher the command dispatcher to register commands to
     * @param buildContext object exposing access to the game's holders
     ^/
    fun register(dispatcher: CommandDispatcher<FabricClientCommandSource>, buildContext: Any?)

    class Event {
        // OSL's command source implements FabricClientCommandSource through Mixin_OslClientCommandSource
        @Suppress("UNCHECKED_CAST")
        fun register(callback: ClientCommandRegistrationCallback) {
            ClientCommandEvents.REGISTER_COMMANDS.register { commands, _, context ->
                callback.register(commands as CommandDispatcher<FabricClientCommandSource>, context)
            }
        }
    }

    companion object {
        @JvmField val EVENT: Event = Event()
    }
}
*///?}
