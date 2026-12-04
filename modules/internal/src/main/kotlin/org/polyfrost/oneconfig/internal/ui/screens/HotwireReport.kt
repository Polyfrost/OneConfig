package org.polyfrost.oneconfig.internal.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.polyfrost.oneconfig.api.platform.v1.DesktopHelper
import org.polyfrost.oneconfig.api.platform.v1.Platform
import org.polyfrost.oneconfig.api.ui.v1.a11y.Announce
import org.polyfrost.oneconfig.api.ui.v1.components.ControlStyle
import org.polyfrost.oneconfig.api.ui.v1.components.DialogTitle
import org.polyfrost.oneconfig.api.ui.v1.components.ModalDialog
import org.polyfrost.oneconfig.api.ui.v1.components.TextButton
import org.polyfrost.oneconfig.internal.ui.api.HotwireBridge
import org.polyfrost.oneconfig.internal.ui.components.Icon
import org.polyfrost.oneconfig.internal.ui.components.Text
import org.polyfrost.oneconfig.internal.ui.components.translated
import org.polyfrost.oneconfig.internal.ui.themes.LocalTheme
import java.net.URI
import java.nio.file.Path

// where Hotwire's own Report page sends players for help
private const val HOTWIRE_DISCORD = "https://discord.gg/NR5cSrvSDA"

/** Hotwire's bug report as its own Report page makes it: one zip with the game log and what Hotwire did, for its developer */
@Composable
internal fun ReportDialog(bridge: HotwireBridge, onDismiss: () -> Unit) {
    val theme = LocalTheme.current
    // null until the report was asked for, then the zip or why it couldn't be written
    var report by remember { mutableStateOf<Result<Path>?>(null) }
    var making by remember { mutableStateOf(false) }
    val newer = remember { bridge.newerHotwire() }
    val file = report?.getOrNull()
    ModalDialog(
        onDismiss = onDismiss,
        title = {
            DialogTitle(
                if (file == null) {
                    translated("oneconfig.page.hotwire.report.title", "Bug report")
                } else {
                    translated("oneconfig.page.hotwire.report.ready", "Your bug report is ready")
                },
            )
        },
        buttons = {
            if (file == null) {
                TextButton(translated("oneconfig.page.hotwire.report.discord", "Join Hotwire's Discord"), {
                    DesktopHelper.browse(URI(HOTWIRE_DISCORD))
                })
                TextButton(translated("oneconfig.page.hotwire.report.make", "Make the report"), {
                    making = true
                    bridge.writeReport("the player asked for one on its Hotwire page").whenComplete { path, error ->
                        Platform.screen().runOnUiThread {
                            making = false
                            report = if (path != null) Result.success(path) else Result.failure(error.cause ?: error)
                        }
                    }
                }, style = ControlStyle.Primary, enabled = !making)
            } else {
                TextButton(translated("oneconfig.page.hotwire.report.copy", "Copy bug report"), { copyReportFile(file) })
                TextButton(translated("oneconfig.page.hotwire.report.open_folder", "Open folder"), {
                    DesktopHelper.open(file.parent.toFile())
                }, style = ControlStyle.Primary)
            }
        },
    ) {
        val lines = when {
            file != null -> listOf(
                file.toString(),
                translated("oneconfig.page.hotwire.report.send", "Send that file to Hotwire's developer. Nothing is sent automatically."),
                translated("oneconfig.page.hotwire.report.holds", "It holds the game log and what Hotwire did, with your name and login taken out."),
            )
            else -> listOfNotNull(
                translated("oneconfig.page.hotwire.report.about", "Something went wrong? Make a report: one file with the game log and what Hotwire did."),
                report?.exceptionOrNull()?.let {
                    translated("oneconfig.page.hotwire.report.failed", "The bug report couldn't be written: %s", it.message.orEmpty())
                },
            )
        }
        val outdated = newer.takeIf { it.isNotBlank() && file == null }?.let {
            translated(
                "oneconfig.page.hotwire.report.outdated",
                "You're on Hotwire %s and %s is out. Update Hotwire first, this may already be fixed.",
                hotwireInfo()?.version?.substringBefore('+').orEmpty(),
                it.substringBefore('+'),
            )
        }
        // read out when it changes, as the narrator reads only controls
        Announce((lines + listOfNotNull(outdated)).joinToString(" "))
        lines.forEachIndexed { at, line ->
            // the path is what the rest is about, so it stands out from the explanation under it
            Text(line, color = if (file != null && at == 0) theme.textColor else theme.textColorSecondary, fontSize = 13.sp)
        }
        outdated?.let {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon("warning", color = theme.textColor, modifier = Modifier.size(16.dp))
                Text(it, color = theme.textColor, fontSize = 13.sp)
            }
        }
    }
}
