package com.meditrack.app

import android.app.Application
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.meditrack.app.data.AppDatabase
import com.meditrack.app.data.AppRepository
import com.meditrack.app.data.SessionManager
import com.meditrack.app.notifications.AlarmScheduler
import com.meditrack.app.notifications.NotificationHelper
import com.meditrack.app.notifications.StockCheckWorker
import com.meditrack.app.util.ThemeManager
import java.util.concurrent.TimeUnit

class MediTrackApp : Application() {

    lateinit var session: SessionManager
        private set
    lateinit var notificationHelper: NotificationHelper
        private set
    lateinit var alarmScheduler: AlarmScheduler
        private set
    lateinit var repository: AppRepository
        private set

    override fun onCreate() {
        super.onCreate()
        ThemeManager.applySaved(this)
        session = SessionManager(this)
        notificationHelper = NotificationHelper(this)
        notificationHelper.createChannels()
        alarmScheduler = AlarmScheduler(this)
        repository = AppRepository(
            AppDatabase.build(this),
            session,
            notificationHelper,
            alarmScheduler
        )
        scheduleStockWork()
    }

    private fun scheduleStockWork() {
        val request = PeriodicWorkRequestBuilder<StockCheckWorker>(1, TimeUnit.DAYS)
            .setInitialDelay(6, TimeUnit.HOURS)
            .build()
        WorkManager.getInstance(this).enqueueUniquePeriodicWork(
            StockCheckWorker.UNIQUE_NAME,
            ExistingPeriodicWorkPolicy.KEEP,
            request
        )
    }
}
