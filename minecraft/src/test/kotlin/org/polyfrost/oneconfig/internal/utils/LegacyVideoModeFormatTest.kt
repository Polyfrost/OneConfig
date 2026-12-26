package org.polyfrost.oneconfig.internal.utils

import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class LegacyVideoModeFormatTest {
    @Test
    fun readsBothFormats() {
        assertArrayEquals(intArrayOf(1920, 1080, 144), LegacyVideoModeFormat.toSize("1920x1080@144:24"))
        assertArrayEquals(intArrayOf(1280, 720, 60), LegacyVideoModeFormat.toSize("1280x720"))
        assertArrayEquals(intArrayOf(2560, 1440, 60), LegacyVideoModeFormat.toSize("{\"width\":2560,\"height\":1440,\"red_bits\":8,\"green_bits\":8,\"blue_bits\":8,\"refresh_rate\":59.94}"))
    }

    @Test
    fun convertsToLegacyFormat() {
        assertEquals("1920x1080@240:24", LegacyVideoModeFormat.toLegacy("{\"width\":1920,\"height\":1080,\"red_bits\":8,\"green_bits\":8,\"blue_bits\":8,\"refresh_rate\":239.76}"))
        assertEquals("2560x1440@60:30", LegacyVideoModeFormat.toLegacy("{\"width\":2560,\"height\":1440,\"red_bits\":10,\"green_bits\":10,\"blue_bits\":10,\"refresh_rate\":59.94}"))
        for (kept in arrayOf<String?>(null, "", "garbage", "{\"width\":1920}", "1920x1080", "1920x1080@144:30")) {
            assertEquals(kept, LegacyVideoModeFormat.toLegacy(kept))
        }
    }

    @Test
    fun rejectsGarbage() {
        assertNull(LegacyVideoModeFormat.toSize(null))
        assertNull(LegacyVideoModeFormat.toSize(""))
        assertNull(LegacyVideoModeFormat.toSize("{\"width\":1920}"))
        assertNull(LegacyVideoModeFormat.toSize("0x0@60:24"))
    }

    @Test
    fun detectsLegacyFormat() {
        assertTrue(LegacyVideoModeFormat.isLegacy("1920x1080@144:24"))
        assertFalse(LegacyVideoModeFormat.isLegacy(LegacyVideoModeFormat.toJson("1920x1080@144:24")))
        assertFalse(LegacyVideoModeFormat.isLegacy(null))
        assertFalse(LegacyVideoModeFormat.isLegacy("garbage"))
    }
}
