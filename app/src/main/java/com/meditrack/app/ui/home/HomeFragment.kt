package com.meditrack.app.ui.home

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.View
import com.google.android.material.snackbar.Snackbar
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import com.meditrack.app.MediTrackApp
import com.meditrack.app.R
import com.meditrack.app.data.DoseLogWithMedicine
import com.meditrack.app.data.DoseStatus
import com.meditrack.app.data.Medicine
import com.meditrack.app.databinding.FragmentHomeBinding
import com.meditrack.app.ui.MainActivity
import com.meditrack.app.ui.common.MainViewModel
import com.meditrack.app.ui.medicines.AddMedicineActivity
import com.meditrack.app.ui.schedule.AddScheduleActivity
import com.meditrack.app.util.TimeUtils
import kotlinx.coroutines.launch
import java.time.LocalDate

class HomeFragment : Fragment(R.layout.fragment_home) {

    private var _binding: FragmentHomeBinding? = null
    private val binding get() = _binding!!
    private val vm: MainViewModel by activityViewModels()
    private val app: MediTrackApp by lazy { requireActivity().application as MediTrackApp }
    private lateinit var adapter: TodayDoseAdapter

    private var currentLogs: List<DoseLogWithMedicine> = emptyList()
    private var currentMedicines: List<Medicine> = emptyList()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _binding = FragmentHomeBinding.bind(view)

        adapter = TodayDoseAdapter(
            onTake = { item ->
                vm.markTaken(item.log.id) { ok ->
                    if (ok) showMessage(getString(R.string.dose_taken_toast))
                }
            },
            onSkip = { item ->
                vm.markSkipped(item.log.id) { ok ->
                    if (ok) showMessage(getString(R.string.dose_skipped_toast))
                }
            }
        )
        binding.rvToday.layoutManager = LinearLayoutManager(requireContext())
        binding.rvToday.adapter = adapter

        binding.tvGreeting.text = TimeUtils.greeting()
        binding.tvDate.text = TimeUtils.dateHeader(LocalDate.now())
        binding.tvUserName.text = vm.userName
        binding.tvAvatar.text = vm.userName.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "M"

        binding.cardLowStock.setOnClickListener {
            (activity as? MainActivity)?.selectTab(R.id.nav_medicines)
        }
        binding.btnHistory.setOnClickListener {
            (activity as? MainActivity)?.openHistory()
        }
        binding.btnEnableExact.setOnClickListener { openExactAlarmSettings() }
        binding.btnEmptyAction.setOnClickListener { openEmptyAction() }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    vm.todayLogs.collect { logs ->
                        currentLogs = logs
                        render(logs)
                    }
                }
                launch {
                    vm.medicines.collect { medicines ->
                        currentMedicines = medicines
                        renderLowStock(medicines)
                        updateEmptyState()
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        vm.refresh()
        binding.tvGreeting.text = TimeUtils.greeting()
        binding.tvDate.text = TimeUtils.dateHeader(LocalDate.now())
        updateExactBanner()
    }

    private fun render(logs: List<DoseLogWithMedicine>) {
        val taken = logs.count { it.log.status == DoseStatus.TAKEN }
        val pending = logs.count { it.log.status == DoseStatus.PENDING }
        val skipped = logs.count { it.log.status == DoseStatus.SKIPPED }
        binding.tvTakenCount.text = taken.toString()
        binding.tvPendingCount.text = pending.toString()
        binding.tvSkippedCount.text = skipped.toString()
        binding.tvDoseCount.text = getString(R.string.todays_doses, logs.size)

        val nowMinutes = TimeUtils.nowMinutes()
        val pendingDoses = logs.filter { it.log.status == DoseStatus.PENDING }
        val next = pendingDoses.filter { it.log.timeMinutes >= nowMinutes }
            .minByOrNull { it.log.timeMinutes }
            ?: pendingDoses.minByOrNull { it.log.timeMinutes }

        if (next != null) {
            binding.tvNextName.text = next.medicine.name
            val doseText = if (next.log.doseQty == 1) {
                getString(R.string.dose_count, next.log.doseQty)
            } else {
                getString(R.string.dose_count_plural, next.log.doseQty)
            }
            val detail = buildList {
                if (next.medicine.dosage.isNotBlank()) add(next.medicine.dosage)
                add(doseText)
                if (TimeUtils.isOverdue(next.log.date, next.log.timeMinutes)) {
                    add(getString(R.string.overdue))
                }
            }.joinToString(" · ")
            binding.tvNextDetail.text = detail
            binding.tvNextTime.text = TimeUtils.timeText(next.log.timeMinutes)
            binding.tvNextAmPm.text = TimeUtils.amPm(next.log.timeMinutes)
            binding.tvNextTime.visibility = View.VISIBLE
            binding.tvNextAmPm.visibility = View.VISIBLE
        } else {
            binding.tvNextName.text = if (logs.isEmpty()) {
                getString(R.string.no_next_dose)
            } else {
                getString(R.string.all_done_title)
            }
            binding.tvNextDetail.text = if (logs.isEmpty()) {
                getString(R.string.no_next_dose_subtitle)
            } else {
                getString(R.string.all_done_subtitle)
            }
            binding.tvNextTime.visibility = View.GONE
            binding.tvNextAmPm.visibility = View.GONE
        }

        adapter.submitList(logs)
        updateEmptyState()
    }

    private fun renderLowStock(medicines: List<Medicine>) {
        val low = medicines.filter { it.remainingStock <= it.lowStockThreshold }
            .sortedBy { it.remainingStock }
        if (low.isEmpty()) {
            binding.cardLowStock.visibility = View.GONE
        } else {
            binding.cardLowStock.visibility = View.VISIBLE
            val first = low.first()
            val extra = low.size - 1
            val message = if (extra > 0) {
                getString(R.string.low_stock_message, first.name, first.remainingStock) +
                    " (+$extra more)"
            } else {
                getString(R.string.low_stock_message, first.name, first.remainingStock)
            }
            binding.tvLowStock.text = message
        }
    }

    private fun updateEmptyState() {
        val empty = currentLogs.isEmpty()
        binding.emptyState.visibility = if (empty) View.VISIBLE else View.GONE
        binding.rvToday.visibility = if (empty) View.GONE else View.VISIBLE

        val noMedicines = currentMedicines.isEmpty()
        binding.tvEmptyTitle.text = if (noMedicines) {
            getString(R.string.empty_medicines)
        } else {
            getString(R.string.no_doses_today)
        }
        binding.tvEmptySubtitle.text = if (noMedicines) {
            getString(R.string.empty_medicines_subtitle)
        } else {
            getString(R.string.no_doses_today_subtitle)
        }
        binding.btnEmptyAction.text = if (noMedicines) {
            getString(R.string.add_medicine)
        } else {
            getString(R.string.add_schedule)
        }
    }

    private fun openEmptyAction() {
        val target = if (currentMedicines.isEmpty()) {
            Intent(requireContext(), AddMedicineActivity::class.java)
        } else {
            Intent(requireContext(), AddScheduleActivity::class.java)
        }
        startActivity(target)
    }

    private fun updateExactBanner() {
        _binding?.cardExactAlarm?.visibility =
            if (app.alarmScheduler.canScheduleExact()) View.GONE else View.VISIBLE
    }

    private fun openExactAlarmSettings() {
        try {
            val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                Intent(
                    Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                    Uri.parse("package:${requireContext().packageName}")
                )
            } else {
                Intent(
                    Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.parse("package:${requireContext().packageName}")
                )
            }
            startActivity(intent)
        } catch (_: ActivityNotFoundException) {
            startActivity(
                Intent(
                    Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.parse("package:${requireContext().packageName}")
                )
            )
        }
    }

    private fun showMessage(message: String) {
        _binding?.let { Snackbar.make(it.root, message, Snackbar.LENGTH_SHORT).show() }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
