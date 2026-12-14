# KhataPro — Offline-First Digital Business Ledger

**KhataPro** is a native Android digital Khata (business ledger) application built with **Kotlin**, **Jetpack Compose**, **Material 3**, **Room**, and **Preferences DataStore**. It is designed for shopkeepers, wholesalers, freelancers, and small businesses who want fast, private, 100% offline-first accounting with zero ads, zero tracking, and commercial fintech polish.

---

## Key Features

### Visual Design & Motion
- **Liquid Glass UI on Material 3 (Navy Platinum)**: Translucent frosted cards, bars, sticky headers, and bottom sheets layered over a static ambient backdrop with soft specular top-left highlights, refractive gradient borders, and depth shadows in both **Light** and **Dark** modes.
  - Uses one-pass static `RenderEffect` (`BlurEffect`) on **Android 12+ (API 31+)** with zero continuous idle shaders.
  - Automatically falls back to crisp higher-opacity glass surfaces on **Android 7.0–11 (API 24–30)**.
- **Appearance → Animations Customization** (persisted via DataStore):
  - **Master Toggle (On/Off)**: Instantly disables every animation app-wide (navigation transitions, count-up rolls, shimmer skeletons, sparkline draw, press scale, scroll reveals, launch splash, bottom bar slide).
  - **Transition Style**: Choose between **Fade**, **Slide**, and **Glass Morph**.
  - **Animation Speed**: **Slow (1.55×)**, **Normal (1.0×)**, or **Fast (0.58×)** applied consistently to durations and spring stiffness.
  - **Reduce Motion Mode**: Keeps essential tap and brief crossfade feedback while disabling decorative scroll reveals, parallax, count-ups, shimmer, and tab bounce.
- **Adaptive Layouts**: Scroll-hiding bottom `NavigationBar` on phones, `NavigationRail` on tablets/foldables (`>= 600dp`), and high-refresh-rate display unlock (90Hz/120Hz/144Hz).

### Core Ledger & Accounting
- **Dashboard**: Deep Navy Liquid Glass net balance hero card with 7-day net cashflow Bezier sparkline, receivable/payable KPI strip, quick actions, and recent activity.
- **Customers & Suppliers**: Separate tabs with real-time search, sort, archive/restore, contact picker import, profile photos, and opening balances.
- **WhatsApp-Style Party Ledger**: Chronological day-grouped chat bubbles (`You Gave ₹` / `You Got ₹`) with inline attachments, edit/delete with Undo snackbar, and **one-tap Mark Account Settled (₹0)**.
- **Add / Edit Transaction Sheet**: Liquid Glass modal bottom sheet with built-in arithmetic calculator (`12*35+80`), payment methods (Cash, UPI, Bank Transfer, Cheque, Card, Other), quick notes, due dates, bill photo attachment (zero-permission Photo Picker), and duplicate-entry guard.
- **Transactions & Audit Trail**: Full-ledger search across party, phone, note, amount, and UTR/reference number, sticky date headers, and an immutable local audit trail.
- **Daily Cashbook**: Track daily Cash In / Cash Out with running balance, categories, and edit/delete with Undo.

### Business Tools, Imports & Security
- **OKCredit & Backup Import Wizard**: Forensic multi-file import supporting OKCredit PDF statements, CSV ledgers, and JSON backups with preview, duplicate policy selection, and atomic Room import.
- **Reports & Statements**: Filter by period or custom date range, generate formatted **PDF party statements & business reports**, print directly, or export **CSV**.
- **Payment Receipts & Reminders**: Configurable **Auto Direct SMS** (`SEND_SMS` runtime permission) and **Auto WhatsApp** payment receipts in Settings, plus bulk due reminders and shareable Balance Due PNG cards.
- **UPI QR, GST Billing, Inventory & Business Card**: Generate/upload merchant UPI QR codes, create itemized GST invoices (with PDF export), track product stock & low-stock alerts, and share a digital business card.
- **Security & Encrypted Backups**: Optional **4–6 digit salted PIN** with lockout + **BiometricPrompt** unlock, and **AES-256-GCM** encrypted local/SAF backup & restore.
- **Localization**: Switch between **English**, **हिन्दी (Hindi)**, and **Hinglish** in Settings.

---

## Tech Stack & Architecture

- **Language**: Kotlin
- **UI**: Jetpack Compose + Material 3 (`Navigation Compose`, `WindowSizeClass`-ready adaptive shell)
- **Architecture**: MVVM + Repository Pattern (`StateFlow` / `collectAsStateWithLifecycle`)
- **Persistence**:
  - **Room (SQLite)** — Parties, Transactions (exact integer `paise`), Cashbook, Invoices, Inventory, Audit Logs, Communication Logs
  - **Preferences DataStore** — Business profile, theme mode, language, `AnimationPreferences`, PIN hash/salt, messaging & backup preferences
- **Other Libraries**: AndroidX Biometric, Coil, ZXing (UPI QR encode/decode), PDFBox-Android (OKCredit PDF parsing), Robolectric + JUnit4 (JVM tests)

---

## Permissions

| Permission | Type | Purpose |
| :--- | :--- | :--- |
| `USE_BIOMETRIC` | Install-time | Optional fingerprint / face unlock when App Lock PIN is enabled |
| `SEND_SMS` | Runtime (optional) | Only requested when the user enables **Auto Direct SMS on Payment** or sends a direct SMS reminder |
| Photo Picker / SAF | Zero-permission | Bill attachments, custom QR upload, PDF/CSV/backup import & export require no broad storage permissions |

---

## Setup & Build

### Prerequisites
- Android Studio Ladybug / Meerkat+ (JDK 17)
- Android SDK `compileSdk = 36`, `minSdk = 24`

### Build & Test Commands

```bash
# Assemble debug APK
./gradlew :app:assembleDebug

# Run unit & Robolectric tests
./gradlew :app:testDebugUnitTest

# Install on a connected emulator or device
./gradlew :app:installDebug
```

---

## Screenshots (sample data for illustration)

> **Note:** All screenshots below use placeholder/dummy shop data only (e.g., *"Ramesh Kirana Store"*, *"Priya Traders"*, *"Anil Hardware"*, and round-number test balances) — never real customer or financial records. Capture and commit the PNG files under `docs/screenshots/` using the steps below.

| Home (Light — Liquid Glass) | Home (Dark — Liquid Glass) | Customers |
| :---: | :---: | :---: |
| ![Home Light](docs/screenshots/home_light.png) | ![Home Dark](docs/screenshots/home_dark.png) | ![Customers](docs/screenshots/customers_glass.png) |

| Transactions | Reports | Appearance → Animations | Add Transaction Sheet |
| :---: | :---: | :---: | :---: |
| ![Transactions](docs/screenshots/transactions_glass.png) | ![Reports](docs/screenshots/reports_glass.png) | ![Settings Animations](docs/screenshots/settings_animations.png) | ![Add Transaction](docs/screenshots/add_transaction_sheet.png) |

### How to Capture Screenshots Locally

#### Option 1 — Android Emulator + `adb` (Recommended for API 31+ Liquid Glass Blur)
1. Boot an **API 33+ emulator** (e.g., Pixel 7, Android 13/14/15) so `RenderEffect` blur is active, then install the debug build:
   ```bash
   ./gradlew :app:installDebug
   mkdir -p docs/screenshots
   ```
2. Seed dummy illustrative entries in the debug build (use fictional parties only):
   - **Customers**: `Ramesh Kirana Store` (`You Gave ₹12,500`, `You Got ₹4,000`), `Meera Textiles` (`You Gave ₹8,000`, `You Got ₹8,000` — Settled)
   - **Suppliers**: `Priya Traders` (`Credit / Bill ₹15,000`, `Pay Supplier ₹5,000`), `Anil Hardware` (`Credit / Bill ₹6,200`)
3. Navigate to each screen and capture clean PNGs:
   ```bash
   adb exec-out screencap -p > docs/screenshots/home_light.png
   # Switch Theme Mode -> Dark in Settings
   adb exec-out screencap -p > docs/screenshots/home_dark.png
   adb exec-out screencap -p > docs/screenshots/customers_glass.png
   adb exec-out screencap -p > docs/screenshots/transactions_glass.png
   adb exec-out screencap -p > docs/screenshots/reports_glass.png
   adb exec-out screencap -p > docs/screenshots/settings_animations.png
   adb exec-out screencap -p > docs/screenshots/add_transaction_sheet.png
   ```

#### Option 2 — Android Studio Compose Preview Export
1. Open the target screen composable in Android Studio (`DashboardScreen.kt`, `SettingsScreen.kt`, `TransactionEditorDialog.kt`).
2. Add a temporary `@Preview(showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_NO)` / `UI_MODE_NIGHT_YES` wrapper passing dummy `AppSettings` / `DashboardSummary` data inside `KhataProTheme { LiquidGlassBackdrop { ... } }`.
3. Right-click the rendered preview → **Copy Image** (or save via Layout Inspector) into `docs/screenshots/`.
