package org.polyfrost.oneconfig.internal.ui.components.settings

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.TransformedText
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.util.Collections

// tests the VisualTransformation that TextOption still uses
@Suppress("DEPRECATION")
class SecureTransformationTest {

    @Test
    fun masksEveryCharacterByDefault() {
        val masked = mask("abcd", 0, "")
        assertEquals("••••", masked.text.text)
        assertMapping(masked, intArrayOf(0, 1, 2, 3, 4), intArrayOf(0, 1, 2, 3, 4))
        assertEquals("", mask("", 0, "").text.text)
    }

    @Test
    fun showsTheLastCharactersAndListedOnes() {
        assertEquals("•••••••••••••••mnop", mask("abcd-efgh-ijkl-mnop", 4, "").text.text)
        assertEquals("••••-••••-••••-mnop", mask("abcd-efgh-ijkl-mnop", 4, "-").text.text)
    }

    @Test
    fun masksValuesTooShortToHideAsManyAsItShows() {
        assertEquals("••", mask("ab", 4, "").text.text)
        assertEquals("•••••••", mask("abcdefg", 4, "").text.text)
        assertEquals("••••efgh", mask("abcdefgh", 4, "").text.text)
        assertEquals("----••••", mask("----abcd", 4, "-").text.text)
        assertEquals("••-••-efgh", mask("ab-cd-efgh", 4, "-").text.text)
    }

    @Test
    fun matchesListedCharactersAsWholeCodePoints() {
        val masked = mask(TEARS_OF_JOY + GRINNING, 0, GRINNING + SQUARED_SA)
        assertEquals("•" + GRINNING, masked.text.text)
        assertMapping(masked, intArrayOf(0, 0, 1, 2, 3), intArrayOf(0, 2, 3, 4))
    }

    @Test
    fun countsShowLastInWholeCodePoints() {
        val masked = mask("ab" + GRINNING, 1, "")
        assertEquals("••" + GRINNING, masked.text.text)
        assertMapping(masked, intArrayOf(0, 1, 2, 3, 4), intArrayOf(0, 1, 2, 3, 4))

        val hiddenEmoji = mask(GRINNING + "b", 1, "")
        assertEquals("•b", hiddenEmoji.text.text)
        assertMapping(hiddenEmoji, intArrayOf(0, 0, 1, 2), intArrayOf(0, 2, 3))
    }

    @Test
    fun masksLineBreaksUnlessListed() {
        assertEquals("•••••", mask("ab\ncd", 0, "").text.text)
        assertEquals("••\n••", mask("ab\ncd", 0, "\n").text.text)
    }

    private companion object {
        private const val GRINNING = "😀"
        private const val TEARS_OF_JOY = "😂"
        private const val SQUARED_SA = "🈂"

        private fun mask(text: String, showLast: Int, showChars: String): TransformedText = SecureTransformation(showLast, showChars).filter(AnnotatedString(text, Collections.emptyList<AnnotatedString.Range<out AnnotatedString.Annotation>>()))

        private fun assertMapping(masked: TransformedText, toMasked: IntArray, toRaw: IntArray) {
            val mapping = masked.offsetMapping
            for (i in toMasked.indices) {
                assertEquals(toMasked[i], mapping.originalToTransformed(i), "original offset " + i)
            }
            for (i in toRaw.indices) {
                assertEquals(toRaw[i], mapping.transformedToOriginal(i), "masked offset " + i)
            }
        }
    }
}
