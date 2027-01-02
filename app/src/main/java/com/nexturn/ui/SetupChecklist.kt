package com.nexturn.ui

import android.view.View
import android.widget.LinearLayout
import com.nexturn.protocol.ClusterModels
import com.nexturn.service.Wake
import com.nexturn.util.Places
import com.nexturn.util.Prefs

/**
 * Everything the app needs to work, and the extras that make it better, each
 * with whether it is in place and a one-tap way to fix it.
 */
object SetupChecklist {

    class Item(
        val title: String,
        val detail: String,
        val ok: Boolean,
        val needed: Boolean,
        val fixLabel: String,
        /** Only in the NexTurn Sim test build: shown in its own Test Build section. */
        val test: Boolean = false,
        val fix: () -> Unit,
    )

    /** Extra checks the NexTurn Sim test build adds; null in the real app. */
    @Volatile var testChecks: ((MainActivity) -> List<Item>)? = null

    fun items(host: MainActivity, onWake: () -> Unit): List<Item> {
        val prefs = Prefs(host)
        val bike = prefs.clusterName
        return testChecks?.invoke(host).orEmpty() + listOfNotNull(
            Item(
                "Bluetooth", if (host.bluetoothOn()) "On" else "Off, so the dash can't connect",
                host.bluetoothOn(), true, "Turn On",
            ) { host.turnOnBluetooth() },
            Item(
                "Nearby Devices", if (host.hasBlePermissions()) "Allowed, to talk to the dash" else "Needed to talk to the dash",
                host.hasBlePermissions(), true, "Allow",
            ) { host.requestBlePermissions() },
            Item(
                "Notification Access", "To read Google Maps, calls and messages. Other apps are ignored.",
                host.hasListenerAccess(), true, "Allow",
            ) { host.openListenerSettings() },
            Item(
                "Battery Unrestricted",
                when {
                    host.batteryUnrestricted() -> "Android won't stop the app mid-ride"
                    host.batteryNeedsAppInfo() -> "Turned off again. App Info › Battery › Allow background activity"
                    else -> "Android may stop the app mid-ride"
                },
                host.batteryUnrestricted(), true,
                if (host.batteryNeedsAppInfo()) "Battery Settings" else "Fix",
            ) { if (host.batteryNeedsAppInfo()) host.openBatterySettings() else host.askBatteryUnrestricted() },
            Item(
                "Bike Paired", bike?.let { ClusterModels.fromBleName(it).displayName } ?: "No bike chosen yet",
                prefs.clusterAddress != null, true, "Set Up",
            ) { host.showSetup() },
            // Shown only while the other app is on the phone; once it is gone the row goes too.
            if (host.rideConnectInstalled()) Item(
                "Remove Ride Connect",
                "It can take the dash away mid-ride",
                false, true, "Uninstall",
            ) { host.uninstallRideConnect() } else null,
            if (host.zukiNavInstalled()) Item(
                "Remove Zuki Nav",
                "The original app is still installed: it also talks to the dash",
                false, true, "Uninstall",
            ) { host.uninstallZukiNav() } else null,
            Item(
                "Notifications", "Reminders, refills and the ride notification",
                host.hasNotificationPermission(), false, "Allow",
            ) { host.requestNotificationPermission() },
            Item(
                "Contacts",
                if (host.hasContactsPermission()) "Your saved names show for callers"
                else "Not allowed: callers may show their SIM's registered name instead of your saved name",
                host.hasContactsPermission(), false, "Allow",
            ) { host.requestContactsPermission() },
            Item(
                "Location All The Time", "For trip places, routes and the parked spot",
                Places.hasPermission(host), false, "Allow",
            ) { host.requestTripLocation { host.refreshScreen() } },
            if (Wake.supported(host)) {
                Item(
                    "Wake On Ignition", "Nothing runs while you're parked",
                    Wake.isSetUp(host), false, "Set Up", fix = onWake,
                )
            } else {
                null
            },
        )
    }

    /** The needed items that are not in place. */
    fun problems(host: MainActivity): List<Item> = items(host) {}.filter { it.needed && !it.ok }

    /** The Setup Checklist page; it refreshes each time it is shown, e.g. back from Android's settings. */
    fun page(host: MainActivity, onWake: () -> Unit): SettingsPage {
        val ui = host.ui
        val test = ui.listCard()
        val needed = ui.listCard()
        val optional = ui.listCard()
        val testCount = ui.text("", 11f, Palette.OK, Ui.Weight.BOLD).apply { letterSpacing = 0.08f }
        val neededCount = ui.text("", 11f, Palette.OK, Ui.Weight.BOLD).apply { letterSpacing = 0.08f }
        val optionalCount = ui.text("", 11f, Palette.ACCENT_SOFT, Ui.Weight.BOLD).apply { letterSpacing = 0.08f }
        fun fill() {
            test.removeAllViews()
            needed.removeAllViews()
            optional.removeAllViews()
            val all = items(host, onWake)
            val testToFix = all.count { it.test && !it.ok }
            testCount.text = if (testToFix == 0) "All Done" else "$testToFix To Fix"
            testCount.setTextColor(if (testToFix == 0) Palette.OK else Palette.WARN)
            val toFix = all.count { it.needed && !it.test && !it.ok }
            neededCount.text = if (toFix == 0) "All Done" else "$toFix To Fix"
            neededCount.setTextColor(if (toFix == 0) Palette.OK else Palette.WARN)
            val left = all.count { !it.needed && !it.ok }
            optionalCount.text = if (left == 0) "All Done" else "$left Left"
            optionalCount.setTextColor(if (left == 0) Palette.OK else Palette.ACCENT_SOFT)
            for (item in all) {
                val trailing: View = if (item.ok) {
                    ui.text("✓", 16f, Palette.OK, Ui.Weight.BOLD)
                } else {
                    ui.button(item.fixLabel, if (item.needed) Ui.Btn.PRIMARY else Ui.Btn.SECONDARY, 36) { item.fix() }.apply {
                        textSize = 13f
                        setPadding(ui.dp(14), 0, ui.dp(14), 0)
                    }
                }
                val row = ui.row(item.title, item.detail, trailing)
                (if (item.test) test else if (item.needed) needed else optional).addView(
                    row,
                    LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT),
                )
            }
        }
        fill()
        return SettingsPage(
            host, "Setup Checklist",
            (if (testChecks != null) listOf(header(host, "Test Build", testCount), test) else emptyList<View>()) + listOf(
                header(host, "Needed", neededCount),
                needed,
                header(host, "Optional", optionalCount),
                optional,
            ),
            showHook = { fill() },
        )
    }

    /** Section label with its count on the right, e.g. Optional ... 2 Left. */
    private fun header(host: MainActivity, label: String, count: View): View {
        val ui = host.ui
        return LinearLayout(ui.ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            addView(
                ui.caption(label),
                LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f),
            )
            addView(count)
        }
    }
}
