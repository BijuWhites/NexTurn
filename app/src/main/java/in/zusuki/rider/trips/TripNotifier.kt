package in.zusuki.rider.trips

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import in.zusuki.rider.R
import in.zusuki.rider.ui.MainActivity
import in.zusuki.rider.util.Prefs

/**
 * Posts a dismissible summary notification when a ride is saved, so the
 * rider sees the stats without unlocking the phone.
 */
object TripNotifier {

    private const val CHANNEL = "ride_summary"
    private const val NOTIF_ID = 23

    fun notifyRideSaved(ctx: Context, trip: Trip) {
        if (!Prefs(ctx).rideSummaryNotif) return
        val nm = ctx.getSystemService(NotificationManager::class.java) ?: return
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL, "Ride Summary", NotificationManager.IMPORTANCE_DEFAULT),
        )
        val open = PendingIntent.getActivity(
            ctx, 3,
            Intent(ctx, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val dist = String.format(java.util.Locale.US, "%.1f km", trip.distanceKm)
        val mins = trip.movingSeconds / 60
        val text = "Dist $dist · Time ${mins}m · Top ${trip.topSpeedKmh} km/h" +
            (trip.maxEngineC?.let { " · Max ${it}°C" } ?: "")
        val n = Notification.Builder(ctx, CHANNEL)
            .setSmallIcon(R.drawable.ic_stat_nav)
            .setContentTitle("Ride Saved")
            .setContentText(text)
            .setStyle(Notification.BigTextStyle().bigText(text))
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()
        try {
            nm.notify(NOTIF_ID, n)
        } catch (_: SecurityException) {
        }
    }
}
