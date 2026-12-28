# Expense Tracker

An offline Android app for tracking personal income and expenses. It can import transactions from Kotak statement PDFs, likely transactions from bank SMS messages and supported Kotak811 notifications, and keep an Excel backup that can be imported later.

> **Project status:** A personal testing build. Check imported transactions against your bank statement; SMS formats and device behaviour vary. This app does not connect to a bank or provide live account balances.

## Features

- **Dashboard:** Opens to the current calendar month, even before any transactions are recorded; earlier recorded months can be selected. Shows monthly credit, debit and net totals, the share of money received that was spent, average spend per day and a category breakdown. Choose the month salary starts from and pick that credit from Tracker; salary is never typed or added separately. Later months are matched by SMS wording, amount, or payer name, and any month can be corrected by picking its credit. Earlier months show no salary.
- **Transaction tracker:** Add, edit and delete entries; filter by type, category, date or bank; and filter. The gear button opens transaction actions and filters; SMS and PDF imports are on the Profile page. Switch between a list and a spending calendar, and choose a month or year in the tracker or on Home. Bank labels are derived from supported messages and can be edited. Uncategorized expenses are marked for review.
- **Spending calendar:** See each day’s debit total, select a past or current date, and view its credit and debit transactions. Future dates are unavailable until the day arrives. Calendar and list share the selected month and filters. Transaction cards show the stored time as a reference; it may be the alert receipt time or the time a manual entry was made, not the exact payment time.
- **Salary matching:** A selected bank SMS can define a salary pattern. Future messages match only when the bank, amount and normalized SMS pattern match; ambiguous matches require manual selection. If the original SMS or bank name is unavailable, choose each month manually.
- **SMS import:** With permission, scans messages on the device for likely bank transactions. It checks transaction patterns and rejects examples such as OTPs, promotional messages and failed payments. Rules are conservative and cannot recognise every bank format or authenticate an SMS sender.
- **Kotak811 notifications:** After the user enables notification access, the app reads supported transaction alerts from the Kotak811 package on-device. Supported alerts can create Tracker entries even when no SMS arrives. A notification and SMS can be linked as one transaction when amount, transaction type, bank, last four account digits and normalized payee match within 20 minutes, with one unambiguous unmatched candidate. Different or missing details, multiple candidates, older SMS records without matching metadata, and alerts arriving later may produce separate entries. Similar genuine payments can still be difficult to distinguish; review your Tracker.
- **Bank statement import:** In Tracker, choose a Kotak account statement PDF (password-protected files are supported; the password is not stored). Rows are matched one-to-one with existing entries by the 12-digit reference in stored SMS, then by amount and date, and a summary is shown before anything is saved. An SMS scanned later for an imported payment is linked to it. If any row cannot be read and checked against the running balance, nothing is imported. The statement has no time of day, so imported entries show 12:00 PM.
- **Monthly reminder:** From the 2nd of each month the app asks, at most once a day when opened, for last month’s statement until a statement covering that month is imported.
- **Profile and settings:** Name, salary, regular payee categories and light, dark or scheduled automatic appearance (light 6:00 AM–6:00 PM; dark 6:01 PM–5:59 AM).
- **App lock:** An optional setting uses the phone’s biometric prompt or screen lock to protect app screens. After authentication, the session stays unlocked while the process remains active until the phone goes to sleep. Android can stop the process in the background, in which case authentication is requested again.
- **Home-screen widget:** A glance at the monthly overview and an entry point to the app. The widget continues to show amounts when app lock is enabled.
- **Excel backup and restore:** Save an `.xlsx` workbook to a folder selected by the user. The first successful setup creates a backup; on the first app opening on subsequent days, it attempts to update the same named workbook. Each month has a readable sheet, and an `App data` sheet holds the records and settings required by restore. Restore merges entries and retains existing data; saved SMS fingerprints help prevent duplicate SMS imports. If a match cannot be established safely, restore stops instead of guessing.

## App flow

1. Open **Profile & settings** to set your name. In the **Monthly salary** card, tap **Edit**, choose the start month and pick the salary credit.
2. In **Tracker**, tap the gear to add transactions or expand filters. Import SMS from **Profile**. Use the list or calendar view to browse entries. To process supported Kotak811 alerts, enable **Bank notifications** under **Profile & settings** and grant notification access in Android settings.
3. View monthly totals on **Home**. Categorize Tracker transactions to organize spending.
4. Each month, import last month’s bank statement PDF from the Profile page.
5. Choose a folder for **Automatic backup** when prompted. Use **Import backup** to merge a previously created Expense Tracker workbook into the app.

The app saves transactions and settings in private app storage on the device. The Excel workbook is separate and is not encrypted by the app; anyone with access to that file may be able to read its contents. A backup on the same device can be lost if the device is lost, reset or damaged; keep another copy if recovery matters.

## Privacy and permissions

- `USE_BIOMETRIC` lets Android show its biometric prompt. The app does not receive or store fingerprint or face data. On older devices or when biometrics are unavailable, the phone’s screen lock can be used. App lock protects the app UI; it does not encrypt the Excel backup or hide widget amounts.
- `READ_SMS` and `RECEIVE_SMS` support SMS import and incoming bank-message processing. These permissions provide access to SMS beyond bank messages, including potentially sensitive messages; the app filters likely transactions on-device.
- **Notification access** is an optional special Android permission enabled in system settings, rather than the ordinary App permissions list. Android grants the listener access to notifications from other apps; the listener checks the package and processes only supported Kotak811 transaction alerts. No notification contents are sent to a server by this app.
- Android may restrict SMS access for APKs installed outside an app store. Manual transactions are available without the permission.
- The manifest does not request `INTERNET`. Excel backup access is granted through Android's folder picker.
- An SMS or notification alert is not proof that a transaction settled. A fingerprint is based on sender, message text and calendar date, so truly identical messages from the same sender on the same day can be treated as one.
- Automatic backup depends on folder access, device state and opening the app; verify the workbook exists before relying on it. Restore uses the app's own workbook format, including its `App data` sheet; a general CSV or arbitrary Excel file is not a full backup.

## Tech stack

| Area | Technology |
| --- | --- |
| Platform | Android, minimum API 26 (Android 8); target / compile API 36 |
| App code and UI | Java, Android platform UI APIs and XML resources |
| Local storage | SQLite and Android SharedPreferences |
| Backups | Android Storage Access Framework and XLSX (OOXML) |
| Build | Android Gradle Plugin 8.9.1 and Gradle wrapper |
| Package | `com.suriya.expensetracker` |

## Build and run

1. Install Android Studio, Android SDK Platform 36, Android SDK Build Tools and JDK 17 or 21 (configure it as the Gradle JDK in Android Studio).
2. Open this folder in Android Studio. Let Gradle sync; install any required SDK components when prompted.
3. Run the `app` configuration on an Android device or emulator. SMS features require a device and permissions capable of accessing SMS.

From a terminal, with the Android SDK configured via Android Studio or `ANDROID_HOME`:

```powershell
.\gradlew.bat :app:assembleDebug
```

On macOS/Linux, use `./gradlew :app:assembleDebug`. The debug APK is generated in `app/build/outputs/apk/debug/`.

This repository does **not** contain the signing key used for previously shared APKs. An Android update must be signed with the same key as the installed app; an independently generated debug key can cause an update to be rejected. Keep signing keys and passwords private and backed up separately. This is not a Play Store release configuration.

## Project structure

```text
Expense-Tracker/
├── app/
│   ├── build.gradle
│   └── src/main/
│       ├── AndroidManifest.xml
│       ├── java/com/suriya/expensetracker/
│       │   ├── MainActivity.java        # Dashboard, tracker and settings
│       │   ├── AppLock.java             # Device-sleep session state
│       │   ├── LockActivity.java        # Lock screen for app access
│       │   ├── DeviceAuthenticator.java # Android biometric / screen-lock prompt
│       │   ├── Store.java               # SQLite data and SMS import
│       │   ├── SmsRules.java            # SMS parsing and filtering
│       │   ├── BankNotificationListener.java # Android notification listener
│       │   ├── KotakNotificationRules.java    # Supported Kotak811 alert formats
│       │   ├── SpendingCalendarRules.java    # Calendar display and filters
│       │   ├── BankNames.java           # Sender and bank identification
│       │   ├── SalaryPage.java          # Monthly salary setup
│       │   ├── SalarySettings.java      # Salary matching and carry-forward
│       │   ├── StatementImport.java         # Statement PDF import
│       │   ├── StatementRules.java          # Statement reading and matching
│       │   ├── BackupManager.java       # Folder access and backup writes
│       │   ├── BackupSnapshot.java      # Backup data and restore merge
│       │   ├── WorkbookIO.java          # XLSX reading and writing
│       │   └── ExpenseWidget.java       # Home-screen widget
│       └── res/                         # Layouts, icons and themes
├── gradle/wrapper/                      # Gradle wrapper
├── tests/                               # Standalone Java and Android checks
├── build.gradle
├── settings.gradle
└── README.md
```

## Limitations and testing

SMS and notification parsing are heuristic: bank formats and devices vary, and valid transactions can be missed. Notification support is limited to specific Kotak811 formats; other apps and unrecognized text are ignored. The app does not retrieve dismissed notification history. Matching does not guarantee that duplicates or false matches are impossible. Bank selection and manual entry are available for corrections. Excel restore and automatic backups should be tested with copies before deleting app data. Monthly sheets are for reading; the `App data` sheet is essential for restore and should not be removed or modified.

The `tests/` directory contains focused checks for SMS and Kotak811 parsing, calendar rules, bank labels, salary, statement, and workbook reading/writing. Android-dependent integration checks require an Android runtime; these standalone checks are not automatically wired into the Gradle test task.

## Gmail and duplicates

**Profile > Gmail** connects a mailbox with read-only access through Google sign-in (needs internet access and an Android OAuth client in Google Cloud). **Sync bank mails now** reads Kotak UPI alert mails from `bankalerts@kotak.bank.in` (verified by their DKIM signature), starting from the previous month, and matches them to SMS, notification and statement entries by UPI reference number, or by account, amount and time. After the first sync, new mails are also read when the app is opened. Home shows **possible duplicates** (same amount from two different sources) so you can keep one or both.

**Profile > Statement password** (or the tick box when a PDF asks for it) keeps the password encrypted with Android Keystore, so statements open without typing it. It is not part of backups.
