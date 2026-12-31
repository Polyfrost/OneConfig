package org.polyfrost.oneconfig.internal.ui.screens

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.sp
import org.polyfrost.design.ui.a11y.Announce
import org.polyfrost.design.ui.components.ControlStyle
import org.polyfrost.design.ui.components.DialogTitle
import org.polyfrost.design.ui.components.ModalDialog
import org.polyfrost.design.ui.components.TextButton
import org.polyfrost.design.ui.internal.themes.LocalTheme
import org.polyfrost.oneconfig.internal.ui.api.HotwireBridge
import org.polyfrost.oneconfig.internal.ui.components.Text
import org.polyfrost.oneconfig.internal.ui.components.translated

// the settings Hotwire's own onboarding has the player pick before anything else
private const val OFF_LASTS = "off-lasts"
private const val ANTI_CRASH = "anti-crash"
private const val ANTI_CRASH_ON = 1

/**
 * A first look at the Hotwire page, as Hotwire's own tour gives its screen, ending in the two things Hotwire's onboarding
 * has the player pick, after which Hotwire's own onboarding is skipped
 */
@Composable
internal fun HotwireTour(bridge: HotwireBridge, onDone: () -> Unit) {
    val theme = LocalTheme.current
    val steps = listOf(
        translated("oneconfig.page.hotwire.tour.switch.title", "Mods switch while you play") to translated(
            "oneconfig.page.hotwire.tour.switch.text",
            "Pick up to %s mods and turn them off or on right there in your world, no restart. A lock on a mod says why Hotwire won't switch it.",
            MaxSwitchedMods,
        ),
        translated("oneconfig.page.hotwire.tour.profiles.title", "Hotwire profiles") to translated(
            "oneconfig.page.hotwire.tour.profiles.text",
            "Save which mods are on as a profile and jump between them in one click, or have joining a server switch to one. They're apart from OneConfig's profiles, which keep your settings.",
        ),
        translated("oneconfig.page.hotwire.tour.add.title", "Add and update mods") to translated(
            "oneconfig.page.hotwire.tour.add.text",
            "Add mods from Modrinth or a jar and update them without leaving the game. What has to wait for your next launch shows under Pending.",
        ),
        translated("oneconfig.page.hotwire.tour.report.title", "Something went wrong?") to translated(
            "oneconfig.page.hotwire.tour.report.text",
            "If a mod acts up after Hotwire touched it, tell Hotwire's developer, not the mod's. Bug report makes one file with the game log and what Hotwire did, and Find the broken mod in the page's menu tracks down which mod it is.",
        ),
    )
    val choices = remember {
        val all = bridge.settings().flatMap { it.settings }.associateBy { it.id }
        listOf(OFF_LASTS, ANTI_CRASH).mapNotNull { all[it] }.takeIf { it.size == 2 }
    }
    val picked = remember {
        mutableStateMapOf<String, Int>().apply {
            // suggested to a new player, as Hotwire does, while a choice that was made stays as it is
            if (!bridge.firstChoicesMade) put(ANTI_CRASH, ANTI_CRASH_ON)
        }
    }
    var step by remember { mutableIntStateOf(0) }
    // the step the buttons are drawn for, so a second click before they're drawn again goes nowhere further
    val at = step
    val choosing = at == steps.size
    val last = if (choices == null) at == steps.lastIndex else choosing

    fun finish() {
        choices?.forEach { setting -> picked[setting.id]?.let { choose(bridge, setting, it) } }
        // only once the choices are made, as skipping marks them made
        if (choices != null) bridge.skipOnboarding()
        onDone()
    }

    val (title, text) = if (choosing) {
        translated("oneconfig.page.hotwire.tour.choices.title", "Pick two things before you start") to
            translated("oneconfig.page.hotwire.tour.choices.text", "You can change both in Hotwire's settings, in the page's menu.")
    } else {
        steps[at]
    }
    ModalDialog(
        onDismiss = onDone,
        title = { DialogTitle(title) },
        buttons = {
            // skipping the tour still leaves the choices, as Hotwire's own skip does
            if (!last) TextButton(translated("oneconfig.page.hotwire.tour.skip", "Skip"), { if (choices == null) onDone() else step = steps.size })
            if (at > 0) TextButton(translated("oneconfig.page.hotwire.add.back", "Back"), { step = at - 1 })
            TextButton(
                if (last) translated("oneconfig.page.hotwire.tour.done", "Done") else translated("oneconfig.page.hotwire.tour.next", "Next"),
                { if (last) finish() else step = at + 1 },
                style = ControlStyle.Primary,
            )
        },
    ) {
        // read out as each step shows, as the narrator reads only controls
        Announce("$title $text")
        if (choosing && choices != null) {
            choices.forEach { setting ->
                SettingChoices(setting, picked[setting.id] ?: setting.chosen) { picked[setting.id] = it }
            }
        }
        Text(text, color = theme.textColor, fontSize = 13.sp)
        Text("${at + 1} / ${steps.size + if (choices == null) 0 else 1}", color = theme.textColorSecondary, fontSize = 12.sp)
    }
}
