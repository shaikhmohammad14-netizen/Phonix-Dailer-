# PHONIX — Google Play Store Readiness & Policy Review (Milestone 12)

> **Important Notice:** This document prepares PHONIX's Google Play Console submission materials accurately against the current codebase (`1.0.0-rc1`). **Google Play approval is NOT claimed and PHONIX has NOT been automatically published.** Final approval occurs only after physical device QA, developer confirmation of the permanent public `applicationId`, Play Console declarations, and Google Play's review process.

---

## 1. Application Identity & Package ID Migration Impact

- **Current Provisional `applicationId`:** `com.aistudio.phonix.kxmrpv` *(configured in `app/build.gradle.kts`; `namespace = "com.example"` remains internal)*.
- **Do NOT Change Without Developer Confirmation:** Per release policy, `com.aistudio.phonix.kxmrpv` has **not** been modified yet.
- **Migration Impact When Moving to a Permanent Public Package ID** (e.g., `com.yourdomain.phonix` or `app.phonix.dialer`):
  1. **Permanent Play Store Identity:** Once uploaded to Google Play Console (even to Internal Testing), an `applicationId` can **never** be renamed. You must decide your permanent reverse-domain ID **before** your first Play Console upload.
  2. **Separate Android App Installation:** Changing `applicationId` causes Android to treat the new APK/AAB as a completely separate app. Existing test installs of `com.aistudio.phonix.kxmrpv` will not upgrade in-place (users uninstall the provisional build and install the permanent one).
  3. **Signing Key & Default Dialer Reset:** Users will re-grant the Default Phone App role and permissions under the new package ID; generate and lock your upload keystore (`my-upload-key.jks`) specifically for the permanent public Play Store listing.
  4. **Zero Internal Code Disruption:** Because `namespace = "com.example"` stays unchanged, changing `applicationId` in `app/build.gradle.kts` requires updating only that single line (and `docs/` / Play Console listing references).

---

## 2. Play Store Listing Copy (Policy Compliant)

- **App Name (6 / 30 chars, no emojis, no buzzwords):** `PHONIX`
- **Short Description (75 / 80 chars):** `A privacy-first Android phone dialer with Midnight Amber and Crystal Light.`
- **Category:** Communication
- **Full Description Draft:**
  > PHONIX is a native Android phone dialer built on official Android Telecom APIs for clarity, speed, and on-device privacy.
  >
  > **Real Android Telecom Calling**
  > • Default Phone app support (`ROLE_DIALER`) with native incoming, outgoing, active, call-waiting, multi-call, conference, and call-ended screens
  > • Mute, speakerphone, wired headset, and Bluetooth audio routing (including Android 14+ `CallEndpoint` support)
  > • Live in-call DTMF keypad, call hold/resume, swap, and carrier-supported conference management
  > • Dynamic SIM & eSIM account selection for single-SIM and dual-SIM devices
  >
  > **Smart Dial Pad, Contacts & Call History**
  > • Tactile Smart Dial Pad with on-device T9 contact matching and long-press `+` shortcut
  > • Searchable Contacts, Contact Details, reorderable Favorites, and filtered Recents / Call History
  > • Safe, immediate handoff of emergency numbers directly to your Android system emergency dialer
  >
  > **Midnight Amber & Crystal Light**
  > • Midnight Amber — deep obsidian glass surfaces with glowing warm amber accents
  > • Crystal Light — warm porcelain canvas with crisp, high-contrast typography
  > • Choose Aurora Glass, Full-Bleed Portrait, or Minimal call screen framing
  >
  > **Private by Architecture**
  > • No `INTERNET` permission, no ads, no trackers, no analytics SDKs, and no cloud uploads. Contacts, call logs, and preferences stay strictly on your device.

---

## 3. Store Assets Readiness

| Asset | Google Play Spec | Current Status | Location / Action |
|---|---|---|---|
| **App Icon** | 512×512 PNG + Adaptive Icon | `IMPLEMENTED` | `app/src/main/res/drawable/ic_launcher_foreground_img.png` & `mipmap-*/ic_launcher*.png` |
| **Feature Graphic** | 1024×500 PNG (24-bit, no alpha) | `IMPLEMENTED` | `store-assets/feature_graphic_1024x500.png` |
| **Phone Screenshots** | 4–8 screenshots (9:16, >= 1080px) | `PENDING` (Physical Device) | Capture on your Vivo V70 Elite using clean demo contacts + **Settings → PHONIX UI Studio → Call Screen Preview** (tap **Hide Bar** for unobstructed Stitch call captures) |
| **Privacy Policy URL** | Public HTTPS URL | `PENDING` (Hosting) | Publish `PRIVACY.md` via GitHub Pages or your website and paste HTTPS link into Play Console |

---

## 4. Sensitive Permission Declarations & Policy Review

### A. Default Phone Handler Eligibility (`ROLE_DIALER`)
- Declares `ACTION_DIAL` and `tel:` intent filters in `MainActivity`.
- Implements and exports `PhonixInCallService` protected by `android.permission.BIND_INCALL_SERVICE` with `IN_CALL_SERVICE_UI` and `IN_CALL_SERVICE_RINGING` metadata.
- Requests `RoleManager.ROLE_DIALER` on Android 10+ and `ACTION_CHANGE_DEFAULT_DIALER` on Android 7–9.
- Provides an in-app shortcut (**Settings → Switch / Restore Default Dialer**) so users can switch back anytime.

### B. Call Log Permission Policy Review (`READ_CALL_LOG`, `WRITE_CALL_LOG`)
- Google Play restricts `READ_CALL_LOG` / `WRITE_CALL_LOG` strictly to Default Phone / Default Assistant handlers.
- PHONIX satisfies this policy by gating every `CallLog.Calls` query and delete behind `isDefaultDialer == true` + explicit user runtime permission.
- **Required Play Console Video:** Record a short (~30s) screen recording on a real Android phone showing: (1) granting Default Phone role, (2) viewing real Recents/Call History, (3) placing/receiving a call, and (4) restoring the default dialer.

### C. Full-Screen Intent Policy Review (`USE_FULL_SCREEN_INTENT`)
- Google Play automatically permits `USE_FULL_SCREEN_INTENT` for core **calling** and **alarm** apps.
- On Android 14+, PHONIX checks `NotificationManager.canUseFullScreenIntent()`, provides a direct **Settings → Lock-Screen Call Display** link, and safely falls back to a standard high-priority `CATEGORY_CALL` notification if revoked.

---

## 5. Data Safety Questionnaire Preparation (Accurate to `1.0.0-rc1`)

| Question | Answer | Evidence |
|---|---|---|
| Does your app collect or share any of the required user data types? | **No** | No `INTERNET` permission in `AndroidManifest.xml`; zero analytics/ads SDKs; `backup_rules.xml` & `data_extraction_rules.xml` exclude local DataStore from cloud backup. |
| Is all user data processed ephemerally / on-device? | **Yes (100% on-device)** | Contacts, Call Log, and DataStore preferences are read and stored locally only. |
| Are users able to clear app data? | **Yes** | **Settings → Clear Local PHONIX Preferences** clears all stored preferences without altering device contacts or call logs. |

---

## 6. Target SDK & Compatibility Review

- `minSdk = 24` (Android 7.0 Nougat)
- `targetSdk = 36` / `compileSdk = 36` (Android 16 — meets and exceeds Google Play's current Target API Level requirement)
- `android.hardware.telephony` marked `required="false"` so tablets/ChromeOS devices can inspect the app with clear unsupported-telephony guidance without crashing.
- Release build uses **R8 minification (`isMinifyEnabled = true`)**, **resource shrinking (`isShrinkResources = true`)**, and uploads `mapping.txt` via GitHub Actions for Play Console crash symbolication.
