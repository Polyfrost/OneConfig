package org.polyfrost.oneconfig.internal.ui.components.settings

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.polyfrost.oneconfig.internal.ui.components.settings.formatSpinnerValue
import org.polyfrost.oneconfig.internal.ui.components.settings.isIntegralType
import org.polyfrost.oneconfig.internal.ui.components.settings.spinnerStep

class SpinnerFormatTest {
    @Test
    fun keepsPrecisionOfFineSteps() {
        assertEquals("0.001", formatSpinnerValue(0.001f, 0.001f))
        assertEquals("0.50", formatSpinnerValue(0.5f, 0.1f))
        assertEquals("3", formatSpinnerValue(3f, 0.001f))
        assertEquals("1.23", formatSpinnerValue(1.234f, 0f))
    }

    @Test
    fun integerPropertiesUseWholeSteps() {
        assertEquals(1f, spinnerStep(0.5f, 0f, 10f, isIntegralType(Int::class.java)))
        assertEquals(2f, spinnerStep(2.4f, 0f, 10f, isIntegralType(Int::class.javaObjectType)))
        assertEquals(0.5f, spinnerStep(0.5f, 0f, 10f, isIntegralType(Float::class.java)))
    }
}
