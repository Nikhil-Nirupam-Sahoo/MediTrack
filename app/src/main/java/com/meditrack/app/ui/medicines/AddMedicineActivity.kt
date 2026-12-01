package com.meditrack.app.ui.medicines

import android.os.Bundle
import android.view.inputmethod.InputMethodManager
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.getSystemService
import androidx.core.widget.doAfterTextChanged
import androidx.lifecycle.lifecycleScope
import com.meditrack.app.MediTrackApp
import com.meditrack.app.R
import com.meditrack.app.data.Medicine
import com.meditrack.app.data.MedicineCatalog
import com.meditrack.app.databinding.ActivityAddMedicineBinding
import kotlinx.coroutines.launch

class AddMedicineActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAddMedicineBinding
    private val app: MediTrackApp by lazy { application as MediTrackApp }
    private var editing: Medicine? = null
    private var requestedId: Long = -1L
    private var autoFilledRemaining: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAddMedicineBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.toolbar.setNavigationOnClickListener { finish() }
        requestedId = intent.getLongExtra(EXTRA_MEDICINE_ID, -1L)

        binding.etName.setAdapter(
            ArrayAdapter(
                this,
                android.R.layout.simple_dropdown_item_1line,
                MedicineCatalog.suggestionLabels()
            )
        )
        binding.etName.threshold = 1

        if (requestedId > 0) {
            binding.toolbar.title = getString(R.string.edit_medicine)
            binding.btnSave.isEnabled = false
            lifecycleScope.launch {
                val medicine = app.repository.getMedicine(requestedId)
                if (medicine != null) {
                    editing = medicine
                    populate(medicine)
                }
                binding.btnSave.isEnabled = true
            }
        } else {
            binding.etThreshold.setText("5")
        }

        binding.etTotal.doAfterTextChanged { text ->
            val value = text?.toString().orEmpty()
            if (editing == null) {
                val currentRemaining = binding.etRemaining.text?.toString().orEmpty()
                if (currentRemaining.isEmpty() || currentRemaining == autoFilledRemaining) {
                    autoFilledRemaining = value
                    binding.etRemaining.setText(value)
                }
            }
        }

        binding.btnSave.setOnClickListener { save() }
    }

    private fun populate(medicine: Medicine) {
        binding.etName.setText(medicine.name)
        binding.etDosage.setText(medicine.dosage)
        binding.etTotal.setText(medicine.totalStock.toString())
        binding.etRemaining.setText(medicine.remainingStock.toString())
        binding.etThreshold.setText(medicine.lowStockThreshold.toString())
        binding.etNotes.setText(medicine.notes)
    }

    private fun save() {
        val name = binding.etName.text?.toString()?.trim().orEmpty()
        if (name.isEmpty()) {
            binding.tilName.error = getString(R.string.error_required)
            return
        }
        binding.tilName.error = null

        val total = binding.etTotal.text?.toString()?.trim()?.toIntOrNull()
        val remaining = binding.etRemaining.text?.toString()?.trim()?.toIntOrNull()
        val threshold = binding.etThreshold.text?.toString()?.trim()?.toIntOrNull()

        if (total == null || total < 0) {
            binding.tilTotal.error = getString(R.string.error_number)
            return
        }
        binding.tilTotal.error = null
        val remainingValue = remaining ?: total
        if (remainingValue < 0 || remainingValue > total) {
            binding.tilRemaining.error = getString(R.string.error_stock_remaining)
            return
        }
        binding.tilRemaining.error = null
        if (threshold == null || threshold < 0) {
            binding.tilThreshold.error = getString(R.string.error_number)
            return
        }
        binding.tilThreshold.error = null

        if (requestedId > 0 && editing == null) return

        val dosage = binding.etDosage.text?.toString()?.trim().orEmpty()
        val notes = binding.etNotes.text?.toString()?.trim().orEmpty()
        binding.btnSave.isEnabled = false

        lifecycleScope.launch {
            val existing = editing
            if (existing != null) {
                app.repository.updateMedicine(
                    existing.copy(
                        name = name,
                        dosage = dosage,
                        totalStock = total,
                        remainingStock = remainingValue,
                        lowStockThreshold = threshold,
                        notes = notes
                    )
                )
            } else {
                app.repository.addMedicine(
                    name = name,
                    dosage = dosage,
                    totalStock = total,
                    remainingStock = remainingValue,
                    lowStockThreshold = threshold,
                    notes = notes
                )
            }
            Toast.makeText(this@AddMedicineActivity, R.string.medicine_saved, Toast.LENGTH_SHORT).show()
            finish()
        }
    }

    private fun hideKeyboard() {
        getSystemService<InputMethodManager>()?.hideSoftInputFromWindow(
            binding.root.windowToken,
            0
        )
    }

    override fun onDestroy() {
        super.onDestroy()
        if (::binding.isInitialized) hideKeyboard()
    }

    companion object {
        const val EXTRA_MEDICINE_ID = "medicine_id"
    }
}
