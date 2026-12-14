# PHONIX Privacy Policy (v1.0.0-rc1)

This privacy policy reflects the **exact runtime behavior and Android permissions** of PHONIX `1.0.0-rc1`.

## Core Commitment: Strictly On-Device
- **Zero Cloud Uploads:** PHONIX never transmits your contacts, phone numbers, call history, or call metadata off your device.
- **Zero Network Permission:** PHONIX does **not** declare `android.permission.INTERNET`. It cannot make background network requests.
- **Zero Ads & Trackers:** No advertising SDKs, no analytics SDKs, no crash-reporting uploaders, and no Advertising ID collection.
- **Zero Hidden Call Recording:** PHONIX does not record phone calls and does not request `RECORD_AUDIO`.

## Android Permissions Used & Why
PHONIX declares only the minimum permissions needed for a native Android Default Phone app:

| Permission | Purpose | When Requested | Fallback if Denied |
|---|---|---|---|
| `CALL_PHONE` | Place real outgoing calls via `TelecomManager.placeCall()` | When tapping Call | Shows clear explanation; emergency numbers still delegate to Android's system dialer |
| `READ_PHONE_STATE` | Query real active SIMs / Telecom calling accounts | When opening SIM Selection | Uses Android system default calling account |
| `READ_CONTACTS` | Display address book, Contact Details, Favorites, T9 keypad search, and caller display name | When tapping Grant Permission on Contacts | Direct keypad dialing still works; Contacts displays limited mode |
| `READ_CALL_LOG` | Display Recents and Call History from `CallLog.Calls` | **Only** after PHONIX is actively set as Android's Default Phone app | Zero reads performed; Recents/History stay empty with role/permission prompt |
| `WRITE_CALL_LOG` | Delete a single call log entry after explicit user confirmation | **Only** when PHONIX is Default Phone app and user confirms delete | Call history remains read-only |
| `POST_NOTIFICATIONS` | Display incoming and ongoing `CallStyle` notifications (Android 13+) | When enabling call notifications in Settings | Live calls still open `CallActivity` when foregrounded |
| `USE_FULL_SCREEN_INTENT` | Show incoming calls over the lock screen | System-managed on Android 14+ | Falls back to high-priority notification with Settings shortcut |

If you switch away from PHONIX as your Default Phone app in Android Settings, PHONIX immediately stops reading `CallLog.Calls`.

## Local Storage & Deletion
PHONIX stores only app preferences locally using Jetpack DataStore:
- Selected theme (`Midnight Amber` or `Crystal Light`)
- Call screen presentation style (`Aurora Glass`, `Full-Bleed Portrait`, or `Minimal Pill HUD`)
- Dialpad haptic feedback toggle
- Preferred SIM account identifier
- User-pinned favorite contact IDs and order

You can clear all PHONIX preferences anytime via **Settings → Clear Local PHONIX Preferences**, or uninstall PHONIX. Clearing preferences never deletes your Android contacts or system call log.
