# Meeqat (ميقات)

A bilingual **Arabic (RTL) & English (LTR)** Android app for daily prayer times, task scheduling, and goal planning — featuring a live prayer countdown, prayer-linked routines, flexible recurring & one-time tasks, Mosque prayer tracking, statistics, **Goals & Vision** with an AI Goal Coach (using each user's personal Gemini API key), reminders, four resizable home screen widgets, and offline JSON backup/restore.

---

## Features

### Prayer Times & Calculation
- **Live Next Prayer Countdown** with automatic transition across the five obligatory prayers (*Fajr, Dhuhr, Asr, Maghrib, Isha*) and Sunrise marker.
- **Auto & Manual Modes**: calculate times astronomically offline or enter custom prayer times manually.
- **Calculation Methods**: Umm al-Qura (Makkah), Egyptian General Authority, University of Islamic Sciences (Karachi), Muslim World League (MWL), Tehran, ISNA, and Custom Fajr/Isha angles.
- **Asr Juristic Method**: Shafi'i / Standard and Hanafi.
- **Location Options**: one-tap device location detection, built-in city presets, or manual latitude, longitude, and timezone offset.
- **Hijri & Gregorian Dates** displayed offline using tabular Islamic calendar calculation.

### Flexible Task Scheduling
- **Quick 2-Option Add Flow**: choose between a **Recurring Task** or a **One-Time Task**.
- **Recurring Tasks**:
  - Repeat on selected **days of the week**
  - Repeat **every N days** (with optional end date)
  - Repeat across a **bounded date range** (with optional weekday filter)
- **One-Time Task Library**: maintain a separate reusable list of occasional tasks (e.g., voluntary fasting) and toggle them onto or off any specific day without cluttering your recurring schedule.
- **Time Modes**:
  - **Fixed Time** (start time & duration)
  - **Prayer-Linked** (before or after any prayer by a custom offset)
  - **Untimed / Flexible** (sortable daily checklist items)
- **Categories & Color Coding** with duplicate, edit, delete, and reorder support.

### Daily Tracking & Views
- **Timeline & Vertical Views** with week navigation, quick jump to today, and **Mosque Prayer Tracking** (*X/5* obligatory prayers).
- **Weekly Snapshots** preserve past weeks' schedules, prayer times, and completion records accurately.

### Statistics, Goals & Achievements
- **Multi-Timeframe Analytics**: Week, Month, Year (with heatmap), and All-Time summaries.
- **Completion Rates & Streaks**: unified daily score combining tasks and obligatory prayers, active streak counter, best streak, perfect days, and task consistency rankings.
- **Custom Goals & Milestones** with unlock notifications and starter goal templates.

### Goals & Vision (الأهداف والرؤية)
- **Dedicated «أهدافي» (My Goals) Dashboard**: highlights a single **Primary Goal** (enforced via Room `@Transaction`) alongside drafts, secondary active goals, postponed/paused goals, and completed goals.
- **Smart AI Goal Coach («مدرب أهدافي الذكي»)**:
  - Connects directly to **Google Gemini REST API (`v1beta`)** over HTTPS using each user's own personal **Gemini API key** entered in **Settings → AI (Smart Goal Coach)** — ideal for sharing `Meeqat.apk` directly via WhatsApp or GitHub with zero Firebase App Check token errors and zero embedded keys.
  - Keys are encrypted locally using **Android Keystore (`AES/GCM/NoPadding`)**, excluded from Android Auto Backup & JSON exports, and sent exclusively via the `x-goog-api-key` HTTP header.
  - Strict coaching rules: asks **one question per turn**, challenges vague or unrealistic goals, respects your daily time budget, and skips already-answered stages.
  - Guided **8-stage visual progress bar**: Collect Goals (`10%`), Priority & Motivation (`20%`), Clear Outcome (`35%`), Test Realism (`50%`), Identify Obstacles (`65%`), If-Then Plan (`80%`), First 20-Min Step (`90%`), and Review & Approve (`100%`).
  - Full-screen keyboard-safe chat layout (bottom navigation bar hidden inside chat, single clean IME inset handling).
  - Editable target year, daily minutes, starter prompt template, auto-saved local drafts, stop/cancel generation, retry without duplicating messages, and localized offline/key error banners.
- **Manual Ready Plan Editor**: create or edit plans offline using structured fields (title, description, motivation, outcome, deadline, daily time, execution steps, weekly plan, obstacles, dynamic If-Then rules, first 20-min step, notes) and/or full raw plan text.
- **Real Execution Tracking (Separate from Setup Progress)**: daily completion/missed logging with reason & minutes spent, interactive 14-day commitment grid, consecutive streak, weekly review with top missed reasons, and full progress history. Displays `—` until real logs exist.

### Home Screen Widgets (4 Separate, Resizable, View-Only)
All widgets adapt automatically as you resize them, sync with your in-app **language (Arabic RTL / English LTR)**, **theme (Light / Dark / System)**, and **accent color**, refresh on data changes, prayer transitions, midnight rollovers, and device boot/time changes, and open the app directly when tapped.

| Widget | Default Size | Contents | Tap Action |
| --- | --- | --- | --- |
| **Prayer & Tasks** | 4×3 | Live next prayer countdown, 5-prayer status strip, Hijri/Gregorian date, and today's tasks | Opens **Schedule** |
| **Prayer Times** | 4×2 | Live `Chronometer` countdown to next obligatory prayer, location, and all 5 prayers with Mosque dots | Opens **Schedule** |
| **Today's Checklist** | 3×3 | Unified completion count, 5 Mosque prayer indicators, and today's timed & flexible tasks | Opens **Schedule** |
| **Daily Progress & Streak** | 2×2 | Daily completion `%`, progress bar, Mosque prayer count, task count, and active streak days | Opens **Stats** |

### Reminders & Backup
- **Local Notifications** for upcoming prayers and scheduled tasks with configurable lead times.
- **Backup & Restore**: export and import all tasks, completion records, weekly snapshots, and settings as JSON via Android's Storage Access Framework. Also supports migrating legacy v1–v3 JSON backups.
- **Customization**: Arabic/English/System language, Light/Dark/System theme, selectable accent color palette, 12h/24h time format, and configurable week start day (Saturday, Sunday, or Monday).

---

## Tech Stack

- **Language:** Kotlin (`2.4.21`)
- **UI:** Jetpack Compose + Material Design 3 (`Compose BOM 2024.09.00`)
- **Architecture:** MVVM with `ViewModel`, `StateFlow`, and Kotlin Coroutines
- **Local Database:** Room (`2.7.0`) with KSP (`2.3.5`) — offline-first, schema version 4 with non-destructive migrations (`MIGRATION_3_4`)
- **Cloud AI & Security:** Direct HTTPS Gemini Developer API `v1beta` (`gemini-4-hydrogen` primary, `gemini-3.5-flash-lite` fallback) with per-user API key encrypted via **Android Keystore (`AES-256-GCM`)** and `x-goog-api-key` header (zero keys inside the APK, no App Check token required for sideloaded APKs)
- **Serialization:** Moshi (`1.15.2`)
- **Home Screen Widgets:** Native `AppWidgetProvider` + responsive `RemoteViews` with `Chronometer` live countdown
- **Build System:** Gradle (Kotlin DSL) & AGP (`9.1.1`)
- **SDK Targets:** `minSdk 24` (Android 7.0) · `targetSdk 36` · `compileSdk 36`

---

## Project Structure

```text
app/src/main/java/com/example/
├── MainActivity.kt              # App entry point, navigation, edge-to-edge insets & widget tab routing
├── ai/                          # GeminiKeyStore (AES-GCM Keystore), GeminiRestClient (HTTPS v1beta) & GoalCoachConfig
├── data/                        # Room database (v4), DAOs, entities & repositories (Meeqat + GoalCoach)
├── domain/                      # PrayerCalculator, TaskScheduler, StatisticsCalculator, AchievementEngine, GoalsCalculator, DateUtils
├── i18n/                        # Bilingual Arabic & English string definitions
├── model/                       # Core domain models & Goals/Vision models
├── notifications/               # Prayer & task reminder scheduler and receiver
├── ui/
│   ├── MainViewModel.kt         # Central schedule/stats/settings state & widget sync
│   ├── GoalsViewModel.kt        # Goals & Vision state, AI chat, drafts & execution logging
│   ├── components/              # Reusable UI sheets & controls
│   ├── screens/                 # ScheduleScreen, StatsScreen, SettingsScreen, GeminiApiKeyCard
│   │   └── goals/               # GoalsScreen, GoalsHomeScreen, GoalCoachChatScreen, GoalManualEditorScreen, GoalDetailScreen
│   └── theme/                   # Material 3 colors, typography & shapes
└── widget/                      # 4 AppWidgetProviders, RemoteViews binder, data loader & refresh receiver
```

---

## Building & Testing

### Build Debug APK locally
```bash
chmod +x gradlew
./gradlew assembleDebug
```
The compiled APK is output to:
```text
app/build/outputs/apk/debug/app-debug.apk
```

### Run Unit Tests
```bash
./gradlew :app:testDebugUnitTest --tests com.example.ExampleUnitTest --tests com.example.GoalsVisionUnitTest
```

### GitHub Actions CI
This repository includes `.github/workflows/build.yml`, which automatically builds a debug APK on every push to `main` (or manual `workflow_dispatch`):
1. Sets up JDK 17 and Gradle.
2. Grants execute permissions to `gradlew` and prepares the debug keystore.
3. Runs `./gradlew assembleDebug`.
4. Uploads `app-debug.apk` as the **`app-debug`** downloadable build artifact in the **Actions** tab.

---

## Permissions

| Permission | Purpose |
| --- | --- |
| `INTERNET` | Required for direct HTTPS requests to Google Gemini API (Smart Goal Coach) |
| `ACCESS_NETWORK_STATE` | Checks connectivity before sending AI Coach messages and preserves drafts offline |
| `ACCESS_COARSE_LOCATION` | Optional one-tap location detection for automatic prayer time calculation |
| `POST_NOTIFICATIONS` | Optional prayer and task reminder notifications (Android 13+) |
| `RECEIVE_BOOT_COMPLETED` | Automatically refreshes home screen widgets after device restart |

---

## Release Notes
See [`RELEASE_NOTES.md`](RELEASE_NOTES.md) for the latest GitHub release notes (recommended tag: `v1.1.1`).
