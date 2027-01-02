# Apna Hisaab

**An offline-first digital ledger and billing app for Android.**

Manage receivables, payables, cash flow, invoices and inventory in one place. Designed for Indian shops, traders, small businesses and personal accounts, with no ads or loan offers.

[![Android 7+](https://img.shields.io/badge/Android-7.0%2B-3DDC84?logo=android&logoColor=white)](https://developer.android.com/about/versions/nougat)
[![Kotlin](https://img.shields.io/badge/Kotlin-Android-7F52FF?logo=kotlin&logoColor=white)](https://kotlinlang.org/)
[![Compose](https://img.shields.io/badge/Jetpack_Compose-Material_3-4285F4?logo=jetpackcompose&logoColor=white)](https://developer.android.com/compose)
[![Build](https://github.com/AdityaChuhan-bot/Apna-Hisaab/actions/workflows/release.yml/badge.svg?branch=main)](https://github.com/AdityaChuhan-bot/Apna-Hisaab/actions/workflows/release.yml)
[![Release](https://img.shields.io/github/v/release/AdityaChuhan-bot/Apna-Hisaab?display_name=tag&label=Latest%20release)](https://github.com/AdityaChuhan-bot/Apna-Hisaab/releases)

[Releases](https://github.com/AdityaChuhan-bot/Apna-Hisaab/releases) · [Test builds](https://github.com/AdityaChuhan-bot/Apna-Hisaab/actions) · [Report a problem](https://github.com/AdityaChuhan-bot/Apna-Hisaab/issues)

## Screenshots

Demonstration data; not real customer records.

| Dashboard · Light | Dashboard · Dark | Customer accounts |
| :---: | :---: | :---: |
| <img src="docs/screenshots/dashboard_light.png" width="220" alt="Light mode dashboard with balance and cash flow" /> | <img src="docs/screenshots/dashboard_dark.png" width="220" alt="Dark mode dashboard" /> | <img src="docs/screenshots/customers.png" width="220" alt="Customer list and balances" /> |

| Party ledger | Entry form | Reports |
| :---: | :---: | :---: |
| <img src="docs/screenshots/party_ledger.png" width="220" alt="Party ledger history" /> | <img src="docs/screenshots/add_transaction.png" width="220" alt="Entry form with calculator" /> | <img src="docs/screenshots/reports.png" width="220" alt="Business reports" /> |

## Features

| Area | Capabilities |
| --- | --- |
| Dashboard | Net receivable/payable balance, seven-day cash flow and quick actions |
| Customer and supplier accounts | Search, contact import, opening balances, credit limits, due dates and archiving |
| Ledger | Credit/payment recording, settlement, inline calculator, payment references, bill photos, edit history and recycle bin |
| Cashbook | Cash in/out, categories, recurring templates and combined day book |
| Billing | GST/non-GST cash and credit invoices, paid/partial/unpaid status, payments, credit notes, HSN/SAC, CGST/SGST/IGST, branding and invoice numbering |
| Inventory | SKU and barcode scanning, purchase/sale prices, low-stock warnings, decimal quantities and stock movements |
| Multiple books | Separate accounts, transactions, invoices and stock for different businesses or personal records |
| Payments and reminders | UPI QR and handoffs, due-date digest, promise-to-pay, snooze and optional SMS/WhatsApp receipts |
| Reports | Receivables aging, payment-method totals, estimated monthly profit/loss, PDF and CSV exports, GST summary CSV |
| Backups and migration | Local/scheduled backups, optional AES-256-GCM encryption, folder mirroring, CSV/PDF/JSON import with preview |
| Security | PIN or biometric app lock, auto-lock timeout, optional recents-preview protection |
| Appearance | Light/dark/system themes, adjustable animations, reduce motion, English/Hindi/Hinglish, home-screen widget and app shortcuts |

Print invoices using compatible paired Bluetooth ESC/POS thermal printers (58 mm or 80 mm). Use the profit/loss and GST summaries as bookkeeping aids; review figures with your accountant before relying on them for formal reporting or tax filing.

## Installation & testing

- **Existing users:** use a [published release](https://github.com/AdityaChuhan-bot/Apna-Hisaab/releases) only when its signing certificate is compatible with your current installation.
- **Testers:** open a successful [Actions run](https://github.com/AdityaChuhan-bot/Apna-Hisaab/actions), download `apna-hisaab-qa-build-N`, extract `Apna-Hisaab-QA.apk` and install **Apna Hisaab QA** alongside the live app.
- The QA variant has a distinct application ID (`com.aistudio.khatapro.v9k2mx.qa`), independent app-private data and no release updater, direct SMS or APK installation permission. Use fictional customers and transactions. Do not import live records, send actual payment requests or uninstall the live app to run QA.

Temporary Android debug signing keys may differ between builds. If a QA update cannot install over a previous QA build, reinstall **only the disposable QA app**. Never uninstall your live ledger merely to install a test build.

## Local data, privacy & safety

Ledger data is stored on your device using Room and DataStore. Core bookkeeping does not require an internet connection or account. Optional update checks, external UPI/WhatsApp apps, system speech recognition and SMS can involve network services outside the app.

- Export a verified backup before reinstalling or transferring the live application.
- **JSON backup files contain attachment paths, not photo bytes.** Preserve original bill photos separately before migrating records.
- If enabled, the app checks GitHub Releases for updates and displays a notification. Downloading an update requires a user action; package identity, signer and version are checked before opening Android's installer.
- App lock protects access to the app UI. Do not treat it as a substitute for device encryption or a strong device passcode.

### Permissions

| Permission | Purpose |
| --- | --- |
| Internet, network state | Optional GitHub release checks and manual APK downloads |
| Notifications | Update and due-date notifications |
| Install packages | User-approved installation of verified updates; absent in QA |
| Biometric | Optional app unlock |
| Camera | Offline inventory barcode and QR scanning |
| Bluetooth | Connect to supported paired thermal printers |
| Send SMS | Optional direct SMS through the device's SIM; absent in QA |

Android system pickers handle supported photo, contact and file selection, and the system speech recognizer handles voice entry.

### SMS charges

Direct SMS may incur mobile-operator charges. Apna Hisaab does not provide free SMS credits or pay carrier fees. The charge depends on the user's plan, destination, roaming status and message length; long or Unicode messages can count as multiple segments. Review the recipient and message before sending. WhatsApp is a separate internet-based service and may incur data charges. Decline the optional SMS permission if you wish to avoid direct-SMS charges.

## Development

| Component | Technology |
| --- | --- |
| App | Kotlin, Jetpack Compose, Material 3 |
| Storage | Room/SQLite, Preferences DataStore |
| Scanning | CameraX, ZXing |
| Platform integration | AndroidX Biometric, JobScheduler, Photo Picker, FileProvider |
| Document import | PDFBox |
| Android support | min SDK 24, target SDK 36, compile SDK 36.1 |
| CI | GitHub Actions, JDK 21, Gradle, unit tests, normal and QA APK artifacts |

Use Android Studio with JDK 21 and Android SDK 36.1. From a checkout:

```bash
git clone https://github.com/AdityaChuhan-bot/Apna-Hisaab.git
cd Apna-Hisaab
# Generate a disposable local debug key if debug.keystore does not exist.
# Never replace an existing compatible key or commit a private signing key.
keytool -genkeypair -keystore debug.keystore -storepass android \
  -alias androiddebugkey -keypass android -dname "CN=Android Debug,O=Android,C=US" \
  -keyalg RSA -keysize 2048 -validity 10000

./gradlew :app:testDebugUnitTest
./gradlew :app:assembleQa
./gradlew :app:assembleDebug
```

The disposable local signing key is for test installs only. Keep the existing AI Studio signing configuration intact.

### CI and release policy

[Build & Release APK](.github/workflows/release.yml) runs automated unit tests, builds both APK variants, verifies package separation and uploads test reports. CI publishes a release only on `main` when the compatible persistent debug key is explicitly configured via the repository secret `APNA_HISAAB_DEBUG_KEYSTORE_BASE64` (alias `androiddebugkey`, password `android`). Otherwise it uses a temporary signing key and the APK is a fresh-install test build, not a production/Play Store-signed release.

Never commit the key itself. Check signing-certificate compatibility before enabling publishing. CI uses the run number for build versioning and preserves previous releases.

For bug reports, include the app build number, Android version, steps to reproduce, expected and actual behaviour. Remove customer names, phone numbers, transaction details and other personal information from attached screenshots or logs.
