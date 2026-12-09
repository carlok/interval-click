# Changelog

All notable changes to this project are recorded here. The format follows
[Keep a Changelog](https://keepachangelog.com/en/1.1.0/), and this project adheres to
[Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [Unreleased]

## [0.1.1-beta.1] - 2026-12-09

### Fixed

- Clicks no longer stop silently after a while with the screen off: a refused audio write (audio
  server restart, Bluetooth or route change) now rebuilds the audio track and playback continues.
- If the system kills the app while clicking, the service restarts and resumes with the saved
  settings; a stop pressed by the user is never resumed.
- Restarting playback while it runs no longer leaves two audio threads.
- Auto-stop lasted minutes multiplied by the interval; it now lasts exactly the minutes set.

### Added

- Settings and About now sit behind a hamburger menu on the main screen.
- Settings: a button to the system battery settings, with a note on vendor power managers.
- Screen flash at each click (setting, on by default).
- Release workflow with signing from repository secrets, signature verification, and
  `docs/RELEASING.md`; one-time keystore generation workflow.
- Store metadata under `fastlane/metadata/android/en-US` for IzzyOnDroid and F-Droid.

### Changed

- Countdown shows whole seconds as m:ss, independent of the device locale.
- Interval presets share one row without wrapping; Stop is red while running.

## [0.1.0] - 2026-12-08

### Added

- Click playback from 1 second to 15 minutes, default 60 seconds, spaced by frames written rather
  than by a timer.
- Foreground service of type `mediaPlayback` with a partial wake lock, so playback continues with
  the screen off and the device idle.
- Notification with a Stop action, and a `MediaSession` so lock-screen and Bluetooth play/pause
  toggle playback.
- Click synthesised in code (tone shaped by a 1 ms attack and an exponential decay), normalised to
  the volume setting. No audio assets in the repository.
- Optional double click, 120 ms apart, dropped automatically when the interval is too short to fit
  both without overlapping the next period.
- Pitch (200–4000 Hz) and volume (0–100 %) controls.
- Optional auto-stop in minutes, exact because it is counted in frames.
- Main screen with a large countdown derived from frames written, Start/Stop, interval presets
  (10 s, 30 s, 1 min, 5 min, 10 min), and the pitch, volume, double-click and auto-stop controls.
- Separate Settings screen with the same controls and **Reset to defaults**.
- All settings persisted with DataStore and restored on launch; the UI reflects the service state
  when reopened.
- About screen: version, version code, build date, commit hash, copyright, licence, links to the
  site, profile, source and issue tracker, a privacy statement, and the third-party library list.
- Material 3 with dynamic colour on Android 12+ and a system-following light/dark theme.
- Unit tests for click synthesis (length, peak, decay, silence between clicks, double-click offset)
  and for interval and auto-stop frame arithmetic.
- CI on GitHub Actions: JDK 17, unit tests, lint, debug APK, a permission check that fails the build
  if `INTERNET` appears, and the APK uploaded as an artifact.

[Unreleased]: https://github.com/carlok/interval-click/compare/v0.1.1-beta.1...HEAD
[0.1.1-beta.1]: https://github.com/carlok/interval-click/compare/v0.1.0...v0.1.1-beta.1
[0.1.0]: https://github.com/carlok/interval-click/releases/tag/v0.1.0
