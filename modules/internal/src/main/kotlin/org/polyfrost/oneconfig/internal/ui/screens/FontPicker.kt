@file:OptIn(ExperimentalDesignUiApi::class)

package org.polyfrost.oneconfig.internal.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import org.polyfrost.design.ui.ExperimentalDesignUiApi
import org.polyfrost.design.ui.components.CardBorder
import org.polyfrost.design.ui.components.ControlSize
import org.polyfrost.design.ui.components.IconButton
import org.polyfrost.design.ui.components.IconButtonStyle
import org.polyfrost.design.ui.components.Select
import org.polyfrost.design.ui.components.Slider
import org.polyfrost.design.ui.components.TooltipPlacement
import org.polyfrost.design.ui.components.cardSurface
import org.polyfrost.design.ui.internal.themes.LocalTheme
import org.polyfrost.design.ui.theme.FontProblem
import org.polyfrost.design.ui.theme.FontProblemReason
import org.polyfrost.design.ui.theme.FontSlot
import org.polyfrost.oneconfig.api.notifications.v1.Notifications
import org.polyfrost.oneconfig.internal.ui.components.Text
import org.polyfrost.oneconfig.internal.ui.components.translated
import org.polyfrost.oneconfig.internal.ui.shell.PageGutter
import org.polyfrost.oneconfig.internal.ui.themes.UiFonts
import kotlin.math.roundToInt

private val FontSelectWidth = 180.dp

private val FontSizeSliderWidth = 96.dp

private val FontSizeValueWidth = 36.dp

private val FontRowHeight = ControlSize.Compact.height

private val FontHeaderActionSize = 22.dp

private const val FontSizeStep = 0.05f

private const val FontSizeCommitDelayMs = 300L

private fun slotLabel(slot: FontSlot): String = when (slot) {
    FontSlot.Sans -> translated("oneconfig.themes.fonts.slot.sans", "Font")
    FontSlot.Display -> translated("oneconfig.themes.fonts.slot.display", "Headings font")
    FontSlot.Mono -> translated("oneconfig.themes.fonts.slot.mono", "Code font")
    FontSlot.Pixel -> translated("oneconfig.themes.fonts.slot.pixel", "Pixel font")
}

private fun problemText(problem: FontProblem): String {
    val file = problem.file.orEmpty()
    return when (problem.reason) {
        FontProblemReason.UnsupportedType -> translated("oneconfig.themes.fonts.problem.unsupported_type", "%s isn't a TTF or OTF font.", file)
        FontProblemReason.Missing -> translated("oneconfig.themes.fonts.problem.missing", "Can't find %s.", file)
        FontProblemReason.OutsideFolder -> translated("oneconfig.themes.fonts.problem.outside_folder", "%s points outside its folder.", file)
        FontProblemReason.TooLarge -> translated("oneconfig.themes.fonts.problem.too_large", "%s is over 10 MB.", file)
        FontProblemReason.Unreadable -> translated("oneconfig.themes.fonts.problem.unreadable", "%s isn't a working font.", file)
        FontProblemReason.FamilyNotFound -> translated("oneconfig.themes.fonts.problem.family_not_found", "Can't find the font %s.", problem.family.orEmpty())
    }
}

private fun openFontsFolder() {
    if (!UiFonts.openFolder()) {
        Notifications.error(
            translated("oneconfig.themes.fonts.open_failed", "Couldn't open the fonts folder"),
            UiFonts.folder.toAbsolutePath().toString(),
        )
    }
}

@Composable
internal fun FontPicker() {
    val theme = LocalTheme.current
    LaunchedEffect(Unit) { UiFonts.rescan() }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = PageGutter),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                translated("oneconfig.themes.fonts.title", "Fonts"),
                color = theme.textColor,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.weight(1f),
            )
            FontHeaderAction("folder", translated("oneconfig.themes.fonts.open_folder", "Open fonts folder"), ::openFontsFolder)
            FontHeaderAction("refresh", translated("oneconfig.themes.fonts.rescan", "Rescan")) { UiFonts.rescan() }
        }
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = PageGutter)
                .cardSurface(theme.modCardShape, border = CardBorder.Solid)
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            val families = UiFonts.families
            FontSlot.entries.forEach { slot -> FontSlotRow(slot, families) }
            if (families.isEmpty()) {
                Text(
                    translated("oneconfig.themes.fonts.empty", "Put TTF or OTF files in the fonts folder, then rescan."),
                    color = theme.textColorSecondary,
                    fontSize = theme.typography.small.fontSize,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun FontHeaderAction(icon: String, hint: String, onClick: () -> Unit) {
    IconButton(
        icon,
        hint,
        onClick,
        Modifier.size(FontHeaderActionSize),
        style = IconButtonStyle.Framed,
        size = ControlSize.Compact,
        tooltipPlacement = TooltipPlacement.AboveCenter,
    )
}

@Composable
private fun FontSlotRow(slot: FontSlot, families: List<String>) {
    val theme = LocalTheme.current
    val picked = UiFonts.picks[slot]
    val choices = if (picked != null && picked.family !in families) families + picked.family else families
    val options = listOf<String?>(null) + choices
    val label = slotLabel(slot)
    val problems = UiFonts.problems(slot).map(::problemText).distinct()
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(
            Modifier.fillMaxWidth().height(FontRowHeight),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                label,
                color = theme.textColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            if (picked != null) FontSizeSlider(slot, picked.sizeAdjust, label)
            Select(
                picked?.family,
                options,
                { UiFonts.pick(slot, it) },
                Modifier.width(FontSelectWidth),
                label = { it ?: translated("oneconfig.themes.fonts.default", "Default") },
                size = ControlSize.Compact,
                contentDescription = label,
            )
        }
        if (problems.isNotEmpty()) {
            Text(
                problems.joinToString(" "),
                color = theme.error,
                fontSize = theme.typography.small.fontSize,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun FontSizeSlider(slot: FontSlot, saved: Float, label: String) {
    val theme = LocalTheme.current
    var adjust by remember(slot, saved) { mutableStateOf(saved) }
    LaunchedEffect(slot, adjust) {
        if (adjust != saved) {
            delay(FontSizeCommitDelayMs)
            UiFonts.setSizeAdjust(slot, adjust)
        }
    }
    Slider(
        adjust,
        { adjust = UiFonts.clampSize(it) },
        Modifier.width(FontSizeSliderWidth),
        UiFonts.MIN_SIZE_ADJUST..UiFonts.MAX_SIZE_ADJUST,
        FontSizeStep,
        contentDescription = translated("oneconfig.themes.fonts.size", "%s size", label),
        onValueChangeFinished = { UiFonts.setSizeAdjust(slot, adjust) },
        size = ControlSize.Compact,
    )
    Text(
        "${(adjust * 100).roundToInt()}%",
        color = theme.textColorSecondary,
        fontSize = theme.typography.small.fontSize,
        textAlign = TextAlign.End,
        maxLines = 1,
        modifier = Modifier.width(FontSizeValueWidth),
    )
}
