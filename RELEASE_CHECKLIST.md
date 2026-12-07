# Release gate (not yet release-ready)

- [x] Pin Chiaki-ng v1.10.1 source and vendor supplied submodule working trees.
- [x] Add Android CMake/JNI wiring for the native Chiaki engine.
- [x] Add PS5 registration/session adapter and encrypted local credential storage.
- [x] Add headless A/V suppression while preserving the native session's control path.
- [ ] Build debug APK with Android SDK 35, NDK 28.2.13676358 and CMake 3.22.1.
- [ ] Fix any Kotlin, Gradle or native compilation errors.
- [ ] Verify registration against a physical PS5 over Wi-Fi.
- [ ] Verify authenticated session establishment and Connected event.
- [ ] Verify controller reports reach the PS5 and affect UI/game navigation.
- [ ] Verify touchpad, keyboard text and Enter behavior.
- [ ] Verify feedback/ACK/heartbeat behavior with A/V disabled.
- [ ] Test disconnect, reconnect, standby wake, packet loss and app backgrounding.
- [ ] Add PS4 registration/session support after PS5 passes.
- [ ] Run dependency/SBOM and license scans for every release.
- [ ] Test supported controller models on the minimum Android version.
- [ ] Review JSOFT name availability and PlayStation trademark usage with counsel.
- [ ] Publish complete corresponding source and required notices for the AGPL-covered work.

Do not publish this archive as a functioning Remote Play product until all relevant gates pass.
