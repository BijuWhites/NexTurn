package com.th4rv4.zukinav.ui

import android.animation.ValueAnimator
import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.view.GestureDetector
import android.view.MotionEvent
import android.view.ScaleGestureDetector
import android.view.View
import com.th4rv4.zukinav.motion.RideMotion
import com.th4rv4.zukinav.trips.Route
import com.th4rv4.zukinav.trips.RoutePoint
import com.th4rv4.zukinav.util.Prefs

/**
 * A ride's route on a plain dark background, Strava style: coloured by
 * speed, by engine temperature, by lean (with hard braking and launches
 * marked), or in the accent colour. [zoomable] lets
 * the full-screen view pinch, pan and double-tap to reset, and [play] draws
 * the route from start to finish at the pace it was ridden.
 */
class RouteView(ctx: Context, private val thumbnail: Boolean = false, private val zoomable: Boolean = false) : View(ctx) {

    private val d = resources.displayMetrics.density
    private var points: List<RoutePoint> = emptyList()
    private var xy: List<Pair<Double, Double>> = emptyList()
    private var mode = Prefs.ROUTE_SPEED
    private var warmC = 0
    private var hotC = 0

    private val grid = Paint().apply { strokeWidth = 1f * d }
    private val shadow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
        color = Color.argb(140, 0, 0, 0)
    }
    private val line = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val dot = Paint(Paint.ANTI_ALIAS_FLAG)
    private val leader = Paint(Paint.ANTI_ALIAS_FLAG)
    private val label = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER; textSize = 11 * d }
    private val pill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val path = Path()

    // Zoom and pan for the full-screen map.
    private val view = Matrix()
    private var scale = 1f
    private val scaler = ScaleGestureDetector(ctx, object : ScaleGestureDetector.SimpleOnScaleGestureListener() {
        override fun onScale(g: ScaleGestureDetector): Boolean {
            val next = (scale * g.scaleFactor).coerceIn(1f, 12f)
            val f = next / scale
            scale = next
            view.postScale(f, f, g.focusX, g.focusY)
            invalidate()
            return true
        }
    })
    private val gestures = GestureDetector(ctx, object : GestureDetector.SimpleOnGestureListener() {
        override fun onScroll(e1: MotionEvent?, e2: MotionEvent, dx: Float, dy: Float): Boolean {
            if (scale <= 1f) return false
            view.postTranslate(-dx, -dy)
            invalidate()
            return true
        }

        override fun onDoubleTap(e: MotionEvent): Boolean {
            view.reset()
            scale = 1f
            invalidate()
            return true
        }
    })

    fun set(points: List<RoutePoint>, mode: Int, warmC: Int, hotC: Int) {
        this.points = points
        this.xy = Route.project(points)
        this.mode = mode
        this.warmC = warmC
        this.hotC = hotC
        contentDescription = if (points.size < 2) "No route recorded" else "Route of this ride"
        pace = Route.pace(points)
        colours = null
        invalidate()
    }

    /** When each point is reached while the route draws itself, 0 to 1. */
    private var pace = FloatArray(0)
    /** The colour of each stretch, worked out once per ride and view instead of on every frame. */
    private var colours: IntArray? = null
    /** How long the route has been drawing itself, in ms; null when it is all there. */
    private var drawing: Float? = null
    private var player: ValueAnimator? = null

    /** Draws the route from start to finish; the pins pop up as the line reaches them. */
    fun play() {
        player?.cancel()
        if (points.size < 2) { drawing = null; return }
        val all = DRAW_MS + POP_MS
        drawing = 0f
        player = ValueAnimator.ofFloat(0f, all).apply {
            duration = all.toLong()
            interpolator = null
            addUpdateListener {
                val ms = it.animatedValue as Float
                drawing = ms.takeIf { ms < all }
                invalidate()
            }
            start()
        }
        invalidate()
    }

    override fun onDetachedFromWindow() {
        player?.cancel()
        player = null
        drawing = null
        super.onDetachedFromWindow()
    }

    /** How far point [i]'s pin has popped up: 0 hidden, a little past 1, then 1. */
    private fun pop(i: Int): Float {
        val ms = drawing ?: return 1f
        val x = (ms - (pace.getOrNull(i) ?: 0f) * DRAW_MS) / POP_MS
        if (x <= 0f) return 0f
        if (x >= 1f) return 1f
        val y = x - 1f
        return 1f + 2.7f * y * y * y + 1.7f * y * y
    }

    /** Runs [draw] grown to [size] around ([x], [y]). */
    private inline fun popped(canvas: Canvas, size: Float, x: Float, y: Float, draw: () -> Unit) {
        if (size <= 0f) return
        canvas.save()
        canvas.scale(size, size, x, y)
        draw()
        canvas.restore()
    }

    /** Where the trip stopped, drawn as amber dots. */
    var stops: List<Pair<Double, Double>> = emptyList()
        set(v) { field = v; invalidate() }

    fun hasEngine(): Boolean = points.any { it.engineC != null }

    /** The ride's lean once a second (time, degrees, right positive), for the Motion colouring. */
    var leans: List<Pair<Long, Double>> = emptyList()
        set(v) { field = v; colours = null; invalidate() }

    /** Hard brakings and launches, marked B and A in the Motion view. */
    var events: List<RideMotion.Event> = emptyList()
        set(v) { field = v; invalidate() }

    /** The held max lean each side, written on the Max L / Max R pins. */
    var maxLeft = 0.0
    var maxRight = 0.0

    /** The ride's highest engine temperature, written on the Max pin in the Thermals view. */
    var maxEngineC: Int? = null

    /** Lean at [at], from the nearest reading within 2 s; null when nothing was measured then. */
    private fun leanAt(at: Long): Double? {
        if (leans.isEmpty()) return null
        var lo = 0; var hi = leans.size - 1
        while (lo < hi) { val m = (lo + hi) / 2; if (leans[m].first < at) lo = m + 1 else hi = m }
        val best = listOfNotNull(leans.getOrNull(lo), leans.getOrNull(lo - 1)).minByOrNull { kotlin.math.abs(it.first - at) } ?: return null
        return if (kotlin.math.abs(best.first - at) <= 2_000) best.second else null
    }

    /** The route point nearest in time to [at]. */
    private fun indexAt(at: Long): Int {
        var best = 0
        var gap = Long.MAX_VALUE
        points.forEachIndexed { i, p -> val g = kotlin.math.abs(p.at - at); if (g < gap) { gap = g; best = i } }
        return best
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (!zoomable) return super.onTouchEvent(event)
        parent?.requestDisallowInterceptTouchEvent(true)
        scaler.onTouchEvent(event)
        gestures.onTouchEvent(event)
        return true
    }

    override fun onDraw(canvas: Canvas) {
        val wf = width.toFloat()
        val hf = height.toFloat()
        canvas.drawColor(if (Palette.isLight) Color.rgb(236, 237, 242) else Color.rgb(18, 19, 24))
        if (!thumbnail) drawGrid(canvas)
        if (xy.size < 2) {
            if (thumbnail) {
                label.color = Palette.MUTED
                label.textSize = 10 * d
                canvas.drawText("No route", wf / 2f, hf / 2f + 4 * d, label)
            }
            return
        }
        val pad = (if (thumbnail) 8 else 26) * d
        val minX = xy.minOf { it.first }
        val maxX = xy.maxOf { it.first }
        val minY = xy.minOf { it.second }
        val maxY = xy.maxOf { it.second }
        val spanX = (maxX - minX).coerceAtLeast(1.0)
        val spanY = (maxY - minY).coerceAtLeast(1.0)
        val s = minOf((wf - 2 * pad) / spanX, (hf - 2 * pad) / spanY)
        val ox = (wf - spanX * s) / 2 - minX * s
        val oy = (hf - spanY * s) / 2 - minY * s
        val pts = FloatArray(xy.size * 2)
        xy.forEachIndexed { i, (x, y) ->
            pts[2 * i] = (x * s + ox).toFloat()
            pts[2 * i + 1] = (y * s + oy).toFloat()
        }
        if (zoomable) view.mapPoints(pts)

        val w = (if (thumbnail) 3f else 4f) * d
        // While it draws itself: the last point reached, and where the tip is on the way to the next.
        val at = drawing?.let { (it / DRAW_MS).coerceAtMost(1f) } ?: 1f
        var end = xy.size - 1
        if (at < 1f) {
            end = 0
            while (end < xy.size - 2 && pace[end + 1] <= at) end++
        }
        val part = if (at < 1f) ((at - pace[end]) / (pace[end + 1] - pace[end]).coerceAtLeast(1e-6f)).coerceIn(0f, 1f) else 0f
        val next = (end + 1).coerceAtMost(xy.size - 1)
        val tipX = pts[2 * end] + (pts[2 * next] - pts[2 * end]) * part
        val tipY = pts[2 * end + 1] + (pts[2 * next + 1] - pts[2 * end + 1]) * part

        if (at < 1f) {
            // The rest of the route, faint, so the map is never empty.
            path.reset()
            path.moveTo(pts[0], pts[1])
            for (i in 1 until xy.size) path.lineTo(pts[2 * i], pts[2 * i + 1])
            line.strokeWidth = w
            line.color = if (Palette.isLight) Color.argb(28, 0, 0, 0) else Color.argb(24, 255, 255, 255)
            canvas.drawPath(path, line)
        }
        path.reset()
        path.moveTo(pts[0], pts[1])
        for (i in 1..end) path.lineTo(pts[2 * i], pts[2 * i + 1])
        path.lineTo(tipX, tipY)
        if (!thumbnail) {
            shadow.strokeWidth = w + 3 * d
            canvas.drawPath(path, shadow)
        }
        line.strokeWidth = w
        val motion = mode == Prefs.ROUTE_MOTION && leans.isNotEmpty()
        if (thumbnail || mode == Prefs.ROUTE_PLAIN || (mode == Prefs.ROUTE_ENGINE && !hasEngine()) || (mode == Prefs.ROUTE_MOTION && !motion)) {
            line.color = Palette.ACCENT
            canvas.drawPath(path, line)
        } else {
            val c = colours ?: stretchColours(motion).also { colours = it }
            for (i in 1..end) {
                line.color = c[i]
                canvas.drawLine(pts[2 * i - 2], pts[2 * i - 1], pts[2 * i], pts[2 * i + 1], line)
            }
            if (at < 1f) {
                line.color = c[next]
                canvas.drawLine(pts[2 * end], pts[2 * end + 1], tipX, tipY, line)
            }
        }
        if (thumbnail) return

        // Start (green) and end (white ring).
        val r = 6 * d
        dot.color = Color.rgb(18, 19, 24)
        canvas.drawCircle(pts[0], pts[1], r + 2 * d, dot)
        dot.color = Palette.OK
        canvas.drawCircle(pts[0], pts[1], r, dot)
        if (at < 1f) {
            dot.color = Color.argb(70, 255, 255, 255)
            canvas.drawCircle(tipX, tipY, r + 3 * d, dot)
            dot.color = Color.WHITE
            canvas.drawCircle(tipX, tipY, r * 0.75f, dot)
        } else {
            val ex = pts[pts.size - 2]
            val ey = pts[pts.size - 1]
            dot.color = Color.rgb(18, 19, 24)
            canvas.drawCircle(ex, ey, r + 2 * d, dot)
            dot.color = Color.WHITE
            canvas.drawCircle(ex, ey, r, dot)
            dot.color = Color.rgb(18, 19, 24)
            canvas.drawCircle(ex, ey, r * 0.4f, dot)
        }

        // Stops of a merged trip, once the route is drawn.
        if (stops.isNotEmpty() && at >= 1f) {
            // Same flat projection as the route itself.
            val lat0 = (points.minOf { it.lat } + points.maxOf { it.lat }) / 2
            val k = Math.cos(Math.toRadians(lat0)) * 111_320.0
            val sp = FloatArray(stops.size * 2)
            for (i in stops.indices) {
                val (lat, lng) = stops[i]
                sp[2 * i] = (lng * k * s + ox).toFloat()
                sp[2 * i + 1] = (-lat * 111_320.0 * s + oy).toFloat()
            }
            if (zoomable) view.mapPoints(sp)
            for (i in stops.indices) {
                dot.color = Color.rgb(18, 19, 24)
                canvas.drawCircle(sp[2 * i], sp[2 * i + 1], r * 0.85f + 2 * d, dot)
                dot.color = Palette.WARN
                canvas.drawCircle(sp[2 * i], sp[2 * i + 1], r * 0.85f, dot)
            }
        }

        if (motion) {
            drawMotionMarks(canvas, pts, s, ox, oy)
            return
        }

        // Where the engine was hottest in the Thermals view, else the top speed.
        val hot = mode == Prefs.ROUTE_ENGINE && hasEngine()
        val f = if (hot) Route.hottest(points) else Route.fastest(points)
        if (f >= 0 && (hot || points[f].speedKmh > 0)) {
            val text = if (hot) "Max ${maxEngineC ?: points[f].engineC} °C" else "Top ${points[f].speedKmh} km/h"
            val tint = if (hot) engineColor(points[f].engineC) else SPEED_COLORS.last()
            drawMarks(canvas, listOf(Mark(pts[2 * f], pts[2 * f + 1], pop(f), tint, null, text)))
        }
    }

    /** The colour of the stretch ending at each point, for the view being shown. */
    private fun stretchColours(motion: Boolean): IntArray {
        val top = (points.maxOf { it.speedKmh }).coerceAtLeast(30)
        return IntArray(points.size) { i ->
            val p = points[i]
            when {
                motion -> leanAt(p.at)?.let { leanColor(kotlin.math.abs(it)) } ?: Palette.MUTED
                mode == Prefs.ROUTE_SPEED -> speedColor(p.speedKmh, top)
                else -> engineColor(p.engineC)
            }
        }
    }

    /** One marked place: a dot on the route and the label its line leads to. */
    private class Mark(val x: Float, val y: Float, val pop: Float, val color: Int, val letter: String?, val text: String)

    /**
     * Max L and Max R where the deepest lean each side was, and hard brakings
     * (B) and launches (A).
     */
    private fun drawMotionMarks(canvas: Canvas, pts: FloatArray, s: Double, ox: Double, oy: Double) {
        val marks = ArrayList<Mark>()
        fun lean(at: Long, text: String) {
            val i = indexAt(at)
            marks += Mark(pts[2 * i], pts[2 * i + 1], pop(i), LEAN_COLORS.last(), null, text)
        }
        leans.filter { it.second < 0 }.minByOrNull { it.second }?.let { lean(it.first, "Max L ${maxLeft.toInt()}°") }
        leans.filter { it.second > 0 }.maxByOrNull { it.second }?.let { lean(it.first, "Max R ${maxRight.toInt()}°") }

        // Only those whose place was kept, hardest first: on a very busy ride the mildest get a dot but no label.
        val events = this.events.filter { it.lat != null && it.lng != null }.sortedByDescending { kotlin.math.abs(it.g) }
        if (events.isNotEmpty()) {
            val lat0 = (points.minOf { it.lat } + points.maxOf { it.lat }) / 2
            val k = Math.cos(Math.toRadians(lat0)) * 111_320.0
            val ep = FloatArray(events.size * 2)
            events.forEachIndexed { i, e ->
                ep[2 * i] = (e.lng!! * k * s + ox).toFloat()
                ep[2 * i + 1] = (-e.lat!! * 111_320.0 * s + oy).toFloat()
            }
            if (zoomable) view.mapPoints(ep)
            events.forEachIndexed { i, e ->
                marks += Mark(
                    ep[2 * i], ep[2 * i + 1], pop(indexAt(e.at)),
                    if (e.braking) Color.rgb(255, 90, 110) else Color.rgb(52, 199, 120),
                    if (e.braking) "B" else "A", e.speedText.orEmpty(),
                )
            }
        }
        drawMarks(canvas, marks)
    }

    /**
     * Drawn like a labelled diagram: small dots on the route, labels down both
     * sides, a line from each to its dot. The ones that matter most come first.
     */
    private fun drawMarks(canvas: Canvas, all: List<Mark>) {
        // Zoomed in, only what is on the screen.
        val marks = all.filter { it.x >= 0 && it.x <= width && it.y >= 0 && it.y <= height }

        // Measured in the same font it is drawn in: some phones swap the system font in only when one is set.
        label.typeface = android.graphics.Typeface.DEFAULT
        label.textSize = 11 * d
        val edge = 6 * d
        val half = 10 * d
        val widths = marks.map { labelWidth(it) }
        val places = LabelColumns.place(
            marks.mapIndexed { i, m -> LabelColumns.Spot(m.x - edge, m.y, widths[i]) },
            width = width - 2 * edge,
            // Clear of the close button and hint in full screen, and of Expand on the card.
            top = if (zoomable) 92 * d else 4 * d,
            bottomLeft = height - (if (zoomable) 60 * d else 4 * d),
            bottomRight = height - (if (zoomable) 60 * d else 48 * d),
            step = 26 * d,
            line = 14 * d,
        )

        // All the lines first, then the dots, then the labels, so nothing is crossed out.
        leader.strokeWidth = 1.2f * d
        marks.forEachIndexed { i, m ->
            val p = places[i] ?: return@forEachIndexed
            val lx = if (p.left) edge + widths[i] else width - edge - widths[i]
            val f = m.pop.coerceAtMost(1f)
            leader.color = m.color
            leader.alpha = 200
            if (f > 0f) canvas.drawLine(m.x, m.y, m.x + (lx - m.x) * f, m.y + (p.y - m.y) * f, leader)
        }
        for (m in marks) popped(canvas, m.pop, m.x, m.y) {
            dot.color = Color.WHITE
            canvas.drawCircle(m.x, m.y, 5.5f * d, dot)
            dot.color = m.color
            canvas.drawCircle(m.x, m.y, 4 * d, dot)
        }
        marks.forEachIndexed { i, m ->
            val p = places[i] ?: return@forEachIndexed
            val left = if (p.left) edge else width - edge - widths[i]
            val box = RectF(left, p.y - half, left + widths[i], p.y + half)
            popped(canvas, m.pop, if (p.left) box.right else box.left, p.y) { drawLabel(canvas, m, box) }
        }
    }

    private fun labelWidth(m: Mark): Float {
        val text = if (m.text.isEmpty()) 0f else label.measureText(m.text) + 14 * d
        // A letter alone is a round badge.
        return if (m.letter == null) text + 2 * d else 20 * d + (if (text > 0f) text - 4 * d else 0f)
    }

    /** A dark pill filling [box]: the letter in its colour, then the text. */
    private fun drawLabel(canvas: Canvas, m: Mark, box: RectF) {
        val r = box.height() / 2
        pill.color = Color.argb(235, 11, 11, 13)
        canvas.drawRoundRect(box, r, r, pill)
        label.color = Color.WHITE
        label.textSize = 11 * d
        val base = box.centerY() + 4 * d
        var from = box.left
        if (m.letter != null) {
            dot.color = m.color
            canvas.drawCircle(box.left + r, box.centerY(), r - 2 * d, dot)
            label.typeface = android.graphics.Typeface.DEFAULT_BOLD
            canvas.drawText(m.letter, box.left + r, base, label)
            label.typeface = android.graphics.Typeface.DEFAULT
            from = box.left + 2 * r - 4 * d
        }
        if (m.text.isNotEmpty()) canvas.drawText(m.text, (from + box.right) / 2, base, label)
    }

    private fun drawGrid(canvas: Canvas) {
        grid.color = if (Palette.isLight) Color.rgb(225, 227, 233) else Color.rgb(27, 29, 36)
        val wf = width.toFloat()
        val hf = height.toFloat()
        val step = 28 * d
        var x = step / 2
        while (x < wf) { canvas.drawLine(x, 0f, x, hf, grid); x += step }
        var y = step / 2
        while (y < hf) { canvas.drawLine(0f, y, wf, y, grid); y += step }
    }

    private fun engineColor(c: Int?): Int = when {
        c == null -> Palette.MUTED
        hotC > 0 && c >= hotC -> SPEED_COLORS[3]
        warmC > 0 && c < warmC -> SPEED_COLORS[0]
        hotC > 0 && c >= hotC - 8 -> SPEED_COLORS[2]
        else -> SPEED_COLORS[1]
    }

    companion object {
        /** The whole route draws itself in this long, and each pin then takes [POP_MS] to pop up. */
        private const val DRAW_MS = 1_500f
        private const val POP_MS = 280f

        /** Slow to fast: blue, green, amber, red. Also used for the legend. */
        val SPEED_COLORS = intArrayOf(Color.rgb(63, 182, 255), Color.rgb(95, 211, 141), Color.rgb(245, 184, 74), Color.rgb(255, 107, 107))

        /** Upright to deep lean: blue, violet, pink. Also used for the legend. */
        val LEAN_COLORS = intArrayOf(Color.rgb(90, 169, 255), Color.rgb(176, 107, 255), Color.rgb(255, 79, 139))

        /** Colour for a lean of [deg] either side: upright blue, 40° and past pink. */
        fun leanColor(deg: Double): Int {
            val f = (deg / 40.0).coerceIn(0.0, 1.0).toFloat() * (LEAN_COLORS.size - 1)
            val i = f.toInt().coerceAtMost(LEAN_COLORS.size - 2)
            return blend(LEAN_COLORS[i], LEAN_COLORS[i + 1], f - i)
        }

        fun speedColor(kmh: Int, top: Int): Int {
            val f = (kmh.toFloat() / top).coerceIn(0f, 1f) * (SPEED_COLORS.size - 1)
            val i = f.toInt().coerceAtMost(SPEED_COLORS.size - 2)
            return blend(SPEED_COLORS[i], SPEED_COLORS[i + 1], f - i)
        }

        private fun blend(a: Int, b: Int, t: Float): Int = Color.rgb(
            (Color.red(a) + (Color.red(b) - Color.red(a)) * t).toInt(),
            (Color.green(a) + (Color.green(b) - Color.green(a)) * t).toInt(),
            (Color.blue(a) + (Color.blue(b) - Color.blue(a)) * t).toInt(),
        )
    }
}
