# GoLive Alarm

An Android alarm app that rings loud until you press Stop. Two ways to ring:

1. **Time alarm** — pick a time, it rings every day at that time.
2. **Live alert** — save a channel on a live platform (Kick today), and the
   phone rings the moment that channel goes live.

The alarm plays at full volume by default, or at whatever volume you set
with the in app slider. It keeps ringing, with vibration, until you touch
and press **STOP**. It does not stop by itself, and it does not snooze.

## Requirements

- Android 10 or newer (minSdk 29, targetSdk 34)
- Android Studio, or a JDK 17 plus the Android SDK (see Setup below)

## Features

- Daily time alarm with exact alarm scheduling, rescheduled after reboot
- Live channel alerts: save a channel name or link once, the app checks
  every 2 minutes in the foreground and every 15 minutes as a backup, and
  rings once per new live stream (never twice for the same stream, never
  on a bad channel name or a network error)
- Volume slider from 0 to 100 percent, default 100 percent (full volume),
  plus a Full volume quick button. The alarm stream volume is set when
  ringing starts and your previous volume is restored when you press Stop.
- Full screen ringing screen that shows over the lock screen, with a big
  STOP button, vibration, and a wake lock
- Test Ring button to try the volume and the Stop button any time
- Pluggable live platforms: everything platform specific lives behind the
  `LivePlatform` interface (`parseChannel`, `channelUrl`, `parseResponse`,
  `shouldRing`). Kick is the first implementation. Twitch, YouTube or any
  other platform can be added later with one new platform class plus one
  registry entry, with no change to the alarm, ringing or volume code.
  The UI already has a platform selector; only Kick is enabled today and
  the others are marked as coming soon.

## Install (from the APK)

1. Build or download `app-debug.apk` (see Build below).
2. On the phone, allow installs from unknown sources for the app you use
   to open the APK (for example Chrome or Files): Settings, then Apps,
   then Special app access, then Install unknown apps.
3. Open the APK and install it.
4. Open GoLive Alarm and grant what it asks for:
   - **Alarms and reminders** (exact alarm), so the time alarm rings on time
   - **Notifications**, so the ringing screen and the live check can show
   - **Battery optimisation exemption** (Allow background use / Unrestricted),
     so the phone does not kill the live check in the background
5. Try it: tap **Test ring**, then press **STOP**. Then set a time alarm
   1 minute ahead, and save a Kick channel such as `chinnzz`.

## Setup (build from source)

1. Install JDK 17 and the Android SDK with platform 34 and build tools
   34.0.0. Set `ANDROID_HOME` to the SDK folder, or create a
   `local.properties` file in the project root with one line:
   `sdk.dir=/path/to/Android/Sdk`
2. Build the debug APK:
   `./gradlew assembleDebug`
3. Run the unit tests:
   `./gradlew testDebugUnitTest`
4. The APK lands at `app/build/outputs/apk/debug/app-debug.apk`.

If the machine sits behind a proxy, Gradle needs the proxy in
`gradle.properties` (`systemProp.http.proxyHost` and friends) and the
proxy CA in the JVM trust store, or the dependency downloads will fail.

## Tests

Unit tests live in `app/src/test` and cover, with no mocks of the real
logic:

- Kick channel parsing: plain name, full link with or without https, www
  and trailing slash, empty and invalid input
- Live detection: livestream present means live, null means offline,
  404 means invalid channel (no ring), network error means no ring,
  same stream id twice rings only once, offline then live again rings again
- Platform abstraction: Kick works through the `LivePlatform` interface,
  unknown platforms resolve to null and never ring
- Volume: 0, 50 and 100 percent map correctly onto the alarm stream
  volume, default is 100 percent
- Time alarm: a time ahead today rings today, a time already passed
  rings tomorrow, never in the past
- Ring until Stop: Stop ends ringing and restores the previous volume,
  and no auto stop path exists

Run them with `./gradlew testDebugUnitTest`. The APK is only delivered
with all tests green.

## Play Store notes

- Package name: `com.golivealarm.app`
- App name: GoLive Alarm
- The app asks for exact alarm permission (`SCHEDULE_EXACT_ALARM`) for
  the daily time alarm. The Play Store declaration for exact alarms
  should state that the app is an alarm clock: the permission is core
  to the time alarm feature.
- The live check runs a foreground service with a visible notification
  while it watches a channel, plus a WorkManager backup check about
  every 15 minutes.
- Kick live checks use the public Kick channel endpoint
  (`https://kick.com/api/v2/channels/{slug}`). That endpoint is not a
  documented public API and may change; the app treats any unexpected
  answer as "do not ring", so a change can never cause a false alarm.
- Some phone makers stop background apps aggressively. The in app
  battery optimisation step matters on those phones; without it the
  live check may be delayed or stopped.

## Project layout

- `app/src/main/java/com/golivealarm/app/` — screens, alarm scheduling,
  ringing service, live polling service and worker, preferences
- `app/src/main/java/com/golivealarm/app/logic/` — pure logic with no
  Android dependencies, so it is unit tested on the JVM:
  `LivePlatform` (interface, Kick implementation, registry),
  `KickLiveParser`, `KickSlugParser`, `AlarmTime`, `VolumeMapper`,
  `RingSession`
- `app/src/test/` — unit tests for the logic above

## License

No license file is included yet. The author can add one before the
first public release.
