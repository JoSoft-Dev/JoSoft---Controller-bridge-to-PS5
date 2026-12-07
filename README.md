# JSOFT Controller Bridge

**Full product descriptor:** JSOFT: Controller bridge for PS5 / PS4 - use almost every controller with your console.

JSOFT is an Android controller/keyboard companion built with Kotlin and Jetpack Compose. It
captures supported Android gamepads, applies local button mappings and analog deadzones, offers
a touchpad surface and quick-chat macros, and discovers PS4/PS5 consoles on the local network.

> **Current implementation status:** Chiaki-ng v1.10.1 and its supplied submodule sources are now included. A PS5 registration/session adapter, encrypted local credential storage, controller mapping and headless JNI path have been added. **This integration has not yet been built or verified on a physical PS5**, so it must not be described as a proven working Remote Play controller yet.

## Brand / store listing

- App title: **JSOFT Controller Bridge** (23 characters; within Google Play's 30-character title limit)
- Tagline: **Use almost every controller with your PS4 or PS5.**
- Short description: **Turn compatible Bluetooth and USB gamepads into a PlayStation controller, with couch keyboard, quick chat and touchpad controls.**
- Keep "PlayStation", "PS4" and "PS5" descriptive only. Do not use Sony logos, console artwork, or wording that implies endorsement. Add: "Not affiliated with or endorsed by Sony Interactive Entertainment."

"Almost every controller" is a marketing aspiration, not a compatibility guarantee. Actual support depends on Android's InputDevice mappings, controller firmware, and the app's mapping profile. Prefer "a wide range of Bluetooth and USB controllers" in technical/store copy until compatibility testing supports a stronger claim.

## First PS5 hardware test

See [`TESTING_NOW.md`](TESTING_NOW.md). This build now selects the real Chiaki-ng transport by default; the simulator is disabled by default.

The first target is PS5 over Wi-Fi. Pairing requires the PS5's 8-digit Link Device PIN and the PSN Account ID in Base64 form (8 bytes). Do not provide a PSN password. The app stores the resulting Remote Play registration keys encrypted with Android Keystore.

This is a headless session: no PS5 video or audio is decoded or displayed. The control and feedback path is intended to remain active.

**Build caveat:** the native integration has not yet been compiled here because this environment has no Android SDK/NDK or Gradle installation. Physical PS5 behavior is unverified.

Open this folder in Android Studio with JDK 17 and Android SDK 35 installed. The project uses:
- Android Gradle Plugin 8.7.3
- Kotlin 2.0.21
- Jetpack Compose Material 3
- Preferences DataStore
- R8 minification and resource shrinking for release builds

A Gradle 8.11.1 wrapper is included (`gradlew` / `gradlew.bat`).

Release signing:
1. Create `keystore.properties` in the project root (never commit it).
2. Set `storeFile`, `storePassword`, `keyAlias`, and `keyPassword`.
3. Build `:app:bundleRelease` or `:app:assembleRelease`.

## Phase 2 native integration

The project vendors [chiaki-ng v1.10.1](https://github.com/chiaki-ng/chiaki-ng) and the supplied
submodule working trees under `third_party/chiaki-ng/`. The Android Gradle/CMake configuration
builds the upstream native core and JNI library. JSOFT's transport calls the upstream PS5
registration and session APIs, maps controller state into Chiaki reports, and requests a headless
session with A/V payload processing disabled.

This is source integration only until a successful Android build and physical PS5 test are done.
See `NATIVE_ENGINE_INTEGRATION.md` and `TESTING_NOW.md` for the precise scope and caveats.

## Licensing

The repository includes Chiaki-ng v1.10.1 and its supplied submodule working
trees. Preserve the upstream AGPL-3.0 terms and all third-party notices.
The root `LICENSE` remains the AGPL-3.0 text; it has not been replaced.

JoSOFT has also published a **draft non-commercial licence** in
[`LICENSE-JOSOFT.md`](LICENSE-JOSOFT.md). It is intended only for
JoSOFT-authored material that is specifically identified as covered by that
licence and is legally independent of AGPL-covered code. It does not apply
to Chiaki-ng or override AGPL rights. A non-commercial restriction cannot
be used to take away permissions that recipients receive under AGPL-3.0.

**The licensing boundary for this combined Android application has not yet
been legally established.** Until a file/component-level review confirms
which JoSOFT material can lawfully be licensed separately, do not treat the
draft as making the whole app non-commercial or as prohibiting commercial
redistribution of the combined AGPL-covered work. Obtain qualified legal
advice before relying on or enforcing the draft.

Commercial distribution of AGPL-covered material remains possible only
subject to the applicable AGPL obligations. See `LICENSES/README.md` for
the third-party licensing notes.

## Trademark disclaimer

PlayStation, PS4 and PS5 are trademarks of Sony Interactive Entertainment Inc. JSOFT is an
independent project and is not affiliated with, endorsed by, or sponsored by Sony Interactive
Entertainment.
