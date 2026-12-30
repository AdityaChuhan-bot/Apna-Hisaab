# Apna Hisaab for iOS

A native SwiftUI companion application in the existing Android repository. It uses SwiftData for durable, on-device records and integer paise (`Int64`) for financial amounts. No ledger data is sent to a service.

## Project structure

- `ApnaHisaab/Finance.swift` — exact rupee parsing, paise formatting, checked addition, ledger balance rules.
- `ApnaHisaab/Models.swift` — SwiftData party, ledger-entry, cashbook, and audit models.
- `ApnaHisaab/RootView.swift` — dashboard, account list/detail, global entries, and cashbook screens.
- `ApnaHisaab/Forms.swift` — account and financial-entry forms, local JSON export, appearance and device-auth controls.
- `ApnaHisaabTests/FinanceTests.swift` — XCTest coverage for parsing, signed balances, rounding, formatting, and overflow.
- `ApnaHisaabTests/ModelPersistenceTests.swift` — SwiftData in-memory save/fetch smoke test for account and audit models.
- `ApnaHisaabUITests/AppFlowUITests.swift` — Simulator UI smoke test for overview, account creation, tab navigation, cashbook form, settings, and screenshots.
- `project.yml` — XcodeGen project definition; CI generates the `.xcodeproj` from this manifest.

## Requirements and build

- iOS 17.0 or later (SwiftData requirement).
- Xcode 16.4 or a compatible later Xcode, plus XcodeGen.

```sh
brew install xcodegen
cd ios
xcodegen generate
xcodebuild test -project ApnaHisaab.xcodeproj -scheme ApnaHisaab \
  -destination 'platform=iOS Simulator,name=iPhone 16' CODE_SIGNING_ALLOWED=NO
```

The GitHub Actions workflow at `.github/workflows/ios-build.yml` builds and tests on macOS, discovers an available iPhone simulator, exports screenshots from XCUITest, and uploads the simulator `.app` ZIP, screenshots, and `.xcresult` test bundle. To review screenshots without a Mac, open the successful Actions run in GitHub and download the artifact named `apna-hisaab-ios-screenshots-<run number>`; screenshots are exported as readable PNG filenames and need no Xcode to view. The UI test launches with an in-memory SwiftData store, so test records do not touch persistent app data. A simulator build is not an installable App Store IPA. Installing on a physical iPhone requires Apple signing/provisioning and distribution is outside this unsigned CI artifact.

## Architecture and accounting

SwiftUI views use SwiftData's local model container. A ledger balance is derived from opening balance plus active entries; `YOU_GAVE` adds to the amount owed to the business and `YOU_GOT` subtracts from it. Amount input is parsed to paise with `Decimal` rounding, and values are persisted as signed integer paise. No binary floating-point is used for money. Deletion from ledger lists is soft deletion; the account and global entry screens exclude those entries from totals. Accounts, entries, and cashbook records survive relaunch through SwiftData.

## Implemented iOS functionality

- Dashboard with derived receivables, payables, net position, and recent activity.
- Customer/supplier account creation, search, opening balances, account detail, and archive by swipe.
- Ledger entries for give/receive, method, description, note, and optional due date; global search and soft deletion.
- Cashbook in/out creation, totals, activity, and soft deletion.
- Appearance preference, device-owner authentication prompt, local JSON export/share, and basic local audit records.
- Accessibility labels and native dynamic layouts through standard SwiftUI controls; system light/dark appearance.

## Feature parity gaps and known limitations

The initial native port is deliberately narrower than the Android application. Not yet ported: editable existing ledger entries and undo/recycle-bin restore; multi-business books; durable audit-history UI; full backup restore/import (including OkCredit/PDF/CSV); recurring transactions; invoices/GST, inventory, barcode scanning, receipt printing, UPI QR/business cards, reminders/notifications, contacts, SMS/WhatsApp actions, reports/aging/export formats, widgets/shortcuts, localization, custom animation controls, PIN lock/auto-lock/blur-on-app-switch. Face ID/passcode is currently a verification action and is not yet wired to a persistent app-lock lifecycle. The JSON export is unencrypted and has no matching restore flow; treat it as sensitive. Phone number validation and duplicate-account detection are not implemented. No claim of full Android feature parity is made.

## Verification status

A CI build/test result is only verified after `.github/workflows/ios-build.yml` has completed successfully. This Linux environment cannot run Xcode locally. See the GitHub Actions run for actual macOS compilation, unit-test and simulator UI-test output; the uploaded screenshots show the tested screens. No physical-device installation or App Store signing is included.
