# Meeqat (ميقات)

A bilingual **Arabic (RTL) & English (LTR)** Android app for daily prayer times, task scheduling, and goal planning — **100% offline-first** with zero API keys, zero accounts, and zero internet permissions required. Features a live prayer countdown, prayer-linked routines, flexible recurring & one-time tasks, Mosque prayer tracking, statistics, **Goals & Vision** (Goal Prompt Builder, Planning Guide & Paste-to-Auto-Fill Plan Importer), reminders, four resizable home screen widgets, and JSON backup/restore.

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

### Daily Tracking & Dual-Track Timeline (v2.0.0)
- **Dual-Track Timeline on One Shared Time Axis**:
  - **Track 1 — Prayer-linked Tasks (`PRAYER_LINKED`)** and **Track 2 — Fixed-time Tasks (`FIXED`)**, aligned identically to a single geometric time axis.
  - **Untimed Tasks (`UNTIMED`)** stay in their own separate checklist section below the timeline and are never placed inside either track.
- **Horizontal & Vertical Views** (persisted across restarts) alongside the classic **Vertical List** view mode.
- **Independent Prayer Markers Layer**: spans across both tracks with **48.dp pin-head completion checkboxes** for obligatory prayers, non-obligatory Sunrise reference line, and separate tap zones for prayer details without accidental toggling.
- **Smart Visual Conflict Resolution**: full containment visually splits outer tasks around nested tasks (keeping a single `taskId` and completion state), while partial overlaps and 3+ clusters distribute sub-lanes inside the same track.
- **Fit Timeline & Responsive Manual Zoom**: fits the visible hour range into the viewport or scales boxes, typography, padding, icons, and detail density together.
- **Drag, Resize, Undo & Recurring Edit Scope**: hold to move, drag edges to resize (`5m` or `1m` snap) while keeping prayer-linked tasks prayer-linked, live preview tooltip, instant Undo (`Snackbar` + toolbar button), and scope chooser (*This instance only*, *This and future*, or *All instances*).
- **Week Navigation & Snapshots**: quick jump to today, **Mosque Prayer Tracking** (*X/5* obligatory prayers), and weekly snapshots preserving past schedules, prayer times, and completion records.

### Statistics, Goals & Achievements
- **Multi-Timeframe Analytics**: Week, Month, Year (with heatmap), and All-Time summaries.
- **Completion Rates & Streaks**: unified daily score combining tasks and obligatory prayers, active streak counter, best streak, perfect days, and task consistency rankings.
- **Custom Goals & Milestones** with unlock notifications and starter goal templates.

### Goals & Vision (الأهداف والرؤية)
- **Dedicated «أهدافي» (My Goals) Dashboard**: highlights a single **Primary Goal** (enforced via Room `@Transaction`) alongside drafts, secondary active goals, postponed/paused goals, and completed goals.
- **Goal Prompt Builder («منشئ برومبت الأهداف»)**:
  - Write your own dynamic list of candidate goals, adjust your target year, realistic daily minutes, and optional current commitments/constraints.
  - Generates a strict coaching prompt (Arabic or English) enforcing single-question turns, honest pushback on vague/unrealistic goals, and a standardized final output block (`=== خطة ميقات النهائية ===` / `=== MEEQAT FINAL PLAN ===`).
  - One-tap **Copy Prompt** or **Share** to any external AI app you prefer (ChatGPT, Gemini, Claude, etc.) — zero API keys or Firebase tokens inside the APK.
- **Planning Guide («دليل التخطيط والتعليمات»)**: calm 4-step guide covering vague vs. clear goal phrasing, how to discuss realistically with an external AI, and a copyable blank output template.
- **Paste-to-Auto-Fill Plan Importer («استيراد الخطة النهائية»)**: paste your external AI's final reply and Meeqat parses the sections locally (stripping Markdown noise, supporting Arabic & English labels and `إذا… فإن` / `If… then` rules) to auto-fill the Goal Editor while preserving the full raw text as reference.
- **Manual Ready Plan Editor**: create or edit plans offline using structured fields, dynamic If-Then rules, and/or full raw plan text.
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
- **Local Database:** Room (`2.7.0`) with KSP (`2.3.5`) — offline-first, schema version 5 with non-destructive migrations (`MIGRATION_1_2` → `MIGRATION_4_5`)
- **Offline Privacy:** 100% local Room database & Data/SAF backup — no `INTERNET` permission, no embedded keys, no cloud SDKs required at runtime
- **Serialization:** Moshi (`1.15.2`)
- **Home Screen Widgets:** Native `AppWidgetProvider` + responsive `RemoteViews` with `Chronometer` live countdown
- **Build System:** Gradle (Kotlin DSL) & AGP (`9.1.1`)
- **SDK Targets:** `minSdk 24` (Android 7.0) · `targetSdk 36` · `compileSdk 36`

---

## Project Structure

```text
app/src/main/java/com/example/
├── MainActivity.kt              # App entry point, navigation, edge-to-edge insets, undo snackbar & widget tab routing
├── data/                        # Room database (v5), DAOs, entities & offline repositories
├── domain/                      # PrayerCalculator, TaskScheduler, TimelineEngine, StatisticsCalculator, AchievementEngine, GoalsCalculator, GoalPromptBuilder, GoalPlanParser, DateUtils
├── i18n/                        # Bilingual Arabic & English string definitions
├── model/                       # Core domain models, Timeline preferences & Goals/Vision models
├── notifications/               # Prayer & task reminder scheduler and receiver
├── ui/
│   ├── MainViewModel.kt         # Central schedule/timeline/stats/settings state, Undo stack, recurring scopes & widget sync
│   ├── GoalsViewModel.kt        # Goals & Vision offline state, prompt builder, import & execution logging
│   ├── components/              # Reusable UI sheets & controls
│   │   └── timeline/            # DualTrackTimelineView, TimelineToolbar, TimelineTaskBox, PrayerMarkerLayer
│   ├── screens/                 # ScheduleScreen, StatsScreen, SettingsScreen
│   │   └── goals/               # GoalsScreen, GoalsHomeScreen, GoalPromptBuilderScreen, GoalPlanningGuideScreen, GoalImportPlanScreen, GoalManualEditorScreen, GoalDetailScreen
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
./gradlew :app:testDebugUnitTest --tests com.example.ExampleUnitTest --tests com.example.GoalsVisionUnitTest --tests com.example.TimelineEngineUnitTest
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
| `ACCESS_COARSE_LOCATION` | Optional one-tap location detection for automatic prayer time calculation |
| `POST_NOTIFICATIONS` | Optional prayer and task reminder notifications (Android 13+) |
| `RECEIVE_BOOT_COMPLETED` | Automatically refreshes home screen widgets after device restart |

---

## Release Notes
See [`RELEASE_NOTES.md`](RELEASE_NOTES.md) for the latest GitHub release notes (recommended tag: `v2.0.0`).
