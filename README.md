# PHONIX

**The next generation of calling.**

PHONIX (`1.0.0-rc1`) is a privacy-first, native Android phone dialer built with **Kotlin**, **Jetpack Compose (Material 3)**, and Android's official **Telecom** framework.

---

## Implemented Capabilities (Milestones 1–7)

- **Official Android Default Dialer & Telecom:** `RoleManager.ROLE_DIALER` onboarding & restore flow, `ACTION_DIAL` / `tel:` intent handling, and real `PhonixInCallService`.
- **Real Outgoing Calls & SIM Selection:** Genuine `TelecomManager.placeCall()`, dynamic single/dual-SIM/eSIM discovery via `TelecomManager` & `SubscriptionManager`, per-call SIM chooser, and safe direct delegation for emergency numbers.
- **Live Incoming & Active Calls:** Dedicated lock-screen `CallActivity`, `NotificationCompat.CallStyle` notifications (with Android 14+ `canUseFullScreenIntent()` handling), live Answer/Decline/End, Mute, Speaker, Wired Headset & Bluetooth routing, live DTMF keypad, Hold/Resume, Multi-call Swap/Merge, and genuine `connectTimeMillis` call duration clock.
- **Contacts, Favorites & Role-Gated Call History:** On-device `ContactsContract` list/search/details (with system Edit, Share, and `smsto:` delegation), reorderable Favorites, and strictly Default-Dialer-gated `CallLog.Calls` Recents & History.
- **PHONIX Design System:** Live-persisted **Midnight Amber** (dark) and **Crystal Light** (light) themes, 3 Call Screen presentation styles (*Aurora Glass*, *Full-Bleed Portrait*, *Minimal Pill HUD*), bundled `Red Hat Display` / `Instrument Sans` / `Red Hat Mono` typography, reduced-motion support, and adaptive layouts for phones, foldables, and tablets.
- **Zero-Network Privacy:** No `INTERNET` permission, zero ads, zero trackers, zero cloud uploads, zero fake contacts or simulated calls.

---

## Phone-Only Instructions: Build & Install Debug APK (No Computer Needed)

1. Open your GitHub repository on your Android phone (GitHub mobile app or Chrome).
2. Tap the **Actions** tab → **Android Debug CI**.
3. Tap **Run workflow** (or push a commit to `main`).
4. Wait 2–4 minutes until **Validate, Test, Lint, and Build Debug APK** completes with a green checkmark.
5. Tap the completed run → scroll to **Artifacts** → download **phonix-debug-apk**.
6. Open your phone's **Files** app, unzip the downloaded archive, and tap `app-debug.apk`.
7. Allow **"Install unknown apps"** for your Files app if prompted, then tap **Install**.
8. Open **PHONIX**, go to **Settings → Default Phone App**, and grant the Default Phone role to test real SIM calling, Contacts, and Call History on your phone.
9. To restore your previous dialer anytime, open **Settings → Switch / Restore Default Dialer** inside PHONIX.

---

## Phone-Only Instructions: Build a Signed Release AAB for Google Play

Debug APKs are for testing only. When you are ready for Google Play Console after completing real-device QA (`docs/QA_COMPATIBILITY_MATRIX.md`):

1. **Finalize your permanent `applicationId`** in `app/build.gradle.kts` (currently provisional `com.aistudio.phonix.kxmrpv`) before your very first Play Console upload.
2. Add your upload keystore secrets in GitHub (**Settings → Secrets and variables → Actions**) following [`SECURITY.md`](SECURITY.md):
   - `SIGNING_KEYSTORE_BASE64`
   - `STORE_PASSWORD`
   - `KEY_PASSWORD`
3. Open **Actions → Android Signed Release (APK + AAB)** → tap **Run workflow** (or push a tag like `v1.0.0`).
4. Download **phonix-release-aab** and upload it manually to Google Play Console (Internal Testing track first). PHONIX never publishes automatically.

---

## Documentation & Release Checklists
- [`PRIVACY.md`](PRIVACY.md) — Exact permissions and on-device privacy policy
- [`SECURITY.md`](SECURITY.md) — Keystore hygiene and signing setup
- [`CHANGELOG.md`](CHANGELOG.md) — Version and milestone history
- [`docs/PLAY_STORE_CHECKLIST.md`](docs/PLAY_STORE_CHECKLIST.md) — Play Console declarations, Data Safety answers, and store listing assets
- [`docs/QA_COMPATIBILITY_MATRIX.md`](docs/QA_COMPATIBILITY_MATRIX.md) — Physical Android device testing matrix (including Vivo V70 Elite / OriginOS 7)
