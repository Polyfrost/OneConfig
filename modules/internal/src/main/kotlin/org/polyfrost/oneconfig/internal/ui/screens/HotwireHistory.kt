package org.polyfrost.oneconfig.internal.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.polyfrost.design.ui.components.DialogTitle
import org.polyfrost.design.ui.components.ModalDialog
import org.polyfrost.design.ui.components.TextButton
import org.polyfrost.design.ui.internal.themes.LocalTheme
import org.polyfrost.oneconfig.internal.ui.api.HotwireBridge
import org.polyfrost.oneconfig.internal.ui.api.HotwireBridge.SwitchEntry.Cause
import org.polyfrost.oneconfig.internal.ui.components.Text
import org.polyfrost.oneconfig.internal.ui.components.translated
import org.polyfrost.oneconfig.utils.v1.Formatters
import java.time.Instant

/** Who had a switch made, in the words of Hotwire's history */
private val HotwireBridge.SwitchEntry.who: String
    get() = when (cause) {
        Cause.Player -> translated("oneconfig.page.hotwire.history.by.player", "by you")
        Cause.Mod -> by.takeIf { it.isNotBlank() }?.let { translated("oneconfig.page.hotwire.history.by.mod", "by %s", it) }
            ?: translated("oneconfig.page.hotwire.history.by.other_mod", "by another mod")
        Cause.Profile -> translated("oneconfig.page.hotwire.history.by.profile", "by the profile %s", by)
        Cause.AntiCrash -> translated("oneconfig.page.hotwire.history.by.anti_crash", "by Anti-Crash after a crash")
        Cause.Update -> translated("oneconfig.page.hotwire.history.by.update", "by an update")
    }

/** The switches Hotwire remembers, newest first, as its History page lists them */
@Composable
internal fun HistoryDialog(bridge: HotwireBridge, onDismiss: () -> Unit) {
    val theme = LocalTheme.current
    val entries = remember(HotwireBridge.revision) { bridge.history() }
    val mods = remember(HotwireBridge.revision) { bridge.mods().associateBy { it.id } }
    ModalDialog(
        onDismiss = onDismiss,
        title = { DialogTitle(translated("oneconfig.page.hotwire.history.title", "History")) },
        buttons = { TextButton(translated("oneconfig.page.hotwire.add.back", "Back"), onDismiss) },
    ) {
        if (entries.isEmpty()) {
            Text(translated("oneconfig.page.hotwire.history.none", "Nothing has been switched yet."), color = theme.textColorSecondary, fontSize = 13.sp)
        }
        entries.forEach { entry ->
            val mod = mods[entry.modId]
            val name = mod?.name ?: entry.modId
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                ModIcon(bridge, entry.modId, mod?.version.orEmpty(), 32)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        if (entry.off) {
                            translated("oneconfig.page.hotwire.history.off", "Turned off %s %s", name, entry.who)
                        } else {
                            translated("oneconfig.page.hotwire.history.on", "Turned on %s %s", name, entry.who)
                        },
                        color = theme.textColor,
                        fontSize = 13.sp,
                    )
                    Text(Formatters.relativeTime(Instant.ofEpochMilli(entry.atMillis)), color = theme.textColorSecondary, fontSize = 12.sp)
                }
            }
        }
    }
}
