package in.zusuki.ridersim

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/**
 * Lets the test script drive Zusuki Dash Sim over adb, e.g.
 *   adb shell am broadcast -n in.zusuki.ridersim/.DashControl --es cmd speed --es value 60
 * Commands: ignition on|off, engine on|off, speed <km/h>, timex 1|10|60,
 * skip (2 h), drop, silent on|off, fuel <litres>, mark <text>.
 * The app has to be open (adb shell am start -n in.zusuki.ridersim/.MainActivity).
 * Only the shell can send these (the receiver needs the DUMP permission).
 */
class DashControl : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        val cmd = intent.getStringExtra("cmd").orEmpty()
        val value = intent.getStringExtra("value")
        val screen = MainActivity.instance
        resultData = screen?.command(cmd, value) ?: "Zusuki Dash Sim isn't open"
    }
}
