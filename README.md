# Budget Tracker

Personal Android budget-tracking app — Kotlin, Jetpack Compose, Room. All data stays on-device.

## Features

- **Auto-detection** via `NotificationListenerService` (banking/payment app notifications) and SMS `BroadcastReceiver`
- **Purpose prompt** — high-priority notification with quick category actions when a transaction is detected
- **Transaction history** — search, filter by category/date, tap to edit
- **Reports** — weekly, monthly, and yearly spending with bar charts
- **Manual entry** — add or edit transactions via FAB
- **Settings** — permission management with clear explanations

## Requirements

- Android Studio Ladybug (2024.2+) or newer
- JDK 17
- Android SDK 35
- Physical device recommended (SMS + notification listener need real apps)

## Setup

1. Open the project folder in Android Studio
2. Let Gradle sync (downloads dependencies)
3. Connect your phone with USB debugging enabled
4. Run the app
5. Go to **Settings** tab and grant:
   - SMS permissions
   - Notification access (enable "Budget Tracker Transaction Detection")
   - Battery optimization exemption

## Project Structure

```
app/src/main/java/com/budgetapp/tracker/
├── data/
│   ├── entity/       # Transaction, ParserPattern, TransactionDirection
│   ├── dao/          # Room DAOs
│   ├── database/     # BudgetDatabase + default parser seed
│   ├── parser/       # TransactionParser (regex-based, customizable)
│   └── repository/   # TransactionRepository
├── service/
│   ├── TransactionNotificationListener.kt
│   ├── SmsTransactionReceiver.kt
│   ├── PurposePromptManager.kt
│   └── PurposeActionReceiver.kt
├── viewmodel/        # History, Edit, Reports, Settings
└── ui/
    ├── history/      # Transaction list
    ├── transaction/  # Add/Edit form
    ├── reports/      # Charts & summaries
    ├── settings/     # Permissions
    └── navigation/   # Bottom nav + routes
```

## Customizing Parser Patterns

Default patterns for JazzCash, EasyPaisa, and generic bank SMS are seeded on first launch into the `parser_patterns` table. Each pattern includes:

| Field | Purpose |
|-------|---------|
| `sourceName` | Display name |
| `packageName` | Android package for notification matching |
| `smsSenderPattern` | Regex for SMS sender |
| `amountRegex` | Regex to extract amount (capture group 1) |
| `merchantRegex` | Optional merchant/recipient extraction |
| `debitKeywords` / `creditKeywords` | Comma-separated direction hints |

Extend the Settings screen or use a DB inspector to edit patterns for your specific banks.

## Architecture

- **MVVM** with ViewModels + Repository
- **Room** + Kotlin Flow for reactive UI
- **Jetpack Compose** + Material 3
- **Compose Canvas** bar charts (swap in Vico later if desired)

## Notes

- This app is for personal single-device use — no backend, no cloud sync
- Notification listener requires manual enable in system settings (Android security requirement)
- On Android 13+, POST_NOTIFICATIONS permission is requested for purpose prompts
- Dismissed purpose prompts save transactions as "Uncategorized"
