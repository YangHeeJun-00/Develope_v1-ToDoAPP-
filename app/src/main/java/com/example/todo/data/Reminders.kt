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
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

/**
 * 리마인더: 설정 > 리마인더에서 정한 시각마다 매일 "오늘 남은 할 일" 알림을 보내요.
 * 시각마다 알람을 하나씩 걸고(요청 코드 = 하루 중 몇 분째), 울리면 다음 날 같은 시각으로 다시 걸어요.
 */
object Reminders {
    private const val CHANNEL = "todo_reminder"
    private const val EXTRA_MINUTE = "minute"
    private const val MINUTES_PER_DAY = 24 * 60

    /** 알림 id가 할 일 알람(할 일 id)과 겹치지 않게 음수로 */
    private fun notificationId(minute: Int) = -1 - minute

    private fun intent(context: Context, minute: Int) =
        Intent(context, ReminderReceiver::class.java).putExtra(EXTRA_MINUTE, minute)

    private fun pending(context: Context, minute: Int, flags: Int = PendingIntent.FLAG_UPDATE_CURRENT): PendingIntent? =
        PendingIntent.getBroadcast(context, minute, intent(context, minute), flags or PendingIntent.FLAG_IMMUTABLE)

    /** 이 시각의 다음 차례 (오늘 지났으면 내일) */
    private fun nextAt(minute: Int): Long {
        val now = LocalDateTime.now()
        var at = LocalDate.now().atTime(minute / 60, minute % 60)
        if (!at.isAfter(now)) at = at.plusDays(1)
        return at.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
    }

    private fun scheduleOne(context: Context, minute: Int) {
        val am = context.getSystemService(AlarmManager::class.java) ?: return
        val pi = pending(context, minute) ?: return
        val at = nextAt(minute)
        val exact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || am.canScheduleExactAlarms()
        if (exact) {
            am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
        } else {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
        }
    }

    /** 저장된 리마인더대로 켜진 시각의 알람을 (다시) 걸고, [removed] 시각(지우거나 끈 것)은 취소해요 */
    fun syncAll(context: Context, removed: Collection<Int> = emptyList()) {
        val am = context.getSystemService(AlarmManager::class.java) ?: return
        val on = SettingsStore.get(context).reminders.value.filter { it.enabled }.map { it.minute }.toSet()
        removed.filter { it !in on }.forEach { m ->
            pending(context, m, PendingIntent.FLAG_NO_CREATE)?.let {
                am.cancel(it)
                it.cancel()
            }
        }
        on.forEach { scheduleOne(context, it) }
    }

    /** 리마인더 목록을 바꿔 저장하고 알람도 맞춰요 */
    fun update(context: Context, list: List<Reminder>) {
        val store = SettingsStore.get(context)
        val before = store.reminders.value.map { it.minute }
        store.setReminders(list)
        syncAll(context, before)
    }

    private fun ensureChannel(context: Context) {
        val nm = context.getSystemService(NotificationManager::class.java) ?: return
        if (nm.getNotificationChannel(CHANNEL) == null) {
            nm.createNotificationChannel(
                NotificationChannel(CHANNEL, "리마인더", NotificationManager.IMPORTANCE_HIGH).apply {
                    description = "정해 둔 시각마다 오늘 남은 할 일을 알려 드려요"
                },
            )
        }
    }

    private suspend fun notify(context: Context, minute: Int) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, android.Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        ensureChannel(context)
        val today = LocalDate.now().toEpochDay()
        val db = TodoDatabase.get(context)
        // T.0.0.11: 경기 할 일은 '통계에 포함'을 켰을 때만 남은 할 일로 세요
        val skip = if (FootballPrefs.get(context).countInStats.value) emptySet() else db.matchDao().todoIds().toSet()
        val left = db.todoDao().getTodosByDate(today).first()
            .filter { !it.isDone && it.id !in skip }
            .sortedBy { it.position }
        val title = if (left.isEmpty()) "오늘 할 일을 모두 끝냈어요 🎉" else "오늘 남은 할 일 ${left.size}개"
        val text = if (left.isEmpty()) {
            "할 일을 확인해 보세요"
        } else {
            left.take(3).joinToString(" · ") { it.title } + if (left.size > 3) " 외 ${left.size - 3}개" else ""
        }
        val open = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val n = NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(android.R.drawable.ic_popup_reminder)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(left.joinToString("\n") { "· ${it.title}" }.ifEmpty { text }))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setContentIntent(open)
            .build()
        NotificationManagerCompat.from(context).notify(notificationId(minute), n)
    }

    /** 리마인더 시각이 되면 불리는 곳: 알림을 띄우고 내일 같은 시각으로 다시 걸어요 */
    class ReminderReceiver : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            val minute = intent.getIntExtra(EXTRA_MINUTE, -1)
            if (minute !in 0 until MINUTES_PER_DAY) return
            val still = SettingsStore.get(context).reminders.value.any { it.minute == minute && it.enabled }
            if (!still) return
            scheduleOne(context, minute)
            val result = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    notify(context, minute)
                    runCatching { Alarms.scheduleUpcoming(context) }
                } finally {
                    result.finish()
                }
            }
        }
    }
}
