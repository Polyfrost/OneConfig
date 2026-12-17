/*
 * This file is part of OneConfig.
 * OneConfig - Next Generation Config Library for Minecraft: Java Edition
 * Copyright (C) 2021~2026 Polyfrost.
 *   <https://polyfrost.org> <https://github.com/Polyfrost/>
 *
 * DO NOT ALTER OR REMOVE COPYRIGHT NOTICES OR THIS FILE HEADER.
 *
 *   OneConfig is licensed under the terms of version 3 of the GNU Lesser
 * General Public License as published by the Free Software Foundation, AND
 * under the Additional Terms Applicable to OneConfig, as published by Polyfrost,
 * either version 1.0 of the Additional Terms, or (at your option) any later
 * version.
 *
 *   This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the GNU
 * Lesser General Public License for more details.
 *
 *   You should have received a copy of the GNU Lesser General Public
 * License.  If not, see <https://www.gnu.org/licenses/>. You should
 * have also received a copy of the Additional Terms Applicable
 * to OneConfig, as published by Polyfrost. If not, see
 * <https://polyfrost.org/legal/oneconfig/additional-terms>
 */

@file:OptIn(ExperimentalOneConfigUiApi::class)

package org.polyfrost.oneconfig.api.hud.v1

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ComposeNode
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.util.fastFilterNotNull
import androidx.compose.ui.util.fastJoinToString
import org.jetbrains.annotations.ApiStatus
import org.polyfrost.compose.composables.NodeBox
import org.polyfrost.compose.composables.NodeMcText
import org.polyfrost.compose.composables.PolyModifier
import org.polyfrost.compose.composables.align
import org.polyfrost.compose.composables.padding
import org.polyfrost.compose.composables.size
import org.polyfrost.compose.layout.PolyAlign
import org.polyfrost.compose.layout.PolyInsets
import org.polyfrost.compose.layout.PolySize
import org.polyfrost.compose.node.PolyNode
import org.polyfrost.compose.render.FontManager
import org.polyfrost.compose.render.PolyColor
import org.polyfrost.compose.render.PolyFont
import org.polyfrost.compose.render.RenderContext
import org.polyfrost.compose.runtime.PolyApplier
import org.polyfrost.oneconfig.api.config.v1.annotations.Switch
import org.polyfrost.oneconfig.api.ui.v1.ExperimentalOneConfigUiApi
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import org.polyfrost.oneconfig.api.config.v1.annotations.Text as TextAnnotation

public abstract class TextHud(
    id: String,
    title: String,
    category: Category,
    @TextAnnotation(title = "Text Prefix") public var prefix: String,
    @TextAnnotation(title = "Text Suffix") public var suffix: String = "",
) : Hud(id, title, category) {

    public companion object {
        private const val UNMEASURED = -1f
    }

    @Switch(title = "Brackets")
    public var brackets: Boolean = false

    init {
        padLeft = 4f
        padRight = 4f
        padTop = 4f
        padBottom = 4f
        staticWidth = false
        staticW = UNMEASURED
        staticH = UNMEASURED
    }

    @Volatile private var displayText: String = ""
    @Volatile @Transient private var displayRuns: List<List<TextRun>>? = null
    @Transient private var runMode = mutableStateOf(false)

    private inner class DisplayTextProvider(
        private val head: String,
        private val case: Int,
        private val tail: String,
    ) : () -> String {
        private var source: String? = null
        private var built = ""

        // a new text instance is what signals a change
        @Suppress("AvoidReferentialEquality")
        override fun invoke(): String {
            val text = displayText
            if (text !== source) {
                val cased = when (case) {
                    1 -> text.uppercase()
                    2 -> text.lowercase()
                    else -> text
                }
                built = if (head.isEmpty() && tail.isEmpty()) cased else head + cased + tail
                source = text
            }
            return built
        }
    }

    @Composable
    override fun Content() {
        if (runMode.value) {
            HudRunText({ displayRuns.orEmpty() }, alignColumns = false)
            return
        }
        val case = caseType

        val contentAlign = alignment
        val padInsets = PolyInsets(padLeft, padTop, padRight, padBottom)
        // PolyColor.argb cycles on the current time when chroma is on so it keeps animating
        // at render time without needing recomposition
        val fgColor = PolyColor(textColor, textChroma, textChromaSpeed)

        val isStaticValid = staticWidth && staticW > 0f && staticH > 0f

        // when merged HudManager draws this background as part of the fused neighbour shape
        // which hudBackground() accounts for
        val bgModifier = hudBackground()
        val outerModifier =
            if (isStaticValid) bgModifier.size(staticW, staticH).padding(padInsets)
            else bgModifier.padding(padInsets)

        val fontName = HudFonts.nameOf(this)
        NodeBox(modifier = outerModifier) {
            if (fontName != null) {
                val spec = PoppinsTextSpec(
                    PolyFont(fontName, 8f * textScale),
                    fgColor,
                    if (showShadow) PolyColor(shadowColor, shadowChroma, shadowChromaSpeed) else null,
                    fullShadow,
                    textUnderline,
                    shadowOffsetX,
                    shadowOffsetY,
                    textScale,
                )
                val provider = remember(case) { DisplayTextProvider("", case, "") }
                ComposeNode<PoppinsTextNode, PolyApplier>(
                    factory = { PoppinsTextNode() },
                    update = {
                        set(provider) { text = it }
                        set(spec) { this.spec = it }
                        set(if (isStaticValid) contentAlign else PolyAlign.TopLeft) { style.align = it }
                    },
                )
            } else {
                val head = buildString {
                    if (textBold) append("§l")
                    if (textItalic) append("§o")
                    if (textUnderline) append("§n")
                }
                val tail = if (textBold || textItalic || textUnderline) "§r" else ""
                val provider = remember(head, case, tail) { DisplayTextProvider(head, case, tail) }

                NodeMcText(
                    text = provider,
                    color = fgColor,
                    shadow = showShadow && !fullShadow,
                    outlineColor = if (showShadow && fullShadow) PolyColor(shadowColor, shadowChroma, shadowChromaSpeed) else null,
                    scale = textScale,
                    modifier = if (isStaticValid) PolyModifier.align(contentAlign) else PolyModifier,
                )
            }
        }
    }

    public open val concatString: String get() = ""

    public open fun concat(prefix: String, value: String?, suffix: String): String {
        return arrayListOf(
            prefix.takeIf { it.isNotEmpty() },
            value?.takeIf { it.isNotEmpty() },
            suffix.takeIf { it.isNotEmpty() }
        ).fastFilterNotNull().fastJoinToString(concatString)
    }

    private fun joinPlain(prefix: String, value: String?, suffix: String): String {
        val v = value ?: ""
        if (prefix.isEmpty() && suffix.isEmpty()) return v
        if (v.isEmpty() && suffix.isEmpty()) return prefix
        if (prefix.isEmpty() && v.isEmpty()) return suffix
        return prefix + v + suffix
    }

    /**
     * Wraps the finished line in square brackets when [brackets] is on
     *
     * Empty lines stay empty
     */
    protected fun decorate(text: String): String =
        if (brackets && text.isNotEmpty()) "[$text]" else text

    @Transient private var lastValue: String? = null
    @Transient private var lastPrefix: String? = null
    @Transient private var lastSuffix: String? = null
    @Transient private var lastBrackets = false
    @Transient private var lastSeparator: String? = null
    @Transient private var lastRuns: List<TextRun>? = null

    @ExperimentalOneConfigUiApi
    protected open fun getTextRuns(): List<TextRun>? = null

    // a new list instance is what signals a change
    @Suppress("AvoidReferentialEquality")
    private fun updateRuns(runs: List<TextRun>): Boolean {
        val p = prefix
        val sfx = suffix
        if (displayRuns != null && lastPrefix === p && lastSuffix === sfx && lastBrackets == brackets && lastSeparator == concatString && runs == lastRuns) return true
        lastRuns = runs.toList()
        lastPrefix = p
        lastSuffix = sfx
        lastBrackets = brackets
        lastSeparator = concatString
        lastValue = null

        val separator = concatString
        val joined = ArrayList<TextRun>()
        for (part in listOf(listOf(TextRun(p)), runs, listOf(TextRun(sfx)))) {
            if (part.all { it.text.isEmpty() }) continue
            if (joined.isNotEmpty() && separator.isNotEmpty()) joined.add(TextRun(separator))
            joined.addAll(part)
        }
        if (brackets && joined.isNotEmpty()) {
            joined.add(0, TextRun("["))
            joined.add(TextRun("]"))
        }

        val lines = splitLines(joined)
        if (lines != displayRuns) {
            displayRuns = lines
            displayText = joined.plainText()
            contentChanged()
        }
        if (!runMode.value) runMode.value = true
        return true
    }

    private fun splitLines(runs: List<TextRun>): List<List<TextRun>> {
        val lines = ArrayList<List<TextRun>>()
        var current = ArrayList<TextRun>()
        for (run in runs) {
            val parts = run.text.split('\n')
            for ((i, part) in parts.withIndex()) {
                if (i > 0) {
                    lines.add(current)
                    current = ArrayList()
                }
                if (part.isNotEmpty()) current.add(if (parts.size == 1) run else run.copy(text = part))
            }
        }
        lines.add(current)
        return lines
    }

    // a new template instance is what signals a change
    @Suppress("AvoidReferentialEquality")
    override fun update(): Boolean {
        val runs = getTextRuns()
        if (runs != null) return updateRuns(runs)
        if (runMode.value) {
            runMode.value = false
            displayRuns = null
            lastRuns = null
            lastPrefix = null
        }
        val value = getText()
        val p = prefix
        val sfx = suffix
        val plain = plainConcat.get(javaClass)
        if (lastPrefix === p && lastSuffix === sfx && lastBrackets == brackets && value == lastValue && plain) return true
        lastValue = value
        lastPrefix = p
        lastSuffix = sfx
        lastBrackets = brackets
        val text = decorate(if (plain) joinPlain(p, value, sfx) else concat(p, value, sfx))
        if (text != displayText) {
            displayText = text
            contentChanged()
        }
        return true
    }

    @Transient private var minimumSizeCache: Pair<Float, Float>? = null

    override fun minimumSize(): Pair<Float, Float> {
        val w = padLeft + padRight + 2f
        val h = padTop + padBottom + 2f
        val cached = minimumSizeCache
        if (cached != null && cached.first == w && cached.second == h) return cached
        return (w to h).also { minimumSizeCache = it }
    }

    override fun setup() {
        super.setup()
        if (isReal) {
            updateWhenChanged("prefix")
            updateWhenChanged("suffix")
            updateWhenChanged("brackets")
        }
        update()
        reseedStaticSizeIfNeeded()
        captureStaticSizeDefaults()
    }

    protected abstract fun getText(): String?

    override fun clone(): Hud = (super.clone() as TextHud).also {
        it.displayText = ""
        it.lastPrefix = null
        it.displayRuns = null
        it.lastRuns = null
        it.runMode = mutableStateOf(false)
    }

    @ApiStatus.Internal
    public class Simple(
        prefix: String,
        @TextAnnotation(title = "Text") public var it: String,
        suffix: String,
    ) : TextHud("text_hud.yml", "Text Hud", Category.INFO, prefix, suffix) {
        override fun getText(): String = it
        override fun setup() {
            super.setup()
            if (isReal) updateWhenChanged("it")
        }
    }

    @ApiStatus.Internal
    public open class DateTime @JvmOverloads constructor(
        header: String,
        @TextAnnotation(title = "Time template") public var template: String,
        suffix: String = "",
        title: String = "Date/Time Hud",
    ) : TextHud("date_time_hud.yml", title, Category.INFO, header, suffix) {

        private var _formatter: DateTimeFormatter? = null
        private var _formatterTemplate: String? = null

        private val formatter: DateTimeFormatter?
            get() {
                if (_formatterTemplate == template) return _formatter

                return try {
                    DateTimeFormatter.ofPattern(template).also {
                        _formatter = it
                        _formatterTemplate = template
                    }
                } catch (_: IllegalArgumentException) {
                    _formatter = null
                    _formatterTemplate = template
                    null
                }
            }

        private var frequencyTemplate: String? = null
        private var frequency = 0L

        // a new template instance is what signals a change
        @Suppress("AvoidReferentialEquality")
        override fun updateFrequency(): Long {
            val t = template
            if (t !== frequencyTemplate) {
                frequencyTemplate = t
                frequency = when {
                    'S' in t -> 100_000_000L
                    's' in t -> 1_000_000_000L
                    'm' in t -> 60_000_000_000L
                    else -> 300_000_000_000L
                }
            }
            return frequency
        }

        override fun setup() {
            super.setup()
            if (isReal) addCallback("template") {
                _formatter = null
                _formatterTemplate = null
                updateAndRecalculate()
            }
        }

        override fun getText(): String? = formatter?.let { LocalDateTime.now().format(it) }

        override fun clone(): Hud = (super.clone() as DateTime).also {
            it._formatter = null
            it._formatterTemplate = null
        }
    }
}

private class PoppinsTextSpec(
    val font: PolyFont,
    val color: PolyColor,
    val shadow: PolyColor?,
    val fullShadow: Boolean,
    val underline: Boolean,
    val shadowX: Float,
    val shadowY: Float,
    val outline: Float,
)

private class PoppinsTextNode : PolyNode() {
    var text: () -> String = { "" }
    var spec: PoppinsTextSpec? = null
    private var lines: List<String> = emptyList()
    private var measuredText: String? = null
    private var measuredSpec: PoppinsTextSpec? = null
    private var measuredFonts = -1

    override fun measureContent() {
        val s = spec ?: return
        val t = text()
        if (t == measuredText && s === measuredSpec && measuredFonts == FontManager.revision) return
        measuredText = t
        measuredSpec = s
        measuredFonts = FontManager.revision
        lines = t.lines()
        val metrics = s.font.metrics
        style.width = PolySize.Px(lines.maxOf { s.font.measureTextWidth(it) })
        style.height = PolySize.Px((lines.size - 1) * metrics.spacing + (metrics.descent - metrics.ascent))
    }

    override fun render(ctx: RenderContext) {
        val s = spec ?: return
        if (s.color.chroma || s.shadow?.chroma == true) {
            val ls = lines; val px = x; val py = y
            ctx.live { draw(this, s, ls, px, py) }
        } else {
            draw(ctx, s, lines, x, y)
        }
    }

    private fun draw(ctx: RenderContext, s: PoppinsTextSpec, lines: List<String>, x: Float, y: Float) {
        val font = s.font
        val metrics = font.metrics
        val underlinePos = metrics.underlinePosition
        val underlineThick = metrics.underlineThickness
        val shadowCol = s.shadow
        val outline = s.outline
        for (index in lines.indices) {
            val lineText = lines[index]
            if (lineText.isEmpty()) continue
            val baseline = y + index * metrics.spacing - metrics.ascent
            val lineW = font.measureTextWidth(lineText)
            if (shadowCol != null && s.fullShadow) {
                ctx.textOutline(lineText, x, baseline, shadowCol, font, outline)
                if (s.underline) {
                    ctx.line(x - outline, baseline + underlinePos, x + lineW + outline, baseline + underlinePos, shadowCol, underlineThick + outline * 2f)
                }
            } else if (shadowCol != null) {
                ctx.text(lineText, x + s.shadowX, baseline + s.shadowY, shadowCol, font)
                if (s.underline) {
                    ctx.line(x + s.shadowX, baseline + s.shadowY + underlinePos, x + s.shadowX + lineW, baseline + s.shadowY + underlinePos, shadowCol, underlineThick)
                }
            }
            ctx.text(lineText, x, baseline, s.color, font)
            if (s.underline) ctx.line(x, baseline + underlinePos, x + lineW, baseline + underlinePos, s.color, underlineThick)
        }
    }
}

private val plainConcat = object : ClassValue<Boolean>() {
    override fun computeValue(type: Class<*>): Boolean = runCatching {
        type.getMethod("concat", String::class.java, String::class.java, String::class.java).declaringClass == TextHud::class.java &&
            type.getMethod("getConcatString").declaringClass == TextHud::class.java
    }.getOrDefault(false)
}
