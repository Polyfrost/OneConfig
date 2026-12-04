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
import org.polyfrost.oneconfig.api.notifications.v1.Notifications
import org.polyfrost.oneconfig.api.ui.v1.a11y.A11y
import org.polyfrost.oneconfig.api.ui.v1.components.DialogTitle
import org.polyfrost.oneconfig.api.ui.v1.components.ModalDialog
import org.polyfrost.oneconfig.api.ui.v1.components.TextButton
import org.polyfrost.oneconfig.internal.ui.api.HotwireBridge
import org.polyfrost.oneconfig.internal.ui.api.HotwireBridge.PendingTask.Kind
import org.polyfrost.oneconfig.internal.ui.components.Text
import org.polyfrost.oneconfig.internal.ui.components.translated
import org.polyfrost.oneconfig.internal.ui.themes.LocalTheme

/** What a pending task does when the game closes, and what undoing it is called, in the words of Hotwire's Pending tasks */
private val Kind.what: Pair<String, String>
    get() = when (this) {
        Kind.Update -> translated("oneconfig.page.hotwire.pending.update", "Updates when you close the game.") to
            translated("oneconfig.page.hotwire.add.cancel", "Cancel")
        Kind.OffAtStart -> translated("oneconfig.page.hotwire.pending.off_at_start", "Turns off when you close the game, and stays off until you turn it back on.") to
            translated("oneconfig.page.hotwire.pending.undo", "Undo")
        Kind.Copied -> translated("oneconfig.page.hotwire.pending.copied", "Added live, and copied into your mods folder so it loads next time too. Undo to remove the copy.") to
            translated("oneconfig.page.hotwire.pending.undo", "Undo")
        Kind.Revertable -> translated("oneconfig.page.hotwire.pending.revertable", "Its earlier version is set aside. Revert to put it back when you close the game.") to
            translated("oneconfig.page.hotwire.pending.revert", "Revert")
    }

/** The changes Hotwire finishes when the game closes, each of which can be undone, as its own Pending tasks page offers */
@Composable
internal fun PendingDialog(bridge: HotwireBridge, tasks: List<HotwireBridge.PendingTask>, onDismiss: () -> Unit) {
    val theme = LocalTheme.current
    // the icon a task shows is the installed jar's, which the icons are kept by
    val versions = remember(HotwireBridge.revision) { bridge.mods().associate { it.id to it.version } }
    ModalDialog(
        onDismiss = onDismiss,
        title = { DialogTitle(translated("oneconfig.page.hotwire.pending.title", "Pending tasks")) },
        buttons = { TextButton(translated("oneconfig.page.hotwire.add.back", "Back"), onDismiss) },
    ) {
        if (tasks.isEmpty()) {
            Text(translated("oneconfig.page.hotwire.pending.none", "Nothing is waiting for the next launch."), color = theme.textColorSecondary, fontSize = 13.sp)
        }
        // in the order of Hotwire's own page
        tasks.sortedBy { it.kind.ordinal }.forEach { task ->
            val (what, undo) = task.kind.what
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                ModIcon(bridge, task.modId, versions[task.modId].orEmpty(), 32)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(task.name, color = theme.textColor, fontSize = 14.sp)
                    Text(what, color = theme.textColorSecondary, fontSize = 12.sp)
                }
                TextButton(undo, {
                    if (bridge.cancelPendingTask(task.modId)) {
                        HotwireBridge.invalidate()
                    } else {
                        val failed = translated("oneconfig.page.hotwire.pending.failed", "Hotwire couldn't undo that for %s.", task.name)
                        // read out too, as notifications aren't
                        A11y.announce(failed)
                        Notifications.error("Hotwire", failed)
                    }
                }, contentDescription = "$undo: ${task.name}")
            }
        }
    }
}
