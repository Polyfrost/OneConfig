package org.polyfrost.oneconfig.internal.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.polyfrost.design.ui.components.Checkbox
import org.polyfrost.design.ui.components.ControlStyle
import org.polyfrost.design.ui.components.DialogTitle
import org.polyfrost.design.ui.components.ModalDialog
import org.polyfrost.design.ui.components.TextButton
import org.polyfrost.design.ui.internal.themes.LocalTheme
import org.polyfrost.oneconfig.internal.ui.api.HotwireBridge
import org.polyfrost.oneconfig.internal.ui.components.Text
import org.polyfrost.oneconfig.internal.ui.components.translated

/** How another player's mods differ from these, by the groups Hotwire's Players page sorts them into */
internal class ModDifferences(player: HotwireBridge.OtherPlayer, mine: Map<String, HotwireBridge.ModState>) {
    val toAdd = player.mods.filter { it.id !in mine && it.project.isNotBlank() }
    val notOnModrinth = player.mods.filter { it.id !in mine && it.project.isBlank() }
    val toTurnOn = player.mods.filter { mine[it.id]?.let { own -> it.on && !own.on } == true }
    val toTurnOff = player.mods.filter { mine[it.id]?.let { own -> !it.on && own.on } == true }
    val otherVersion = player.mods.filter { mine[it.id]?.let { own -> own.version != it.version } == true }

    /** How many mods differ, where one both off and at another version counts once */
    val count = listOf(toAdd, notOnModrinth, toTurnOn, toTurnOff, otherVersion).flatten().distinctBy { it.id }.size

    /** How many of them Hotwire's match changes, which leaves versions and what isn't on Modrinth alone */
    val matchable = toAdd.size + toTurnOn.size + toTurnOff.size
}

/** The others in this world and how their mods differ, as Hotwire's Players page shows them; matching one goes through [onMatch], as it's a plan to confirm */
@Composable
internal fun PlayersDialog(bridge: HotwireBridge, onMatch: (player: HotwireBridge.OtherPlayer, adds: Boolean) -> Unit, onDismiss: () -> Unit) {
    val theme = LocalTheme.current
    val players = remember(HotwireBridge.playersRevision) { bridge.players() }
    var sharing by remember { mutableStateOf(bridge.sharingMods) }
    val mine = remember(HotwireBridge.revision) { bridge.mods().associateBy { it.id } }
    ModalDialog(
        onDismiss = onDismiss,
        title = { DialogTitle(translated("oneconfig.page.hotwire.players.title", "Players in this world")) },
        buttons = { TextButton(translated("oneconfig.page.hotwire.add.back", "Back"), onDismiss) },
    ) {
        // the checkbox's label is only read out, so the text shows beside it
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            val share = translated("oneconfig.page.hotwire.players.share", "Share my mods, so others in a world see which ones you have")
            Checkbox(sharing, { if (bridge.shareMods(it)) sharing = it }, label = share)
            Text(share, color = theme.textColor, fontSize = 13.sp)
        }
        if (players.isEmpty()) {
            Text(
                translated(
                    "oneconfig.page.hotwire.players.nobody",
                    "No one else here shares their mods. Players show up here in a world hosted by someone who has Hotwire.",
                ),
                color = theme.textColorSecondary,
                fontSize = 13.sp,
            )
        }
        players.forEach { player ->
            val differences = ModDifferences(player, mine)
            val summary = when {
                !player.sharing -> translated("oneconfig.page.hotwire.players.not_sharing", "%s keeps their mods to themselves.", player.name)
                differences.count == 0 -> translated("oneconfig.page.hotwire.players.same", "%s has the same mods as you.", player.name)
                else -> translated("oneconfig.page.hotwire.players.differ", "%s differs from you in %s mods.", player.name, differences.count)
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(summary, Modifier.weight(1f), theme.textColor, fontSize = 14.sp)
                if (player.sharing && differences.matchable > 0) {
                    val match = translated("oneconfig.page.hotwire.players.match_all", "Match all %s", differences.matchable)
                    TextButton(match, {
                        // Hotwire also adds the ones that were off since before the game started
                        onMatch(player, differences.toAdd.isNotEmpty() || differences.toTurnOn.isNotEmpty())
                    }, style = ControlStyle.Primary, contentDescription = "$match: ${player.name}")
                }
            }
            if (player.sharing) {
                fun named(mods: List<HotwireBridge.OtherPlayer.Mod>) = mods.map { mine[it.id]?.name ?: it.id }
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    listOf(
                        // theirs alone, which only they have a name for, so they go by id
                        translated("oneconfig.page.hotwire.players.group.add", "They have, you don't") to differences.toAdd.map { it.id },
                        translated("oneconfig.page.hotwire.players.group.on", "On for them, off for you") to named(differences.toTurnOn),
                        translated("oneconfig.page.hotwire.players.group.off", "Off for them, on for you") to named(differences.toTurnOff),
                        translated("oneconfig.page.hotwire.players.group.version", "Another version") to differences.otherVersion.map {
                            translated("oneconfig.page.hotwire.players.versions", "%s (yours %s, theirs %s)", mine[it.id]?.name ?: it.id, mine[it.id]?.version.orEmpty(), it.version)
                        },
                        translated("oneconfig.page.hotwire.players.group.not_on_modrinth", "They have, not on Modrinth") to differences.notOnModrinth.map { it.id },
                    ).filter { it.second.isNotEmpty() }.forEach { (title, mods) ->
                        Text("$title: ${mods.joinToString(", ")}", color = theme.textColorSecondary, fontSize = 12.sp)
                    }
                }
            }
        }
    }
}
