package com.meditrack.app.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.meditrack.app.MediTrackApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class NotificationActionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext as MediTrackApp
        val logId = intent.getLongExtra(EXTRA_LOG_ID, -1L)
        if (logId <= 0) return

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                when (intent.action) {
                    ACTION_TAKEN -> {
                        app.repository.markTaken(logId)
                        app.notificationHelper.cancelDose(logId)
                    }
                    ACTION_SKIP -> {
                        app.repository.markSkipped(logId)
                        app.notificationHelper.cancelDose(logId)
                    }
                    ACTION_SNOOZE -> {
                        app.repository.snooze(logId)
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val ACTION_TAKEN = "com.meditrack.app.action.TAKEN"
        const val ACTION_SKIP = "com.meditrack.app.action.SKIP"
        const val ACTION_SNOOZE = "com.meditrack.app.action.SNOOZE_FROM_NOTIFICATION"
        const val EXTRA_LOG_ID = "log_id"
    }
}
