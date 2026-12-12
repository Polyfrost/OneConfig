package org.polyfrost.oneconfig.internal.ui.themes

import androidx.compose.ui.graphics.Color
import com.google.gson.JsonObject
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.polyfrost.oneconfig.utils.v1.JsonUtils

class CustomThemeSpecTest {
    private fun json(text: String): JsonObject = JsonUtils.parse(text).asJsonObject

    private val handWritten = """
        {"id": "wall", "name": "Wallpaper", "base": "polyfrosted", "light": false,
         "c": {"bg": "#1e1e2e", "surface": "313244", "text": "#CDD6F4", "text2": "#80A6ADC8", "border": "#45475a", "accent": "#89b4fa"}}
    """

    @Test
    fun readsSixDigitColoursWithoutVersion() {
        val spec = CustomThemeSpec.parse(json(handWritten), "wall")
        assertEquals(Color(0xFF1E1E2E), spec.background)
        assertEquals(Color(0xFF313244), spec.surface)
        assertEquals(Color(0x80A6ADC8), spec.textSecondary)
        assertEquals(Color(0xFF89B4FA), spec.accent)
    }

    @Test
    fun roundTripsThroughSavedForm() {
        val spec = CustomThemeSpec.parse(json(handWritten), "wall")
        assertEquals(spec, CustomThemeSpec.parse(spec.toJson(true), "wall"))
    }

    @Test
    fun namesTheBadField() {
        val obj = json(handWritten)
        obj.getAsJsonObject("c").addProperty("bg", "rgb(1,2,3)")
        val error = assertThrows<IllegalArgumentException> { CustomThemeSpec.parse(obj, "wall") }
        assertTrue(error.message!!.contains("c.bg"))
        assertNull(CustomThemeSpec.fromJson(obj, "wall"))
    }

    @Test
    fun rejectsOtherVersions() {
        val obj = json(handWritten)
        obj.addProperty("v", 2)
        assertNull(CustomThemeSpec.fromJson(obj, "wall"))
    }
}
