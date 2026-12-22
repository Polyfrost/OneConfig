package org.polyfrost.oneconfig.internal.utils

import java.util.Locale
import java.util.regex.Pattern
import kotlin.math.roundToInt

object LegacyVideoModeFormat {
    const val OPTION_PREFIX: String = "fullscreenResolution:"
    private val LEGACY = Pattern.compile("(\\d+)x(\\d+)(?:@(\\d+)(?::(\\d+))?)?")
    private val JSON_BITS = Pattern.compile("\"(?:red|green|blue)_bits\"\\s*:\\s*(\\d+)")
    private val JSON_FIELD = Pattern.compile("\"(width|height|refresh_rate)\"\\s*:\\s*(\\d+(?:\\.\\d+)?)")

    @JvmStatic
    fun isLegacy(mode: String?): Boolean = mode != null && toJson(mode) != mode

    @JvmStatic
    fun toJson(mode: String?): String? {
        if (mode == null) return null
        val m = LEGACY.matcher(mode.trim { it <= ' ' })
        if (!m.matches()) return mode
        try {
            val rate = m.group(3)?.toInt() ?: 60
            val channelBits = (m.group(4)?.toInt() ?: 24) / 3
            return String.format(Locale.ROOT,
                "{\"width\":%d,\"height\":%d,\"red_bits\":%d,\"green_bits\":%d,\"blue_bits\":%d,\"refresh_rate\":%d.0}",
                m.group(1).toInt(), m.group(2).toInt(), channelBits, channelBits, channelBits, rate)
        } catch (_: NumberFormatException) {
            return mode
        }
    }

    @JvmStatic
    fun toLegacy(mode: String?): String? {
        if (mode == null || LEGACY.matcher(mode.trim { it <= ' ' }).matches()) return mode
        val size = toSize(mode) ?: return mode
        var bits = 0
        var channels = 0
        val m = JSON_BITS.matcher(mode)
        while (m.find()) {
            bits += m.group(1).toInt()
            channels++
        }
        return "${size[0]}x${size[1]}@${size[2]}:${if (channels == 3) bits else 24}"
    }

    @JvmStatic
    fun toSize(mode: String?): IntArray? {
        if (mode == null) return null
        val size = IntArray(3)
        var found = 0
        val m = JSON_FIELD.matcher(toJson(mode))
        while (m.find()) {
            val value = m.group(2).toDouble().roundToInt()
            when (m.group(1)) {
                "width" -> { size[0] = value; found = found or 1 }
                "height" -> { size[1] = value; found = found or 2 }
                else -> { size[2] = value; found = found or 4 }
            }
        }
        return if (found == 7 && size[0] > 0 && size[1] > 0) size else null
    }
}
