# Manual testing

The unit tests cover everything that can be checked without a device: frame arithmetic, click
synthesis, double-click offsets, auto-stop boundaries. What they cannot cover is whether Android
actually keeps the audio alive for half an hour with the screen off, which is the entire point of the
app. That list is below.

Record the device, the Android version and the vendor skin with each run — the failures here are
almost always power management, and power management is vendor-specific.

## 1. The core promise: 30 minutes with the screen off

1. Set the interval to 30 s, pitch to about 1000 Hz, volume to about 70 %, double click off.
2. Press Start, confirm the notification appears with a Stop action.
3. Press the power button to turn the screen off. Leave the device on a table, not charging, no
   other audio playing.
4. Do not touch it for **30 minutes**. Listen.

**Pass:** 60 clicks, evenly spaced, nothing missing at the start or end, and the countdown is
correct when you wake the device.
**Fail:** clicks stop — note how long it lasted. That is the device's idle policy, and the fix is
usually the battery allowlist described in the README, not code.

## 2. Long interval, short patience

1. Set the interval to 15 minutes, auto-stop to 16 minutes.
2. Start, screen off, wait 16 minutes.

**Pass:** one click near the start, one at 15 minutes, then playback stops and the notification
disappears.
**Fail:** the second click is missing (a timer-based implementation would drift or be killed), or
playback continues past auto-stop.

## 3. Bluetooth, on and off

1. Pair a Bluetooth headset or speaker. Start playback with the screen off.
2. Press play/pause on the headset.

**Pass:** the first press stops the click, the second starts it again, with the same settings.
3. Disconnect the headset mid-run.

**Pass:** playback continues on the phone speaker (no audio focus is requested, so no routing
surprise should occur), or the click continues where it was if the route changes.
4. Reconnect and press play/pause again.

**Fail:** a press does nothing, or playback starts with wrong settings — note whether the app was in
memory when you pressed it.

## 4. Notification permission denied

1. Deny the notification permission (fresh install, deny the prompt; or revoke it in Settings).
2. Press Start.

**Pass:** either playback fails loudly and visibly with an explanation, or it runs and the lock
screen shows the media session. What must **not** happen is silent success: an invisible foreground
service that the user cannot stop from the shade.
3. Try Stop from the app.

**Fail:** playback cannot be stopped from anywhere.

## 5. Battery optimisation

1. Ensure the app is **not** in the battery allowlist (Settings → Apps → Interval Click → Battery →
   Optimised).
2. Run the 30-minute screen-off test from step 1.

**Expected:** on most stock Android this now passes with a foreground service. On aggressive vendor
skins it may not. Record which — the README's advice depends on it.
3. Add the app to the allowlist and repeat. **Pass:** it survives either way, or survives only after
   the allowlist, on that device.

## 6. Screen-off, then interact

1. Start playback, turn the screen off for 5 minutes.
2. Wake the device and open the app.

**Pass:** the UI shows running with the countdown at the right point, not a stopped state that
requires pressing Start again.
3. Change the interval while playing.

**Pass:** the change is saved but does not alter the run already in progress; the next Start uses it.

## 7. Settings persistence and reset

1. Change interval, pitch, volume, double click and auto-stop.
2. Force-stop the app from Android settings, reopen it.
3. **Pass:** every value is as you left it.
4. Press **Reset to defaults**.
5. **Pass:** interval 60 s, pitch 1000 Hz, volume 80 %, double click off, auto-stop 0 (no limit).

## 8. The build cannot reach the network

1. Install the APK from CI.
2. In Settings → Apps → Interval Click → Permissions, or with `aapt2 dump permissions`, list the
   permissions.

**Pass:** `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_MEDIA_PLAYBACK`, `POST_NOTIFICATIONS`,
`WAKE_LOCK`. No `INTERNET`, no `ACCESS_NETWORK_STATE`. This is also enforced in CI.
