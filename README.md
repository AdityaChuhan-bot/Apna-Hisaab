# KhataPro

**Your clean, offline ledger for shops, offices, traders, or just tracking who owes you ₹200 for chai — zero ads, zero loan pop-ups, zero clutter.**

[![Kotlin](https://img.shields.io/badge/Kotlin-2.4.21-7F52FF?logo=kotlin&logoColor=white)](https://kotlinlang.org/)
[![Jetpack Compose](https://img.shields.io/badge/Jetpack_Compose-Material_3-4285F4?logo=jetpackcompose&logoColor=white)](https://developer.android.com/compose)
[![Min SDK](https://img.shields.io/badge/Min_SDK-24%2B-3DDC84?logo=android&logoColor=white)](https://developer.android.com/about/versions/nougat)
[![Latest Release](https://img.shields.io/github/v/release/AdityaChuhan-bot/Khatapro?display_name=tag&label=Latest%20Release&color=0B1F3A)](https://github.com/AdityaChuhan-bot/Khatapro/releases)

---

## Why This Exists

I built **KhataPro** for two deeply scientific reasons:
1. Because I could.
2. Because I was tired of mainstream khata apps shoving ads, "instant loan" banners, and 47 blinking buttons in my face just so I could check who owes ₹500.

**Not just for shops either.** KhataPro works as a complete alternative for **offices, traders, wholesalers, and small businesses** — and it is **not locked to businesses at all**. Want to use it purely for **personal use** (tracking money lent to friends, splitting bills with roommates, family IOUs, or your own monthly cashbook)? Go right ahead. Everything stays 100% offline on your phone, nothing phones home to the cloud, and the only thing popping up on your screen is the money people owe you.

---

## Dashboard — Light & Dark Mode

*All screenshots below use completely fictional shop data. Ramesh Kirana Store is innocent.*

| Light Mode (For Daytime Shopkeeping) | Dark Mode (For 2 AM "Where Did My Money Go?" Sessions) |
| :---: | :---: |
| <img src="docs/screenshots/dashboard_light.png" width="280" alt="KhataPro Dashboard Light Mode" /> | <img src="docs/screenshots/dashboard_dark.png" width="280" alt="KhataPro Dashboard Dark Mode" /> |

- One clean card shows your **Net Balance**, **To Receive**, **To Pay**, and a **7-Day Flow** chart so you can tell at a glance whether you're winning or funding half the neighborhood.
- Quick buttons for **Give Credit**, **Receive Payment**, **Add Customer**, **Add Supplier**, and your **UPI QR** — no treasure hunt required.

---

## What It Actually Does

### Customers & Suppliers

| Customers List | Highlights |
| :---: | :--- |
| <img src="docs/screenshots/customers.png" width="260" alt="KhataPro Customers List" /> | - Keeps **Customers** (people who owe you) and **Suppliers** (people you're politely avoiding) in separate tabs.<br>- Instant search, sorting (**Recent**, **Highest Balance**, **A–Z**), and **Archive** for that one guy who finally cleared his tab from 2023.<br>- Pull names straight from your phone contacts so you don't have to type phone numbers like it's 2004. |

### WhatsApp-Style Party Ledger

| Party Ledger | Highlights |
| :---: | :--- |
| <img src="docs/screenshots/party_ledger.png" width="260" alt="KhataPro Party Ledger" /> | - Every customer's account reads like a clean chat thread — red bubbles when you gave credit, green bubbles when they actually paid.<br>- **One-tap Settle ₹0** posts the exact balancing entry when someone pays in full. Instant dopamine.<br>- Built-in shortcuts for **Due Date**, **PDF Statement**, **UPI Collect**, and tapping any bubble to fix a typo (with an Undo button for butterfingers). |

### Add / Edit Entry & Built-In Calculator

| Add Entry Sheet | Highlights |
| :---: | :--- |
| <img src="docs/screenshots/add_transaction.png" width="260" alt="KhataPro Add Transaction Bottom Sheet with Built-In Calculator" /> | - Type `12*350+300` straight into the amount box and let the **built-in calculator** do the math (`₹4,500`) — no more switching back and forth between your ledger and calculator app.<br>- Pick Cash, UPI, Bank Transfer, Cheque, or Card, attach a bill photo, add quick notes, and relax knowing a 30-second duplicate guard stops accidental double-taps from billing someone twice. |

### Transactions & Audit Trail

| Full Ledger View | Highlights |
| :---: | :--- |
| <img src="docs/screenshots/transactions.png" width="260" alt="KhataPro Transactions Screen" /> | - Search everything in one place — by name, phone, amount, note, or UPI reference number.<br>- Filter by **Today**, **7 Days**, **This Month**, **You Gave**, or **You Got** with live totals.<br>- Comes with a local **Audit Trail** that quietly logs every edit, deletion, and settlement — receipts for your own sanity. |

### Reports, Statements & Exports

| Business Reports | Highlights |
| :---: | :--- |
| <img src="docs/screenshots/reports.png" width="260" alt="KhataPro Reports Screen" /> | - Filter by date range and see exactly how much came in via Cash, UPI, and Bank Transfer.<br>- Export clean **PDF statements**, **CSV spreadsheets** (for your accountant or Excel obsession), or **Print** straight from your phone.<br>- Quick jump buttons to **Bills**, **Stock**, and **UPI QR**. |

### Liquid Glass Look & Custom Animations

| Appearance → Animations | Highlights |
| :---: | :--- |
| <img src="docs/screenshots/settings_animations.png" width="260" alt="KhataPro Settings Appearance and Animations" /> | - Smooth frosted-glass cards in both Light and Dark mode without melting your battery.<br>- Full **Animations** controls in Settings: turn them completely **Off** if you want pure speed, pick **Fade**, **Slide**, or **Glass Morph**, adjust speed (**Slow**, **Normal**, **Fast**), or toggle **Reduce Motion**.<br>- Works nicely on phones and tablets alike, and hides the bottom bar while you scroll. |

### Extra Goodies (No Subscription Required)

- **Easy Migration Escape Hatch**: Import your old ledger PDF statements, CSVs, or JSON backups straight into KhataPro and never look back.
- **Daily Cashbook**: Track everyday Cash In and Cash Out alongside your main ledger.
- **UPI QR, GST Billing, Inventory & Business Card**: Show your merchant UPI QR, generate GST PDF bills, keep an eye on low stock, and share a neat digital shop card.
- **Auto SMS & WhatsApp Receipts**: Optionally send payment confirmations and polite *"bhai, payment kab?"* due reminders.
- **PIN & Biometric Lock + Encrypted Backups**: Lock your books with a 4–6 digit PIN or fingerprint, and save encrypted backups whenever you want.
- **Languages**: Switch between **English**, **हिन्दी (Hindi)**, and **Hinglish**.

---

## Built With

| Part | Tool |
| :--- | :--- |
| **Language** | Kotlin |
| **UI** | Jetpack Compose + Material 3 |
| **Local Storage** | Room (SQLite) & DataStore — everything stays on your device |
| **Extras** | AndroidX Biometric, Coil, ZXing (UPI QR), PDFBox (PDF statement import) |
| **Android Support** | Android 7.0+ (`minSdk 24`) up to Android 16 (`targetSdk 36`) |

---

## Permissions (Only What It Actually Needs)

| Permission | When It's Used | Why |
| :--- | :--- | :--- |
| `USE_BIOMETRIC` | Install-time | Fingerprint / face unlock if you turn on App Lock |
| `SEND_SMS` | Optional (asked at runtime) | Only if you turn on Auto Direct SMS receipts or send a direct SMS reminder |
| Photos & Files | Zero extra permissions | Uses Android's built-in Photo Picker and file picker — no creepy full-storage access |

---

## Getting Started

1. Install **Android Studio** (with JDK 17+ and Android SDK 36).
2. Clone the repo:
   ```bash
   git clone https://github.com/AdityaChuhan-bot/Khatapro.git
   cd Khatapro
   ```
3. Build the debug APK:
   ```bash
   ./gradlew :app:assembleDebug
   ```
4. Run the tests (just to prove the math actually adds up):
   ```bash
   ./gradlew :app:testDebugUnitTest
   ```
5. Install on your phone or emulator:
   ```bash
   ./gradlew :app:installDebug
   ```

---

## Building a Release APK

Every time a `v*` tag (like `v1.0.0`) is pushed, [`.github/workflows/release.yml`](.github/workflows/release.yml) automatically runs the unit tests, signs the release APK using the repository's keystore secrets (`KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`), and drops the ready-to-install APK onto [GitHub Releases](https://github.com/AdityaChuhan-bot/Khatapro/releases).

---

*Built with AI Studio & GitHub Actions — and a healthy dislike of in-app ads.*
