package org.polyfrost.oneconfig.internal.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.polyfrost.design.ui.a11y.A11y
import org.polyfrost.design.ui.components.ArmedConfirmButton
import org.polyfrost.design.ui.components.DialogTitle
import org.polyfrost.design.ui.components.ModalDialog
import org.polyfrost.design.ui.components.TextButton
import org.polyfrost.design.ui.internal.themes.LocalTheme
import org.polyfrost.oneconfig.api.notifications.v1.Notifications
import org.polyfrost.oneconfig.internal.ui.api.HotwireBridge
import org.polyfrost.oneconfig.internal.ui.api.HotwireBridge.PendingTask.Kind
import org.polyfrost.oneconfig.internal.ui.components.Text
import org.polyfrost.oneconfig.internal.ui.components.translated

/** What a pending task does when the game closes, in the words of Hotwire's Pending tasks */
private val HotwireBridge.PendingTask.what: String
    get() = when (kind) {
        Kind.Update -> newVersion?.let { translated("oneconfig.page.hotwire.pending.update_to", "Installs version %s when you close the game.", it) }
            ?: translated("oneconfig.page.hotwire.pending.update", "Installs when you close the game.")
        Kind.OffAtStart -> translated("oneconfig.page.hotwire.pending.off_at_start", "Turns off when you close the game, and stays off until you turn it back on.")
        Kind.Copied -> translated("oneconfig.page.hotwire.pending.copied", "Added live, and copied into your mods folder so it loads next time too. Undo to remove the copy.")
        Kind.Revertable -> oldVersion?.let { translated("oneconfig.page.hotwire.pending.revertable_version", "%s is set aside. Revert to put it back when you close the game.", it) }
            ?: translated("oneconfig.page.hotwire.pending.revertable", "Its earlier version is set aside. Revert to put it back when you close the game.")
    }

/**
 * The tasks that can be undone now: Hotwire undoes the first one of a mod, whichever was meant, so a later one has to
 * wait for it, while a revert has a call of its own
 */
internal fun List<HotwireBridge.PendingTask>.undoable() = filter { it.kind == Kind.Revertable } + filter { it.kind != Kind.Revertable }.distinctBy { it.modId }

/** Says Hotwire couldn't do [what], as a toast and read out, as notifications aren't */
private fun notifyFailed(what: String) {
    A11y.announce(what)
    Notifications.error("Hotwire", what)
}

/** The changes Hotwire finishes when the game closes, each of which can be undone, as its own Pending tasks page offers */
@Composable
internal fun PendingDialog(bridge: HotwireBridge, tasks: List<HotwireBridge.PendingTask>, onDismiss: () -> Unit) {
    val theme = LocalTheme.current
    // the icon a task shows is the installed jar's, which the icons are kept by
    val versions = remember(HotwireBridge.revision) { bridge.mods().associate { it.id to it.version } }
    val cleanUp = translated("oneconfig.page.hotwire.pending.clean_up", "Clean up")
    val confirmCleanUp = translated("oneconfig.page.hotwire.pending.clean_up_confirm", "Delete all earlier versions?")

    fun cleanUp(cleaned: List<HotwireBridge.PendingTask>) {
        val failed = cleaned.filterNot { bridge.cleanUpEarlierVersions(it.modId) }
        if (failed.isEmpty()) {
            Notifications.success("Hotwire", translated("oneconfig.page.hotwire.pending.cleaned", "Earlier versions deleted."))
        } else {
            notifyFailed(translated("oneconfig.page.hotwire.pending.clean_up_failed", "Hotwire couldn't delete the earlier versions of %s.", failed.joinToString(", ") { it.name }))
        }
        HotwireBridge.invalidate()
    }

    ModalDialog(
        onDismiss = onDismiss,
        // each row holds a task's buttons beside what it does
        width = 640.dp,
        title = { DialogTitle(translated("oneconfig.page.hotwire.pending.title", "Pending tasks")) },
        buttons = {
            TextButton(translated("oneconfig.page.hotwire.add.back", "Back"), onDismiss)
            // one by one, as cleaning up every mod at once also deletes the versions that queued reverts put back
            val earlier = tasks.filter { it.kind == Kind.Revertable }
            if (earlier.size > 1) {
                // armed for these mods only
                key(earlier.map { it.modId }) {
                    ArmedConfirmButton(translated("oneconfig.page.hotwire.pending.clean_up_all", "Clean up all"), { cleanUp(earlier) }, armedText = confirmCleanUp)
                }
            }
        },
    ) {
        if (tasks.isEmpty()) {
            Text(translated("oneconfig.page.hotwire.pending.none", "Nothing is waiting for the next launch."), color = theme.textColorSecondary, fontSize = 13.sp)
        }
        val undoable = tasks.undoable()
        // in the order of Hotwire's own page
        tasks.sortedBy { it.kind.ordinal }.forEach { task ->
            val revertable = task.kind == Kind.Revertable
            val undo = when {
                revertable -> task.oldVersion?.let { translated("oneconfig.page.hotwire.pending.revert_to", "Revert to %s", it) }
                    ?: translated("oneconfig.page.hotwire.pending.revert", "Revert")
                task.kind == Kind.Update -> translated("oneconfig.page.hotwire.add.cancel", "Cancel")
                else -> translated("oneconfig.page.hotwire.pending.undo", "Undo")
            }
            // a button armed to delete stays with its mod when the rows move
            key(task.modId, task.kind) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    ModIcon(bridge, task.modId, versions[task.modId].orEmpty(), 32)
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(task.name, color = theme.textColor, fontSize = 14.sp)
                        Text(task.what, color = theme.textColorSecondary, fontSize = 12.sp)
                        if (task.closeFailure.isNotBlank()) {
                            Text(
                                translated("oneconfig.page.hotwire.pending.close_failed", "Last time the game closed, this didn't work: %s", task.closeFailure),
                                color = theme.textColor,
                                fontSize = 12.sp,
                            )
                        }
                    }
                    if (revertable) ArmedConfirmButton(cleanUp, { cleanUp(listOf(task)) }, armedText = confirmCleanUp)
                    if (task in undoable) TextButton(undo, {
                        // a second click before this is drawn again mustn't undo the mod's next task
                        val stillNext = bridge.pendingTasks().undoable().any { it.modId == task.modId && it.kind == task.kind }
                        // a set-aside version goes back by a revert, which Hotwire's undo leaves alone
                        if (!stillNext || if (revertable) bridge.revertPendingTask(task.modId) else bridge.cancelPendingTask(task.modId)) {
                            if (task.kind == Kind.Update) HotwireUpdates.forgetUnlessChecked()
                            HotwireBridge.invalidate()
                        } else {
                            notifyFailed(translated("oneconfig.page.hotwire.pending.failed", "Hotwire couldn't undo that for %s.", task.name))
                        }
                    }, contentDescription = "$undo: ${task.name}")
                }
            }
        }
    }
}
