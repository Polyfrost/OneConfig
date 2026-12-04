package org.polyfrost.oneconfig.internal.ui.screens

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.sp
import org.polyfrost.oneconfig.api.ui.v1.a11y.Announce
import org.polyfrost.oneconfig.api.ui.v1.components.ControlStyle
import org.polyfrost.oneconfig.api.ui.v1.components.DialogTitle
import org.polyfrost.oneconfig.api.ui.v1.components.ModalDialog
import org.polyfrost.oneconfig.api.ui.v1.components.TextButton
import org.polyfrost.oneconfig.internal.ui.components.Text
import org.polyfrost.oneconfig.internal.ui.components.translated
import org.polyfrost.oneconfig.internal.ui.themes.LocalTheme

/** A first look at the Hotwire page, as Hotwire's own tour gives its screen */
@Composable
internal fun HotwireTour(onDone: () -> Unit) {
    val theme = LocalTheme.current
    val steps = listOf(
        translated("oneconfig.page.hotwire.tour.switch.title", "Mods switch while you play") to translated(
            "oneconfig.page.hotwire.tour.switch.text",
            "Pick up to %s mods and turn them off or on right there in your world, no restart. A lock on a mod says why Hotwire won't switch it.",
            MaxSwitchedMods,
        ),
        translated("oneconfig.page.hotwire.tour.add.title", "Add and update mods") to translated(
            "oneconfig.page.hotwire.tour.add.text",
            "Add mods from Modrinth or a jar and update them without leaving the game. What has to wait for your next launch shows under Pending.",
        ),
        translated("oneconfig.page.hotwire.tour.report.title", "Something went wrong?") to translated(
            "oneconfig.page.hotwire.tour.report.text",
            "If a mod acts up after Hotwire touched it, tell Hotwire's developer, not the mod's. Bug report makes one file with the game log and what Hotwire did.",
        ),
    )
    var at by remember { mutableIntStateOf(0) }
    val (title, text) = steps[at]
    val last = at == steps.lastIndex
    ModalDialog(
        onDismiss = onDone,
        title = { DialogTitle(title) },
        buttons = {
            if (!last) TextButton(translated("oneconfig.page.hotwire.tour.skip", "Skip"), onDone)
            if (at > 0) TextButton(translated("oneconfig.page.hotwire.add.back", "Back"), { at-- })
            TextButton(
                if (last) translated("oneconfig.page.hotwire.tour.done", "Done") else translated("oneconfig.page.hotwire.tour.next", "Next"),
                { if (last) onDone() else at++ },
                style = ControlStyle.Primary,
            )
        },
    ) {
        // read out as each step shows, as the narrator reads only controls
        Announce("$title $text")
        Text(text, color = theme.textColor, fontSize = 13.sp)
        Text("${at + 1} / ${steps.size}", color = theme.textColorSecondary, fontSize = 12.sp)
    }
}
