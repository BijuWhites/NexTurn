package com.nexturn.fuel

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FuelBookTest {

    private val sf250 = FuelBook.specFor("Gixxer 250 / SF 250 / FFV")!!

    /** Feeds readings every 5 s; each pair is (odo, bars). */
    private fun ride(start: FuelState, vararg readings: Pair<Int, Int>): Pair<FuelState, List<Refill>> {
        var s = start
        val refills = ArrayList<Refill>()
        var t = 1_000L
        for ((odo, bars) in readings) {
            val (next, r) = FuelBook.onReading(s, odo, bars, t)
            s = next
            if (r != null) refills += r
            t += 5_000
        }
        return s to refills
    }

    /** Holds [bars] at [odo] for three readings, as a steady gauge does. */
    private fun hold(odo: Int, bars: Int) = arrayOf(odo to bars, odo to bars, odo to bars)

    @Test fun specs() {
        assertEquals(12.0, sf250.tankLitres, 0.0)
        assertEquals(2.4, FuelBook.specFor("V-Strom SX")!!.reserveLitres, 0.0)
        assertEquals(5.5, FuelBook.specFor("Burgman Street")!!.tankLitres, 0.0)
        assertNull(FuelBook.specFor("e-ACCESS"))
    }

    @Test fun learnsKmPerBarFromLiveChanges() {
        // The gauge drops while riding: the ODO has just moved on at the old level.
        val (s, _) = ride(FuelState(), 1000 to 6, *hold(1000, 6), 1090 to 6, *hold(1090, 5), 1150 to 5, *hold(1150, 4))
        // Bar 6 started before the app was watching, so it is not learned.
        assertEquals(0, s.bars[6].samples)
        // Bar 5 was seen from start to end: 60 km.
        assertEquals(60.0, s.bars[5].average!!, 0.0)
        assertEquals(4, s.gaugeBars)
    }

    @Test fun flickerIsIgnored() {
        val (s, refills) = ride(FuelState(), 1000 to 4, 1000 to 4, 1001 to 3, 1001 to 4, 1001 to 4, 1002 to 5, 1002 to 4)
        assertEquals(4, s.gaugeBars)
        assertTrue(refills.isEmpty())
    }

    @Test fun refillDetectedAndTopBarLearnedAfterIt() {
        val (s, refills) = ride(FuelState(), 1000 to 1, *hold(1000, 1), *hold(1000, 6), 1088 to 6, *hold(1088, 5))
        assertEquals(1, refills.size)
        assertEquals(1, refills[0].barsBefore)
        assertEquals(6, refills[0].barsAfter)
        assertEquals(1000, refills[0].odoKm)
        assertEquals(88.0, s.bars[6].average!!, 0.0)
    }

    @Test fun changeMissedWhileDisconnectedIsNotLearned() {
        // Bar 5 starts live, then the app misses 40 km and finds bar 4.
        val (s, _) = ride(FuelState(), 1000 to 6, *hold(1000, 6), 1090 to 6, *hold(1090, 5), 1150 to 4)
        assertEquals(0, s.bars[5].samples)
        assertFalse(s.segClean)
    }

    @Test fun refillAfterGapStillCounts() {
        val (_, refills) = ride(FuelState(), 1000 to 2, 1130 to 6)
        assertEquals(1, refills.size)
    }

    @Test fun mileageFullToFull() {
        val refills = listOf(
            Refill(1, 1000, 1, 6, litres = 10.0, amount = 1000.0, full = true),
            Refill(2, 1200, 3, 5, litres = 4.0, amount = 420.0, full = false),
            Refill(3, 1400, 2, 6, litres = 7.0, amount = 735.0, full = true),
        )
        val m = FuelBook.mileage(refills)
        // 400 km on 4 + 7 litres.
        assertEquals(400.0 / 11.0, m.average!!, 0.001)
        assertEquals(1, m.perTank.size)
        assertEquals((420.0 + 735.0) / 400.0, m.costPerKm!!, 0.001)
    }

    @Test fun skippedRefillBreaksTheStretch() {
        val refills = listOf(
            Refill(1, 1000, 1, 6, litres = 10.0, full = true),
            Refill(2, 1200, 3, 5),
            Refill(3, 1400, 2, 6, litres = 7.0, full = true),
            Refill(4, 1750, 1, 6, litres = 10.0, full = true),
        )
        val m = FuelBook.mileage(refills)
        assertEquals(listOf(35.0), m.perTank)
        assertNull(m.costPerKm)
    }

    @Test fun litresFromAmountUsesLastPrice() {
        val refills = listOf(Refill(1, 1000, 1, 6, litres = 10.0, amount = 1050.0, full = true))
        assertEquals(5.0, FuelBook.litresFromAmount(refills, 525.0, 2)!!, 0.001)
        assertNull(FuelBook.litresFromAmount(emptyList(), 525.0, 2))
    }

    @Test fun rangeFromTankSizeUntilLearned() {
        val s = FuelState(gaugeBars = 6, lastOdoKm = 1000, segBar = 6, segStartKm = 1000, segClean = true)
        val r = FuelBook.range(s, 1000, sf250, FuelBook.mileage(emptyList()))!!
        // 12 L at 35 km/l: six bars of 10/6 L and the 2 L reserve.
        assertTrue(kotlin.math.abs(r.km - 420) <= 1)
        assertTrue(r.estimate)
    }

    @Test fun rangeUsesLearnedBars() {
        val learned = List(FuelBook.MAX_BARS + 1) { BarStat(60.0, 1) }
        val s = FuelState(bars = learned, gaugeBars = 3, lastOdoKm = 1000, segBar = 3, segStartKm = 980, segClean = true)
        val m = FuelBook.mileage(listOf(Refill(1, 0, 1, 6, litres = 10.0, full = true), Refill(2, 350, 1, 6, litres = 10.0, full = true)))
        val r = FuelBook.range(s, 1000, sf250, m)!!
        // 40 km left on bar 3, 60 each on bars 2 and 1, reserve 2 L x 35 km/l at E.
        assertEquals(40 + 60 + 60 + 70, r.km)
        assertFalse(r.estimate)
        assertNotNull(m.average)
    }

    @Test fun blinkingEIsTheReserveAndBarOneIsLearned() {
        // Bar 1 lasted 50 km, then E started blinking (the dash sends 0 bars).
        val (s, _) = ride(FuelState(), 1000 to 2, *hold(1000, 2), 1050 to 2, *hold(1050, 1), 1100 to 1, *hold(1100, 0))
        assertEquals(50.0, s.bars[1].average!!, 0.0)
        assertEquals(0, s.gaugeBars)
        // Just reached E: the whole reserve is left, 2 L x 35 km/l.
        val m = FuelBook.mileage(emptyList())
        assertEquals(70, FuelBook.range(s, 1100, sf250, m)!!.km)
        // 20 km into it: 50 km left, and always an estimate.
        val r = FuelBook.range(s, 1120, sf250, m)!!
        assertEquals(50, r.km)
        assertTrue(r.estimate)
        // Never shows nothing while the bike is still running on the reserve.
        assertTrue(FuelBook.range(s, 1500, sf250, m)!!.km > 0)
    }

    @Test fun refillFromBlinkingEIsDetected() {
        val (s, refills) = ride(FuelState(), 1000 to 0, *hold(1000, 0), *hold(1005, 6))
        assertEquals(1, refills.size)
        assertEquals(0, refills[0].barsBefore)
        assertEquals(6, refills[0].barsAfter)
        assertEquals(6, s.gaugeBars)
    }

    @Test fun stripFollowsTheGauge() {
        // Full tank: every piece lit, the E bar (piece 1) steady and not in reserve.
        assertTrue((1..FuelBook.MAX_BARS).all { FuelBook.segmentLit(6, it) })
        assertFalse(FuelBook.reserveLit(6))
        // Three bars: the first three lit, the rest empty.
        assertEquals(listOf(true, true, true, false, false, false), (1..6).map { FuelBook.segmentLit(3, it) })
        // 0 bars: the E bar blinks (reserve), no piece lit steadily.
        assertTrue((1..6).none { FuelBook.segmentLit(0, it) })
        assertTrue(FuelBook.reserveLit(0))
        // Nothing read yet: nothing lit.
        assertTrue((1..6).none { FuelBook.segmentLit(null, it) })
        assertFalse(FuelBook.reserveLit(null))
    }

    private fun seen(at: Long, odo: Int, litres: Double? = null, amount: Double? = null, full: Boolean = false) =
        Refill(at = at, odoKm = odo, barsBefore = 1, barsAfter = 6, litres = litres, amount = amount, full = full)

    private fun typed(at: Long, odo: Int, litres: Double? = null, amount: Double? = null, full: Boolean = true) =
        Refill(at = at, odoKm = odo, barsBefore = -1, barsAfter = -1, litres = litres, amount = amount, full = full, answered = true)

    private fun kmplWith(vararg middle: Refill) =
        FuelBook.mileage(FuelBook.joinSame(listOf(typed(1, 1000, 10.0), *middle, typed(99, 1600, 10.0)))).perTank

    @Test fun refillNoticedAndTypedCountsOnce() {
        // Same litres on both, and only one marked full.
        assertEquals(listOf(30.0, 30.0), kmplWith(seen(2, 1300, 10.0), typed(3, 1300, 10.0)))
        // The prompt was skipped and the refill typed in later.
        assertEquals(listOf(30.0, 30.0), kmplWith(seen(2, 1300), typed(3, 1300, 10.0)))
        // Typed in at the pump, noticed a km down the road.
        assertEquals(listOf(30.0, 30.0), kmplWith(typed(2, 1300, 10.0), seen(3, 1301)).map { Math.round(it).toDouble() })
    }

    @Test fun joinedRefillKeepsWhatWasTyped() {
        val one = FuelBook.joinSame(listOf(typed(3, 1301, 10.0, 1000.0), seen(2, 1300))).single()
        assertEquals(2L, one.id)
        assertEquals(1300, one.odoKm)
        assertEquals(10.0, one.litres!!, 0.0)
        assertEquals(1000.0, one.amount!!, 0.0)
        assertTrue(one.full && one.answered && !one.manual)
    }

    @Test fun realTopUpsStaySeparate() {
        // Different litres or amounts at the same pump, two typed ones, or another pump down the road.
        assertEquals(2, FuelBook.joinSame(listOf(seen(2, 1300, 7.0), typed(3, 1300, 3.0))).size)
        assertEquals(2, FuelBook.joinSame(listOf(seen(2, 1300, amount = 700.0), typed(3, 1300, amount = 300.0))).size)
        assertEquals(2, FuelBook.joinSame(listOf(typed(2, 1300, 5.0), typed(3, 1300, 5.0))).size)
        assertEquals(2, FuelBook.joinSame(listOf(seen(2, 1300), typed(3, 1310, 5.0))).size)
    }

    // ---- Mileage Challenge: full-tank-to-full-tank km/l per month ----

    private val kochi = java.time.ZoneId.of("Asia/Kolkata")

    /** A timestamp at noon on [day] of [month] 2026, in [zone]. */
    private fun at(month: Int, day: Int, zone: java.time.ZoneId = kochi): Long =
        java.time.LocalDate.of(2026, month, day).atTime(12, 0).atZone(zone).toInstant().toEpochMilli()

    /** A full refill typed by hand: the shape monthlyMileage cares about. */
    private fun fillUp(t: Long, odo: Int, litres: Double?, estimated: Boolean = false) =
        Refill(at = t, odoKm = odo, barsBefore = -1, barsAfter = -1, litres = litres, litresEstimated = estimated, full = true, answered = true)

    @Test fun monthlyMileageSumsStretchesClosingInEachMonth() {
        // Nov: 1000 -> 1500 on 10.0 L = 50.0. Dec: 1500 -> 2000 on 10.0 L = 50.0, then 2000 -> 2250 on 5.0 L = 50.0.
        // Dec's km/l is total km / total litres = 750 / 15.0 = 50.0, with two stretches.
        val fills = listOf(
            fillUp(at(10, 28), 1000, 10.0),
            fillUp(at(11, 20), 1500, 10.0),
            fillUp(at(12, 5), 2000, 10.0),
            fillUp(at(12, 22), 2250, 5.0),
        )
        val months = FuelBook.monthlyMileage(fills, kochi)
        assertEquals(2, months.size)
        assertEquals(java.time.YearMonth.of(2026, 11), months[0].month)
        assertEquals(50.0, months[0].kmpl, 1e-9)
        assertEquals(10.0, months[0].litres, 1e-9)
        assertEquals(1, months[0].stretches)
        assertEquals(java.time.YearMonth.of(2026, 12), months[1].month)
        assertEquals(50.0, months[1].kmpl, 1e-9)
        assertEquals(15.0, months[1].litres, 1e-9)
        assertEquals(2, months[1].stretches)
    }

    @Test fun monthlyMileageCountsATopUpInsideTheStretch() {
        // A part-fill between two full tanks: its km and litres belong to the stretch, and it starts no new one.
        val fills = listOf(
            fillUp(at(11, 1), 1000, 9.0),
            fillUp(at(11, 10), 1300, 4.0).copy(full = false),
            fillUp(at(11, 20), 1600, 5.0),
            fillUp(at(12, 5), 2100, 10.0),
        )
        val months = FuelBook.monthlyMileage(fills, kochi)
        assertEquals(java.time.YearMonth.of(2026, 11), months[0].month)
        assertEquals(600.0 / 9.0, months[0].kmpl, 1e-9)
        assertEquals(9.0, months[0].litres, 1e-9)
        assertEquals(1, months[0].stretches)
        assertEquals(java.time.YearMonth.of(2026, 12), months[1].month)
        assertEquals(500.0 / 10.0, months[1].kmpl, 1e-9)
    }

    @Test fun monthlyMileageRejectsAStretchWithoutExactLitres() {
        // Estimated litres, missing litres, and a missing litres on a middle top-up each spoil the stretch.
        val estimated = listOf(fillUp(at(11, 1), 1000, 10.0), fillUp(at(11, 20), 1500, 11.0, estimated = true))
        val missing = listOf(fillUp(at(11, 1), 1000, 10.0), fillUp(at(11, 20), 1500, null))
        val gap = listOf(fillUp(at(11, 1), 1000, 10.0), fillUp(at(11, 10), 1200, null).copy(full = false), fillUp(at(11, 20), 1500, 5.0))
        assertTrue(FuelBook.monthlyMileage(estimated, kochi).isEmpty())
        assertTrue(FuelBook.monthlyMileage(missing, kochi).isEmpty())
        assertTrue(FuelBook.monthlyMileage(gap, kochi).isEmpty())
        // A part-fill with what's missing still works: only amount was typed, litres unknown.
        val amountOnly = listOf(fillUp(at(11, 1), 1000, 10.0), fillUp(at(11, 10), 1250, null).copy(full = false, amount = 500.0), fillUp(at(11, 20), 1500, 5.0))
        assertTrue(FuelBook.monthlyMileage(amountOnly, kochi).isEmpty())
    }

    @Test fun monthlyMileageAttributesAStretchToTheClosingMonth() {
        // Opened in November, closed in December: it counts towards December.
        val fills = listOf(fillUp(at(11, 28), 1000, 10.0), fillUp(at(12, 2), 1550, 10.0))
        val months = FuelBook.monthlyMileage(fills, kochi)
        assertEquals(listOf(java.time.YearMonth.of(2026, 12)), months.map { it.month })
        assertEquals(55.0, months[0].kmpl, 1e-9)
    }

    @Test fun monthlyMileageUsesTheGivenZoneForTheMonthBoundary() {
        // 23:30 UTC on 31 December is already 05:00 on 1 January in Kochi.
        val utc = java.time.ZoneOffset.UTC
        val newYearKochi = java.time.LocalDate.of(2026, 12, 31).atTime(23, 30).atZone(utc).toInstant().toEpochMilli()
        val fills = listOf(fillUp(at(12, 20), 1000, 10.0), fillUp(newYearKochi, 1500, 10.0))
        assertEquals(java.time.YearMonth.of(2027, 1), FuelBook.monthlyMileage(fills, kochi).single().month)
        assertEquals(java.time.YearMonth.of(2026, 12), FuelBook.monthlyMileage(fills, utc).single().month)
    }

    @Test fun monthlyMileageLeavesOutMonthsWithoutAValidStretch() {
        // October's refill opens a stretch that a top-up with unknown litres spoils;
        // the estimated close on 20 December can't be used either, so no month has a figure.
        val fills = listOf(
            fillUp(at(10, 2), 500, 10.0),
            fillUp(at(12, 1), 1000, null).copy(full = false),
            fillUp(at(12, 20), 1400, 9.0, estimated = true),
        )
        assertTrue(FuelBook.monthlyMileage(fills, kochi).isEmpty())
        // A good full-tank close after it gives December a figure: 1400 -> 1650 on 5.0 L = 50.0.
        val months = FuelBook.monthlyMileage(fills + fillUp(at(12, 25), 1650, 5.0), kochi)
        assertEquals(listOf(java.time.YearMonth.of(2026, 12)), months.map { it.month })
        assertEquals(50.0, months[0].kmpl, 1e-9)
        assertEquals(1, months[0].stretches)
    }

    @Test fun monthlyMileageIsTheSameAsMileagePerTankWhenAllInOneMonth() {
        val fills = listOf(
            fillUp(at(11, 1), 1000, 8.0),
            fillUp(at(11, 6), 1400, 8.0),
            fillUp(at(11, 11), 1500, 2.0).copy(full = false),
            fillUp(at(11, 15), 1800, 6.0),
        )
        val m = FuelBook.mileage(fills)
        val month = FuelBook.monthlyMileage(fills, kochi).single()
        assertEquals(m.average!!, month.kmpl, 1e-9)
        assertEquals(m.perTank.size, month.stretches)
    }

    @Test fun monthlyMileageIgnoresOrderOfRefills() {
        val fills = listOf(fillUp(at(12, 20), 1500, 10.0), fillUp(at(11, 1), 1000, 10.0))
        val months = FuelBook.monthlyMileage(fills.reversed(), kochi)
        assertEquals(50.0, months.single().kmpl, 1e-9)
        assertEquals(java.time.YearMonth.of(2026, 12), months.single().month)
    }
}
