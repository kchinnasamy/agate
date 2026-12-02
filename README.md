# Gravel

An account-free, open-source connection app for Pebble watches.

Gravel owns the Bluetooth connection to your Pebble and exposes the standard **PebbleKit2**
interface, so apps like [Wristotle](https://codeberg.org/wristotle/wristotle-companion) ride it
unchanged — no sign-in, no cloud, no proprietary companion required. It's the same role
microPebble and the Core Devices app play, built as a minimal FOSS alternative.

> *Gravel* is the layer of small stones that quietly makes a path walkable. That's the job: stay
> underfoot, out of the way, and keep your watch connected.

## What it does

- Connects to a bonded Pebble over BLE (via [libpebble3](https://github.com/pebble-dev/libpebblecommon)).
- Keeps the connection alive in the background through a foreground service.
- Exposes the PebbleKit2 server so any PebbleKit2 client app works.
- Can sideload watchapps over its own connection.
- Routes watch dictation to a transcription provider.

## Status

Early. The connection, background service, app sideload, and dictation plumbing are proven
(feasibility-validated on hardware); the UI and release packaging are in progress.

## Building (development)

libpebble3 lives in a git **submodule** at `libs/libpebble3` — a fork of
[`coredevices/mobileapp`](https://github.com/coredevices/mobileapp) trimmed (on its `gravel`
branch) to just the libpebble3 library modules — consumed via a Gradle **composite build** with
dependency substitution (the same pattern microPebble uses).

```
git clone --recurse-submodules <this repo>     # or: git submodule update --init --recursive
./gradlew :app:assembleDebug
```

To pull the latest libpebble3 from upstream Core Devices: update the fork's `gravel` branch, then
`git submodule update --remote libs/libpebble3` and commit the new pointer.

## License

[AGPL-3.0-or-later](LICENSE). libpebble3 is GPL-3.0; the combination is license-compatible.
