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
        /** Light-mode versions of this scheme, applied only in Light mode. */
        val light: Light?     = null,
    )

    /**
     * Light-mode colours for a scheme. Every non-default scheme is designed
     * for dark/AMOLED (light text on a dark background); in Light mode we
     * need dark text on light surfaces, otherwise those dark-only text
     * colours are almost invisible on the base light cards. Nulls keep the
     * base light value. Contrast-checked against the base light surfaces.
     */
    data class Light(
        val BG: Int?,
        val SURFACE: Int?,
        val BORDER: Int?,
        val NAV_BG: Int?,
        val TEXT: Int?,
        val TEXT_SOFT: Int?,
        val MUTED: Int?,
        val ACCENT: Int?,
        val ACCENT_MID: Int?,
        val ACCENT_END: Int?,
        val ACCENT_SOFT: Int?,
        val ACCENT_BG: Int?,
    )

    /** Overrides for the default (blue-violet) Dark / Light / AMOLED. */
    private val defaultOverrides = Overrides()

    private val redTealOverrides = Overrides(
        BG          = 0xFF0F172A.toInt(),
        SURFACE     = 0x0CFFFFFF.toInt(),
        BORDER      = 0x12FFFFFF.toInt(),
        NAV_BG      = 0xFF0B1220.toInt(),
        TEXT        = 0xFFF1F5F9.toInt(),
        TEXT_SOFT   = 0xFFCBD5E1.toInt(),
        MUTED       = 0xFF94A3B8.toInt(),
        ACCENT      = 0xFFDC2626.toInt(),
        ACCENT_MID  = 0xFF00BCD4.toInt(),
        ACCENT_END  = 0xFF00E5FF.toInt(),
        ACCENT_SOFT = 0xFF00BCD4.toInt(),
        ACCENT_BG   = 0x33DC2626.toInt(),
        ACCENT_GLOW = 0x9900BCD4.toInt(),
        BG_GLOW_1   = 0x99DC2626.toInt(),
        BG_GLOW_2   = 0x3300BCD4.toInt(),
        TILE        = 0x18FFFFFF.toInt(),
        DIVIDER     = 0x14FFFFFF.toInt(),
        RIPPLE      = 0x22FFFFFF.toInt(),
        light = Light(
            BG           = 0xFFF7F9FC.toInt(),
            SURFACE      = 0xFFFFFFFF.toInt(),
            BORDER       = 0xFFDDE3EE.toInt(),
            NAV_BG       = 0xFFFFFFFF.toInt(),
            TEXT         = 0xFF101828.toInt(),
            TEXT_SOFT    = 0xFF333F54.toInt(),
            MUTED        = 0xFF55627A.toInt(),
            ACCENT       = 0xFFDC2626.toInt(),
            ACCENT_MID   = 0xFF0891B2.toInt(),
            ACCENT_END   = 0xFF00B4D8.toInt(),
            ACCENT_SOFT  = 0xFFB91C1C.toInt(),
            ACCENT_BG    = 0x1FDC2626.toInt(),

        ),
    )

    private val amberOverrides = Overrides(
        BG          = 0xFF0C0A09.toInt(),
        SURFACE     = 0x0CFFFFFF.toInt(),
        BORDER      = 0x12FFFFFF.toInt(),
        NAV_BG      = 0xFF090807.toInt(),
        TEXT        = 0xFFFAFAF9.toInt(),
        TEXT_SOFT   = 0xFFD6D3D1.toInt(),
        MUTED       = 0xFFA8A29E.toInt(),
        ACCENT      = 0xFFF59E0B.toInt(),
        ACCENT_MID  = 0xFFFB923C.toInt(),
        ACCENT_END  = 0xFFFBBF24.toInt(),
        ACCENT_SOFT = 0xFFFB923C.toInt(),
        ACCENT_BG   = 0x33F59E0B.toInt(),
        ACCENT_GLOW = 0x99FB923C.toInt(),
        BG_GLOW_1   = 0x61F59E0B.toInt(),
        BG_GLOW_2   = 0x29FB923C.toInt(),
        TILE        = 0x18FFFFFF.toInt(),
        DIVIDER     = 0x14FFFFFF.toInt(),
        RIPPLE      = 0x22FFFFFF.toInt(),
        light = Light(
            BG           = 0xFFFAF9F6.toInt(),
            SURFACE      = 0xFFFFFFFF.toInt(),
            BORDER       = 0xFFE5E0D8.toInt(),
            NAV_BG       = 0xFFFFFFFF.toInt(),
            TEXT         = 0xFF1C1917.toInt(),
            TEXT_SOFT    = 0xFF4A4640.toInt(),
            MUTED        = 0xFF6F6A62.toInt(),
            ACCENT       = 0xFFD97706.toInt(),
            ACCENT_MID   = 0xFFC2410C.toInt(),
            ACCENT_END   = 0xFFF59E0B.toInt(),
            ACCENT_SOFT  = 0xFFB45309.toInt(),
            ACCENT_BG    = 0x1FD97706.toInt(),

        ),
    )

    private val emeraldOverrides = Overrides(
        BG          = 0xFF042F2E.toInt(),
        SURFACE     = 0x0CFFFFFF.toInt(),
        BORDER      = 0x12FFFFFF.toInt(),
        NAV_BG      = 0xFF031F1E.toInt(),
        TEXT        = 0xFFECFDF5.toInt(),
        TEXT_SOFT   = 0xFFA7F3D0.toInt(),
        MUTED       = 0xFF6EE7B7.toInt(),
        ACCENT      = 0xFF10B981.toInt(),
        ACCENT_MID  = 0xFF84CC16.toInt(),
        ACCENT_END  = 0xFFA3E635.toInt(),
        ACCENT_SOFT = 0xFF84CC16.toInt(),
        ACCENT_BG   = 0x3310B981.toInt(),
        ACCENT_GLOW = 0x9984CC16.toInt(),
        BG_GLOW_1   = 0x6110B981.toInt(),
        BG_GLOW_2   = 0x2984CC16.toInt(),
        TILE        = 0x18FFFFFF.toInt(),
        DIVIDER     = 0x14FFFFFF.toInt(),
        RIPPLE      = 0x22FFFFFF.toInt(),
        light = Light(
            BG           = 0xFFF5FBF8.toInt(),
            SURFACE      = 0xFFFFFFFF.toInt(),
            BORDER       = 0xFFD9E7E0.toInt(),
            NAV_BG       = 0xFFFFFFFF.toInt(),
            TEXT         = 0xFF0B2B22.toInt(),
            TEXT_SOFT    = 0xFF325147.toInt(),
            MUTED        = 0xFF4F6E63.toInt(),
            ACCENT       = 0xFF059669.toInt(),
            ACCENT_MID   = 0xFF65A30D.toInt(),
            ACCENT_END   = 0xFF84CC16.toInt(),
            ACCENT_SOFT  = 0xFF047857.toInt(),
            ACCENT_BG    = 0x1F059669.toInt(),

        ),
    )

    private val cyanOverrides = Overrides(
        BG          = 0xFF000000.toInt(),
        SURFACE     = 0x14FFFFFF.toInt(),
        BORDER      = 0x1AFFFFFF.toInt(),
        NAV_BG      = 0xFF000000.toInt(),
        TEXT        = 0xFFFFFFFF.toInt(),
        TEXT_SOFT   = 0xFFE0FEFF.toInt(),
        MUTED       = 0xFFA5F3FC.toInt(),
        ACCENT      = 0xFF06B6D4.toInt(),
        ACCENT_MID  = 0xFF67E8F9.toInt(),
        ACCENT_END  = 0xFFECFEFF.toInt(),
        ACCENT_SOFT = 0xFF67E8F9.toInt(),
        ACCENT_BG   = 0x3306B6D4.toInt(),
        ACCENT_GLOW = 0x9967E8F9.toInt(),
        BG_GLOW_1   = 0,
        BG_GLOW_2   = 0,
        TILE        = 0x14FFFFFF.toInt(),
        DIVIDER     = 0x1AFFFFFF.toInt(),
        RIPPLE      = 0x1AFFFFFF.toInt(),
        light = Light(
            BG           = 0xFFF5FBFD.toInt(),
            SURFACE      = 0xFFFFFFFF.toInt(),
            BORDER       = 0xFFD9E5EA.toInt(),
            NAV_BG       = 0xFFFFFFFF.toInt(),
            TEXT         = 0xFF0C2530.toInt(),
            TEXT_SOFT    = 0xFF33555F.toInt(),
            MUTED        = 0xFF4E6C77.toInt(),
            ACCENT       = 0xFF164E63.toInt(),
            ACCENT_MID   = 0xFF0891B2.toInt(),
            ACCENT_END   = 0xFF0E7490.toInt(),
            ACCENT_SOFT  = 0xFF0E7490.toInt(),
            ACCENT_BG    = 0x1F164E63.toInt(),

        ),
    )

    private val roseOverrides = Overrides(
        BG          = 0xFF1A0A1E.toInt(),
        SURFACE     = 0x0CFFFFFF.toInt(),
        BORDER      = 0x12FFFFFF.toInt(),
        NAV_BG      = 0xFF14071A.toInt(),
        TEXT        = 0xFFFDF2F8.toInt(),
        TEXT_SOFT   = 0xFFFBCFE8.toInt(),
        MUTED       = 0xFFF9A8D4.toInt(),
        ACCENT      = 0xFFF43F5E.toInt(),
        ACCENT_MID  = 0xFFA855F7.toInt(),
        ACCENT_END  = 0xFFEC4899.toInt(),
        ACCENT_SOFT = 0xFFA855F7.toInt(),
        ACCENT_BG   = 0x33F43F5E.toInt(),
        ACCENT_GLOW = 0x99A855F7.toInt(),
        BG_GLOW_1   = 0x61F43F5E.toInt(),
        BG_GLOW_2   = 0x33A855F7.toInt(),
        TILE        = 0x18FFFFFF.toInt(),
        DIVIDER     = 0x14FFFFFF.toInt(),
        RIPPLE      = 0x22FFFFFF.toInt(),
        light = Light(
            BG           = 0xFFFDF5F9.toInt(),
            SURFACE      = 0xFFFFFFFF.toInt(),
            BORDER       = 0xFFEED6E4.toInt(),
            NAV_BG       = 0xFFFFFFFF.toInt(),
            TEXT         = 0xFF2D0A1F.toInt(),
            TEXT_SOFT    = 0xFF55303F.toInt(),
            MUTED        = 0xFF7A4A5C.toInt(),
            ACCENT       = 0xFFE11D48.toInt(),
            ACCENT_MID   = 0xFF7E22CE.toInt(),
            ACCENT_END   = 0xFFDB2777.toInt(),
            ACCENT_SOFT  = 0xFFBE123C.toInt(),
            ACCENT_BG    = 0x1FE11D48.toInt(),

        ),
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
        // The end of the button gradient is deepened in Light so white button
        // text keeps its contrast across the whole gradient.
        intArrayOf(0xFF2D4BE0.toInt(), 0xFF8B35D6.toInt(), 0xFFC42B6A.toInt())
    } else {
        intArrayOf(0xFF3B5BFF.toInt(), 0xFFA855F7.toInt(), 0xFFEC4899.toInt())
    }

    /** Start, middle, end accent colours for [key] in the given mode. */
    fun triple(key: String, light: Boolean): IntArray {
        val o = Variants.overrides(key)
        val l = o.light
        if (light && l != null && l.ACCENT != null && l.ACCENT_MID != null && l.ACCENT_END != null) {
            return intArrayOf(l.ACCENT, l.ACCENT_MID, l.ACCENT_END)
        }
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

    fun withAlpha(color: Int, alpha: Int): Int = (color and 0x00FFFFFF.toInt()) or (alpha.coerceIn(0, 255) shl 24)

    fun luminance(color: Int): Double {
        fun lin(v: Int): Double { val s = v / 255.0; return if (s <= 0.03928) s / 12.92 else Math.pow((s + 0.055) / 1.055, 2.4) }
        return 0.2126 * lin(Color.red(color)) + 0.7152 * lin(Color.green(color)) + 0.0722 * lin(Color.blue(color))
    }

    /**
     * Button/segment text colour: white by default (the long-standing look),
     * falling back to near-black when white drops below WCAG AA (3:1) anywhere
     * along the start->end button gradient — the end of the gradient is often
     * much lighter, so checking only the start colour gets it wrong.
     */
    fun onAccentText(start: Int, end: Int): Int {
        fun ratio(bg: Int, fg: Int): Double {
            val a = luminance(bg); val b = luminance(fg)
            val (hi, lo) = if (a >= b) Pair(a, b) else Pair(b, a)
            return (hi + 0.05) / (lo + 0.05)
        }
        fun worst(fg: Int): Double {
            var w = Double.MAX_VALUE
            for (i in 0..10) w = minOf(w, ratio(blend(start, end, i / 10f), fg))
            return w
        }
        val white = worst(Color.WHITE)
        val ink = worst(0xFF101010.toInt())
        return if (white < 3.0 && ink >= white) 0xFF101010.toInt() else Color.WHITE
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
