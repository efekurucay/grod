package dev.grod.quick

import org.junit.Assert.*
import org.junit.Test

class ModelTest {
    @Test fun prefixBeatsFrequentSubstring() {
        val apps = listOf(Entry("a", "My Spotify", 30), Entry("b", "Spotify"), Entry("c", "Sports", 3))
        assertEquals(listOf("c", "b", "a"), results(apps, "SP").map { it.id })
        assertEquals("a", results(apps, "").first().id)
    }

    @Test fun rapidQueriesAndClear() {
        val apps = List(500) { Entry("$it", "İşık $it", it) }
        assertEquals(500, results(apps, "is").size)
        assertEquals("42", results(apps, "ışık 42").last().id)
        assertTrue(results(apps, "xyz").isEmpty())
        assertEquals(8, results(apps, "").size)
    }

    @Test fun pinnedAndBounded() {
        var list = listOf(Clip("keep", true))
        repeat(60) { list = remember(list, "$it", false) }
        assertEquals(50, list.size)
        assertEquals(Clip("keep", true), list.first())
        assertFalse(Clip("10") in list)
        assertEquals(list, remember(list, "keep", false))
        assertEquals(list, remember(list, "59", false))
    }

    @Test fun skipsPrivateOrInvalid() {
        assertTrue(remember(emptyList(), "secret", true).isEmpty())
        assertTrue(remember(emptyList(), " ", false).isEmpty())
        assertTrue(remember(emptyList(), "a".repeat(4097), false).isEmpty())
    }

    @Test fun dragRequiresDistanceAndTarget() {
        assertEquals(Gesture.SEARCH, gesture(0f, 0f, true))
        assertEquals(Gesture.SEARCH, gesture(46f, 0f, false))
        assertEquals(Gesture.LAUNCH, gesture(46f, 80f, true))
        assertEquals(Gesture.HISTORY, gesture(12f, 50f, true))
    }
}
