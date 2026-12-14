# PHONIX — QA & Device Compatibility Matrix (`1.0.0-rc1`)

Automated build and JVM unit tests were executed in CI/build environment. **Physical SIM calling, OEM lock-screen behavior, and hardware audio routing require testing on real Android phones** and are honestly marked as `Pending hardware QA` below until you verify them on your device.

---

## 1. Automated Verification Results (Executed)

| Check | Command / Tool | Status | Notes |
|---|---|---|---|
| Full Debug Build | `compile_applet` / `./gradlew :app:assembleDebug` | **Passed** | Compiles cleanly with AGP 9.1.1, Kotlin 2.4.21, compileSdk 36.1 |
| Dial String Utility Tests | `DialStringFormatterTest` (6 tests) | **Passed** | Digits, leading `+`, max length, backspace, paste sanitization, dialable checks |
| T9 & Formatter Tests | `T9ContactMatcherTest` (5 tests) | **Passed** | T9 keypad matching, text search, duration formatting, initials |
| Telecom State & Audio Tests | `TelecomMappingTest` (3 tests) | **Passed** | All `Call.STATE_*` mappings, phase classification, `CallAudioState` route round-trips |
| Foundation & Policy Tests | `PhonixFoundationTest` (5 tests) | **Passed** | Themes, call styles, 12 unique routes, CallLog role gate, prohibited permissions check, call grouping |
| Robolectric App Resource Test | `ExampleRobolectricTest` (`@Config(sdk = [36])`) | **CI-Ready** | Requires online Maven Central to download Robolectric SDK 36 jar; executes automatically in GitHub Actions CI |

---

## 2. Physical Device Testing Matrix (Run on Your Android Phone)

> **Emergency Call Safety:** NEVER place test calls to real emergency numbers (e.g., 112, 911, 999). Verify non-emergency SIM calls only, and inspect emergency delegation strictly through official Android/carrier test methods.

| Test Case | Target Reference Device (Vivo V70 Elite / OriginOS 7) | Secondary AOSP / Pixel Device | Status |
|---|---|---|---|
| Install debug APK from GitHub Actions | Android 14/15/16 | Android 14+ | Pending hardware QA |
| Grant Default Phone App role (`ROLE_DIALER`) | Settings → Default Phone App | Settings → Default Phone App | Pending hardware QA |
| Revoke Default Phone role & verify Call Log immediately stops reading | Android Default Apps settings | Android Default Apps settings | Pending hardware QA |
| Place real outgoing SIM call from Smart Dial Pad | Single SIM & Dual SIM | Single SIM / eSIM | Pending hardware QA |
| Dual-SIM per-call chooser & preferred SIM persistence | Dual physical SIM / eSIM | Dual SIM | Pending hardware QA |
| Receive real incoming call while unlocked & on lock screen | Check `canUseFullScreenIntent()` + OriginOS lock-screen alert | Check `CallStyle` notification & full-screen UI | Pending hardware QA |
| Answer, Decline, and End call from UI and notification | Live cellular call | Live cellular call | Pending hardware QA |
| Mute / Unmute, Speakerphone, Wired Headset, Bluetooth audio routing | Verify active state reflects real hardware route | Verify active state reflects real hardware route | Pending hardware QA |
| Live DTMF keypad tones on IVR menu | Active call | Active call | Pending hardware QA |
| Call Hold / Resume and second incoming call Swap / Merge | Carrier-dependent | Carrier-dependent | Pending hardware QA |
| Contacts permission grant/deny, search, Contact Details, SMS intent | Verify zero crash on deny | Verify zero crash on deny | Pending hardware QA |
| Favorites pin, reorder up/down, remove, and quick call | Persists across app restart | Persists across app restart | Pending hardware QA |
| Call History filters (`All`, `Missed`, `Incoming`, `Outgoing`) & delete confirm | Requires Default Phone + Call Log permissions | Requires Default Phone + Call Log permissions | Pending hardware QA |
| Theme switching (**Midnight Amber** ↔ **Crystal Light**) during active call | Must not drop or reset live call | Must not drop or reset live call | Pending hardware QA |
| Accessibility: TalkBack navigation, 130%–200% font scale, Reduced Motion | Check text wrapping & contrast | Check text wrapping & contrast | Pending hardware QA |
| Navigation modes: Gesture nav, 3-button nav, landscape/split-screen | Check bottom dock & insets | Check bottom dock & insets | Pending hardware QA |
