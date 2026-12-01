package com.meditrack.app.ui.history

import android.os.Bundle
import android.view.View
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import com.meditrack.app.R
import com.meditrack.app.data.DoseLogWithMedicine
import com.meditrack.app.data.DoseStatus
import com.meditrack.app.databinding.FragmentHistoryBinding
import com.meditrack.app.ui.common.MainViewModel
import com.meditrack.app.util.TimeUtils
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

class HistoryFragment : Fragment(R.layout.fragment_history) {

    private var _binding: FragmentHistoryBinding? = null
    private val binding get() = _binding!!
    private val vm: MainViewModel by activityViewModels()
    private val adapter = HistoryAdapter()

    private var logs: List<DoseLogWithMedicine> = emptyList()
    private var filter: Filter = Filter.ALL

    private enum class Filter { ALL, TAKEN, SKIPPED, PENDING }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _binding = FragmentHistoryBinding.bind(view)

        binding.rvHistory.layoutManager = LinearLayoutManager(requireContext())
        binding.rvHistory.adapter = adapter

        binding.chipGroupFilter.setOnCheckedStateChangeListener { _, checkedIds ->
            filter = when (checkedIds.firstOrNull()) {
                R.id.chipTaken -> Filter.TAKEN
                R.id.chipSkipped -> Filter.SKIPPED
                R.id.chipPending -> Filter.PENDING
                else -> Filter.ALL
            }
            applyFilter()
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    vm.lastThirtyDaysLogs.collect { list ->
                        logs = list
                        renderStats(list)
                        applyFilter()
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        vm.refresh()
    }

    private fun renderStats(list: List<DoseLogWithMedicine>) {
        val taken = list.count { it.log.status == DoseStatus.TAKEN }
        val skipped = list.count { it.log.status == DoseStatus.SKIPPED }
        val missed = list.count {
            it.log.status == DoseStatus.PENDING &&
                TimeUtils.isOverdue(it.log.date, it.log.timeMinutes)
        }
        val denominator = taken + skipped + missed
        val adherence = if (denominator == 0) 0 else (taken * 100 / denominator)

        binding.tvAdherence.text = "$adherence%"
        binding.progressAdherence.setProgressCompat(adherence, true)
        binding.tvAdherenceSummary.text = getString(
            R.string.adherence_summary,
            taken,
            denominator
        )
        binding.tvTotalTaken.text = taken.toString()
        binding.tvTotalSkipped.text = skipped.toString()
        binding.tvTotalMissed.text = missed.toString()
        binding.tvStreak.text = computeStreak(list).toString()

        val byDate = list.groupBy { it.log.date }
        val today = LocalDate.now()
        val bars = (6 downTo 0).map { offset ->
            val date = today.minusDays(offset.toLong())
            val dayLogs = byDate[date.toString()].orEmpty()
            val dayTaken = dayLogs.count { it.log.status == DoseStatus.TAKEN }
            val daySkipped = dayLogs.count { it.log.status == DoseStatus.SKIPPED }
            val dayMissed = dayLogs.count {
                it.log.status == DoseStatus.PENDING &&
                    TimeUtils.isOverdue(it.log.date, it.log.timeMinutes)
            }
            WeeklyChartView.DayBar(
                label = date.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault()),
                taken = dayTaken,
                total = dayTaken + daySkipped + dayMissed
            )
        }
        binding.chartWeekly.setBars(bars)
    }

    private fun computeStreak(list: List<DoseLogWithMedicine>): Int {
        val byDate = list.groupBy { it.log.date }
        var day = LocalDate.now()
        if (byDate[day.toString()].isNullOrEmpty()) {
            day = day.minusDays(1)
        }
        var streak = 0
        var guard = 0
        while (guard++ < 60) {
            val dayLogs = byDate[day.toString()] ?: break
            val due = dayLogs.filter {
                it.log.status != DoseStatus.PENDING ||
                    TimeUtils.isOverdue(it.log.date, it.log.timeMinutes)
            }
            if (due.isEmpty()) {
                day = day.minusDays(1)
                continue
            }
            if (!due.all { it.log.status == DoseStatus.TAKEN }) break
            streak++
            day = day.minusDays(1)
        }
        return streak
    }

    private fun applyFilter() {
        val filtered = when (filter) {
            Filter.ALL -> logs
            Filter.TAKEN -> logs.filter { it.log.status == DoseStatus.TAKEN }
            Filter.SKIPPED -> logs.filter { it.log.status == DoseStatus.SKIPPED }
            Filter.PENDING -> logs.filter { it.log.status == DoseStatus.PENDING }
        }

        val items = mutableListOf<HistoryListItem>()
        var lastDate: String? = null
        filtered.forEach { item ->
            if (item.log.date != lastDate) {
                lastDate = item.log.date
                items.add(HistoryListItem.Header(item.log.date))
            }
            items.add(HistoryListItem.Row(item))
        }
        adapter.submitList(items)

        val empty = items.isEmpty()
        binding.rvHistory.visibility = if (empty) View.GONE else View.VISIBLE
        binding.emptyHistory.visibility = if (empty) View.VISIBLE else View.GONE
        if (empty) {
            if (filter == Filter.ALL) {
                binding.tvEmptyHistoryTitle.text = getString(R.string.empty_history)
                binding.tvEmptyHistorySubtitle.text = getString(R.string.empty_history_subtitle)
            } else {
                binding.tvEmptyHistoryTitle.text = getString(R.string.empty_filter)
                binding.tvEmptyHistorySubtitle.text = getString(R.string.empty_history_subtitle)
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
