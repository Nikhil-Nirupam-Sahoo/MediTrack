package com.meditrack.app.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.meditrack.app.MediTrackApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.LocalDate

class BootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext as MediTrackApp
        if (!app.session.isLoggedIn) return

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                app.repository.generateLogsForDate(LocalDate.now(), app.session.userId)
                app.repository.rescheduleAllAlarms()
            } finally {
                pendingResult.finish()
            }
        }
    }
}
