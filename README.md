# Apna Hisaab

**Your clean, offline ledger for shops, offices, traders, or just tracking who owes you ₹200 for chai — zero ads, zero loan pop-ups, zero clutter.**

[![Kotlin](https://img.shields.io/badge/Kotlin-2.4.21-7F52FF?logo=kotlin&logoColor=white)](https://kotlinlang.org/)
[![Jetpack Compose](https://img.shields.io/badge/Jetpack_Compose-Material_3-4285F4?logo=jetpackcompose&logoColor=white)](https://developer.android.com/compose)
[![Min SDK](https://img.shields.io/badge/Min_SDK-24%2B-3DDC84?logo=android&logoColor=white)](https://developer.android.com/about/versions/nougat)
[![Latest Release](https://img.shields.io/github/v/release/AdityaChuhan-bot/Len-Den?display_name=tag&label=Latest%20Release&color=1D4ED8)](https://github.com/AdityaChuhan-bot/Len-Den/releases)

---

## Why This Exists

I built **Apna Hisaab** for two deeply scientific reasons:
1. Because I could.
2. Because I was tired of mainstream khata apps shoving ads, "instant loan" banners, and 47 blinking buttons in my face just so I could check who owes ₹500.

**Not just for shops either.** Apna Hisaab works as a complete alternative for **offices, traders, wholesalers, and small businesses** — and it is **not locked to businesses at all**. Want to use it purely for **personal use** (tracking money lent to friends, splitting bills with roommates, family IOUs, or your own monthly cashbook)? Go right ahead. Everything stays 100% offline on your phone, nothing phones home to the cloud, and the only thing popping up on your screen is the money people owe you.

---

## Dashboard — Light & Dark Mode

*All screenshots below use completely fictional shop data. Ramesh Kirana Store is innocent.*

| Light Mode (For Daytime Shopkeeping) | Dark Mode (For 2 AM "Where Did My Money Go?" Sessions) |
| :---: | :---: |
| <img src="docs/screenshots/dashboard_light.png" width="280" alt="Apna Hisaab Dashboard Light Mode" /> | <img src="docs/screenshots/dashboard_dark.png" width="280" alt="Apna Hisaab Dashboard Dark Mode" /> |

- One clean card shows your **Net Balance**, **To Receive**, **To Pay**, and a **7-Day Flow** chart so you can tell at a glance whether you're winning or funding half the neighborhood.
- Quick buttons for **Give Credit**, **Receive Payment**, **Add Customer**, **Add Supplier**, and your **UPI QR** — no treasure hunt required.

---

## What It Actually Does

### Customers & Suppliers

| Customers List | Highlights |
| :---: | :--- |
| <img src="docs/screenshots/customers.png" width="260" alt="Apna Hisaab Customers List" /> | - Keeps **Customers** (people who owe you) and **Suppliers** (people you're politely avoiding) in separate tabs.<br>- Instant search, sorting (**Recent**, **Highest Balance**, **A–Z**), per-party **Credit Limits** with near/over-limit alerts, and **Archive** for that one guy who finally cleared his tab from 2023.<br>- Pull names straight from your phone contacts so you don't have to type phone numbers like it's 2004. |

### WhatsApp-Style Party Ledger

| Party Ledger | Highlights |
| :---: | :--- |
| <img src="docs/screenshots/party_ledger.png" width="260" alt="Apna Hisaab Party Ledger" /> | - Every customer's account reads like a clean chat thread — red bubbles when you gave credit, green bubbles when they actually paid.<br>- **One-tap Settle ₹0** posts the exact balancing entry when someone pays in full. Instant dopamine.<br>- Built-in shortcuts for **Due Date**, **PDF Statement**, **UPI Collect**, and tapping any bubble to fix a typo (with an Undo button for butterfingers). |

### Add / Edit Entry & Built-In Calculator

| Add Entry Sheet | Highlights |
| :---: | :--- |
| <img src="docs/screenshots/add_transaction.png" width="260" alt="Apna Hisaab Add Transaction Bottom Sheet with Built-In Calculator" /> | - Type `12*350+300` straight into the amount box and let the **built-in calculator** do the math (`₹4,500`) — no more switching back and forth between your ledger and calculator app.<br>- Pick Cash, UPI, Bank Transfer, Cheque, or Card, attach a bill photo, add quick notes, and relax knowing a 30-second duplicate guard stops accidental double-taps from billing someone twice. |

### Transactions & Audit Trail

| Full Ledger View | Highlights |
| :---: | :--- |
| <img src="docs/screenshots/transactions.png" width="260" alt="Apna Hisaab Transactions Screen" /> | - Search everything in one place — by name, phone, amount, note, or UPI reference number.<br>- Filter by **Today**, **7 Days**, **This Month**, **You Gave**, or **You Got** with live totals.<br>- Comes with a local **Audit Trail** that quietly logs every edit, deletion, and settlement — receipts for your own sanity. |

### Reports, Statements & Exports

| Business Reports | Highlights |
| :---: | :--- |
| <img src="docs/screenshots/reports.png" width="260" alt="Apna Hisaab Reports Screen" /> | - Filter by date range and see exactly how much came in via Cash, UPI, and Bank Transfer, plus a **Receivables Aging** breakdown (**0–30**, **31–60**, **61–90**, **90+ days**).<br>- Export clean **PDF statements**, **CSV spreadsheets**, **GST Summary CSV**, or **Print** straight from your phone.<br>- Quick jump buttons to **Bills**, **Stock**, and **UPI QR**. |

### Liquid Glass Look & Custom Animations

| Appearance → Animations | Highlights |
| :---: | :--- |
| <img src="docs/screenshots/settings_animations.png" width="260" alt="Apna Hisaab Settings Appearance and Animations" /> | - Smooth frosted-glass cards in both Light and Dark mode without melting your battery.<br>- Full **Animations** controls in Settings: turn them completely **Off** if you want pure speed, pick **Fade**, **Slide**, or **Glass Morph**, adjust speed (**Slow**, **Normal**, **Fast**), or toggle **Reduce Motion**.<br>- Works nicely on phones and tablets alike, and hides the bottom bar while you scroll. |

### Extra Goodies (No Subscription Required)

- **Multi-Business / Separate Books**: Create, edit, and switch between separate books for different shops, offices, or personal tracking.
- **Recycle Bin**: Soft-deleted ledger and cashbook entries stay recoverable — restore, permanently delete, or empty the bin anytime.
- **Recurring Entries**: Save weekly or monthly Cashbook and Ledger templates with **Log Now**, **Skip**, and active toggles.
- **Enhanced GST Billing & Barcode Scanning**: Add **HSN/SAC codes**, toggle between **Intra-state (CGST + SGST)** and **Inter-state (IGST)** with live PDF breakdowns, export **GST Summary CSV**, and scan item barcodes/SKUs offline with your camera inside **Inventory** and **Billing**.
- **Bluetooth Thermal Receipt Printing**: Print **58mm** or **80mm** ESC/POS receipts straight from Billing to paired Bluetooth printers.
- **Home Screen Widget & App Icon Shortcuts**: Pin a live summary widget (**To Receive**, **To Pay**, **Today Cash Net**, and **+ Entry**), or long-press the app icon to jump directly to **Add Entry**, **New Bill**, or **Cashbook**.
- **Daily Due-Date Digest & Bulk Overdue Queue**: Turn on an optional daily digest notification for overdue/due-today balances (or trigger **Send Digest Now**), and step through overdue parties one by one with **Walk Queue** inside **Reminders**.
- **Automatic Scheduled Local Backups**: Schedule local backups (**Off**, **Daily**, **Weekly**, or **Monthly**) and optionally mirror them to a folder you pick on your device.
- **Easy Migration Escape Hatch**: Import your old ledger PDF statements, CSVs, or JSON backups straight into Apna Hisaab and never look back.
- **Daily Cashbook**: Track everyday Cash In and Cash Out alongside your main ledger.
- **UPI QR, Inventory & Business Card**: Show your merchant UPI QR, keep an eye on low stock, and share a neat digital shop card.
- **SMS & WhatsApp Receipts**: Prepare and optionally send payment confirmations and due reminders. Read the SMS cost notice below before enabling direct SMS.
- **App Lock, Privacy & Encrypted Backups**: Lock your books with a 4–6 digit PIN or fingerprint, choose your **Auto-Lock Timeout** (**Immediate**, **1 min**, **5 min**, **15 min**), toggle **Hide Preview in Recents**, and save encrypted backups whenever you want.
- **Languages**: Switch between **English**, **हिन्दी (Hindi)**, and **Hinglish**.
- **Notification-Only App Updates**: Checks GitHub Releases when you're online and nudges you once if a newer version is out — never downloads anything behind your back.

---

## App Updates (Zero Sneaky Background Downloads)

Because Apna Hisaab is distributed via [GitHub Releases](https://github.com/AdityaChuhan-bot/Len-Den/releases) instead of an ad-stuffed app store, it includes a lightweight, **notification-only update checker**:

- **GitHub Releases Source**: Checks the official `AdityaChuhan-bot/Len-Den` latest release over HTTPS and compares its version against the build installed on your phone.
- **Notification-Only**: When a newer release is found, Apna Hisaab posts one simple notification (`Apna Hisaab update available`) and won't nag you twice for the same version. It **never** auto-downloads or silently installs anything in the background.
- **Manual Download & Install**: Tap the notification (or open **More → App Updates**) to read the release notes and explicitly tap **Update**. Apna Hisaab downloads the verified GitHub APK, confirms the package belongs to Apna Hisaab, and hands it to Android's standard system installer so you approve the install yourself.
- **Internet & Offline Guarantee**: An internet connection is only needed to check for or download updates (checks run throttled on launch and when connectivity returns). Your ledger, customers, reports, calculators, and local backups stay **100% offline** at all times.

---

## Built With

| Part | Tool |
| :--- | :--- |
| **Language** | Kotlin |
| **UI** | Jetpack Compose + Material 3 |
| **Local Storage** | Room (SQLite) & DataStore — everything stays on your device |
| **Extras** | AndroidX Biometric, CameraX, ZXing (UPI QR & barcode scanning), Coil, PDFBox (PDF statement import), `JobScheduler` (local backup & due-date digest jobs) |
| **Android Support** | Android 7.0+ (`minSdk 24`) up to Android 16 (`targetSdk 36`) |

---

## Permissions (Only What It Actually Needs)

| Permission | When It's Used | Why |
| :--- | :--- | :--- |
| `INTERNET` & `ACCESS_NETWORK_STATE` | Install-time | Used strictly to check [GitHub Releases](https://github.com/AdityaChuhan-bot/Len-Den/releases) for newer versions and download the APK only when you tap **Update**. Your ledger data never leaves your phone |
| `POST_NOTIFICATIONS` | Optional (Android 13+, runtime) | Shows update alerts and optional daily overdue/due-today digest notifications |
| `REQUEST_INSTALL_PACKAGES` | Manual update only | Lets Apna Hisaab open Android's system PackageInstaller after you explicitly download a verified update APK |
| `USE_BIOMETRIC` | Install-time | Fingerprint / face unlock if you turn on App Lock |
| `CAMERA` | Optional (runtime) | Powers the offline CameraX + ZXing barcode / SKU scanner in **Inventory** and **Billing** |
| `BLUETOOTH` / `BLUETOOTH_CONNECT` | Optional (runtime on Android 12+) | Connects to paired Bluetooth ESC/POS thermal printers (**58mm** / **80mm**) for printing receipts |
| `SEND_SMS` | Optional (requested at runtime) | Used only for direct SMS sending when you choose that feature. SMS is sent through your SIM/mobile operator, not a free Apna Hisaab messaging service |
| Photos & Files | Zero extra permissions | Uses Android's built-in Photo Picker and file/folder pickers (including external backup mirroring) — no creepy full-storage access |

---

## SMS Charges

### Important: SMS Charges & Mobile-Operator Fees

**Direct SMS messages may cost you money.** Apna Hisaab does not provide free SMS credits and does not pay your mobile operator's messaging charges.

- When you choose a direct-SMS feature, the message is sent using your phone's SIM and mobile network. Your mobile operator may deduct SMS balance or charge you according to your recharge plan, tariff, and applicable terms.
- Some plans include a limited SMS allowance; others may charge per message. Special, international, roaming, or other non-standard messages may have different rates. Check with your operator before enabling or using direct SMS.
- Each SMS segment may be counted separately. Long messages, Unicode characters (including some Hindi text), and multi-part messages can use more than one SMS segment and may therefore cost more than one standard SMS.
- **WhatsApp messages are not SMS.** Sharing or sending through WhatsApp does not use your SMS allowance, but it requires WhatsApp and an internet connection; your mobile data or Wi-Fi plan may apply.
- Apna Hisaab does not add a messaging fee. Any SMS charge is imposed by your SIM/mobile operator and is your responsibility.
- If you do not want possible SMS charges, do not grant the SMS permission or use direct-SMS sending. Use WhatsApp sharing or another non-SMS option instead.

Permission is optional. Review the recipient and message before sending, and check your operator's current tariff for exact pricing. Apna Hisaab cannot display or guarantee your carrier's SMS rates.

---

## Getting Started

1. Install **Android Studio** (with JDK 17+ and Android SDK 36).
2. Clone the repo:
   ```bash
   git clone https://github.com/AdityaChuhan-bot/Len-Den.git
   cd Len-Den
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

On every push to `main` (or when manually started from GitHub Actions), [`.github/workflows/release.yml`](.github/workflows/release.yml) runs the unit tests, builds an installable **debug-signed APK**, and publishes it to [GitHub Releases](https://github.com/AdityaChuhan-bot/Len-Den/releases). This workflow currently generates a temporary Android debug keystore during the build; it does not use the release keystore secrets listed in the app's Gradle signing configuration. The generated APK is for testing and is not a production/Play Store-signed release.

---

*Built with AI Studio & GitHub Actions — and a healthy dislike of in-app ads.*
