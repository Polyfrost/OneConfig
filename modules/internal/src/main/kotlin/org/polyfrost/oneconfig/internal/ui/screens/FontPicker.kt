@file:OptIn(ExperimentalDesignUiApi::class)

package org.polyfrost.oneconfig.internal.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.polyfrost.design.ui.ExperimentalDesignUiApi
import org.polyfrost.design.ui.components.ControlSize
import org.polyfrost.design.ui.components.IconButton
import org.polyfrost.design.ui.components.IconButtonStyle
import org.polyfrost.design.ui.components.Select
import org.polyfrost.design.ui.components.Slider
import org.polyfrost.design.ui.components.TextButton
import org.polyfrost.design.ui.components.TooltipPlacement
import org.polyfrost.design.ui.internal.themes.LocalTheme
import org.polyfrost.design.ui.theme.FontProblem
import org.polyfrost.design.ui.theme.FontProblemReason
import org.polyfrost.design.ui.theme.FontSlot
import org.polyfrost.oneconfig.api.notifications.v1.Notifications
import org.polyfrost.oneconfig.internal.ui.components.Text
import org.polyfrost.oneconfig.internal.ui.components.layout.FlexibleLayout
import org.polyfrost.oneconfig.internal.ui.components.translated
import org.polyfrost.oneconfig.internal.ui.fonts.fontFileDrop
import org.polyfrost.oneconfig.internal.ui.themes.UiFonts
import java.nio.file.Path
import kotlin.math.roundToInt

private val FontSelectWidth = 180.dp

private val FontSizeSliderWidth = 96.dp

private val FontSizeValueWidth = 36.dp

private val FontRowHeight = ControlSize.Compact.height

private const val FontSizeStep = 0.05f

internal fun fontReasonText(reason: FontProblemReason, file: String, family: String): String = when (reason) {
    FontProblemReason.UnsupportedType -> translated("oneconfig.themes.fonts.problem.unsupported_type", "{file} isn't a TTF, OTF or TTC font.", "file" to file)
    FontProblemReason.Missing -> translated("oneconfig.themes.fonts.problem.missing", "Can't find {file}.", "file" to file)
    FontProblemReason.OutsideFolder -> translated("oneconfig.themes.fonts.problem.outside_folder", "{file} points outside its folder.", "file" to file)
    FontProblemReason.TooLarge -> translated("oneconfig.themes.fonts.problem.too_large", "{file} is over 10 MB.", "file" to file)
    FontProblemReason.Unreadable -> translated("oneconfig.themes.fonts.problem.unreadable", "{file} isn't a working font.", "file" to file)
    FontProblemReason.FamilyNotFound -> translated("oneconfig.themes.fonts.problem.family_not_found", "Can't find the font {font}.", "font" to family)
    FontProblemReason.CannotSave -> if (file.isEmpty()) {
        translated("oneconfig.themes.fonts.problem.no_folder", "There's no fonts folder.")
    } else {
        translated("oneconfig.themes.fonts.problem.cannot_save", "Can't save {file} to the fonts folder.", "file" to file)
    }
}

private fun problemText(problem: FontProblem): String =
    fontReasonText(problem.reason, problem.file.orEmpty(), problem.family.orEmpty())

internal fun openFontsFolder() {
    if (!UiFonts.openFolder()) {
        Notifications.error(
            translated("oneconfig.themes.fonts.open_failed", "Couldn't open the fonts folder"),
            UiFonts.folder.toAbsolutePath().toString(),
        )
    }
}

internal fun installDroppedFonts(paths: List<Path>, onFamily: (String) -> Unit) {
    UiFonts.install(paths) { result ->
        result.families.firstOrNull()?.let(onFamily)
        result.failures.forEach { failure ->
            Notifications.error(
                translated("oneconfig.themes.fonts.install_failed", "Couldn't add the font"),
                fontReasonText(failure.reason, failure.file, ""),
            )
        }
    }
}

internal fun fontChoices(families: List<String>, picked: String?): List<String> =
    if (picked != null && picked !in families) families + picked else families

@Composable
internal fun <T> FontSelect(
    selected: T,
    options: List<T>,
    onSelect: (T) -> Unit,
    label: (T) -> String,
    contentDescription: String,
    onDropped: (String) -> Unit,
) {
    Select(
        selected,
        options,
        onSelect,
        Modifier.width(FontSelectWidth).fontFileDrop { installDroppedFonts(it, onDropped) },
        label = label,
        size = ControlSize.Compact,
        contentDescription = contentDescription,
    )
}

@Composable
internal fun FontProblems(slot: FontSlot) {
    val theme = LocalTheme.current
    val problems = UiFonts.problems(slot).map(::problemText).distinct()
    if (problems.isEmpty()) return
    Text(
        problems.joinToString(" "),
        color = theme.error,
        fontSize = theme.typography.small.fontSize,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
    )
}

@Composable
internal fun FontSizeSlider(saved: Float, label: String, onCommit: (Float) -> Unit) {
    val theme = LocalTheme.current
    var adjust by remember(saved) { mutableStateOf(saved) }
    Row(
        Modifier.height(FontRowHeight),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Slider(
            adjust,
            { adjust = UiFonts.clampSize(it) },
            Modifier.width(FontSizeSliderWidth),
            UiFonts.MIN_SIZE_ADJUST..UiFonts.MAX_SIZE_ADJUST,
            FontSizeStep,
            contentDescription = translated("oneconfig.themes.fonts.size", "{size} size", "size" to label),
            onValueChangeFinished = { onCommit(adjust) },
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
}

@Composable
internal fun FontFolderActions() {
    val theme = LocalTheme.current
    FlexibleLayout(horizontalSpacing = 8.dp, verticalSpacing = 8.dp) {
        TextButton(
            translated("oneconfig.themes.fonts.open_folder", "Open fonts folder"),
            "folder",
            ::openFontsFolder,
            size = ControlSize.Compact,
        )
        IconButton(
            "refresh",
            translated("oneconfig.themes.fonts.rescan", "Rescan"),
            { UiFonts.rescan() },
            style = IconButtonStyle.Framed,
            size = ControlSize.Compact,
            tooltipPlacement = TooltipPlacement.AboveCenter,
        )
        if (UiFonts.families.isEmpty()) {
            Row(Modifier.height(FontRowHeight), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    translated("oneconfig.themes.fonts.empty", "Drop TTF, OTF or TTC files on a font picker or into the fonts folder."),
                    color = theme.textColorSecondary,
                    fontSize = theme.typography.small.fontSize,
                )
            }
        }
    }
}
