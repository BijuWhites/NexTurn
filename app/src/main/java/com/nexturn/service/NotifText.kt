package com.nexturn.service

import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * What the ongoing notification says, worked out from the app's state. Kept
 * free of Android so it can be tested.
 */
object NotifText {

    enum class Link { CONNECTED, WAITING, BIKE_OFF, BLUETOOTH_OFF, DASH_LOST }

    /** The open ride's numbers, while riding: the notification shows them live. */
    data class Ride(
        /** The dash's current speed, live from the last reading; null if the bike has said nothing yet. */
        val liveSpeedKmh: Int? = null,
        val topKmh: Int,
        val distanceKm: Double,
        val movingSeconds: Long,
    )

    data class Input(
        val link: Link,
        /** Engine °C, only while connected. */
        val engineC: Int? = null,
        val hotC: Int = 100,
        /** Km to the destination and the arrival time, while a Maps route is open. */
        val routeKmLeft: Double? = null,
        val eta: LocalTime? = null,
        /** Fuel range in km, if known; shown only while connected. */
        val rangeKm: Int? = null,
        /** The ride in progress; null when nothing is open. Its figures take the lead while riding. */
        val ride: Ride? = null,
    )

    data class Shown(val title: String, val text: String, val hot: Boolean)

    fun compose(i: Input): Shown {
        val hot = i.link == Link.CONNECTED && i.engineC != null && i.engineC >= i.hotC
        val riding = i.ride != null && i.link == Link.CONNECTED
        val title = when {
            i.link == Link.BLUETOOTH_OFF -> "Bluetooth Is Off"
            hot -> "Engine Hot · ${i.engineC}°C"
            riding -> "Riding"
            i.link == Link.CONNECTED -> "Connected"
            i.link == Link.BIKE_OFF -> "Bike Off"
            i.link == Link.DASH_LOST -> "Dash Not Answering"
            else -> "Waiting For Bike"
        }
        val parts = ArrayList<String>()
        // While riding, the ride is the lead line: the dash's current speed,
        // how far it has gone and how long it has been moving. The route and
        // engine sit under it.
        i.ride?.let {
            // While the dash is speaking, its live speed; otherwise (a fresh ride
            // or the summary of a just-saved one) the top speed, said as such.
            parts += it.liveSpeedKmh?.let { s -> "${s} km/h" } ?: "Top ${it.topKmh} km/h"
            parts += distance(it.distanceKm)
            parts += clock(it.movingSeconds)
        }
        if (i.routeKmLeft != null) {
            parts += "${distance(i.routeKmLeft)} to go"
            i.eta?.let { parts += "ETA " + it.format(TIME) }
        } else if (i.rangeKm != null && i.link == Link.CONNECTED) {
            parts += "≈ ${i.rangeKm} km range"
        }
        if (i.link == Link.CONNECTED && i.engineC != null && !hot) parts += "Engine ${i.engineC}°C"
        return Shown(title, parts.joinToString(" · "), hot)
    }

    /** "2h 04m", "24m", "38s" — how long the open ride has gone on. */
    fun clock(seconds: Long): String {
        val s = seconds.coerceAtLeast(0)
        val h = s / 3600
        val m = (s % 3600) / 60
        return when {
            h > 0 -> "${h}h ${("%02d".format(m))}m"
            m > 0 -> "${m}m"
            else -> "${s}s"
        }
    }

    /** 0.1 km steps up to 10 km, whole km above, so the notification changes rarely. */
    fun distance(km: Double): String =
        if (km < 10.0) String.format(Locale.US, "%.1f km", Math.floor(km * 10) / 10) else "${km.toInt()} km"

    private val TIME = DateTimeFormatter.ofPattern("h:mm a", Locale.US)
}
