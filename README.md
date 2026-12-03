# Timera

Timera is a native-first Android time management app built with Expo and React Native.

## Product direction

Timera brings daily planning, alarms, tasks, routines and focus into one calm, coherent mobile experience.

## Current foundation

- Today dashboard with daily progress and schedule overview
- Planner timeline
- Tasks with local persistence
- Android local notification alarms
- Focus timer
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

## Alarm reliability

Alarms are scheduled as Android local notifications using Expo Notifications. Android 12+ exact-alarm access, notification permission, battery optimization and vendor-specific background restrictions affect delivery guarantees. Before production release, validate exact-alarm behavior on physical Android devices and consider a native exact-alarm implementation if guaranteed clock-time ringing is a core requirement.

## Design principles

- Clear hierarchy: the current day and next action are always easy to find.
- Progressive disclosure: advanced controls stay out of the way until needed.
- Consistency: shared spacing, type scale, surfaces, iconography and interaction patterns.
- Low cognitive load: short labels, focused screens and meaningful defaults.
- Feedback: task completion, alarm state and focus progress are immediately visible.
- Accessibility: touch targets, readable contrast and clear status indicators.
