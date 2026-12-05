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

Needs a paid Apple Developer Program membership, and Xcode 26 or later: App Store Connect refuses
builds made with an older SDK (from April 2027, Xcode 27). With several Xcodes installed, run the
command-line steps with `DEVELOPER_DIR=/Applications/Xcode.app/Contents/Developer`.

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
