package com.th4rv4.zukinav.alerts

import com.th4rv4.zukinav.alerts.AlertTracker.PhoneState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Calls on a Samsung phone, as a Galaxy S24 reports them on vibrate, silent and with a ringtone. */
class SilentRingTest {
    private var phone = PhoneState.IDLE
    private val silent = SilentRing()
    private val tracker = AlertTracker(phoneState = { phone })
    private val key = "s"

    private fun notice() = Notice(
        key, "com.samsung.android.incallui", "call", 2, "Mom", "Mom", null,
        ongoing = true, groupSummary = false, silentRing = silent.isSilent(key),
    )

    private fun post(now: Long): List<Alert> {
        silent.posted(key, phone, now)
        return tracker.posted(notice(), now)
    }

    private fun tick(now: Long): List<Alert> =
        silent.due(phone, now).flatMap { tracker.posted(notice(), now) } + tracker.tick(now)

    private fun remove(now: Long): List<Alert> {
        val n = notice()
        silent.removed(key)
        return tracker.removed(n, now)
    }

    /** Every alert from [from] to [to], checking four times a second as the app does. */
    private fun run(from: Long, to: Long) = (from..to step 250).flatMap { tick(it) }

    @Test fun ringsOnVibrateThenMissed() {
        assertEquals(emptyList<Alert>(), post(0))
        assertEquals(listOf(Alert.Ringing("Mom", false)), run(250, 3_000))
        assertTrue(tracker.hasPending)
        remove(9_000)
        assertEquals(listOf(Alert.Missed("Mom", 1, false)), run(9_250, 11_000))
    }

    @Test fun ringsOnVibrateThenAnswered() {
        post(0)
        run(250, 3_000)
        phone = PhoneState.IN_CALL
        assertEquals(listOf(Alert.Answered("Mom", false)), run(3_250, 5_000))
        phone = PhoneState.IDLE
        // The notification can stay a moment after hanging up; that is not a new call.
        assertEquals(emptyList<Alert>(), post(20_000) + run(20_250, 23_000))
        remove(23_000)
        assertEquals(emptyList<Alert>(), run(23_250, 25_000))
    }

    @Test fun outgoingCallNeverRings() {
        phone = PhoneState.IN_CALL
        assertEquals(emptyList<Alert>(), post(0) + run(250, 5_000))
        phone = PhoneState.IDLE
        assertEquals(emptyList<Alert>(), post(20_000) + run(20_250, 24_000))
    }

    @Test fun outgoingCallThatStartsIdleNeverRings() {
        post(0)
        assertEquals(emptyList<Alert>(), run(250, 1_000))
        phone = PhoneState.IN_CALL
        assertEquals(emptyList<Alert>(), run(1_250, 6_000))
    }

    @Test fun ringtoneStartingLateRingsOnce() {
        post(0)
        phone = PhoneState.RINGING
        assertEquals(listOf(Alert.Ringing("Mom", false)), run(250, 4_000))
    }

    @Test fun declinedCallDoesNotHideTheNextOne() {
        post(0)
        run(250, 2_000)
        tracker.forget(key)
        silent.removed(key)
        phone = PhoneState.RINGING
        assertEquals(listOf(Alert.Ringing("Mom", false)), post(30_000))
    }
}
