package com.th4rv4.zukinav.nav

/**
 * Carries the distance to a turn on after Google Maps stops giving it.
 *
 * In the last 50 to 60 m Maps' notification says only "Turn right", so the
 * last distance it gave is counted down by how far the bike has come since:
 * from the route's progress bar, which Maps keeps moving to the end, or from
 * the bike's speed where the notification has no bar (before Android 16).
 *
 * It never moves on to the next turn; only Maps does that.
 */
class TurnCountdown {

    private var base: Double? = null
    private var instruction: String? = null
    private var baseLeft: Double? = null
    private var left: Double? = null
    private var counting = false
    private var shown = 0.0

    // Metres ridden since [base], from the bike's speed.
    private var ridden = 0.0
    private var speedKmh: Int? = null
    private var speedAt = 0L

    /** Each guidance update: Maps' own [toTurn] if it gave one, and what the progress bar says is [routeLeft]. */
    @Synchronized
    fun onMaps(toTurn: Double?, instruction: String?, routeLeft: Double?, now: Long) {
        if (toTurn != null) {
            // Maps repeats a rounded distance for a while: count from when it first said it.
            if (toTurn != base || instruction != this.instruction || counting) {
                base = toTurn
                this.instruction = instruction
                baseLeft = routeLeft
                ridden = 0.0
                speedAt = now
            }
            counting = false
        } else if (base != null && instruction != null && instruction == this.instruction) {
            if (!counting) shown = base ?: 0.0
            counting = true
        } else {
            clear()
        }
        left = routeLeft
    }

    /** Each speed reading from the dash. */
    @Synchronized
    fun onSpeed(kmh: Int, now: Long) {
        // Riders brake for a turn: the average of two readings is closer than either.
        speedKmh?.let { ridden += metres((it + kmh) / 2.0, now - speedAt) }
        speedKmh = kmh
        speedAt = now
    }

    /** The distance to show while Maps gives none; null when there is nothing to count from. */
    @Synchronized
    fun metersToTurn(now: Long): Double? {
        val from = base ?: return null
        if (!counting) return null
        val l = left
        val start = baseLeft
        val gone = if (l != null && start != null) start - l else ridden + metres((speedKmh ?: 0).toDouble(), now - speedAt)
        shown = minOf(shown, from - gone).coerceAtLeast(0.0)
        return shown
    }

    @Synchronized
    fun clear() {
        base = null
        instruction = null
        counting = false
    }

    private fun metres(kmh: Double, ms: Long): Double = kmh / 3.6 * ms.coerceIn(0L, MAX_STEP_MS) / 1000.0

    companion object {
        /** The dash sends its speed every 5 s; an older reading says nothing about now. */
        private const val MAX_STEP_MS = 7_000L
    }
}
