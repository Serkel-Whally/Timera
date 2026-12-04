# Timera — Native Android

Timera is a calm, thoughtfully designed time-tracking and productivity app. This repository is a **native Android Studio project**, built with Kotlin and Jetpack Compose. It is not an Expo, React Native, Flutter, or web application.

## Product promise

**See your time. Understand your habits. Take control of your day.**

Timera brings task time tracking, focus sessions, daily planning, habit check-ins, and productivity insights into one simple experience.

## Design direction

- **Personality:** calm, smart, clean, motivating and human.
- **Primary:** Deep Indigo `#4F46E5`
- **Secondary:** Soft Sky Blue `#38BDF8`
- **Success:** Mint Green `#34D399`
- **Background:** Warm White `#F8FAFC`
- **Text:** Dark Slate `#1E293B`
- **Principles:** clear hierarchy, generous spacing, progressive disclosure, consistent components, readable contrast, meaningful feedback, and accessible touch targets.
- **Motion:** short crossfade/slide screen transitions, animated timer digits, a gentle active-tracking pulse, and expanding task/habit feedback. Motion is functional and restrained.
- **Iconography and artwork:** Material Symbols/Compose extended icons chosen by meaning, plus original Timera vector artwork and a custom clock-check launcher mark.

## Current app foundation

- Native Android application using Kotlin and Jetpack Compose.
- Today dashboard with a time tracker, task selection, habit check-ins, and a focus shortcut.
- Start/pause time tracking with task-linked session records, persisted start timestamps, and automatic elapsed-time recovery after backgrounding or process recreation.
- Saved session history with task, category, start time, duration, and a task-level time breakdown in Insights.
- Create tasks, choose categories, and mark tasks complete; task list is stored locally.
- 25-minute focus timer, pause/reset controls, and a 5-minute break.
- Productivity overview with tracked time, focus sessions, task completion, and a weekly visual.
- Four-tab bottom navigation: Today, Planner, Focus, Insights.
- Animated Compose UI feedback and transitions, with original vector illustration and custom launcher icon assets.

## Open in Android Studio

1. Clone this repository.
2. In Android Studio, choose **Open** and select the repository folder.
3. Use JDK 17 when prompted.
4. Allow Gradle sync to complete.
5. Select an Android emulator or connected Android device.
6. Press **Run**.

The project uses Android Gradle Plugin 8.7.3, Kotlin 2.0.21, compile SDK 35, and a minimum Android API level of 26.

## Build from a terminal

With Android SDK and JDK 17 configured:

```bash
gradle :app:assembleDebug
```

The APK is produced at `app/build/outputs/apk/debug/app-debug.apk`.

## Next milestones

1. Add editing/deletion for saved time entries and daily/weekly date-aware totals.
2. Add a proper daily/weekly planner with time blocks and calendar navigation.
3. Add habit creation, schedules, streaks, and historical completion records.
4. Add a foreground tracking notification/service for visible ongoing tracking, plus configurable focus/break durations.
5. Add reminders and notification channels with Android 13+ permission handling.
6. Add richer reports, data export/backup, onboarding, and accessibility settings.
7. Add automated unit/UI tests and validate on real Android devices.

## Privacy

The current foundation stores task data and lightweight counters locally on the device. It does not require an account or send productivity data to a server.
