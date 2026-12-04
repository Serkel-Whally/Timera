# Timera

Timera is a native-first Android time management app built with Expo and React Native.

## Product direction

Timera brings daily planning, alarms, tasks, routines and focus into one calm, coherent mobile experience.

## Current foundation

- Today dashboard with daily progress and schedule overview
- Editable planner events with date, start/end time and category, including create, edit and delete
- Today dashboard schedule populated from events saved for the current local date
- Daily habit tracker with one-tap completion, per-day completion history and local persistence
- Weekly routines with time, selected weekdays, enable/disable controls and local persistence
- Seven-day habit consistency chart with current streak calculations and best active streak summary
- Tasks with local persistence, including safe startup hydration before writes
- Android local notification alarms with one-time and weekly repeat-day scheduling
- Focus timer with locally persisted completed-session history and daily/weekly focus-minute summaries
- Weekly routine reminders scheduled as Android local notifications, with enable/disable and cancellation controls
- Settings sheet with persisted Sunday/Monday week-start preference, Android notification-permission check, and confirmed local-data clearing
- Bottom navigation and reusable visual components

## Run locally

```bash
npm install
npx expo start
```

To run on an Android device or emulator:

```bash
npx expo start --android
```

## Android build

Install EAS CLI, configure an Expo project, then run:

```bash
eas build:configure
eas build --platform android --profile preview
```

## Known limitations and next milestones

This is an early app foundation, not a production alarm-clock release. The planner includes week and month views, day-by-day navigation, locally saved event management, one-time event reminders and overlap detection. Event recurrence and conflict resolution suggestions are not implemented. Alarms support one-time scheduling and weekly repeats on selected weekdays using Android local notifications. Snooze, alarm dismissal/full-screen ringing, custom alarm tones, boot-time rescheduling and custom alarm tones, boot-time rescheduling and a dedicated full settings experience are not implemented yet. The current settings sheet supports week-start preference, notification permission access and clearing local app data.

Before release, the next engineering milestones are:

1. Add recurring events, event templates and conflict-resolution suggestions.
2. Add deeper focus analytics, session reliability when the app is backgrounded, and richer habit reports.
3. Implement snooze, alarm dismissal and reliable rescheduling, then validate weekly schedules across device reboot and Android versions.
4. Expand settings with light/dark/system themes, accessibility preferences and data export/backup.
5. Validate the app on physical Android devices and generate signed preview/release builds.

## Alarm reliability

Alarms are scheduled as Android local notifications using Expo Notifications. Android 12+ exact-alarm access, notification permission, battery optimization and vendor-specific background restrictions affect delivery guarantees. Before production release, validate exact-alarm behavior on physical Android devices and consider a native exact-alarm implementation if guaranteed clock-time ringing is a core requirement.

## Design principles

- Clear hierarchy: the current day and next action are always easy to find.
- Progressive disclosure: advanced controls stay out of the way until needed.
- Consistency: shared spacing, type scale, surfaces, iconography and interaction patterns.
- Low cognitive load: short labels, focused screens and meaningful defaults.
- Feedback: task completion, alarm state and focus progress are immediately visible.
- Accessibility: touch targets, readable contrast and clear status indicators.
