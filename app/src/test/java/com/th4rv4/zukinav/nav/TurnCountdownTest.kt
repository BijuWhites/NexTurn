package com.th4rv4.zukinav.nav

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TurnCountdownTest {

    private val c = TurnCountdown()
    private fun at(ms: Long) = c.metersToTurn(ms)

    @Test fun followsTheProgressBar() {
        c.onMaps(60.0, "Turn right", 750.0, 0)
        assertNull("Maps' own distance wins", at(0))
        c.onMaps(50.0, "Turn right", 740.0, 1_000)
        c.onMaps(50.0, "Turn right", 734.0, 2_000)
        // From a ride: the distance goes, the bar carries on.
        c.onMaps(null, "Turn right", 728.0, 3_000)
        assertEquals(38.0, at(3_000)!!, 0.01)
        c.onMaps(null, "Turn right", 708.0, 7_000)
        assertEquals(18.0, at(7_000)!!, 0.01)
        c.onMaps(null, "Turn right", 685.0, 10_000)
        assertEquals(0.0, at(10_000)!!, 0.01)
        // The next turn is Maps' call.
        c.onMaps(210.0, "Turn left", 680.0, 12_000)
        assertNull(at(12_000))
    }

    @Test fun waitsWhileStopped() {
        c.onMaps(50.0, "Turn right", 740.0, 0)
        c.onMaps(null, "Turn right", 720.0, 2_000)
        assertEquals(30.0, at(2_000)!!, 0.01)
        assertEquals(30.0, at(90_000)!!, 0.01)
    }

    @Test fun usesTheBikesSpeedWithoutABar() {
        c.onSpeed(36, 0)
        c.onMaps(50.0, "Turn right", null, 1_000)
        c.onMaps(null, "Turn right", null, 2_000)
        assertEquals(40.0, at(2_000)!!, 0.01)
        assertEquals(20.0, at(4_000)!!, 0.01)
        // Braked to a stop by the next reading: it holds, and never counts back up.
        c.onSpeed(0, 5_000)
        assertEquals(20.0, at(5_000)!!, 0.01)
        assertEquals(20.0, at(60_000)!!, 0.01)
    }

    @Test fun aSilentDashDoesNotRunItDown() {
        c.onSpeed(18, 0)
        c.onMaps(60.0, "Turn right", null, 0)
        c.onMaps(null, "Turn right", null, 1_000)
        assertEquals(25.0, at(60_000)!!, 0.01)
    }

    @Test fun nothingToCountFrom() {
        c.onMaps(null, "Head northeast", 900.0, 0)
        assertNull(at(0))
        c.onMaps(1_100.0, "Turn left", 900.0, 1_000)
        c.onMaps(null, "Rerouting...", 900.0, 2_000)
        assertNull(at(2_000))
        c.onMaps(null, "Turn left", 900.0, 3_000)
        assertNull("not the old route's distance", at(3_000))
    }

    @Test fun aNewRouteNeverCountsUp() {
        c.onMaps(50.0, "Turn right", 700.0, 0)
        c.onMaps(null, "Turn right", 690.0, 1_000)
        assertEquals(40.0, at(1_000)!!, 0.01)
        c.onMaps(null, "Turn right", 2_000.0, 2_000)
        assertEquals(40.0, at(2_000)!!, 0.01)
    }
}
