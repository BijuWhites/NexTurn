# NexTurn — Feature List

NexTurn is a free, open-source Android app (MIT) that connects your phone to the
Suzuki Ride Connect dash over Bluetooth and turns it into a real bike computer:
Google Maps directions, calls and messages on the dash, fuel and range
tracking, service and document reminders, and a trip log with maps.

> Unofficial project — not affiliated with Suzuki or Google.

---

## Dashboard

- **Ride tab** — current range-left gauge, fuel (or battery) bars, connection
  status, date/time, and your rider avatar (initials, an icon, or a photo you
  pick).
- **Parked / last stopped card** — where you last stopped, when, and an
  "Open In Maps" shortcut; the ride keeps recording while you ride.
- **Low-range warning** — a dismissible amber card when estimated range drops
  below your limit; tap it to open the Fuel tab.
- **Engine-hot warning** — card when engine temperature hits your warning limit.
- **Connection banner** — explains and fixes the two common connect blockers:
  the dash bonded in Android Bluetooth settings (tap opens the right place),
  and a dash connected to another phone.
- **Setup checklist** — "Set Up NexTurn" walks through every permission and
  battery setting the app needs; each item links straight to the Android
  screen it configures.

## Dash connectivity

- Pairs and talks to the **Suzuki Ride Connect dash** over Bluetooth LE
  (Suzuki's cluster protocol).
- **Connect Automatically** — the dash companion wakes the link on ignition and
  after a phone restart.
- **Wake On Ignition** — the app sleeps while parked and wakes at switch-on, so
  it costs nothing in the background.
- A home-screen **Quick tile** (Dash tile) and an in-app **Dash Test** screen
  to verify arrows, calls and messages on the dash without riding.

## Google Maps on the dash

- Full turn-by-turn directions rendered as **dash icons**: turns, U-turns and
  roundabouts — with left-hand/right-hand traffic settings.
- **Turn countdowns** and remaining distance so you know when the next move is.
- **Speed alerts** — dash warning when you pass a speed limit you set.
- **Startup animation and greeting** — arrow spin after the welcome screen,
  and your own text on the dash at switch-on.

## Calls on the dash

- **Incoming calls** — caller name on the dash while you ride; accept or
  decline without touching the phone.
- **Missed calls** — summary after a call, including **missed while parked**.
- **Reject unknown callers** — decline numbers not in your contacts (anti-spam).
- **Allow repeat callers** — a second call within 5 minutes rings through.
- **Show "REJECTED" on the dash** from the message screen.
- **Saved contacts only** mode — unsaved numbers stay on the phone.

## Messages on the dash

- **New WhatsApp and SMS alerts** shown on the dash (envelope + sender).
- **Unread-while-parked** — a tally of what arrived while the bike was off,
  shown on your next ride; older items expire automatically.
- **Skip business SMS** — bank, OTP and promotional SMS stay off the dash.
- **Auto-reply while riding** — NexTurn answers WhatsApp chats for you with a
  "I'm riding" style reply.

## Fuel (petrol models)

- **Tank size & reserve** — set your tank capacity and the reserve that lights
  the blinking last bar.
- **Refill log** — litres and amount after each fill; cost per km and average
  **km/l (mileage)** come out of it.
- **Range estimate** — the Ride tab gauge shows ~km left from the live
  fuel/battery reading plus your economy.
- **Low range warning** — configurable km threshold on the Ride tab.
- **Electric models** — battery-charge mode instead of fuel (e.g. Avenis).

## Engine thermals

- **Warm-up temperature** — the °C at which the engine counts as warmed.
- **Heat warning** — the °C at which the engine counts as hot (Ride-tab card).
- **Dash alerts** — "WARMED UP" once per ride and "ENGINE HOT" when you cross
  your limits.

## Motion (beta)

- **Lean angle & G-force** — cornering lean, hard braking and hard
  acceleration detected from gyro + GPS, with a per-trip health panel
  ("How it's doing").
- **Raw readings log** — opt-in diagnostic file of sensor and GPS samples for
  testing.

## Service & papers

- **Service reminders** — chain, oil, periodic service and your own jobs, with
  notifications.
- **Papers** — PUC, insurance and licence expiry with reminder notifications
  and a "due soon" view.

## Trips

- **Records every ride** — start/stop, distance, time, fuel used, start and
  end places.
- **Route on a map** — each trip drawn as a map image you can open and share.
- **Trip detail screen** — everything about one ride plus its map and share
  card (an image with your stats you can post anywhere).
- **Monthly & yearly recap** — generated images of your best/biggest rides.
- **Ride summary notification** — optional, dismissible, when a ride is saved.
- **Stops screen** — where and when you stopped along a route.

## Settings

- **Rider** — your name (shown on the dash), avatar, and **Change Bike /
  re-pair** flow.
- **Appearance** — light/dark/system (incl. AMOLED black) plus six colour
  themes (Original, Red+Teal, Amber+Slate, Emerald+Lime, Cyan+White,
  Rose+Indigo) with a live preview and a 3-dot swatch row.
- **Bike tab** — Thermals, Fuel, Motion and Service sections (each with its
  own settings, including a model picker).
- **Troubleshooting** — dash test, view/share the app log, and the support
  WhatsApp group.
- **Backup & restore** — everything in one zip; optional automatic backup
  after every trip.
- **Updates** — check for new versions in-app (manual or once a day) and
  install the APK without leaving the app; install failures are explained in
  plain words (Play Protect, storage, signing conflicts, …).
- **Settings search** — find any option by keyword; results deep-link to the
  right screen.
- **First-run coach marks** — short tips on the Ride tab, skippable.

## Home screen

- **4×2 Ride widget** — live speed (while the link is up), fuel/battery
  level with bars, and engine temperature; tap opens the app on the Ride tab.
  It only refreshes when data actually changes — zero cost while parked.

## About & support

- In-app **UPI support card** (9895990272@pz — Pay / Copy buttons).
- **Support WhatsApp group**, **source code** and **bug report** links.
- Fork credit — built as Zuki Nav by th4rv4, carried forward as NexTurn by
  bijuwhites.

---

*Last updated: 2027-01-01 · reflects v1.0.17 of the app.*
