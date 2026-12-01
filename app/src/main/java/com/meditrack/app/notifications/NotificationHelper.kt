package com.meditrack.app.notifications

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.meditrack.app.R
import com.meditrack.app.data.DoseLogWithMedicine
import com.meditrack.app.data.Medicine
import com.meditrack.app.ui.MainActivity
import com.meditrack.app.ui.medicines.AddMedicineActivity
import com.meditrack.app.ui.reminder.ReminderActivity
import com.meditrack.app.util.TimeUtils

class NotificationHelper(private val context: Context) {

    private val manager = NotificationManagerCompat.from(context)

    fun createChannels() {
        val doseChannel = NotificationChannel(
            CHANNEL_DOSES,
            context.getString(R.string.dose_channel_name),
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = context.getString(R.string.dose_channel_desc)
            enableVibration(true)
            vibrationPattern = longArrayOf(0, 250, 200, 250)
            lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
            setShowBadge(true)
        }
        val stockChannel = NotificationChannel(
            CHANNEL_STOCK,
            context.getString(R.string.stock_channel_name),
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = context.getString(R.string.stock_channel_desc)
            setShowBadge(true)
        }
        val systemManager = context.getSystemService(NotificationManager::class.java)
        systemManager.createNotificationChannel(doseChannel)
        systemManager.createNotificationChannel(stockChannel)
    }

    fun canPostNotifications(): Boolean {
        val permissionOk = Build.VERSION.SDK_INT < 33 ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
        return permissionOk && manager.areNotificationsEnabled()
    }

    // Permission is checked by canPostNotifications() above and notify() is additionally
    // wrapped in runCatching, which lint's MissingPermission check cannot follow.
    @SuppressLint("MissingPermission")
    fun showDoseReminder(item: DoseLogWithMedicine) {
        if (!canPostNotifications()) return
        val log = item.log
        val medicine = item.medicine
        val doseLabel = if (log.doseQty == 1) {
            context.getString(R.string.reminder_dose_detail, medicine.name, log.doseQty)
        } else {
            context.getString(R.string.reminder_dose_detail_plural, medicine.name, log.doseQty)
        }
        val detail = buildString {
            append(doseLabel)
            if (medicine.dosage.isNotBlank()) append(" · ").append(medicine.dosage)
            append(" · ").append(TimeUtils.fullTimeText(log.timeMinutes))
        }

        val contentIntent = PendingIntent.getActivity(
            context,
            log.id.toInt(),
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val fullScreenIntent = PendingIntent.getActivity(
            context,
            (log.id + 10_000).toInt(),
            ReminderActivity.intent(
                context,
                log.id,
                medicine.name,
                medicine.dosage,
                log.doseQty,
                log.timeMinutes
            ),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(context, CHANNEL_DOSES)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(medicine.name)
            .setContentText(detail)
            .setStyle(NotificationCompat.BigTextStyle().bigText(
                "$detail\n\n${context.getString(R.string.reminder_note)}"
            ))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setColor(ContextCompat.getColor(context, R.color.primary))
            .setAutoCancel(false)
            .setOngoing(true)
            .setContentIntent(contentIntent)
            .addAction(
                R.drawable.ic_check,
                context.getString(R.string.notification_taken),
                actionIntent(log.id, NotificationActionReceiver.ACTION_TAKEN, 1)
            )
            .addAction(
                R.drawable.ic_close,
                context.getString(R.string.notification_skip),
                actionIntent(log.id, NotificationActionReceiver.ACTION_SKIP, 2)
            )
            .addAction(
                R.drawable.ic_clock,
                context.getString(R.string.notification_snooze),
                actionIntent(log.id, NotificationActionReceiver.ACTION_SNOOZE, 3)
            )

        if (canUseFullScreenIntent()) {
            builder.setFullScreenIntent(fullScreenIntent, true)
        }

        runCatching { manager.notify(doseNotificationId(log.id), builder.build()) }
    }

    @SuppressLint("MissingPermission")
    fun showStockAlert(medicine: Medicine) {
        if (!canPostNotifications()) return
        val intent = Intent(context, AddMedicineActivity::class.java).apply {
            putExtra(AddMedicineActivity.EXTRA_MEDICINE_ID, medicine.id)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentIntent = PendingIntent.getActivity(
            context,
            (medicine.id + 20_000).toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_STOCK)
            .setSmallIcon(R.drawable.ic_stock)
            .setContentTitle(context.getString(R.string.stock_notification_title))
            .setContentText(
                context.getString(
                    R.string.stock_notification_text,
                    medicine.name,
                    medicine.remainingStock
                )
            )
            .setStyle(
                NotificationCompat.BigTextStyle().bigText(
                    context.getString(
                        R.string.stock_notification_text,
                        medicine.name,
                        medicine.remainingStock
                    )
                )
            )
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setColor(ContextCompat.getColor(context, R.color.warning))
            .setAutoCancel(true)
            .setContentIntent(contentIntent)
            .build()
        runCatching { manager.notify(stockNotificationId(medicine.id), notification) }
    }

    fun cancelDose(logId: Long) {
        manager.cancel(doseNotificationId(logId))
    }

    fun cancelStock(medicineId: Long) {
        manager.cancel(stockNotificationId(medicineId))
    }

    fun cancelAll() {
        manager.cancelAll()
    }

    private fun actionIntent(logId: Long, action: String, offset: Int): PendingIntent {
        val intent = Intent(context, NotificationActionReceiver::class.java).apply {
            this.action = action
            putExtra(NotificationActionReceiver.EXTRA_LOG_ID, logId)
        }
        val requestCode = ((logId % 100_000L).toInt() * 10) + offset
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun canUseFullScreenIntent(): Boolean {
        if (Build.VERSION.SDK_INT < 34) return true
        return runCatching {
            context.getSystemService(NotificationManager::class.java).canUseFullScreenIntent()
        }.getOrDefault(false)
    }

    companion object {
        const val CHANNEL_DOSES = "dose_reminders_v2"
        const val CHANNEL_STOCK = "stock_alerts_v2"

        fun doseNotificationId(logId: Long): Int = 1_000 + (logId % 100_000L).toInt()
        fun stockNotificationId(medicineId: Long): Int = 300_000 + (medicineId % 100_000L).toInt()
    }
}
