package org.polyfrost.oneconfig.internal.ui.components.settings

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Test
import org.polyfrost.oneconfig.api.config.v1.Properties
import org.polyfrost.oneconfig.api.config.v1.Property
import org.polyfrost.oneconfig.internal.ui.api.HELD_VALUE
import org.polyfrost.oneconfig.internal.ui.api.HeldValue

class PropertyWatchTest {
    private val prop: Property<Int> = Properties.simple("option", null, null, 1, Int::class.javaObjectType)
    private val seen = ArrayList<Int?>()
    private val watch = PropertyWatch(prop) { seen += it }.also { it.start() }

    @Test
    fun aChangeFromElsewhereIsSeenAndNotCancelled() {
        assertFalse(prop.setReferential(2))

        assertEquals(listOf<Int?>(2), seen)
        assertEquals(2, prop.get())
    }

    @Test
    fun theRowsOwnWriteIsNotReportedBack() {
        watch.set(2)
        assertEquals(emptyList<Int?>(), seen)
        assertEquals(2, prop.get())

        prop.set(3)
        assertEquals(listOf<Int?>(3), seen)
    }

    @Test
    fun aValueCorrectedByAnotherCallbackIsShown() {
        watch.stop()
        prop.addCallback { value ->
            if (value > 5) prop.set(5)
            false
        }
        watch.start()
        prop.set(9)

        assertEquals(5, seen.last())
    }

    @Test
    fun aCorrectedWriteOfTheRowIsShown() {
        prop.addCallback { value ->
            if (value > 5) prop.set(5)
            false
        }
        watch.set(9)

        assertEquals(listOf<Int?>(5), seen)
    }

    @Test
    fun aCancelledWriteOfTheRowIsPutBack() {
        prop.addCallback { value -> value > 5 }
        watch.set(9)

        assertEquals(listOf<Int?>(1), seen)
    }

    @Test
    fun aHeldValueStaysShown() {
        prop.addMetadata(HELD_VALUE, HeldValue(7))
        prop.set(2)

        assertEquals(listOf<Int?>(7), seen)
    }

    @Test
    fun aLockRefreshesTheShownValue() {
        var locked = false
        prop.addDisplayCondition({ if (locked) Property.Display.DISABLED else Property.Display.SHOWN })
        prop.addMetadata(HELD_VALUE, HeldValue(7))
        locked = true
        prop.revaluateDisplay()

        assertEquals(listOf<Int?>(7), seen)
    }

    @Test
    fun aStoppedWatchSeesNothing() {
        watch.stop()
        prop.set(2)

        assertEquals(emptyList<Int?>(), seen)
    }

    @Test
    fun aChangeWaitsForAFocusedField() {
        val field = FieldValue("a")
        field.focus(true)
        field.edit("ab")
        field.changedElsewhere("x")
        assertEquals("ab", field.value)

        field.focus(false)
        assertEquals("x", field.value)
    }

    @Test
    fun anEditStoredAfterAChangeWins() {
        val field = FieldValue("a")
        field.focus(true)
        field.changedElsewhere("x")
        field.edit("ab")
        field.focus(false)

        assertEquals("ab", field.value)
    }
}
