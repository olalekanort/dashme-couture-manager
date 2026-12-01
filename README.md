# Dashme Couture Manager

**Create. Manage. Deliver.**

Dashme Couture Manager is a complete, offline-first native Android business management application built specifically for Nigerian fashion designers, bespoke ateliers, and tailoring studios. Designed in Dashme Couture's signature deep purple, royal purple, couture gold, and white palette, it keeps customer records, measurements, garment production, payments, staff, inventory, and reports organized directly on the owner's device.

---

## Screenshots

> Add real device screenshots under `docs/screenshots/` once captured from the installed APK.

| Dashboard | Customers & Measurements | Orders & Receipts | Finance & Reports |
| :---: | :---: | :---: | :---: |
| ![Dashboard](docs/screenshots/dashboard.png) | ![Measurements](docs/screenshots/measurements.png) | ![Orders](docs/screenshots/orders.png) | ![Finance](docs/screenshots/finance.png) |

---

## Key Features

- **Home Business Dashboard:** Live metrics computed directly from saved Room records—total customers, order pipeline counts, overdue alerts, outstanding balances, monthly revenue vs. expenses charts, upcoming deliveries, today's appointments, recent payments, and low-stock warnings.
- **Customer Management:** Auto-generated customer numbers (`DC-CUS-XXXX`), duplicate phone detection, customer photos via Android Photo Picker, one-tap Call & WhatsApp intents, and safe history-preserving archival.
- **Male & Female Measurement Books:** Dedicated tailoring categories (Blouse/Top, Corset, Skirt, Gown/Kaftan, Wrapper/Iro, Jumpsuit, Trouser, Senator, Agbada), custom measurement fields, Inches/CM conversion, measurement history, and copy-from-previous templates.
- **Garment Orders & Production Tracking:** Multi-item orders, fabric ownership tracking, reference photos, delivery deadlines, urgent flags, staff assignment, and step-by-step status history.
- **Payments, Balances & Receipts:** Advance/instalment/final payment recording, automatic balance updates inside database transactions, overpayment guard, and branded PDF receipt generation & sharing.
- **Apprentices & Staff:** Staff directory, daily attendance check-ins, lateness/fine tracking, learning progress, and assigned garment tasks.
- **Inventory & Appointments:** Fabric/haberdashery stock levels with usage logs and low-stock alerts; fitting & consultation scheduling with optional local `POST_NOTIFICATIONS` reminders.
- **Expenses, Reports & Exports:** Categorized studio expenses, financial/operations analytics charts, RFC-4180 CSV exports, and branded A4 PDF reports.
- **Owner Security & Local Backups:** Optional locally stored salted SHA-256 4-digit PIN lock, Light/Dark/System themes, and full local JSON backup & restore with optional AES-256 password encryption via Android Storage Access Framework (SAF).

---

## Offline-Only Architecture & Privacy Guarantee

Dashme Couture Manager is built strictly for a single owner-operated studio and works **100% offline**:

- **No `INTERNET` permission** is declared in `AndroidManifest.xml`.
- **No cloud database, no Firebase, no Google Sign-In, no subscriptions, and no external APIs.**
- All business data is persisted locally in **SQLite via Jetpack Room** (`dashme_couture.db`) and **Jetpack DataStore Preferences**.
- **Android Cloud Auto-Backup is disabled** (`android:allowBackup="false"`, explicit exclusions in `backup_rules.xml` and `data_extraction_rules.xml`) so sensitive client measurements and financial records never upload automatically to third-party cloud backup servers.
- Optional **Call** (`ACTION_DIAL`) and **WhatsApp** (`wa.me`) buttons hand off cleanly to apps already installed on the phone and are never required for core workflows.

---

## Requirements

- **OS:** Android 7.0 (Nougat, API 24) or higher
- **Target SDK:** Android 16 (API 36)
- **Architecture:** Kotlin, Jetpack Compose, Material Design 3, Room, DataStore, Navigation Compose

---

## How to Download & Install on an Android Phone (No PC Required)

Once a release has been published in GitHub Releases:

1. On your Android phone, open the repository's **Releases** page:  
   `https://github.com/<OWNER>/dashme-couture-manager/releases/latest` *(replace `<OWNER>` with your GitHub username or organization)*.
2. Under **Assets**, tap **`Dashme-Couture-Manager-v1.0.0-release.apk`** to download it.
3. Open the downloaded `.apk` file from your browser's **Downloads** notification or the phone's **Files** app.
4. If Android asks for permission, tap **Settings** and enable **"Allow from this source"** (Install unknown apps) for your browser or file manager, then navigate back.
5. Tap **Install**.
6. Once installation finishes, tap **Open** to launch **Dashme Couture Manager**.

---

## Updating to a Newer Version

- Before updating, create a quick local JSON backup inside **More -> Backup and Restore** as good studio practice.
- Download the new release `.apk` from GitHub Releases and tap **Update** when prompted.
- As long as all releases are signed with the same release keystore, Android preserves all your saved customers, measurements, orders, receipts, and settings across updates.

---

## Local Backup & Restore Guide

Because cloud auto-backup is intentionally disabled for privacy, back up your studio records regularly:

1. Open **More -> Backup and Restore**.
2. Optionally check **Encrypt backup with password (AES-256)** and enter a memorable password.
3. Tap **Export Full JSON Backup** and choose a safe location using the Android file picker (Downloads, SD card, USB OTG, or a personal folder).
4. To restore on the same or a new phone, install Dashme Couture Manager, go to **More -> Backup and Restore -> Select Backup File to Restore**, pick your `.json` backup, enter the password if encrypted, and confirm.

---

## Building From Source (Developers)

### Prerequisites
- JDK 17 (Temurin recommended)
- Android SDK (API 36, Build-Tools 35/36)

### Local Commands

```bash
# Run unit & Robolectric tests
./gradlew :app:testDebugUnitTest

# Build debug APK
./gradlew :app:assembleDebug
```

To build a locally signed release APK, configure environment variables matching `app/build.gradle.kts` (`KEYSTORE_PATH`, `STORE_PASSWORD`, `KEY_PASSWORD` with key alias `upload`) or pass Gradle injected signing properties:

```bash
./gradlew :app:assembleRelease \
  -Pandroid.injected.signing.store.file=/path/to/release-keystore.jks \
  -Pandroid.injected.signing.store.password=YOUR_STORE_PASSWORD \
  -Pandroid.injected.signing.key.alias=YOUR_KEY_ALIAS \
  -Pandroid.injected.signing.key.password=YOUR_KEY_PASSWORD
```

---

## Automated GitHub Releases & Signing Setup

This repository includes `.github/workflows/android-release.yml`, which automatically runs tests, builds the release APK, verifies its signature with `apksigner`, computes a SHA-256 checksum, and publishes a downloadable GitHub Release on every `v*` tag push or manual `workflow_dispatch` run.

### 1. Create a Release Keystore (Run Once on Your Local Machine)

> **Never commit `.jks` or `.keystore` files to Git.** They are already excluded in `.gitignore`. Keep an offline copy of your keystore and passwords in a secure password manager.

```bash
keytool -genkey -v \
  -keystore dashme-release-key.jks \
  -keyalg RSA \
  -keysize 2048 \
  -validity 10000 \
  -alias dashme_upload
```

### 2. Base64-Encode the Keystore

- **Linux / macOS:**
  ```bash
  base64 -w 0 dashme-release-key.jks > keystore.b64.txt
  ```
- **Windows PowerShell:**
  ```powershell
  [Convert]::ToBase64String([IO.File]::ReadAllBytes("dashme-release-key.jks")) | Out-File -Encoding ascii keystore.b64.txt
  ```

### 3. Add GitHub Repository Secrets

In your GitHub repository, open **Settings -> Secrets and variables -> Actions -> New repository secret** and create all four secrets:

| Secret Name | Value |
| :--- | :--- |
| `ANDROID_KEYSTORE_BASE64` | Full single-line Base64 contents from `keystore.b64.txt` |
| `ANDROID_KEYSTORE_PASSWORD` | Keystore password entered during `keytool` setup |
| `ANDROID_KEY_ALIAS` | Key alias (e.g. `dashme_upload` or `upload`) |
| `ANDROID_KEY_PASSWORD` | Key password entered during `keytool` setup |

Delete `keystore.b64.txt` after saving the secret.

### 4. Publish a Release

```bash
git tag v1.0.0
git push origin v1.0.0
```

Or open the **Actions** tab on GitHub -> **Android Release APK** -> **Run workflow**.

---

## Security & Privacy Notes

- No keystores, API keys, or sensitive credentials are stored in this repository.
- GitHub Actions decodes the keystore strictly into `$RUNNER_TEMP` during the release job and deletes it in an `if: always()` cleanup step.
- Verify downloaded APKs against the published `.sha256` file on the GitHub Release before sideloading.

---

## License

Copyright (c) 2026 Dashme Couture. Licensed under the [MIT License](LICENSE) — update `LICENSE` if you choose to switch to a proprietary or different license before publishing publicly.
