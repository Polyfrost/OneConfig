package org.polyfrost.oneconfig.internal.legacy

//? if = 1.8.9 {
/*import java.util.Locale
import org.polyfrost.oneconfig.internal.utils.LegacyVideoModeFormat

object LegacyOptionsFormat {
    private const val NAMED_KEYS_VERSION = 1446
    // OptionsKeyTranslationFix
    private const val LOWERCASE_LANG_VERSION = 816
    // OptionsLowerCaseLanguageFix
    private const val BOOLEAN_AO_VERSION = 3214
    // OptionsAmbientOcclusionFix
    private const val SDL_VIDEO_MODE_VERSION = 5023
    // 26.3

    private const val UNKNOWN = "key.keyboard.unknown"
    private const val MOUSE_PREFIX = "key.mouse."
    private const val KEY_PREFIX = "key_"
    private const val LANG_PREFIX = "lang:"
    private const val AO_PREFIX = "ao:"
    private const val CLOUDS_PREFIX = "renderClouds:"
    private val NAMES = HashMap<Int, String>()
    private val CODES = HashMap<String, Int>()

    // Follows vanilla OptionsKeyLwjgl3Fix table
    init {
        put(1, "key.keyboard.escape")
        put(2, "key.keyboard.1")
        put(3, "key.keyboard.2")
        put(4, "key.keyboard.3")
        put(5, "key.keyboard.4")
        put(6, "key.keyboard.5")
        put(7, "key.keyboard.6")
        put(8, "key.keyboard.7")
        put(9, "key.keyboard.8")
        put(10, "key.keyboard.9")
        put(11, "key.keyboard.0")
        put(12, "key.keyboard.minus")
        put(13, "key.keyboard.equal")
        put(14, "key.keyboard.backspace")
        put(15, "key.keyboard.tab")
        put(16, "key.keyboard.q")
        put(17, "key.keyboard.w")
        put(18, "key.keyboard.e")
        put(19, "key.keyboard.r")
        put(20, "key.keyboard.t")
        put(21, "key.keyboard.y")
        put(22, "key.keyboard.u")
        put(23, "key.keyboard.i")
        put(24, "key.keyboard.o")
        put(25, "key.keyboard.p")
        put(26, "key.keyboard.left.bracket")
        put(27, "key.keyboard.right.bracket")
        put(28, "key.keyboard.enter")
        put(29, "key.keyboard.left.control")
        put(30, "key.keyboard.a")
        put(31, "key.keyboard.s")
        put(32, "key.keyboard.d")
        put(33, "key.keyboard.f")
        put(34, "key.keyboard.g")
        put(35, "key.keyboard.h")
        put(36, "key.keyboard.j")
        put(37, "key.keyboard.k")
        put(38, "key.keyboard.l")
        put(39, "key.keyboard.semicolon")
        put(40, "key.keyboard.apostrophe")
        put(41, "key.keyboard.grave.accent")
        put(42, "key.keyboard.left.shift")
        put(43, "key.keyboard.backslash")
        put(44, "key.keyboard.z")
        put(45, "key.keyboard.x")
        put(46, "key.keyboard.c")
        put(47, "key.keyboard.v")
        put(48, "key.keyboard.b")
        put(49, "key.keyboard.n")
        put(50, "key.keyboard.m")
        put(51, "key.keyboard.comma")
        put(52, "key.keyboard.period")
        put(53, "key.keyboard.slash")
        put(54, "key.keyboard.right.shift")
        put(55, "key.keyboard.keypad.multiply")
        put(56, "key.keyboard.left.alt")
        put(57, "key.keyboard.space")
        put(58, "key.keyboard.caps.lock")
        put(59, "key.keyboard.f1")
        put(60, "key.keyboard.f2")
        put(61, "key.keyboard.f3")
        put(62, "key.keyboard.f4")
        put(63, "key.keyboard.f5")
        put(64, "key.keyboard.f6")
        put(65, "key.keyboard.f7")
        put(66, "key.keyboard.f8")
        put(67, "key.keyboard.f9")
        put(68, "key.keyboard.f10")
        put(69, "key.keyboard.num.lock")
        put(70, "key.keyboard.scroll.lock")
        put(71, "key.keyboard.keypad.7")
        put(72, "key.keyboard.keypad.8")
        put(73, "key.keyboard.keypad.9")
        put(74, "key.keyboard.keypad.subtract")
        put(75, "key.keyboard.keypad.4")
        put(76, "key.keyboard.keypad.5")
        put(77, "key.keyboard.keypad.6")
        put(78, "key.keyboard.keypad.add")
        put(79, "key.keyboard.keypad.1")
        put(80, "key.keyboard.keypad.2")
        put(81, "key.keyboard.keypad.3")
        put(82, "key.keyboard.keypad.0")
        put(83, "key.keyboard.keypad.decimal")
        put(87, "key.keyboard.f11")
        put(88, "key.keyboard.f12")
        put(100, "key.keyboard.f13")
        put(101, "key.keyboard.f14")
        put(102, "key.keyboard.f15")
        put(103, "key.keyboard.f16")
        put(104, "key.keyboard.f17")
        put(105, "key.keyboard.f18")
        put(113, "key.keyboard.f19")
        put(141, "key.keyboard.keypad.equal")
        put(156, "key.keyboard.keypad.enter")
        put(157, "key.keyboard.right.control")
        put(181, "key.keyboard.keypad.divide")
        put(183, "key.keyboard.print.screen")
        put(184, "key.keyboard.right.alt")
        put(197, "key.keyboard.pause")
        put(199, "key.keyboard.home")
        put(200, "key.keyboard.up")
        put(201, "key.keyboard.page.up")
        put(203, "key.keyboard.left")
        put(205, "key.keyboard.right")
        put(207, "key.keyboard.end")
        put(208, "key.keyboard.down")
        put(209, "key.keyboard.page.down")
        put(210, "key.keyboard.insert")
        put(211, "key.keyboard.delete")
        put(219, "key.keyboard.left.win")
        put(220, "key.keyboard.right.win")
        put(221, "key.keyboard.menu")
        // codes Pylon adds beyond LWJGL2
        put(161, "key.keyboard.world.1")
        put(162, "key.keyboard.world.2")
        put(309, "key.keyboard.f20")
        put(310, "key.keyboard.f21")
        put(311, "key.keyboard.f22")
        put(312, "key.keyboard.f23")
        put(313, "key.keyboard.f24")
        put(314, "key.keyboard.f25")
    }

    private fun toName(code: Int): String {
        if (code == 0) return UNKNOWN
        if (code < 0) {
            val button = code + 100
            return when (button) {
                0 -> MOUSE_PREFIX + "left"
                1 -> MOUSE_PREFIX + "right"
                2 -> MOUSE_PREFIX + "middle"
                else -> if (button > 2) MOUSE_PREFIX + (button + 1) else UNKNOWN
            }
        }
        return NAMES.getOrDefault(code, UNKNOWN)
    }

    private fun toCode(name: String): Int? {
        if (UNKNOWN == name) return 0
        if (!name.startsWith(MOUSE_PREFIX)) return CODES[name]
        val button = name.substring(MOUSE_PREFIX.length)
        return when (button) {
            "left" -> -100
            "right" -> -99
            "middle" -> -98
            else -> {
                try {
                    val number = Integer.parseInt(button)
                    if (number > 3) number - 1 - 100 else null
                } catch (_: NumberFormatException) {
                    null
                }
            }
        }
    }

    @JvmStatic
    fun toLegacyLine(line: String): String {
        if (line.startsWith(KEY_PREFIX)) {
            val colon = line.lastIndexOf(':')
            val code = toCode(line.substring(colon + 1))
            return if (code == null) line else line.substring(0, colon + 1) + code
        }
        if (line.startsWith(LANG_PREFIX)) {
            val region = line.lastIndexOf('_') + 1
            if (region > LANG_PREFIX.length) return line.substring(0, region) + line.substring(region).uppercase(Locale.ROOT)
        }
        if (line.startsWith(CLOUDS_PREFIX)) {
            val value = line.substring(CLOUDS_PREFIX.length)
            if (value.length >= 2 && value.startsWith("\"") && value.endsWith("\"")) {
                return CLOUDS_PREFIX + value.substring(1, value.length - 1)
            }
        }
        return line
    }

    @JvmStatic
    fun toModernLine(line: String, dataVersion: Int): String {
        try {
            if (line.startsWith(KEY_PREFIX) && dataVersion >= NAMED_KEYS_VERSION) {
                val colon = line.lastIndexOf(':')
                return line.substring(0, colon + 1) + toName(Integer.parseInt(line.substring(colon + 1)))
            }
            if (line.startsWith(LANG_PREFIX) && dataVersion >= LOWERCASE_LANG_VERSION) {
                return line.lowercase(Locale.ROOT)
            }
            if (line.startsWith(AO_PREFIX) && dataVersion >= BOOLEAN_AO_VERSION) {
                return AO_PREFIX + (Integer.parseInt(line.substring(AO_PREFIX.length)) != 0)
            }
            if (line.startsWith(LegacyVideoModeFormat.OPTION_PREFIX) && dataVersion >= SDL_VIDEO_MODE_VERSION) {
                return LegacyVideoModeFormat.OPTION_PREFIX + LegacyVideoModeFormat.toJson(line.substring(LegacyVideoModeFormat.OPTION_PREFIX.length))
            }
        } catch (_: NumberFormatException) {
            // a malformed value is passed on unchanged
        }
        return line
    }

    private fun put(code: Int, name: String) {
        NAMES[code] = name
        CODES[name] = code
    }
}
*///?}
