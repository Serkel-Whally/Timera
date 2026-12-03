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
type PlannerEvent = { id: string; title: string; date: string; start: string; end: string; category: string };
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
  const [eventModal, setEventModal] = useState(false);
  const [editingEventId, setEditingEventId] = useState<string | null>(null);
  const [eventTitle, setEventTitle] = useState("");
  const [eventDate, setEventDate] = useState(localDateISO());
  const [eventStart, setEventStart] = useState("09:00");
  const [eventEnd, setEventEnd] = useState("10:00");
  const [eventCategory, setEventCategory] = useState("Personal");
  const [plannerDate, setPlannerDate] = useState(new Date().toISOString().slice(0, 10));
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

  useEffect(() => {
    let mounted = true;
    const hydrate = async () => {
      try {
        const values = await AsyncStorage.multiGet(["@timera/tasks", "@timera/alarms", "@timera/events"]);
        if (!mounted) return;
        const savedTasks = values[0][1];
        const savedAlarms = values[1][1];
        const savedEvents = values[2][1];
        if (savedTasks) {
          try { setTasks(JSON.parse(savedTasks)); } catch { /* Keep safe defaults if stored data is invalid. */ }
        }
        if (savedAlarms) {
          try { setAlarms(JSON.parse(savedAlarms)); } catch { /* Keep safe defaults if stored data is invalid. */ }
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

  // Never persist initial defaults before the saved state has finished loading.
  useEffect(() => {
    if (storageReady) AsyncStorage.setItem("@timera/tasks", JSON.stringify(tasks)).catch(() => undefined);
  }, [tasks, storageReady]);
  useEffect(() => {
    if (storageReady) AsyncStorage.setItem("@timera/alarms", JSON.stringify(alarms)).catch(() => undefined);
  }, [alarms, storageReady]);

  useEffect(() => {
    if (!focusRunning) return;
    const timer = setInterval(() => setSecondsLeft((s) => {
      if (s <= 1) { clearInterval(timer); setFocusRunning(false); Alert.alert("Focus session complete", "Nice work. Take a short break."); return 0; }
      return s - 1;
    }), 1000);
    return () => clearInterval(timer);
  }, [focusRunning]);

  const completed = tasks.filter((t) => t.done).length;
  const progress = tasks.length ? completed / tasks.length : 0;
  const nextAlarm = useMemo(() => alarms.filter((a) => a.enabled).sort((a,b) => a.time.localeCompare(b.time))[0], [alarms]);

  const todayISO = new Date().toISOString().slice(0, 10);
  const todaysEvents = useMemo(() => events.filter((event) => event.date === todayISO).sort((a,b) => a.start.localeCompare(b.start)), [events, todayISO]);
  const plannerEvents = useMemo(() => events.filter((event) => event.date === plannerDate).sort((a,b) => a.start.localeCompare(b.start)), [events, plannerDate]);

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

  const saveEvent = () => {
    const title = eventTitle.trim();
    if (!title) { Alert.alert("Add an event name", "Give this event a short, clear title."); return; }
    const parsedDate = new Date(eventDate + "T12:00:00");
    if (!/^\\d{4}-\\d{2}-\\d{2}$/.test(eventDate) || Number.isNaN(parsedDate.getTime()) || localDateISO(parsedDate) !== eventDate) {
      Alert.alert("Check the date", "Use YYYY-MM-DD, for example 2026-12-03."); return;
    }
    const validTime = (value: string) => /^(?:[01]\\d|2[0-3]):[0-5]\\d$/.test(value);
    if (!validTime(eventStart) || !validTime(eventEnd) || eventEnd <= eventStart) {
      Alert.alert("Check the time", "Enter valid 24-hour times, and make sure the end is after the start."); return;
    }
    const nextEvent: PlannerEvent = { id: editingEventId || Date.now().toString(), title, date: eventDate, start: eventStart, end: eventEnd, category: eventCategory };
    setEvents((old) => editingEventId ? old.map((event) => event.id === editingEventId ? nextEvent : event) : [...old, nextEvent]);
    setPlannerDate(eventDate);
    setEventModal(false);
  };

  const deleteEvent = () => {
    if (!editingEventId) return;
    Alert.alert("Delete this event?", "This will remove it from your planner.", [
      { text: "Keep event", style: "cancel" },
      { text: "Delete", style: "destructive", onPress: () => { setEvents((old) => old.filter((event) => event.id !== editingEventId)); setEventModal(false); } },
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
        <View style={styles.metricCard}><View style={[styles.metricIcon,{backgroundColor:C.lavender}]}><Clock3 size={18} color={C.purple}/></View><Text style={styles.metricValue}>3h 20m</Text><Text style={styles.metricLabel}>Focused today</Text></View>
        <View style={styles.metricCard}><View style={[styles.metricIcon,{backgroundColor:C.softGreen}]}><Target size={18} color="#5E8748"/></View><Text style={styles.metricValue}>{tasks.length-completed}</Text><Text style={styles.metricLabel}>Tasks remaining</Text></View>
      </View>
      <SectionTitle title="Your schedule" action="Open planner" onPress={() => selectTab("Planner")} />
      <View style={styles.card}>
        {todaysEvents.length ? todaysEvents.map((event, index) => <Pressable key={event.id} onPress={() => openEditEvent(event)} style={[styles.timelineItem,{marginBottom:index===todaysEvents.length-1?0:4}]}><View style={styles.timelineTime}><Text style={styles.timeText}>{event.start}</Text><Text style={styles.timeAm}>{event.end}</Text></View><View style={[styles.timelineLine,{backgroundColor:event.category==="Work"?C.purple:event.category==="Break"?"#E9B17D":"#9BC47D"}]}/><View style={[styles.eventCard,{backgroundColor:eventColor(event.category)}]}><Text style={styles.eventName}>{event.title}</Text><Text style={styles.eventMeta}>{event.category} · until {event.end}</Text></View></Pressable>) : <Text style={styles.emptyText}>Your day is open. Add an event in the planner.</Text>}
      </View>
      <SectionTitle title="Top priorities" action="See all" onPress={() => selectTab("Tasks")} />
      <View style={styles.card}>{taskRows(3)}</View>
      <View style={styles.nextAlarmCard}><View style={styles.nextAlarmIcon}><Sunrise size={22} color={C.greenDark}/></View><View style={{flex:1}}><Text style={styles.nextAlarmCaption}>UP NEXT · ALARM</Text><Text style={styles.nextAlarmTitle}>{nextAlarm ? nextAlarm.time + " · " + nextAlarm.label : "No alarms set"}</Text></View><Pressable onPress={() => selectTab("Alarms")}><ChevronRight size={20} color={C.greenDark}/></Pressable></View>
    </>
  );

  const plannerScreen = () => (
    <>
      {header("YOUR TIME, YOUR WAY", "Planner", "A clearer view of what's ahead.")}
      <View style={styles.dateCard}><Pressable style={styles.dateAdjust} onPress={()=>setPlannerDate((old)=>{const d=new Date(old+"T12:00:00");d.setDate(d.getDate()-1);return localDateISO(d);})}><Text style={styles.dateAdjustText}>‹</Text></Pressable><View style={{flex:1}}><Text style={styles.dateMonth}>{new Date(plannerDate+"T12:00:00").toLocaleDateString("en",{month:"long",year:"numeric"})}</Text><Text style={styles.dateWeek}>{new Date(plannerDate+"T12:00:00").toLocaleDateString("en",{weekday:"long",month:"long",day:"numeric"})}</Text></View><Pressable style={styles.dateAdjust} onPress={()=>setPlannerDate((old)=>{const d=new Date(old+"T12:00:00");d.setDate(d.getDate()+1);return d.toISOString().slice(0,10);})}><Text style={styles.dateAdjustText}>›</Text></Pressable><Pressable onPress={()=>setPlannerDate(todayISO)}><CalendarDays size={22} color={C.purple}/></Pressable></View>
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
      <View style={styles.topBar}><View style={styles.brandMark}><Clock3 size={17} color={C.greenDark}/></View><Text style={styles.brand}>timera</Text><View style={{flex:1}}/><Pressable style={styles.topAction} onPress={()=>Alert.alert("Timera settings","Settings and preferences are coming in the next build.")}><Settings2 size={19} color={C.ink}/></Pressable></View>
      <ScrollView contentContainerStyle={styles.scrollContent} showsVerticalScrollIndicator={false}>{renderScreen()}</ScrollView>
      <View style={styles.bottomNav}>{navItems.map(({key,icon:Icon})=>{const active=tab===key;return <Pressable key={key} onPress={()=>selectTab(key)} style={styles.navItem}><View style={[styles.navIconWrap,active&&styles.navIconActive]}><Icon size={20} color={active?C.greenDark:"#929D95"} strokeWidth={active?2.5:2}/></View><Text style={[styles.navLabel,active&&styles.navLabelActive]}>{key}</Text></Pressable>;})}</View>

      <Modal visible={taskModal} transparent animationType="slide" onRequestClose={()=>setTaskModal(false)}>
        <KeyboardAvoidingView behavior={Platform.OS==="ios"?"padding":undefined} style={styles.modalBackdrop}><View style={styles.modalSheet}><View style={styles.modalHandle}/><View style={styles.modalHeading}><Text style={styles.modalTitle}>New task</Text><Pressable onPress={()=>setTaskModal(false)}><X size={21} color={C.muted}/></Pressable></View><Text style={styles.inputLabel}>WHAT NEEDS TO GET DONE?</Text><TextInput value={taskTitle} onChangeText={setTaskTitle} placeholder="e.g. Prepare for tomorrow" placeholderTextColor="#A3ADA5" style={styles.textInput} autoFocus/><Pressable style={styles.modalPrimary} onPress={addTask}><Text style={styles.modalPrimaryText}>Add task</Text></Pressable></View></KeyboardAvoidingView>
      </Modal>
      <Modal visible={eventModal} transparent animationType="slide" onRequestClose={()=>setEventModal(false)}>
        <KeyboardAvoidingView behavior={Platform.OS==="ios"?"padding":undefined} style={styles.modalBackdrop}><ScrollView contentContainerStyle={styles.modalScroll} keyboardShouldPersistTaps="handled"><View style={styles.modalSheet}><View style={styles.modalHandle}/><View style={styles.modalHeading}><Text style={styles.modalTitle}>{editingEventId ? "Edit event" : "New event"}</Text><Pressable onPress={()=>setEventModal(false)}><X size={21} color={C.muted}/></Pressable></View><Text style={styles.inputLabel}>EVENT NAME</Text><TextInput value={eventTitle} onChangeText={setEventTitle} placeholder="e.g. Team meeting" placeholderTextColor="#A3ADA5" style={styles.textInput}/><Text style={[styles.inputLabel,{marginTop:16}]}>DATE · YYYY-MM-DD</Text><TextInput value={eventDate} onChangeText={setEventDate} placeholder="2026-12-03" placeholderTextColor="#A3ADA5" style={styles.textInput}/><View style={styles.eventTimeFields}><View style={{flex:1}}><Text style={styles.inputLabel}>START</Text><TextInput value={eventStart} onChangeText={setEventStart} placeholder="09:00" maxLength={5} keyboardType="numbers-and-punctuation" placeholderTextColor="#A3ADA5" style={styles.textInput}/></View><View style={{flex:1}}><Text style={styles.inputLabel}>END</Text><TextInput value={eventEnd} onChangeText={setEventEnd} placeholder="10:00" maxLength={5} keyboardType="numbers-and-punctuation" placeholderTextColor="#A3ADA5" style={styles.textInput}/></View></View><Text style={[styles.inputLabel,{marginTop:16}]}>CATEGORY</Text><View style={styles.categoryRow}>{EVENT_CATEGORIES.map((category)=><Pressable key={category} onPress={()=>setEventCategory(category)} style={[styles.categoryChip,eventCategory===category&&styles.categoryChipActive]}><Text style={[styles.categoryChipText,eventCategory===category&&styles.categoryChipTextActive]}>{category}</Text></Pressable>)}</View><Pressable style={styles.modalPrimary} onPress={saveEvent}><Text style={styles.modalPrimaryText}>{editingEventId ? "Save changes" : "Create event"}</Text></Pressable>{editingEventId ? <Pressable style={styles.deleteEventButton} onPress={deleteEvent}><Text style={styles.deleteEventText}>Delete event</Text></Pressable> : null}</View></ScrollView></KeyboardAvoidingView>
      </Modal>
      <Modal visible={alarmModal} transparent animationType="slide" onRequestClose={()=>setAlarmModal(false)}>
        <KeyboardAvoidingView behavior={Platform.OS==="ios"?"padding":undefined} style={styles.modalBackdrop}><View style={styles.modalSheet}><View style={styles.modalHandle}/><View style={styles.modalHeading}><Text style={styles.modalTitle}>Create an alarm</Text><Pressable onPress={()=>setAlarmModal(false)}><X size={21} color={C.muted}/></Pressable></View><Text style={styles.inputLabel}>ALARM NAME</Text><TextInput value={alarmLabel} onChangeText={setAlarmLabel} placeholder="e.g. Wake up" placeholderTextColor="#A3ADA5" style={styles.textInput}/><Text style={[styles.inputLabel,{marginTop:18}]}>TIME · 24-HOUR FORMAT</Text><TextInput value={alarmTime} onChangeText={setAlarmTime} placeholder="07:00" keyboardType="numbers-and-punctuation" maxLength={5} placeholderTextColor="#A3ADA5" style={[styles.textInput,styles.timeInput]}/><Text style={[styles.inputLabel,{marginTop:18}]}>REPEAT</Text><View style={styles.daysRow}>{WEEKDAYS.map((day)=><Pressable key={day.value} onPress={()=>setSelectedDays((old)=>old.includes(day.value)?old.filter((v)=>v!==day.value):[...old,day.value].sort())} style={[styles.dayChip,selectedDays.includes(day.value)&&styles.dayChipActive]}><Text style={[styles.dayChipText,selectedDays.includes(day.value)&&styles.dayChipTextActive]}>{day.label}</Text></Pressable>)}</View><Text style={styles.helperText}>{selectedDays.length ? "This alarm repeats on the selected days each week." : "No days selected: this alarm rings once at the next occurrence."}</Text><Pressable style={styles.modalPrimary} onPress={addAlarm}><Text style={styles.modalPrimaryText}>Save alarm</Text></Pressable></View></KeyboardAvoidingView>
      </Modal>
    </SafeAreaView>
  );
}

const styles=StyleSheet.create({
safe:{flex:1,backgroundColor:C.bg},topBar:{height:54,flexDirection:"row",alignItems:"center",paddingHorizontal:22,gap:9},brandMark:{width:30,height:30,borderRadius:10,backgroundColor:C.green,alignItems:"center",justifyContent:"center"},brand:{fontSize:21,fontWeight:"800",letterSpacing:-1.1,color:C.ink},topAction:{width:36,height:36,borderRadius:12,backgroundColor:"#ECEFEA",alignItems:"center",justifyContent:"center"},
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
modalBackdrop:{flex:1,justifyContent:"flex-end",backgroundColor:"rgba(15,25,19,0.42)"},modalSheet:{backgroundColor:C.surface,borderTopLeftRadius:25,borderTopRightRadius:25,paddingHorizontal:22,paddingTop:12,paddingBottom:Platform.OS==="android"?30:40},modalHandle:{width:38,height:4,borderRadius:3,backgroundColor:"#D9DFD9",alignSelf:"center",marginBottom:20},modalHeading:{flexDirection:"row",alignItems:"center",justifyContent:"space-between",marginBottom:22},modalTitle:{fontSize:20,fontWeight:"800",color:C.ink},inputLabel:{fontSize:9,fontWeight:"800",letterSpacing:1.1,color:C.muted,marginBottom:8},textInput:{height:51,borderRadius:13,borderWidth:1,borderColor:C.line,backgroundColor:"#FAFBF9",paddingHorizontal:14,fontSize:13,color:C.ink},timeInput:{fontSize:22,fontWeight:"800",letterSpacing:1},helperText:{fontSize:10,color:C.muted,lineHeight:15,marginTop:10},modalScroll:{flexGrow:1,justifyContent:"flex-end"},eventTimeFields:{flexDirection:"row",gap:10,marginTop:16},categoryRow:{flexDirection:"row",flexWrap:"wrap",gap:7},categoryChip:{paddingHorizontal:11,paddingVertical:9,borderRadius:18,backgroundColor:"#F0F2EF"},categoryChipActive:{backgroundColor:C.dark},categoryChipText:{fontSize:10,fontWeight:"700",color:C.muted},categoryChipTextActive:{color:C.green},deleteEventButton:{height:43,alignItems:"center",justifyContent:"center",marginTop:8},deleteEventText:{fontSize:11,fontWeight:"800",color:"#C05D52"},modalPrimary:{height:50,borderRadius:14,backgroundColor:C.green,alignItems:"center",justifyContent:"center",marginTop:22},modalPrimaryText:{fontSize:12,fontWeight:"800",color:C.dark},
});