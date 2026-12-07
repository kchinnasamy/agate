# Agate privacy policy

Effective December 5, 2026. Applies to Agate for Android and Agate for iOS.

Agate has no account, no sign-in and no server of its own. The developer does not receive,
collect or store any of your data. Agate contains no analytics, advertising or crash-reporting
code.

## Data on your phone

Agate stores these on your phone only, in its own app storage:

- Your watch's pairing details, settings and installed watch apps.
- Notification, call and calendar settings you choose in Agate.
- Health data the watch records (steps, sleep, heart rate) and the health profile the watch uses.
- Saved weather places and the last forecast.
- A rolling log of Agate's activity, kept for bug reports. Notification text in the log is
  replaced with hashes unless you turn off "Hide content in logs".

Uninstalling Agate deletes all of it.

## Data sent to your watch

Agate sends your watch what it needs to show you: notifications, caller names, calendar events,
weather and music details. This goes over Bluetooth directly to the watch.

On iOS, iPhone sends notifications and calls to the watch itself (Apple Notification Center
Service); Agate does not read them.

## Network connections

Agate contacts these services, and only for the feature named:

| Service | When | What it receives |
| --- | --- | --- |
| Core Devices app store (`appstore-api.repebble.com`) and Rebble app store (`appstore-api.rebble.io`) | You browse or install watch apps, or check for app updates | Search terms and the apps you open; app icons and screenshots load from their CDN |
| GitHub (`api.github.com`, `github.com`) | Checking for and downloading watch firmware | Nothing about you or the watch; Agate downloads the public PebbleOS release list and picks the file for your watch on the phone |
| Open-Meteo (`api.open-meteo.com`) | Weather updates | The coordinates of each weather place, to 4 decimal places (about 11 metres) |
| OpenStreetMap Nominatim (`nominatim.openstreetmap.org`) | Searching for a weather place, or naming your current location | The place name you type, or coordinates to 4 decimal places, and your phone's language |

Each service handles the request under its own privacy policy. Agate sends no identifier that
ties these requests to you.

Watch apps you install can include JavaScript that runs inside Agate on your phone (PebbleKit
JS). That code can contact servers chosen by the watch app's developer, for example a weather
service for a watchface. Agate shows each app's requested permissions when you sideload it.

## Permissions

Agate asks for a permission when you turn on the feature that needs it:

- **Bluetooth:** finding and talking to the watch.
- **Notifications (Android):** mirroring notifications and music controls to the watch.
- **Calendar:** putting your events on the watch timeline.
- **Phone and contacts (Android):** caller names on the watch, answering and declining calls,
  and per-contact mute settings.
- **Microphone (Android):** dictation from the watch, transcribed by your phone's default speech
  recognizer.
- **Speech recognition (iOS):** dictation from the watch. Agate passes the audio the watch
  recorded to Apple's speech recognizer. It recognizes on the iPhone when your language supports
  that; otherwise Apple's recognizer handles the audio under Apple's privacy policy. Agate does
  not use the phone's microphone or keep the audio.
- **Location:** weather for where you are, and positions for watchfaces that ask for one.
- **Photos, add only (iOS):** saving a watch screenshot when you choose Save Image.

## Sharing logs

Agate sends its log only when you choose **Export logs** and pick where it goes (email, a
GitHub issue, a file). The file contains the app log and your phone and app versions.

## Children

Agate collects no data from anyone, including children.

## Changes and contact

Changes to this policy are made in this file, and its history is public in the repository.
Questions: open an issue at https://github.com/kchinnasamy/agate/issues.
