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

object FocusNotificationScheduler {
    const val EXTRA_IS_BREAK = "focus_is_break"
    private const val REQUEST_CODE = 4101
    private const val NOTIFICATION_ID = 4101
    private const val CHANNEL_ID = "focus_sessions"

    fun schedule(context: Context, deadlineMillis: Long, isBreak: Boolean) {
        if (deadlineMillis <= System.currentTimeMillis()) return
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pendingIntent = alarmPendingIntent(context, isBreak)
        alarmManager.setAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            deadlineMillis,
            pendingIntent
        )
    }

    fun rescheduleSavedTimer(context: Context) {
        val prefs = context.getSharedPreferences("timera_local", Context.MODE_PRIVATE)
        if (!prefs.getBoolean("focus_running", false)) return
        val deadline = prefs.getLong("focus_deadline_at", 0L)
        if (deadline <= 0L) return
        val isBreak = prefs.getBoolean("focus_is_break", false)
        if (deadline <= System.currentTimeMillis()) {
            showCompletionNotification(context, isBreak)
        } else {
            schedule(context, deadline, isBreak)
        }
    }

    fun cancelScheduled(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        alarmManager.cancel(alarmPendingIntent(context, false))
        alarmManager.cancel(alarmPendingIntent(context, true))
    }

    fun cancel(context: Context) {
        cancelScheduled(context)
        NotificationManagerCompat.from(context).cancel(NOTIFICATION_ID)
    }

    private fun alarmPendingIntent(context: Context, isBreak: Boolean): PendingIntent {
        val intent = Intent(context, FocusNotificationReceiver::class.java)
            .putExtra(EXTRA_IS_BREAK, isBreak)
        return PendingIntent.getBroadcast(
            context,
            if (isBreak) REQUEST_CODE + 1 else REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    internal fun showCompletionNotification(context: Context, isBreak: Boolean) {
        createChannel(context)
        val openAppIntent = PendingIntent.getActivity(
            context,
            NOTIFICATION_ID,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val title = if (isBreak) "Break complete" else "Focus session complete"
        val message = if (isBreak) {
            "Your break is over. Ready for another session?"
        } else {
            "Great work. Take a short break before your next session."
        }
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(com.keks.timera.R.drawable.timera_notification)
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setContentIntent(openAppIntent)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()
        if (Build.VERSION.SDK_INT < 33 ||
            context.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) ==
            android.content.pm.PackageManager.PERMISSION_GRANTED
        ) {
            try {
                NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
            } catch (_: SecurityException) {
                // Notification access may be revoked between the permission check and delivery.
            }
        }
    }

    private fun createChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Focus sessions",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Alerts when a focus session or break finishes"
            }
            context.getSystemService(NotificationManager::class.java)
                .createNotificationChannel(channel)
        }
    }
}

class FocusNotificationReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        FocusNotificationScheduler.showCompletionNotification(
            context,
            intent.getBooleanExtra(FocusNotificationScheduler.EXTRA_IS_BREAK, false)
        )
    }
}
