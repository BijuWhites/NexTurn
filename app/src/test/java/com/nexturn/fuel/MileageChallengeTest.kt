package com.nexturn.fuel

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

class MileageChallengeTest {

    private fun m(month: Int, kmpl: Double, stretches: Int = 1) = MonthMileage(YearMonth.of(2026, month), kmpl, 10.0, stretches)

    @Test fun firstMonthIsNotABestYet() {
        val c = MileageChallenge.of(listOf(m(11, 50.2)), YearMonth.of(2026, 11), "Access 125")!!
        assertFalse(c.best)
        assertNull(c.prevKmpl)
        assertNull(c.deltaText)
        assertEquals("Access 125 · 50.2 km/l", c.headline)
    }

    @Test fun bestWhenHigherThanEveryEarlierMonth() {
        val months = listOf(m(9, 48.0), m(10, 51.2), m(11, 50.2), m(12, 52.4, 2))
        val c = MileageChallenge.of(months, YearMonth.of(2026, 12), "Access 125")!!
        assertTrue(c.best)
        assertEquals(52.4, c.kmpl, 0.0)
        assertEquals(2, c.stretches)
        assertEquals("52.4", c.figure)
        assertEquals("December", c.monthName)
        assertEquals("Access 125 · 52.4 km/l · best yet", c.headline)
        // Rounded to a tenth: 52.4 vs 50.2 is +2.2, not a float noise number.
        assertEquals("+2.2 km/l vs November", c.deltaText)
    }

    @Test fun aLowerMonthIsNotBestButStillHasItsDelta() {
        val months = listOf(m(10, 52.0), m(11, 51.6))
        val c = MileageChallenge.of(months, YearMonth.of(2026, 11), "Access 125")!!
        assertFalse(c.best)
        assertEquals("−0.4 km/l vs October", c.deltaText)
        assertEquals("Access 125 · 51.6 km/l", c.headline)
    }

    @Test fun tieWithAnEarlierMonthIsNotABest() {
        val months = listOf(m(10, 52.4), m(11, 52.4))
        val c = MileageChallenge.of(months, YearMonth.of(2026, 11), "Access 125")!!
        assertFalse(c.best)
        assertEquals("Same as October", c.deltaText)
    }

    @Test fun noComparisonWhenTheMonthBeforeIsMissing() {
        val months = listOf(m(9, 50.0), m(11, 53.0))
        val c = MileageChallenge.of(months, YearMonth.of(2026, 11), "Access 125")!!
        assertTrue(c.best)
        assertNull(c.prevKmpl)
        assertNull(c.deltaText)
    }

    @Test fun onlyEarlierMonthsCountForTheBest() {
        // A later month with a higher figure doesn't stop November being its own best so far.
        val months = listOf(m(10, 50.0), m(11, 53.0), m(12, 55.0))
        assertTrue(MileageChallenge.of(months, YearMonth.of(2026, 11), "My bike")!!.best)
    }

    @Test fun monthWithoutAStretchIsNull() {
        assertNull(MileageChallenge.of(listOf(m(11, 50.0)), YearMonth.of(2026, 12), "Access 125"))
    }

    @Test fun latestPicksTheNewestMonthWithAFigure() {
        val months = listOf(m(9, 50.0), m(11, 53.0), m(10, 51.0))
        val c = MileageChallenge.latest(months, "Access 125")!!
        assertEquals(YearMonth.of(2026, 11), c.month)
        assertNull(MileageChallenge.latest(emptyList(), "Access 125"))
    }

    @Test fun offerIsLastMonthDuringTheFirstSevenDaysOnly() {
        assertEquals(YearMonth.of(2026, 11), MileageChallenge.offered(LocalDate.of(2026, 12, 1)))
        assertEquals(YearMonth.of(2026, 11), MileageChallenge.offered(LocalDate.of(2026, 12, 7)))
        assertNull(MileageChallenge.offered(LocalDate.of(2026, 12, 8)))
        assertEquals(YearMonth.of(2025, 12), MileageChallenge.offered(LocalDate.of(2026, 1, 3)))
    }

    @Test fun deltaIsWorkedOutInTenthsSoItAgreesWithTheFiguresShown() {
        // 50.06 displays as 50.1, so the change reads +0.1 rather than a float-noise "+0.059999...".
        val c = MileageChallenge.of(listOf(m(10, 50.0), m(11, 50.06)), YearMonth.of(2026, 11), "x")!!
        assertEquals("50.1", c.figure)
        assertEquals("+0.1 km/l vs October", c.deltaText)
    }
}
