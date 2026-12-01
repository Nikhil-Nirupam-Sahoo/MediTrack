package com.meditrack.app.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.meditrack.app.MediTrackApp
import com.meditrack.app.util.TimeUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.LocalDate

class DoseAlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext as MediTrackApp
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                if (intent.action == ACTION_SNOOZE) {
                    val logId = intent.getLongExtra(EXTRA_LOG_ID, -1L)
                    val item = app.repository.findLog(logId)
                    if (item != null &&
                        item.log.status == com.meditrack.app.data.DoseStatus.PENDING &&
                        app.session.notificationsEnabled
                    ) {
                        app.notificationHelper.showDoseReminder(item)
                    }
                } else {
                    val scheduleId = intent.getLongExtra(EXTRA_SCHEDULE_ID, -1L)
                    handleScheduledDose(app, scheduleId)
                }
            } catch (_: Exception) {
                // A reminder should never crash the app.
            } finally {
                pendingResult.finish()
            }
        }
    }

    private suspend fun handleScheduledDose(app: MediTrackApp, scheduleId: Long) {
        if (scheduleId <= 0) return
        val item = app.repository.findScheduleWithMedicine(scheduleId) ?: return
        val schedule = item.schedule
        if (!schedule.enabled) return
        if (!app.session.isLoggedIn || item.medicine.userId != app.session.userId) return

        val today = LocalDate.now()
        if ((schedule.daysMask and TimeUtils.dayBit(today.dayOfWeek)) == 0) {
            app.alarmScheduler.scheduleNext(schedule)
            return
        }

        app.repository.generateLogsForDate(today, app.session.userId)
        val log = app.repository.findLogForSchedule(scheduleId, today)
        if (log != null && log.status == com.meditrack.app.data.DoseStatus.PENDING) {
            val full = app.repository.findLog(log.id)
            if (full != null && app.session.notificationsEnabled) {
                app.notificationHelper.showDoseReminder(full)
            }
        }
        app.alarmScheduler.scheduleNext(schedule)
    }

    companion object {
        const val ACTION_SNOOZE = "com.meditrack.app.action.SNOOZE"
        const val EXTRA_SCHEDULE_ID = "schedule_id"
        const val EXTRA_LOG_ID = "log_id"
        const val EXTRA_TRIGGER_AT = "trigger_at"
    }
}
