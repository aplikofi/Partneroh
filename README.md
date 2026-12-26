# Personal Vault (`Partneroh`)

> **Vibecoded App:** Personal Vault is a **vibe-coded** (AI-assisted) personal Android app built to solve everyday offline tracking in one place. Expect rough edges, a few unfinished buttons, and no official warranty—always keep backups of data you care about.

**Personal Vault** (repository: **Partneroh** — `git@github.com:aplikofi/Partneroh.git`) is a **100% offline Android app** (v1.0.0) that combines four daily tools under one dark-first, distraction-free roof:

1. **Habits & Tasks** — daily routines, recurring chores, one-time to-dos, checklists, counters, timers, stopwatches, streaks, and progress charts.
2. **Money** — accounts, expenses, income, transfers, recurring bills, budgets, debts & loans, and visual spending analytics.
3. **Alarms** — strict **no-snooze** wake-up alarms that require solving math or memory puzzles (plus an optional Wake-Up Check).
4. **Egg Timer** — a twistable mechanical-style focus/Pomodoro dial with named presets and automatic habit crediting.

There is **no account**, **no login**, **no cloud sync**, **no ads**, and **no internet permission**. Everything stays on your phone.

---

## Table of Contents

- [Who It's For & Vibe-Coded Disclaimer](#who-its-for--vibe-coded-disclaimer)
- [Getting Around the App](#getting-around-the-app)
- [Module 1: Habits & Tasks](#module-1-habits--tasks)
- [Module 2: Money](#module-2-money)
- [Module 3: Puzzle Alarms](#module-3-puzzle-alarms)
- [Module 4: Egg Timer (Pomodoro & Focus)](#module-4-egg-timer-pomodoro--focus)
- [Shared Categories](#shared-categories)
- [Settings Reference](#settings-reference)
- [Phone Requirements & Permissions](#phone-requirements--permissions)
- [Privacy, Security & Backups](#privacy-security--backups)
- [Known Limitations & "Coming Soon" Items](#known-limitations--coming-soon-items)
- [Getting the App](#getting-the-app)
- [License](#license)

---

## Who It's For & Vibe-Coded Disclaimer

This app is made for anyone who wants habits, personal finance, strict alarms, and focus timers **without** handing personal data to cloud services or juggling four separate apps.

Because this is a **vibe-coded app**:
- It was created primarily through conversational AI coding rather than traditional enterprise software engineering.
- Core features work locally on-device, but you should **export JSON backups regularly** before updates or heavy use.
- Some secondary screens or menu items are still placeholders (listed under [Known Limitations](#known-limitations--coming-soon-items)).
- It is provided **as-is** under the MIT License.

---

## Getting Around the App

You can move through Personal Vault in four quick ways:

- **Side Drawer (☰ menu button or swipe from the left edge):** Displays today's live date, lets you switch between **Habits & Tasks**, **Money**, **Alarms**, and **Egg Timer**, and provides shortcuts to **Categories**, **Settings**, and **Backups**.
- **Floating 4-Icon Switcher Pill (bottom-right corner):** Quickly jump between **Habits**, **Money**, **Alarms**, and **Egg Timer** from inside any module.
- **Bottom Navigation Bar:**
  - Inside **Habits & Tasks**: `Today` · `Habits` · **`+`** · `Tasks` · `Statistics`
  - Inside **Money**: `Overview` · `Transactions` · **`+`** · `Accounts` · `Budgets`
- **Center `+` Button:**
  - In **Habits & Tasks**, opens quick creation for **Habit**, **Periodic Task**, or **Task**.
  - In **Money**, opens customizable **Quick Actions** (Add expense, Add income, Transfer funds, Debt or loan, Create budget, Create savings goal, Add account).

---

## Module 1: Habits & Tasks

### Three Types of Activities
- **Habit:** A recurring activity with full streak tracking, daily logs, and detailed statistics.
- **Periodic Task:** A repeating chore or reminder without habit statistics tracking.
- **Task:** A one-time to-do item with optional start and due dates.

### Ways to Track Progress (5 Evaluation Modes)
Available for habits, periodic tasks, and one-time tasks:
1. **Yes / No** — simple completion check.
2. **Numeric Value (Counter)** — track quantities (e.g., glasses of water, pages read) with a target unit and goal rule (**At Least**, **At Most**, or **Exactly**).
3. **Checklist** — break an activity into individual checkable sub-items.
4. **Countdown Timer** — run a live background countdown timer with a goal of either the **Full Duration** or a **Custom Goal** (in minutes).
5. **Stopwatch** — measure elapsed time with a goal mode (**Any Activity**, **Time Goal**, or **Session Goal**).

Active timers and stopwatches continue running in the background with a live status badge and notification. When a habit or task countdown timer finishes, a full-screen lockscreen alert rings with **Stop** and **+5 Min** options.

### Flexible Scheduling (8 Frequency Options)
For habits and periodic tasks:
- **Hourly**
- **Daily**
- **Weekly**
- **Monthly**
- **Repeat every N days**
- **X days per period** (per Week, Month, or Year)
- **Specific days** (selected weekdays)
- **Specific days of the year**

You can also assign a **Start Date**, optional **End Date**, **Priority** (`Low`, `Default`, `High`, `Urgent`), **Weekly / Monthly / Yearly / All-Time goals**, **Description**, **Daily Notes**, and **Reminders** (choose **Notification** or full-screen **Alarm**, with sound and vibration toggles).

### Tabs & Daily Tools
- **Today:** Unified daily schedule with category filters, a calendar date picker, progress indicators, and quick action sheets for each habit.
  - **Habit Action Sheet:** Add/edit reminder, view/edit description, write a daily reflection note, open the habit's completion **Calendar**, jump to its **Statistics**, **Share** your streak, **Edit**, or **Delete**.
  - **Streak Celebration Popups:** Celebrate milestones when completing activities (can be turned off in Settings).
- **Habits:** Switch between **Active** and **Archived** tabs, and toggle between **Streak Columns** and **Compact Grid** views.
- **Tasks:** Switch between **Single** (one-time) and **Periodic** tasks, and toggle between **List** and **Grid** views.
- **Statistics:** View completion data across **Week**, **Month**, **Year**, or **All Time** (overall or for one specific habit):
  - Summary cards: **Success Rate**, **Completed**, **Skipped**, **Failed**
  - **Habit Progress Summary** bars
  - **Status Distribution** donut chart
  - **Status by Day** vertical bar chart
  - **Progress Over Time** line chart
- **Sorting Settings:**
  - **Method:** *Global Sorting* (one rule for all), *Grouped Sorting* (grouped by Habits, Recurring, Tasks), or *Manual Sorting* (your custom order).
  - **Sort By:** `Name`, `Time`, `Category`, `Progress`, or `Priority`.
  - **Order:** `Ascending` or `Descending`.

---

## Module 2: Money

All balances, budgets, and reports are calculated locally on your phone.

### Overview Dashboard (10 Customizable Cards)
Tap the sliders/customize button on **Overview** to **hide/show** or **drag-and-drop reorder** any of the 10 cards:
1. **Total Balance** — combined balance across included accounts with a step chart and period picker (`Today`, `This week`, `This month`, `This year`, `All time`).
2. **This month so far** — pace snapshot for the current month.
3. **Accounts** — each account and how it moved this month.
4. **Cash flow** — money in, money out, and net difference.
5. **Categories** — where your money went.
6. **Budgets** — current cycle progress for each budget.
7. **Scheduled** — upcoming entries due in the next 30 days.
8. **Pending** — entries not yet counted in balances.
9. **Savings goals** — placeholder card (*see [Known Limitations](#known-limitations--coming-soon-items)*).
10. **Net worth** — assets minus liabilities across accounts (tap through to Debts & Loans).

### Accounts
Create accounts under any of these subtypes:
- `Payment Account` (Bank)
- `Savings Account` (Savings)
- `Credit Card` (Credit)
- `Investment` (Savings)
- `Precaution` (Savings)
- `Liability` (Credit)
- `Business Account` (Bank)
- `Cash` (Cash)
- `Other` (Wallet)

Each account supports a custom **name**, **currency**, **initial balance**, **icon**, **HSV custom color**, **favorite toggle**, **include/exclude from total balance toggle**, **opening date**, and **notes**.

> **Careful when deleting an account:** Deleting an account permanently deletes the transactions that belong to it. (For transfers sent *into* a deleted account, the source account's transaction stays with its destination cleared.)

### Transactions & Recurring Expenses
Record **Expenses**, **Income**, and **Transfers** with:
- **Built-in Calculator Keypad** (do quick math right inside the amount field).
- **Status:** `Settled` (counts in balances & stats), `Pending` (held out until settled), or `Scheduled` (future-dated).
- **Category**, **Tags** (color-coded labels), **Title/Payee**, **Note**, **Date & Time**, and **Exclude from budget** toggle.
- **Receipt Attachment:** Attach a receipt photo from your device (stored as a local file link — see [Backups](#privacy-security--backups)).
- **Search & Filter:** Search across notes, payees, categories, and accounts, and filter by period (`Day`, `Week`, `Month`, `Year`, `All time`), transaction type, and sheet filters.

**Recurring Expenses:**
- Set an expense to repeat automatically every **N days** (1–31), **N months** (1–12), or **N years** (1–10).
- On each due date, the app automatically logs the transaction and updates your next trigger date.
- **If a non-credit account does not have enough balance**, the recurring expense is saved as **Pending** instead of forcing a negative balance, and you receive an **Insufficient Balance Alert** notification. Credit accounts always record as Settled.
- Deleting a recurring rule cancels its future scheduled triggers.

### Budgets
- Track spending across **One category**, **Several categories**, or **All expenses**.
- Cadences: **Weekly**, **Monthly**, or **Yearly**, with custom start/end dates, notes, and optional **Rollover**.
- When **Budget alerts** are enabled in Settings, you get local notifications at **80% used** and when a budget goes **over limit**.

### Debts & Loans
- Track money you **Lent** or **Borrowed**.
- Store the person's name, principal amount, optional linked account, optional due date, and notes.
- Record **partial or full repayments** over time and track settled vs. active items.
- Pair with **Bill & Debt Reminders** in Settings for a daily summary notification of upcoming bills and due or overdue debts.

### Money Statistics Hub
Inside **Transactions**, switch to the **Statistics** tab for 10 analytics views (for settled activity in your selected period):
1. **Net & Savings Rate**
2. **Interactive Period Report** (tap the banner to open the full summary sheet)
3. **Cash Flow** (running net & spending bars)
4. **Income to Spending** (visual flow / Sankey diagram)
5. **Where It Went** (donut ring + clickable category rows to drill down)
6. **Spending Rhythm** (Sun–Sat heatmap calendar; tap a day to drill down)
7. **When You Spend** (weekday averages & time-of-day breakdown)
8. **What Changed** (compare this period vs. the prior period, filter by direction)
9. **Expense Patterns** (average spend, small tickets, most frequent, and largest 3 expenses)
10. **Flow by Account** (including transfer-exclusion summary)

### Currencies & Exchange Rates
- Supported currencies: **INR (`₹`, default)**, **USD (`$`)**, **EUR (`€`)**, **GBP (`£`)**, and **JPY (`¥`)**.
- Because the app is 100% offline, **exchange rates are not fetched online**. You can edit conversion rates manually in **Settings → Expenses → Exchange Rates** (values are expressed per 1 unit relative to INR, where `INR = 1.0`).

---

## Module 3: Puzzle Alarms

Designed for heavy sleepers who hit snooze without remembering.

### Strict No-Snooze Policy
- There is **no Snooze button**, **no Skip button**, and **no quick Dismiss button**—neither on the lockscreen alarm nor on its notification.
- While ringing, the **Back button** and hardware **Volume Up / Volume Down / Mute** buttons are blocked.
- The **only** way to silence an alarm is to solve every configured puzzle round.

### Puzzle Types & Difficulties
Choose **1 to 5 rounds** of either:
- **Arithmetic Math:** Built-in tactile number keypad (no system keyboard needed).
  - *Easy:* Two-digit addition/subtraction
  - *Medium:* `(a × b) ± c`
  - *Hard:* Larger multiplication plus/minus bigger offsets
- **Memory Grid:** Tiles flash for 2 seconds; memorize and tap the exact pattern back. A wrong tap shows an error flash and replays the pattern.
  - *Easy:* 3×3 grid (4 tiles)
  - *Medium:* 4×4 grid (6 tiles)
  - *Hard:* 5×5 grid (8 tiles)

Tap **Test Challenge** in the alarm editor to preview puzzles before saving.

### Smart Audio Pause (12 Seconds)
- Tapping the puzzle while solving **automatically mutes audio and stops vibration for 12 seconds** so you can think clearly.
- Each tap resets the 12-second countdown. If you stop interacting and it hits `0`, full-volume ringing and vibration resume automatically.

### Post-Dismissal Wake-Up Check (Optional)
- Choose a delay (**Off**, **3m**, **5m**, **10m**, or **15m**) and response window (**60s** or **90s**).
- After you solve the alarm, a notification asks: **"Wake up check — Are you really awake?"**
- Tap **"I'm awake!"** before the timer expires to confirm (and complete any one-time alarm).
- If you miss it, the alarm **escalates and re-rings full-screen** with a fresh puzzle!

### Other Alarm Features
- One-time or repeating on selected weekdays (`M T W T F S S`).
- Live **"Next alarm"** countdown pill at the top of the Alarms screen.
- Optional **custom ringtone** (or follow the default set in Settings) and **vibration toggle**.
- **Linked Habit (optional):** Automatically marks a habit completed for today when you dismiss the alarm—or after you pass the Wake-Up Check if enabled.
- **Undo** snackbar after deleting an alarm.
- Alarms automatically reschedule after phone restarts, time changes, timezone changes, or app updates.

> **Important:** Make sure all required permission banners shown at the top of the Alarms screen are enabled (see [Phone Requirements & Permissions](#phone-requirements--permissions)), and consider disabling aggressive battery optimization for Personal Vault so your phone does not delay or kill alarms.

---

## Module 4: Egg Timer (Pomodoro & Focus)

A tactile, matte-black **mechanical egg timer** built for focused work blocks.

- **Twist-to-Set Dial:** Drag horizontally across the egg dial to wind from **1 to 120 minutes**, or use quick controls (`-1m`, `15m`, `25m`, `45m`, `60m`, `+1m`).
- **Default Presets:** Ships with **Focus • 25m**, **Short Break • 5m**, and **Deep Work • 50m**.
- **Custom Named Timers:** Tap **`+`** to create timers with custom names, durations, sound, vibration, and an optional **Linked Habit** (completing the timer automatically credits that duration to the habit).
- **While Running:**
  - Keeps your screen awake while viewing the Egg Timer screen.
  - Runs in the background with an ongoing notification showing live countdown controls (**Pause / Resume** and **End**).
  - Quick extension chips: **`+1m`**, **`+5m`**, **`+10m`**.
- **When Time's Up:** Rings over your lockscreen with a full-screen completion screen featuring **Stop / Done** and **`+5 Min`**.

---

## Shared Categories

Categories are shared across **Habits & Tasks** and **Money**, and can be managed from the drawer (**Categories**) or **Settings**. You can create new categories or edit existing ones with custom icons and colors.

Pre-installed defaults:
- **Money Expenses:** Bills, Groceries, Transport, Fun, Dining, Shopping, Health, Education
- **Money Income:** Salary, Freelance, Allowance, Gifts, Other
- **Habits & Tasks:** Study, Work, Home, Art, Gym, Outdoor, Mental health

---

## Settings Reference

| Section | Setting | What It Controls |
| :--- | :--- | :--- |
| **Appearance** | Dark mode | Switch between dark (default) and light themes |
| **General** | Passcode & biometric lock | Lock the app with fingerprint or device PIN/pattern/password on open & return from background *(Android 9+)* |
| **General** | Language | Currently English only |
| **General** | First day of week | Sunday or Monday |
| **General** | 24-Hour Time | Switches app time formatting *(note: Puzzle Alarms follow your phone's system 12h/24h setting)* |
| **General** | Achievement Popups | Toggle streak/achievement celebration popups |
| **Sounds & Haptics** | Vibration on Tap | Subtle haptic feedback on taps |
| **Sounds & Haptics** | Completion sound | Plays a short tone when completing an activity |
| **Sounds & Haptics** | Goal & Achievement Sound | Plays a tone when hitting a goal or unlocking an achievement |
| **Sounds & Haptics** | Notification Sound | Choose sound for habit/task reminders and timer alerts (includes **Preview / Stop** button) |
| **Sounds & Haptics** | Alarm Sound | Default ringtone for full-screen wake-up alarms |
| **Habits & Tasks** | Hide Completed Activities | Show only incomplete items by default |
| **Habits & Tasks** | Categories / Reorder Habits / Default Screen | Manage categories, sorting rules, and choose `Today` or `Habits` as your starting screen |
| **Expenses** | Categories / Currency Symbol / Exchange Rates | Manage categories, default currency (`INR`, `USD`, `EUR`, `GBP`, `JPY`), and manual offline rates |
| **Expenses** | Budget alerts | Toggle notifications at 80% and over-budget |
| **Expenses** | Bill reminders | Enable a daily local reminder (choose time) for scheduled bills and due/overdue debts |
| **Expenses** | Export CSV | Export all money transactions as a spreadsheet-ready `.csv` file and share/save it |
| **Expenses** | Default Screen | Choose `Overview`, `Transactions`, `Accounts`, or `Budgets` as your starting Money screen |
| **Data & Backup** | Backups | Export or restore a full offline `.json` backup |
| **Data & Backup** | Manage Data | Separately **Clear Money Data**, **Clear Habits & Tasks Data**, or **Reset Everything** |
| **Data & Backup** | Customize Quick Actions | Choose which shortcuts appear in the Money `+` sheet (always keeps at least one enabled) |
| **Notifications** | Notification Settings | Opens Android's app notification screen to troubleshoot missing alerts |
| **About** | Suggestions / Share this app | Opens your device's email/share apps locally (no built-in analytics or servers) |

---

## Phone Requirements & Permissions

- **Minimum Android Version:** Android 8.0 (Oreo, API 26)
- **Target Android Version:** Android 14 (API 34)
- **Biometric / Passcode App Lock:** Requires **Android 9.0 (Pie, API 28)** or newer, with a screen lock or fingerprint configured in Android Settings.

### Permissions Explained in Plain Terms

| Permission | Why Personal Vault Needs It |
| :--- | :--- |
| **Internet** | **NOT requested.** The app cannot connect to the internet. |
| **Notifications** *(Android 13+)* | Show habit/task reminders, budget alerts, bill reminders, Wake-Up Checks, and live timer controls. |
| **Exact Alarms** *(Android 12+)* | Fire wake-up alarms, reminders, timers, and recurring expenses on time—even when your phone sleeps. |
| **Full-Screen Alerts** *(Android 14+)* | Pop puzzle alarms and finished timers straight over your lockscreen. |
| **Biometric** | Optional fingerprint/device-lock screen to protect opening the app. |
| **Run Foreground Services** | Keep ringing alarms, habit timers/stopwatches, and Egg Timer countdowns alive in the background. |
| **Vibration & Wake Lock** | Vibrate and wake your screen when an alarm or timer rings. |
| **Run at Startup (Boot Completed)** | Automatically reschedule saved alarms, reminders, and recurring expenses after restarting your phone. |

**Tip for reliable alarms & timers:** Some phone brands aggressively stop background apps. If alarms or reminders ever arrive late, go to your phone's **App Info → Battery** settings for Personal Vault and allow **Unrestricted** background usage.

---

## Privacy, Security & Backups

### 100% Offline Design
- Personal Vault does **not** request Android's `INTERNET` permission.
- Android **cloud backups are turned off** so your database does not automatically upload to Google Drive.
- Android **device-to-device transfer** (when switching directly to a new phone via cable/local transfer) *does* include your app database and settings.

### Important Security Note (Read Before Sharing Backups!)
- Enabling **Passcode & biometric lock** locks the **app screen** when you open Personal Vault or return after leaving it. (Opening system ringtone/file/share pickers from inside the app will not immediately re-lock you mid-action.)
- However, **the local database and exported `.json` / `.csv` backup files are NOT encrypted or password-protected.** Anyone who gets access to an exported backup file can read its contents in plain text. Store backup files somewhere private and safe!

### Full Backup (`.json`) vs. CSV Export (`.csv`)
- **Full Backup (`.json`)** — found in **Settings → Data & Backup → Backups** (or **Drawer → Backups**):
  - Includes: categories, habits, habit logs, habit daily notes, tasks, sorting preferences, accounts, transactions, tags, budgets, debts & loans, Overview card layout, alarms, Egg Timer presets, internal metadata, and app preferences.
  - Restoring a backup **replaces all current data** with the backup's contents.
  - **Anti-lockout behavior:** Restoring a backup automatically turns **Passcode & biometric lock OFF** so you do not get locked out on a new phone—re-enable it afterward if you want it on.
  - **Receipt photos:** Only the file path/URI reference to an attached receipt is saved in the JSON backup; the image file itself is **not** embedded inside the backup.
- **CSV Export (`.csv`)** — found in **Settings → Expenses → Export CSV**:
  - Exports **money transactions only** (Date, Time, Type, Status, Account, ToAccount, Category, Amount, Currency, Title, Note, ExcludedFromBudget, Recurring, RecurrenceInterval) in UTF-8 format for Excel, LibreOffice, or Google Sheets.
  - Cannot be used to restore data back into the app—use `.json` for backups.

### Clearing or Resetting Data
In **Settings → Data & Backup → Manage Data** (each asks for confirmation):
- **Clear Money Data** — deletes accounts, transactions, budgets, debts, and tags (keeps Habits & Tasks).
- **Clear Habits & Tasks Data** — deletes habits, logs, daily notes, and tasks, and cancels their reminders (keeps Money).
- **Reset Everything** — wipes the entire database, resets all preferences to defaults, and cancels all alarms and reminders.

---

## Known Limitations & "Coming Soon" Items

Because this is an actively evolving vibe-coded app, here are the honest gaps currently in the codebase:
- **Savings Goals:** The Overview card and Quick Actions entry exist, but tapping them currently shows *"Savings goals coming soon"*.
- **Overview Card Options Menus:** The options buttons on **Total Balance**, **Cash Flow**, and **Categories** currently show *"coming soon"* messages.
- **Diary Module:** A placeholder Diary screen exists internally, but it is **not** enabled in the drawer or navigation pill.
- **Language:** English only right now.
- **Exchange Rates:** Manual offline rates only (relative to INR); no live automatic currency conversion.
- **Alarm Clock Format:** Puzzle Alarms follow your **phone's** 12h/24h system setting rather than Personal Vault's `24-Hour Time` toggle.
- **Biometric Lock on Android 8.0 / 8.1:** The app can install on Android 8.0+, but Passcode & Biometric Lock requires **Android 9.0+**.
- **Unencrypted Exports:** `.json` backups and `.csv` exports are plain-text files with no password encryption.
- **Receipt Attachments:** Stored as device file references, not copied into `.json` backups.
- **No Cloud Sync / Multi-Device Sync:** Data lives strictly on one phone at a time unless you transfer it manually with a `.json` backup.

---

## Getting the App

Repository SSH URL:

```text
git@github.com:aplikofi/Partneroh.git
```

This is a **native Android app** (not a Python script or web app). To use it on your phone:
- Install a compiled Personal Vault `.apk` on your Android device (Android 8.0+), **or**
- Open the cloned repository in Android Studio (Java 17 / Android SDK 34) and run it directly on your device or emulator.

*(See [`requirements.txt`](requirements.txt) for a quick note explaining why there are no Python dependencies and listing the Android requirements instead.)*

---

## License

This project is licensed under the **MIT License** — see the [`LICENSE`](LICENSE) file for details.
