package com.nexturn.ui

import android.content.Context

/**
 * Whether the rider currently wants motion. False when Reduce Motion is on in
 * Settings, or when the system has its animation scale turned off, so the
 * gauge, turn ring and tab transitions settle instantly instead of easing.
 */
object Anim {

    /** False means snap to the final value; no easing. */
    fun on(ctx: Context): Boolean {
        if (com.nexturn.util.Prefs(ctx).reduceMotion) return false
        // 0 is "animations off" from the system's Display & Animation settings.
        return ctx.resources.configuration.animatorDurationScale > 0f
    }
}
