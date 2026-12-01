package com.meditrack.app.ui.reminder

import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.View
import android.view.WindowManager
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.meditrack.app.MediTrackApp
import com.meditrack.app.R
import com.meditrack.app.databinding.ActivityReminderBinding
import com.meditrack.app.util.TimeUtils
import kotlinx.coroutines.launch
import java.time.LocalDate

class ReminderActivity : AppCompatActivity() {

    private lateinit var binding: ActivityReminderBinding
    private val app: MediTrackApp by lazy { application as MediTrackApp }
    private var logId: Long = -1L

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        binding = ActivityReminderBinding.inflate(layoutInflater)
        setContentView(binding.root)

        logId = intent.getLongExtra(EXTRA_LOG_ID, -1L)
        if (logId <= 0) {
            finish()
            return
        }

        val name = intent.getStringExtra(EXTRA_NAME).orEmpty()
        val dosage = intent.getStringExtra(EXTRA_DOSAGE).orEmpty()
        val doseQty = intent.getIntExtra(EXTRA_DOSE_QTY, 1)
        val timeMinutes = intent.getIntExtra(EXTRA_TIME_MINUTES, TimeUtils.nowMinutes())

        binding.tvTime.text = TimeUtils.fullTimeText(timeMinutes)
        binding.tvDate.text = TimeUtils.dateHeader(LocalDate.now())
        binding.tvMedicineName.text = name
        binding.tvDosage.text = dosage
        binding.tvDosage.visibility = if (dosage.isBlank()) View.GONE else View.VISIBLE
        binding.tvDoseDetail.text = if (doseQty == 1) {
            getString(R.string.reminder_take_dose, doseQty)
        } else {
            getString(R.string.reminder_take_doses, doseQty)
        }

        binding.btnClose.setOnClickListener { finish() }
        binding.btnTaken.setOnClickListener {
            performAction {
                app.repository.markTaken(logId)
                app.notificationHelper.cancelDose(logId)
            }
        }
        binding.btnSkip.setOnClickListener {
            performAction {
                app.repository.markSkipped(logId)
                app.notificationHelper.cancelDose(logId)
            }
        }
        binding.btnSnooze.setOnClickListener {
            performAction { app.repository.snooze(logId) }
        }
    }

    private fun performAction(block: suspend () -> Unit) {
        binding.btnTaken.isEnabled = false
        binding.btnSkip.isEnabled = false
        binding.btnSnooze.isEnabled = false
        lifecycleScope.launch {
            runCatching { block() }
            finish()
        }
    }

    companion object {
        private const val EXTRA_LOG_ID = "log_id"
        private const val EXTRA_NAME = "medicine_name"
        private const val EXTRA_DOSAGE = "dosage"
        private const val EXTRA_DOSE_QTY = "dose_qty"
        private const val EXTRA_TIME_MINUTES = "time_minutes"

        fun intent(
            context: Context,
            logId: Long,
            medicineName: String,
            dosage: String,
            doseQty: Int,
            timeMinutes: Int
        ): Intent = Intent(context, ReminderActivity::class.java).apply {
            putExtra(EXTRA_LOG_ID, logId)
            putExtra(EXTRA_NAME, medicineName)
            putExtra(EXTRA_DOSAGE, dosage)
            putExtra(EXTRA_DOSE_QTY, doseQty)
            putExtra(EXTRA_TIME_MINUTES, timeMinutes)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
    }
}
