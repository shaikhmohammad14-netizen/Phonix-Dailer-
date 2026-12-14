# PHONIX — Public-Release Android Dialer
## Google AI Studio + GitHub Master Build Specification

**Product name:** PHONIX  
**Tagline:** The next generation of calling.  
**Product type:** Native Android phone/dialer application  
**Primary objective:** Build a reliable, privacy-first Android dialer for public users, not a device-specific personal prototype.  
**Design source:** `stitch_phonix_android_phone_dialer.zip`  
**Primary target for initial device QA:** Vivo V70 Elite / OriginOS 7  
**Distribution goal:** Google Play-ready release, subject to policy review, testing, legal review, and Play Console approval.

---

# 0. Instructions to the AI coding agent — read first

You are building **PHONIX**, a real Android phone dialer intended for release to the public.

This is not a website, web app, PWA, desktop dashboard, visual-only prototype, or fake calling simulator. Deliver a native Android application using **Kotlin + Jetpack Compose** and Android's official Telecom framework.

The uploaded Stitch archive contains:
- `phonix_design_system.md`
- `phonix_home_recent_calls.html`
- `phonix_smart_dial_pad.html`
- `phonix_contacts.html`
- `phonix_contact_details.html`
- `phonix_favorites.html`
- `phonix_call_history.html`
- `phonix_incoming_call.html`
- `phonix_outgoing_call.html`
- `phonix_active_call.html`
- `phonix_settings.html`
- `phonix_sim_selection.html`
- `phonix_theme_selection.html`
- `phonix_app_icon.jpeg`
- One additional image asset.

**Inspect every supplied screen and the design-system file before implementation.** Treat the HTML as visual/design references, not as production Android code. Rebuild the layouts natively in Compose. Preserve the design language and screen intent; do not embed the HTML in a WebView.

## Non-negotiable rules

1. Do not create fake, simulated, or hardcoded cellular calls.
2. Do not use sample contacts, sample call logs, sample phone numbers, or fake SIM information in production screens. Preview/demo data must be clearly isolated from real user data and must never be mistaken for real device data.
3. Do not claim a feature is implemented until its real Android integration and tests exist.
4. Do not claim Play Store approval, policy compliance, or universal device compatibility.
5. Do not bypass Android permission, privacy, Telecom, battery, notification, or background-execution restrictions.
6. Do not collect, transmit, sell, or use contacts, phone numbers, call history, or call metadata for advertising.
7. Do not add ads, trackers, analytics SDKs, hidden network requests, or unnecessary permissions.
8. Do not hardcode a personal device model, carrier, phone number, country, or SIM label into app logic.
9. Do not use an Android WebView as a substitute for native dialer functionality.
10. If an API or feature is restricted, unavailable, carrier-dependent, OEM-dependent, or unsupported on a device, explain the limitation and provide a safe fallback.
11. Do not delete, overwrite, or restructure working files without first inspecting the repository.
12. Build incrementally. Keep the project compiling at every milestone.

---

# 1. Product vision and public-user requirements

PHONIX should feel like a premium, trustworthy, accessible phone app that ordinary Android users can understand immediately.

## Product principles

- **Reliable first:** calls and call controls are more important than decorative effects.
- **Privacy by default:** process personal data on-device wherever possible.
- **Honest functionality:** show only the call, network, SIM, caller-ID, and voicemail information actually provided by Android, the carrier, or an explicitly enabled service.
- **Accessible:** readable text, clear call actions, TalkBack labels, scalable fonts, and strong contrast.
- **Inclusive:** work across supported Android phones, screen sizes, languages, SIM configurations, and accessibility settings.
- **Battery-conscious:** no unnecessary polling, always-on services, or background location.
- **Transparent:** explain why a permission is requested immediately before the relevant user action.
- **User-controlled:** make PHONIX easy to leave and make it easy to restore another default dialer.

## Intended audience

Public Android users, including:
- Single-SIM and dual-SIM users.
- Users with different Android manufacturers and system skins.
- Users with small and large screens.
- Users who use larger fonts, TalkBack, switch access, or reduced motion.
- Users in different countries, languages, time zones, and number formats.

Do not assume every user has a SIM, mobile network, carrier voicemail, HD Voice, Wi-Fi Calling, Bluetooth device, or dual-SIM phone.

---

# 2. Brand and visual design system

## Brand

- App name: **PHONIX**
- Tagline: **The next generation of calling.**
- Create a recognizable launcher icon based on the supplied `phonix_app_icon.jpeg`.
- Keep the icon legible at small sizes and provide adaptive icon foreground/background assets.
- Do not use another company's logo, trademark, or confusingly similar visual identity.
- Before public release, conduct a name/trademark and store-listing availability check. The chosen name in this brief is a working product name, not a legal clearance.

## Design source

Read `phonix_design_system.md` and all twelve screen HTML files. Use their layout, hierarchy, color tokens, typography, spacing, rounded shapes, and component intent as the source of truth.

### Theme A — Midnight Amber

- Background: `#131316`
- On-background: `#F4F4F6`
- Surface: `#131316`
- Surface dim: `#0E0E11`
- Surface container low: `#1B1B1E`
- Surface container: `#1F1F22`
- Surface container high: `#2A2A2D`
- Surface container highest: `#353438`
- On-surface variant: `#C8C2BE`
- Primary container / amber glow: `#F97316`
- Amber bright: `#FB923C`
- Amber soft: `#F59E0B`
- Success: `#22C55E`
- Danger: `#EF4444`
- Outline variant: `#3D3835`

Use smoky translucent panels, subtle edge reflections, restrained ambient amber glow, and clear white text. Never reduce text contrast to make the glass effect stronger.

### Theme B — Crystal Light

- Background / surface: `#FBF8F4`
- On-background / on-surface: `#121A2B`
- Surface container low: `#F6F1EA`
- Surface container: `#EFE9DF`
- Surface container high: `#E8E0D4`
- Surface container highest: `#DDD3C5`
- On-surface variant: `#475267`
- Primary: `#9D4300`
- Primary container: `#F97316`
- Outline: `#7D7368`
- Outline variant: `#D5C9BA`

Use warm ivory frosted surfaces, dark navy text, amber accents, and readable control labels. Crystal Light must be fully usable in bright environments and at accessibility font scales.

### Typography

Use the supplied design system's type hierarchy:
- Red Hat Display for display numbers, caller names, and major headings.
- Instrument Sans for body text, settings, and contact lists.
- Red Hat Mono for phone numbers, SIM/network identifiers, and call timers.

Bundle licensed font files in the Android project if needed. Verify font licenses and offline availability. If custom fonts cannot be bundled correctly, use a high-quality system fallback. Do not depend on a live Google Fonts download for core UI rendering.

### Layout and shape

- Portrait-first reference width: 390 dp, but responsive across Android devices.
- Base spacing grid: 4 dp.
- Page horizontal margin: 16 dp.
- Typical rounded panels: 28 dp.
- Contact cards: 20 dp.
- Inner chips: 14 dp.
- Circular keypad keys and avatars: fully rounded.
- Keep navigation and important call actions reachable with one thumb.
- Respect status bar, navigation bar, cutouts, gesture insets, display cutouts, and edge-to-edge behavior.

### Motion

- Keypad tap spring: approximately 140 ms.
- Screen/panel entry: approximately 240 ms.
- Theme transition: approximately 200 ms.
- Use Compose spring animations with restrained motion.
- Respect Android animation scale and reduced-motion preferences.
- Haptics must be optional and user-controllable.
- Avoid blur, shaders, and continuous animations that cause heat, battery drain, or dropped frames.

---

# 3. Screens and user journeys

Implement all screens represented by the supplied Stitch files.

## 3.1 Home / Recent Calls

Reference: `phonix_home_recent_calls.html`

Required:
- PHONIX brand header.
- Current selected SIM indicator only when meaningful and available.
- Search entry point.
- Settings entry point.
- Optional speed-dial/favorite contacts, populated from actual user-selected contacts.
- Recent call list from actual permitted device/Telecom data.
- Filters: All, Missed, Outgoing, and Incoming.
- Call direction and missed-call indicators.
- Localized timestamps and durations.
- Empty state when there is no call history.
- Loading, permission-denied, and unavailable states.
- Floating bottom navigation: Recents, Contacts, Keypad, Favorites.

Do not ship the sample names, phone numbers, timestamps, or call records visible in the Stitch preview.

## 3.2 Smart Dial Pad

Reference: `phonix_smart_dial_pad.html`

Required:
- 0–9, `*`, `#`, and `+` where appropriate.
- Standard alphabet labels.
- Number entry and editing.
- Backspace; long-press to clear the entered number.
- Paste from clipboard only after an explicit user action.
- Smart contact matching using permitted on-device contact data.
- Search suggestions and clear no-match state.
- Add-to-contact flow using Android Contacts intents/provider.
- Call action through Android Telecom.
- Explicit SIM choice when supported and relevant.
- Correct localized number display without corrupting the actual dial string.
- DTMF behavior during a connected call, not merely keypad animation.

Never trigger a call merely because a suggestion is tapped accidentally. Provide a clear call action and handle emergency numbers through Android's supported system flow.

## 3.3 Contacts

Reference: `phonix_contacts.html`

Required:
- Read contacts only after permission is granted or through a user-selected system contact flow where appropriate.
- Search by name and number.
- Alphabetical sorting and fast-scroll support.
- Contact photos/initials.
- Favorites.
- Empty, loading, and permission-denied states.
- Create/edit contact using supported Android APIs or system intents.
- Do not silently modify or delete the user's address book.

## 3.4 Contact Details

Reference: `phonix_contact_details.html`

Required:
- Name and available contact photo.
- Phone numbers and labels.
- Call action.
- Message action only through an appropriate system intent; do not build an SMS client or request SMS permissions as part of this dialer.
- Video-call action only when an installed app/system capability can handle it; otherwise hide or explain unavailable state.
- Recent call activity only when permitted.
- Edit/share contact actions.
- Block/report controls only if supported by Android/carrier APIs and clearly explained. Do not display a fake block or spam-report success state.

## 3.5 Favorites

Reference: `phonix_favorites.html`

Required:
- User-selected favorite contacts.
- Reorder favorites.
- Quick call action.
- Remove favorite.
- Empty state and onboarding.
- Any speed-dial shortcut must be user-configurable and must confirm or clearly expose the call action.

Do not ship sample favorite people or fake speed-dial entries.

## 3.6 Call History

Reference: `phonix_call_history.html`

Required:
- All, Missed, Incoming, and Outgoing filters.
- Group repeated calls where appropriate.
- Show contact/name/number, direction, timestamp, duration, and SIM only when actually available.
- Call back.
- Open contact details.
- Delete individual entries or clear history only where the app has the required role and permission and the user explicitly confirms.
- Correct empty state.
- Do not fabricate carrier labels, HD badges, call duration, or SIM identity.

## 3.7 Incoming Call

Reference: `phonix_incoming_call.html`

Required:
- Incoming caller name/number where available.
- Contact photo or initials.
- Answer and decline.
- Optional quick response only if the platform and app role support it and the user explicitly enables it.
- Respect lock screen and notification behavior.
- Correct handling for unknown/private callers.
- No false “verified caller” badge.

## 3.8 Outgoing Call

Reference: `phonix_outgoing_call.html`

Required:
- Actual Telecom call state.
- Contact/number.
- Real call status such as dialing, ringing, connecting, active, disconnected, or failed when provided by Telecom.
- Mute/keypad/speaker controls only in valid call states.
- Selected account/SIM when available.
- Clear failure/retry behavior.

## 3.9 Active Call

Reference: `phonix_active_call.html`

Required:
- Actual call state and elapsed duration.
- Mute/unmute.
- Audio route/speaker.
- Bluetooth route where available.
- DTMF keypad.
- Hold/unhold only when supported by the call and Telecom.
- Add call through supported Telecom flows.
- End call.
- Multiple-call handling and switching when supported.
- Correct handling when another app/system component changes the call state.

Never simulate a timer or toggle a control visually without invoking the actual call API and reflecting the returned state.

## 3.10 Settings

Reference: `phonix_settings.html`

Required:
- Theme selection.
- Haptic dial pad toggle.
- SIM preferences where available.
- Caller ID/spam feature settings only if implemented and legally/policy compliant.
- Incoming-call presentation preferences.
- Accessibility preferences or shortcuts to system settings.
- Privacy information.
- Permissions status and rationale.
- About PHONIX, version, open-source notices, licenses, privacy policy, support contact, and diagnostics controls.
- Restore-default-dialer guidance.
- Clear user data controls where appropriate.

Do not include a Wi-Fi Calling switch that pretends to control carrier settings. Wi-Fi Calling is carrier/system controlled; at most, explain or link to the relevant system settings if available. Voicemail is carrier- and device-dependent; do not promise universal voicemail playback or visual voicemail.

## 3.11 SIM Selection

Reference: `phonix_sim_selection.html`

Required:
- Discover available calling accounts/subscriptions using supported Android APIs.
- Show only real available accounts.
- Respect device and carrier support.
- Allow user to select a preferred account where the platform permits.
- Support ask-every-time/default-account behavior only where supported.
- React to SIM removal, replacement, disabled subscription, and eSIM changes.
- Never hardcode the Stitch sample SIM names, phone numbers, 5G or VoLTE badges.
- Do not assume SIM 1/SIM 2 exist.

## 3.12 Theme Selection

Reference: `phonix_theme_selection.html`

Required:
- Midnight Amber and Crystal Light.
- Persist selection locally.
- Apply consistently to all app screens.
- Ensure both themes cover dialogs, menus, incoming/active calls, status/navigation bars, and error states.
- Any incoming/active-call visual presets shown in Stitch are optional presentation styles, not different calling implementations.
- Theme changes must never interrupt or reset an active call.

---

# 4. Native Android architecture

Use Kotlin and Jetpack Compose. Use a maintainable, testable architecture with clear separation of UI, Telecom, repositories, and platform adapters.

Suggested package namespace: `com.phonix.dialer` is provisional. Before the first public release, verify the final application ID and reserve it in the developer account. Application IDs are difficult to change after publishing; do not casually rename it later.

Suggested structure:

```text
app/
  src/main/
    AndroidManifest.xml
    java/com/phonix/dialer/
      PhonixApplication.kt
      MainActivity.kt
      core/
        common/
        result/
        permissions/
        accessibility/
        localization/
      data/
        contacts/
        callhistory/
        preferences/
        favorites/
      telecom/
        PhonixInCallService.kt
        TelecomRepository.kt
        CallController.kt
        CallStateMapper.kt
        AudioRouteController.kt
        PhoneAccountRepository.kt
      domain/
        model/
        repository/
        usecase/
      ui/
        navigation/
        components/
        theme/
        recents/
        keypad/
        contacts/
        contactdetails/
        favorites/
        history/
        incoming/
        outgoing/
        activecall/
        settings/
        simselection/
        themeselection/
      platform/
        contacts/
        notifications/
        intents/
      util/
    res/
      drawable/
      mipmap/
      values/
      values-night/
      xml/
  src/test/
  src/androidTest/
```

Use:
- MVVM with unidirectional UI state.
- Kotlin coroutines and Flow.
- Lifecycle-aware state collection.
- Repository interfaces and test fakes.
- Room only for app-owned data such as favorites and preferences if needed.
- DataStore for user settings.
- Android Contacts Provider and Telecom APIs for device data.
- Dependency injection only if it materially improves maintainability; keep it understandable.
- Version catalogs and pinned stable dependencies.
- No unnecessary network layer.

Avoid storing a second copy of call history or contacts unless there is a clear, disclosed reason. Do not persist sensitive data unnecessarily.

---

# 5. Real Telecom implementation — critical

Read and follow the official Android default phone application and `InCallService` documentation.

PHONIX must:
- Handle `Intent.ACTION_DIAL`, including `tel:` URIs.
- Request `RoleManager.ROLE_DIALER` using the official user-visible system flow.
- Implement a real `InCallService`.
- Provide both incoming-call and ongoing-call UI.
- Handle every call type surfaced by Android Telecom; do not assume every call is a SIM-based cellular call.
- Keep the `InCallService` binding valid and never return a null service binding.
- Use Telecom APIs and call objects to answer, reject, disconnect, hold, unhold, and manage calls only when supported.
- Use `TelecomManager.placeCall()` with correct account extras for default-dialer outgoing calls, following current Android guidance.
- Handle emergency calls through the platform's supported path. Never intercept, delay, or replace the preloaded system emergency-call experience.
- Reflect real call states in UI.
- Handle service reconnection, process recreation, multiple calls, and unexpected disconnection.
- Never use `ACTION_CALL` as a shortcut around the Telecom architecture.

Do not assume that taking the default dialer role grants every permission or every carrier capability. Use only APIs and permissions allowed for the current Android version and role state.

### Dual SIM and eSIM

- Query available phone accounts/subscriptions dynamically.
- Do not assume two subscriptions.
- Do not show fake SIM labels or network indicators.
- Use account handles and platform-supported selection mechanisms.
- Handle unavailable, disabled, removed, or changed subscriptions.
- Respect system defaults and user selection.
- Test with single SIM, dual physical SIM, eSIM, and no active subscription where test hardware is available.

### Audio and in-call controls

- Use supported Telecom call/audio APIs.
- Route audio through platform-supported mechanisms.
- Show only supported routes.
- Handle Bluetooth connect/disconnect and route changes.
- Do not show speaker/Bluetooth as active unless the system confirms it.
- Send DTMF only through the call API and only when supported.
- Expose hold/add-call only when supported by the active call and device.

### Incoming-call presentation

- Use Android Telecom and notification behavior correctly.
- Request full-screen intent capability only for the genuine incoming-call use case and only as allowed by the OS and distribution policy.
- Check `NotificationManager.canUseFullScreenIntent()` on relevant Android versions.
- If unavailable, provide a compliant high-priority call notification and an appropriate user path to system settings where permitted.
- Do not use full-screen intents for marketing, routine app navigation, or unrelated notifications.

---

# 6. Permissions and privacy — public release standard

Use the minimum permission set required by actual implemented features. Create a permission matrix documenting: permission, feature, when requested, Android version, default-dialer role requirement, and fallback if denied.

Potentially relevant permissions must be individually assessed, not automatically added:
- `READ_CONTACTS`
- `WRITE_CONTACTS` only if genuinely required by the chosen contact-edit implementation
- `READ_CALL_LOG` only when PHONIX is actively the default Phone handler and the feature requires it
- `WRITE_CALL_LOG` only if a documented core feature truly requires it and Play policy allows it
- `CALL_PHONE` only if required by the chosen call initiation path and platform role/API behavior
- `READ_PHONE_STATE` only if a feature truly needs it and no less-privileged API exists
- `POST_NOTIFICATIONS` on applicable Android versions
- `USE_FULL_SCREEN_INTENT` only for genuine incoming-call functionality and subject to OS and Play eligibility
- Bluetooth-related permissions only if the app implements a feature that requires them and current Android versions require them

Do not request:
- SMS permissions for a phone dialer.
- Location.
- Microphone or camera unless a separately justified, genuinely implemented feature requires them.
- Storage/media access for ordinary dialer functions.
- Accessibility Service.
- Overlay permission.
- Package-wide app visibility.
- Internet permission unless a clearly disclosed, necessary feature is implemented.

### Permission UX

- Explain each permission in plain language before triggering the system dialog.
- Request at the moment the user tries the related feature.
- Handle denial, “don't ask again”, revocation, and role removal.
- Never repeatedly nag.
- Provide a graceful limited mode.
- If the user removes PHONIX as default dialer, immediately stop using any permissions that are restricted to the default phone handler and disable dependent functionality.

### Data handling

- Contacts and call history remain on-device.
- No contact upload.
- No call-log upload.
- No sale or advertising use of personal data.
- No hidden analytics.
- No advertising ID.
- No third-party tracking SDKs.
- No background network traffic unless a separately documented optional feature needs it.
- Do not include an online caller-ID/spam database in the first public release unless privacy, security, legal basis, user consent, and Play policy requirements are fully addressed.
- If optional cloud features are added later, make them opt-in, disclose data fields, provide deletion controls, and publish an accurate privacy policy.
- Use secure storage for any genuinely sensitive app-owned settings.
- Avoid logging phone numbers, contact names, call metadata, tokens, or personal content in production logs.

Create a plain-language privacy policy and in-app privacy summary before public distribution. The policy must match actual code and SDK behavior; do not write claims that the implementation does not support.

---

# 7. Caller ID, spam, blocking, voicemail, and carrier features

These features are easy to overpromise. Implement only when the platform provides a legitimate supported route.

## Caller ID / spam

- Do not label a number “verified” unless a trustworthy, explainable verification source actually supports it.
- Do not fabricate a business identity or spam score.
- Do not silently upload unknown numbers or call history.
- A user-controlled local block list may be considered only through supported APIs and permissions.
- Carrier spam labels may be displayed only when supplied by the platform/carrier.
- Any future community reporting must be opt-in, privacy-reviewed, abuse-resistant, and legally reviewed.

## Call blocking

- Use supported Android call-screening or blocking APIs only if PHONIX qualifies and the user explicitly enables the relevant role/feature.
- Explain the consequence before enabling.
- Do not claim to block calls if the app merely hides a contact or changes a local list.

## Voicemail

- Carrier voicemail and visual voicemail vary by carrier, device, and region.
- Provide a system/carrier voicemail shortcut only when available.
- Do not invent voicemail messages or claim universal visual voicemail support.

## Wi-Fi Calling / HD / 5G / VoLTE

- These are carrier, subscription, device, and network capabilities.
- Do not implement fake toggles or badges.
- Do not claim PHONIX can enable or guarantee these services.
- Show information only when exposed by reliable platform APIs and explain when unavailable.

---

# 8. Public-user quality: accessibility, localization, and compatibility

## Accessibility

- Support TalkBack with meaningful labels and logical focus order.
- Do not rely on color alone for call direction or error states.
- Provide minimum touch targets consistent with Android accessibility guidance.
- Support system font scaling, including large fonts.
- Test Crystal Light and Midnight Amber contrast.
- Support keyboard/switch navigation where practical.
- Respect reduced motion and system animation scale.
- Haptic feedback must be optional.
- Announce call-state changes accessibly without repeatedly interrupting users.

## Localization

- Use Android resource strings; do not hardcode UI copy.
- Start with English and make the app ready for translation.
- Design for long translated labels and right-to-left layouts.
- Format dates, times, phone numbers, and durations using locale-aware APIs.
- Do not assume US number formats or `+1` examples from Stitch.
- Do not assume India-only usage even though the first device test is in India.

## Device compatibility

- Set and document a sensible minimum SDK after checking required Telecom APIs and target audience.
- Target the current Google Play required target SDK at release time.
- Handle Android version differences explicitly.
- Test multiple screen sizes, aspect ratios, density values, cutouts, gesture navigation, and three-button navigation.
- Test Pixel/AOSP behavior and at least one OEM-skinned device when possible.
- Treat Vivo V70 Elite / OriginOS 7 as the first reference device, not the only supported device.
- Do not promise every OEM will behave identically.

## Performance and battery

- No busy loops or aggressive polling.
- Use callbacks/Flow for call state where possible.
- Avoid excessive blur and large unbounded images.
- Use efficient lazy lists.
- Keep app startup fast.
- Test memory use and repeated call transitions.
- Ensure the UI remains responsive during an active call.

---

# 9. Public-release engineering and security

- Keep secrets, signing keys, keystores, passwords, API keys, and private credentials out of source control.
- Add `.gitignore` for local build output, local properties, keystores, signing files, IDE state, and generated secrets.
- Use GitHub Actions secrets for release signing.
- Never print secrets in workflow logs.
- Pin GitHub Actions to reviewed versions or commit SHAs where practical.
- Use Dependabot or an equivalent dependency update process.
- Review dependency licenses and known vulnerabilities.
- Enable R8/minification for release only after verifying reflection/serialization and Telecom behavior.
- Keep debug and release configurations separate.
- Do not ship debug logging or test-only data in release.
- Provide a user-visible app version and build number.
- Provide a support channel and a process for handling security reports.
- Add a software bill of materials or dependency inventory if practical.
- Make release artifacts reproducible where practical.

## Application ID

Use a provisional ID such as `com.phonix.dialer` only after confirming it is available and appropriate for the publisher. The final ID must be chosen before the first Play upload. Do not claim the ID is available without checking.

## Store readiness

Before Play submission:
- Complete Play Console app content declarations.
- Provide an accurate privacy policy URL.
- Complete Data safety based on actual code and SDK behavior.
- Declare sensitive permissions accurately.
- Provide app access instructions if any restricted area exists.
- Provide accurate screenshots and descriptions.
- Complete content rating and target-audience declarations.
- Review current Play policies for Phone/Call Log permissions, full-screen intents, user data, and default handler behavior.
- Do not claim Google Play approval until it is granted.

---

# 10. GitHub repository and phone-friendly build workflow

The user may work from an Android phone. Make the repository easy to operate from GitHub mobile/web and GitHub Actions.

## Expected repository

```text
PHONIX/
  .github/
    workflows/
      android-ci.yml
      android-release.yml
  app/
  gradle/
    wrapper/
  build.gradle.kts
  settings.gradle.kts
  gradle.properties
  gradlew
  gradlew.bat
  gradle/
    libs.versions.toml
  README.md
  CHANGELOG.md
  PRIVACY.md
  SECURITY.md
  LICENSE
  .gitignore
```

Include the complete Gradle wrapper files. Do not assume the user has a computer or Android Studio installed locally.

## CI workflow

Create `.github/workflows/android-ci.yml` that:
- Runs on push and pull request.
- Uses a supported JDK version compatible with the selected Android Gradle Plugin.
- Sets up Android SDK.
- Runs Gradle validation.
- Runs unit tests.
- Runs lint.
- Builds `assembleDebug`.
- Uploads the debug APK as a GitHub Actions artifact.
- Fails if compilation, tests, or lint checks fail according to the configured release gate.
- Does not require signing secrets for debug builds.

Use a reliable, maintained Android setup action and pin versions. Avoid deprecated workflow actions.

## Release workflow

Create `.github/workflows/android-release.yml` that:
- Runs only on a version tag or manual release dispatch.
- Uses GitHub Actions secrets for signing material.
- Decodes the keystore only inside the runner.
- Never commits or prints keystore/password data.
- Builds a signed release APK and, when configured, an Android App Bundle (AAB).
- Runs release checks before upload.
- Uploads artifacts for review; do not automatically publish to Google Play unless the user explicitly configures and approves that separate process.

Document the required secret names and setup steps in README without exposing values.

## Phone-only user instructions

Write the README for a beginner using an Android phone:
1. Open the GitHub repository.
2. Open the Actions tab.
3. Select the Android CI workflow.
4. Run workflow if manual dispatch is enabled, or push a commit.
5. Wait for the workflow to complete.
6. Open the successful run.
7. Download the APK artifact.
8. Extract the downloaded artifact if GitHub provides it as a ZIP.
9. Install the APK and review Android's install warning.
10. Test the app and report issues.

Explain that release signing and Play Console publishing are separate from debug APK testing.

---

# 11. Testing strategy and release gates

Do not call the project release-ready because it compiles once.

## Automated tests

### Unit tests
- Dial string normalization.
- Contact matching.
- Number formatting.
- Call-state mapping.
- SIM/account selection logic.
- Theme persistence.
- Permission/role state mapping.
- Empty and error states.

### UI tests
- Recents navigation.
- Contact search.
- Keypad entry and delete.
- Theme switching.
- Large font rendering.
- Accessibility labels.
- Permission denial paths.
- No-contact/no-history states.

### Instrumented/device tests
- Default dialer role request and removal.
- Incoming cellular call.
- Outgoing cellular call.
- Answer/reject/end.
- Mute/speaker.
- Bluetooth route where hardware exists.
- DTMF.
- Hold and add call where supported.
- Dual-SIM account selection.
- SIM removal/replacement.
- Background and lock-screen incoming-call behavior.
- App process recreation during call.
- Emergency-call handoff behavior through system-supported testing procedures; never place real emergency test calls.

Do not test emergency calling by dialing an emergency number. Use Android test environments and documented carrier/OEM test methods.

## Compatibility matrix

Record actual results for:
- Android API level.
- Manufacturer/model.
- Android skin/version.
- Single SIM / dual SIM / eSIM.
- Default dialer role granted/denied.
- Notification permission granted/denied.
- Full-screen intent allowed/denied.
- Font scale.
- Dark/light theme.
- Navigation mode.

Mark untested combinations clearly.

## Release gate

A release candidate must have:
- Successful clean build.
- Passing unit tests.
- Passing UI tests for core journeys.
- No unresolved critical/high security issue.
- No fake or misleading UI.
- Correct permission and role flows.
- Privacy policy and Data safety review.
- Real-device call tests on supported devices.
- Known limitations documented.
- Signed release artifact.
- Version and changelog.

---

# 12. Milestone implementation plan

Build in the following sequence. Keep the repository compiling after each milestone.

## Milestone 1 — Repository and design foundation
- Inspect all uploaded Stitch files.
- Create native Android project and package structure.
- Set up themes, typography, colors, spacing, reusable components.
- Implement navigation and all screen skeletons.
- Add app icon and adaptive icon.
- Add CI workflow.
- Use clearly labeled preview-only data only in design previews.

**Acceptance:** App installs, opens, navigates, and renders both themes. No calling behavior is claimed yet.

## Milestone 2 — Default dialer and Telecom foundation
- Manifest declarations.
- ACTION_DIAL handling.
- Default dialer role request.
- InCallService implementation.
- Real call state model.
- Incoming and ongoing call UI integration.
- Correct lifecycle and fallback behavior.

**Acceptance:** Device can grant PHONIX the default dialer role, and Telecom binds to the service correctly. Test real calls on a physical device.

## Milestone 3 — Real keypad and outgoing calls
- Keypad entry and editing.
- Contact matching.
- Telecom call placement.
- SIM/account selection where supported.
- Call state/error handling.

**Acceptance:** Real outgoing calls work on tested devices and selected SIM/account behavior is accurately reflected.

## Milestone 4 — Incoming and active call controls
- Incoming UI.
- Answer/reject.
- Active call.
- Mute/audio routes.
- DTMF.
- Hold/add call where supported.
- Notifications and lock-screen behavior.

**Acceptance:** Each displayed control changes actual call state and is tested on supported hardware.

## Milestone 5 — Contacts, favorites, and history
- Contacts.
- Search.
- Contact details.
- Favorites.
- Call history.
- Empty/permission-denied states.

**Acceptance:** No sample data leaks into production; permissions and data access are role/policy compliant.

## Milestone 6 — Public-user quality
- Accessibility.
- Localization readiness.
- Responsive layouts.
- Battery/performance review.
- Privacy and security review.
- Error handling.
- README and support documentation.

**Acceptance:** Core journeys pass the defined QA matrix.

## Milestone 7 — Release candidate
- CI and release workflows.
- Signed APK/AAB.
- Play policy checklist.
- Privacy policy/Data safety.
- Store assets.
- Changelog.
- Release notes.

**Acceptance:** Provide a release-candidate report. Do not publish automatically.

---

# 13. AI agent operating instructions and reporting

Before changing files:
1. Inspect the repository and identify whether it is empty or already contains work.
2. List the uploaded Stitch assets and inspect all twelve HTML screens.
3. Read `phonix_design_system.md`.
4. Report the detected project state and proposed implementation sequence.
5. Preserve existing user work.

For each milestone, report:
- Files created/changed.
- Functionality actually implemented.
- Permissions added and why.
- Tests executed and their results.
- Build command and build result.
- Known limitations.
- Exact next step.

When a build fails:
- Read the complete error.
- Fix the root cause.
- Re-run the failed task.
- Do not hide or suppress errors to claim success.

Do not dump an enormous amount of code into one response. Make coherent, reviewable file changes. If the environment cannot create or export a native Android project, state that limitation plainly and provide the complete source tree and exact files needed for GitHub Actions.

## First action to perform now

Inspect the uploaded `stitch_phonix_android_phone_dialer.zip` and the existing repository. Then create a short implementation plan and begin **Milestone 1 only**. Do not pretend the complete public-ready dialer is finished in one generation.

---

# 14. Official documentation and policy references

Use these official sources as implementation references and re-check them before release because Android and Google Play policies can change:

- Android — Build a default phone application: https://developer.android.com/develop/connectivity/telecom/dialer-app
- Android — `InCallService` API: https://developer.android.com/reference/android/telecom/InCallService
- Android — Android 14 behavior changes and full-screen intent access: https://developer.android.com/about/versions/14/behavior-changes-14
- Android — Full-screen intent notifications: https://developer.android.com/develop/ui/compose/notifications/create-notification
- Google Play — SMS and Call Log permissions policy: https://support.google.com/googleplay/android-developer/answer/16909972

**Policy note:** Call Log permissions are restricted. The app must be actively registered as the default Phone/Assistant handler before requesting restricted call-log permissions, and use must remain limited to the documented core purpose. Full-screen intent access is also restricted to eligible calling/alarm use cases on relevant Android versions. Confirm current rules in Play Console before submission.

---

# Final product standard

PHONIX should not merely look premium. It must be a trustworthy, usable, privacy-respecting public Android phone app.

**Reliability > visual effects.**  
**Real Telecom state > simulated interactions.**  
**User privacy > optional convenience.**  
**Accessibility > decorative complexity.**  
**Honest compatibility > unsupported promises.**

Build PHONIX for real people, real devices, and real calls.
