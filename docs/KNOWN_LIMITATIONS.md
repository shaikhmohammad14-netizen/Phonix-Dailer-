# PHONIX — Known Limitations & Honest Status Disclosures

This document records every known technical, hardware, carrier, OEM, and environment limitation transparently so nothing is misrepresented prior to public release.

---

## 1. Cloud Build Environment Limitations
- **No Physical SIM Radio / Cellular Modem:** Automated builds and unit tests run in a headless Linux cloud container without an Android Emulator, ADB, cellular baseband, or Bluetooth HFP stack. Real SIM calling, voice audio quality, carrier hold/conference, and lock-screen wake behavior **cannot** be certified in the cloud and remain `PENDING` physical hardware QA.
- **No Automated Device Screenshots:** Rendered Android device screenshots cannot be captured in this headless container. Screenshots of all 7 Stitch call interfaces and main dialer tabs must be captured on a physical Android phone (see `docs/PHYSICAL_DEVICE_QA.md`).
- **Offline Container Robolectric Artifact Download:** `ExampleRobolectricTest` requires Robolectric's Android SDK JAR from Maven Central (which runs cleanly on GitHub Actions `ubuntu-latest` with JDK 21, while this offline sandbox container cannot reach Maven Central). All 25 pure JVM unit tests run and pass both locally and on GitHub Actions.

---

## 2. Carrier & Android OS Telecom Constraints
- **Hold, Swap, Merge & Conference Support:** Availability of Call Hold, Swap Calls, 3-Way Merge, Conference Separate, and Conference Participant Disconnect depends on the mobile carrier (VoLTE / IMS / GSM capability flags reported via `Call.Details.callCapabilities`). PHONIX dynamically disables unsupported actions rather than failing silently.
- **Dual-SIM & eSIM Behavior:** Multi-SIM slot labels and highlight colors depend on what `TelecomManager.callCapablePhoneAccounts` and `SubscriptionManager.activeSubscriptionInfoList` expose on each device/carrier after `READ_PHONE_STATE` is granted.
- **Voicemail, Wi-Fi Calling & VoLTE Settings:** Carrier-provisioned calling settings remain managed by Android's system Telecom Settings (accessible via **Settings → Carrier & Network Calling Settings**).
- **Emergency Calling:** PHONIX intentionally never intercepts emergency numbers; detected emergency strings are handed immediately to Android's system emergency dialer (`ACTION_DIAL`).

---

## 3. OEM-Specific Considerations (OriginOS / One UI / MIUI)
- **Vivo OriginOS (e.g., Vivo V70 Elite):** OriginOS may restrict background launch or lock-screen display for third-party default phone apps until the user enables **Unrestricted Battery**, **Autostart**, and **Full-screen notifications** in system App Info. Exact steps are documented in `docs/PHYSICAL_DEVICE_QA.md`.
- **Android 14+ `USE_FULL_SCREEN_INTENT`:** Users can revoke full-screen intent permission in Android Settings. When revoked, PHONIX safely falls back to a standard high-priority `CATEGORY_CALL` notification with Answer/Decline buttons instead of crashing `CallStyle`.

---

## 4. Release Prerequisites Still Pending Developer Action
- **Provisional `applicationId`:** Currently `com.aistudio.phonix.kxmrpv`. Confirm your permanent public package ID before first Google Play Console upload (see `docs/PLAY_STORE_READINESS.md`).
- **Upload Signing Keystore Secrets:** GitHub Actions release builds (`android-release.yml`) require you to add `SIGNING_KEYSTORE_BASE64`, `STORE_PASSWORD`, and `KEY_PASSWORD` to GitHub Repository Secrets.
- **Hosted Privacy Policy URL:** Host `PRIVACY.md` at a public HTTPS URL for Google Play Console.
- **Physical Device QA Sign-off:** Complete the 20 test procedures in `docs/PHYSICAL_DEVICE_QA.md` on your Vivo V70 Elite (and additional test devices if available).
