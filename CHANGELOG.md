# Changelog

All notable changes to PHONIX are documented in this file.

## [1.0.0-rc1] — Milestones 2–7: Complete Native Dialer Release Candidate
### Added
- **Milestone 2 — Default Dialer & Android Telecom:**
  - `PhonixInCallService` bound to real Android Telecom (`BIND_INCALL_SERVICE`, `IN_CALL_SERVICE_UI`, `IN_CALL_SERVICE_RINGING`).
  - `DefaultDialerManager` supporting `RoleManager.ROLE_DIALER` (API 29+) and `TelecomManager.ACTION_CHANGE_DEFAULT_DIALER` fallback (API 24–28), plus direct Default Apps restore shortcut.
  - `ACTION_DIAL` and `tel:` URI intent handling in `MainActivity` (`onCreate` and `onNewIntent`).
  - `CallStateMapper`, `AudioRouteController`, and `CallController` reflecting genuine Telecom call states and audio routes.
- **Milestone 3 — Real Keypad & Outgoing Calls:**
  - `TelecomRepository` placing real outgoing calls via `TelecomManager.placeCall()` with optional `EXTRA_PHONE_ACCOUNT_HANDLE` routing and automatic non-intercepted handoff for emergency numbers.
  - Dynamic `PhoneAccountRepository` querying active SIM / eSIM calling accounts via `TelecomManager` and `SubscriptionManager` with per-call dual-SIM chooser.
  - Live on-device T9 contact matching (`T9ContactMatcher`), explicit clipboard paste, and Save Contact system intent.
- **Milestone 4 — Incoming & Active Calls:**
  - Dedicated lock-screen `CallActivity` (`showWhenLocked`, `turnScreenOn`) switching dynamically between live `IncomingCallScreen`, `OutgoingCallScreen`, and `ActiveCallScreen`.
  - Real Answer, Decline, End, Mute/Unmute, Speaker, Wired Headset / Bluetooth audio route picker, live DTMF keypad (`playDtmfTone`), Hold/Resume (capability-gated), Swap/Merge (multi-call), Add Call, and genuine `connectTimeMillis` call timer.
  - `CallNotificationManager` (`NotificationCompat.CallStyle`) with Android 14+ `canUseFullScreenIntent()` check and `CallActionReceiver` for notification Answer/Decline/End.
  - Live "Return to ongoing call" banner inside `MainActivity` when returning to the dialer during an active call.
- **Milestone 5 — Contacts, Favorites & Role-Gated Call History:**
  - Real `ContactsRepository` (`ContactsContract`) for Contacts list, search, Contact Details (multi-number calling, SMS intent, Edit, Share), and caller display name lookup.
  - User-selected, locally ordered Favorites with move-up, move-down, remove, and quick call.
  - Strictly role-gated `CallHistoryRepository` (`CallLog.Calls`) with consecutive call grouping, All/Missed/Incoming/Outgoing filters, call-back, and user-confirmed deletion.
- **Milestone 6 — Public-Release Quality:**
  - Reduced-motion support (`ANIMATOR_DURATION_SCALE`), TalkBack live regions & content descriptions, 48dp+ touch targets, adaptive `NavigationRail` on wide screens, R8/ProGuard Telecom keep rules, and expanded JVM unit test suite (`DialStringFormatterTest`, `PhonixFoundationTest`, `T9ContactMatcherTest`, `TelecomMappingTest`).
- **Milestone 7 — Release Candidate:**
  - `.github/workflows/android-release.yml` for signed AAB & APK builds using GitHub Actions Secrets (manual Play upload, never auto-published), `.github/dependabot.yml`, `docs/PLAY_STORE_CHECKLIST.md`, `docs/QA_COMPATIBILITY_MATRIX.md`, updated `PRIVACY.md`, `SECURITY.md`, and phone-only `README.md`.

## [0.1.0-m1] — Milestone 1: Native Android Project Foundation
- Initial Kotlin + Jetpack Compose project, Midnight Amber & Crystal Light themes, bundled typography, adaptive launcher icon, 12 screen foundations, and debug CI workflow.
