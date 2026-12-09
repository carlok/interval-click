# Interval Click

A loud click every N seconds — from 1 second to 15 minutes — for hours, with the screen off.

It is a metronome for things that are not music: pacing a workout interval, keeping a rhythm while
practising, timing a rest between sets, staying awake during a long drive, reminding yourself every
few minutes that time is passing. Android's own timers either need the screen on, get killed in the
background, or drift over an hour. This one counts audio frames instead of milliseconds, so the
spacing is exact and stays exact.

## What it does

- Click every 1 s to 15 min, default 60 s.
- Screen off, device idle: playback continues under a foreground service with a partial wake lock.
- Optional **double click** (two clicks 120 ms apart) so an interval boundary is unmistakable.
- Pitch and volume controls; the click is synthesised in code, there is no audio asset in the repo.
- Auto-stop after a number of minutes, exact because it is counted in frames, not minutes.
- Start and stop from the notification, the lock screen, or a Bluetooth headset's play/pause button.
- Material 3 with dynamic colour on Android 12+, following the system light/dark setting.
- Everything you set is saved and restored; **Reset to defaults** puts it all back.

## Install

There is no Play Store listing. Install the APK from
[Releases](https://github.com/carlok/interval-click/releases/latest):

1. Download `interval-click-v<version>.apk` on the device. The release notes list the signing
   certificate's SHA-256 fingerprint and the APK's checksum if you want to verify them.
2. Open it. Android will ask whether to allow installing from this source — allow it for the browser
   or file manager you used, and nothing else.
3. The app asks for notification permission once. Grant it: a foreground service without a visible
   notification is a service Android may show as invisible but running, which is worse than a line
   in the shade with a Stop button.

Android 8.0 (API 26) or newer. There is no Google Play Services requirement of any kind.

### Keeping it running

Android's battery optimisation will eventually stop any app it decides is idle. If your device kills
the click after a while, add Interval Click to the battery-optimisation allowlist
(Settings → Apps → Interval Click → Battery → Unrestricted). On Xiaomi, Huawei, Samsung and OnePlus
devices, also disable the vendor's own "app sleep"/"deep sleep" restriction for the app. This is the
one setup step that the app cannot do for you.

## Privacy

Short version: nothing is collected and nothing is sent, because the app cannot reach the network.

- **No `INTERNET` permission.** Not "we do not send your data" — the app has no network capability at
  all. CI fails the build if the permission ever appears (see `scripts/check_permissions.py`).
- No analytics, no crash reporting, no advertising, no Play Services, no Firebase.
- Settings are stored in the app's private storage via DataStore, and are included in Android's own
  backup if you have that enabled. Nothing else is written.
- The About screen's links open your browser through `ACTION_VIEW`; the app never loads a web page.

## How it is built

Every commit is built on GitHub Actions from a public repository, with no local build step: JDK 17,
Gradle 9.9.3 provisioned by `gradle/actions/setup-gradle`, unit tests, lint, then `assembleDebug`.
The debug APK from each run is attached to the run as an artifact.

Releases are built by the **Release** workflow: it signs with a key that exists only in repository
secrets, verifies the signature and the permission list, and publishes the APK with its checksum
(see [docs/RELEASING.md](docs/RELEASING.md)). The release build is minified with R8 and
resource-shrunk. Versions are pinned in
`gradle/libs.versions.toml` with the compatibility constraints written next to them, and third-party
actions in CI are pinned to release-tag commit SHAs.

```
gradle testDebugUnitTest   # unit tests: click synthesis, frame arithmetic
gradle lintDebug           # lint
gradle assembleDebug       # APK at app/build/outputs/apk/debug/app-debug.apk
python3 scripts/check_permissions.py   # fails if the APK asks for INTERNET
```

## Licence

GPL-3.0-or-later. See [LICENSE](LICENSE).
