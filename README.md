# Agate

[![Release](https://img.shields.io/github/v/release/kchinnasamy/agate)](https://github.com/kchinnasamy/agate/releases/latest)
[![Build](https://github.com/kchinnasamy/agate/actions/workflows/build.yml/badge.svg)](https://github.com/kchinnasamy/agate/actions/workflows/build.yml)
[![License: AGPL-3.0](https://img.shields.io/badge/license-AGPL--3.0-blue)](LICENSE)
[![Buy Me a Coffee](https://img.shields.io/badge/Buy%20Me%20a%20Coffee-FFDD00?logo=buymeacoffee&logoColor=black)](https://buymeacoffee.com/lazydevs)
[![Liberapay](https://img.shields.io/badge/Liberapay-donate-f6c915?logo=liberapay&logoColor=black)](https://liberapay.com/lazydevs/donate)

An account-free, open-source companion app for Pebble watches, for Android, with an iOS version
in public beta.

Agate owns the Bluetooth connection to your Pebble and exposes the standard **PebbleKit2**
interface, so apps like [Wristotle](https://codeberg.org/wristotle/wristotle-companion) ride it
unchanged: no sign-in, no cloud, no proprietary companion required. It's the same role
microPebble and the Core Devices app play, built as a minimal FOSS alternative.

Agate was called Gravel until version 0.5.0. It was renamed because F-Droid already lists a
different Pebble app named Gravel ([`com.anopticlabs.gravel`](https://f-droid.org/packages/com.anopticlabs.gravel/)).
Agate is not affiliated with that app, or with Core Devices.

## Install

- **Android, GitHub Releases**: [latest release](https://github.com/kchinnasamy/agate/releases/latest),
  a signed APK plus its SHA-256, published by the release workflow for every `vX.Y.Z` tag.
- **Android, F-Droid**: planned. F-Droid asks for a longer maintenance history before it lists
  a new app, so I'll submit again in early 2027; the recipe is in [`fdroid/`](fdroid/). The build
  is reproducible, so F-Droid will ship the same APK with the same signature as GitHub, and a
  GitHub install will update from F-Droid without reinstalling.
- **iOS, TestFlight**: [join the public beta](https://testflight.apple.com/join/NFBA3tTc). Install
  Apple's TestFlight app first, then open the link on your iPhone, iPad or Apple Silicon Mac.

Requirements: Android 8.0 or newer on a 64-bit ARM phone, or iOS 16 or newer (also runs on Apple
Silicon Macs), and a Pebble that connects over Bluetooth LE. Developed on a Pixel running
GrapheneOS with a Core Time 2; the iOS version has so far been tested on a Mac.

Only one app can hold the watch connection. Disconnect the watch in the Core Devices app,
microPebble or any other companion before pairing it with Agate.

## What it does

Everything a Pebble companion normally needs, with no account and no cloud of its own:

- **Connection**: pairs over BLE, stays connected from a foreground service, reconnects after
  reboots and updates, and exposes the PebbleKit2 server so other Pebble apps ride the same link.
- **Notifications**: per-app and per-channel control, quick replies, per-app mute rules
  (text or regex), contact mute/priority, progress-bar filtering, Do Not Disturb, and switches
  for sounds, pictures and phone vibration patterns.
- **Calls, calendar, music, weather**: call alerts with answer/decline from the watch, timeline
  events with reminders, music control, and a keyless Open-Meteo forecast for the watch's
  Weather app.
- **Health**: steps, sleep and heart rate synced from the watch, with the profile the watch
  uses for its estimates. The data stays on the phone.
- **Apps**: browse and install from the public Core Devices and Rebble store feeds, sideload
  `.pbw` files with a permission review, reorder, check for updates, export and restore the
  app list. Plugins (phone-side scripts from the Core Devices store) can be installed and
  removed; ones that need a sign-in to a service or file access are not supported yet.
  Watchfaces that ask the phone for complications get weather, phone battery and the next
  calendar event in fixed slots; there is no screen to change the slots yet. Watchfaces can also
  read the hourly forecast for today and tomorrow and the daily forecast for the next 5 days,
  under the same names the Core Devices app uses.
- **Watch**: all synced watch settings, custom vibration patterns, language packs, and firmware
  updates straight from the PebbleOS releases on GitHub (or a `.pbz` you provide).
- **Dictation** through whichever speech recognizer the phone uses by default, so on-device
  recognizers work too.

## On iOS

The iOS app runs the same code and screens as Android, with these differences:

- iPhone sends notifications and calls to the watch itself (Apple Notification Center Service);
  Agate does not read them. Per-contact settings are not available on iOS.
- Dictation goes through Apple's speech recognizer, on the device when your language supports
  it. Turn it on with Enable under Watch dictation, which asks for speech recognition.
- iOS can relaunch Agate in the background to restore the watch connection (Bluetooth state
  restoration). If you swipe Agate away yourself, iOS does not relaunch it until you open it.
- Installing from a file, backups and watch screenshots go through the iOS document picker and
  share sheet.

Build and TestFlight steps are in [`ios/README.md`](ios/README.md).

## Permissions and network

Agate asks for what each feature needs and nothing up front except Bluetooth. Every row
re-asks on tap, and once Android stops showing a dialog the same tap opens Agate's Settings page:

| Grant | Used for |
| --- | --- |
| Nearby devices (Bluetooth) | Finding and talking to the watch. Scanning is declared "never for location", so no location grant is needed for it on Android 12+ |
| Notification access | Mirroring notifications and music control |
| Calendar | Timeline events and reminders |
| Phone and contacts | Caller ID on the watch, answer/decline, contact mute and priority |
| Microphone | Dictation from the watch |
| Installed app list | libpebble3 lists every app so the notification screen can offer each one (`QUERY_ALL_PACKAGES`); nothing leaves the phone |
| Location | Weather for where you are and positions for watchfaces that ask for one. "All the time" lets those work while the phone is in your pocket; without it Android gives a backgrounded app no location |

It talks to these hosts only: the Core Devices and Rebble app store APIs for browsing and
installing apps, `api.github.com` and `github.com` for PebbleOS firmware releases,
`api.open-meteo.com` and `nominatim.openstreetmap.org` for weather and place names, and the
app-store CDN for icons and screenshots. No analytics, no crash reporting, no account. The full
[privacy policy](PRIVACY.md) covers Android and iOS.

On iOS, Agate asks for Bluetooth, calendar, location and speech recognition (for dictation) in
the same way, and for adding to Photos only when you save a watch screenshot.

## Building

libpebble3 lives in a git **submodule** at `libs/libpebble3` — a fork of
[`coredevices/mobileapp`](https://github.com/coredevices/mobileapp) whose `agate` branch
builds only the libpebble3 library modules — consumed via a Gradle **composite build** with
dependency substitution (the same pattern microPebble uses).

```
git clone --recurse-submodules https://github.com/kchinnasamy/agate.git
cd agate
./gradlew :app:assembleDebug           # debug APK
./gradlew :app:testDebugUnitTest       # unit tests
```

`./gradlew :app:assembleRelease -Pagate.localRelease=true` builds the shrunk release variant
signed with the debug key, so it installs over a debug build for testing. Without that flag
and without signing secrets the release build is left unsigned, which is what F-Droid expects.

To pull the latest libpebble3 from upstream Core Devices: update the fork's `agate` branch, then
`git submodule update --remote libs/libpebble3` and commit the new pointer.

Agate's settings-page bridge (`shared/.../ui/config/ConfigPageBridge.kt`) is adapted from the Core
Devices app, not libpebble3, so updating the submodule does not update it. Check what changed
upstream since the last update:

```
git -C libs/libpebble3 log --oneline <previous>..upstream/master -- pebble/src/commonMain/kotlin/coredevices/pebble/config/
```

A new `global.Pebble.…` function in their `CONFIG_PAGE_SHIM_JS`, or a new method in their
`ConfigPageBridge.onCall`, is an API that settings pages may start to use. Agate answers unknown
methods with an error, so decide whether to port it.

## Releasing

1. Bump `versionCode` and `versionName` in `app/build.gradle.kts`.
2. Add `fastlane/metadata/android/en-US/changelogs/<versionCode>.txt` (under 500 characters).
3. Commit, then push the commit and a `v<versionName>` tag.
4. For iOS, set `MARKETING_VERSION` to the same version and raise `CURRENT_PROJECT_VERSION` in
   `ios/project.yml`, then archive and upload as described in [`ios/README.md`](ios/README.md).

The `release` workflow checks that the tag matches `versionName`, runs the tests, builds the
APK signed with the key held in repository secrets, verifies the signature, and attaches the
APK and its SHA-256 to a GitHub Release. F-Droid picks up new tags through its own update check.

## Support

Agate is built in spare time and stays free. If it's useful to you, the free things help most:
star the repo, report bugs, tell other Pebble owners. If you have spare cash and want to,
there's [Buy Me a Coffee](https://buymeacoffee.com/lazydevs) and
[Liberapay](https://liberapay.com/lazydevs/donate). No pressure either way.

## License

[AGPL-3.0-or-later](LICENSE). libpebble3 is GPL-3.0; the combination is license-compatible.

Pebble is a trademark of Core Devices LLC. Agate is an independent app and is not authorized,
sponsored or approved by Core Devices LLC.
