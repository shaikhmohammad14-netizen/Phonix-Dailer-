# PHONIX — Physical Device QA Plan & Compatibility Matrix (Milestone 10)

> **Honesty & Hardware Verification Notice:**
> Cloud build environments do **not** have a physical SIM radio, cellular modem, Bluetooth HFP audio hardware, or an Android Emulator. Therefore, **zero physical-device tests are falsely marked as completed**. Every physical SIM, OEM, lock-screen, and audio-routing test below starts as `NOT TESTED` until executed and signed off on real Android hardware.

---

## 1. Status Legend

| Status | Meaning |
|---|---|
| `NOT TESTED` | Requires physical Android hardware / SIM / carrier verification; not yet executed. |
| `AUTOMATED TESTED` | Pure logic, state mapping, permissions, theme contrast, or navigation verified by automated JVM unit tests. |
| `PHYSICAL DEVICE TESTED` | Verified end-to-end on real Android hardware with an active SIM / carrier line. |
| `FAILED` | Defect reproduced on hardware; requires fix before release. |
| `NOT SUPPORTED` | Feature or API is unavailable on that specific device/carrier/Android version. |

---

## 2. OEM Compatibility Matrix (Current Honest State)

| # | Test Area | Automated Logic | Vivo V70 Elite (OriginOS) | Google Pixel (Android 14–16) | Samsung Galaxy (One UI) | Other Android 7.0–16 |
|---|---|---|---|---|---|---|
| 1 | Default Phone Role (`ROLE_DIALER`) | `AUTOMATED TESTED` | `NOT TESTED` | `NOT TESTED` | `NOT TESTED` | `NOT TESTED` |
| 2 | Incoming SIM Calls | `AUTOMATED TESTED` | `NOT TESTED` | `NOT TESTED` | `NOT TESTED` | `NOT TESTED` |
| 3 | Outgoing SIM Calls (`TelecomManager.placeCall`) | `AUTOMATED TESTED` | `NOT TESTED` | `NOT TESTED` | `NOT TESTED` | `NOT TESTED` |
| 4 | Answer & Reject (including Quick Reply) | `AUTOMATED TESTED` | `NOT TESTED` | `NOT TESTED` | `NOT TESTED` | `NOT TESTED` |
| 5 | Live Call Duration Timer | `AUTOMATED TESTED` | `NOT TESTED` | `NOT TESTED` | `NOT TESTED` | `NOT TESTED` |
| 6 | Mute & Unmute | `AUTOMATED TESTED` | `NOT TESTED` | `NOT TESTED` | `NOT TESTED` | `NOT TESTED` |
| 7 | Speakerphone Toggle | `AUTOMATED TESTED` | `NOT TESTED` | `NOT TESTED` | `NOT TESTED` | `NOT TESTED` |
| 8 | Bluetooth Audio Routing (`CallEndpoint` / HFP) | `AUTOMATED TESTED` | `NOT TESTED` | `NOT TESTED` | `NOT TESTED` | `NOT TESTED` |
| 9 | DTMF Keypad (180ms tone duration on IVR) | `AUTOMATED TESTED` | `NOT TESTED` | `NOT TESTED` | `NOT TESTED` | `NOT TESTED` |
| 10 | Hold & Resume | `AUTOMATED TESTED` | `NOT TESTED` | `NOT TESTED` | `NOT TESTED` | `NOT TESTED` |
| 11 | Call Waiting (Hold & Answer / End & Answer) | `AUTOMATED TESTED` | `NOT TESTED` | `NOT TESTED` | `NOT TESTED` | `NOT TESTED` |
| 12 | Multiple Calls (Swap & Merge / Conference) | `AUTOMATED TESTED` | `NOT TESTED` | `NOT TESTED` | `NOT TESTED` | `NOT TESTED` |
| 13 | Dual SIM / Single SIM / eSIM Routing | `AUTOMATED TESTED` | `NOT TESTED` | `NOT TESTED` | `NOT TESTED` | `NOT TESTED` |
| 14 | Lock-Screen Incoming Call Display | `NOT TESTED` | `NOT TESTED` | `NOT TESTED` | `NOT TESTED` | `NOT TESTED` |
| 15 | Screen-Off & Pocket/Ear Behavior | `NOT TESTED` | `NOT TESTED` | `NOT TESTED` | `NOT TESTED` | `NOT TESTED` |
| 16 | Incoming & Ongoing Call Notifications | `AUTOMATED TESTED` | `NOT TESTED` | `NOT TESTED` | `NOT TESTED` | `NOT TESTED` |
| 17 | App Restart / Process Rebind During Live Call | `NOT TESTED` | `NOT TESTED` | `NOT TESTED` | `NOT TESTED` | `NOT TESTED` |
| 18 | Cellular Network Loss / Call Drop Recovery | `NOT TESTED` | `NOT TESTED` | `NOT TESTED` | `NOT TESTED` | `NOT TESTED` |
| 19 | Emergency Calling Handoff (Never Intercepted) | `AUTOMATED TESTED` | `NOT TESTED` | `NOT TESTED` | `NOT TESTED` | `NOT TESTED` |
| 20 | Permission Denial & Recovery Flow | `AUTOMATED TESTED` | `NOT TESTED` | `NOT TESTED` | `NOT TESTED` | `NOT TESTED` |

---

## 3. Exact Step-by-Step Testing Guide for Vivo V70 Elite (OriginOS)

Follow these exact steps directly on your **Vivo V70 Elite** (no PC required):

### Step A — Download & Install the Debug APK
1. Open GitHub on your Vivo V70 Elite browser (or GitHub mobile app) and navigate to your repository → **Actions** tab.
2. Open the latest green **Android Debug CI** workflow run.
3. Under **Artifacts**, tap **`phonix-debug-apk`** to download the ZIP file.
4. Open Vivo **Files**, tap the downloaded ZIP to extract `app-debug.apk`, then tap `app-debug.apk` to install (if prompted, allow **Install unknown apps** for your browser/Files app).

### Step B — Configure OriginOS Background & Lock-Screen Permissions
OriginOS applies aggressive background restrictions to third-party dialers. Before testing incoming calls on a locked screen, check these exact OriginOS settings:
1. Open **Settings → Apps → See all apps → PHONIX**.
2. Tap **App battery usage** (or **Battery**) → select **Unrestricted** / **Allow high background power consumption**.
3. Tap **Permissions → Autostart** (if shown on your OriginOS build) → enable **Autostart** for PHONIX.
4. Tap **Notifications** → confirm **Notifications** are ON, and verify **Incoming calls** channel is set to **Pop on screen** and **Lock screen: Show sensitive content**.
5. Tap **Other permissions / Special app access → Full-screen notifications** (Android 14+ `USE_FULL_SCREEN_INTENT`) → confirm **Allow** for PHONIX.
6. Also check **Settings → Apps → Default apps → Phone app** → select **PHONIX** (or trigger it directly inside PHONIX → **Settings → Default Phone App**).

### Step C — Inspect All 7 Stitch Screens Safely First (DEMO Mode)
1. Open PHONIX → **Settings → PHONIX UI Studio → Call Screen Preview**.
2. Verify the top **`DEMO PREVIEW · NOT A REAL CALL`** banner is clearly visible.
3. Cycle through all 7 screens (**Incoming**, **Outgoing**, **Active**, **Call Waiting**, **Multi-Call**, **Conference**, **Call Ended**).
4. Toggle **Midnight Amber** and **Crystal Light** (moon/sun icon) and **Aurora / Portrait / Minimal** (style pill) on every screen.
5. Tap **Hide Bar** if you want clean screenshots for Play Store listing review, then tap **Exit**.

### Step D — Execute the 20 Physical Test Procedures (Section 4)
Use a second phone to call your Vivo V70 Elite and verify every test case below.

### Step E — Restore Your Stock Vivo Dialer Anytime
Open **PHONIX → Settings → Switch / Restore Default Dialer** (or Android **Settings → Apps → Default apps → Phone app**) and select the stock **Phone** app.

---

## 4. Detailed Test Procedures (All 20 Mandatory Cases)

1. **Default Phone Role:** Open PHONIX → tap **Settings → Default Phone App** → accept Android's `ROLE_DIALER` dialog → verify status updates to *PHONIX is currently your default Phone app* and **Recents** unlocks after granting Call Log access.
2. **Incoming SIM Calls:** Lock screen and call the test device from another phone → verify **PHONIX Incoming Call UI** displays caller name (if saved in Contacts) or phone number, pulsing amber ring, and SIM badge.
3. **Outgoing SIM Calls:** Enter a real test number on **Keypad** → tap Call → grant `CALL_PHONE` if prompted → verify **PHONIX Outgoing Call UI** transitions cleanly through *Dialing…* → *Connected* (Active Call UI).
4. **Answer & Reject:** On an incoming call, test **Answer** (audio establishes both ways), **Decline** (caller hears busy/voicemail, transitions cleanly to **Call Ended UI**), and **Message** quick reply (declines with carrier message where supported).
5. **Call Duration:** Keep a call active for at least 65 seconds → confirm the `Red Hat Mono` timer increments accurately (`00:00` → `01:05`) and matches **Call Ended UI** summary duration.
6. **Mute & Unmute:** During an active call, tap **Mute** → confirm button highlights amber, far end cannot hear your microphone, and unmuting restores audio immediately.
7. **Speaker:** During an active call, tap **Speaker** → confirm audio switches cleanly to loudspeaker and back to earpiece without distortion.
8. **Bluetooth Audio:** Connect a Bluetooth headset/earbuds → during an active call, verify Bluetooth audio route activates automatically or via **Bluetooth** route dialog (on Android 14+, verify real headset name appears in route sheet).
9. **DTMF:** Call your carrier's IVR / voicemail number → tap **Keypad** during the active call → press menu digits (e.g., `1`, `2`, `#`) → verify the remote IVR system recognizes every digit cleanly.
10. **Hold & Resume:** Tap **Hold** during an active call → confirm *Call on Hold* pill appears, remote party is placed on hold, and tapping **Resume** restores two-way voice. *(Mark `NOT SUPPORTED` if carrier disables hold.)*
11. **Call Waiting:** While on an active call, place a second incoming call to the device → verify **Call Waiting UI** appears with current active line strip + incoming caller → test **Decline**, **Hold & Answer**, and **End & Answer**.
12. **Multiple Calls & Conference:** Hold Call 1 and answer/add Call 2 → verify **Multiple Call UI** shows both lines → test **Swap Calls** and **Merge** → if carrier supports 3-way merge, verify **Conference Call UI** lists participants with **Separate** and **Remove** actions.
13. **Dual SIM / Single SIM / eSIM:** Open **Settings → SIM & Calling Accounts** → grant `READ_PHONE_STATE` → verify exact active SIM(s)/eSIM(s) appear → set preferred SIM and verify outgoing call uses it; test **Ask / System Default**; test disabling an eSIM or removing SIM 2 to verify graceful fallback.
14. **Lock-Screen Behavior:** Lock phone with PIN/fingerprint → receive incoming call → verify **Incoming Call UI** wakes the screen over the lock screen without requiring unlock, and answering stays accessible over lock screen.
15. **Screen-Off Behavior:** Press power button / hold phone to ear during an active earpiece call → verify screen turns off (no accidental cheek presses on Hold/Mute/End) and wakes cleanly when moved away or power button is pressed.
16. **Notifications:** Press Home during an active call → verify ongoing `CATEGORY_CALL` notification appears with caller name, live chronometer, **Mute**, and **End Call** actions (zero crash on Android 14–16!) → tap notification to return to **CallActivity**; also verify **Return to Call** green banner inside PHONIX.
17. **App Restart During Calls:** Swipe PHONIX away from Android Recents while a call is active → verify call audio does NOT drop, notification remains active, and tapping the notification or reopening PHONIX re-binds to the live call cleanly.
18. **Network Loss:** Enable Airplane Mode or move out of cellular coverage during a call → verify Telecom disconnect transitions cleanly to **Call Ended UI** and closes without hanging or crashing.
19. **Emergency Calling Behavior:** *(Do NOT place a false emergency call!)* Type your local emergency number on the Keypad (or verify via automated test) — verify PHONIX hands emergency numbers directly to Android's system emergency dialer (`ACTION_DIAL`) without intercepting or delaying them.
20. **Permission Denial & Recovery:** Deny `READ_CONTACTS`, `READ_CALL_LOG`, `CALL_PHONE`, `READ_PHONE_STATE`, and `POST_NOTIFICATIONS` one by one → verify zero crashes, clear empty/permission-required explanations, and clean recovery when granted later via prompt or **Settings → App Permissions**.

---

## 5. OEM-Specific Notes to Watch During QA

- **Vivo OriginOS:** Watch for OriginOS background process freezing and custom "Display on lock screen" permission toggle under App Info → Permissions.
- **Samsung One UI:** Verify Samsung's "Call display while using apps" setting does not suppress `CallActivity` when PHONIX is the default Phone app; verify Dual SIM highlight colors.
- **Google Pixel (Android 14–16):** Verify Android 14+ `CallEndpoint` Bluetooth device names and `USE_FULL_SCREEN_INTENT` toggle under Special App Access.
