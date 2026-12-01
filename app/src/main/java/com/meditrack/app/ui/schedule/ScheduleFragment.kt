package com.meditrack.app.ui.schedule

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
import com.meditrack.app.data.ScheduleWithMedicine
import com.meditrack.app.databinding.FragmentScheduleBinding
import com.meditrack.app.ui.common.MainViewModel
import com.meditrack.app.ui.medicines.AddMedicineActivity
import com.meditrack.app.util.TimeUtils
import kotlinx.coroutines.launch

class ScheduleFragment : Fragment(R.layout.fragment_schedule) {

    private var _binding: FragmentScheduleBinding? = null
    private val binding get() = _binding!!
    private val vm: MainViewModel by activityViewModels()
    private lateinit var adapter: ScheduleAdapter

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _binding = FragmentScheduleBinding.bind(view)

        adapter = ScheduleAdapter(
            onToggle = { item, checked -> vm.setScheduleEnabled(item, checked) },
            onEdit = { openEditor(it) },
            onDelete = { confirmDelete(it) }
        )
        binding.rvSchedules.layoutManager = LinearLayoutManager(requireContext())
        binding.rvSchedules.adapter = adapter
        binding.fabAdd.setOnClickListener { addSchedule() }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    vm.schedules.collect { schedules ->
                        adapter.submitList(schedules)
                        binding.emptyState.visibility =
                            if (schedules.isEmpty()) View.VISIBLE else View.GONE
                    }
                }
            }
        }
    }

    private fun addSchedule() {
        if (vm.medicines.value.isEmpty()) {
            _binding?.let {
                Snackbar.make(
                    it.root,
                    getString(R.string.no_medicines_for_schedule),
                    Snackbar.LENGTH_LONG
                ).setAction(getString(R.string.add_medicine)) {
                    startActivity(Intent(requireContext(), AddMedicineActivity::class.java))
                }.show()
            }
            return
        }
        startActivity(Intent(requireContext(), AddScheduleActivity::class.java))
    }

    private fun openEditor(item: ScheduleWithMedicine) {
        startActivity(
            Intent(requireContext(), AddScheduleActivity::class.java)
                .putExtra(AddScheduleActivity.EXTRA_SCHEDULE_ID, item.schedule.id)
        )
    }

    private fun confirmDelete(item: ScheduleWithMedicine) {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(getString(R.string.delete))
            .setMessage(
                getString(
                    R.string.delete_schedule_confirm,
                    "${item.medicine.name} · ${TimeUtils.fullTimeText(item.schedule.timeMinutes)}"
                )
            )
            .setNegativeButton(getString(R.string.cancel), null)
            .setPositiveButton(getString(R.string.delete)) { _, _ ->
                vm.deleteSchedule(item.schedule) {
                    _binding?.let {
                        Snackbar.make(
                            it.root,
                            getString(R.string.schedule_deleted),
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
