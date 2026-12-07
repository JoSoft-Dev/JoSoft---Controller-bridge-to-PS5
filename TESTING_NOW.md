# JSOFT — first PS5 hardware-test instructions

## 1. Prepare Android Studio

1. Install Android Studio and JDK 17.
2. Install Android SDK Platform 35, Android NDK `28.2.13676358`, and CMake `3.22.1` from SDK Manager.
3. Open the `JSOFT/` project folder.
4. Allow Gradle sync and native dependency downloads to finish. The first native build may take several minutes.

## 2. Prepare the PS5

1. Connect the phone and PS5 to the same Wi-Fi network.
2. On PS5, enable **Settings → System → Remote Play → Enable Remote Play**.
3. Open **Settings → System → Remote Play → Link Device** and keep the 8-digit PIN available.
4. Make sure the console is powered on for this first test.

## 3. Pair in JSOFT

1. Run the `debug` variant on the Android phone.
2. Tap **Discover**.
3. Find the PS5 and tap **Pair**.
4. Enter the 8-digit Link Device PIN.
5. Enter the PSN Account ID in Base64 form (it must decode to 8 bytes). This is not your PSN password.
6. Wait for pairing to finish. The registration credentials are encrypted locally with Android Keystore.

## 4. Start the headless Remote Play session

1. Tap **Connect** on the paired PS5.
2. Wait for the session state to change to **Connected**.
3. Attach a supported Bluetooth or USB controller to the phone.
4. Test face buttons, D-pad, bumpers, triggers and both sticks.
5. Test touchpad click/contacts and quick-chat text/Enter.
6. Disconnect and reconnect once.

This JSOFT integration is headless: it intentionally does not decode or display PS5 video/audio. The session's control/feedback/ACK path is intended to remain active.

## 5. Important verification caveat

The source integration has not yet been compiled or tested on a device. If Gradle sync or CMake fails, save the **first error message** and send it here. Do not assume a console is connected merely because it appears in discovery. A real hardware test must confirm the Connected event and that controller input affects the PS5.
