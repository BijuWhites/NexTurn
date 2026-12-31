package com.nexturn.ui

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.RadialGradient
import android.graphics.Shader
import android.graphics.drawable.Drawable

/**
 * The six colour schemes the user can pick (docs/theme-preview.html).
 *
 * Each one overrides the base [Palette] colours produced by the current
 * Mode (System / Light / Dark / AMOLED): backgrounds, surfaces and the
 * accent triple that runs along the gauge and buttons. [CYAN] is the
 * default.
 */
object Variants {

    const val DEFAULT = "default"
    const val RED_TEAL = "red_teal"
    const val AMBER = "amber"
    const val EMERALD = "emerald"
    const val CYAN = "cyan"
    const val ROSE = "rose"

    /** New installs start here. */
    const val INITIAL = CYAN

    private val KEY_ORDER = listOf(DEFAULT, RED_TEAL, AMBER, EMERALD, CYAN, ROSE)

    /** Display name for each key, matching the theme preview. */
    fun name(key: String): String = when (key) {
        RED_TEAL -> "Red + Teal"
        AMBER    -> "Amber + Slate"
        EMERALD  -> "Emerald + Lime"
        CYAN     -> "Cyan + White"
        ROSE     -> "Rose + Indigo"
        else     -> "Original"
    }

    /** Short label shown in the theme picker. */
    fun label(key: String): String = when (key) {
        RED_TEAL -> "🔴 Teal"
        AMBER    -> "🟡 Amber"
        EMERALD  -> "🟢 Emerald"
        CYAN     -> "⚪ Cyan"
        ROSE     -> "🩷 Rose"
        else     -> "🔵 Original"
    }

    fun allKeys(): List<String> = KEY_ORDER

    /**
     * Overrides for the base [Palette] colours. Only non-null fields are
     * applied — everything else keeps the value from [Palette.apply].
     */
    data class Overrides(
        val BG: Int?          = null,
        val SURFACE: Int?     = null,
        val BORDER: Int?      = null,
        val NAV_BG: Int?      = null,
        val TEXT: Int?        = null,
        val TEXT_SOFT: Int?   = null,
        val MUTED: Int?       = null,
        val ACCENT: Int?      = null,
        val ACCENT_MID: Int?  = null,
        val ACCENT_END: Int?  = null,
        val ACCENT_SOFT: Int? = null,
        val ACCENT_BG: Int?   = null,
        val ACCENT_GLOW: Int? = null,
        val BG_GLOW_1: Int?   = null,
        val BG_GLOW_2: Int?   = null,
        val TILE: Int?        = null,
        val DIVIDER: Int?     = null,
        val RIPPLE: Int?      = null,
    )

    /** Overrides for the default (blue-violet) Dark / Light / AMOLED. */
    private val defaultOverrides = Overrides()

    private val redTealOverrides = Overrides(
        BG          = 0xFF0F172A,
        SURFACE     = 0x0CFFFFFF,
        BORDER      = 0x12FFFFFF,
        NAV_BG      = 0xFF0B1220,
        TEXT        = 0xFFF1F5F9,
        TEXT_SOFT   = 0xFFCBD5E1,
        MUTED       = 0xFF94A3B8,
        ACCENT      = 0xFFDC2626,
        ACCENT_MID  = 0xFF00BCD4,
        ACCENT_END  = 0xFF00E5FF,
        ACCENT_SOFT = 0xFF00BCD4,
        ACCENT_BG   = 0x33DC2626,
        ACCENT_GLOW = 0x9900BCD4,
        BG_GLOW_1   = 0x99DC2626,
        BG_GLOW_2   = 0x3300BCD4,
        TILE        = 0x18FFFFFF,
        DIVIDER     = 0x14FFFFFF,
        RIPPLE      = 0x22FFFFFF,
    )

    private val amberOverrides = Overrides(
        BG          = 0xFF0C0A09,
        SURFACE     = 0x0CFFFFFF,
        BORDER      = 0x12FFFFFF,
        NAV_BG      = 0xFF090807,
        TEXT        = 0xFFFAFAF9,
        TEXT_SOFT   = 0xFFD6D3D1,
        MUTED       = 0xFFA8A29E,
        ACCENT      = 0xFFF59E0B,
        ACCENT_MID  = 0xFFFB923C,
        ACCENT_END  = 0xFFFBBF24,
        ACCENT_SOFT = 0xFFFB923C,
        ACCENT_BG   = 0x33F59E0B,
        ACCENT_GLOW = 0x99FB923C,
        BG_GLOW_1   = 0x61F59E0B,
        BG_GLOW_2   = 0x29FB923C,
        TILE        = 0x18FFFFFF,
        DIVIDER     = 0x14FFFFFF,
        RIPPLE      = 0x22FFFFFF,
    )

    private val emeraldOverrides = Overrides(
        BG          = 0xFF042F2E,
        SURFACE     = 0x0CFFFFFF,
        BORDER      = 0x12FFFFFF,
        NAV_BG      = 0xFF031F1E,
        TEXT        = 0xFFECFDF5,
        TEXT_SOFT   = 0xFFA7F3D0,
        MUTED       = 0xFF6EE7B7,
        ACCENT      = 0xFF10B981,
        ACCENT_MID  = 0xFF84CC16,
        ACCENT_END  = 0xFFA3E635,
        ACCENT_SOFT = 0xFF84CC16,
        ACCENT_BG   = 0x3310B981,
        ACCENT_GLOW = 0x9984CC16,
        BG_GLOW_1   = 0x6110B981,
        BG_GLOW_2   = 0x2984CC16,
        TILE        = 0x18FFFFFF,
        DIVIDER     = 0x14FFFFFF,
        RIPPLE      = 0x22FFFFFF,
    )

    private val cyanOverrides = Overrides(
        BG          = 0xFF000000,
        SURFACE     = 0x14FFFFFF,
        BORDER      = 0x1AFFFFFF,
        NAV_BG      = 0xFF000000,
        TEXT        = 0xFFFFFFFF,
        TEXT_SOFT   = 0xFFE0FEFF,
        MUTED       = 0xFFA5F3FC,
        ACCENT      = 0xFF06B6D4,
        ACCENT_MID  = 0xFF67E8F9,
        ACCENT_END  = 0xFFECFEFF,
        ACCENT_SOFT = 0xFF67E8F9,
        ACCENT_BG   = 0x3306B6D4,
        ACCENT_GLOW = 0x9967E8F9,
        BG_GLOW_1   = 0,
        BG_GLOW_2   = 0,
        TILE        = 0x14FFFFFF,
        DIVIDER     = 0x1AFFFFFF,
        RIPPLE      = 0x1AFFFFFF,
    )

    private val roseOverrides = Overrides(
        BG          = 0xFF1A0A1E,
        SURFACE     = 0x0CFFFFFF,
        BORDER      = 0x12FFFFFF,
        NAV_BG      = 0xFF14071A,
        TEXT        = 0xFFFDF2F8,
        TEXT_SOFT   = 0xFFFBCFE8,
        MUTED       = 0xFFF9A8D4,
        ACCENT      = 0xFFF43F5E,
        ACCENT_MID  = 0xFFA855F7,
        ACCENT_END  = 0xFFEC4899,
        ACCENT_SOFT = 0xFFA855F7,
        ACCENT_BG   = 0x33F43F5E,
        ACCENT_GLOW = 0x99A855F7,
        BG_GLOW_1   = 0x61F43F5E,
        BG_GLOW_2   = 0x33A855F7,
        TILE        = 0x18FFFFFF,
        DIVIDER     = 0x14FFFFFF,
        RIPPLE      = 0x22FFFFFF,
    )

    fun overrides(key: String): Overrides = when (key) {
        DEFAULT    -> defaultOverrides
        RED_TEAL   -> redTealOverrides
        AMBER      -> amberOverrides
        EMERALD    -> emeraldOverrides
        CYAN       -> cyanOverrides
        ROSE       -> roseOverrides
        else       -> defaultOverrides
    }

    fun isValid(key: String): Boolean = key in KEY_ORDER
}

// ---------------------------------------------------------------------------
// Colour helpers
// ---------------------------------------------------------------------------

/**
 * Shared colour helpers. The per-scheme colours live in [Variants]; the
 * "Original" scheme keeps the base [Palette] look with a blue-violet accent
 * that deepens in Light mode.
 */
object Accents {

    /** The Original scheme's accent triple: start, middle, end. Light gets deeper colours. */
    fun originalTriple(light: Boolean): IntArray = if (light) {
        intArrayOf(0xFF2D4BE0.toInt(), 0xFF8B35D6.toInt(), 0xFFD6337F.toInt())
    } else {
        intArrayOf(0xFF3B5BFF.toInt(), 0xFFA855F7.toInt(), 0xFFEC4899.toInt())
    }

    /** Start, middle, end accent colours for [key] in the given mode. */
    fun triple(key: String, light: Boolean): IntArray {
        val o = Variants.overrides(key)
        if (o.ACCENT != null && o.ACCENT_MID != null && o.ACCENT_END != null) {
            return intArrayOf(o.ACCENT, o.ACCENT_MID, o.ACCENT_END)
        }
        return originalTriple(light)
    }

    fun blend(a: Int, b: Int, t: Float): Int {
        fun ch(x: Int, y: Int) = (x + (y - x) * t).toInt().coerceIn(0, 255)
        return Color.argb(
            ch(Color.alpha(a), Color.alpha(b)),
            ch(Color.red(a), Color.red(b)),
            ch(Color.green(a), Color.green(b)),
            ch(Color.blue(a), Color.blue(b)),
        )
    }

    fun withAlpha(color: Int, alpha: Int): Int = (color and 0x00FFFFFF) or (alpha.coerceIn(0, 255) shl 24)

    fun luminance(color: Int): Double {
        fun lin(v: Int): Double { val s = v / 255.0; return if (s <= 0.03928) s / 12.92 else Math.pow((s + 0.055) / 1.055, 2.4) }
        return 0.2126 * lin(Color.red(color)) + 0.7152 * lin(Color.green(color)) + 0.0722 * lin(Color.blue(color))
    }
}

/**
 * The app background: a flat base with two soft glows in the accent colours,
 * top right and lower left. AMOLED has no glow so the screen stays black.
 */
class AuroraBackground : Drawable() {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)

    override fun draw(canvas: Canvas) {
        val b = bounds
        canvas.drawColor(Palette.BG)
        if (Palette.BG_GLOW_1 == 0 && Palette.BG_GLOW_2 == 0) return
        val w = b.width().toFloat()
        val h = b.height().toFloat()
        glow(canvas, w, 0f, w * 1.15f, h * 0.55f, Palette.BG_GLOW_1)
        glow(canvas, 0f, h * 0.72f, w * 0.95f, h * 0.45f, Palette.BG_GLOW_2)
    }

    private fun glow(canvas: Canvas, cx: Float, cy: Float, rx: Float, ry: Float, color: Int) {
        if (color == 0) return
        canvas.save()
        canvas.scale(1f, ry / rx, cx, cy)
        paint.shader = RadialGradient(cx, cy, rx, intArrayOf(color, Accents.withAlpha(color, 0)), null, Shader.TileMode.CLAMP)
        canvas.drawCircle(cx, cy, rx, paint)
        canvas.restore()
    }

    override fun setAlpha(alpha: Int) {}
    override fun setColorFilter(colorFilter: ColorFilter?) {}
    @Deprecated("Required by Drawable")
    override fun getOpacity(): Int = PixelFormat.OPAQUE
}
