package com.th4rv4.zukinav.trips

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RouteTest {
    private fun p(lat: Double, lng: Double, at: Long = 0, speed: Int = 40, e: Int? = null) = RoutePoint(lat, lng, at, speed, e)

    @Test fun encodeRoundTrip() {
        val a = p(28.613939, 77.209021, 1_700_000_000_000, 62, 91)
        assertEquals(a, Route.decode(Route.encode(a)))
        val b = p(28.6, 77.2, 5, 0, null)
        assertEquals(b, Route.decode(Route.encode(b)))
        assertNull(Route.decode("junk"))
    }

    @Test fun metresIsAboutRight() {
        // 0.001° of latitude is about 111 m.
        val m = Route.metres(p(28.0, 77.0), p(28.001, 77.0))
        assertTrue(m in 110.0..112.5)
    }

    @Test fun thinKeepsEnds() {
        val pts = (0 until 100).map { p(28.0 + it * 0.001, 77.0, it.toLong()) }
        val t = Route.thin(pts, 10)
        assertEquals(10, t.size)
        assertEquals(pts.first(), t.first())
        assertEquals(pts.last(), t.last())
    }

    @Test fun mapsLinkHasAtMostEightStops() {
        val pts = (0 until 50).map { p(28.0 + it * 0.001, 77.0, it.toLong()) }
        val url = Route.googleMapsUrl(pts)!!
        assertTrue(url.startsWith("https://www.google.com/maps/dir/?api=1"))
        assertEquals(8, url.substringAfter("&waypoints=").split("%7C").size)
        assertNull(Route.googleMapsUrl(pts.take(1)))
    }

    @Test fun dropsJitterAndJumps() {
        val a = p(28.0, 77.0, 0)
        assertFalse(Route.worthKeeping(a, p(28.00002, 77.0, 2_000)))
        assertTrue(Route.worthKeeping(a, p(28.0003, 77.0, 2_000)))
        // 1 km in 2 s is a GPS jump.
        assertFalse(Route.worthKeeping(a, p(28.009, 77.0, 2_000)))
    }

    @Test fun trimDropsParkedTail() {
        val pts = listOf(p(1.0, 1.0, 1_000), p(1.0, 1.1, 50_000), p(1.0, 1.2, 200_000))
        assertEquals(2, Route.trim(pts, 1_000, 55_000).size)
    }

    @Test fun paceFollowsTheRideButSkipsWaits() {
        // 1 s, 1 s, a three-minute red light, 2 s.
        val at = listOf(0L, 1_000L, 2_000L, 182_000L, 184_000L)
        val t = Route.pace(at.mapIndexed { i, ms -> p(28.0 + i * 0.001, 77.0, ms) })
        assertEquals(0f, t.first(), 0f)
        assertEquals(1f, t.last(), 0f)
        assertEquals(0.125f, t[1], 0.001f)
        assertEquals(0.75f, t[3], 0.001f)
        assertEquals(0, Route.pace(emptyList()).size)
    }

    @Test fun hottestSkipsPointsWithoutAReading() {
        val pts = listOf(60, null, 88, 80).mapIndexed { i, c -> RoutePoint(28.0, 77.0, i.toLong(), 30, c) }
        assertEquals(2, Route.hottest(pts))
        assertEquals(-1, Route.hottest(pts.map { it.copy(engineC = null) }))
    }

    @Test fun zeroAllTheWayIsNoTemperature() {
        val pts = listOf(0, 0, null, 0).mapIndexed { i, c -> RoutePoint(28.0, 77.0, i.toLong(), 30, c) }
        assertEquals(true, Route.realTemps(pts).all { it.engineC == null })
        // A cold start in winter keeps its 0.
        val cold = listOf(0, 20, 60).mapIndexed { i, c -> RoutePoint(28.0, 77.0, i.toLong(), 30, c) }
        assertEquals(cold, Route.realTemps(cold))
    }
}
