package app.quire.core.habit

import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Days read as folded sheets: a week to a quire, and never one taken back. */
class QuiresTest {

    @Test
    fun `nobody who has not read has folded anything`() {
        assertEquals(Quires(0, 0), Quires.of(0))
        assertEquals(Quires(0, 0), Quires.of(-3))
        assertFalse(Quires.of(0).justBound)
    }

    @Test
    fun `the seventh day shows a whole quire, and the eighth starts another`() {
        assertEquals(Quires(0, 6), Quires.of(6))
        assertEquals(Quires(1, 7), Quires.of(7))
        assertTrue(Quires.of(7).justBound)
        assertEquals(Quires(1, 1), Quires.of(8))
        assertEquals(Quires(2, 7), Quires.of(14))
    }

    @Test
    fun `one more day is always one more sheet`() {
        // The whole promise. A count that could fall would be a second streak.
        fun folded(days: Int) = Quires.of(days).let {
            if (it.justBound) it.bound * Quires.SHEETS else it.bound * Quires.SHEETS + it.sheets
        }
        (0..400).forEach { assertEquals(it, folded(it), "after $it days") }
    }
}
