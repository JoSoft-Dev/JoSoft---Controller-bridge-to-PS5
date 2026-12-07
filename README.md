# JoSOFT Controller Bridge

> [!WARNING]
> **BETA SOFTWARE — NOT A STABLE RELEASE.** JoSOFT Controller Bridge is experimental and may contain bugs, connection issues, incomplete features or compatibility problems. Features and behavior may change without notice. Use at your own risk, back up important data, and do not rely on it for critical use. PS5 connection and controller input have been tested by the maintainer; keyboard behavior and broad device/game compatibility are still being validated. Please report reproducible issues with your Android version, controller model and game/app.


**Turn your Android phone and compatible Bluetooth/USB controllers into a companion controller and keyboard for PlayStation Remote Play.**

JoSOFT Controller Bridge connects to a PS5 over your local network using the Chiaki-ng native Remote Play engine. It provides controller input, button remapping, analog stick deadzones, a touchpad surface, text entry and reusable chat macros.

> **Compatibility status:** PS5 connection and controller input have been tested by the project maintainer on a real console. Keyboard text entry and all supported controller models still need broader real-world testing. PS4 support is not available yet. This app does not stream PS5 video or audio.

## Features

- **PS5 Remote Play connection:** discover, pair and connect to a PS5 on your local network.
- **Controller bridge:** use compatible Android-recognized Bluetooth and USB gamepads as PlayStation controller input.
- **Button remapping:** rebind digital controller buttons and apply a Nintendo-style face-button layout preset.
- **Analog tuning:** configure left and right stick deadzones.
- **Touchpad:** use the phone screen as a touch surface with tap-to-click.
- **Keyboard and text entry:** type on your Android phone and send text to the PS5's on-screen text-entry keyboard. This is useful for games and apps that open the PlayStation system keyboard—for example, entering chat messages in **Final Fantasy XIV**, searching, and filling text fields. A quick-chat macro library lets you send commonly used messages without typing them each time.
- **Voice input:** dictate text using Android speech recognition where supported.
- **Quick keys:** send supported keyboard actions such as backspace.

**Keyboard compatibility note:** text entry depends on the PS5/game opening a compatible PlayStation text-entry interface. It does not replace every game's custom in-game UI or guarantee text entry in every title. Final Fantasy XIV is an example use case when its chat input invokes the PS5 on-screen keyboard.

## Getting started

### Requirements

- Android device running Android 8.0 (API 26) or newer.
- PS5 console and Android device on the same local network for discovery and Remote Play.
- Compatible Bluetooth or USB controller (optional; the phone also provides touch and text-entry controls).
- JDK 17, Android SDK Platform 35 and Android NDK 28.2.13676358 to build from source.

### Pair your PS5

1. On the PS5, open **Settings → System → Remote Play → Link Device** and note the current 8-digit PIN.
2. In JoSOFT, tap **Discover**, select your PS5 and choose **Pair**.
3. Enter the 8-digit PIN and the Base64 PSN Account ID for the same PSN account used on the console.
4. To look up the Account ID, open [PSNTools](https://www.psntools.com/) and use its PSN Account Checker. Search for your Online ID and, if the checker provides it, copy the **Base64 (for Remote Play)** value. Alternatively, use Chiaki-ng's Public Lookup flow on a PC.
5. Paste only the Base64 Account ID into JoSOFT, then complete pairing.
6. Once registered, select the console and tap **Connect**.

**Account security:** your PSN Account ID is not your password. Never enter your PSN password into JoSOFT or share an NPSSO cookie, access token or authorization code. An NPSSO cookie is an authenticated login credential. If a third-party lookup asks you to paste an NPSSO cookie, do not use that flow; use Chiaki-ng's Public Lookup instead. Only complete Sony sign-in on an authentic Sony page.

### Use the keyboard

1. Connect to your PS5.
2. Open a game or app and focus a text field that brings up the PS5 on-screen keyboard.
3. Type your message in JoSOFT's chat/text bar and tap **Send**. The app sends the text to the console keyboard; it is intended to leave the console keyboard open so you can continue editing or submit through the console UI.
4. Use the saved macros for repeated messages, such as party chat or short replies.

For example, in **Final Fantasy XIV**, open the in-game chat input so the PS5 text-entry keyboard appears, then use JoSOFT to enter your chat message. Actual behavior can vary with the game's text-entry flow and should be tested with the current app build.

## App navigation

- **Home:** console discovery and connection, live controller feedback, touchpad and quick chat.
- **Controller Mapping:** button rebinding, layout presets and analog deadzones.
- **Macros:** create, edit, delete and send saved text snippets.
- **Settings:** input settings and reset options.
- **About:** project information and maintainer credit.

## Build from source

Open the repository in Android Studio with JDK 17 and the Android SDK installed.

The project uses:
- Android Gradle Plugin 8.7.3
- Kotlin 2.0.21
- Jetpack Compose Material 3
- Preferences DataStore
- Chiaki-ng v1.10.1 native core and JNI
- Android NDK 28.2.13676358
- Gradle wrapper 8.11.1

Build a debug APK:

```bash
./gradlew --no-daemon :app:assembleDebug
```

The debug APK is written under app/build/outputs/apk/debug/.

### Release signing

1. Create keystore.properties in the project root (do not commit it).
2. Set storeFile, storePassword, keyAlias and keyPassword.
3. Build :app:assembleRelease or :app:bundleRelease.

Before publishing, verify release signing, application ID, version number, target SDK, privacy policy, store listing, screenshots, permissions and Play Console declarations. Test installation as an update over the previous public build and test pairing, reconnect, controller inputs and keyboard behavior on real hardware.

## Known limitations

- PS4 support is not implemented yet.
- No PS5 video or audio is streamed by this app.
- Controller compatibility depends on Android's input-device mappings and has not been validated across every controller.
- Remapping currently applies to digital buttons; analog axes and triggers are detected through Android's standard controller axes.
- The macro feature currently sends saved text snippets. Recording timed button sequences and assigning macros to physical controller buttons are not implemented.
- Keyboard text entry depends on a compatible PS5 text-entry interface. Per-game behavior may differ.
- The latest keyboard text-submission behavior needs further validation on a physical PS5 before being described as fully reliable.

## Support the project

If JoSOFT Controller Bridge is useful to you, you can support development with a voluntary donation. A donation link will be added here when the maintainer publishes one. Donations are optional and do not unlock app features.

## Project and credits

Made by **Jonas** — Discord: **@godoftoilets**.

JoSOFT Controller Bridge is an independent project and is not affiliated with, endorsed by, or sponsored by Sony Interactive Entertainment.

## Licensing

This repository includes Chiaki-ng v1.10.1 and its supplied submodule working trees. Preserve the upstream AGPL-3.0 terms and all third-party notices. The root LICENSE remains the AGPL-3.0 text.

JoSOFT has also published a draft non-commercial licence in [LICENSE-JOSOFT.md](LICENSE-JOSOFT.md). It is intended only for JoSOFT-authored material specifically identified as covered by that licence and does not apply to Chiaki-ng or override AGPL rights.

**The licensing boundary for this combined Android application has not yet been legally established.** Do not treat the draft as making the whole app non-commercial or as prohibiting commercial redistribution of the combined AGPL-covered work. Obtain qualified legal advice before relying on or enforcing the draft. Commercial distribution of AGPL-covered material remains possible only subject to the applicable AGPL obligations. See [LICENSES/README.md](LICENSES/README.md).

## Trademarks

PlayStation, PS4 and PS5 are trademarks of Sony Interactive Entertainment Inc. All product names are used only to describe compatibility. Sony does not sponsor or endorse this project.