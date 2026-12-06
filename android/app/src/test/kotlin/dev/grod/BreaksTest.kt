package dev.grod

import org.junit.Assert.assertEquals
import org.junit.Test

class BreaksTest {
    private val monday = "2026-12-07"
    private val tuesday = "2026-12-08"

    @Test
    fun breaksLeftCountDownThroughTheDay() {
        var use = BreakUse("", 0)
        assertEquals(PlannedBreaks.PER_DAY, use.left(monday))
        repeat(PlannedBreaks.PER_DAY) { use = use.take(monday) }
        assertEquals(0, use.left(monday))
        assertEquals(0, use.take(monday).left(monday))
    }

    @Test
    fun aNewDayStartsTheCountOver() {
        val used = BreakUse(monday, PlannedBreaks.PER_DAY)
        assertEquals(PlannedBreaks.PER_DAY, used.left(tuesday))
        assertEquals(BreakUse(tuesday, 1), used.take(tuesday))
    }
}
