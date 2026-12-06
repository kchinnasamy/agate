# F-Droid submission

`com.lazydevs.gravel.yml` is the build recipe for [fdroiddata](https://gitlab.com/fdroid/fdroiddata).
Descriptions, title and changelogs come from `fastlane/metadata/android/` in this repo.

To submit or update:

1. Fork fdroiddata and copy the recipe to `metadata/com.lazydevs.gravel.yml`.
2. `fdroid lint com.lazydevs.gravel`
3. `fdroid build -v -l com.lazydevs.gravel` (a clean machine or the buildserver image gives the
   most honest result; the build must not need anything outside Maven Central, Google's Maven
   and JitPack).
4. Open a merge request. New versions only need a new `Builds:` entry, or none at all once
   the auto-update check picks up the next `vX.Y.Z` tag.

Each build entry's `scandelete` removes paths in the libpebble3 submodule that Gravel never
builds: the submodule is a fork of the whole Core Devices app repository, and those paths hold
prebuilt native libraries (Android `.so`, iOS `.a`) and an ML model. Comments in the recipe are
stripped by `fdroid rewritemeta`, which fdroiddata's CI enforces, so the reason lives here.

From 0.4.1 the build is reproducible: F-Droid builds the tagged commit, checks it is
byte-identical to the GitHub release APK (`Binaries`) apart from the signature, and ships the
GitHub APK signed with our key (`AllowedAPKSigningKeys`). So F-Droid and GitHub installs update
each other. Two settings in `app/build.gradle.kts` make this work: `keepDebugSymbols` for every
`.so` (AGP strips them on macOS but not on Linux) and `dependenciesInfo` off (F-Droid rejects that
signing block). To check a release before submitting, build the tag unsigned and run
`apksigcopier compare gravel-vX.Y.Z.apk --unsigned app-release-unsigned.apk`.
