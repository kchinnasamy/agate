# Gravel on iOS (demo)

A small SwiftUI app on `gravel-core`: scan, pair, connect, and show the watch. It exists to prove
libpebble3 and Gravel's shared code on iOS, and as the starting point for an embeddable framework.

```
brew install xcodegen
cd ios && xcodegen generate && open GravelDemo.xcodeproj
```

The build runs `./gradlew :gravel-core:embedAndSignAppleFrameworkForXcode` first, so the Kotlin
framework is always current.

## Running against a real watch without an iPhone

On an Apple Silicon Mac, pick the **My Mac (Designed for iPad)** destination. The iOS binary runs
natively with the Mac's Bluetooth. Xcode needs an Apple ID for signing (a free one is enough):
Xcode › Settings › Accounts. Then put your team ID in `ios/Local.xcconfig` (not committed):
`DEVELOPMENT_TEAM = ABCDE12345`, or pick the team under Signing & Capabilities.

Only one host can hold the watch, so disconnect it on the phone first.

## Without Bluetooth

The simulator has no Bluetooth. Start the Pebble emulator (`pebble install --emulator basalt` or
similar) and use **Connect to emulator** with its address.

Not covered off-device: ANCS notifications, phone calls, and iOS background restoration.
