package com.nexturn.service

import com.nexturn.service.NotifText.Input
import com.nexturn.service.NotifText.Link
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalTime

class NotifTextTest {

    @Test fun ridingWithARoute() {
        val s = NotifText.compose(Input(Link.CONNECTED, engineC = 82, routeKmLeft = 8.46, eta = LocalTime.of(18, 2), rangeKm = 260))
        assertEquals("Connected", s.title)
        assertEquals("8.4 km to go · ETA 6:02 PM · Engine 82°C", s.text)
    }

    @Test fun ridingWithoutARoute() {
        val s = NotifText.compose(Input(Link.CONNECTED, engineC = 82, rangeKm = 267))
        assertEquals("≈ 267 km range · Engine 82°C", s.text)
    }

    @Test fun engineHot() {
        val s = NotifText.compose(Input(Link.CONNECTED, engineC = 103, hotC = 100, rangeKm = 200))
        assertTrue(s.hot)
        assertEquals("Engine Hot · 103°C", s.title)
        assertEquals("≈ 200 km range", s.text)
    }

    @Test fun bikeOffWithARoute() {
        val s = NotifText.compose(Input(Link.BIKE_OFF, engineC = null, routeKmLeft = 248.7, eta = LocalTime.of(21, 40)))
        assertEquals("Bike Off", s.title)
        assertEquals("248 km to go · ETA 9:40 PM", s.text)
    }

    @Test fun waiting() {
        val s = NotifText.compose(Input(Link.WAITING, rangeKm = 267))
        assertEquals("Waiting For Bike", s.title)
        assertEquals("", s.text)
    }

    @Test fun distanceSteps() {
        assertEquals("9.9 km", NotifText.distance(9.97))
        assertEquals("10 km", NotifText.distance(10.4))
        assertEquals("0.3 km", NotifText.distance(0.35))
    }

    @Test fun dashLostMidRide() {
        val s = NotifText.compose(Input(Link.DASH_LOST, rangeKm = 120))
        assertEquals("Dash Not Answering", s.title)
        assertEquals("", s.text)
    }

    @Test fun ridingShowsLiveSpeedDistanceTime() {
        val s = NotifText.compose(
            Input(
                Link.CONNECTED,
                ride = NotifText.Ride(liveSpeedKmh = 64, topKmh = 98, distanceKm = 4.8, movingSeconds = 1520),
            ),
        )
        assertEquals("Riding", s.title)
        assertEquals("64 km/h · 4.8 km · 25m", s.text)
    }

    @Test fun ridingWithoutDashSpeedFallsBackToTop() {
        val s = NotifText.compose(
            Input(Link.CONNECTED, ride = NotifText.Ride(topKmh = 98, distanceKm = 3.2, movingSeconds = 45)),
        )
        assertEquals("Riding", s.title)
        assertEquals("Top 98 km/h · 3.2 km · 45s", s.text)
    }

    @Test fun savedRideSummary() {
        // The notification after the bike is judged off: the just-saved ride's figures lead.
        val s = NotifText.compose(
            Input(Link.BIKE_OFF, ride = NotifText.Ride(topKmh = 78, distanceKm = 4.2, movingSeconds = 2000)),
        )
        assertEquals("Bike Off", s.title)
        assertEquals("Top 78 km/h · 4.2 km · 33m", s.text)
    }

    @Test fun rideClock() {
        assertEquals("45s", NotifText.clock(45))
        assertEquals("25m", NotifText.clock(1520))
        assertEquals("1h 04m", NotifText.clock(3840))
        assertEquals("3h 05m", NotifText.clock(3 * 3600 + 300))
        assertEquals("3h 00m", NotifText.clock(3 * 3600))
    }
}
