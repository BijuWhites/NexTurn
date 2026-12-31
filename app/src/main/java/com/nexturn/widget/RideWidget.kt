package com.nexturn.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.os.Build
import android.os.Bundle
import android.util.SizeF
import android.widget.RemoteViews
import com.nexturn.R
import com.nexturn.ble.ClusterLink
import com.nexturn.fuel.FuelStore
import com.nexturn.service.DashService
import com.nexturn.ui.MainActivity
import com.nexturn.util.Prefs

/**
 * 4×2 home screen widget: the dash's current speed (while the link is up),
 * the fuel (or battery) level with its bars, and the engine temperature.
 * Tapping it opens the app on the Ride tab.
 *
 * It never refreshes on a timer. The app pushes an update when something it
 * shows has actually changed, so it costs nothing while the bike is parked.
 */
class RideWidget : AppWidgetProvider() {

    override fun onUpdate(ctx: Context, manager: AppWidgetManager, ids: IntArray) {
        last = null
        push(ctx, manager, ids)
    }

    companion object {
        /** What the widget shows right now, so repeated calls cost nothing. */
        @Volatile private var last: String? = null

        private val BARS = intArrayOf(R.id.bar1, R.id.bar2, R.id.bar3, R.id.bar4, R.id.bar5, R.id.bar6)

        /** Call whenever the bike, the fuel gauge, the link or the theme may have changed. */
        fun refresh(ctx: Context) {
            try {
                val manager = AppWidgetManager.getInstance(ctx) ?: return
                val ids = manager.getAppWidgetIds(ComponentName(ctx, RideWidget::class.java))
                if (ids.isEmpty()) return
                push(ctx, manager, ids)
            } catch (_: Exception) {
            }
        }

        private fun push(ctx: Context, manager: AppWidgetManager, ids: IntArray) {
            val prefs = Prefs(ctx)
            val data = DashService.liveBike ?: prefs.lastBike
            val connected = DashService.linkState == ClusterLink.State.READY
            val bars = data?.fuelBars
            val battery = if (bars == null) data?.batteryPercent else null
            val range = if (bars != null) data?.let { FuelStore.range(ctx, it.odoKm) } else null
            val temp = data?.engineTempC
            val colors = Colors.of(ctx, prefs.theme)

            // The speed is a live reading: while the link is down it shows nothing, not a stale number.
            val speed = if (connected) data?.speedKmh else null

            fun build(): RemoteViews {
                val v = RemoteViews(ctx.packageName, R.layout.widget_ride)
                v.setInt(R.id.widget_bg, "setColorFilter", colors.bg)
                v.setInt(R.id.widget_dot, "setColorFilter", if (connected) colors.ok else colors.track)

                v.setTextViewText(R.id.widget_speed, speed?.toString() ?: "--")
                v.setTextColor(R.id.widget_speed, if (speed != null) colors.text else colors.muted)

                val batteryMode = battery != null
                v.setImageViewResource(R.id.widget_fuel_icon, if (batteryMode) R.drawable.ic_battery else R.drawable.ic_fuel)
                v.setInt(R.id.widget_fuel_icon, "setColorFilter", if (data == null) colors.muted else colors.text)
                v.setTextViewText(R.id.widget_range, when {
                    batteryMode -> "Battery $battery %"
                    range != null -> "≈ ${range.km} km"
                    else -> ""
                })
                v.setTextColor(R.id.widget_range, colors.muted)
                v.setViewVisibility(R.id.widget_bars, if (batteryMode) android.view.View.GONE else android.view.View.VISIBLE)
                val low = (bars != null && bars <= 1) || (battery != null && battery <= 15)
                val fill = if (low) colors.warn else colors.ok
                BARS.forEachIndexed { i, id ->
                    v.setInt(id, "setColorFilter", if (bars != null && i < bars) fill else colors.track)
                }

                val hasTemp = temp != null
                v.setViewVisibility(R.id.widget_temp_block, if (hasTemp) android.view.View.VISIBLE else android.view.View.GONE)
                v.setInt(R.id.widget_temp_icon, "setColorFilter", if (hasTemp) colors.text else colors.muted)
                v.setTextViewText(R.id.widget_temp, if (hasTemp) temp.toString() else "--")
                v.setTextColor(R.id.widget_temp, if (hasTemp) colors.text else colors.muted)

                val label = buildString {
                    append("NexTurn. ")
                    append(if (speed != null) "Speed $speed km/h, " else "")
                    append(when {
                        batteryMode -> "Battery $battery percent, "
                        range != null -> "About ${range.km} km of fuel left, "
                        else -> "Fuel not read yet, "
                    })
                    if (hasTemp) append("engine $temp degrees, ")
                    append(if (connected) "bike connected" else "bike not connected")
                    append(". Opens the Ride tab")
                }
                v.setContentDescription(R.id.widget_root, label)

                // The shortcut the spec asks for: straight into the Ride tab, not just the app.
                val open = Intent(ctx, MainActivity::class.java)
                    .putExtra(MainActivity.EXTRA_OPEN_RIDE, true)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                v.setOnClickPendingIntent(
                    R.id.widget_root,
                    PendingIntent.getActivity(ctx, 41, open, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE),
                )
                return v
            }

            val key = listOf(speed, battery, bars, temp, range?.km, connected, colors.bg).joinToString("|")
            if (key == last) return
            last = key

            for (id in ids) {
                manager.updateAppWidget(id, fit(ctx, manager.getAppWidgetOptions(id)) { build() })
            }
        }

        /**
         * The launcher's 4×2 slot is rarely exactly the card's aspect ratio,
         * so it is padded to a 4:2 centred in whatever space it gets.
         * On Android 12+ the launcher lists each exact size; older ones give a
         * range, of which portrait uses the min width and max height.
         */
        private fun fit(ctx: Context, options: Bundle, build: () -> RemoteViews): RemoteViews {
            val density = ctx.resources.displayMetrics.density
            fun pad(v: RemoteViews, wDp: Float, hDp: Float): RemoteViews {
                if (wDp <= 0f || hDp <= 0f) return v
                // A 4×2 cell is four times a square's width for two of its height: 4:2 in dp.
                val side = minOf(wDp / 2f, hDp)
                val x = ((wDp - 2 * side) / 2f * density).toInt()
                val y = ((hDp - side) / 2f * density).toInt()
                v.setViewPadding(R.id.widget_root, x, y, x, y)
                return v
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                @Suppress("DEPRECATION")
                val sizes = options.getParcelableArrayList<SizeF>(AppWidgetManager.OPTION_APPWIDGET_SIZES)
                if (!sizes.isNullOrEmpty()) {
                    return RemoteViews(sizes.associateWith { pad(build(), it.width, it.height) })
                }
            }
            val w = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH).toFloat()
            val h = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT).toFloat()
            return pad(build(), w, h)
        }
    }

    /** The widget's own colours, matching the app's theme without touching the app's palette. */
    private data class Colors(val bg: Int, val text: Int, val muted: Int, val track: Int, val ok: Int, val warn: Int) {
        companion object {
            fun of(ctx: Context, theme: Int): Colors {
                val night = (ctx.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
                return when {
                    theme == Prefs.THEME_LIGHT || (theme == Prefs.THEME_SYSTEM && !night) -> Colors(
                        bg = 0xFFFFFFFF.toInt(), text = 0xFF0E1422.toInt(), muted = 0xFF667085.toInt(),
                        track = 0xFFE3E6EE.toInt(), ok = 0xFF16884A.toInt(), warn = 0xFF8F5D00.toInt(),
                    )
                    theme == Prefs.THEME_AMOLED -> Colors(
                        bg = 0xFF000000.toInt(), text = 0xFFF2F4F8.toInt(), muted = 0xFF7C8496.toInt(),
                        track = 0xFF22242B.toInt(), ok = 0xFF4ADE9A.toInt(), warn = 0xFFFFC966.toInt(),
                    )
                    else -> Colors(
                        bg = 0xFF141821.toInt(), text = 0xFFEEF2F8.toInt(), muted = 0xFF8792A6.toInt(),
                        track = 0xFF2A2F3B.toInt(), ok = 0xFF4ADE9A.toInt(), warn = 0xFFFFC966.toInt(),
                    )
                }
            }
        }
    }
}
