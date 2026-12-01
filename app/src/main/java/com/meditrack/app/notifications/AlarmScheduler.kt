package com.meditrack.app.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.meditrack.app.data.Schedule
import com.meditrack.app.util.TimeUtils
import java.time.ZonedDateTime

class AlarmScheduler(private val context: Context) {

    private val alarmManager = context.getSystemService(AlarmManager::class.java)

    fun scheduleNext(schedule: Schedule) {
        if (!schedule.enabled || schedule.daysMask == 0) return
        val triggerAt = TimeUtils.nextTrigger(schedule).toInstant().toEpochMilli()
        val pendingIntent = scheduleIntent(schedule.id)
        setAlarm(triggerAt, pendingIntent)
    }

    fun scheduleSnooze(logId: Long) {
        val triggerAt = System.currentTimeMillis() + SNOOZE_MILLIS
        val intent = Intent(context, DoseAlarmReceiver::class.java).apply {
            action = DoseAlarmReceiver.ACTION_SNOOZE
            putExtra(DoseAlarmReceiver.EXTRA_LOG_ID, logId)
            putExtra(DoseAlarmReceiver.EXTRA_TRIGGER_AT, triggerAt)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            snoozeRequestCode(logId),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        setAlarm(triggerAt, pendingIntent)
    }

    fun cancel(scheduleId: Long) {
        alarmManager.cancel(scheduleIntent(scheduleId))
    }

    fun cancelAll(schedules: List<Schedule>) {
        schedules.forEach { cancel(it.id) }
    }

    private fun scheduleIntent(scheduleId: Long): PendingIntent {
        val intent = Intent(context, DoseAlarmReceiver::class.java).apply {
            putExtra(DoseAlarmReceiver.EXTRA_SCHEDULE_ID, scheduleId)
        }
        return PendingIntent.getBroadcast(
            context,
            (scheduleId % 500_000L).toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun setAlarm(triggerAtMillis: Long, pendingIntent: PendingIntent) {
        try {
            if (canScheduleExact()) {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent
                )
            } else {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent
                )
            }
        } catch (_: SecurityException) {
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAtMillis,
                pendingIntent
            )
        }
    }

    fun canScheduleExact(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager.canScheduleExactAlarms()

    companion object {
        private const val SNOOZE_MILLIS = 10 * 60 * 1000L

        private fun snoozeRequestCode(logId: Long): Int =
            800_000 + (logId % 200_000L).toInt()
    }
}
