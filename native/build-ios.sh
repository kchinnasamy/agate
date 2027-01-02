#!/usr/bin/env bash
# Builds Agate's Whisper core for one iOS SDK and merges the static libraries into one archive
# that Kotlin/Native links: native/build-ios.sh <iphoneos|iphonesimulator> <output dir>
set -euo pipefail
sdk="$1"
out="$2"
here="$(cd "$(dirname "$0")" && pwd)"
cmake -S "$here/agate_whisper" -B "$out/build" \
    -DCMAKE_SYSTEM_NAME=iOS \
    -DCMAKE_OSX_SYSROOT="$sdk" \
    -DCMAKE_OSX_ARCHITECTURES=arm64 \
    -DCMAKE_OSX_DEPLOYMENT_TARGET=16.0 \
    -DCMAKE_BUILD_TYPE=Release >/dev/null
cmake --build "$out/build" --config Release -j "$(sysctl -n hw.ncpu)" >/dev/null
libs=$(find "$out/build" -name '*.a' | sort)
libtool -static -o "$out/libagate_whisper_all.a" $libs 2>/dev/null
echo "$out/libagate_whisper_all.a"
