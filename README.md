# Paylog

A personal Android expense tracker. It records payments from bank SMS, Gmail alerts and bank statements, matches the same payment across those sources, and shows where the money went.

> **Status:** a personal build, made for my own banks and phone. Check entries against your bank statement. Paylog does not connect to any bank and cannot read a live balance.

The app was earlier called Expense Tracker and Spendlog. The package name is still `com.suriya.expensetracker`.

## Screens

### Home
- **Current month:** the money in your banks (worked out from the balance you typed once, plus everything recorded since), with a figure for each bank.
- **Past months:** what was left, or how much was overspent.
- Money received and spent, with the number of transactions.
- Cards for payments still to be sorted and for possible duplicates.
- **Where it went:** a ring chart with the top three categories. Tap another colour to see that category alone.
- **Recent:** the last four transactions.

### Transaction
- Search by payee, category or bank.
- All, Spent or Received, as a list or a spending calendar.
- The gear button adds a transaction (for cash) and opens filters.

### Summary
- By month or year.
- **Overview:** came in, went out, what is left, each bank's in and out, a comparison with the period before, and spending over time.
- **Categories:** every category, with its payments.
- **Payments:** biggest payments, who you paid most, and payments that repeat.

### Profile
- Sync Gmail, Import SMS and Statement.
- Bank balances, categories, regular payees, salary, lent and borrowed.
- Appearance (light, dark or automatic), app lock, reminders, statement password and backup.

## Where transactions come from

| Source | Notes |
| --- | --- |
| Bank SMS | Read on the phone. OTPs, promotions and failed payments are rejected. |
| Gmail | Read-only access to Kotak alert mails, checked by their DKIM signature. Mail is read when the app is opened or when you tap Sync Gmail. |
| Kotak statement | PDF or CSV. |
| IOB statement | PDF. |
| Manual entry | For cash and anything missed. |

Statements are checked against their running balance. If a file cannot be read correctly, nothing is imported.

### Duplicates and own transfers
The same payment can arrive by SMS, mail and statement. Entries are matched by reference number, or by account, amount and time, so it is counted once. Matching is not perfect: Home lists possible duplicates for you to decide. Money moved between your own banks is marked as an own transfer and is not counted as income or spending.

## Privacy and permissions

| Permission | Why |
| --- | --- |
| `READ_SMS`, `RECEIVE_SMS` | Import bank messages. This access covers all SMS; the app keeps likely bank transactions only. |
| `INTERNET` | Gmail sign-in and reading bank alert mails. |
| `POST_NOTIFICATIONS`, `RECEIVE_BOOT_COMPLETED` | Reminders. |
| `USE_BIOMETRIC` | The optional app lock. The app never sees fingerprint or face data. |

- The app does **not** read other apps' notifications.
- Data is kept in the app's private storage on the phone.
- The statement password, if saved, is encrypted with Android Keystore and is not backed up.
- The Excel backup is **not encrypted**. Anyone who has the file can read it.
- The app lock protects the screens only. The home-screen widget still shows amounts.

## Backup and restore

Choose a folder once, and Paylog writes an `.xlsx` workbook there on later days when the app is opened. Each month has a readable sheet; the `App data` sheet is needed for restore, so do not edit or remove it. Restore merges entries and keeps what is already there. Keep a second copy away from the phone.

## Gmail setup

Gmail access needs your own Google Cloud project with the Gmail API enabled and an **Android** OAuth client for the package name and your signing certificate. Then connect the mailbox in **Profile > Gmail**.

## Build

Needs Android SDK Platform 36 and JDK 17 or 21. Minimum Android version is 8 (API 26).

```powershell
.\gradlew.bat :app:assembleDebug
```

The APK is written to `app/build/outputs/apk/debug/`. No signing key is kept in this repository. An update must be signed with the same key as the installed app, otherwise Android refuses it.

## Code layout

All sources are in `app/src/main/java/com/suriya/expensetracker/`.

| Files | What they do |
| --- | --- |
| `MainActivity`, `HomeScreen`, `SummaryPage`, `TrackerRows`, `TransactionSheet` | Screens |
| `NavBar`, `Glass`, `Backdrop`, `Segments`, `Look`, `Tones`, `Fonts` | Look and feel |
| `Store` | SQLite storage |
| `SmsRules`, `MailRules`, `MailAccount` | SMS and mail reading |
| `StatementImport`, `StatementRules`, `CsvStatement`, `IobStatement` | Statement import |
| `AlertMatchRules`, `DuplicateRules`, `TransferRules` | Matching, duplicates and own transfers |
| `BankBalance`, `RepeatRules`, `Reminders` | Balances, repeating payments and reminders |
| `BackupManager`, `BackupSnapshot`, `WorkbookIO` | Excel backup |

## Tests

`tests/` holds standalone Java checks for the parsing, matching, statement, calendar and workbook rules, using made-up data. They are not wired into Gradle. Example:

```powershell
javac -encoding utf-8 -sourcepath app/src/main/java -d local-build tests/IobStatementTest.java
```

```powershell
java -cp local-build com.suriya.expensetracker.IobStatementTest
```

A few tests need an Android device or emulator.

## Limitations

SMS, mail and statement formats differ between banks and change over time, so a payment can be missed or read wrongly. The IOB and Kotak readers were built against the formats seen on one person's accounts.
