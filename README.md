# Nudge

![Nudge Feature Banner](nudge_features_banner.png)

**Nudge** is a calm, offline-first Android productivity app combining smart tasks, exact full-screen alarms, bilingual voice capture (**English & தமிழ்**), Pomodoro focus sessions, an Eisenhower 2×2 Matrix, daily reviews, home screen widgets, and zero-lock-in JSON/CSV backup.

## Features

- **Smart Tasks & NLP Quick Add** — Type natural phrases like `Pay bill tomorrow at 9am !high !alarm` with live parsed chips, plus custom **Date & Time pickers**, subtasks, notes, and flexible recurring rules (daily, weekdays, weekly, monthly, month-end, days-after-completion).
- **Voice Commands (English & தமிழ்)** — Speak new tasks or mark existing tasks done (`"Mark electricity bill as done"` / `"மின் கட்டணம் முடிந்தது"`) with Unicode-aware fuzzy matching. Runtime microphone permission is requested cleanly before voice capture.
- **Exact Alarms & Notifications** — Full-screen lock-screen alarms, snooze, pre-reminders, and optional escalation for ignored notifications. Onboarding guides required permissions with inline warnings when missing.
- **Pomodoro Focus Timer** — Drift-free countdown ring, Focus / Short Break / Long Break modes, customizable durations, minimized in-app banner, ongoing silent foreground notification (`Pause` / `Stop`), and session logging.
- **Eisenhower 2×2 Matrix** — Long-press and drag tasks across *Do First*, *Schedule*, *Delegate*, and *Eliminate*.
- **Daily Review & Evening Rollover** — WorkManager-scheduled morning briefings & evening reviews with one-tap overdue rollover and deep-link opening.
- **Glance Home Screen Widgets** — Interactive **Today's Tasks** (`4×3`) checklist widget and **Quick Add & Voice** (`4×1`) bar with mic icon and rich launcher previews.
- **Full Tamil & English UI** — Switch app language (`System` / `English` / `தமிழ்`) and voice recognition language independently.
- **Offline Backup & Export** — Full-fidelity JSON and RFC-4180 CSV export/import via Android's Storage Access Framework (zero cloud lock-in, zero ads, zero tracking).
- **Adaptive & Themed Icons** — Rounded adaptive launcher icons with Android 13+ monochrome themed icon support.

## Tech Stack

- **UI:** Kotlin, Jetpack Compose, Material 3 (Light & Dark themes)
- **Architecture:** MVVM + Repository/UseCase layers, Hilt DI, Navigation Compose
- **Persistence & Background:** Room, DataStore Preferences, WorkManager (`HiltWorker`), AlarmManager
- **Widgets & CI:** Jetpack Glance, GitHub Actions (`.github/workflows/release.yml`)

## Build & Test

Requires JDK 17+ and Android SDK 35 (`local.properties` pointing to your SDK).

```bash
# Run unit tests
./gradlew testDebugUnitTest

# Build debug APK
./gradlew assembleDebug

# Build signed release APK (optional env vars)
KEYSTORE_PATH=... KEYSTORE_PASSWORD=... KEY_ALIAS=... KEY_PASSWORD=... ./gradlew assembleRelease
```

## Release Workflow

Push a `v*` tag (e.g., `v1.0.0`) to trigger `.github/workflows/release.yml`, which runs unit tests, builds debug & release APKs, and creates a GitHub Release automatically. To publish signed APKs from CI, configure these repository secrets:

- `KEYSTORE_BASE64`
- `KEYSTORE_PASSWORD`
- `KEY_ALIAS`
- `KEY_PASSWORD`
