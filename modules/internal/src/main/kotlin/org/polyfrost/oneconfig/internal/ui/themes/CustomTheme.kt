@file:OptIn(ExperimentalDesignUiApi::class)

package org.polyfrost.oneconfig.internal.ui.themes

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.google.gson.JsonArray
import com.google.gson.JsonElement
import com.google.gson.JsonObject
import com.google.gson.JsonParseException
import org.polyfrost.design.ui.ExperimentalDesignUiApi
import org.polyfrost.design.ui.internal.themes.MinecraftDark
import org.polyfrost.design.ui.internal.themes.MinecraftLight
import org.polyfrost.design.ui.internal.themes.MinecraftTypography
import org.polyfrost.design.ui.internal.themes.PaletteAccent
import org.polyfrost.design.ui.internal.themes.PaletteAccentOption
import org.polyfrost.design.ui.internal.themes.PaletteInfo
import org.polyfrost.design.ui.internal.themes.PolyGlassDark
import org.polyfrost.design.ui.internal.themes.PolyGlassLight
import org.polyfrost.design.ui.internal.themes.PolyfrostedDark
import org.polyfrost.design.ui.internal.themes.PolyfrostedLight
import org.polyfrost.design.ui.internal.themes.Radii
import org.polyfrost.design.ui.internal.themes.UITheme
import org.polyfrost.design.ui.internal.themes.UITypography
import org.polyfrost.design.ui.internal.themes.clearPalette
import org.polyfrost.design.ui.internal.themes.isCustom
import org.polyfrost.design.ui.internal.themes.palette
import org.polyfrost.design.ui.internal.themes.readableOn
import org.polyfrost.design.ui.internal.themes.withPalette
import org.polyfrost.design.ui.theme.FontSlot
import org.polyfrost.design.ui.theme.FontSlotSpec
import org.polyfrost.oneconfig.api.config.v1.ConfigManager
import org.polyfrost.oneconfig.utils.v1.JsonUtils
import org.polyfrost.oneconfig.utils.v1.Multithreading
import org.slf4j.LoggerFactory
import java.io.ByteArrayOutputStream
import java.nio.charset.StandardCharsets
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import java.nio.file.StandardOpenOption
import java.nio.file.attribute.FileTime
import java.util.Base64
import java.util.UUID
import java.util.concurrent.ScheduledFuture
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicLong
import java.util.zip.Deflater
import java.util.zip.Inflater

enum class CustomBase { POLYFROSTED, POLYGLASS, MINECRAFT }

enum class CustomCorners { ROUNDED, SOFT, SQUARE }

enum class CustomFont { POPPINS, MINECRAFT }

@Immutable
data class CustomFontPick(val family: String, val sizeAdjust: Float = 1f)

@Immutable
data class CustomThemeSpec(
    val id: String,
    val name: String,
    val base: CustomBase,
    val light: Boolean,
    val background: Color,
    val surface: Color,
    val text: Color,
    val textSecondary: Color,
    val border: Color,
    val accent: Color?,
    val corners: CustomCorners,
    val glass: Int,
    val font: CustomFont = nativeFont(base),
    val fonts: Map<FontSlot, CustomFontPick> = emptyMap(),
) {
    val themeId: String get() = "custom-$id"

    val textSlot: FontSlot get() = if (font == CustomFont.MINECRAFT) FontSlot.Pixel else FontSlot.Sans

    val textPick: CustomFontPick? get() = fonts[textSlot]

    fun fontSpecs(): Map<FontSlot, FontSlotSpec> =
        fonts.filterKeys { it == textSlot || it == FontSlot.Display || it == FontSlot.Mono }
            .mapValues { (_, pick) -> FontSlotSpec(pick.family, sizeAdjust = pick.sizeAdjust) }

    fun withBuiltinFont(font: CustomFont): CustomThemeSpec = copy(font = font, fonts = fonts - FontSlot.Sans - FontSlot.Pixel)

    fun withTextFamily(family: String): CustomThemeSpec = withTextFamily(family, textPick != null && font == CustomFont.MINECRAFT)

    fun withTextFamily(family: String, pixel: Boolean): CustomThemeSpec {
        val name = sanitizeFamily(family) ?: return this
        val current = textPick
        return withTextPick(CustomFontPick(name, if (current?.family == name) current.sizeAdjust else 1f), pixel)
    }

    fun withPixelText(pixel: Boolean): CustomThemeSpec = textPick?.let { withTextPick(it, pixel) } ?: this

    fun withSlotFamily(slot: FontSlot, family: String?): CustomThemeSpec {
        val name = family?.let(::sanitizeFamily) ?: return copy(fonts = fonts - slot)
        val current = fonts[slot]
        if (current?.family == name) return this
        return copy(fonts = fonts + (slot to CustomFontPick(name)))
    }

    fun withSizeAdjust(slot: FontSlot, value: Float): CustomThemeSpec {
        val current = fonts[slot] ?: return this
        val size = UiFonts.clampSize(value)
        if (current.sizeAdjust == size) return this
        return copy(fonts = fonts + (slot to current.copy(sizeAdjust = size)))
    }

    private fun withTextPick(pick: CustomFontPick, pixel: Boolean): CustomThemeSpec = copy(
        font = if (pixel) CustomFont.MINECRAFT else CustomFont.POPPINS,
        fonts = fonts - FontSlot.Sans - FontSlot.Pixel + ((if (pixel) FontSlot.Pixel else FontSlot.Sans) to pick),
    )

    fun toUITheme(): UITheme {
        val baseTheme = baseTheme(base, light)
        val glassBase = base == CustomBase.POLYGLASS
        val g = glass.coerceIn(0, 100) / 100f
        val shapes = cornerShapes(corners)
        val theme = baseTheme.copy(
            previewImage = themeId,
            name = name,
            pageBackground = background.copy(alpha = if (glassBase) 1f - 0.45f * g else baseTheme.pageBackground.alpha),
            sidebarBackground = lerp(background, surface, 0.25f).copy(alpha = if (glassBase) 1f - 0.4f * g else baseTheme.sidebarBackground.alpha),
            chipBackground = surface.copy(alpha = if (glassBase) 0.7f else baseTheme.chipBackground.alpha),
            modCardBackground = surface.copy(alpha = if (glassBase) 0.35f else baseTheme.modCardBackground.alpha),
            componentBackground = surface.copy(alpha = if (glassBase) 1f - 0.55f * g else baseTheme.componentBackground.alpha),
            popupBackground = surface.copy(alpha = if (glassBase) 1f - 0.2f * g else baseTheme.popupBackground.alpha),
            borderColor = border,
            textColor = text,
            textColorSecondary = textSecondary,
            accentTextColor = accent?.let(::readableOn) ?: baseTheme.accentTextColor,
            controlThumbColor = baseTheme.controlThumbColor,
            backgroundShape = shapes.background,
            sideBarNavigationEntryShape = shapes.small,
            modCardShape = shapes.medium,
            checkBoxShape = shapes.tiny,
            buttonShape = shapes.small,
            popupShape = shapes.medium,
            circleShape = shapes.circle,
            typography = fontTypography(font),
        )
        UITheme.copyExtras(baseTheme.previewImage, themeId)
        if (glassBase && glass <= 0) theme.withoutGlassEffects()
        clearPalette(themeId)
        theme.withShapes(shapes.modIcon, shapes.scrollBar)
        accent?.let { theme.withPalette(PaletteInfo(themeId, name, listOf(PaletteAccentOption(name, it)), 0)) }
        return theme.withControlTrackColor(lerp(text, background, 0.5f))
    }

    fun encode(): String {
        val bytes = toJson(false).toString().toByteArray(StandardCharsets.UTF_8)
        val deflater = Deflater(Deflater.BEST_COMPRESSION)
        deflater.setInput(bytes)
        deflater.finish()
        val out = ByteArrayOutputStream()
        val buf = ByteArray(256)
        while (!deflater.finished()) {
            val n = deflater.deflate(buf)
            out.write(buf, 0, n)
        }
        deflater.end()
        return CODE_PREFIX + Base64.getUrlEncoder().withoutPadding().encodeToString(out.toByteArray())
    }

    internal fun toJson(withId: Boolean): JsonObject = JsonObject().apply {
        addProperty("v", 1)
        if (withId) addProperty("id", id)
        addProperty("name", name)
        addProperty("base", base.name.lowercase())
        addProperty("light", light)
        add("c", JsonObject().apply {
            addProperty("bg", hex(background))
            addProperty("surface", hex(surface))
            addProperty("text", hex(text))
            addProperty("text2", hex(textSecondary))
            addProperty("border", hex(border))
            accent?.let { addProperty("accent", hex(it)) }
        })
        addProperty("corners", corners.name.lowercase())
        addProperty("glass", glass.coerceIn(0, 100))
        addProperty("font", font.name.lowercase())
        if (fonts.isNotEmpty()) {
            add("fonts", JsonObject().apply {
                FontSlot.entries.forEach { slot ->
                    val pick = fonts[slot] ?: return@forEach
                    add(slot.id, JsonObject().apply {
                        addProperty("family", pick.family)
                        if (pick.sizeAdjust != 1f) addProperty("size-adjust", pick.sizeAdjust)
                    })
                }
            })
        }
    }

    companion object {
        const val MAX = 8
        const val NAME_LIMIT = 24
        const val CODE_PREFIX = "OC1."

        private const val MAX_CODE_LENGTH = 1024
        private const val MAX_JSON_BYTES = 4096
        private const val FAMILY_LIMIT = 64
        private val HEX = Regex("^#?([0-9A-Fa-f]{6}|[0-9A-Fa-f]{8})$")

        fun fromBase(id: String, name: String, base: CustomBase, light: Boolean): CustomThemeSpec {
            val theme = baseTheme(base, light)
            return CustomThemeSpec(
                id = id,
                name = sanitizeName(name),
                base = base,
                light = light,
                background = theme.pageBackground.copy(alpha = 1f),
                surface = theme.componentBackground.copy(alpha = 1f),
                text = theme.textColor,
                textSecondary = theme.textColorSecondary,
                border = theme.borderColor,
                accent = null,
                corners = if (base == CustomBase.MINECRAFT) CustomCorners.SQUARE else CustomCorners.ROUNDED,
                glass = when (base) {
                    CustomBase.POLYGLASS -> 100
                    CustomBase.POLYFROSTED -> 50
                    CustomBase.MINECRAFT -> 0
                },
            )
        }

        fun decode(code: String, id: String): CustomThemeSpec? {
            val trimmed = code.trim()
            if (trimmed.length > MAX_CODE_LENGTH || !trimmed.startsWith(CODE_PREFIX)) return null
            val compressed = runCatching { Base64.getUrlDecoder().decode(trimmed.substring(CODE_PREFIX.length)) }.getOrNull() ?: return null
            val json = inflate(compressed) ?: return null
            val root = JsonUtils.parseOrNull(json)?.takeIf { it.isJsonObject }?.asJsonObject ?: return null
            return fromJson(root, id)
        }

        internal fun fromJson(root: JsonObject, id: String): CustomThemeSpec? = runCatching { parse(root, id) }.getOrNull()

        internal fun parse(root: JsonObject, id: String): CustomThemeSpec {
            if (root.has("v") && root.int("v") != 1) invalid("\"v\" must be 1")
            val base = root.string("base")?.let { b -> CustomBase.entries.firstOrNull { it.name.equals(b, true) } }
                ?: invalid("\"base\" must be one of ${CustomBase.entries.joinToString { it.name.lowercase() }}")
            val light = root.get("light")?.takeIf { it.isJsonPrimitive && it.asJsonPrimitive.isBoolean }?.asBoolean
                ?: invalid("\"light\" must be true or false")
            val c = root.get("c")?.takeIf { it.isJsonObject }?.asJsonObject ?: invalid("\"c\" must be an object of colours")
            val accentRaw = c.get("accent")
            val accent = if (accentRaw == null || accentRaw.isJsonNull) null else color(c, "accent").copy(alpha = 1f)
            val font = root.string("font")?.let { f -> CustomFont.entries.firstOrNull { it.name.equals(f, true) } } ?: nativeFont(base)
            val corners = when (val raw = root.string("corners")) {
                null -> CustomCorners.ROUNDED
                else -> CustomCorners.entries.firstOrNull { it.name.equals(raw, true) }
                    ?: invalid("\"corners\" must be one of ${CustomCorners.entries.joinToString { it.name.lowercase() }}")
            }
            return CustomThemeSpec(
                id = id,
                name = sanitizeName(root.string("name") ?: ""),
                base = base,
                light = light,
                background = color(c, "bg").copy(alpha = 1f),
                surface = color(c, "surface").copy(alpha = 1f),
                text = color(c, "text").copy(alpha = 1f),
                textSecondary = color(c, "text2"),
                border = color(c, "border"),
                accent = accent,
                corners = corners,
                glass = (root.int("glass") ?: 0).coerceIn(0, 100),
                font = font,
                fonts = parseFonts(root),
            )
        }

        private fun invalid(reason: String): Nothing = throw IllegalArgumentException(reason)

        private fun color(c: JsonObject, key: String): Color =
            parseHex(c.get(key)) ?: invalid("\"c.$key\" must be a colour like \"#RRGGBB\" or \"#AARRGGBB\"")

        private fun parseFonts(root: JsonObject): Map<FontSlot, CustomFontPick> {
            val fonts = root.get("fonts")?.takeIf { it.isJsonObject }?.asJsonObject ?: return emptyMap()
            val picks = LinkedHashMap<FontSlot, CustomFontPick>()
            for ((key, value) in fonts.entrySet()) {
                val slot = FontSlot.fromId(key) ?: continue
                val entry = value.takeIf { it.isJsonObject }?.asJsonObject ?: continue
                val family = entry.string("family")?.let(::sanitizeFamily) ?: continue
                val size = entry.get("size-adjust")?.takeIf { it.isJsonPrimitive && it.asJsonPrimitive.isNumber }?.asFloat ?: 1f
                picks[slot] = CustomFontPick(family, UiFonts.clampSize(size))
            }
            return picks
        }

        fun sanitizeFamily(raw: String): String? =
            raw.filter { !it.isISOControl() }.trim().take(FAMILY_LIMIT).trim().takeIf { it.isNotEmpty() }

        fun sanitizeName(raw: String): String {
            val cleaned = raw.filter { it != '§' && !it.isISOControl() }.trim().take(NAME_LIMIT).trim()
            return cleaned.ifEmpty { "Custom" }
        }

        private fun inflate(data: ByteArray): String? {
            val inflater = Inflater()
            return try {
                inflater.setInput(data)
                val out = ByteArrayOutputStream()
                val buf = ByteArray(512)
                while (!inflater.finished()) {
                    val n = inflater.inflate(buf)
                    if (n == 0 && (inflater.needsInput() || inflater.needsDictionary())) return null
                    out.write(buf, 0, n)
                    if (out.size() > MAX_JSON_BYTES) return null
                }
                String(out.toByteArray(), StandardCharsets.UTF_8)
            } catch (_: Exception) {
                null
            } finally {
                inflater.end()
            }
        }

        private fun parseHex(element: JsonElement?): Color? {
            if (element == null || !element.isJsonPrimitive || !element.asJsonPrimitive.isString) return null
            val s = element.asString.trim()
            if (!HEX.matches(s)) return null
            val digits = s.removePrefix("#")
            return Color((if (digits.length == 6) "FF$digits" else digits).toLong(16).toInt())
        }

        private fun hex(color: Color): String = "#%08X".format(color.toArgb())

        private fun JsonObject.string(key: String): String? =
            get(key)?.takeIf { it.isJsonPrimitive && it.asJsonPrimitive.isString }?.asString

        private fun JsonObject.int(key: String): Int? =
            get(key)?.takeIf { it.isJsonPrimitive && it.asJsonPrimitive.isNumber }?.asDouble?.takeIf { it.isFinite() }?.toInt()
    }
}

object CustomThemes {
    private val logger = LoggerFactory.getLogger("OneConfig/CustomThemes")
    private const val FILE_NAME = "custom-themes.json"
    private const val ARCHIVE_ENTRY = "oneconfig-custom-themes.json"
    private const val SELECTED_KEY = "selected"

    private val _specs = mutableStateListOf<CustomThemeSpec>()

    private var skipped: List<JsonElement> = emptyList()
    private var loaded = false

    @Volatile
    private var fileStamp: FileTime? = null
    private var pendingSave: ScheduledFuture<*>? = null

    @Volatile
    private var pendingBytes: ByteArray? = null
    private val writeSeq = AtomicLong()
    private val writeLock = Any()

    val specs: List<CustomThemeSpec> get() = _specs

    internal fun loadSpecs() {
        if (loaded) return
        loaded = true
        Runtime.getRuntime().addShutdownHook(Thread({ flush() }, "OneConfig custom themes save"))
        ConfigManager.addProfileArchiveContributor(object : ConfigManager.ProfileArchiveContributor {
            override fun entryName(): String = ARCHIVE_ENTRY

            override fun contribute(profile: String, profileDir: Path): ByteArray? = exportFor(profileDir)
        })
        try {
            val path = file()
            if (!Files.exists(path)) return
            fileStamp = stamp(path)
            val contents = read(path)
            if (contents == null) {
                backUp(path)
                return
            }
            _specs += contents.specs
            skipped = contents.skipped
        } catch (e: Exception) {
            logger.error("Failed to load {}", FILE_NAME, e)
            runCatching { backUp(file()) }
        }
    }

    private class FileContents(val specs: List<CustomThemeSpec>, val skipped: List<JsonElement>)

    private fun read(path: Path): FileContents? {
        val root = try {
            JsonUtils.parse(String(Files.readAllBytes(path), StandardCharsets.UTF_8))
        } catch (e: JsonParseException) {
            logger.error("{} is not valid JSON: {}", FILE_NAME, e.message)
            return null
        }
        val array = root.takeIf { it.isJsonArray }?.asJsonArray
        if (array == null) {
            logger.error("{} must be a JSON array of themes", FILE_NAME)
            return null
        }
        val specs = ArrayList<CustomThemeSpec>()
        val skipped = ArrayList<JsonElement>()
        array.forEachIndexed { index, element ->
            val reason = try {
                val obj = element.takeIf { it.isJsonObject }?.asJsonObject ?: throw IllegalArgumentException("not a JSON object")
                val id = obj.get("id")?.takeIf { it.isJsonPrimitive }?.asString?.filter { it.isLetterOrDigit() }?.take(16)
                when {
                    id.isNullOrEmpty() -> "\"id\" must be a short string of letters and digits"
                    specs.any { it.id == id } -> "another theme already uses the id $id"
                    specs.size >= CustomThemeSpec.MAX -> "only ${CustomThemeSpec.MAX} custom themes can be loaded"
                    else -> {
                        specs += CustomThemeSpec.parse(obj, id)
                        null
                    }
                }
            } catch (e: Exception) {
                e.message ?: e.toString()
            }
            if (reason != null) {
                logger.warn("Skipped theme #{} in {}, it is kept in the file: {}", index + 1, FILE_NAME, reason)
                skipped += element
            }
        }
        return FileContents(specs, skipped)
    }

    internal fun reloadIfChanged() {
        if (!loaded) return
        val contents = synchronized(writeLock) {
            if (pendingBytes != null) return
            val path = file()
            val stamp = stamp(path) ?: return
            if (stamp == fileStamp) return
            fileStamp = stamp
            try {
                read(path)
            } catch (e: Exception) {
                logger.error("Failed to reload {}", FILE_NAME, e)
                null
            }
        } ?: return
        val ids = contents.specs.mapTo(HashSet()) { it.id }
        val skippedIds = idsOf(contents.skipped)
        _specs.filter { it.id !in ids }.forEach { gone ->
            _specs.remove(gone)
            if (gone.id !in skippedIds) ThemeRegistry.removeCustom(gone.themeId)
        }
        for (spec in contents.specs) {
            val index = _specs.indexOfFirst { it.id == spec.id }
            if (index >= 0 && _specs[index] == spec) continue
            if (index >= 0) _specs[index] = spec else _specs += spec
            ThemeRegistry.upsertCustom(spec.toUITheme())
        }
        skipped = contents.skipped
        ThemeRegistry.restoreSavedCustom()
    }

    private fun idsOf(entries: List<JsonElement>): Set<String> = entries.mapNotNullTo(HashSet()) { element ->
        element.takeIf { it.isJsonObject }?.asJsonObject?.get("id")?.takeIf { it.isJsonPrimitive }?.asString?.filter { it.isLetterOrDigit() }?.take(16)
    }

    private fun stamp(path: Path): FileTime? = runCatching { Files.getLastModifiedTime(path) }.getOrNull()

    private fun exportFor(profileDir: Path): ByteArray? {
        val out = JsonArray()
        val pending = profileDir.resolve(ARCHIVE_ENTRY)
        if (Files.exists(pending)) {
            JsonUtils.parseOrNull(String(Files.readAllBytes(pending), StandardCharsets.UTF_8))?.takeIf { it.isJsonArray }?.asJsonArray?.forEach(out::add)
        }
        val selected = selectedCustomId(profileDir)
        val spec = selected?.let { id -> _specs.toList().firstOrNull { it.id == id } }
        if (spec != null && out.none { it.isJsonObject && it.asJsonObject.get("id")?.takeIf { id -> id.isJsonPrimitive }?.asString == spec.id }) {
            out.add(spec.toJson(true))
        }
        return if (out.size() == 0) null else out.toString().toByteArray(StandardCharsets.UTF_8)
    }

    private fun selectedCustomId(profileDir: Path): String? {
        val themes = profileDir.resolve("themes.json")
        if (!Files.exists(themes)) return null
        val root = JsonUtils.parseOrNull(String(Files.readAllBytes(themes), StandardCharsets.UTF_8))?.takeIf { it.isJsonObject }?.asJsonObject ?: return null
        val key = root.get("activeTheme")?.takeIf { it.isJsonPrimitive }?.asString ?: return null
        return key.takeIf { it.startsWith("custom:") }?.removePrefix("custom:")
    }

    internal class ProfileImports(val renamed: Map<String, String>, val pending: Set<String>, val activate: String?)

    internal fun adoptProfileThemes(selectedId: String?): ProfileImports {
        val none = ProfileImports(emptyMap(), emptySet(), null)
        val path = runCatching { ConfigManager.active().folder.resolve(ARCHIVE_ENTRY) }.getOrNull() ?: return none
        if (!Files.exists(path)) return none
        val renamed = mutableMapOf<String, String>()
        val pending = mutableSetOf<String>()
        var activate: String? = null
        var needsSave = false
        try {
            val array = JsonUtils.parseOrNull(String(Files.readAllBytes(path), StandardCharsets.UTF_8))?.takeIf { it.isJsonArray }?.asJsonArray
            val waiting = JsonArray()
            array?.forEach { element ->
                val obj = element.takeIf { it.isJsonObject }?.asJsonObject ?: return@forEach
                val id = obj.get("id")?.takeIf { it.isJsonPrimitive }?.asString?.filter { it.isLetterOrDigit() }?.take(16) ?: return@forEach
                if (id.isEmpty()) return@forEach
                val spec = CustomThemeSpec.fromJson(obj, id) ?: return@forEach
                val existing = _specs.firstOrNull { it.id == id }
                if (existing != null && existing.copy(name = spec.name).toJson(false) == spec.toJson(false)) {
                    needsSave = true
                    return@forEach
                }
                if (_specs.size >= CustomThemeSpec.MAX) {
                    logger.warn("Kept the imported custom theme {} for later: the limit of {} is reached", id, CustomThemeSpec.MAX)
                    val waitingId = if (existing == null) id else newId().also { renamed[id] = it }
                    obj.addProperty("id", waitingId)
                    if (id == selectedId) obj.addProperty(SELECTED_KEY, true)
                    waiting.add(obj)
                    pending += waitingId
                    return@forEach
                }
                val target = if (existing == null) spec else spec.copy(id = newId())
                update(target.copy(name = uniqueName(target.name)))
                needsSave = true
                if (target.id != id) renamed[id] = target.id
                if (id == selectedId && obj.get(SELECTED_KEY)?.takeIf { it.isJsonPrimitive }?.asBoolean == true) activate = target.id
            }
            if (needsSave && !flush()) return ProfileImports(emptyMap(), pending + renamed.keys, null)
            if (waiting.size() == 0) {
                Files.deleteIfExists(path)
            } else {
                Files.write(path, waiting.toString().toByteArray(StandardCharsets.UTF_8))
            }
        } catch (e: Exception) {
            logger.error("Failed to import custom themes from {}", path, e)
        }
        return ProfileImports(renamed, pending, activate)
    }

    private fun backUp(path: Path) {
        if (!Files.exists(path)) return
        val backup = path.resolveSibling("$FILE_NAME.bak")
        Files.copy(path, backup, StandardCopyOption.REPLACE_EXISTING)
        logger.warn("{} could not be read, kept a copy at {}", FILE_NAME, backup.fileName)
    }

    fun create(base: CustomBase, light: Boolean): CustomThemeSpec? {
        if (_specs.size >= CustomThemeSpec.MAX) return null
        val spec = CustomThemeSpec.fromBase(newId(), nextName(), base, light)
        update(spec)
        return spec
    }

    fun createFrom(theme: UITheme, name: String? = null): CustomThemeSpec? {
        if (_specs.size >= CustomThemeSpec.MAX) return null
        val id = newId()
        val source = theme.customSpec
        val spec = source?.copy(id = id) ?: run {
            val base = when {
                theme.isPolyGlass -> CustomBase.POLYGLASS
                theme.isMinecraftStyle -> CustomBase.MINECRAFT
                else -> CustomBase.POLYFROSTED
            }
            CustomThemeSpec.fromBase(id, theme.name, base, theme.textColor.luminance() < 0.5f).copy(
                background = theme.pageBackground.copy(alpha = 1f),
                surface = theme.componentBackground.copy(alpha = 1f),
                text = theme.textColor,
                textSecondary = theme.textColorSecondary,
                border = theme.borderColor,
                accent = theme.palette?.let(PaletteAccent::resolve),
                font = if (theme.pixelFont) CustomFont.MINECRAFT else CustomFont.POPPINS,
            )
        }
        val named = spec.copy(name = CustomThemeSpec.sanitizeName(name ?: "${source?.name ?: theme.name} copy"))
        update(named)
        return named
    }

    fun update(spec: CustomThemeSpec) {
        val clean = spec.copy(name = CustomThemeSpec.sanitizeName(spec.name), glass = spec.glass.coerceIn(0, 100))
        val index = _specs.indexOfFirst { it.id == clean.id }
        if (index >= 0) {
            _specs[index] = clean
        } else {
            if (_specs.size >= CustomThemeSpec.MAX) return
            _specs += clean
        }
        ThemeRegistry.upsertCustom(clean.toUITheme())
        scheduleSave()
    }

    fun remove(id: String) {
        val spec = _specs.firstOrNull { it.id == id } ?: return
        _specs.remove(spec)
        ThemeRegistry.removeCustom(spec.themeId)
        scheduleSave()
        ThemeRegistry.adoptPendingImports()
    }

    fun import(code: String): CustomThemeSpec? {
        if (_specs.size >= CustomThemeSpec.MAX) return null
        val decoded = CustomThemeSpec.decode(code, newId()) ?: return null
        val spec = decoded.copy(name = uniqueName(decoded.name))
        update(spec)
        return spec
    }

    private fun newId(): String {
        var id: String
        do {
            id = UUID.randomUUID().toString().replace("-", "").take(8)
        } while (_specs.any { it.id == id } || id in idsOf(skipped))
        return id
    }

    private fun uniqueName(name: String): String {
        if (_specs.none { it.name == name }) return name
        var n = 2
        while (true) {
            val suffix = " #$n"
            val candidate = name.take(CustomThemeSpec.NAME_LIMIT - suffix.length).trimEnd() + suffix
            if (_specs.none { it.name == candidate }) return candidate
            n++
        }
    }

    private fun nextName(): String {
        var n = 1
        while (_specs.any { it.name == "Custom $n" }) n++
        return "Custom $n"
    }

    private fun file(): Path = ConfigManager.internal().folder.resolve(FILE_NAME)

    private fun scheduleSave() {
        val bytes = JsonArray().apply {
            _specs.forEach { add(it.toJson(true)) }
            skipped.forEach(::add)
        }.toString().toByteArray(StandardCharsets.UTF_8)
        val seq = writeSeq.incrementAndGet()
        synchronized(writeLock) { pendingBytes = bytes }
        pendingSave?.cancel(false)
        pendingSave = Multithreading.submitScheduled({
            synchronized(writeLock) {
                if (seq == writeSeq.get()) writePending()
            }
        }, 500, TimeUnit.MILLISECONDS)
    }

    private fun flush(): Boolean = synchronized(writeLock) { writePending() }

    private fun writePending(): Boolean {
        val bytes = pendingBytes ?: return true
        try {
            val path = file()
            Files.createDirectories(path.parent)
            val temp = path.resolveSibling("$FILE_NAME.tmp")
            Files.write(temp, bytes, StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING, StandardOpenOption.WRITE)
            try {
                Files.move(temp, path, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING)
            } catch (_: Exception) {
                Files.move(temp, path, StandardCopyOption.REPLACE_EXISTING)
            }
            fileStamp = stamp(path)
            if (pendingBytes === bytes) pendingBytes = null
            return true
        } catch (e: Exception) {
            logger.error("Failed to save {}", FILE_NAME, e)
            return false
        }
    }
}

val UITheme.customSpec: CustomThemeSpec? get() = if (isCustom) CustomThemes.specs.firstOrNull { it.themeId == previewImage } else null

val UITheme.previewAsset: String get() = customSpec?.let { baseTheme(it.base, it.light).previewImage } ?: previewImage

internal fun baseTheme(base: CustomBase, light: Boolean): UITheme = when (base) {
    CustomBase.POLYFROSTED -> if (light) PolyfrostedLight else PolyfrostedDark
    CustomBase.POLYGLASS -> if (light) PolyGlassLight else PolyGlassDark
    CustomBase.MINECRAFT -> if (light) MinecraftLight else MinecraftDark
}

fun siblingTheme(theme: UITheme, light: Boolean): UITheme {
    val themes = ThemeRegistry.registry.toList()
    theme.palette?.group?.let { group ->
        themes.firstOrNull { it.palette?.group == group && it.isLight == light }?.let { return it }
    }
    theme.customSpec?.let { return baseTheme(it.base, light) }
    if (!theme.isCustom) {
        val family = familyName(theme.name)
        themes.firstOrNull { !it.isCustom && familyName(it.name) == family && it.isLight == light }?.let { return it }
    }
    val style = when {
        theme.isPolyGlass -> CustomBase.POLYGLASS
        theme.isMinecraftStyle -> CustomBase.MINECRAFT
        else -> CustomBase.POLYFROSTED
    }
    return baseTheme(style, light)
}

private fun familyName(name: String): String = name.removeSuffix(" Light").removeSuffix(" Dark")

fun nativeFont(base: CustomBase): CustomFont =
    if (base == CustomBase.MINECRAFT) CustomFont.MINECRAFT else CustomFont.POPPINS

private fun fontTypography(font: CustomFont): UITypography = when (font) {
    CustomFont.POPPINS -> PolyfrostedDark.typography
    CustomFont.MINECRAFT -> MinecraftTypography
}

private class CornerShapes(
    val background: Shape,
    val small: Shape,
    val medium: Shape,
    val tiny: Shape,
    val circle: Shape,
    val modIcon: Shape,
    val scrollBar: Shape,
)

private fun rounded(dp: Dp): Shape = RoundedCornerShape(dp)

private fun cornerShapes(corners: CustomCorners): CornerShapes = when (corners) {
    CustomCorners.ROUNDED -> CornerShapes(rounded(Radii.LG), rounded(Radii.SM), rounded(Radii.MD), rounded(Radii.XS), CircleShape, rounded(4.dp), rounded(8.dp))
    CustomCorners.SOFT -> CornerShapes(rounded(Radii.SM), rounded(4.dp), rounded(Radii.SM), rounded(3.dp), rounded(4.dp), rounded(2.dp), rounded(4.dp))
    CustomCorners.SQUARE -> CornerShapes(rounded(0.dp), rounded(0.dp), rounded(0.dp), rounded(0.dp), rounded(0.dp), rounded(0.dp), rounded(0.dp))
}
