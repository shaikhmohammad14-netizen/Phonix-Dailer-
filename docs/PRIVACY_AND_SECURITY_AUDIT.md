# PHONIX — Privacy, Security, Performance & Accessibility Audit (Milestone 11)

## 1. Android Permission Audit (`AndroidManifest.xml`)

PHONIX follows strict least-privilege permission design. Every declared permission maps to a core Default Phone / Dialer feature:

| Permission | Purpose | Scope / Gate |
|---|---|---|
| `CALL_PHONE` | Direct outgoing calls via `TelecomManager.placeCall()` | Requested on-demand when placing a call; emergency numbers bypass directly to system dialer |
| `READ_PHONE_STATE` | Read active SIM / eSIM calling accounts (`PhoneAccount`) | Requested when inspecting/selecting SIMs; falls back cleanly to system default |
| `READ_CONTACTS` | On-device Contacts, Contact Details, T9 matching, caller ID lookup | Requested only when user grants Contacts access; dialpad remains usable without it |
| `READ_CALL_LOG` | On-device Recents & Call History | **Strictly gated behind `isDefaultDialer == true`** + runtime consent |
| `WRITE_CALL_LOG` | Delete a single call history entry after confirmation | **Strictly gated behind `isDefaultDialer == true`** + runtime consent |
| `POST_NOTIFICATIONS` | Incoming & ongoing call alerts (Android 13+) | Requested for live call notifications; gracefully skipped if denied |
| `USE_FULL_SCREEN_INTENT` | Wake lock screen for incoming calls | Checked via `canUseFullScreenIntent()` on Android 14+; falls back to standard `CATEGORY_CALL` notification |

### Explicitly Absent Permissions (Verified by Automated Test `PhonixFoundationTest`)
- **NO `INTERNET`** — PHONIX cannot open network sockets or exfiltrate contacts/call history.
- **NO `READ_SMS` / `SEND_SMS` / `RECEIVE_SMS`** — Quick SMS opens the user's chosen messaging app via `ACTION_SENDTO` (`smsto:`).
- **NO `ACCESS_FINE_LOCATION` / `ACCESS_COARSE_LOCATION` / `ACCESS_BACKGROUND_LOCATION`**.
- **NO `RECORD_AUDIO` / `CAMERA`** — Voice audio is handled exclusively by the Android Telecom stack and modem.
- **NO `READ_EXTERNAL_STORAGE` / `READ_MEDIA_*` / `SYSTEM_ALERT_WINDOW` / `QUERY_ALL_PACKAGES`**.
- **NO `BLUETOOTH_CONNECT`** — On Android 14+, Bluetooth headset names and routing are obtained via Android Telecom's `CallEndpoint` APIs without requiring extra Bluetooth permissions.

---

## 2. Component Exposure & Attack Surface Review

| Component | `android:exported` | Protection / Rationale |
|---|---|---|
| `MainActivity` | `true` | Required for Launcher, `ACTION_DIAL`, and `tel:` `ACTION_VIEW` intents. Incoming `tel:` strings are sanitized via `DialStringFormatter.sanitizePasted(...)` (max 32 safe dial characters). |
| `PhonixInCallService` | `true` | Protected by `android:permission="android.permission.BIND_INCALL_SERVICE"` (system-only signature permission). Only Android Telecom can bind. |
| `CallActivity` | `false` | Internal-only Activity; unreachable by third-party apps. |
| `CallActionReceiver` | `false` | Internal-only BroadcastReceiver for notification `PendingIntent`s (`FLAG_IMMUTABLE`). Unreachable by third-party apps. |

---

## 3. Data Storage, Backup & Logging Hygiene

- **Zero Logcat Leakage:** Verified via static source scan — zero `android.util.Log.*`, `println`, or `printStackTrace()` calls exist in `app/src/main/java/`. Private phone numbers and contact names are never printed to logcat.
- **On-Device DataStore Protection:** Preferences (`themeMode`, `callPresentationStyle`, `hapticDialpadEnabled`, `preferredSimAccountId`, `favoriteContactIds`) are stored strictly in private app storage via Jetpack Preferences DataStore (`phonix_user_preferences`).
- **Cloud Backup Exclusion:** Hardened both `res/xml/backup_rules.xml` (API 24–30) and `res/xml/data_extraction_rules.xml` (API 31+) to explicitly exclude `datastore/`, `sharedpref`, and `database` from `<cloud-backup>` and `<device-transfer>` so preferences never leave the device.
- **Secrets & Signing Security:** Zero hardcoded API keys, tokens, or signing passwords in source control. Release signing reads exclusively from ephemeral GitHub Actions secrets (`SIGNING_KEYSTORE_BASE64`, `STORE_PASSWORD`, `KEY_PASSWORD`) and shreds the temporary keystore file after every build.
- **Zero Ads / Zero Trackers / Zero Analytics:** Audited `app/build.gradle.kts` — only official AndroidX, Material 3, Jetpack Compose, Lifecycle, Navigation, DataStore, and Kotlin Coroutines libraries are compiled into the app.

---

## 4. Performance, Battery & Crash-Hardening Review

- **Zero Main-Thread I/O:** Contacts queries, caller photo bitmap decoding, and Call Log queries execute off the main thread (`Dispatchers.IO`).
- **Smooth Activity Resume:** `MainViewModel.refreshContacts()` and `refreshCallHistory()` avoid flashing `Loading` states over already-loaded lists when returning to the app.
- **Battery-Aware Screen Management:** `CallActivity` keeps `FLAG_KEEP_SCREEN_ON` only during ringing/dialing phases (`INCOMING`, `CALL_WAITING`, `OUTGOING`) and clears it during active calls so Android's normal screen-off / proximity handling conserves battery and prevents accidental cheek touches.
- **Android 14+ Crash Prevention:** `CallNotificationManager` uses `NotificationCompat.CallStyle` only for incoming calls when `canUseFullScreenIntent()` is granted (with a `try/catch` fallback), and uses standard `CATEGORY_CALL` notifications for ongoing calls so `NotificationManagerService` never throws `IllegalArgumentException`.
- **Release Optimization:** Enabled R8 code shrinking (`isMinifyEnabled = true`) and resource shrinking (`isShrinkResources = true`) in `buildTypes.release` with safe Telecom keep rules in `app/proguard-rules.pro`.

---

## 5. Accessibility & Theme Readability Review

- **WCAG 2.1 Contrast Verified (`PhonixThemeAndAccessibilityTest`):**
  - **Midnight Amber:** `onBackground`/`background` > 16:1 (AAA), `onSurfaceVariant`/`surfaceContainer` > 9:1 (AAA), dark ink on `#F97316` primary controls > 6.5:1 (AA+).
  - **Crystal Light:** `onBackground`/`background` > 16:1 (AAA), `onSurfaceVariant`/`surfaceContainer` > 6.5:1 (AA+), burnt amber `primary` (`#9D4300`) on light surfaces > 5.5:1 (AA+) — verified across call timers, section headers, and call summary cards.
- **Touch Targets & Semantics:** Primary controls enforce `>= 48dp` minimum touch targets (`PhonixDimens.TouchTargetMin`), meaningful `contentDescription` labels, `LiveRegionMode.Polite` call status badges, and `rememberReducedMotionEnabled()` to disable pulsing animations when system animations are turned off.
- **Responsive Layouts:** `BoxWithConstraints` adapts between `PhonixFloatingBottomBar` (< 600dp) and `PhonixNavigationRail` (>= 600dp) with `widthIn(max = 600.dp)` and scrollable safety on compact viewports / large font scales.
