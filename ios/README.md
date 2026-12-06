# Gravel on iOS

The iOS app runs the same Compose Multiplatform UI as Android, from the `shared` module, inside a
small SwiftUI host. The Xcode project is generated from `project.yml`:

```
brew install xcodegen
cd ios && xcodegen generate && open Gravel.xcodeproj
```

Each build first runs `./gradlew :shared:embedAndSignAppleFrameworkForXcode`, so the Kotlin
framework is always current. Put your Apple team ID in `ios/Local.xcconfig` (not committed):
`DEVELOPMENT_TEAM = ABCDE12345`.

## Running against a real watch without an iPhone

On an Apple Silicon Mac, pick the **My Mac (Designed for iPad)** destination. The iOS binary runs
natively with the Mac's Bluetooth; a free Apple ID is enough to sign it. Only one host can hold
the watch, so disconnect it from the phone first. If the watch stays on "Looking for your watch",
remove it in the Mac's Bluetooth settings and pair again.

The simulator has no Bluetooth. Not covered off an iPhone: ANCS notifications, phone calls, and
background relaunch through Bluetooth state restoration.

## TestFlight

Needs a paid Apple Developer Program membership, and Xcode 27 or later (from April 2027 App Store
Connect refuses builds made with an older SDK). Xcode 27 needs macOS 26.6 or later, and downloads
the iOS platform separately: `xcodebuild -downloadPlatform iOS`.

1. In App Store Connect, create the app with bundle ID `com.lazydevs.gravel.ios`.
2. Raise `CURRENT_PROJECT_VERSION` in `project.yml` for every upload (and `MARKETING_VERSION` for
   a new release), then `xcodegen generate`.
3. Choose the **Any iOS Device** destination, then Product › Archive, and in the Organizer:
   Distribute App › TestFlight & App Store. From the command line:
   ```
   xcodebuild -project Gravel.xcodeproj -scheme Gravel -configuration Release \
     -destination 'generic/platform=iOS' -archivePath build/Gravel.xcarchive -allowProvisioningUpdates archive
   xcodebuild -exportArchive -archivePath build/Gravel.xcarchive -exportOptionsPlist ExportOptions.plist \
     -exportPath build/export -allowProvisioningUpdates
   ```
4. Internal testers (your team) can install as soon as processing finishes. External testers,
   through a public link, need a short beta review first.

Testers can send logs from More › Developer & diagnostics › Export logs.

### Uploading from GitHub Actions

The `testflight` workflow (`.github/workflows/testflight.yml`) archives on GitHub's `xcode-27`
runner and uploads to TestFlight for every `v*` tag, alongside the Android release. The version
comes from the tag and the build number is the commit count, so `project.yml` needs no edits
for a release. Running it by hand (Actions › testflight › Run workflow) signs an .ipa without
uploading it.

It signs with Apple's cloud-managed certificates through an App Store Connect API key:

1. App Store Connect › Users and Access › Integrations › App Store Connect API: generate a team
   key with the **Admin** role (cloud signing needs it) and download the `.p8` file. Apple lets
   you download it once.
2. Add four repository secrets (Settings › Secrets and variables › Actions):
   `APPLE_TEAM_ID`, `ASC_KEY_ID`, `ASC_ISSUER_ID` (shown above the key list), and
   `ASC_KEY_P8_BASE64` (`base64 -i AuthKey_XXXX.p8 | pbcopy`).

Uploads from a Mac by hand still work; use a `CURRENT_PROJECT_VERSION` above the latest
commit count so Apple accepts the build number.
