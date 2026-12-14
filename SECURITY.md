# Security & Release Signing Policy

## Reporting a Vulnerability
Report security or privacy issues privately to the repository maintainer before public disclosure.

## Strict Secret Hygiene
- Never commit upload keystores (`*.jks`, `*.keystore`), passwords, or `.env` files to Git.
- Debug CI builds (`.github/workflows/android-ci.yml`) require **zero** production secrets.
- Release builds (`.github/workflows/android-release.yml`) decode signing credentials exclusively inside the ephemeral GitHub Actions runner and remove the temporary keystore before the job finishes.

## Configuring Release Signing Secrets (GitHub Phone / Web)
Before triggering `.github/workflows/android-release.yml` for Google Play:

1. Generate an upload keystore (key alias `upload`) once on a trusted machine or Termux:
   ```bash
   keytool -genkeypair -v -keystore my-upload-key.jks -alias upload -keyalg RSA -keysize 2048 -validity 10000
   ```
2. Back up `my-upload-key.jks` securely offline (never upload it to the Git repository).
3. Base64-encode the keystore:
   ```bash
   base64 -w 0 my-upload-key.jks
   ```
4. In GitHub → **Settings → Secrets and variables → Actions → New repository secret**, add:
   - `SIGNING_KEYSTORE_BASE64`: the single-line base64 output
   - `STORE_PASSWORD`: your keystore password
   - `KEY_PASSWORD`: your `upload` key password
5. Trigger **Actions → Android Signed Release (APK + AAB)** (or push a tag like `v1.0.0`). Download `phonix-release-aab` for manual upload in Google Play Console.
