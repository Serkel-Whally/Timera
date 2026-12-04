import { useCallback, useEffect, useMemo, useState } from "react";
import {
  Alert, Modal, Platform, Pressable, ScrollView, StyleSheet, Text,
  TextInput, View, StatusBar, KeyboardAvoidingView,
} from "react-native";
import AsyncStorage from "@react-native-async-storage/async-storage";
import * as Notifications from "expo-notifications";
import {
  AlarmClock, CalendarDays, Check, CheckCircle2, ChevronRight, Circle,
  Clock3, Flame, Focus, Home, Plus, Repeat2, Settings2, Sparkles,
  Sunrise, Target, TimerReset, X, ListTodo, Moon, Bell, Zap,
} from "lucide-react-native";
import { SafeAreaView } from "react-native-safe-area-context";

type Tab = "Today" | "Planner" | "Tasks" | "Alarms" | "Focus";
type Task = { id: string; title: string; done: boolean; time?: string };
type Alarm = { id: string; label: string; time: string; days: string; enabled: boolean; notificationId?: string; notificationIds?: string[] };
type PlannerEvent = { id: string; title: string; date: string; start: string; end: string; category: string; reminderMinutes?: number; notificationId?: string };
type Habit = { id: string; name: string; completedDates: string[] };
type Routine = { id: string; title: string; time: string; days: number[]; enabled: boolean; notificationIds?: string[] };
type FocusSession = { id: string; date: string; minutes: number; completedAt: string };
const EVENT_CATEGORIES = ["Personal", "Work", "Focus", "Health", "Break"];
const WEEKDAYS = [{ label: "S", name: "Sun", value: 0 }, { label: "M", name: "Mon", value: 1 }, { label: "T", name: "Tue", value: 2 }, { label: "W", name: "Wed", value: 3 }, { label: "T", name: "Thu", value: 4 }, { label: "F", name: "Fri", value: 5 }, { label: "S", name: "Sat", value: 6 }];

const C = {
  bg: "#F6F7F4", surface: "#FFFFFF", ink: "#17211D", muted: "#7C8780",
  line: "#E8ECE7", green: "#B9F36A", greenDark: "#243B2A",
  purple: "#7566E8", lavender: "#F0EEFF", peach: "#FFF0E6",
  yellow: "#FFF5D8", softGreen: "#EDF6E7", dark: "#17231D",
};

const initialTasks: Task[] = [
  { id: "1", title: "Review today's priorities", done: true, time: "08:30" },
  { id: "2", title: "Deep work session", done: false, time: "10:00" },
  { id: "3", title: "Read for 30 minutes", done: false, time: "18:00" },
];

const initialAlarms: Alarm[] = [];

const pad = (n: number) => String(n).padStart(2, "0");
const localDateISO = (date = new Date()) => `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())}`;
const todayLabel = new Intl.DateTimeFormat("en", { weekday: "long", month: "long", day: "numeric" }).format(new Date());
const greeting = () => {
  const h = new Date().getHours();
  return h < 12 ? "Good morning" : h < 17 ? "Good afternoon" : "Good evening";
};

function Pill({ children, active = false }: { children: React.ReactNode; active?: boolean }) {
  return <View style={[styles.pill, active && styles.pillActive]}>{children}</View>;
}

function SectionTitle({ title, action, onPress }: { title: string; action?: string; onPress?: () => void }) {
  return <View style={styles.sectionTitle}><Text style={styles.sectionHeading}>{title}</Text>{action ? <Pressable onPress={onPress}><Text style={styles.actionText}>{action}</Text></Pressable> : null}</View>;
}

export default function HomeScreen() {
  const [tab, setTab] = useState<Tab>("Today");
  const [tasks, setTasks] = useState<Task[]>(initialTasks);
  const [alarms, setAlarms] = useState<Alarm[]>(initialAlarms);
  const [events, setEvents] = useState<PlannerEvent[]>([]);
  const [habits, setHabits] = useState<Habit[]>([]);
  const [routines, setRoutines] = useState<Routine[]>([]);
  const [focusSessions, setFocusSessions] = useState<FocusSession[]>([]);
  const [habitModal, setHabitModal] = useState(false);
  const [routineModal, setRoutineModal] = useState(false);
  const [habitName, setHabitName] = useState("");
  const [routineTitle, setRoutineTitle] = useState("");
  const [routineTime, setRoutineTime] = useState("08:00");
  const [routineDays, setRoutineDays] = useState<number[]>([1,2,3,4,5]);
  const [eventModal, setEventModal] = useState(false);
  const [editingEventId, setEditingEventId] = useState<string | null>(null);
  const [eventTitle, setEventTitle] = useState("");
  const [eventDate, setEventDate] = useState(localDateISO());
  const [eventStart, setEventStart] = useState("09:00");
  const [eventEnd, setEventEnd] = useState("10:00");
  const [eventCategory, setEventCategory] = useState("Personal");
  const [plannerDate, setPlannerDate] = useState(localDateISO());
  const [calendarMode, setCalendarMode] = useState<"Week" | "Month">("Week");
  const [eventReminder, setEventReminder] = useState(0);
  const [taskModal, setTaskModal] = useState(false);
  const [alarmModal, setAlarmModal] = useState(false);
  const [taskTitle, setTaskTitle] = useState("");
  const [alarmLabel, setAlarmLabel] = useState("");
  const [alarmTime, setAlarmTime] = useState("07:00");
  const [selectedDays, setSelectedDays] = useState<number[]>([]);
  const [focusMinutes, setFocusMinutes] = useState(25);
  const [secondsLeft, setSecondsLeft] = useState(25 * 60);
  const [focusRunning, setFocusRunning] = useState(false);
  const [storageReady, setStorageReady] = useState(false);
  const [settingsOpen, setSettingsOpen] = useState(false);
  const [weekStartsOn, setWeekStartsOn] = useState<"Sunday" | "Monday">("Sunday");

  useEffect(() => {
    let mounted = true;
    const hydrate = async () => {
      try {
        const values = await AsyncStorage.multiGet(["@timera/tasks", "@timera/alarms", "@timera/events", "@timera/habits", "@timera/routines", "@timera/focusSessions", "@timera/settings"]);
        if (!mounted) return;
        const savedTasks = values[0][1];
        const savedAlarms = values[1][1];
        const savedEvents = values[2][1];
        const savedHabits = values[3][1];
        const savedRoutines = values[4][1];
        const savedFocusSessions = values[5][1];
        const savedSettings = values[6][1];
        if (savedSettings) { try { const parsed = JSON.parse(savedSettings); if (parsed.weekStartsOn === "Monday" || parsed.weekStartsOn === "Sunday") setWeekStartsOn(parsed.weekStartsOn); } catch { /* Use default preferences. */ } }
        if (savedTasks) {
          try { setTasks(JSON.parse(savedTasks)); } catch { /* Keep safe defaults if stored data is invalid. */ }
        }
        if (savedAlarms) {
          try { setAlarms(JSON.parse(savedAlarms)); } catch { /* Keep safe defaults if stored data is invalid. */ }
        }
        if (savedEvents) {
          try { setEvents(JSON.parse(savedEvents)); } catch { /* Keep safe defaults if stored data is invalid. */ }
        }
        if (savedHabits) {
          try { setHabits(JSON.parse(savedHabits)); } catch { /* Keep safe defaults if stored data is invalid. */ }
        }
        if (savedRoutines) {
          try { setRoutines(JSON.parse(savedRoutines)); } catch { /* Keep safe defaults if stored data is invalid. */ }
        }
        if (savedFocusSessions) {
          try { setFocusSessions(JSON.parse(savedFocusSessions)); } catch { /* Keep safe defaults if stored data is invalid. */ }
        }
      } catch {
        // Continue with safe defaults when local storage is unavailable.
      } finally {
        if (mounted) setStorageReady(true);
      }
    };
    hydrate();
    return () => { mounted = false; };
  }, []);

  useEffect(() => { if (storageReady) AsyncStorage.setItem("@timera/settings", JSON.stringify({ weekStartsOn })).catch(() => undefined); }, [weekStartsOn, storageReady]);

  // Never persist initial defaults before the saved state has finished loading.
  useEffect(() => {
    if (storageReady) AsyncStorage.setItem("@timera/tasks", JSON.stringify(tasks)).catch(() => undefined);
  }, [tasks, storageReady]);
  useEffect(() => {
    if (storageReady) AsyncStorage.setItem("@timera/alarms", JSON.stringify(alarms)).catch(() => undefined);
  }, [alarms, storageReady]);
  useEffect(() => {
    if (storageReady) AsyncStorage.setItem("@timera/events", JSON.stringify(events)).catch(() => undefined);
  }, [events, storageReady]);
  useEffect(() => {
    if (storageReady) AsyncStorage.setItem("@timera/habits", JSON.stringify(habits)).catch(() => undefined);
  }, [habits, storageReady]);
  useEffect(() => {
    if (storageReady) AsyncStorage.setItem("@timera/routines", JSON.stringify(routines)).catch(() => undefined);
  }, [routines, storageReady]);

  useEffect(() => {
    if (!focusRunning) return;
    const timer = setInterval(() => setSecondsLeft((s) => {
      if (s <= 1) { clearInterval(timer); setFocusRunning(false); setFocusSessions((old) => [...old, { id: Date.now().toString(), date: localDateISO(), minutes: focusMinutes, completedAt: new Date().toISOString() }]); Alert.alert("Focus session complete", "Nice work. Your session has been added to your focus history."); return 0; }
      return s - 1;
    }), 1000);
    return () => clearInterval(timer);
  }, [focusRunning, focusMinutes]);

  const completed = tasks.filter((t) => t.done).length;
  const progress = tasks.length ? completed / tasks.length : 0;
  const nextAlarm = useMemo(() => alarms.filter((a) => a.enabled).sort((a,b) => a.time.localeCompare(b.time))[0], [alarms]);

  const todayISO = localDateISO();
  const completedHabits = habits.filter((habit) => habit.completedDates.includes(todayISO)).length;
  const insightDays = Array.from({ length: 7 }, (_, index) => {
    const date = new Date();
    date.setDate(date.getDate() - (6 - index));
    return localDateISO(date);
  });
  const weeklyHabitCounts = insightDays.map((date) => habits.filter((habit) => habit.completedDates.includes(date)).length);
  const weeklyHabitTotal = weeklyHabitCounts.reduce((sum, count) => sum + count, 0);
  const todayFocusMinutes = focusSessions.filter((session) => session.date === todayISO).reduce((sum, session) => sum + session.minutes, 0);
  const weeklyFocusMinutes = insightDays.reduce((sum, date) => sum + focusSessions.filter((session) => session.date === date).reduce((minutes, session) => minutes + session.minutes, 0), 0);
  const weeklyFocusCounts = insightDays.map((date) => focusSessions.filter((session) => session.date === date).reduce((minutes, session) => minutes + session.minutes, 0));
  const habitStreak = (habit: Habit) => {
    const completed = new Set(habit.completedDates);
    const cursor = new Date();
    if (!completed.has(todayISO)) cursor.setDate(cursor.getDate() - 1);
    let streak = 0;
    while (completed.has(localDateISO(cursor))) { streak += 1; cursor.setDate(cursor.getDate() - 1); }
    return streak;
  };
  const bestHabitStreak = habits.reduce((best, habit) => Math.max(best, habitStreak(habit)), 0);
  const habitProgress = habits.length ? completedHabits / habits.length : 0;
  const todayWeekday = new Date().getDay();
  const todaysRoutines = routines.filter((routine) => routine.days.includes(todayWeekday)).sort((a,b) => a.time.localeCompare(b.time));
  const todaysEvents = useMemo(() => events.filter((event) => event.date === todayISO).sort((a,b) => a.start.localeCompare(b.start)), [events, todayISO]);
  const plannerEvents = useMemo(() => events.filter((event) => event.date === plannerDate).sort((a,b) => a.start.localeCompare(b.start)), [events, plannerDate]);
  const shiftDate = (date: string, amount: number) => { const d = new Date(date + "T12:00:00"); d.setDate(d.getDate() + amount); return localDateISO(d); };
  const shiftMonth = (date: string, amount: number) => { const d = new Date(date + "T12:00:00"); const day = d.getDate(); d.setDate(1); d.setMonth(d.getMonth() + amount); const lastDay = new Date(d.getFullYear(), d.getMonth() + 1, 0).getDate(); d.setDate(Math.min(day, lastDay)); return localDateISO(d); };
  const monthStart = new Date(new Date(plannerDate + "T12:00:00").getFullYear(), new Date(plannerDate + "T12:00:00").getMonth(), 1);
  const monthDays = new Date(monthStart.getFullYear(), monthStart.getMonth() + 1, 0).getDate();
  const weekOffset = weekStartsOn === "Monday" ? 1 : 0;
  const monthOffset = (monthStart.getDay() - weekOffset + 7) % 7;
  const monthCells = Array.from({ length: Math.ceil((monthOffset + monthDays) / 7) * 7 }, (_, index) => {
    const day = index - monthOffset + 1;
    return day > 0 && day <= monthDays ? localDateISO(new Date(monthStart.getFullYear(), monthStart.getMonth(), day, 12)) : "";
  });
  const weekStart = shiftDate(plannerDate, -((new Date(plannerDate + "T12:00:00").getDay() - weekOffset + 7) % 7));
  const weekDates = Array.from({ length: 7 }, (_, index) => shiftDate(weekStart, index));
  const dayCount = (date: string) => events.filter((event) => event.date === date).length;


  const openNewEvent = () => {
    setEditingEventId(null);
    setEventTitle("");
    setEventDate(plannerDate);
    setEventStart("09:00");
    setEventEnd("10:00");
    setEventCategory("Personal");
    setEventModal(true);
  };

  const openEditEvent = (event: PlannerEvent) => {
    setEditingEventId(event.id);
    setEventTitle(event.title);
    setEventDate(event.date);
    setEventStart(event.start);
    setEventEnd(event.end);
    setEventCategory(event.category);
    setEventModal(true);
  };

  const saveEvent = async () => {
    const title = eventTitle.trim();
    if (!title) { Alert.alert("Add an event name", "Give this event a short, clear title."); return; }
    const parsedDate = new Date(eventDate + "T12:00:00");
    if (!/^\d{4}-\d{2}-\d{2}$/.test(eventDate) || Number.isNaN(parsedDate.getTime()) || localDateISO(parsedDate) !== eventDate) {
      Alert.alert("Check the date", "Use YYYY-MM-DD, for example 2026-12-03."); return;
    }
    const validTime = (value: string) => /^(?:[01]\d|2[0-3]):[0-5]\d$/.test(value);
    if (!validTime(eventStart) || !validTime(eventEnd) || eventEnd <= eventStart) {
      Alert.alert("Check the time", "Enter valid 24-hour times, and make sure the end is after the start."); return;
    }
    const collision = events.find((event) => event.date === eventDate && event.id !== editingEventId && eventStart < event.end && eventEnd > event.start);
    if (collision) {
      Alert.alert("Time conflict", `This overlaps with "${collision.title}" (${collision.start}–${collision.end}). Choose another time.`);
      return;
    }
    const previous = events.find((event) => event.id === editingEventId);
    let notificationId: string | undefined;
    try {
    if (eventReminder > 0) {
      const permission = await Notifications.requestPermissionsAsync();
      if (!permission.granted) {
        Alert.alert("Reminders are off", "Allow notifications to schedule this event reminder, or choose No reminder.");
        return;
      }
      const [hour, minute] = eventStart.split(":").map(Number);
      const reminderAt = new Date(eventDate + "T12:00:00");
      reminderAt.setHours(hour, minute, 0, 0);
      reminderAt.setMinutes(reminderAt.getMinutes() - eventReminder);
      if (reminderAt <= new Date()) {
        Alert.alert("Reminder time has passed", "Choose a later event time or select No reminder.");
        return;
      }
      notificationId = await Notifications.scheduleNotificationAsync({
        content: { title: title, body: `Starting in ${eventReminder} minutes.`, sound: "default", data: { type: "event", eventId: editingEventId || "new" } },
        trigger: { type: Notifications.SchedulableTriggerInputTypes.DATE, date: reminderAt, channelId: "timera-alarms" },
      });
    }
    } catch {
      Alert.alert("Reminder could not be scheduled", "Check notification permissions and try again.");
      return;
    }
    if (previous?.notificationId) await Notifications.cancelScheduledNotificationAsync(previous.notificationId).catch(() => undefined);
    const nextEvent: PlannerEvent = { id: editingEventId || Date.now().toString(), title, date: eventDate, start: eventStart, end: eventEnd, category: eventCategory, reminderMinutes: eventReminder, notificationId };
    setEvents((old) => editingEventId ? old.map((event) => event.id === editingEventId ? nextEvent : event) : [...old, nextEvent]);
    setPlannerDate(eventDate);
    setEventModal(false);
  };

  const deleteEvent = () => {
    if (!editingEventId) return;
    Alert.alert("Delete this event?", "This will remove it from your planner.", [
      { text: "Keep event", style: "cancel" },
      { text: "Delete", style: "destructive", onPress: () => { const event = events.find((item) => item.id === editingEventId); if (event?.notificationId) Notifications.cancelScheduledNotificationAsync(event.notificationId).catch(() => undefined); setEvents((old) => old.filter((item) => item.id !== editingEventId)); setEventModal(false); } },
    ]);
  };

  const eventColor = (category: string) => category === "Work" ? C.lavender : category === "Focus" ? C.softGreen : category === "Break" ? C.peach : category === "Health" ? C.yellow : "#EEF1ED";

  const addTask = () => {
    const title = taskTitle.trim();
    if (!title) return;
    setTasks((old) => [{ id: Date.now().toString(), title, done: false }, ...old]);
    setTaskTitle(""); setTaskModal(false);
  };

  const scheduleAlarm = async (label: string, time: string, dayValues: number[]) => {
    const [hour, minute] = time.split(":").map(Number);
    const content = { title: label, body: "It's time for what you planned.", sound: "default" as const, data: { type: "alarm" } };
    if (dayValues.length) {
      return Promise.all(dayValues.map((day) => Notifications.scheduleNotificationAsync({
        content,
        trigger: { type: Notifications.SchedulableTriggerInputTypes.WEEKLY, weekday: day + 1, hour, minute, channelId: "timera-alarms" },
      })));
    }
    const fireAt = new Date();
    fireAt.setHours(hour, minute, 0, 0);
    if (fireAt <= new Date()) fireAt.setDate(fireAt.getDate() + 1);
    const id = await Notifications.scheduleNotificationAsync({
      content,
      trigger: { type: Notifications.SchedulableTriggerInputTypes.DATE, date: fireAt, channelId: "timera-alarms" },
    });
    return [id];
  };

  const addAlarm = async () => {
    if (!/^(?:[01]\d|2[0-3]):[0-5]\d$/.test(alarmTime)) {
      Alert.alert("Check the time", "Enter a time in 24-hour format, like 06:30.");
      return;
    }
    try {
      const permission = await Notifications.requestPermissionsAsync();
      if (!permission.granted) {
        Alert.alert("Notifications are off", "Allow notifications in Android settings so Timera can alert you.");
        return;
      }
      const label = alarmLabel.trim() || "My alarm";
      const notificationIds = await scheduleAlarm(label, alarmTime, selectedDays);
      const dayNames = WEEKDAYS.filter((d) => selectedDays.includes(d.value)).map((d) => d.name);
      const days = dayNames.length ? dayNames.join(", ") : "Once";
      setAlarms((old) => [...old, { id: Date.now().toString(), label, time: alarmTime, days, enabled: true, notificationIds }].sort((a,b) => a.time.localeCompare(b.time)));
      setAlarmLabel(""); setSelectedDays([]); setAlarmModal(false);
      Alert.alert("Alarm scheduled", dayNames.length ? `Repeats every ${days} at ${alarmTime}.` : `Timera will notify you at ${alarmTime}.`);
    } catch {
      Alert.alert("Couldn't schedule alarm", "Please check notification permissions and try again.");
    }
  };

  const toggleAlarm = async (alarm: Alarm) => {
    const ids = alarm.notificationIds || (alarm.notificationId ? [alarm.notificationId] : []);
    try {
      if (alarm.enabled) {
        await Promise.all(ids.map((id) => Notifications.cancelScheduledNotificationAsync(id).catch(() => undefined)));
        setAlarms((old) => old.map((a) => a.id === alarm.id ? { ...a, enabled: false, notificationIds: undefined, notificationId: undefined } : a));
        return;
      }
      const permission = await Notifications.requestPermissionsAsync();
      if (!permission.granted) {
        Alert.alert("Notifications are off", "Enable notifications to turn alarms on.");
        return;
      }
      const days = alarm.days === "Once" ? [] : WEEKDAYS.filter((d) => alarm.days.split(", ").includes(d.name)).map((d) => d.value);
      const notificationIds = await scheduleAlarm(alarm.label, alarm.time, days);
      setAlarms((old) => old.map((a) => a.id === alarm.id ? { ...a, enabled: true, notificationIds, notificationId: undefined } : a));
    } catch {
      Alert.alert("Couldn't update alarm", "Please check notification permissions and try again.");
    }
  };

  const toggleTask = (id: string) => setTasks((old) => old.map((t) => t.id === id ? { ...t, done: !t.done } : t));
  const addHabit = () => {
    const name = habitName.trim();
    if (!name) { Alert.alert("Name your habit", "Add a short name such as Read for 15 minutes."); return; }
    if (habits.some((habit) => habit.name.toLowerCase() === name.toLowerCase())) { Alert.alert("Habit already exists", "Choose a different name or keep tracking the existing habit."); return; }
    setHabits((old) => [...old, { id: Date.now().toString(), name, completedDates: [] }]);
    setHabitName(""); setHabitModal(false);
  };
  const toggleHabit = (habit: Habit) => setHabits((old) => old.map((item) => item.id === habit.id ? { ...item, completedDates: item.completedDates.includes(todayISO) ? item.completedDates.filter((date) => date !== todayISO) : [...item.completedDates, todayISO] } : item));
  const scheduleRoutine = async (routine: Pick<Routine, "title" | "time" | "days">) => {
    const [hour, minute] = routine.time.split(":").map(Number);
    return Promise.all(routine.days.map((day) => Notifications.scheduleNotificationAsync({
      content: { title: routine.title, body: "Your scheduled routine is ready.", sound: "default", data: { type: "routine" } },
      trigger: { type: Notifications.SchedulableTriggerInputTypes.WEEKLY, weekday: day + 1, hour, minute, channelId: "timera-alarms" },
    })));
  };

  const addRoutine = async () => {
    const title = routineTitle.trim();
    if (!title) { Alert.alert("Name your routine", "Add a clear name for this routine."); return; }
    if (!/^(?:[01]\d|2[0-3]):[0-5]\d$/.test(routineTime)) { Alert.alert("Check the time", "Use 24-hour time, such as 08:00."); return; }
    if (!routineDays.length) { Alert.alert("Choose repeat days", "Select at least one day for this routine."); return; }
    try {
      const permission = await Notifications.requestPermissionsAsync();
      if (!permission.granted) { Alert.alert("Notifications are off", "Allow notifications to enable routine reminders. Your routine has not been saved."); return; }
      const routine = { id: Date.now().toString(), title, time: routineTime, days: routineDays, enabled: true };
      const notificationIds = await scheduleRoutine(routine);
      setRoutines((old) => [...old, { ...routine, notificationIds }].sort((a,b) => a.time.localeCompare(b.time)));
    setRoutineTitle(""); setRoutineTime("08:00"); setRoutineDays([1,2,3,4,5]); setRoutineModal(false);
    } catch { Alert.alert("Could not schedule routine", "Check notification permissions and try again."); }
  };
  const toggleRoutine = async (routine: Routine) => {
    try {
      if (routine.enabled) {
        await Promise.all((routine.notificationIds || []).map((id) => Notifications.cancelScheduledNotificationAsync(id).catch(() => undefined)));
        setRoutines((old) => old.map((item) => item.id === routine.id ? { ...item, enabled: false, notificationIds: [] } : item));
      } else {
        const permission = await Notifications.requestPermissionsAsync();
        if (!permission.granted) { Alert.alert("Notifications are off", "Enable notifications to turn this routine on."); return; }
        const notificationIds = await scheduleRoutine(routine);
        setRoutines((old) => old.map((item) => item.id === routine.id ? { ...item, enabled: true, notificationIds } : item));
      }
    } catch { Alert.alert("Could not update routine", "Please check notification permissions and try again."); }
  };
  const deleteHabit = (id: string) => Alert.alert("Remove this habit?", "Its completion history will also be removed.", [{ text: "Keep", style: "cancel" }, { text: "Remove", style: "destructive", onPress: () => setHabits((old) => old.filter((habit) => habit.id !== id)) }]);
  const deleteRoutine = (routine: Routine) => Alert.alert("Remove this routine?", "This routine and its scheduled reminders will be deleted.", [{ text: "Keep", style: "cancel" }, { text: "Remove", style: "destructive", onPress: () => { Promise.all((routine.notificationIds || []).map((id) => Notifications.cancelScheduledNotificationAsync(id).catch(() => undefined))); setRoutines((old) => old.filter((item) => item.id !== routine.id)); } }]);
  const selectTab = (next: Tab) => { setTab(next); setFocusRunning(false); };

  const header = (eyebrow: string, title: string, subtitle?: string) => (
    <View style={styles.pageHeader}>
      <View><Text style={styles.eyebrow}>{eyebrow.toUpperCase()}</Text><Text style={styles.pageTitle}>{title}</Text>{subtitle ? <Text style={styles.subTitle}>{subtitle}</Text> : null}</View>
      <View style={styles.avatar}><Text style={styles.avatarText}>T</Text></View>
    </View>
  );

  const taskRows = (limit?: number) => (limit ? tasks.slice(0, limit) : tasks).map((task) => (
    <Pressable key={task.id} style={styles.taskRow} onPress={() => toggleTask(task.id)}>
      {task.done ? <CheckCircle2 size={22} color="#719C54" /> : <Circle size={22} color="#B9C2BA" />}
      <View style={{ flex: 1 }}><Text style={[styles.taskText, task.done && styles.taskDone]}>{task.title}</Text>{task.time ? <Text style={styles.taskTime}>{task.time}</Text> : null}</View>
      <ChevronRight size={17} color="#B7C0B8" />
    </Pressable>
  ));

  const alarmRows = () => alarms.map((alarm) => (
    <View key={alarm.id} style={styles.alarmRow}>
      <View style={[styles.alarmIcon, !alarm.enabled && { backgroundColor: "#F1F2F0" }]}><AlarmClock size={20} color={alarm.enabled ? C.greenDark : C.muted} /></View>
      <View style={{ flex: 1 }}><Text style={[styles.alarmTime, !alarm.enabled && { color: C.muted }]}>{alarm.time}</Text><Text style={styles.alarmLabel}>{alarm.label} · {alarm.days}</Text></View>
      <Pressable onPress={() => toggleAlarm(alarm)} style={[styles.switch, alarm.enabled && styles.switchOn]}><View style={[styles.switchKnob, alarm.enabled && styles.switchKnobOn]} /></Pressable>
    </View>
  ));

  const todayScreen = () => (
    <>
      {header(todayLabel, greeting() + ".", "Make today count, one moment at a time.")}
      <View style={styles.heroCard}>
        <View style={styles.heroTop}><View style={styles.liveDot} /><Text style={styles.heroKicker}>YOUR DAY AT A GLANCE</Text><Sparkles size={17} color={C.green} /></View>
        <Text style={styles.heroTitle}>A little progress{ "\n" }goes a long way.</Text>
        <View style={styles.progressMeta}><Text style={styles.heroMeta}>{completed} of {tasks.length} tasks complete</Text><Text style={styles.heroMeta}>{Math.round(progress*100)}%</Text></View>
        <View style={styles.progressTrack}><View style={[styles.progressFill, { width: `${progress*100}%` }]} /></View>
        <View style={styles.heroFooter}><Text style={styles.heroFootText}>Stay focused. You've got this.</Text><View style={styles.heroBadge}><Flame size={13} color={C.green} /><Text style={styles.heroBadgeText}>IN YOUR FLOW</Text></View></View>
      </View>
      <View style={styles.metricGrid}>
        <View style={styles.metricCard}><View style={[styles.metricIcon,{backgroundColor:C.lavender}]}><Clock3 size={18} color={C.purple}/></View><Text style={styles.metricValue}>{todaysEvents.length}</Text><Text style={styles.metricLabel}>Events today</Text></View>
        <View style={styles.metricCard}><View style={[styles.metricIcon,{backgroundColor:C.softGreen}]}><Target size={18} color="#5E8748"/></View><Text style={styles.metricValue}>{tasks.length-completed}</Text><Text style={styles.metricLabel}>Tasks remaining</Text></View>
      </View>
      <SectionTitle title="Your schedule" action="Open planner" onPress={() => selectTab("Planner")} />
      <View style={styles.card}>
        {todaysEvents.length ? todaysEvents.map((event, index) => <Pressable key={event.id} onPress={() => openEditEvent(event)} style={[styles.timelineItem,{marginBottom:index===todaysEvents.length-1?0:4}]}><View style={styles.timelineTime}><Text style={styles.timeText}>{event.start}</Text><Text style={styles.timeAm}>{event.end}</Text></View><View style={[styles.timelineLine,{backgroundColor:event.category==="Work"?C.purple:event.category==="Break"?"#E9B17D":"#9BC47D"}]}/><View style={[styles.eventCard,{backgroundColor:eventColor(event.category)}]}><Text style={styles.eventName}>{event.title}</Text><Text style={styles.eventMeta}>{event.category} · until {event.end}</Text></View></Pressable>) : <Text style={styles.emptyText}>Your day is open. Add an event in the planner.</Text>}
      </View>
      <SectionTitle title="Daily habits" action="Add habit" onPress={() => setHabitModal(true)} />
      <View style={styles.habitSummary}><View style={{flex:1}}><Text style={styles.habitSummaryTitle}>Your consistency</Text><Text style={styles.habitSummaryMeta}>{completedHabits} of {habits.length} completed today</Text></View><Text style={styles.habitSummaryPercent}>{Math.round(habitProgress*100)}%</Text></View>
      <View style={styles.card}>{habits.length ? habits.map((habit) => { const done = habit.completedDates.includes(todayISO); return <View key={habit.id} style={styles.habitRow}><Pressable onPress={() => toggleHabit(habit)} style={styles.habitCheck}>{done ? <CheckCircle2 size={21} color="#719C54"/> : <Circle size={21} color="#B9C2BA"/>}</Pressable><Pressable style={{flex:1}} onPress={() => toggleHabit(habit)}><Text style={[styles.taskText,done&&styles.taskDone]}>{habit.name}</Text><Text style={styles.taskTime}>{done ? "Completed today" : "Tap to mark complete"}</Text></Pressable><Pressable onPress={() => deleteHabit(habit.id)}><X size={16} color="#B7C0B8"/></Pressable></View>; }) : <Text style={styles.emptyText}>Start with one small habit you want to build.</Text>}</View>
      <SectionTitle title="Routines" action="Create routine" onPress={() => setRoutineModal(true)} />
      <View style={styles.card}>{todaysRoutines.length ? todaysRoutines.map((routine) => <View key={routine.id} style={styles.routineRow}><View style={styles.routineTime}><Text style={styles.routineTimeText}>{routine.time}</Text></View><View style={{flex:1}}><Text style={[styles.taskText,!routine.enabled&&styles.taskDone]}>{routine.title}</Text><Text style={styles.taskTime}>Repeats {routine.days.length===7?"every day":routine.days.map((day)=>WEEKDAYS[day].name).join(", ")}</Text></View><Pressable onPress={() => toggleRoutine(routine)} style={[styles.switch,routine.enabled&&styles.switchOn]}><View style={[styles.switchKnob,routine.enabled&&styles.switchKnobOn]}/></Pressable><Pressable onPress={() => deleteRoutine(routine)} style={{paddingLeft:8}}><X size={15} color="#B7C0B8"/></Pressable></View>) : <Text style={styles.emptyText}>No routines scheduled for today. Create a morning or evening rhythm.</Text>}</View>
      <SectionTitle title="Your weekly rhythm" action="7-day view" />
      <View style={styles.insightCard}>
        <View style={styles.insightTop}>
          <View style={{flex:1}}><Text style={styles.insightKicker}>HABIT CONSISTENCY</Text><Text style={styles.insightValue}>{weeklyHabitTotal}<Text style={styles.insightUnit}> completions</Text></Text></View>
          <View style={styles.streakBadge}><Flame size={14} color="#B97848"/><Text style={styles.streakText}>{bestHabitStreak} day best streak</Text></View>
        </View>
        <View style={styles.insightChart}>{weeklyHabitCounts.map((count,index)=><View key={insightDays[index]} style={styles.insightBarColumn}><View style={styles.insightBarTrack}><View style={[styles.insightBar,{height:habits.length?Math.max(count?8:3,(count/habits.length)*62):3}]}/></View><Text style={styles.insightDay}>{new Date(insightDays[index]+"T12:00:00").toLocaleDateString("en",{weekday:"short"}).slice(0,1)}</Text></View>)}</View>
        <Text style={styles.insightFoot}>{habits.length ? "Small actions repeated over time build lasting momentum." : "Add a habit to start seeing your weekly consistency here."}</Text>
      </View>
      <SectionTitle title="Top priorities" action="See all" onPress={() => selectTab("Tasks")} />
      <View style={styles.card}>{taskRows(3)}</View>
      <View style={styles.nextAlarmCard}><View style={styles.nextAlarmIcon}><Sunrise size={22} color={C.greenDark}/></View><View style={{flex:1}}><Text style={styles.nextAlarmCaption}>UP NEXT · ALARM</Text><Text style={styles.nextAlarmTitle}>{nextAlarm ? nextAlarm.time + " · " + nextAlarm.label : "No alarms set"}</Text></View><Pressable onPress={() => selectTab("Alarms")}><ChevronRight size={20} color={C.greenDark}/></Pressable></View>
    </>
  );

  const plannerScreen = () => (
    <>
      {header("YOUR TIME, YOUR WAY", "Planner", "A clearer view of what's ahead.")}
      <View style={styles.dateCard}><Pressable style={styles.dateAdjust} onPress={()=>setPlannerDate((old)=>(calendarMode==="Week"?shiftDate(old,-7):shiftMonth(old,-1)))}><Text style={styles.dateAdjustText}>‹</Text></Pressable><View style={{flex:1}}><Text style={styles.dateMonth}>{new Date(plannerDate+"T12:00:00").toLocaleDateString("en",{month:"long",year:"numeric"})}</Text><Text style={styles.dateWeek}>{new Date(plannerDate+"T12:00:00").toLocaleDateString("en",{weekday:"long",month:"long",day:"numeric"})}</Text></View><Pressable style={styles.dateAdjust} onPress={()=>setPlannerDate((old)=>(calendarMode==="Week"?shiftDate(old,7):shiftMonth(old,1)))}><Text style={styles.dateAdjustText}>›</Text></Pressable><Pressable onPress={()=>setPlannerDate(todayISO)}><CalendarDays size={22} color={C.purple}/></Pressable></View>
      <View style={styles.calendarToggle}><Pressable onPress={()=>setCalendarMode("Week")} style={[styles.calendarToggleItem,calendarMode==="Week"&&styles.calendarToggleActive]}><Text style={[styles.calendarToggleText,calendarMode==="Week"&&styles.calendarToggleTextActive]}>Week</Text></Pressable><Pressable onPress={()=>setCalendarMode("Month")} style={[styles.calendarToggleItem,calendarMode==="Month"&&styles.calendarToggleActive]}><Text style={[styles.calendarToggleText,calendarMode==="Month"&&styles.calendarToggleTextActive]}>Month</Text></Pressable></View>
      {calendarMode==="Week" ? <View style={styles.weekStrip}>{weekDates.map((date)=>{const d=new Date(date+"T12:00:00");const active=date===plannerDate;return <Pressable key={date} onPress={()=>setPlannerDate(date)} style={[styles.weekDay,active&&styles.weekDayActive]}><Text style={[styles.weekDayName,active&&styles.weekDayNameActive]}>{d.toLocaleDateString("en",{weekday:"short"}).slice(0,2)}</Text><Text style={[styles.weekDayNumber,active&&styles.weekDayNumberActive]}>{d.getDate()}</Text><View style={[styles.dayDot,{backgroundColor:dayCount(date)?(active?C.green:C.purple):"transparent"}]}/></Pressable>;})}</View> : <View style={styles.monthGrid}><View style={styles.monthWeekdays}>{(weekStartsOn === "Monday" ? ["M","T","W","T","F","S","S"] : ["S","M","T","W","T","F","S"]).map((day,index)=><Text key={index} style={styles.monthWeekday}>{day}</Text>)}</View><View style={styles.monthCells}>{monthCells.map((date,index)=>{const active=date===plannerDate;return <Pressable key={date||"blank-"+index} disabled={!date} onPress={()=>setPlannerDate(date)} style={[styles.monthCell,active&&styles.monthCellActive]}><Text style={[styles.monthCellText,active&&styles.monthCellTextActive,!date&&styles.monthCellEmpty]}>{date?Number(date.slice(-2)):" "}</Text>{date&&dayCount(date)>0?<View style={[styles.dayDot,{backgroundColor:active?C.green:C.purple}]}/>:null}</Pressable>;})}</View></View>}
      <SectionTitle title="Your timeline" action="Add event" onPress={openNewEvent}/>
      <View style={styles.card}>
        {plannerEvents.length ? plannerEvents.map((event)=><Pressable key={event.id} onPress={()=>openEditEvent(event)} style={styles.plannerRow}><Text style={styles.plannerTime}>{event.start}</Text><View style={[styles.plannerEvent,{backgroundColor:eventColor(event.category)}]}><Text style={styles.eventName}>{event.title}</Text><Text style={styles.eventMeta}>{event.category} · {event.start}–{event.end}</Text></View><ChevronRight size={15} color="#B7C0B8"/></Pressable>) : <Text style={styles.emptyText}>No events planned for this day.</Text>}
      </View>
      <Pressable style={styles.addTaskButton} onPress={openNewEvent}><Plus size={18} color={C.dark}/><Text style={styles.addTaskText}>Add to your schedule</Text></Pressable>
      <View style={styles.tipCard}><Sparkles size={19} color={C.purple}/><View style={{flex:1}}><Text style={styles.tipTitle}>Give your day some breathing room</Text><Text style={styles.tipText}>Leave small gaps between plans. A flexible schedule is a sustainable one.</Text></View></View>
    </>
  );

  const tasksScreen = () => (
    <>
      {header("SMALL STEPS, BIG MOMENTUM", "Your tasks", "Keep the important things moving.")}
      <View style={styles.taskSummary}><View><Text style={styles.taskSummaryNum}>{tasks.length-completed}</Text><Text style={styles.taskSummaryLabel}>left to do</Text></View><View style={styles.summaryDivider}/><View><Text style={styles.taskSummaryNum}>{completed}</Text><Text style={styles.taskSummaryLabel}>completed</Text></View><View style={styles.summaryProgress}><View style={[styles.summaryProgressFill,{width:`${progress*100}%`}]}/></View></View>
      <SectionTitle title="All tasks" action="Add task" onPress={() => setTaskModal(true)}/>
      <View style={styles.card}>{tasks.length ? taskRows() : <Text style={styles.emptyText}>Nothing here yet. Add your first task.</Text>}</View>
      <Pressable style={styles.addTaskButton} onPress={() => setTaskModal(true)}><Plus size={19} color={C.dark}/><Text style={styles.addTaskText}>Create a task</Text></Pressable>
    </>
  );

  const alarmsScreen = () => (
    <>
      {header("NEVER MISS A MOMENT", "Alarms", "A little nudge, right when you need it.")}
      <View style={styles.alarmHero}><View style={styles.alarmHeroIcon}><AlarmClock size={27} color={C.green}/></View><Text style={styles.alarmHeroTitle}>Your time matters.</Text><Text style={styles.alarmHeroText}>Build gentle, dependable reminders into your day.</Text><Pressable style={styles.createAlarmButton} onPress={() => setAlarmModal(true)}><Plus size={17} color={C.dark}/><Text style={styles.createAlarmText}>New alarm</Text></Pressable></View>
      <SectionTitle title="Your alarms" action=" " />
      <View style={styles.card}>{alarms.length ? alarmRows() : <Text style={styles.emptyText}>No alarms yet. Create one to get started.</Text>}</View>
      <View style={styles.noteCard}><Bell size={18} color={C.purple}/><Text style={styles.noteText}>Allow notifications and keep Timera's alarm channel enabled in Android settings. Device battery restrictions may affect delivery.</Text></View>
    </>
  );

  const focusScreen = () => (
    <>
      {header("ONE THING AT A TIME", "Focus mode", "Protect a little time for what matters.")}
      <View style={styles.focusCard}>
        <View style={styles.focusLabel}><View style={styles.liveDot}/><Text style={styles.focusLabelText}>{focusRunning ? "SESSION IN PROGRESS" : "YOUR FOCUS SPACE"}</Text></View>
        <View style={styles.timerCircle}><Text style={styles.timerValue}>{pad(Math.floor(secondsLeft/60))}:{pad(secondsLeft%60)}</Text><Text style={styles.timerCaption}>MINUTES</Text></View>
        <Text style={styles.focusHeadline}>{focusRunning ? "Stay in the zone." : "Make space to focus."}</Text>
        <Text style={styles.focusSub}>A little uninterrupted time can change your day.</Text>
        <View style={styles.durationRow}>{[15,25,45,60].map((n)=><Pressable key={n} onPress={()=>{setFocusMinutes(n);setSecondsLeft(n*60);setFocusRunning(false);}} style={[styles.durationChip,focusMinutes===n&&styles.durationChipActive]}><Text style={[styles.durationText,focusMinutes===n&&styles.durationTextActive]}>{n} min</Text></Pressable>)}</View>
        <Pressable style={styles.focusStart} onPress={()=>{if(secondsLeft===0)setSecondsLeft(focusMinutes*60);setFocusRunning(!focusRunning);}}><Text style={styles.focusStartText}>{focusRunning ? "Pause session" : secondsLeft < focusMinutes*60 ? "Resume focus" : "Start focusing"}</Text></Pressable>
        <Pressable onPress={()=>{setFocusRunning(false);setSecondsLeft(focusMinutes*60);}} style={styles.resetButton}><TimerReset size={15} color="#AAB6AE"/><Text style={styles.resetText}>Reset timer</Text></Pressable>
      </View>
      <SectionTitle title="Focus history" action={`${focusSessions.length} sessions`} />
      <View style={styles.insightCard}><View style={styles.focusStatsRow}><View style={{flex:1}}><Text style={styles.insightKicker}>TODAY</Text><Text style={styles.insightValue}>{todayFocusMinutes}<Text style={styles.insightUnit}> min</Text></Text></View><View style={{flex:1}}><Text style={styles.insightKicker}>LAST 7 DAYS</Text><Text style={styles.insightValue}>{weeklyFocusMinutes}<Text style={styles.insightUnit}> min</Text></Text></View></View><View style={styles.insightChart}>{weeklyFocusCounts.map((minutes,index)=><View key={insightDays[index]} style={styles.insightBarColumn}><View style={styles.insightBarTrack}><View style={[styles.focusInsightBar,{height:Math.max(minutes?8:3,Math.min(64,(minutes/120)*64))}]}/></View><Text style={styles.insightDay}>{new Date(insightDays[index]+"T12:00:00").toLocaleDateString("en",{weekday:"short"}).slice(0,1)}</Text></View>)}</View><Text style={styles.insightFoot}>Only completed focus sessions are counted. Finish a session to build your history.</Text></View>
      <View style={styles.tipCard}><Zap size={19} color="#C18B45"/><View style={{flex:1}}><Text style={styles.tipTitle}>A simple focus ritual</Text><Text style={styles.tipText}>Choose one task, silence distractions, and take a short break when your session ends.</Text></View></View>
    </>
  );

  const renderScreen = () => {
    switch(tab) {
      case "Today": return todayScreen();
      case "Planner": return plannerScreen();
      case "Tasks": return tasksScreen();
      case "Alarms": return alarmsScreen();
      case "Focus": return focusScreen();
    }
  };

  const navItems: {key:Tab; icon:any}[] = [
    {key:"Today",icon:Home},{key:"Planner",icon:CalendarDays},{key:"Tasks",icon:ListTodo},{key:"Alarms",icon:AlarmClock},{key:"Focus",icon:Focus},
  ];

  return (
    <SafeAreaView style={styles.safe} edges={["top","left","right"]}>
      <StatusBar barStyle="dark-content" backgroundColor={C.bg}/>
      <View style={styles.topBar}><View style={styles.brandMark}><Clock3 size={17} color={C.greenDark}/></View><Text style={styles.brand}>timera</Text><View style={{flex:1}}/><Pressable style={styles.topAction} onPress={()=>setSettingsOpen(true)}><Settings2 size={19} color={C.ink}/></Pressable></View>
      <ScrollView contentContainerStyle={styles.scrollContent} showsVerticalScrollIndicator={false}>{renderScreen()}</ScrollView>
      <View style={styles.bottomNav}>{navItems.map(({key,icon:Icon})=>{const active=tab===key;return <Pressable key={key} onPress={()=>selectTab(key)} style={styles.navItem}><View style={[styles.navIconWrap,active&&styles.navIconActive]}><Icon size={20} color={active?C.greenDark:"#929D95"} strokeWidth={active?2.5:2}/></View><Text style={[styles.navLabel,active&&styles.navLabelActive]}>{key}</Text></Pressable>;})}</View>

      <Modal visible={settingsOpen} transparent animationType="slide" onRequestClose={()=>setSettingsOpen(false)}>
        <View style={styles.modalBackdrop}><View style={styles.modalSheet}>
          <View style={styles.modalHandle}/>
          <View style={styles.modalHeading}><View><Text style={styles.modalTitle}>Settings</Text><Text style={styles.settingsSubtitle}>Make Timera work your way.</Text></View><Pressable onPress={()=>setSettingsOpen(false)}><X size={21} color={C.muted}/></Pressable></View>
          <Text style={styles.inputLabel}>WEEK STARTS ON</Text>
          <View style={styles.settingsChoiceRow}>{(["Sunday","Monday"] as const).map((day)=><Pressable key={day} onPress={()=>setWeekStartsOn(day)} style={[styles.settingsChoice,weekStartsOn===day&&styles.settingsChoiceActive]}><Text style={[styles.settingsChoiceText,weekStartsOn===day&&styles.settingsChoiceTextActive]}>{day}</Text>{weekStartsOn===day?<Check size={16} color={C.green}/>:null}</Pressable>)}</View>
          <View style={styles.settingsInfoRow}><View style={styles.settingsInfoIcon}><Bell size={18} color={C.greenDark}/></View><View style={{flex:1}}><Text style={styles.settingsRowTitle}>Notifications</Text><Text style={styles.settingsRowDescription}>Android permission controls alarms, routine and event reminders.</Text></View></View>
          <Pressable style={styles.settingsSecondaryButton} onPress={async()=>{const result=await Notifications.requestPermissionsAsync();Alert.alert(result.granted?"Notifications enabled":"Permission not granted",result.granted?"Timera can send scheduled reminders.":"You can enable notifications later in Android settings.");}}><Text style={styles.settingsSecondaryText}>Check notification access</Text><ChevronRight size={16} color={C.purple}/></Pressable>
          <View style={styles.settingsDivider}/>
          <Text style={styles.inputLabel}>YOUR DATA</Text>
          <Text style={styles.settingsRowDescription}>Your tasks, events, alarms, routines, habits and focus history are stored on this device.</Text>
          <Pressable style={styles.settingsDangerButton} onPress={()=>Alert.alert("Clear all Timera data?", "This permanently removes your locally saved tasks, events, alarms, routines, habits and focus history, and cancels scheduled Timera notifications.",[{text:"Cancel",style:"cancel"},{text:"Clear data",style:"destructive",onPress:async()=>{try{await Notifications.cancelAllScheduledNotificationsAsync();await AsyncStorage.multiRemove(["@timera/tasks","@timera/alarms","@timera/events","@timera/habits","@timera/routines","@timera/focusSessions"]);setTasks([]);setAlarms([]);setEvents([]);setHabits([]);setRoutines([]);setFocusSessions([]);setFocusRunning(false);setSecondsLeft(focusMinutes*60);Alert.alert("Local data cleared","Your preferences have been kept.");}catch{Alert.alert("Couldn't clear data","Please try again.");}}}])}><Text style={styles.settingsDangerText}>Clear local app data</Text></Pressable>
          <Text style={styles.settingsFootnote}>Timera currently uses a light appearance. More appearance and accessibility options will be added after the theme system is expanded.</Text>
        </View></View>
      </Modal>

      <Modal visible={habitModal} transparent animationType="slide" onRequestClose={()=>setHabitModal(false)}>
        <KeyboardAvoidingView behavior={Platform.OS==="ios"?"padding":undefined} style={styles.modalBackdrop}><View style={styles.modalSheet}><View style={styles.modalHandle}/><View style={styles.modalHeading}><Text style={styles.modalTitle}>Add a daily habit</Text><Pressable onPress={()=>setHabitModal(false)}><X size={21} color={C.muted}/></Pressable></View><Text style={styles.inputLabel}>HABIT NAME</Text><TextInput value={habitName} onChangeText={setHabitName} placeholder="e.g. Read for 15 minutes" placeholderTextColor="#A3ADA5" style={styles.textInput} autoFocus/><Text style={styles.helperText}>Check it off each day. Your completion history is saved on this device.</Text><Pressable style={styles.modalPrimary} onPress={addHabit}><Text style={styles.modalPrimaryText}>Add habit</Text></Pressable></View></KeyboardAvoidingView>
      </Modal>
      <Modal visible={routineModal} transparent animationType="slide" onRequestClose={()=>setRoutineModal(false)}>
        <KeyboardAvoidingView behavior={Platform.OS==="ios"?"padding":undefined} style={styles.modalBackdrop}><ScrollView contentContainerStyle={styles.modalScroll} keyboardShouldPersistTaps="handled"><View style={styles.modalSheet}><View style={styles.modalHandle}/><View style={styles.modalHeading}><Text style={styles.modalTitle}>Create a routine</Text><Pressable onPress={()=>setRoutineModal(false)}><X size={21} color={C.muted}/></Pressable></View><Text style={styles.inputLabel}>ROUTINE NAME</Text><TextInput value={routineTitle} onChangeText={setRoutineTitle} placeholder="e.g. Morning stretch" placeholderTextColor="#A3ADA5" style={styles.textInput}/><Text style={[styles.inputLabel,{marginTop:16}]}>TIME · 24-HOUR FORMAT</Text><TextInput value={routineTime} onChangeText={setRoutineTime} placeholder="08:00" maxLength={5} keyboardType="numbers-and-punctuation" placeholderTextColor="#A3ADA5" style={styles.textInput}/><Text style={[styles.inputLabel,{marginTop:16}]}>REPEAT ON</Text><View style={styles.daysRow}>{WEEKDAYS.map((day)=><Pressable key={day.value} onPress={()=>setRoutineDays((old)=>old.includes(day.value)?old.filter((value)=>value!==day.value):[...old,day.value].sort())} style={[styles.dayChip,routineDays.includes(day.value)&&styles.dayChipActive]}><Text style={[styles.dayChipText,routineDays.includes(day.value)&&styles.dayChipTextActive]}>{day.label}</Text></Pressable>)}</View><Pressable style={styles.modalPrimary} onPress={addRoutine}><Text style={styles.modalPrimaryText}>Save routine</Text></Pressable></View></ScrollView></KeyboardAvoidingView>
      </Modal>
      <Modal visible={taskModal} transparent animationType="slide" onRequestClose={()=>setTaskModal(false)}>
        <KeyboardAvoidingView behavior={Platform.OS==="ios"?"padding":undefined} style={styles.modalBackdrop}><View style={styles.modalSheet}><View style={styles.modalHandle}/><View style={styles.modalHeading}><Text style={styles.modalTitle}>New task</Text><Pressable onPress={()=>setTaskModal(false)}><X size={21} color={C.muted}/></Pressable></View><Text style={styles.inputLabel}>WHAT NEEDS TO GET DONE?</Text><TextInput value={taskTitle} onChangeText={setTaskTitle} placeholder="e.g. Prepare for tomorrow" placeholderTextColor="#A3ADA5" style={styles.textInput} autoFocus/><Pressable style={styles.modalPrimary} onPress={addTask}><Text style={styles.modalPrimaryText}>Add task</Text></Pressable></View></KeyboardAvoidingView>
      </Modal>
      <Modal visible={eventModal} transparent animationType="slide" onRequestClose={()=>setEventModal(false)}>
        <KeyboardAvoidingView behavior={Platform.OS==="ios"?"padding":undefined} style={styles.modalBackdrop}><ScrollView contentContainerStyle={styles.modalScroll} keyboardShouldPersistTaps="handled"><View style={styles.modalSheet}><View style={styles.modalHandle}/><View style={styles.modalHeading}><Text style={styles.modalTitle}>{editingEventId ? "Edit event" : "New event"}</Text><Pressable onPress={()=>setEventModal(false)}><X size={21} color={C.muted}/></Pressable></View><Text style={styles.inputLabel}>EVENT NAME</Text><TextInput value={eventTitle} onChangeText={setEventTitle} placeholder="e.g. Team meeting" placeholderTextColor="#A3ADA5" style={styles.textInput}/><Text style={[styles.inputLabel,{marginTop:16}]}>DATE · YYYY-MM-DD</Text><TextInput value={eventDate} onChangeText={setEventDate} placeholder="2026-12-03" placeholderTextColor="#A3ADA5" style={styles.textInput}/><View style={styles.eventTimeFields}><View style={{flex:1}}><Text style={styles.inputLabel}>START</Text><TextInput value={eventStart} onChangeText={setEventStart} placeholder="09:00" maxLength={5} keyboardType="numbers-and-punctuation" placeholderTextColor="#A3ADA5" style={styles.textInput}/></View><View style={{flex:1}}><Text style={styles.inputLabel}>END</Text><TextInput value={eventEnd} onChangeText={setEventEnd} placeholder="10:00" maxLength={5} keyboardType="numbers-and-punctuation" placeholderTextColor="#A3ADA5" style={styles.textInput}/></View></View><Text style={[styles.inputLabel,{marginTop:16}]}>CATEGORY</Text><View style={styles.categoryRow}>{EVENT_CATEGORIES.map((category)=><Pressable key={category} onPress={()=>setEventCategory(category)} style={[styles.categoryChip,eventCategory===category&&styles.categoryChipActive]}><Text style={[styles.categoryChipText,eventCategory===category&&styles.categoryChipTextActive]}>{category}</Text></Pressable>)}</View><Text style={[styles.inputLabel,{marginTop:16}]}>REMIND ME BEFORE</Text><View style={styles.categoryRow}>{[0,5,10,15].map((minutes)=><Pressable key={minutes} onPress={()=>setEventReminder(minutes)} style={[styles.categoryChip,eventReminder===minutes&&styles.categoryChipActive]}><Text style={[styles.categoryChipText,eventReminder===minutes&&styles.categoryChipTextActive]}>{minutes===0?"None":minutes+" min"}</Text></Pressable>)}</View><Pressable style={styles.modalPrimary} onPress={saveEvent}><Text style={styles.modalPrimaryText}>{editingEventId ? "Save changes" : "Create event"}</Text></Pressable>{editingEventId ? <Pressable style={styles.deleteEventButton} onPress={deleteEvent}><Text style={styles.deleteEventText}>Delete event</Text></Pressable> : null}</View></ScrollView></KeyboardAvoidingView>
      </Modal>
      <Modal visible={alarmModal} transparent animationType="slide" onRequestClose={()=>setAlarmModal(false)}>
        <KeyboardAvoidingView behavior={Platform.OS==="ios"?"padding":undefined} style={styles.modalBackdrop}><View style={styles.modalSheet}><View style={styles.modalHandle}/><View style={styles.modalHeading}><Text style={styles.modalTitle}>Create an alarm</Text><Pressable onPress={()=>setAlarmModal(false)}><X size={21} color={C.muted}/></Pressable></View><Text style={styles.inputLabel}>ALARM NAME</Text><TextInput value={alarmLabel} onChangeText={setAlarmLabel} placeholder="e.g. Wake up" placeholderTextColor="#A3ADA5" style={styles.textInput}/><Text style={[styles.inputLabel,{marginTop:18}]}>TIME · 24-HOUR FORMAT</Text><TextInput value={alarmTime} onChangeText={setAlarmTime} placeholder="07:00" keyboardType="numbers-and-punctuation" maxLength={5} placeholderTextColor="#A3ADA5" style={[styles.textInput,styles.timeInput]}/><Text style={[styles.inputLabel,{marginTop:18}]}>REPEAT</Text><View style={styles.daysRow}>{WEEKDAYS.map((day)=><Pressable key={day.value} onPress={()=>setSelectedDays((old)=>old.includes(day.value)?old.filter((v)=>v!==day.value):[...old,day.value].sort())} style={[styles.dayChip,selectedDays.includes(day.value)&&styles.dayChipActive]}><Text style={[styles.dayChipText,selectedDays.includes(day.value)&&styles.dayChipTextActive]}>{day.label}</Text></Pressable>)}</View><Text style={styles.helperText}>{selectedDays.length ? "This alarm repeats on the selected days each week." : "No days selected: this alarm rings once at the next occurrence."}</Text><Pressable style={styles.modalPrimary} onPress={addAlarm}><Text style={styles.modalPrimaryText}>Save alarm</Text></Pressable></View></KeyboardAvoidingView>
      </Modal>
    </SafeAreaView>
  );
}

const styles=StyleSheet.create({
safe:{flex:1,backgroundColor:C.bg},habitSummary:{backgroundColor:C.softGreen,borderRadius:16,padding:14,flexDirection:"row",alignItems:"center",marginBottom:10},habitSummaryTitle:{fontSize:12,fontWeight:"800",color:C.ink},habitSummaryMeta:{fontSize:9,color:C.muted,marginTop:4},habitSummaryPercent:{fontSize:21,fontWeight:"800",color:"#5E8748"},habitRow:{minHeight:58,flexDirection:"row",alignItems:"center",gap:10,borderBottomWidth:1,borderBottomColor:"#F0F2EF"},habitCheck:{width:28,alignItems:"center"},routineRow:{minHeight:65,flexDirection:"row",alignItems:"center",gap:10,borderBottomWidth:1,borderBottomColor:"#F0F2EF"},routineTime:{width:48,backgroundColor:C.lavender,borderRadius:9,paddingVertical:8,alignItems:"center"},routineTimeText:{fontSize:10,fontWeight:"800",color:C.purple},focusStatsRow:{flexDirection:"row",gap:14},focusInsightBar:{width:13,borderRadius:8,backgroundColor:C.purple},daysRow:{flexDirection:"row",justifyContent:"space-between",gap:7,marginTop:5},dayChip:{width:34,height:36,borderRadius:12,backgroundColor:"#F0F2EF",alignItems:"center",justifyContent:"center"},dayChipActive:{backgroundColor:C.dark},dayChipText:{fontSize:11,fontWeight:"800",color:C.muted},dayChipTextActive:{color:C.green},insightCard:{backgroundColor:C.surface,borderRadius:19,borderWidth:1,borderColor:C.line,padding:16,marginBottom:21},insightTop:{flexDirection:"row",alignItems:"center",justifyContent:"space-between"},insightKicker:{fontSize:8,fontWeight:"800",letterSpacing:1.2,color:C.muted},insightValue:{fontSize:24,fontWeight:"800",color:C.ink,marginTop:5},insightUnit:{fontSize:10,fontWeight:"600",color:C.muted},streakBadge:{flexDirection:"row",alignItems:"center",gap:5,backgroundColor:C.peach,borderRadius:18,paddingHorizontal:9,paddingVertical:7},streakText:{fontSize:9,fontWeight:"800",color:"#9A6844"},insightChart:{height:90,flexDirection:"row",alignItems:"flex-end",justifyContent:"space-around",marginTop:15},insightBarColumn:{flex:1,alignItems:"center",gap:7},insightBarTrack:{height:64,width:13,borderRadius:8,backgroundColor:"#F0F2EF",justifyContent:"flex-end",overflow:"hidden"},insightBar:{width:13,borderRadius:8,backgroundColor:"#9CCB70"},insightDay:{fontSize:9,fontWeight:"700",color:C.muted},insightFoot:{fontSize:9,color:C.muted,marginTop:9,lineHeight:14},topBar:{height:54,flexDirection:"row",alignItems:"center",paddingHorizontal:22,gap:9},brandMark:{width:30,height:30,borderRadius:10,backgroundColor:C.green,alignItems:"center",justifyContent:"center"},brand:{fontSize:21,fontWeight:"800",letterSpacing:-1.1,color:C.ink},topAction:{width:36,height:36,borderRadius:12,backgroundColor:"#ECEFEA",alignItems:"center",justifyContent:"center"},
scrollContent:{paddingHorizontal:22,paddingTop:15,paddingBottom:28},pageHeader:{flexDirection:"row",alignItems:"center",justifyContent:"space-between",marginBottom:21},eyebrow:{fontSize:9,fontWeight:"800",letterSpacing:1.55,color:C.muted,marginBottom:7},pageTitle:{fontSize:29,fontWeight:"800",letterSpacing:-1.2,color:C.ink},subTitle:{fontSize:12,color:C.muted,marginTop:5},avatar:{width:40,height:40,borderRadius:15,backgroundColor:C.dark,alignItems:"center",justifyContent:"center"},avatarText:{color:C.green,fontWeight:"800",fontSize:16},
heroCard:{backgroundColor:C.dark,borderRadius:24,padding:21,marginBottom:14},heroTop:{flexDirection:"row",alignItems:"center",gap:8},liveDot:{width:7,height:7,borderRadius:4,backgroundColor:C.green},heroKicker:{fontSize:9,fontWeight:"800",letterSpacing:1.3,color:"#A9B7AD",flex:1},heroTitle:{fontSize:27,fontWeight:"800",lineHeight:31,letterSpacing:-.8,color:"#F8FAF5",marginTop:17,marginBottom:22},progressMeta:{flexDirection:"row",justifyContent:"space-between",marginBottom:8},heroMeta:{fontSize:10,color:"#C1CCC2",fontWeight:"600"},progressTrack:{height:6,backgroundColor:"#35443A",borderRadius:8,overflow:"hidden"},progressFill:{height:6,backgroundColor:C.green,borderRadius:8},heroFooter:{flexDirection:"row",justifyContent:"space-between",alignItems:"center",marginTop:18},heroFootText:{fontSize:10,color:"#AEBBB0"},heroBadge:{flexDirection:"row",alignItems:"center",gap:5,backgroundColor:"#2C3B31",paddingHorizontal:9,paddingVertical:6,borderRadius:20},heroBadgeText:{fontSize:8,fontWeight:"800",letterSpacing:.6,color:C.green},
metricGrid:{flexDirection:"row",gap:11,marginBottom:23},metricCard:{flex:1,backgroundColor:C.surface,borderRadius:19,padding:14,borderWidth:1,borderColor:C.line},metricIcon:{width:34,height:34,borderRadius:11,alignItems:"center",justifyContent:"center",marginBottom:11},metricValue:{fontSize:21,fontWeight:"800",letterSpacing:-.6,color:C.ink},metricLabel:{fontSize:10,color:C.muted,marginTop:4},sectionTitle:{flexDirection:"row",alignItems:"center",justifyContent:"space-between",marginBottom:11,marginTop:5},sectionHeading:{fontSize:16,fontWeight:"800",letterSpacing:-.3,color:C.ink},actionText:{fontSize:10,fontWeight:"700",color:C.purple},
card:{backgroundColor:C.surface,borderRadius:19,borderWidth:1,borderColor:C.line,paddingHorizontal:14,paddingVertical:5,marginBottom:21},timelineItem:{flexDirection:"row",alignItems:"stretch",minHeight:69,gap:11},timelineTime:{width:37,alignItems:"flex-start",paddingTop:13},timeText:{fontSize:11,fontWeight:"800",color:C.ink},timeAm:{fontSize:8,color:C.muted,marginTop:2},timelineLine:{width:3,borderRadius:3,marginVertical:12},eventCard:{flex:1,alignSelf:"center",borderRadius:12,paddingHorizontal:12,paddingVertical:10},eventName:{fontSize:11,fontWeight:"700",color:C.ink},eventMeta:{fontSize:9,color:C.muted,marginTop:4},
taskRow:{minHeight:59,flexDirection:"row",alignItems:"center",gap:11,borderBottomWidth:1,borderBottomColor:"#F0F2EF"},taskText:{fontSize:12,fontWeight:"600",color:C.ink},taskDone:{textDecorationLine:"line-through",color:"#9AA49B"},taskTime:{fontSize:9,color:C.muted,marginTop:3},nextAlarmCard:{backgroundColor:C.green,borderRadius:17,padding:14,flexDirection:"row",alignItems:"center",gap:12,marginBottom:16},nextAlarmIcon:{width:39,height:39,borderRadius:13,backgroundColor:"#D0F89A",alignItems:"center",justifyContent:"center"},nextAlarmCaption:{fontSize:8,fontWeight:"800",letterSpacing:1,color:"#536C43"},nextAlarmTitle:{fontSize:12,fontWeight:"800",color:C.dark,marginTop:4},pill:{paddingHorizontal:11,paddingVertical:7,borderRadius:18,backgroundColor:"#F0F2EF"},pillActive:{backgroundColor:C.dark},
dateCard:{backgroundColor:C.surface,borderRadius:20,padding:17,flexDirection:"row",alignItems:"center",gap:12,borderWidth:1,borderColor:C.line,marginBottom:20},dateAdjust:{width:30,height:34,borderRadius:10,backgroundColor:"#F0F2EF",alignItems:"center",justifyContent:"center"},dateAdjustText:{fontSize:22,color:C.ink,fontWeight:"600"},dateDay:{fontSize:38,fontWeight:"800",letterSpacing:-2,color:C.purple},dateMonth:{fontSize:14,fontWeight:"800",color:C.ink},dateWeek:{fontSize:10,color:C.muted,marginTop:4},plannerRow:{flexDirection:"row",alignItems:"center",gap:10,minHeight:66},plannerTime:{width:42,fontSize:10,fontWeight:"700",color:C.muted},plannerEvent:{flex:1,padding:12,borderRadius:12},tipCard:{backgroundColor:C.surface,borderWidth:1,borderColor:C.line,borderRadius:17,padding:15,flexDirection:"row",alignItems:"flex-start",gap:11,marginBottom:16},tipTitle:{fontSize:11,fontWeight:"800",color:C.ink},tipText:{fontSize:10,color:C.muted,lineHeight:15,marginTop:4},
taskSummary:{backgroundColor:C.dark,borderRadius:19,padding:17,flexDirection:"row",alignItems:"center",gap:17,marginBottom:22},taskSummaryNum:{fontSize:24,fontWeight:"800",color:C.green},taskSummaryLabel:{fontSize:9,color:"#B6C2B8",marginTop:3},summaryDivider:{height:35,width:1,backgroundColor:"#3B4940"},summaryProgress:{height:5,flex:1,backgroundColor:"#3B4940",borderRadius:6,overflow:"hidden"},summaryProgressFill:{height:5,backgroundColor:C.green},emptyText:{fontSize:11,color:C.muted,paddingVertical:20,textAlign:"center"},addTaskButton:{height:49,borderRadius:15,backgroundColor:C.green,flexDirection:"row",alignItems:"center",justifyContent:"center",gap:8,marginTop:-5},
addTaskText:{fontSize:12,fontWeight:"800",color:C.dark},alarmHero:{backgroundColor:C.dark,borderRadius:22,padding:20,alignItems:"flex-start",marginBottom:22},alarmHeroIcon:{width:49,height:49,borderRadius:16,backgroundColor:"#2C3B31",alignItems:"center",justifyContent:"center"},alarmHeroTitle:{fontSize:22,fontWeight:"800",letterSpacing:-.7,color:"#F7FAF5",marginTop:16},alarmHeroText:{fontSize:11,color:"#B6C2B8",marginTop:5,marginBottom:17},createAlarmButton:{backgroundColor:C.green,borderRadius:12,paddingHorizontal:14,paddingVertical:11,flexDirection:"row",alignItems:"center",gap:7},createAlarmText:{fontSize:11,fontWeight:"800",color:C.dark},alarmRow:{flexDirection:"row",alignItems:"center",gap:12,minHeight:72,borderBottomWidth:1,borderBottomColor:"#F0F2EF"},alarmIcon:{width:39,height:39,borderRadius:13,backgroundColor:C.softGreen,alignItems:"center",justifyContent:"center"},alarmTime:{fontSize:21,fontWeight:"800",letterSpacing:-.5,color:C.ink},alarmLabel:{fontSize:9,color:C.muted,marginTop:3},switch:{width:42,height:25,borderRadius:20,backgroundColor:"#E8ECE8",justifyContent:"center",padding:3},switchOn:{backgroundColor:C.greenDark},switchKnob:{width:19,height:19,borderRadius:10,backgroundColor:"#FFFFFF"},switchKnobOn:{alignSelf:"flex-end",backgroundColor:C.green},noteCard:{flexDirection:"row",alignItems:"flex-start",gap:10,backgroundColor:C.lavender,padding:14,borderRadius:14},noteText:{flex:1,fontSize:10,color:"#625D86",lineHeight:15},
focusCard:{backgroundColor:C.dark,borderRadius:25,padding:22,alignItems:"center",marginBottom:17},focusLabel:{flexDirection:"row",alignItems:"center",gap:8,alignSelf:"flex-start"},focusLabelText:{fontSize:9,fontWeight:"800",letterSpacing:1.2,color:"#AAB7AD"},timerCircle:{width:220,height:220,borderRadius:110,borderWidth:7,borderColor:"#39493D",alignItems:"center",justifyContent:"center",marginTop:23,marginBottom:19},timerValue:{fontSize:53,fontWeight:"800",letterSpacing:-2,color:"#F7FAF5"},timerCaption:{fontSize:8,fontWeight:"800",letterSpacing:2,color:"#AAB7AD",marginTop:2},focusHeadline:{fontSize:20,fontWeight:"800",color:"#F7FAF5"},focusSub:{fontSize:10,color:"#B4C0B6",marginTop:6},durationRow:{flexDirection:"row",gap:8,marginTop:20,marginBottom:17},durationChip:{paddingHorizontal:13,paddingVertical:9,borderRadius:20,backgroundColor:"#2A392F"},durationChipActive:{backgroundColor:C.green},durationText:{fontSize:10,fontWeight:"700",color:"#CAD3CB"},durationTextActive:{color:C.dark},focusStart:{height:48,alignSelf:"stretch",borderRadius:14,backgroundColor:C.green,alignItems:"center",justifyContent:"center"},focusStartText:{fontSize:12,fontWeight:"800",color:C.dark},resetButton:{flexDirection:"row",alignItems:"center",gap:6,marginTop:15},resetText:{fontSize:10,color:"#AAB6AE"},
bottomNav:{height:70,backgroundColor:C.surface,borderTopWidth:1,borderTopColor:C.line,flexDirection:"row",justifyContent:"space-around",alignItems:"center",paddingHorizontal:5,paddingBottom:Platform.OS==="android"?5:0},navItem:{flex:1,alignItems:"center",justifyContent:"center",gap:3},navIconWrap:{width:38,height:30,borderRadius:11,alignItems:"center",justifyContent:"center"},navIconActive:{backgroundColor:"#EAF5DE"},navLabel:{fontSize:8,fontWeight:"600",color:"#9AA49B"},navLabelActive:{color:C.ink,fontWeight:"800"},
modalBackdrop:{flex:1,justifyContent:"flex-end",backgroundColor:"rgba(15,25,19,0.42)"},modalSheet:{backgroundColor:C.surface,borderTopLeftRadius:25,borderTopRightRadius:25,paddingHorizontal:22,paddingTop:12,paddingBottom:Platform.OS==="android"?30:40},modalHandle:{width:38,height:4,borderRadius:3,backgroundColor:"#D9DFD9",alignSelf:"center",marginBottom:20},modalHeading:{flexDirection:"row",alignItems:"center",justifyContent:"space-between",marginBottom:22},modalTitle:{fontSize:20,fontWeight:"800",color:C.ink},inputLabel:{fontSize:9,fontWeight:"800",letterSpacing:1.1,color:C.muted,marginBottom:8},textInput:{height:51,borderRadius:13,borderWidth:1,borderColor:C.line,backgroundColor:"#FAFBF9",paddingHorizontal:14,fontSize:13,color:C.ink},timeInput:{fontSize:22,fontWeight:"800",letterSpacing:1},helperText:{fontSize:10,color:C.muted,lineHeight:15,marginTop:10},calendarToggle:{flexDirection:"row",backgroundColor:"#ECEFEA",padding:4,borderRadius:13,marginBottom:12},calendarToggleItem:{flex:1,paddingVertical:9,alignItems:"center",borderRadius:10},calendarToggleActive:{backgroundColor:C.surface},calendarToggleText:{fontSize:11,fontWeight:"700",color:C.muted},calendarToggleTextActive:{color:C.ink},weekStrip:{flexDirection:"row",justifyContent:"space-between",backgroundColor:C.surface,borderRadius:17,padding:9,marginBottom:17,borderWidth:1,borderColor:C.line},weekDay:{flex:1,alignItems:"center",paddingVertical:9,borderRadius:12,gap:6},weekDayActive:{backgroundColor:C.dark},weekDayName:{fontSize:9,fontWeight:"700",color:C.muted},weekDayNameActive:{color:"#C5D2C8"},weekDayNumber:{fontSize:13,fontWeight:"800",color:C.ink},weekDayNumberActive:{color:C.green},dayDot:{width:4,height:4,borderRadius:2},monthGrid:{backgroundColor:C.surface,borderRadius:17,padding:12,marginBottom:17,borderWidth:1,borderColor:C.line},monthWeekdays:{flexDirection:"row",justifyContent:"space-around",marginBottom:8},monthWeekday:{width:"13%",textAlign:"center",fontSize:9,fontWeight:"800",color:C.muted},monthCells:{flexDirection:"row",flexWrap:"wrap"},monthCell:{width:"14.2857%",height:42,alignItems:"center",justifyContent:"center",borderRadius:10,gap:3},monthCellActive:{backgroundColor:C.dark},monthCellText:{fontSize:11,fontWeight:"700",color:C.ink},monthCellTextActive:{color:C.green},monthCellEmpty:{color:"transparent"},modalScroll:{flexGrow:1,justifyContent:"flex-end"},eventTimeFields:{flexDirection:"row",gap:10,marginTop:16},categoryRow:{flexDirection:"row",flexWrap:"wrap",gap:7},categoryChip:{paddingHorizontal:11,paddingVertical:9,borderRadius:18,backgroundColor:"#F0F2EF"},categoryChipActive:{backgroundColor:C.dark},categoryChipText:{fontSize:10,fontWeight:"700",color:C.muted},categoryChipTextActive:{color:C.green},deleteEventButton:{height:43,alignItems:"center",justifyContent:"center",marginTop:8},deleteEventText:{fontSize:11,fontWeight:"800",color:"#C05D52"},modalPrimary:{height:50,borderRadius:14,backgroundColor:C.green,alignItems:"center",justifyContent:"center",marginTop:22},settingsSubtitle:{fontSize:10,color:C.muted,marginTop:4},settingsChoiceRow:{flexDirection:"row",gap:9,marginBottom:18},settingsChoice:{flex:1,minHeight:47,borderRadius:13,backgroundColor:"#F0F2EF",paddingHorizontal:13,flexDirection:"row",alignItems:"center",justifyContent:"space-between"},settingsChoiceActive:{backgroundColor:C.dark},settingsChoiceText:{fontSize:11,fontWeight:"700",color:C.muted},settingsChoiceTextActive:{color:"#F7FAF5"},settingsInfoRow:{flexDirection:"row",alignItems:"center",gap:11,marginTop:3,marginBottom:13},settingsInfoIcon:{width:38,height:38,borderRadius:12,backgroundColor:C.softGreen,alignItems:"center",justifyContent:"center"},settingsRowTitle:{fontSize:12,fontWeight:"800",color:C.ink},settingsRowDescription:{fontSize:10,color:C.muted,lineHeight:15,marginTop:3},settingsSecondaryButton:{height:45,borderRadius:12,backgroundColor:C.lavender,paddingHorizontal:13,flexDirection:"row",alignItems:"center",justifyContent:"space-between"},settingsSecondaryText:{fontSize:11,fontWeight:"800",color:C.purple},settingsDivider:{height:1,backgroundColor:C.line,marginVertical:19},settingsDangerButton:{height:45,borderRadius:12,backgroundColor:"#FFF0ED",paddingHorizontal:13,justifyContent:"center",marginTop:12},settingsDangerText:{fontSize:11,fontWeight:"800",color:"#B64F45"},settingsFootnote:{fontSize:9,color:C.muted,lineHeight:14,marginTop:14},modalPrimaryText:{fontSize:12,fontWeight:"800",color:C.dark},
});