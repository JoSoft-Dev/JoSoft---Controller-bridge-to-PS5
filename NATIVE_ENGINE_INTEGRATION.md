# Native Remote Play engine integration

## What is now included

- Chiaki-ng v1.10.1 source and the submodule working trees supplied by the user, vendored under `third_party/chiaki-ng/`.
- Android CMake configuration copied from the upstream build settings.
- The upstream Kotlin JNI facade under `com.metallic.chiaki.lib`.
- A JSOFT transport that uses Chiaki-ng registration and session APIs for PS5.
- Android Keystore AES-GCM encryption for the local registration keys.
- A headless JNI mode that disables audio/video payload processing while leaving Chiaki's session, Takion control, feedback and ACK handling active.
- Controller state conversion from JSOFT's logical PlayStation model to Chiaki's controller state.
- Keyboard text, accept and reject JNI entry points.

## PS5 pairing requirements

On the PS5, enable Remote Play and open **Settings → System → Remote Play → Link Device** to obtain the 8-digit PIN. The pairing dialog also asks for the PSN Account ID in Base64 form; Chiaki's PS5 registration flow requires an 8-byte account ID. Do not enter or share a PSN password.

After pairing succeeds, the registration key and RP key are encrypted with an AES-GCM key held by Android Keystore. The RP key is passed to Chiaki as the `morning` field, matching the upstream Android implementation.

## Build and verification status

The native integration has been wired into Gradle/CMake but has **not** been compiled or run here. This environment has no Android SDK/NDK or Gradle installation. First build in Android Studio with JDK 17, Android SDK 35, NDK `28.2.13676358`, and CMake `3.22.1`. Gradle will need network access for upstream external native dependencies (OpenSSL, json-c and miniupnpc).

The C JNI changes add a `headless` flag to the upstream `ConnectInfo` bridge. In headless mode, JNI does not initialize video/audio decoders or attach A/V callbacks, and sets `CHIAKI_AUDIO_VIDEO_DISABLED` in `ChiakiConnectInfo`. Chiaki's Takion receive path filters audio/video packets while retaining non-A/V packet handling. This design still requires a real PS5 test to verify session establishment, controller delivery, ACK/feedback and heartbeat behavior.

## Scope

- First hardware target: PS5 over Wi-Fi.
- PS4 support: deferred until the PS5 path is built and tested.
- No video or audio output is intended in this headless controller-bridge mode.

Upstream: https://github.com/chiaki-ng/chiaki-ng (AGPL-3.0).
