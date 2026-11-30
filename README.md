# Daily Hisab (ڈیلی حساب)

**Every Rupee. Every Responsibility. One Place.**

Daily Hisab is an offline-first, bilingual (**English & Urdu**) personal finance Android app built with **Kotlin**, **Jetpack Compose**, **Material 3**, **Room**, and optional **Firebase Cloud Firestore** sync. Underneath its clean everyday interface runs a true **double-entry accounting engine** (`∑ Debits = ∑ Credits`) designed to keep personal cash, bank accounts, loans, **Amanat (Custody)** funds, virtual savings goals, and monthly budgets completely transparent and balanced.

---

## Screenshots

| Home Dashboard | Expense & Income Entry | Responsibilities (Loans & Amanat) | Financial Reports |
| :---: | :---: | :---: | :---: |
| ![Home Dashboard](docs/screenshots/home_dashboard.jpg) | ![Expense & Income Entry](docs/screenshots/expense_entry.jpg) | ![Responsibilities and Custody](docs/screenshots/hisab_custody.jpg) | ![Financial Reports](docs/screenshots/financial_reports.jpg) |

> *Clean UI previews showcasing Daily Hisab's Material 3 light theme, emerald & terracotta semantic palette, Home keyword/category search, Amanat custody breakdown, and 6-month cashflow charts.*

---

## Download APK

A ready-to-install Android debug APK is included in this repository:

- **Direct APK file:** [`apk/DailyHisab-debug.apk`](apk/DailyHisab-debug.apk)

### How to Install on Android
1. Download [`apk/DailyHisab-debug.apk`](apk/DailyHisab-debug.apk) to your Android phone.
2. Open the downloaded `.apk` file from your Files app or browser downloads.
3. If prompted, enable **Install unknown apps** for your file manager or browser.
4. Tap **Install** and launch **Daily Hisab**.

---

## Key Features

- **Double-Entry Balanced Ledger:** Every income, expense, transfer, loan, custody event, and balance reconciliation posts balanced debit/credit legs. Entries are never silently deleted—reversals preserve full audit history.
- **Home Search & Category Filter:** Filter expense and income entries directly on the Home screen by keyword (description, English/Urdu category name, custom category, or account), entry type, or category chips, with live matched totals.
- **Multi-Account & Multi-Currency Support:** Track Cash, Bank Accounts, Mobile Wallets, and Savings Accounts across currencies with explicit FX rate cross-currency transfers and an interactive currency switcher on the Home hero card.
- **Loans & Amanat (Custody) Management:**
  - Record borrowed and lent loans, partial/full repayments, interest/fees, and edit loan details safely with automatic ledger adjustments.
  - Track **Amanat (Custody)** funds held on someone else's behalf—separating physically held cash, temporary personal use (with dashboard replenishment alerts), and expenses spent for the owner.
- **Virtual Savings Goals & Monthly Budgets:** Reserve money virtually inside existing accounts without altering real bank/cash totals, and monitor monthly category spending limits with visual progress bars.
- **Recurring Rules, Receipts & Reminders:** Automate daily, weekly, or monthly bills/salaries, attach receipt photos via the zero-permission Android Photo Picker, and schedule local reminders.
- **Bilingual English & Urdu (RTL):** Instant language switching across the entire UI with locally bundled **Plus Jakarta Sans** (tabular numerals) and **Noto Naskh Arabic** typography, plus Light, Dark, and System themes and 4-digit PIN lock.
- **Offline-First with Cloud Sync & Encrypted Backups:**
  - Works 100% offline using local Room SQLite storage.
  - Optional **Google Sign-In + Firebase Cloud Firestore** bidirectional sync so your accounts, ledger, loans, custody, goals, budgets, and reminders restore automatically after reinstalling or switching phones.
  - Local **AES-256-GCM encrypted JSON** export and restore via Android Storage Access Framework (SAF).

---

## Tech Stack

| Layer | Technologies |
| :--- | :--- |
| **Language & UI** | Kotlin, Jetpack Compose, Material Design 3, Adaptive Navigation (`NavigationBar` / `NavigationRail`) |
| **Architecture** | MVVM (`ViewModel`, `StateFlow`, `collectAsStateWithLifecycle`) + Double-Entry Financial Engine |
| **Local Persistence** | Room (SQLite + KSP), Jetpack DataStore Preferences |
| **Cloud & Auth** | Firebase Firestore, Firebase Auth, Jetpack Credential Manager (Google Sign-In) |
| **Testing** | JUnit 4, Robolectric, Coroutines Test, Firestore Security Rules Emulator Tests |

---

## Building from Source

### Prerequisites
- Android Studio (Ladybug / Meerkat or newer) or JDK 17+ with Android SDK 36
- Gradle

### Build & Test Commands
```bash
# Build Debug APK
gradle :app:assembleDebug

# Run Unit & Robolectric Tests
gradle :app:testDebugUnitTest
```

The generated APK is output to:
```text
app/build/outputs/apk/debug/app-debug.apk
```

### Firebase Configuration
Cloud sync uses Firebase Auth (Google Sign-In) and Cloud Firestore. If you are deploying your own Firebase project, place your `google-services.json` in `app/` and deploy `firestore.rules` to your Firebase project. The app continues to work fully offline without sign-in.

---

## License

This project is provided for personal and educational use.
