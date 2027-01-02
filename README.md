# Apna Hisaab

**Your clean, offline ledger for shops, offices, traders, or just tracking who owes you ₹200 for chai — zero ads, zero loan pop-ups, zero "spin the wheel for 1% cashback" nonsense.**

[![Kotlin](https://img.shields.io/badge/Kotlin-2.4.21-7F52FF?logo=kotlin&logoColor=white)](https://kotlinlang.org/)
[![Jetpack Compose](https://img.shields.io/badge/Jetpack_Compose-Material_3-4285F4?logo=jetpackcompose&logoColor=white)](https://developer.android.com/compose)
[![Min SDK](https://img.shields.io/badge/Min_SDK-24%2B-3DDC84?logo=android&logoColor=white)](https://developer.android.com/about/versions/nougat)
[![Latest Release](https://img.shields.io/github/v/release/AdityaChuhan-bot/Apna-Hisaab?display_name=tag&label=Latest%20Release&color=1D4ED8)](https://github.com/AdityaChuhan-bot/Apna-Hisaab/releases)

---

## Why This Exists

I built **Apna Hisaab** for two deeply scientific reasons:
1. Because I could.
2. Because I was tired of mainstream khata apps treating "check who owes ₹500" like a casino lobby—complete with ads, "instant loan" banners, and 47 blinking buttons begging for a subscription.

**Not just for shops either.** Apna Hisaab works for **offices, traders, wholesalers, and small businesses** — and it is **not locked to businesses at all**. Want to use it purely for **personal use** (tracking money lent to friends, splitting bills with roommates, family IOUs, or your own monthly cashbook)? Go right ahead. Everything stays 100% offline on your phone, nothing phones home to some mystery cloud server to "enrich your financial journey," and the only thing bothering you on screen is the money people owe you.

---

## Dashboard — Light & Dark Mode

*All screenshots below use completely fictional shop data. Ramesh Kirana Store is innocent.*

| Light Mode (For Daytime Shopkeeping) | Dark Mode (For 2 AM "Where Did My Money Go?" Sessions) |
| :---: | :---: |
| <img src="docs/screenshots/dashboard_light.png" width="280" alt="Apna Hisaab Dashboard Light Mode" /> | <img src="docs/screenshots/dashboard_dark.png" width="280" alt="Apna Hisaab Dashboard Dark Mode" /> |

- One clean card shows your **Net Balance**, **To Receive**, **To Pay**, and a **7-Day Flow** chart so you can tell at a glance whether you're winning or quietly running a charity for the neighborhood.
- Quick buttons for **Give Credit**, **Receive Payment**, **Add Customer**, **Add Supplier**, and your **UPI QR** — no treasure hunt required.

---

## What It Actually Does

### Customers & Suppliers

| Customers List | Highlights |
| :---: | :--- |
| <img src="docs/screenshots/customers.png" width="260" alt="Apna Hisaab Customers List" /> | - Keeps **Customers** (people who owe you) and **Suppliers** (people you're politely avoiding) in separate tabs.<br>- Instant search, sorting (**Recent**, **Highest Balance**, **A–Z**), per-party **Credit Limits** with near/over-limit alerts (for that friend who says "bro, next week for sure"), and **Archive** for that one legend who finally cleared his tab from 2023.<br>- Pull names straight from your phone contacts so you don't have to type phone numbers like it's 2004. |

### WhatsApp-Style Party Ledger

| Party Ledger | Highlights |
| :---: | :--- |
| <img src="docs/screenshots/party_ledger.png" width="260" alt="Apna Hisaab Party Ledger" /> | - Every customer's account reads like a clean chat thread — red bubbles when you gave credit, green bubbles when they actually paid.<br>- **One-tap Settle ₹0** posts the exact balancing entry when someone pays in full. Instant dopamine.<br>- Built-in shortcuts for **Due Date**, **PDF Statement**, **UPI Collect**, and tapping any bubble to fix a typo (with an Undo button for butterfingers). |

### Add / Edit Entry & Built-In Calculator

| Add Entry Sheet | Highlights |
| :---: | :--- |
| <img src="docs/screenshots/add_transaction.png" width="260" alt="Apna Hisaab Add Transaction Bottom Sheet with Built-In Calculator" /> | - Type `12*350+300` straight into the amount box and let the **built-in calculator** do the math (`₹4,500`) — revolutionary technology, apparently.<br>- Pick Cash, UPI, Bank Transfer, Cheque, or Card, attach a bill photo, add quick notes, and relax knowing a 30-second duplicate guard stops accidental double-taps from billing someone twice. |

### Transactions & Audit Trail

| Full Ledger View | Highlights |
| :---: | :--- |
| <img src="docs/screenshots/transactions.png" width="260" alt="Apna Hisaab Transactions Screen" /> | - Search everything in one place — by name, phone, amount, note, or UPI reference number.<br>- Filter by **Today**, **7 Days**, **This Month**, **You Gave**, or **You Got** with live totals.<br>- Comes with a local **Audit Trail** that quietly logs every edit, deletion, and settlement — receipts for when someone claims *"I never took that ₹2,000."* |

### Reports, Statements & Exports

| Business Reports | Highlights |
| :---: | :--- |
| <img src="docs/screenshots/reports.png" width="260" alt="Apna Hisaab Reports Screen" /> | - Filter by date range and see exactly how much came in via Cash, UPI, and Bank Transfer, plus a **Receivables Aging** breakdown (**0–30**, **31–60**, **61–90**, **90+ days** — aka the Hall of Shame).<br>- Export clean **PDF statements**, **CSV spreadsheets** (for your accountant's Excel addiction), **GST Summary CSV**, or **Print** straight from your phone.<br>- Quick jump buttons to **Bills**, **Stock**, and **UPI QR**. |

### Liquid Glass Look & Custom Animations

| Appearance → Animations | Highlights |
| :---: | :--- |
| <img src="docs/screenshots/settings_animations.png" width="260" alt="Apna Hisaab Settings Appearance and Animations" /> | - Smooth frosted-glass cards in both Light and Dark mode without turning your phone into a pocket toaster.<br>- Full **Animations** controls in Settings: turn them completely **Off** if you want pure speed, pick **Fade**, **Slide**, or **Glass Morph**, adjust speed (**Slow**, **Normal**, **Fast**), or toggle **Reduce Motion**.<br>- Works nicely on phones and tablets alike, and hides the bottom bar while you scroll. |

---

## Complete Feature List

Every feature below works **100% offline** (except optional GitHub Release update checks, WhatsApp/UPI app handoffs, and carrier SMS sending — sadly I still don't own a cell tower).

### Dashboard, Parties & Ledger
- **Live Dashboard Summary**: Shows **Net Balance**, **To Receive**, **To Pay**, and a **7-Day Flow** chart with quick actions for **Give Credit**, **Receive Payment**, **Add Customer**, **Add Supplier**, and **UPI QR**.
- **Customers & Suppliers**: Separate tabs with instant search, sorting (**Recent**, **Highest Balance**, **A–Z**), category & address fields, opening balances, profile photos, **Archive** toggle, and direct import from phone contacts.
- **Per-Party Credit Limits**: Set custom credit limits per party with near-limit and over-limit warning indicators on both the party list and party detail screen, so "I'll pay tomorrow" stays financially contained.
- **WhatsApp-Style Party Ledger**: Chat-style credit/payment thread for every party, **One-Tap Settle ₹0**, due-date tracking, direct PDF statements, UPI collect links, and tap-to-edit entries with an **Undo** banner.
- **Smart Add / Edit Entry Sheet**: Inline **math calculator** (`12*35+80` with **Apply + Save Formula**), hands-free **Voice Entry** (tap the mic to speak `"500 milk"` via Android's built-in speech recognizer — zero microphone permission needed), payment methods (**Cash**, **UPI**, **Bank Transfer**, **Cheque**, **Card**, **Other**), optional category, UPI/reference number, due date, bill photo attachment (via zero-permission Photo Picker), 30-second duplicate-entry warning guard, and per-entry edit **History**.
- **Full Transactions View & Audit Trail**: Global search across name, phone, amount, note, and UPI reference; date & type filters (**Today**, **7 Days**, **This Month**, **You Gave**, **You Got**) with live totals; immutable local **Audit Trail** logging every create, edit, delete, restore, and import.
- **Recycle Bin**: Soft-deleted ledger and cashbook entries are safely held in the Recycle Bin where you can **Restore**, permanently delete, or **Empty Bin** anytime — because panic happens.
- **Recurring Entries**: Save **Weekly** or **Monthly** templates for both **Cashbook** and **Party Ledger** entries with **Log Now**, **Skip**, and active/pause toggles.

### Cashbook, Billing & Inventory
- **Daily Cashbook & Voice Entry**: Separate **Cash In** / **Cash Out** register with category tags, payment methods, notes, hands-free **Voice Entry**, and instant daily net balance totals.
- **Day Book & Simple Profit/Loss View**: Combined timeline across **Ledger**, **Cashbook**, and **Invoices** (**Today**, **Yesterday**, **Last 7 Days**) plus a monthly **Profit & Loss** estimate (invoice revenue minus credit notes, cashbook in/out, and COGS).
- **GST & Non-GST Billing + Credit Notes**: Create **Cash Bills** or **Credit Bills** with **Paid / Partial / Unpaid** status, **Record Payment** directly on invoices (auto-logging the ledger receipt), one-tap **Credit Notes / Sales Returns** (auto-restoring stock), discounts, optional link-to-ledger, **HSN/SAC codes**, **Intra-state (CGST + SGST)** vs. **Inter-state (IGST)** toggle, and clean invoice PDFs.
- **Branded Invoices & Custom Numbering**: Add your shop **Logo** and **Authorized Signature** (via zero-permission Photo Picker), **Bank Details**, **Terms & Conditions**, custom **Invoice Prefix** (e.g., `SHP`), and optional **Financial Year Reset** (`SHP-2026-27-0001`).
- **Bluetooth Thermal Receipt Printing**: Connect to paired Bluetooth **ESC/POS** thermal printers (**58mm** or **80mm** paper width setting) and print receipts directly from Billing — actual paper, no "convenience fee."
- **Inventory & Stock Tracking**: Product catalog with **SKU**, unit, purchase & selling prices, decimal/milli-unit quantity precision, low-stock threshold alerts, and full **Stock Movements** history (**Purchase**, **Sale**, **Stock In**, **Stock Out**).
- **Offline Barcode / SKU Scanner**: Built-in **CameraX + ZXing** scanner working completely offline inside **Inventory** and **Billing** to look up or assign SKUs and scan items directly into invoices.

### Multi-Business & Payments
- **True Multi-Business Isolation**: Create, edit, and switch between multiple independent books (separate shops, branches, offices, or personal ledgers). Each book strictly isolates its own **parties, transactions, invoices, products, cashbook, and recurring entries** — no accidental cross-contamination between your shop and your chai fund.
- **UPI QR Payments**: Display your **My Business QR**, generate **Amount-Locked QRs** (with optional customer, note, and UPI Ref/UTR), import an existing QR image (auto-detecting the UPI ID), or launch any installed UPI app directly.
- **Digital Business Card**: Customize your shop card (name, tagline/category, owner, phone/WhatsApp, address, GSTIN, and optional **Scan & Pay UPI QR**) and share it as an image.

### Reminders, Receipts & Communication
- **Bulk Overdue Reminders, Snooze & Promise-to-Pay**: Dedicated **Reminders** screen to select overdue parties for bulk **SMS** or **WhatsApp** actions, **Snooze** nagging for 1–30 days, record **Promise-to-Pay** dates (for the *"Pakka Friday ko dunga"* crowd), or step through the guided **Walk Queue**.
- **Daily Due-Date Digest Notifications**: Optional daily scheduled notification summarizing overdue and due-today balances, plus a manual **Send Digest Now** trigger for days you feel extra persistent.
- **Auto Receipts & Custom Templates**: Optional automatic **SMS** or **WhatsApp** payment confirmations when recording payments, plus customizable message templates with dynamic placeholders (`{customer}`, `{business}`, `{amount}`, `{upi_line}`). Read the [SMS Charges](#sms-charges) notice before enabling direct SMS.

### Reports, Exports, Backups & Migration
- **Business Reports & Receivables Aging**: Date-range filtering, collection breakdown by payment method (**Cash**, **UPI**, **Bank Transfer**, etc.), net cash flow totals, and a **Receivables Aging** report (**0–30**, **31–60**, **61–90**, **90+ days**).
- **Exports & Slab-Wise GST Summary CSV**: Export **PDF statements**, **Full Ledger CSV**, **Report CSV**, and an accountant-friendly **GST Summary CSV** with **B2B / B2C** splits, credit-note negation, and **0% / 5% / 12% / 18% / 28%** slab totals — or print directly via Android's print framework.
- **AES-256-GCM Backups, Auto-Rotation & Stale Nudge**: Create local or exported full-ledger backups (optionally encrypted with a passphrase), auto-prune manual snapshots to the latest **10** so storage doesn't balloon, and get a polite **Backup Overdue** nudge when your last snapshot is older than **14 days**.
- **Automatic Scheduled Local Backups**: Configure periodic background backups (**Off**, **Daily**, **Weekly**, or **Monthly** via `JobScheduler`) and optionally mirror backups to any folder you pick using Android's Storage Access Framework (SAF).
- **Import & Migration Wizard**: Migrate old ledger **PDF statements**, **CSV files**, or **JSON backups** with preview inspection, duplicate-handling policies, and import summary reports.

### Security, Privacy & System Integration
- **App Lock (PIN & Biometric)**: Protect your books with a **4–6 digit PIN** (salted hash) and/or **fingerprint / biometric unlock**, plus a **Lock Now** button for when a curious cousin asks to see your phone.
- **Auto-Lock Timeout & Recents Privacy**: Choose when the app locks after leaving it (**Immediate**, **1 min**, **5 min**, **15 min**) and toggle **Hide Preview in Recents** (`FLAG_SECURE`) so nobody casually peeks at your balance in the app switcher.
- **Native Home Screen Widget**: Pin a live summary widget showing your active book name, **To Receive**, **To Pay**, **Today Cash Net**, and a quick **+ Entry** button.
- **App Icon Quick Shortcuts**: Long-press the launcher icon to jump straight into **Add Entry**, **New Bill**, or **Cashbook**.
- **Notification-Only App Updates**: Checks GitHub Releases when online and posts a single alert when a newer version is available — refuses to auto-download anything behind your back.

### Appearance, Accessibility & Localization
- **Royal Sapphire & Slate Liquid Glass UI**: Adaptive **System / Light / Dark** themes with frosted-glass surfaces where you can actually read the text in both modes (wild concept, I know).
- **Custom Animation Controls**: Toggle **Animations** completely **Off**, choose transition styles (**Fade**, **Slide**, **Glass Morph**), set speed (**Slow**, **Normal**, **Fast**), or enable **Reduce Motion**.
- **Responsive Layout**: Works smoothly on phones and tablets, with scroll-aware bottom navigation.
- **Multi-Language Support**: Switch anytime between **English**, **हिन्दी (Hindi)**, and **Hinglish** (now covering Recycle Bin, Recurring Entries, Business Books, Day Book, Invoice Branding, Voice Entry, and Reminders too).

---

## App Updates (Zero Sneaky Background Downloads)

Because Apna Hisaab is distributed via [GitHub Releases](https://github.com/AdityaChuhan-bot/Apna-Hisaab/releases) instead of an ad-stuffed app store, it includes a lightweight, **notification-only update checker**:

- **GitHub Releases Source**: Checks the official `AdityaChuhan-bot/Apna-Hisaab` latest release over HTTPS and compares its version against the build installed on your phone.
- **Notification-Only**: When a newer release is found, Apna Hisaab posts one simple notification (`Apna Hisaab update available`) and won't nag you twice for the same version. It **never** auto-downloads or silently installs anything in the background — consent is cool.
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

## Permissions (Surprisingly Short List)

| Permission | When It's Used | Why |
| :--- | :--- | :--- |
| `INTERNET` & `ACCESS_NETWORK_STATE` | Install-time | Used strictly to check [GitHub Releases](https://github.com/AdityaChuhan-bot/Apna-Hisaab/releases) for newer versions and download the APK only when you tap **Update**. Your ledger data stays stubbornly on your phone |
| `POST_NOTIFICATIONS` | Optional (Android 13+, runtime) | Shows update alerts and optional daily overdue/due-today digest notifications |
| `REQUEST_INSTALL_PACKAGES` | Manual update only | Lets Apna Hisaab open Android's system PackageInstaller after you explicitly download a verified update APK |
| `USE_BIOMETRIC` | Install-time | Fingerprint / face unlock if you turn on App Lock |
| `CAMERA` | Optional (runtime) | Powers the offline CameraX + ZXing barcode / SKU scanner in **Inventory** and **Billing** — zero selfies uploaded |
| `BLUETOOTH` / `BLUETOOTH_CONNECT` | Optional (runtime on Android 12+) | Connects to paired Bluetooth ESC/POS thermal printers (**58mm** / **80mm**) for printing receipts |
| `SEND_SMS` | Optional (requested at runtime) | Used only for direct SMS sending when you choose that feature. SMS is sent through your SIM/mobile operator, not a free Apna Hisaab messaging service |
| Photos, Files & Voice | Zero extra permissions | Uses Android's built-in Photo Picker, file/folder pickers (including external backup mirroring), and system speech recognizer for **Voice Entry** — no creepy full-storage or always-on mic access |

---

## SMS Charges

### Important: SMS Charges & Mobile-Operator Fees

**Direct SMS messages may cost you money.** Apna Hisaab does not provide free SMS credits and does not pay your mobile operator's messaging charges (turns out telecom companies still like money).

- When you choose a direct-SMS feature, the message is sent using your phone's SIM and mobile network. Your mobile operator may deduct SMS balance or charge you according to your recharge plan, tariff, and applicable terms.
- Some plans include a limited SMS allowance; others may charge per message. Special, international, roaming, or other non-standard messages may have different rates. Check with your operator before enabling or using direct SMS.
- Each SMS segment may be counted separately. Long messages, Unicode characters (including some Hindi text), and multi-part messages can use more than one SMS segment and may therefore cost more than one standard SMS.
- **WhatsApp messages are not SMS.** Sharing or sending through WhatsApp does not use your SMS allowance, but it requires WhatsApp and an internet connection; your mobile data or Wi-Fi plan may apply.
- Apna Hisaab does not add a messaging fee. Any SMS charge is imposed by your SIM/mobile operator and is your responsibility.
- If you do not want possible SMS charges, do not grant the SMS permission or use direct-SMS sending. Use WhatsApp sharing or another non-SMS option instead.

Permission is optional. Review the recipient and message before sending, and check your operator's current tariff for exact pricing. Apna Hisaab cannot display or guarantee your carrier's SMS rates.

---

## Getting Started

1. Install **Android Studio** (with JDK 17+ and Android SDK 36 — grab a coffee, it's a big download).
2. Clone the repo:
   ```bash
   git clone https://github.com/AdityaChuhan-bot/Apna-Hisaab.git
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

On every push to `main` (or when manually started from GitHub Actions), [`.github/workflows/release.yml`](.github/workflows/release.yml) runs the unit tests, builds an installable **debug-signed APK**, and uploads it to GitHub Actions. It publishes to [GitHub Releases](https://github.com/AdityaChuhan-bot/Apna-Hisaab/releases) only if a persistent compatible debug key has been configured. Otherwise the workflow generates a temporary Android debug keystore. The generated APK is for testing and is not a production/Play Store-signed release.

---

*Built with AI Studio & GitHub Actions — and a deeply personal grudge against in-app ads.*


### Android build and safe updates

CI runs unit tests and produces an APK artifact for every pull request and main build.
A fresh random debug keystore is not compatible with an existing install; therefore
CI only publishes a new release when the maintainer configures the persistent
`APNA_HISAAB_DEBUG_KEYSTORE_BASE64` repository secret (the existing compatible
debug key, with alias `androiddebugkey` and password `android`). Do not upload or
commit the keystore itself. Check its signing certificate against the installed
app before enabling release publishing. CI build tags and APK version codes use
the same run number. Existing releases are preserved. Back up all app data before
any reinstall, especially if the prior app was signed with a different key.

### Side-by-side testing without replacing your ledger

Download the **apna-hisaab-qa-build-N** artifact from a successful Actions run, extract
`Apna-Hisaab-QA.apk`, and install it alongside your existing app. Its package is
`com.aistudio.khatapro.v9k2mx.qa`, separate from the normal app, and it is labeled
**Apna Hisaab QA**. It has its own app-private database and settings; automatic
release updates, direct background SMS and APK installation permissions are disabled.
Use dummy customers and transactions. Don't import live data or send actual payment
requests. QA builds may be signed with different temporary keys, so only reinstall the
disposable QA package if needed. Never uninstall your live app to install a QA build.
A ledger JSON backup contains attachment paths, not the attached photo bytes;
preserve original bill photos separately before considering any live-app migration.
