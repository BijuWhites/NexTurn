package com.th4rv4.zukinav.ui

import com.th4rv4.zukinav.ui.LabelColumns.Spot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LabelColumnsTest {

    private fun place(spots: List<Spot>) = LabelColumns.place(spots, 350f, 4f, 236f, 192f, 26f, 14f)

    @Test fun loneLabelsStayLevelWithTheirSpot() {
        assertEquals(listOf(50f, 150f), LabelColumns.spread(listOf(50f, 150f), 10f, 230f, 26f))
    }

    @Test fun crowdedLabelsSpreadAroundTheirMiddle() {
        assertEquals(listOf(74f, 100f, 126f), LabelColumns.spread(listOf(99f, 100f, 101f), 10f, 230f, 26f))
        // Against the top edge they go down instead of off the map.
        assertEquals(listOf(10f, 36f), LabelColumns.spread(listOf(5f, 6f), 10f, 230f, 26f))
    }

    @Test fun aBusyRideNeverOverlapsOrLeavesTheMap() {
        val spots = (0 until 30).map { Spot(200f + it % 3, 20f + it * 3f, 105f) }
        val p = place(spots)
        for (left in listOf(true, false)) {
            val ys = p.filterNotNull().filter { it.left == left }.map { it.y }.sorted()
            assertTrue(ys.zipWithNext().all { (a, b) -> b - a >= 25.99f })
            assertTrue(ys.first() >= 16.9f && ys.last() <= (if (left) 223.1f else 179.1f))
        }
        // The first ones asked for always get a label; the ones past the room don't.
        assertNotNull(p[0])
        assertEquals(8 + 7, p.count { it != null })
    }

    @Test fun usesTheSideWithRoom() {
        assertTrue(!place(listOf(Spot(30f, 50f, 100f)))[0]!!.left)
        assertTrue(place(listOf(Spot(320f, 50f, 100f)))[0]!!.left)
    }

    @Test fun bothSidesShareACluster() {
        val p = place(List(6) { Spot(180f, 40f + it * 5f, 105f) })
        assertEquals(3, p.count { it!!.left })
    }

    @Test fun nothingToLabel() = assertTrue(place(emptyList()).isEmpty())
}
