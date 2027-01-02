package com.nexturn.ui

import android.view.View
import android.widget.ImageView
import com.nexturn.fuel.MileageChallenge

/**
 * Share sheet for the Mileage Challenge: preview, Dark / Light background,
 * and Save / Share buttons. Modelled on [RecapSheet] and the Year Recap view.
 */
class MileageSheet(private val host: MainActivity, private val challenge: MileageChallenge) {

    private val ui = host.ui
    private val prefs = host.prefs

    private val preview = ImageView(ui.ctx).apply {
        adjustViewBounds = true
        maxHeight = ui.dp(340)
        scaleType = ImageView.ScaleType.FIT_CENTER
        contentDescription = "Preview of the mileage card: ${challenge.headline}"
    }

    /** DARK or LIGHT, whichever the rider last picked. */
    private fun background(): Int =
        if (prefs.mileageBackground == ShareImage.BG_LIGHT) ShareImage.BG_LIGHT else ShareImage.BG_DARK

    private fun image(scale: Float = 1f) = MileageImage.render(challenge, background(), scale)

    private fun refresh() {
        preview.setImageBitmap(image(0.4f))
    }

    fun show() {
        val dark = background() == ShareImage.BG_DARK
        val views = ArrayList<View>()
        views += ui.vstack(
            2,
            ui.text("${challenge.monthName} Mileage", 18f, Palette.TEXT, Ui.Weight.BOLD),
            ui.text(challenge.headline, 13f, Palette.MUTED),
        )
        views += preview
        views += ui.sectionLabel("Background")
        views += ui.segmented(listOf("Dark", "Light"), if (dark) 0 else 1, fill = true) {
            prefs.mileageBackground = if (it == 0) ShareImage.BG_DARK else ShareImage.BG_LIGHT
            refresh()
        }
        views += ui.text(
            "Full-tank to full-tank only. The figure is self-logged from your refills and the card says so.",
            12f, Palette.MUTED,
        )

        lateinit var dialog: android.app.Dialog
        val save = ui.button("Save", Ui.Btn.SECONDARY, 48) {
            val ok = ShareImage.save(host, image(), "nexturn-mileage-${challenge.month}")
            host.toast(if (ok) "Saved to Pictures/NexTurn" else "Couldn't save the image")
        }
        val share = ui.button("Share", Ui.Btn.PRIMARY, 48) {
            if (!ShareImage.share(host, image())) host.toast("Couldn't make the image") else dialog.dismiss()
        }
        views += ui.hstack(10, save, share, weighted = true)
        refresh()
        dialog = ui.sheet(*views.toTypedArray())
    }
}
