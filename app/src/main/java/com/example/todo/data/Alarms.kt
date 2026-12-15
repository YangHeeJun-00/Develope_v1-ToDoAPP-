package com.example.todo.data

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.todo.MainActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.ZoneId

/** 할 일 알람: 할 일의 날짜 + 알람 시각에 알림을 띄웁니다. */
object Alarms {
    private const val CHANNEL = "todo_alarm"
    private const val EXTRA_ID = "todoId"

    private fun pending(context: Context, todoId: Long): PendingIntent {
        val intent = Intent(context, AlarmReceiver::class.java).putExtra(EXTRA_ID, todoId)
        return PendingIntent.getBroadcast(
            context,
            todoId.toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    fun triggerAt(todo: Todo): Long? {
        val minute = todo.alarmMinute ?: return null
        return LocalDate.ofEpochDay(todo.date)
            .atTime(minute / 60, minute % 60)
            .atZone(ZoneId.systemDefault())
            .toInstant()
            .toEpochMilli()
    }

    /** 할 일의 알람을 (다시) 겁니다. 알람이 없거나 이미 지난 시각이면 취소만 해요. */
    fun schedule(context: Context, todo: Todo) {
        val am = context.getSystemService(AlarmManager::class.java) ?: return
        val pi = pending(context, todo.id)
        am.cancel(pi)
        val at = triggerAt(todo) ?: return
        if (todo.isDone || at <= System.currentTimeMillis()) return
        val exact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || am.canScheduleExactAlarms()
        if (exact) {
            am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
        } else {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
        }
    }

    fun cancel(context: Context, todoId: Long) {
        context.getSystemService(AlarmManager::class.java)?.cancel(pending(context, todoId))
    }

    fun ensureChannel(context: Context) {
        val nm = context.getSystemService(NotificationManager::class.java) ?: return
        if (nm.getNotificationChannel(CHANNEL) == null) {
            nm.createNotificationChannel(
                NotificationChannel(CHANNEL, "할 일 알람", NotificationManager.IMPORTANCE_HIGH).apply {
                    description = "할 일에 맞춰 둔 시각에 알려 드려요"
                },
            )
        }
    }

    fun notify(context: Context, todo: Todo) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, android.Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        ensureChannel(context)
        val open = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val n = NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle(todo.title)
            .setContentText("${todo.alarmText()} · 할 일 시간이에요")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setContentIntent(open)
            .build()
        NotificationManagerCompat.from(context).notify(todo.id.toInt(), n)
    }

    /** 알람 시각이 되면 불리는 곳 */
    class AlarmReceiver : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            val id = intent.getLongExtra(EXTRA_ID, -1)
            if (id < 0) return
            val result = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val todo = TodoDatabase.get(context).todoDao().getTodo(id)
                    if (todo != null && !todo.isDone && todo.alarmMinute != null) notify(context, todo)
                } finally {
                    result.finish()
                }
            }
        }
    }

    /** 폰을 다시 켜면 알람이 지워지므로 다시 걸어 둡니다. */
    class BootReceiver : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
            Reminders.syncAll(context)
            val result = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val today = LocalDate.now().toEpochDay()
                    TodoDatabase.get(context).todoDao().getTodosWithAlarm(today).forEach { schedule(context, it) }
                } finally {
                    result.finish()
                }
            }
        }
    }
}
