package com.meditrack.app.ui.schedule

import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.google.android.material.snackbar.Snackbar
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.timepicker.MaterialTimePicker
import com.google.android.material.timepicker.TimeFormat
import com.meditrack.app.MediTrackApp
import com.meditrack.app.R
import com.meditrack.app.data.Medicine
import com.meditrack.app.data.Schedule
import com.meditrack.app.databinding.ActivityAddScheduleBinding
import com.meditrack.app.util.TimeUtils
import kotlinx.coroutines.launch

class AddScheduleActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAddScheduleBinding
    private val app: MediTrackApp by lazy { application as MediTrackApp }

    private var medicines: List<Medicine> = emptyList()
    private var selectedMedicineId: Long = -1L
    private var selectedTimeMinutes: Int = 8 * 60
    private var editing: Schedule? = null
    private var requestedId: Long = -1L

    private val dayChips: List<Pair<Int, View>> by lazy {
        listOf(
            R.id.chipMon to binding.chipMon,
            R.id.chipTue to binding.chipTue,
            R.id.chipWed to binding.chipWed,
            R.id.chipThu to binding.chipThu,
            R.id.chipFri to binding.chipFri,
            R.id.chipSat to binding.chipSat,
            R.id.chipSun to binding.chipSun
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAddScheduleBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.toolbar.setNavigationOnClickListener { finish() }
        requestedId = intent.getLongExtra(EXTRA_SCHEDULE_ID, -1L)

        binding.etDoseQty.setText("1")
        setDays(0b1111111)
        updateTimeLabel()
        binding.cardTime.setOnClickListener { showTimePicker() }
        binding.btnEveryDay.setOnClickListener { setDays(0b1111111) }
        binding.btnWeekdays.setOnClickListener { setDays(0b0011111) }
        binding.btnSave.setOnClickListener { save() }

        lifecycleScope.launch {
            medicines = app.repository.getMedicines()
            if (medicines.isEmpty()) {
                Toast.makeText(
                    this@AddScheduleActivity,
                    R.string.no_medicines_for_schedule,
                    Toast.LENGTH_LONG
                ).show()
                finish()
                return@launch
            }
            setupMedicineDropdown()
            if (requestedId > 0) {
                loadSchedule(requestedId)
            }
        }
    }

    private fun setupMedicineDropdown() {
        val labels = medicines.map { medicine ->
            if (medicine.dosage.isBlank()) medicine.name
            else "${medicine.name}  ·  ${medicine.dosage}"
        }
        val adapter = ArrayAdapter(this, android.R.layout.simple_list_item_1, labels)
        binding.etMedicine.setAdapter(adapter)
        binding.etMedicine.setOnClickListener { showMedicinePicker() }
        binding.etMedicine.setOnTouchListener { view, event ->
            if (event.actionMasked == android.view.MotionEvent.ACTION_UP) {
                view.performClick()
            }
            true
        }
        binding.etMedicine.setOnItemClickListener { _, _, position, _ ->
            selectMedicine(position)
        }
    }

    private fun showMedicinePicker() {
        if (medicines.isEmpty()) return
        val labels = medicines.map { medicine ->
            if (medicine.dosage.isBlank()) medicine.name
            else "${medicine.name}  ·  ${medicine.dosage}"
        }.toTypedArray()
        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.select_medicine)
            .setItems(labels) { _, which -> selectMedicine(which) }
            .show()
    }

    private fun selectMedicine(position: Int) {
        val medicine = medicines.getOrNull(position) ?: return
        selectedMedicineId = medicine.id
        binding.etMedicine.setText(medicine.name, false)
        binding.tilMedicine.error = null
    }

    private suspend fun loadSchedule(scheduleId: Long) {
        val item = app.repository.findScheduleWithMedicine(scheduleId) ?: return
        editing = item.schedule
        binding.toolbar.title = getString(R.string.edit_schedule)

        selectedMedicineId = item.medicine.id
        binding.etMedicine.setText(item.medicine.name, false)
        selectedTimeMinutes = item.schedule.timeMinutes
        updateTimeLabel()
        binding.etDoseQty.setText(item.schedule.doseQty.toString())
        setDays(item.schedule.daysMask)
    }

    private fun setDays(mask: Int) {
        dayChips.forEach { (id, chip) ->
            val bit = chipBit(id)
            val selected = (mask and bit) != 0
            when (chip) {
                is com.google.android.material.chip.Chip -> chip.isChecked = selected
                else -> chip.isSelected = selected
            }
        }
    }

    private fun chipBit(chipId: Int): Int = when (chipId) {
        R.id.chipMon -> 0b0000001
        R.id.chipTue -> 0b0000010
        R.id.chipWed -> 0b0000100
        R.id.chipThu -> 0b0001000
        R.id.chipFri -> 0b0010000
        R.id.chipSat -> 0b0100000
        R.id.chipSun -> 0b1000000
        else -> 0
    }

    private fun selectedMask(): Int {
        var mask = 0
        dayChips.forEach { (id, chip) ->
            val checked = (chip as com.google.android.material.chip.Chip).isChecked
            if (checked) mask = mask or chipBit(id)
        }
        return mask
    }

    private fun showTimePicker() {
        val picker = MaterialTimePicker.Builder()
            .setTimeFormat(TimeFormat.CLOCK_12H)
            .setHour(selectedTimeMinutes / 60)
            .setMinute(selectedTimeMinutes % 60)
            .setTitleText(getString(R.string.dose_time))
            .build()
        picker.addOnPositiveButtonClickListener {
            selectedTimeMinutes = picker.hour * 60 + picker.minute
            updateTimeLabel()
        }
        picker.show(supportFragmentManager, "dose_time")
    }

    private fun updateTimeLabel() {
        binding.tvPickTime.text = TimeUtils.fullTimeText(selectedTimeMinutes)
    }

    private fun save() {
        if (requestedId > 0 && editing == null) return

        val typed = binding.etMedicine.text?.toString()?.trim().orEmpty()
        if (selectedMedicineId <= 0) {
            val byName = medicines.firstOrNull { it.name.equals(typed, ignoreCase = true) }
            selectedMedicineId = byName?.id ?: -1L
        }
        if (selectedMedicineId <= 0) {
            binding.tilMedicine.error = getString(R.string.error_required)
            return
        }
        binding.tilMedicine.error = null

        val mask = selectedMask()
        if (mask == 0) {
            Snackbar.make(binding.root, getString(R.string.days_error), Snackbar.LENGTH_SHORT).show()
            return
        }

        val qty = binding.etDoseQty.text?.toString()?.trim()?.toIntOrNull()
        if (qty == null || qty < 1) {
            binding.tilDoseQty.error = getString(R.string.error_number)
            return
        }
        binding.tilDoseQty.error = null

        binding.btnSave.isEnabled = false
        lifecycleScope.launch {
            val existing = editing
            if (existing != null) {
                app.repository.updateSchedule(
                    existing.copy(
                        medicineId = selectedMedicineId,
                        timeMinutes = selectedTimeMinutes,
                        daysMask = mask,
                        doseQty = qty
                    )
                )
            } else {
                app.repository.addSchedule(
                    medicineId = selectedMedicineId,
                    timeMinutes = selectedTimeMinutes,
                    daysMask = mask,
                    doseQty = qty
                )
            }
            Toast.makeText(
                this@AddScheduleActivity,
                R.string.schedule_saved,
                Toast.LENGTH_SHORT
            ).show()
            finish()
        }
    }

    companion object {
        const val EXTRA_SCHEDULE_ID = "schedule_id"
    }
}
