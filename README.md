# Gravel

An account-free, open-source connection app for Pebble watches.

Gravel owns the Bluetooth connection to your Pebble and exposes the standard **PebbleKit2**
interface, so apps like [Wristotle](https://codeberg.org/wristotle/wristotle-companion) ride it
unchanged — no sign-in, no cloud, no proprietary companion required. It's the same role
microPebble and the Core Devices app play, built as a minimal FOSS alternative.

> *Gravel* is the layer of small stones that quietly makes a path walkable. That's the job: stay
> underfoot, out of the way, and keep your watch connected.

## What it does

Everything a Pebble companion normally needs, with no account and no cloud of its own:

- **Connection**: pairs over BLE, stays connected from a foreground service, reconnects after
  reboots, and exposes the PebbleKit2 server so other Pebble apps ride the same link.
- **Notifications**: per-app and per-channel control, quick replies, per-app mute rules
  (text or regex), contact mute/priority, progress-bar filtering, Do Not Disturb.
- **Calls, calendar, music, weather**: call alerts and answer/decline, timeline events with
  reminders, music control, and a keyless Open-Meteo forecast for the watch's Weather app.
- **Health**: steps, sleep and heart rate synced from the watch, with the profile the watch
  uses for its estimates.
- **Apps**: browse and install from the public Core Devices and Rebble store feeds, sideload
  `.pbw` files, reorder, check for updates, export and restore the app list.
- **Watch**: all synced watch settings, custom vibration patterns, language packs, and firmware
  updates straight from the PebbleOS releases on GitHub (or a `.pbz` you provide).
- **Dictation** through whichever speech recognizer the phone uses by default.

## Status

Feature-complete for daily use; device-tested on a Pixel with a Core Time 2.

## Install

- **GitHub Releases**: each `vX.Y.Z` tag publishes a signed APK (`arm64-v8a`, Android 8.0+) at
  <https://github.com/kchinnasamy/gravel/releases>, built by the release workflow.
- **F-Droid**: the recipe lives in [`fdroid/`](fdroid/); see its README for the submission
  steps. F-Droid signs with its own key, so pick one source and stay with it.

## Building (development)

libpebble3 lives in a git **submodule** at `libs/libpebble3` — a fork of
[`coredevices/mobileapp`](https://github.com/coredevices/mobileapp) whose `gravel` branch
builds only the libpebble3 library modules — consumed via a Gradle **composite build** with
dependency substitution (the same pattern microPebble uses).

```
git clone --recurse-submodules <this repo>     # or: git submodule update --init --recursive
./gradlew :app:assembleDebug
```

To pull the latest libpebble3 from upstream Core Devices: update the fork's `gravel` branch, then
`git submodule update --remote libs/libpebble3` and commit the new pointer.

## License

[AGPL-3.0-or-later](LICENSE). libpebble3 is GPL-3.0; the combination is license-compatible.
