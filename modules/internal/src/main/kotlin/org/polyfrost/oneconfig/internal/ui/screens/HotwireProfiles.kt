package org.polyfrost.oneconfig.internal.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.polyfrost.design.ui.a11y.A11y
import org.polyfrost.design.ui.components.ArmedConfirmButton
import org.polyfrost.design.ui.components.Badge
import org.polyfrost.design.ui.components.Checkbox
import org.polyfrost.design.ui.components.Chip
import org.polyfrost.design.ui.components.ControlStyle
import org.polyfrost.design.ui.components.DialogTitle
import org.polyfrost.design.ui.components.ModalDialog
import org.polyfrost.design.ui.components.TextButton
import org.polyfrost.design.ui.components.TextField
import org.polyfrost.design.ui.internal.themes.LocalTheme
import org.polyfrost.oneconfig.api.notifications.v1.Notifications
import org.polyfrost.oneconfig.api.platform.v1.Platform
import org.polyfrost.oneconfig.internal.ui.api.HotwireBridge
import org.polyfrost.oneconfig.internal.ui.components.Text
import org.polyfrost.oneconfig.internal.ui.components.translated
import java.util.concurrent.CompletableFuture

// how Hotwire names the player's own worlds among a profile's servers
private const val SINGLEPLAYER = "singleplayer"

private fun serverName(server: String) = if (server == SINGLEPLAYER) translated("oneconfig.page.hotwire.profiles.singleplayer", "Singleplayer") else server

/**
 * Whether switching to this profile changes anything, which it also does when the mods on now only match it: until then
 * its packs and shader stay away, and Hotwire goes on keeping those on now for the one that is active
 */
internal fun HotwireBridge.Profile.offersSwitch(current: String?) = name != current || !active

/**
 * Hotwire's profiles, which are its own and apart from OneConfig's, as its Profiles page offers them; switching to one
 * goes through [onSwitch], as it's a plan to confirm
 */
@Composable
internal fun ProfilesDialog(bridge: HotwireBridge, onSwitch: (String) -> Unit, onDismiss: () -> Unit) {
    val theme = LocalTheme.current
    // read again after a change made here, which Hotwire's listener only hears of when mods switch
    var reads by remember { mutableIntStateOf(0) }
    val profiles = remember(HotwireBridge.revision, reads) { bridge.profiles() }
    val current = remember(HotwireBridge.revision, reads) { bridge.currentProfile() }
    // the profile being renamed, blank for a new one, or null while no name is being typed
    var naming by remember { mutableStateOf<String?>(null) }
    var name by remember { mutableStateOf("") }
    var refusal by remember { mutableStateOf<String?>(null) }
    // the profile whose servers are shown, or null for the list
    var serversOf by remember { mutableStateOf<String?>(null) }
    var address by remember { mutableStateOf("") }
    // the profile whose mods are edited, or null for the list
    var modsOf by remember { mutableStateOf<String?>(null) }

    fun change(future: CompletableFuture<String>, onDone: () -> Unit = {}) {
        future.whenComplete { refused, error ->
            Platform.screen().runOnUiThread {
                reads++
                val why = (error?.cause ?: error)?.message ?: refused.orEmpty()
                if (why.isBlank()) {
                    refusal = null
                    onDone()
                } else {
                    refusal = why
                    // read out too, as the text under the field isn't
                    A11y.announce(why)
                    if (naming == null) Notifications.error("Hotwire", why)
                }
            }
        }
    }

    fun startNaming(from: String) {
        naming = from
        name = from
        refusal = null
    }

    val back = translated("oneconfig.page.hotwire.add.back", "Back")
    val named = naming
    val serving = profiles.firstOrNull { it.name == serversOf }
    val editing = profiles.firstOrNull { it.name == modsOf }
    when {
        named != null -> {
            val typed = name.trim()
            // Hotwire refuses a name it would have to change into one that's taken, but replaces a profile of the very same name
            val taken = profiles.any { it.name.equals(typed, true) } && !typed.equals(named, true)
            val save = {
                if (named.isEmpty()) change(bridge.saveProfile(typed)) { naming = null } else change(bridge.renameProfile(named, typed)) { naming = null }
            }
            ModalDialog(
                onDismiss = { naming = null },
                title = {
                    DialogTitle(
                        if (named.isEmpty()) {
                            translated("oneconfig.page.hotwire.profiles.new", "New profile from the mods on now")
                        } else {
                            translated("oneconfig.page.hotwire.profiles.rename", "Rename '%s'", named)
                        },
                    )
                },
                buttons = {
                    TextButton(back, { naming = null })
                    TextButton(translated("oneconfig.page.hotwire.profiles.save", "Save"), save, style = ControlStyle.Primary, enabled = typed.isNotEmpty() && !taken)
                },
            ) {
                TextField(
                    name,
                    {
                        name = it
                        refusal = null
                    },
                    Modifier.fillMaxWidth(),
                    placeholder = translated("oneconfig.page.hotwire.profiles.name", "Profile name"),
                    invalid = taken || refusal != null,
                    label = translated("oneconfig.page.hotwire.profiles.name", "Profile name"),
                )
                val problem = if (taken) translated("oneconfig.page.hotwire.profiles.taken", "There's already a profile called '%s'.", typed) else refusal
                problem?.let { Text(it, color = theme.textColor, fontSize = 12.sp) }
            }
        }
        serving != null -> ModalDialog(
            onDismiss = { serversOf = null },
            title = { DialogTitle(translated("oneconfig.page.hotwire.profiles.servers", "Servers for '%s'", serving.name)) },
            buttons = { TextButton(back, { serversOf = null }) },
        ) {
            fun add(server: String) = change(bridge.addProfileServer(serving.name, server)) { address = "" }
            Text(translated("oneconfig.page.hotwire.profiles.servers_line", "Joining one of these switches to this profile."), color = theme.textColorSecondary, fontSize = 13.sp)
            serving.servers.forEach { server ->
                val shown = serverName(server)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(shown, Modifier.weight(1f), theme.textColor, fontSize = 13.sp)
                    val remove = translated("oneconfig.page.hotwire.profiles.remove", "Remove")
                    TextButton(remove, { change(bridge.removeProfileServer(serving.name, server)) }, contentDescription = "$remove: $shown")
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextField(
                    address,
                    { address = it },
                    Modifier.weight(1f),
                    placeholder = translated("oneconfig.page.hotwire.profiles.server_hint", "Server address, * for any part"),
                    label = translated("oneconfig.page.hotwire.profiles.server_address", "Server address"),
                )
                TextButton(translated("oneconfig.page.hotwire.profiles.add", "Add"), { add(address.trim()) }, enabled = address.isNotBlank())
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                bridge.serverAddress?.takeIf { it !in serving.servers }?.let { joined ->
                    TextButton(translated("oneconfig.page.hotwire.profiles.add_joined", "Add %s", joined), { add(joined) })
                }
                if (SINGLEPLAYER !in serving.servers) {
                    TextButton(translated("oneconfig.page.hotwire.profiles.add_singleplayer", "Add singleplayer"), { add(SINGLEPLAYER) })
                }
            }
        }
        editing != null -> ModalDialog(
            onDismiss = { modsOf = null },
            title = { DialogTitle(translated("oneconfig.page.hotwire.profiles.mods", "Mods in '%s'", editing.name)) },
            buttons = { TextButton(back, { modsOf = null }) },
        ) {
            // the ones a profile keeps, as libraries and jars inside other mods go on and off with what needs them
            val mods = remember(HotwireBridge.revision) { bridge.mods().filter { !it.nested && !it.library }.sortedBy { it.name.lowercase() } }
            Text(
                translated("oneconfig.page.hotwire.profiles.mods_line", "Ticked mods are on in this profile. Nothing switches until you switch to it."),
                color = theme.textColorSecondary,
                fontSize = 13.sp,
            )
            mods.forEach { mod ->
                val on = mod.id in editing.modsOn
                // the checkbox's label is only read out, so the name shows beside it
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Checkbox(on, { change(bridge.setProfileMod(editing.name, mod.id, it)) }, label = mod.name)
                    Text(mod.name, color = theme.textColor, fontSize = 13.sp)
                }
            }
        }
        else -> ModalDialog(
            onDismiss = onDismiss,
            // each row holds a profile's buttons beside its name
            width = 640.dp,
            title = { DialogTitle(translated("oneconfig.page.hotwire.profiles.title", "Hotwire profiles")) },
            buttons = {
                TextButton(back, onDismiss)
                TextButton(translated("oneconfig.page.hotwire.profiles.new", "New profile from the mods on now"), { startNaming("") }, style = ControlStyle.Primary)
            },
        ) {
            // apart from OneConfig's own profiles, which hold settings rather than which mods are on
            Text(
                translated("oneconfig.page.hotwire.profiles.about", "Each Hotwire profile keeps a set of mods on. They're apart from OneConfig's profiles, which keep your settings."),
                color = theme.textColorSecondary,
                fontSize = 13.sp,
            )
            if (profiles.isEmpty()) {
                Text(translated("oneconfig.page.hotwire.profiles.none", "No saved profiles yet."), color = theme.textColorSecondary, fontSize = 13.sp)
            }
            profiles.forEach { profile ->
                // a button armed to delete stays with its profile when the rows move
                key(profile.name) {
                    ProfileRow(
                        profile,
                        current = profile.name == current,
                        switches = profile.offersSwitch(current),
                        onSwitch = { onSwitch(profile.name) },
                        onRename = { startNaming(profile.name) },
                        onServers = { serversOf = profile.name },
                        onMods = { modsOf = profile.name },
                        onDelete = { change(bridge.deleteProfile(profile.name)) },
                        onLooks = { packs, shader -> change(bridge.setProfileLooks(profile.name, packs, shader)) },
                    )
                }
            }
        }
    }
}

@Composable
private fun ProfileRow(
    profile: HotwireBridge.Profile,
    current: Boolean,
    switches: Boolean,
    onSwitch: () -> Unit,
    onRename: () -> Unit,
    onServers: () -> Unit,
    onMods: () -> Unit,
    onDelete: () -> Unit,
    onLooks: (packs: Boolean, shader: Boolean) -> Unit,
) {
    val theme = LocalTheme.current
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            // a long name wraps instead of pushing the buttons out
            Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(profile.name, Modifier.weight(1f, fill = false), theme.textColor, fontSize = 14.sp)
                if (current) Badge(translated("oneconfig.page.hotwire.profiles.current", "Current"))
            }
            val switch = translated("oneconfig.page.hotwire.profiles.switch", "Switch")
            if (switches) TextButton(switch, onSwitch, style = ControlStyle.Primary, contentDescription = "$switch: ${profile.name}")
            val rename = translated("oneconfig.page.hotwire.profiles.rename_button", "Rename")
            TextButton(rename, onRename, contentDescription = "$rename: ${profile.name}")
            val mods = translated("oneconfig.page.hotwire.profiles.mods_button", "Edit mods")
            TextButton(mods, onMods, contentDescription = "$mods: ${profile.name}")
            val servers = translated("oneconfig.page.hotwire.profiles.servers_button", "Servers")
            TextButton(servers, onServers, contentDescription = "$servers: ${profile.name}")
            ArmedConfirmButton(translated("oneconfig.page.hotwire.profiles.delete", "Delete"), onDelete)
        }
        Text(
            listOfNotNull(
                translated("oneconfig.page.hotwire.profiles.mods_on", "%s mods on", profile.modsOn.size),
                profile.servers.takeIf { it.isNotEmpty() }?.let {
                    translated("oneconfig.page.hotwire.profiles.joins", "Switched to on joining %s", it.joinToString(", ", transform = ::serverName))
                },
            ).joinToString(" · "),
            color = theme.textColorSecondary,
            fontSize = 12.sp,
        )
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(translated("oneconfig.page.hotwire.profiles.looks", "Switching to it brings back its"), color = theme.textColorSecondary, fontSize = 12.sp)
            Chip(translated("oneconfig.page.hotwire.profiles.packs", "Resource packs"), profile.packs, { onLooks(!profile.packs, profile.shader) })
            Chip(translated("oneconfig.page.hotwire.profiles.shader", "Shader"), profile.shader, { onLooks(profile.packs, !profile.shader) })
        }
    }
}
