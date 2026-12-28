package com.th4rv4.zukinav.ui

/**
 * Where the labels of a map go, like a labelled diagram: in a column down
 * each side, level with the spots they name as far as the others allow, each
 * joined to its spot by a line. Kept free of Android so it can be tested.
 */
object LabelColumns {

    /** A place on the map and how wide its label is. */
    class Spot(val x: Float, val y: Float, val w: Float)

    /** Which side a label is on, and the height of its middle. */
    class Place(val left: Boolean, val y: Float)

    /**
     * One place per spot, in the same order; null when both columns are full,
     * so put the ones that matter most first. Labels are [step] apart, between
     * [top] and [bottomLeft] or [bottomRight], and a side is only used when
     * it leaves room for a line of [line], unless neither does.
     */
    fun place(
        spots: List<Spot>, width: Float, top: Float, bottomLeft: Float, bottomRight: Float, step: Float, line: Float,
    ): List<Place?> {
        val capL = ((bottomLeft - top) / step).toInt().coerceAtLeast(0)
        val capR = ((bottomRight - top) / step).toInt().coerceAtLeast(0)
        val left = ArrayList<Int>()
        val right = ArrayList<Int>()
        for (i in spots.indices.take(capL + capR).sortedBy { spots[it].y }) {
            val s = spots[i]
            val roomL = s.x - s.w - line
            val roomR = width - s.x - s.w - line
            val goLeft = when {
                left.size >= capL -> false
                right.size >= capR -> true
                (roomL >= 0) != (roomR >= 0) -> roomL >= 0
                left.size != right.size -> left.size < right.size
                else -> roomL >= roomR
            }
            if (goLeft) left += i else right += i
        }
        val out = arrayOfNulls<Place>(spots.size)
        fun column(ids: List<Int>, bottom: Float, isLeft: Boolean) {
            val ys = spread(ids.map { spots[it].y }, top + step / 2, bottom - step / 2, step)
            ids.forEachIndexed { k, i -> out[i] = Place(isLeft, ys[k]) }
        }
        column(left, bottomLeft, true)
        column(right, bottomRight, false)
        return out.toList()
    }

    /**
     * Heights as close as possible to [ys] (sorted), at least [step] apart and
     * within [min] to [max]: crowded ones spread evenly around their middle.
     */
    fun spread(ys: List<Float>, min: Float, max: Float, step: Float): List<Float> {
        // With each one's own share of the spacing taken off, "far enough apart" is just "in order".
        val sums = ArrayList<Float>()
        val counts = ArrayList<Int>()
        ys.forEachIndexed { i, y ->
            sums += y - i * step
            counts += 1
            while (sums.size > 1 && sums[sums.size - 2] / counts[counts.size - 2] > sums.last() / counts.last()) {
                val s = sums.removeAt(sums.size - 1)
                val c = counts.removeAt(counts.size - 1)
                sums[sums.size - 1] += s
                counts[counts.size - 1] += c
            }
        }
        val hi = (max - (ys.size - 1) * step).coerceAtLeast(min)
        val out = ArrayList<Float>()
        for (b in sums.indices) repeat(counts[b]) {
            out += (sums[b] / counts[b]).coerceIn(min, hi) + out.size * step
        }
        return out
    }
}
