package org.polyfrost.oneconfig.api.notifications.v1

import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.polyfrost.compose.render.PolyFont

class WrapTextTest {
    private val previous = PolyFont.engine

    @BeforeEach
    fun installEngine() {
        PolyFont.engine = object : PolyFont.Engine {
            override fun measureTextWidth(font: PolyFont, text: String) = text.length.toFloat()
            override fun metrics(font: PolyFont) = PolyFont.Metrics(-8f, 2f, 0f, 1f, 1f)
        }
    }

    @AfterEach
    fun restoreEngine() {
        PolyFont.engine = previous
    }

    private fun wrap(text: String, width: Float = 100f) = wrapText(text, width, PolyFont("test", 12f))

    @Test
    fun breaksAtNewlines() {
        val expected = listOf("Disabled on this server:", "", "- Non-vanilla sneak features")
        assertEquals(expected, wrap("Disabled on this server:\n\n- Non-vanilla sneak features"))
        assertEquals(expected, wrap("Disabled on this server:\r\n\r\n- Non-vanilla sneak features"))
    }

    @Test
    fun wrapsEachLineSeparately() {
        assertEquals(listOf("aaa bbb", "ccc", "dd"), wrap("aaa bbb ccc\ndd", 8f))
        assertEquals(listOf("one line"), wrap("one line"))
        assertEquals(emptyList<String>(), wrap(""))
    }
}
