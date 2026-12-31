package com.nexturn.ui

import android.app.Dialog
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.view.Gravity
import android.view.ViewGroup
import android.view.Window
import android.view.WindowManager

/**
 * First-launch coach marks: three dismissible tips that explain the Ride tab.
 * Shown once, then never again.
 */
object CoachMarks {

    fun showIfNeeded(host: MainActivity, prefs: com.nexturn.util.Prefs) {
        if (prefs.coachMarksSeen) return
        prefs.coachMarksSeen = true
        val tips = listOf(
            "Your speed, fuel and engine temp appear on this card — live from your bike's own dash.",
            "Tap Connect to link your bike. The app finds it over Bluetooth once the ignition is on.",
            "Swipe left or right to move between Ride, Trips, Bike and Settings.",
        )
        showTip(host, tips, 0)
    }

    private fun showTip(host: MainActivity, tips: List<String>, index: Int) {
        if (index >= tips.size) return
        val d = Dialog(host)
        d.requestWindowFeature(Window.FEATURE_NO_TITLE)
        val ui = host.ui
        val text = ui.text(tips[index], 14f, Palette.TEXT, Ui.Weight.MEDIUM).apply {
            gravity = Gravity.CENTER
            setPadding(ui.dp(8), ui.dp(8), ui.dp(8), ui.dp(8))
        }
        val step = ui.text("${index + 1} / ${tips.size}", 11f, Palette.TEXT, Ui.Weight.MEDIUM).apply {
            gravity = Gravity.CENTER
        }
        val next = ui.button(if (index == tips.size - 1) "Got It" else "Next", Ui.Btn.PRIMARY, 44) {
            d.dismiss()
            showTip(host, tips, index + 1)
        }
        val skip = ui.text("Skip", 13f, Palette.MUTED, Ui.Weight.MEDIUM).apply {
            gravity = Gravity.CENTER
            setPadding(ui.dp(10), ui.dp(4), ui.dp(10), ui.dp(4))
            isClickable = true
            isFocusable = true
            contentDescription = "Skip tips"
        }
        skip.setOnClickListener { d.dismiss() }
        val card = ui.card(text, step, next, skip, gapDp = 10, padDp = 20, radiusDp = 20)
        card.background = ui.rounded(Palette.SHEET, 20, Palette.BORDER)
        d.setContentView(card)
        d.window?.apply {
            setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
            setLayout(ui.dp(300), ViewGroup.LayoutParams.WRAP_CONTENT)
            setGravity(Gravity.CENTER)
            addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
            setDimAmount(0.6f)
        }
        d.setCancelable(true)
        d.show()
    }
}
