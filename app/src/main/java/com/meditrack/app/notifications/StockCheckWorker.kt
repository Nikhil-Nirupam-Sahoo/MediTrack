package com.meditrack.app.notifications

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.meditrack.app.MediTrackApp
import java.time.LocalDate

class StockCheckWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext as MediTrackApp
        if (!app.session.isLoggedIn || !app.session.notificationsEnabled) return Result.success()

        val today = LocalDate.now().toString()
        val medicines = app.repository.getMedicines()
        medicines.filter { it.remainingStock <= it.lowStockThreshold }
            .forEach { medicine ->
                if (app.session.lastStockAlertDate(medicine.id) != today) {
                    app.notificationHelper.showStockAlert(medicine)
                    app.session.setLastStockAlertDate(medicine.id, today)
                }
            }
        return Result.success()
    }

    companion object {
        const val UNIQUE_NAME = "daily_stock_check"
    }
}
