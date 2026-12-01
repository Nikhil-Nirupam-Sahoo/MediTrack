package com.meditrack.app.ui.medicines

import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import com.meditrack.app.R
import com.meditrack.app.data.Medicine
import com.meditrack.app.data.ScheduleWithMedicine
import com.meditrack.app.databinding.FragmentMedicinesBinding
import com.meditrack.app.ui.common.MainViewModel
import com.meditrack.app.util.TimeUtils
import kotlinx.coroutines.launch

class MedicinesFragment : Fragment(R.layout.fragment_medicines) {

    private var _binding: FragmentMedicinesBinding? = null
    private val binding get() = _binding!!
    private val vm: MainViewModel by activityViewModels()
    private lateinit var adapter: MedicineAdapter

    private var schedules: List<ScheduleWithMedicine> = emptyList()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _binding = FragmentMedicinesBinding.bind(view)

        adapter = MedicineAdapter(
            onClick = { openEditor(it) },
            onEdit = { openEditor(it) },
            onDelete = { confirmDelete(it) }
        )
        binding.rvMedicines.layoutManager = LinearLayoutManager(requireContext())
        binding.rvMedicines.adapter = adapter
        binding.fabAdd.setOnClickListener { openEditor(null) }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    vm.medicines.collect { medicines ->
                        adapter.submitList(medicines)
                        binding.emptyState.visibility =
                            if (medicines.isEmpty()) View.VISIBLE else View.GONE
                        adapter.setFrequencies(buildFrequencies(medicines, schedules))
                    }
                }
                launch {
                    vm.schedules.collect { list ->
                        schedules = list
                        adapter.setFrequencies(buildFrequencies(vm.medicines.value, list))
                    }
                }
            }
        }
    }

    private fun buildFrequencies(
        medicines: List<Medicine>,
        schedules: List<ScheduleWithMedicine>
    ): Map<Long, String> {
        val todayBit = TimeUtils.todayMask()
        return medicines.associate { medicine ->
            val active = schedules.filter {
                it.schedule.medicineId == medicine.id && it.schedule.enabled
            }
            val text = when {
                active.isEmpty() -> getString(R.string.empty_schedules)
                else -> {
                    val todayCount = active.count { (it.schedule.daysMask and todayBit) != 0 }
                    val dayLabel = active.map { it.schedule.daysMask }.distinct().let { masks ->
                        if (masks.size == 1) TimeUtils.dayNames(masks.first())
                        else getString(R.string.every_day)
                    }
                    if (todayCount > 0) {
                        val doses = if (todayCount == 1) {
                            getString(R.string.dose_count, todayCount)
                        } else {
                            getString(R.string.dose_count_plural, todayCount)
                        }
                        "$doses today · $dayLabel"
                    } else {
                        dayLabel
                    }
                }
            }
            medicine.id to text
        }
    }

    private fun openEditor(medicine: Medicine?) {
        val intent = Intent(requireContext(), AddMedicineActivity::class.java)
        if (medicine != null) {
            intent.putExtra(AddMedicineActivity.EXTRA_MEDICINE_ID, medicine.id)
        }
        startActivity(intent)
    }

    private fun confirmDelete(medicine: Medicine) {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(getString(R.string.delete_medicine))
            .setMessage(getString(R.string.delete_medicine_confirm, medicine.name))
            .setNegativeButton(getString(R.string.cancel), null)
            .setPositiveButton(getString(R.string.delete)) { _, _ ->
                vm.deleteMedicine(medicine) {
                    _binding?.let {
                        Snackbar.make(
                            it.root,
                            getString(R.string.medicine_deleted),
                            Snackbar.LENGTH_SHORT
                        ).show()
                    }
                }
            }
            .show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
