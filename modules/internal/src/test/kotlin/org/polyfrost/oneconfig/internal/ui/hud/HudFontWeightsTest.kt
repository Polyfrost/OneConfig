package org.polyfrost.oneconfig.internal.ui.hud

import androidx.compose.runtime.Composable
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import org.polyfrost.design.ui.ExperimentalDesignUiApi
import org.polyfrost.design.ui.theme.FontLoader
import org.polyfrost.oneconfig.api.hud.v1.Font
import org.polyfrost.oneconfig.api.hud.v1.Hud
import org.polyfrost.oneconfig.api.hud.v1.Weight
import org.polyfrost.oneconfig.internal.ui.hud.screens.sections.SharedValue
import org.polyfrost.oneconfig.internal.ui.hud.screens.sections.SharedWeightChoice
import org.polyfrost.oneconfig.internal.ui.themes.UiFonts
import java.nio.file.Path
import java.util.concurrent.Executor
import kotlin.math.abs

class HudFontWeightsTest {
    private fun available(vararg faces: Int): List<Weight> =
        drawnWeights { wanted -> faces.minByOrNull { abs(it - wanted) } }.filter { (weight, drawn) -> weight == drawn }.keys.toList()

    @Test
    fun `a font with one face has one weight`() {
        assertEquals(listOf(Weight.Regular), available(400))
        assertEquals(listOf(Weight.Bold), available(700))
    }

    @Test
    fun `a font with regular and bold faces has just those`() {
        assertEquals(listOf(Weight.Regular, Weight.Bold), available(400, 700))
    }

    @Test
    fun `a face between two weights is still reachable`() {
        assertEquals(listOf(Weight.Thin, Weight.Regular), available(300, 400))
    }

    @Test
    fun `a missing weight is drawn as the one it looks like`() {
        val drawn = drawnWeights { if (it >= 600) 700 else 400 }
        assertEquals(Weight.Regular, drawn[Weight.Thin])
        assertEquals(Weight.Regular, drawn[Weight.Medium])
        assertEquals(Weight.Bold, drawn[Weight.Black])
    }

    @Test
    fun `a weight picked for fonts that differ shows as picked`() {
        val minecraft = TestHud()
        val poppins = TestHud().also { it.font = Font.Poppins }
        val both = listOf(minecraft, poppins)
        val weight = SharedWeightChoice()

        weight.apply(both, Weight.Black)
        assertEquals(SharedValue.Single(Weight.Black), weight.resolve(both))
        assertEquals(SharedValue.Single(Weight.Regular), weight.resolve(listOf(minecraft)))
    }

    @Test
    fun `every weight is available while the font loads`() {
        assertEquals(Weight.entries.toList(), drawnWeights { null }.filter { (weight, drawn) -> weight == drawn }.keys.toList())
    }

    @Test
    @OptIn(ExperimentalDesignUiApi::class)
    fun `a removed font counts as the Minecraft font it falls back to`(@TempDir folder: Path) {
        val background = UiFonts.background
        val ui = UiFonts.ui
        val loader = UiFonts.loader
        try {
            UiFonts.background = Executor { it.run() }
            UiFonts.ui = Executor { it.run() }
            UiFonts.useLoader(FontLoader(folder))
            val removed = TestHud().also { it.fontFamily = "Removed" }

            assertEquals(weightUnavailableReason(listOf(TestHud()), Weight.Bold), weightUnavailableReason(listOf(removed), Weight.Bold))
            assertEquals(Weight.Regular, drawnWeights(removed)[Weight.Black])
        } finally {
            UiFonts.background = background
            UiFonts.ui = ui
            UiFonts.useLoader(loader)
            HudCustomFonts.reset()
        }
    }

    private class TestHud : Hud("weights.yml", "Weights", Category.INFO) {
        override fun update(): Boolean = false

        @Composable
        override fun Content() = Unit
    }
}
