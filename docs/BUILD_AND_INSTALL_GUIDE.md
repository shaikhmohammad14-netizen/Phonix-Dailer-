# PHONIX — Build, Signing & Install Guide (Android-Phone-Only + GitHub Actions)

This guide explains how to build, download, install, and sign PHONIX entirely via GitHub Actions (usable from an Android phone browser like your **Vivo V70 Elite**) as well as locally via Gradle.

---

## 1. Install the Debug APK Directly on Your Android Phone (No PC Required)

1. Push your latest PHONIX repository commits to GitHub (`main` or `master` branch).
2. On your Android phone, open GitHub → your PHONIX repository → **Actions** tab.
3. Wait for **Android Debug CI** (`.github/workflows/android-ci.yml`) to turn green. It automatically runs:
   - Gradle Wrapper validation (`gradle/actions/wrapper-validation@v5`)
   - JDK 21 setup + Android SDK license acceptance
   - All JVM & Robolectric unit tests (`./gradlew :app:testDebugUnitTest`)
   - Android Lint (`./gradlew :app:lintDebug`)
   - Debug APK build (`./gradlew :app:assembleDebug`)
4. Open the green run → scroll to **Artifacts** → download **`phonix-debug-apk`**.
5. Extract the ZIP in your phone's Files app and tap `app-debug.apk` to install.
6. Follow `docs/PHYSICAL_DEVICE_QA.md` (Section 3) to enable OriginOS permissions and test PHONIX safely.

---

## 2. Generate Your Private Upload Keystore & Signed Release AAB / APK

> **Security Rule:** NEVER commit `my-upload-key.jks`, passwords, or base64 keystore strings into your Git repository or source code.

### Step 1 — Create Your Upload Keystore (One-Time Setup)
Run this once in a secure local terminal (or Termux / PC with JDK installed):

```bash
keytool -genkeypair -v \
  -keystore my-upload-key.jks \
  -keyalg RSA \
  -keysize 2048 \
  -validity 10000 \
  -alias upload
```

Store `my-upload-key.jks` and both passwords safely in an encrypted password manager / offline backup.

### Step 2 — Convert Keystore to Base64
```bash
base64 -w 0 my-upload-key.jks > keystore.b64
```
*(On macOS: `base64 -i my-upload-key.jks | tr -d '\n' > keystore.b64`)*

### Step 3 — Add GitHub Actions Repository Secrets
In GitHub → **Repository Settings → Secrets and variables → Actions → New repository secret**, create these 3 secrets:

| Secret Name | Value |
|---|---|
| `SIGNING_KEYSTORE_BASE64` | Contents of `keystore.b64` (single-line base64 string) |
| `STORE_PASSWORD` | Your keystore store password |
| `KEY_PASSWORD` | Your `upload` key password |

Delete `keystore.b64` from your device once saved in GitHub Secrets.

### Step 4 — Trigger the Signed Release Workflow
1. In GitHub → **Actions** → select **Android Signed Release (APK + AAB)** (`.github/workflows/android-release.yml`).
2. Tap **Run workflow** (or push a version tag such as `v1.0.0`).
3. The workflow automatically:
   - Verifies secrets are present (without ever printing them)
   - Runs `./gradlew :app:testDebugUnitTest :app:lintDebug`
   - Builds R8-minified, resource-shrunk signed **Release AAB** (`:app:bundleRelease`) and **Release APK** (`:app:assembleRelease`)
   - Shreds the temporary keystore file from the runner (`rm -f my-upload-key.jks`)
   - Uploads 3 clearly named artifacts:
     - **`phonix-release-aab`** — Upload manually to Google Play Console (Internal Testing first)
     - **`phonix-release-apk`** — Install directly on your phone to test the R8 release build
     - **`phonix-r8-mapping`** — Upload `mapping.txt` to Google Play Console for readable crash stack traces

---

## 3. Local Gradle Commands Reference (JDK 21)

```bash
# Run unit tests
./gradlew :app:testDebugUnitTest

# Run Android Lint (Debug)
./gradlew :app:lintDebug

# Build installable Debug APK
./gradlew :app:assembleDebug

# Verify R8 Release compilation & shrinking (requires release signing env vars for final packaging)
./gradlew :app:minifyReleaseWithR8

# Build Signed Release AAB & APK (with KEYSTORE_PATH, STORE_PASSWORD, KEY_PASSWORD exported)
./gradlew :app:bundleRelease :app:assembleRelease
```
