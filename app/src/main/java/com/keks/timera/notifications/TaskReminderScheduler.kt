package com.keks.timera.notifications

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.keks.timera.MainActivity
import org.json.JSONArray

object TaskReminderScheduler {
    const val EXTRA_TASK_ID = "task_reminder_id"
    const val EXTRA_TASK_TITLE = "task_reminder_title"
    private const val CHANNEL_ID = "task_reminders"

    fun schedule(context: Context, taskId: Long, title: String, reminderAtMillis: Long) {
        if (reminderAtMillis <= System.currentTimeMillis()) return
        val alarm = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        alarm.setAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            reminderAtMillis,
            pendingIntent(context, taskId, title)
        )
    }

    fun cancel(context: Context, taskId: Long) {
        val alarm = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        alarm.cancel(pendingIntent(context, taskId, ""))
        NotificationManagerCompat.from(context).cancel(notificationId(taskId))
    }

    fun rescheduleSavedTasks(context: Context) {
        val raw = context.getSharedPreferences("timera_local", Context.MODE_PRIVATE)
            .getString("tasks", null) ?: return
        runCatching {
            val tasks = JSONArray(raw)
            for (index in 0 until tasks.length()) {
                val task = tasks.getJSONObject(index)
                if (task.optBoolean("done")) continue
                val id = task.optLong("id")
                val title = task.optString("title", "Your task")
                val reminder = task.optLong("reminderAtMillis", 0L)
                if (id > 0L && reminder > System.currentTimeMillis()) {
                    schedule(context, id, title, reminder)
                }
            }
        }
    }

    private fun pendingIntent(context: Context, taskId: Long, title: String): PendingIntent {
        val intent = Intent(context, TaskReminderReceiver::class.java)
            .putExtra(EXTRA_TASK_ID, taskId)
            .putExtra(EXTRA_TASK_TITLE, title)
        return PendingIntent.getBroadcast(
            context,
            taskId.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    internal fun showReminder(context: Context, taskId: Long, title: String) {
        createChannel(context)
        if (Build.VERSION.SDK_INT >= 33 &&
            context.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) !=
            android.content.pm.PackageManager.PERMISSION_GRANTED
        ) return

        val openApp = PendingIntent.getActivity(
            context,
            notificationId(taskId),
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(com.keks.timera.R.drawable.timera_notification)
            .setContentTitle("Task reminder")
            .setContentText(title)
            .setStyle(NotificationCompat.BigTextStyle().bigText("It's time for: $title"))
            .setContentIntent(openApp)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()
        try {
            NotificationManagerCompat.from(context).notify(notificationId(taskId), notification)
        } catch (_: SecurityException) {
            // Permission can be revoked between checking and posting.
        }
    }

    private fun notificationId(taskId: Long): Int = taskId.hashCode() xor 0x5A17

    private fun createChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Task reminders",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply { description = "Reminders for tasks in your Timera planner" }
            context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
    }
}

class TaskReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        TaskReminderScheduler.showReminder(
            context,
            intent.getLongExtra(TaskReminderScheduler.EXTRA_TASK_ID, 0L),
            intent.getStringExtra(TaskReminderScheduler.EXTRA_TASK_TITLE) ?: "Your task"
        )
    }
}
