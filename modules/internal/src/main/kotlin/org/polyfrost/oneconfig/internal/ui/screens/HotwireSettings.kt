package org.polyfrost.oneconfig.internal.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import org.polyfrost.design.ui.a11y.A11y
import org.polyfrost.design.ui.components.ArmedConfirmButton
import org.polyfrost.design.ui.components.Chip
import org.polyfrost.design.ui.components.ControlStyle
import org.polyfrost.design.ui.components.DialogTitle
import org.polyfrost.design.ui.components.ModalDialog
import org.polyfrost.design.ui.components.ProgressBar
import org.polyfrost.design.ui.components.TextButton
import org.polyfrost.design.ui.components.TextField
import org.polyfrost.design.ui.internal.themes.LocalTheme
import org.polyfrost.oneconfig.api.notifications.v1.Notifications
import org.polyfrost.oneconfig.internal.ui.api.HotwireBridge
import org.polyfrost.oneconfig.internal.ui.components.Text
import org.polyfrost.oneconfig.internal.ui.components.translated
import org.polyfrost.oneconfig.utils.v1.Formatters

/**
 * A setting's choices as Hotwire's own page shows them, with what the [chosen] one does under them; [onChoose] is
 * given the index of the choice that was picked
 */
@Composable
internal fun SettingChoices(setting: HotwireBridge.Setting, chosen: Int, onChoose: (Int) -> Unit) {
    val theme = LocalTheme.current
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(setting.name, color = theme.textColor, fontSize = 13.sp)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            setting.choices.forEachIndexed { at, (name, _) -> Chip(name, at == chosen, { onChoose(at) }) }
        }
        setting.choices.getOrNull(chosen)?.second?.takeIf { it.isNotBlank() }?.let { Text(it, color = theme.textColorSecondary, fontSize = 12.sp) }
    }
}

/** Picks [choice] of [setting], saying so when Hotwire couldn't */
internal fun choose(bridge: HotwireBridge, setting: HotwireBridge.Setting, choice: Int): Boolean {
    if (bridge.chooseSetting(setting.id, choice)) return true
    val failed = translated("oneconfig.page.hotwire.settings.failed", "Hotwire couldn't change %s.", setting.name)
    // read out too, as notifications aren't
    A11y.announce(failed)
    Notifications.error("Hotwire", failed)
    return false
}

/** Hotwire's Settings page, without its developer settings, and its Switch Cache */
@Composable
internal fun HotwireSettingsDialog(bridge: HotwireBridge, onDismiss: () -> Unit) {
    val theme = LocalTheme.current
    var groups by remember { mutableStateOf(bridge.settings()) }
    // read again while it shows, as Hotwire applies a choice a moment after it's made, and a folder only once it's picked
    LaunchedEffect(Unit) {
        while (true) {
            delay(SETTINGS_POLL_MILLIS)
            groups = bridge.settings()
        }
    }
    var changed by remember { mutableStateOf(false) }
    // a setting can change which mods a switch takes along, so what was planned before is planned again
    DisposableEffect(Unit) {
        onDispose {
            if (changed) {
                // which updates there are goes by the settings too
                HotwireUpdates.forgetUnlessChecked()
                HotwireBridge.invalidate()
            }
        }
    }
    ModalDialog(
        onDismiss = onDismiss,
        title = { DialogTitle(translated("oneconfig.page.hotwire.settings.title", "Hotwire settings")) },
        buttons = { TextButton(translated("oneconfig.page.hotwire.add.back", "Back"), onDismiss) },
    ) {
        groups.forEach { group ->
            Text(group.title, color = theme.textColor, fontSize = 15.sp)
            if (group.note.isNotBlank()) Text(group.note, color = theme.textColorSecondary, fontSize = 12.sp)
            group.settings.forEach { setting ->
                SettingChoices(setting, setting.chosen) {
                    if (choose(bridge, setting, it)) {
                        changed = true
                        groups = bridge.settings()
                    }
                }
            }
        }
        SwitchCache(bridge)
    }
}

/** Hotwire's Switch Cache, which works out each mod's switch ahead of time so switching is faster, as its Cache page shows it */
@Composable
// its parts are laid out by the dialog's column
@Suppress("MultipleEmitters")
private fun SwitchCache(bridge: HotwireBridge) {
    val theme = LocalTheme.current
    var cache by remember { mutableStateOf(bridge.switchCache()) }
    // it fills in the background, so how far it is is read again while it shows
    LaunchedEffect(Unit) {
        while (true) {
            delay(SETTINGS_POLL_MILLIS)
            cache = bridge.switchCache()
        }
    }
    val shown = cache ?: return
    val full = shown.of > 0 && shown.done >= shown.of
    Text(translated("oneconfig.page.hotwire.cache.title", "Switch Cache"), color = theme.textColor, fontSize = 15.sp)
    Text(
        translated(
            "oneconfig.page.hotwire.cache.about",
            "Hotwire works out every mod's switch ahead of time and saves it, so switching mods gets much faster. It fills in the background while you play, and only once per game version.",
        ),
        color = theme.textColorSecondary,
        fontSize = 12.sp,
    )
    val status = when {
        full -> translated("oneconfig.page.hotwire.cache.full", "Filled, %s saved.", Formatters.size(shown.folderBytes))
        shown.done > 0 || shown.running -> translated(
            "oneconfig.page.hotwire.cache.progress",
            "%s%% done, %s saved.",
            shown.done * 100 / shown.of.coerceAtLeast(1),
            Formatters.size(shown.savedBytes),
        )
        shown.estimatedBytes > 0 -> translated("oneconfig.page.hotwire.cache.size", "It takes about %s.", Formatters.size(shown.estimatedBytes))
        else -> translated("oneconfig.page.hotwire.cache.measuring", "Measuring your mods…")
    }
    Text(status, color = theme.textColor, fontSize = 13.sp)
    if (shown.running) ProgressBar(shown.done.toFloat() / shown.of.coerceAtLeast(1), Modifier.fillMaxWidth())
    if (shown.outdated) {
        Text(
            translated("oneconfig.page.hotwire.cache.outdated", "Out of date: Hotwire or one of your mods changed since it was filled. Refill it for faster switches."),
            color = theme.textColor,
            fontSize = 12.sp,
        )
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        fun fill(go: Boolean) {
            bridge.fillSwitchCache(go)
            cache = bridge.switchCache()
        }
        when {
            shown.running -> TextButton(translated("oneconfig.page.hotwire.cache.pause", "Pause"), { fill(false) })
            shown.outdated -> TextButton(translated("oneconfig.page.hotwire.cache.refill", "Refill"), { fill(true) }, style = ControlStyle.Primary)
            full -> {}
            shown.done > 0 -> TextButton(translated("oneconfig.page.hotwire.cache.resume", "Resume"), { fill(true) }, style = ControlStyle.Primary)
            else -> TextButton(translated("oneconfig.page.hotwire.cache.fill", "Fill"), { fill(true) }, style = ControlStyle.Primary)
        }
        if (shown.done > 0 || shown.folderBytes > 0) {
            ArmedConfirmButton(translated("oneconfig.page.hotwire.cache.clear", "Clear"), {
                bridge.clearSwitchCache()
                cache = bridge.switchCache()
            })
        }
    }
    if (shown.limitBytes > 0) CacheLimit(bridge, shown)
}

// what Hotwire lets the Switch Cache's limit be, in megabytes
private val CacheLimits = 16..1024

/** The limit in megabytes that was [typed], or null while it's none Hotwire takes */
internal fun cacheLimit(typed: String): Int? = typed.trim().toIntOrNull()?.takeIf { it in CacheLimits }

/** The Switch Cache's disk limit, as Hotwire's Cache page has it changed */
@Composable
private fun CacheLimit(bridge: HotwireBridge, cache: HotwireBridge.SwitchCache) {
    val theme = LocalTheme.current
    val current = (cache.limitBytes shr MEGABYTE_SHIFT).toInt()
    var typed by remember(current) { mutableStateOf(current.toString()) }
    val wanted = cacheLimit(typed)
    val needed = maxOf(cache.estimatedBytes, cache.folderBytes)
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        // by Hotwire's own rule, which counts the folder as full a little before it is
        if (cache.estimatedBytes > cache.limitBytes || cache.folderBytes > cache.limitBytes * 9 / 10) {
            Text(
                translated("oneconfig.page.hotwire.cache.limit_over", "Your mods need about %s, and the limit is %s.", Formatters.size(needed), Formatters.size(cache.limitBytes)),
                color = theme.textColor,
                fontSize = 12.sp,
            )
        }
        val about = translated("oneconfig.page.hotwire.cache.limit", "Disk limit in MB (%s to %s), for every game version on this computer together", CacheLimits.first, CacheLimits.last)
        Text(about, color = theme.textColorSecondary, fontSize = 12.sp)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextField(typed, { typed = it }, Modifier.width(96.dp), invalid = wanted == null, label = about)
            TextButton(translated("oneconfig.page.hotwire.cache.limit_set", "Set limit"), {
                if (wanted == null || !bridge.setSwitchCacheLimit(wanted.toLong() shl MEGABYTE_SHIFT)) {
                    val failed = translated("oneconfig.page.hotwire.cache.limit_failed", "Hotwire couldn't change the limit.")
                    // read out too, as notifications aren't
                    A11y.announce(failed)
                    Notifications.error("Hotwire", failed)
                }
            }, enabled = wanted != null && wanted != current)
        }
    }
}

private const val MEGABYTE_SHIFT = 20

private const val SETTINGS_POLL_MILLIS = 500L
