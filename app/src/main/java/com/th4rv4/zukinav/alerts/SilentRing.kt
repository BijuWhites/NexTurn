package com.th4rv4.zukinav.alerts

import com.th4rv4.zukinav.alerts.AlertTracker.PhoneState

/**
 * Tells a Samsung call ringing on vibrate or silent from an outgoing one.
 * Their notifications look the same, and without a ringtone the phone never
 * says it is ringing. But an outgoing call puts the phone in a call at once,
 * so a new call that leaves it idle for [WAIT_MS] is ringing silently.
 */
class SilentRing {
    /** New calls with the phone still idle, and when each was first seen. */
    private val waiting = HashMap<String, Long>()
    private val settled = HashSet<String>()
    private val silent = HashSet<String>()

    fun posted(key: String, phone: PhoneState, now: Long) {
        if (key in settled) return
        if (phone == PhoneState.IDLE) waiting.getOrPut(key) { now } else settle(key)
    }

    fun removed(key: String) {
        waiting.remove(key)
        settled.remove(key)
        silent.remove(key)
    }

    /** Calls that have just turned out to be ringing, aloud or silently: look at them again. */
    fun due(phone: PhoneState, now: Long): List<String> {
        val out = ArrayList<String>()
        for ((key, at) in waiting.toList()) {
            if (phone == PhoneState.IDLE && now - at < WAIT_MS) continue
            settle(key)
            if (phone == PhoneState.IN_CALL) continue
            if (phone == PhoneState.IDLE) silent += key
            out += key
        }
        return out
    }

    fun isSilent(key: String): Boolean = key in silent

    private fun settle(key: String) {
        waiting.remove(key)
        settled += key
    }

    companion object {
        const val WAIT_MS = 1_500L
    }
}
