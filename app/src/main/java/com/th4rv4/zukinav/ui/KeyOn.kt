package com.th4rv4.zukinav.ui

/**
 * The dial at key-on, like a real cluster: the range drains away, then the
 * needle sweeps to the end and back. Kept free of Android so it can be tested.
 */
object KeyOn {
    const val MS = 1_800L
    private const val DRAINED = 0.18f
    private const val TOP = 0.56f
    private const val TURN = 0.62f

    /** How much of the old range is left at [t] (0 to 1): 1 at the start, 0 once the sweep begins. */
    fun rangeLeft(t: Float): Float = (1f - t / DRAINED).coerceIn(0f, 1f)

    /** How far along the dial the needle is at [t] (0 to 1): 0, up to 1, and back to 0. */
    fun sweep(t: Float): Float = when {
        t <= DRAINED || t >= 1f -> 0f
        t < TOP -> ease((t - DRAINED) / (TOP - DRAINED))
        t <= TURN -> 1f
        else -> ease((1f - t) / (1f - TURN))
    }

    /** Slow, fast, slow. */
    private fun ease(x: Float): Float = x * x * (3f - 2f * x)

    /** How lit bar [i] of [total] is when they light one after another; [t] runs 0 to 1. */
    fun bar(t: Float, i: Int, total: Int): Float = (t * total - i).coerceIn(0f, 1f)
}
