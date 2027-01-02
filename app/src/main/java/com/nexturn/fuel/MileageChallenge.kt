package com.nexturn.fuel

import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.roundToInt

/**
 * The Mileage Challenge for one month: full-tank-to-full-tank km/l, whether
 * it beats every earlier month, and how it compares with the month before.
 * Pure logic; the offer card, the share sheet and the image only read here.
 */
data class MileageChallenge(
    /** The bike's model name, e.g. "Access 125". */
    val model: String,
    val month: YearMonth,
    val kmpl: Double,
    /** How many full-tank-to-full-tank stretches closed in the month. */
    val stretches: Int,
    /** True when this month is higher than every earlier month that has a figure. */
    val best: Boolean,
    /** The month before had a figure; null when it didn't. */
    val prevKmpl: Double?,
) {
    /** km/l to one decimal place, e.g. "52.4". */
    val figure: String get() = format(kmpl)

    /** The month's name, e.g. "December". */
    val monthName: String get() = month.month.getDisplayName(TextStyle.FULL, Locale.US)

    /** e.g. "+1.8 km/l vs November", "−0.4 km/l vs November", or null when there is nothing to compare. */
    val deltaText: String?
        get() {
            val prev = prevKmpl ?: return null
            val tenths = (kmpl * 10).roundToInt() - (prev * 10).roundToInt()
            return when {
                tenths > 0 -> "+${format(tenths / 10.0)} km/l vs ${prevName()}"
                tenths < 0 -> "−${format(-tenths / 10.0)} km/l vs ${prevName()}"
                else -> "Same as ${prevName()}"
            }
        }

    /** e.g. "Access 125 · 52.4 km/l · best yet", without "best yet" when it isn't. */
    val headline: String
        get() = "$model · $figure km/l" + if (best) " · best yet" else ""

    private fun prevName(): String = month.minusMonths(1).month.getDisplayName(TextStyle.FULL, Locale.US)

    companion object {
        fun format(v: Double): String = String.format(Locale.US, "%.1f", v)

        /** The challenge for [month], or null when that month has no usable full-tank-to-full-tank stretch. */
        fun of(months: List<MonthMileage>, month: YearMonth, model: String): MileageChallenge? {
            val mine = months.firstOrNull { it.month == month } ?: return null
            val earlier = months.filter { it.month < month }
            return MileageChallenge(
                model = model,
                month = month,
                kmpl = mine.kmpl,
                stretches = mine.stretches,
                // The first month with a figure isn't a best yet: there is nothing to beat.
                best = earlier.isNotEmpty() && earlier.all { mine.kmpl > it.kmpl },
                prevKmpl = months.firstOrNull { it.month == month.minusMonths(1) }?.kmpl,
            )
        }

        /** The latest month that has a figure, or null when there are none. */
        fun latest(months: List<MonthMileage>, model: String): MileageChallenge? =
            months.maxByOrNull { it.month }?.let { of(months, it.month, model) }

        /** Days at the start of a month when last month's mileage card is offered. */
        const val OFFER_DAYS = 7

        /** Last month, during the first [OFFER_DAYS] days of this month, else null. */
        fun offered(today: LocalDate = LocalDate.now()): YearMonth? =
            if (today.dayOfMonth <= OFFER_DAYS) YearMonth.from(today).minusMonths(1) else null
    }
}
