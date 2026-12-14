# KhataPro

**A clean, 100% offline-first digital Khata (business ledger) for Android — zero ads, zero clutter, built with Jetpack Compose and Liquid Glass UI.**

[![Kotlin](https://img.shields.io/badge/Kotlin-2.4.21-7F52FF?logo=kotlin&logoColor=white)](https://kotlinlang.org/)
[![Jetpack Compose](https://img.shields.io/badge/Jetpack_Compose-Material_3-4285F4?logo=jetpackcompose&logoColor=white)](https://developer.android.com/compose)
[![Min SDK](https://img.shields.io/badge/Min_SDK-24%2B-3DDC84?logo=android&logoColor=white)](https://developer.android.com/about/versions/nougat)
[![Latest Release](https://img.shields.io/github/v/release/AdityaChuhan-bot/Khatapro?display_name=tag&label=Latest%20Release&color=0B1F3A)](https://github.com/AdityaChuhan-bot/Khatapro/releases)

---

## About

I built **KhataPro** because I could — and because I was tired of OKCredit's ads and cluttered UI. It is a fast, native Android ledger for shopkeepers, wholesalers, and small businesses who want reliable customer and supplier accounting without pop-ups, upsells, or forced cloud sign-ins. Every balance is stored locally in exact integer paise inside SQLite (Room) with zero tracking, zero ads, and full offline control.

---

## Dashboard — Light & Dark Mode

*All screenshots below use illustrative dummy shop data only.*

| Dashboard (Light — Liquid Glass) | Dashboard (Dark — Liquid Glass) |
| :---: | :---: |
| <img src="docs/screenshots/dashboard_light.png" width="280" alt="KhataPro Dashboard Light Mode" /> | <img src="docs/screenshots/dashboard_dark.png" width="280" alt="KhataPro Dashboard Dark Mode" /> |

- Deep Navy Liquid Glass net balance hero card with a live **7-Day Flow** Bezier sparkline and receivable/payable KPI breakdown.
- One-tap quick actions (**Give Credit**, **Receive Payment**, **Add Customer**, **Add Supplier**), **Today's Activity** summary, monthly totals, and direct access to **UPI QR**, **Reports**, **Cashbook**, and **Bulk Reminders**.

---

## Features

### Customers & Suppliers

| Customers List | Highlights |
| :---: | :--- |
| <img src="docs/screenshots/customers.png" width="260" alt="KhataPro Customers List" /> | - Dedicated **Customers** and **Suppliers** tabs with live **You'll Get / You'll Give** totals.<br>- Instant search by name, phone, or note, plus sorting (**Recent**, **Highest Balance**, **Name A–Z**) and **Archive / Restore**.<br>- Quick import from device contacts, custom profile photos, categories, and opening balances. |

### WhatsApp-Style Party Ledger

| Party Ledger | Highlights |
| :---: | :--- |
| <img src="docs/screenshots/party_ledger.png" width="260" alt="KhataPro Party Ledger" /> | - Chronological, date-grouped chat bubbles (`You Gave ₹` on the right, `You Got ₹` on the left) with running balance after every entry.<br>- **One-tap Settle ₹0** atomically posts the exact balancing entry to clear an account.<br>- Quick access to **Due Date**, **PDF Statement**, **UPI Collect**, call/SMS/WhatsApp shortcuts, and tap-any-bubble editing with Undo snackbar. |

### Add / Edit Transaction & Built-In Calculator

| Add Transaction Sheet | Highlights |
| :---: | :--- |
| <img src="docs/screenshots/add_transaction.png" width="260" alt="KhataPro Add Transaction Bottom Sheet with Built-In Calculator" /> | - Frosted Liquid Glass modal sheet with a **built-in arithmetic calculator** (`12*350+300 → ₹4,500`) and formula-saving support.<br>- Payment method chips (**Cash**, **UPI**, **Bank Transfer**, **Cheque**, **Card**, **Other**), custom date/due-date pickers, quick note presets, bill photo attachment (zero-permission Photo Picker), and a 30-second duplicate-entry guard. |

### Transactions & Immutable Audit Trail

| Full Ledger View | Highlights |
| :---: | :--- |
| <img src="docs/screenshots/transactions.png" width="260" alt="KhataPro Transactions Screen" /> | - Full-ledger view with instant search across party name, phone, amount, note, and UTR/reference number.<br>- Period and direction filter chips (**All Time**, **Today**, **7 Days**, **This Month**, **You Gave**, **You Got**) with live **Filtered Given / Filtered Received** totals.<br>- Dedicated **Audit Trail** tab logging every create, edit, delete, settlement, and archive action locally. |

### Reports, Statements & Exports

| Business Reports | Highlights |
| :---: | :--- |
| <img src="docs/screenshots/reports.png" width="260" alt="KhataPro Reports Screen" /> | - Period and custom date-range filtering with **Net Cash Flow** and **Collection by Method** breakdowns.<br>- Export formatted **PDF statements**, **CSV spreadsheets**, or **Print** directly from Android Print Framework.<br>- Quick jump buttons to **Bills (GST Invoices)**, **Stock (Inventory)**, and **UPI QR**. |

### Liquid Glass UI & Customizable Animations

| Appearance → Animations | Highlights |
| :---: | :--- |
| <img src="docs/screenshots/settings_animations.png" width="260" alt="KhataPro Settings Appearance and Animations" /> | - **Navy Platinum Liquid Glass** design built with GPU-cached translucent surfaces, refractive borders, and multi-stop ambient gradients (`drawWithCache`) for smooth 60–120fps rendering on API 24+ with zero offscreen blur overhead.<br>- Full **Appearance → Animations** controls persisted in DataStore: **Master Toggle**, **Transition Style** (**Fade**, **Slide**, **Glass Morph**), **Animation Speed** (**Slow**, **Normal**, **Fast**), and **Reduce Motion**.<br>- Adaptive layout with GPU-translated scroll-hiding bottom `NavigationBar` on phones, `NavigationRail` on tablets/foldables (`≥ 600dp`), and high-refresh-rate unlock (90Hz/120Hz/144Hz). |

### Additional Built-In Business Tools

- **OKCredit & Backup Import Wizard**: Forensic multi-file import for OKCredit PDF statements (via PDFBox-Android), CSV ledgers, and JSON backups with preview and duplicate-handling policies.
- **Daily Cashbook**: Track daily Cash In / Cash Out with running balance, categories, and CSV export.
- **UPI QR, GST Billing, Inventory & Business Card**: Generate dynamic or custom merchant UPI QR codes, create itemized GST PDF invoices, track product stock & low-stock alerts, and share a digital shop card.
- **Payment Receipts & Reminders**: Optional **Auto Direct SMS** and **Auto WhatsApp** receipts configured in Settings, plus bulk due reminders and shareable Balance Due PNG cards.
- **App Security & Encrypted Backups**: Optional **4–6 digit salted PIN** with lockout, **BiometricPrompt** unlock, and **AES-256-GCM** encrypted local/SAF backup & restore.
- **Localization**: Switch instantly between **English**, **हिन्दी (Hindi)**, and **Hinglish**.

---

## Tech Stack

| Layer | Technology |
| :--- | :--- |
| **Language** | Kotlin `2.4.21` |
| **UI Toolkit** | Jetpack Compose (BOM `2024.09.00`), Material 3, Navigation Compose `2.8.9` |
| **Architecture** | MVVM + Repository Pattern (`StateFlow` / `collectAsStateWithLifecycle`) |
| **Database** | Room `2.7.0` (SQLite, exact integer `paise` accounting) + KSP `2.3.14` |
| **Preferences** | Jetpack DataStore Preferences `1.1.7` |
| **Security** | AndroidX Biometric `1.1.0`, salted PBKDF2/SHA PIN hashing, AES-256-GCM backups |
| **Media & Docs** | Coil `2.7.0`, ZXing Core `3.5.3` (UPI QR), PDFBox-Android `2.0.27.0` (OKCredit PDF parsing) |
| **Testing** | JUnit 4, Kotlinx Coroutines Test `1.10.2`, Robolectric `4.16.1`, Compose UI Test |
| **SDK Targets** | `minSdk = 24` (Android 7.0) · `targetSdk = 36` · `compileSdk = 36.1` |

---

## Permissions

| Permission | Type | Purpose |
| :--- | :--- | :--- |
| `USE_BIOMETRIC` | Install-time | Optional fingerprint / face unlock when App Lock PIN is enabled |
| `SEND_SMS` | Runtime (optional) | Only requested when the user enables **Auto Direct SMS on Payment** or sends a direct SMS reminder |
| Photo Picker / SAF | Zero-permission | Bill attachments, custom QR upload, and PDF/CSV/backup import & export require no broad storage permissions |

---

## Getting Started

1. **Prerequisites**: Install **Android Studio** (JDK 17+) with Android SDK **API 36** installed (`minSdk = 24`).
2. **Clone the repository**:
   ```bash
   git clone https://github.com/AdityaChuhan-bot/Khatapro.git
   cd Khatapro
   ```
3. **Build the debug APK**:
   ```bash
   ./gradlew :app:assembleDebug
   ```
4. **Run the JVM & Robolectric test suite**:
   ```bash
   ./gradlew :app:testDebugUnitTest
   ```
5. **Install on a connected device or emulator**:
   ```bash
   ./gradlew :app:installDebug
   ```

---

## Building a Release APK

Signed release APKs are built and published automatically via [`.github/workflows/release.yml`](.github/workflows/release.yml) whenever a version tag matching `v*` (e.g., `v1.0.0`) is pushed:

1. Runs the full unit test suite (`./gradlew testDebugUnitTest --stacktrace`).
2. Decodes the signing keystore from the `KEYSTORE_BASE64` repository secret to `my-upload-key.jks`.
3. Builds a signed release APK with `./gradlew assembleRelease --stacktrace` using `KEYSTORE_PASSWORD`, `KEY_ALIAS`, and `KEY_PASSWORD`.
4. Publishes the signed APK to [GitHub Releases](https://github.com/AdityaChuhan-bot/Khatapro/releases) with auto-generated release notes.

---

*Built with AI Studio & GitHub Actions.*
