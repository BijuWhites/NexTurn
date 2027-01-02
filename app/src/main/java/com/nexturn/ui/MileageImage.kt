package com.nexturn.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import com.nexturn.fuel.MileageChallenge
import com.nexturn.update.Updater
import com.nexturn.util.Qr
import java.util.Locale
import kotlin.math.floor

/**
 * The Mileage Challenge as a 1080 × 1440 image, on a dark or light background
 * like the month recap: the model and its km/l on top, the personal-best
 * badge and the change from last month when there is one, "Can you beat
 * this?", then a QR code to the download page and the self-logged note.
 *
 * Every figure comes from [MileageChallenge]; this only draws it.
 */
object MileageImage {

    const val WIDTH = 1080
    const val HEIGHT = 1440

    /** What the QR code opens: the GitHub releases (download) page. */
    val downloadUrl: String get() = Updater.RELEASES_PAGE

    /** The QR modules for [downloadUrl], made once; null if the URL were ever too long to encode. */
    private val qr: Array<BooleanArray>? by lazy { runCatching { Qr.encode(downloadUrl) }.getOrNull() }

    fun render(m: MileageChallenge, background: Int, scale: Float = 1f): Bitmap {
        val w = (WIDTH * scale).toInt()
        val h = (HEIGHT * scale).toInt()
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val u = w / 1080f
        val light = background == ShareImage.BG_LIGHT
        c.drawColor(if (light) Color.rgb(244, 245, 248) else Color.rgb(14, 15, 20))
        val ink = if (light) Color.rgb(20, 20, 26) else Color.WHITE
        val soft = if (light) Color.rgb(90, 90, 100) else Color.rgb(225, 225, 235)
        // Fixed colours, not the app theme: the card must look the same for everyone who shares it.
        val accent = if (light) 0xFF0E7490.toInt() else 0xFF22D3EE.toInt()
        val onAccent = if (light) Color.WHITE else 0xFF06232B.toInt()
        val accentText = if (light) 0xFF0E7490.toInt() else 0xFF67E8F9.toInt()
        val medium = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        val bold = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        val left = 90f * u
        val maxW = w - 2 * left

        val cap = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 32f * u
            letterSpacing = 0.16f
            color = soft
            typeface = bold
        }
        val model = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 72f * u
            color = ink
            typeface = medium
        }
        val figure = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 300f * u
            color = ink
            typeface = DashFonts.numbers
        }
        val unit = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 64f * u
            color = soft
            typeface = medium
        }
        val badge = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 30f * u
            letterSpacing = 0.14f
            color = onAccent
            typeface = bold
        }
        val delta = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 48f * u
            color = accentText
            typeface = medium
        }
        val beat = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 88f * u
            color = ink
            typeface = medium
        }
        val urlText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 32f * u
            color = soft
        }
        val note = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 30f * u
            color = soft
        }

        var y = 116f * u
        c.drawText("NEXTURN · ${m.monthName.uppercase(Locale.US)} ${m.month.year}", left, y, cap)
        y += 92f * u
        fit(model, m.model, maxW)
        c.drawText(m.model, left, y, model)

        // The big figure, with km/l beside it; the number gives way if the pair would overflow.
        val figureBase = y + 360f * u
        val unitWord = "km/l"
        fit(figure, m.figure, maxW - unit.measureText(unitWord) - 28f * u)
        val figureW = figure.measureText(m.figure)
        c.drawText(m.figure, left - 4f * u, figureBase, figure)
        c.drawText(unitWord, left + figureW + 22f * u, figureBase, unit)

        var cursor = figureBase + 46f * u
        if (m.best) {
            val pad = 30f * u
            val boxH = 62f * u
            val pill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accent }
            val label = "PERSONAL BEST"
            val boxW = badge.measureText(label) + 2 * pad
            val box = RectF(left, cursor, left + boxW, cursor + boxH)
            c.drawRoundRect(box, boxH / 2, boxH / 2, pill)
            c.drawText(label, left + pad, cursor + boxH / 2 - (badge.ascent() + badge.descent()) / 2, badge)
            cursor += boxH + 34f * u
        } else {
            cursor += 8f * u
        }
        m.deltaText?.let { text ->
            val base = cursor + 48f * u
            c.drawText(text, left, base, delta)
            cursor = base + 26f * u
        }

        // The call to action and the QR code sit in the bottom block, so the card looks the same
        // whether or not the badge and the comparison were there.
        val beatBase = maxOf(cursor + 100f * u, h - 542f * u)
        fit(beat, "Can you beat this?", maxW)
        c.drawText("Can you beat this?", left, beatBase, beat)

        val tile = 320f * u
        val tileTop = beatBase + 44f * u
        val code = qr
        val link = downloadUrl.removePrefix("https://").removePrefix("http://")
        if (code != null) {
            val white = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
            c.drawRoundRect(RectF(left, tileTop, left + tile, tileTop + tile), 28f * u, 28f * u, white)
            val n = code.size
            val cell = floor((tile - 48f * u) / n)
            val used = cell * n
            val ox = left + (tile - used) / 2
            val oy = tileTop + (tile - used) / 2
            val module = Paint().apply { color = Color.rgb(17, 19, 24) }
            for (row in 0 until n) for (col in 0 until n) {
                if (code[row][col]) {
                    val x = ox + col * cell
                    val ty = oy + row * cell
                    c.drawRect(x, ty, x + cell, ty + cell, module)
                }
            }
            fit(urlText, link, maxW)
            c.drawText(link, left, tileTop + tile + 50f * u, urlText)
        } else {
            // No QR: show the link itself, big enough to type in.
            val plain = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                textSize = 44f * u
                color = accentText
                typeface = medium
            }
            fit(plain, downloadUrl, maxW)
            c.drawText(downloadUrl, left, tileTop + 44f * u, plain)
        }

        fit(note, "Self-logged from my NexTurn fuel refills", maxW)
        c.drawText("Self-logged from my NexTurn fuel refills", left, h - 64f * u, note)
        return bmp
    }

    /** Shrinks [p]'s text size, if needed, so [text] fits [maxWidth]. */
    private fun fit(p: Paint, text: String, maxWidth: Float) {
        val width = p.measureText(text)
        if (width > maxWidth && width > 0f) p.textSize = p.textSize * maxWidth / width
    }
}
