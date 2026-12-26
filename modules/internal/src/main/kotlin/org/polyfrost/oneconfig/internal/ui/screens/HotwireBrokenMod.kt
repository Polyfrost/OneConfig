package org.polyfrost.oneconfig.internal.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableStateSetOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.future.await
import org.polyfrost.design.ui.a11y.A11y
import org.polyfrost.design.ui.a11y.Announce
import org.polyfrost.design.ui.components.Card
import org.polyfrost.design.ui.components.Checkbox
import org.polyfrost.design.ui.components.ControlStyle
import org.polyfrost.design.ui.components.DialogTitle
import org.polyfrost.design.ui.components.ModalDialog
import org.polyfrost.design.ui.components.TextButton
import org.polyfrost.design.ui.internal.components.Icon
import org.polyfrost.design.ui.internal.themes.LocalTheme
import org.polyfrost.oneconfig.api.notifications.v1.Notifications
import org.polyfrost.oneconfig.api.platform.v1.Platform
import org.polyfrost.oneconfig.internal.ui.api.HotwireBridge
import org.polyfrost.oneconfig.internal.ui.api.HotwireBridge.BrokenModSearch.Phase
import org.polyfrost.oneconfig.internal.ui.components.Text
import org.polyfrost.oneconfig.internal.ui.components.translated
import org.polyfrost.oneconfig.internal.ui.shell.PageGutter

/** Sets up Hotwire's search for the broken mod, which turns half the mods off each round and asks if the problem is still there */
@Composable
internal fun BrokenModDialog(bridge: HotwireBridge, onDismiss: () -> Unit) {
    val theme = LocalTheme.current
    val names = remember(HotwireBridge.revision) { bridge.mods().associate { it.id to it.name } }
    // the mods the player chose to never turn off, as Hotwire's own setup lets them
    val keepOn = remember { mutableStateSetOf<String>() }
    var plan by remember { mutableStateOf<Result<HotwireBridge.BrokenModPlan>?>(null) }
    var starting by remember { mutableStateOf(false) }
    LaunchedEffect(keepOn.toSet(), HotwireBridge.revision) {
        plan = HotwireBridge.catching { bridge.planBrokenModSearch(keepOn.toSet()).await() }
    }
    val planned = plan?.getOrNull()
    ModalDialog(
        onDismiss = onDismiss,
        title = { DialogTitle(translated("oneconfig.page.hotwire.find.title", "Find the broken mod")) },
        buttons = {
            TextButton(translated("oneconfig.page.hotwire.find.not_now", "Not now"), onDismiss)
            TextButton(translated("oneconfig.page.hotwire.find.start", "Start"), {
                starting = true
                bridge.startBrokenModSearch(keepOn.toSet()).whenComplete { refused, error ->
                    Platform.screen().runOnUiThread {
                        starting = false
                        val why = (error?.cause ?: error)?.message ?: refused.orEmpty()
                        if (why.isBlank()) {
                            onDismiss()
                            HotwireBridge.invalidate()
                        } else {
                            A11y.announce(why)
                            Notifications.error("Hotwire", why)
                        }
                    }
                }
            }, style = ControlStyle.Primary, enabled = !starting && planned?.tested?.isNotEmpty() == true)
        },
    ) {
        val about = listOf(
            translated("oneconfig.page.hotwire.find.about", "Something broke and you don't know which mod did it? Hotwire splits your mods in half until one is left:"),
            translated("oneconfig.page.hotwire.find.beat.half", "1. Half your mods go off."),
            translated("oneconfig.page.hotwire.find.beat.check", "2. You check if the problem is still there."),
            translated("oneconfig.page.hotwire.find.beat.again", "3. The half that has it gets split again."),
        )
        val facts = when {
            plan == null -> translated("oneconfig.page.hotwire.switch.checking", "Checking what this changes…")
            planned == null -> plan?.exceptionOrNull()?.let { it.cause ?: it }?.message.orEmpty()
            planned.tested.isEmpty() -> translated("oneconfig.page.hotwire.find.nothing", "Nothing to test right now.")
            else -> translated("oneconfig.page.hotwire.find.facts", "%s mods to test, about %s rounds.", planned.tested.size, planned.rounds)
        }
        // read out as it changes, as the narrator reads only controls
        Announce((about + facts).joinToString(" "))
        about.forEach { Text(it, color = theme.textColor, fontSize = 13.sp) }
        Text(facts, color = theme.textColor, fontSize = 13.sp)
        if (planned != null) {
            Text(
                translated("oneconfig.page.hotwire.find.keep", "Tick a mod to never turn it off in the search, like one the problem needs to show."),
                color = theme.textColorSecondary,
                fontSize = 12.sp,
            )
            // kept ones stay listed, as the plan moves them to what it leaves out
            (planned.tested + keepOn).distinct().sortedBy { names[it]?.lowercase() ?: it }.forEach { id ->
                // the checkbox's label is only read out, so the name shows beside it
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Checkbox(id in keepOn, { if (!keepOn.remove(id)) keepOn += id }, label = names[id] ?: id)
                    Text(names[id] ?: id, color = theme.textColor, fontSize = 13.sp)
                }
            }
            val skipped = planned.skipped.filter { (id, _) -> id !in keepOn }
            if (skipped.isNotEmpty()) {
                Text(translated("oneconfig.page.hotwire.find.skipped", "Not tested:"), color = theme.textColorSecondary, fontSize = 12.sp)
                skipped.forEach { (id, why) -> Text("• ${names[id] ?: id}: $why", color = theme.textColorSecondary, fontSize = 12.sp) }
            }
        }
    }
}

/**
 * The running search, where the player answers each round, or its end, on the Hotwire page as Hotwire's own screen
 * shows it, since the player leaves this screen to check the game and comes back to answer
 */
@Composable
internal fun BrokenModBanner(bridge: HotwireBridge, search: HotwireBridge.BrokenModSearch) {
    val theme = LocalTheme.current
    val names = remember(HotwireBridge.revision) { bridge.mods().associate { it.id to it.name } }
    val lines = when {
        search.needsReopen -> listOf(
            translated("oneconfig.page.hotwire.find.reopen.line", "Some of these mods only change with your world saved and opened again. Hotwire can do that whenever this search needs it."),
        )
        search.phase == Phase.Switching -> listOf(translated("oneconfig.page.hotwire.find.switching", "Switching mods. One moment."))
        search.phase == Phase.Asking -> search.question + translated("oneconfig.page.hotwire.find.check", "Close this screen to check the game, then come back to answer.")
        search.phase == Phase.Restoring -> listOf(translated("oneconfig.page.hotwire.find.restoring", "Putting everything back."))
        else -> search.endLines.drop(1)
    }
    val title = when {
        search.needsReopen -> translated("oneconfig.page.hotwire.find.reopen.title", "This needs your world reopened")
        search.phase == Phase.Done -> search.endLines.firstOrNull() ?: translated("oneconfig.page.hotwire.find.title", "Find the broken mod")
        else -> translated("oneconfig.page.hotwire.find.round", "Find the broken mod: round %s of %s", search.round, search.rounds)
    }
    // a search stopped or answered while Hotwire still switches ends before the switch does, which leaves its mods off
    var busy by remember { mutableStateOf(bridge.progress() != null) }
    LaunchedEffect(Unit) {
        while (true) {
            busy = bridge.progress() != null
            delay(DOWNLOAD_POLL_MILLIS)
        }
    }
    fun whenIdle(act: () -> Unit) {
        if (bridge.progress() == null) act() else busy = true
    }
    // read out with each step, as the narrator reads only controls
    Announce((listOf(title) + lines).joinToString(" "))
    Card(Modifier.fillMaxWidth().padding(horizontal = PageGutter), contentPadding = PaddingValues(16.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Icon("search", color = theme.textColor, modifier = Modifier.size(24.dp))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(title, color = theme.textColor, fontSize = 14.sp)
                    lines.forEach { Text(it, color = theme.textColorSecondary, fontSize = 12.sp) }
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)) {
                val stop = translated("oneconfig.page.hotwire.find.stop", "Stop")
                when (search.phase) {
                    Phase.Switching -> TextButton(stop, { whenIdle(search::stop) }, enabled = !busy)
                    Phase.Asking -> {
                        TextButton(stop, { whenIdle(search::stop) }, enabled = !busy)
                        TextButton(translated("oneconfig.page.hotwire.find.fixed", "Fixed"), { whenIdle { search.answer(false) } }, enabled = !busy)
                        TextButton(translated("oneconfig.page.hotwire.find.still", "Still broken"), { whenIdle { search.answer(true) } }, style = ControlStyle.Primary, enabled = !busy)
                    }
                    // only Hotwire's own screen can leave its mods off instead of reopening the world to put them back
                    Phase.Restoring -> if (search.needsReopen) TextButton(translated("oneconfig.page.hotwire.find.reopen.elsewhere", "Open Hotwire"), bridge::openScreen)
                    Phase.Done -> if (search.named.isEmpty()) {
                        TextButton(translated("oneconfig.page.hotwire.find.done", "Done"), search::leaveOff, style = ControlStyle.Primary)
                    } else {
                        TextButton(translated("oneconfig.page.hotwire.find.report", "Report it"), {
                            copyHotwireReport("Hotwire's search for the broken mod found ${search.named.joinToString(", ") { names[it] ?: it }}")
                        })
                        TextButton(translated("oneconfig.page.hotwire.find.turn_on", "Turn it back on"), { if (canTurnOn(bridge, search.named)) search.turnBackOn() })
                        TextButton(translated("oneconfig.page.hotwire.find.leave_off", "Keep it off"), search::leaveOff, style = ControlStyle.Primary)
                    }
                }
                if (search.needsReopen) {
                    TextButton(translated("oneconfig.page.hotwire.find.reopen.yes", "Reopen when needed"), { whenIdle(search::allowReopen) }, style = ControlStyle.Primary, enabled = !busy)
                }
            }
        }
    }
}

/** Whether Hotwire would turn [mods] on, saying why not, as a search forgets the mods it left off before it turns them on */
private fun canTurnOn(bridge: HotwireBridge, mods: List<String>): Boolean {
    val refusal = mods.firstNotNullOfOrNull { bridge.refusal(it, true) } ?: return true
    A11y.announce(refusal)
    Notifications.error("Hotwire", refusal)
    return false
}

/** The mods a search left off when the game closed in the middle of it, as Hotwire's own screen offers them back */
@Composable
internal fun CutOffBanner(bridge: HotwireBridge, off: List<String>) {
    val theme = LocalTheme.current
    val names = remember(HotwireBridge.revision) { bridge.mods().associate { it.id to it.name } }
    val title = translated("oneconfig.page.hotwire.find.cut_off.title", "A search didn't finish")
    val text = translated(
        "oneconfig.page.hotwire.find.cut_off.line",
        "The game closed while Hotwire was looking for a broken mod. Still off from it: %s",
        off.joinToString(", ") { names[it] ?: it },
    )
    // Hotwire ends it on its next tick, which nothing announces, so it goes from here at once
    var ended by remember { mutableStateOf(false) }
    if (ended) return
    fun end(on: Boolean) {
        if (on && !canTurnOn(bridge, off)) return
        ended = true
        bridge.endCutOffSearch(on)
        HotwireBridge.invalidateWhenIdle()
    }
    Card(Modifier.fillMaxWidth().padding(horizontal = PageGutter), contentPadding = PaddingValues(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Icon("warning", color = theme.textColor, modifier = Modifier.size(24.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, color = theme.textColor, fontSize = 14.sp)
                Text(text, color = theme.textColorSecondary, fontSize = 12.sp)
            }
            TextButton(translated("oneconfig.page.hotwire.find.cut_off.leave", "Leave them off"), { end(false) })
            val turnOn = translated("oneconfig.page.hotwire.find.cut_off.turn_on", "Turn them back on")
            TextButton(turnOn, { end(true) }, style = ControlStyle.Primary, contentDescription = spokenWith(turnOn, listOf(title, text)))
        }
    }
}
