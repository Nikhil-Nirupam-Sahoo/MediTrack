package com.meditrack.app.ui.history

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.meditrack.app.R
import com.meditrack.app.data.DoseLogWithMedicine
import com.meditrack.app.data.DoseStatus
import com.meditrack.app.databinding.ItemHistoryHeaderBinding
import com.meditrack.app.databinding.ItemHistoryLogBinding
import com.meditrack.app.util.TimeUtils

sealed class HistoryListItem {
    data class Header(val date: String) : HistoryListItem()
    data class Row(val item: DoseLogWithMedicine) : HistoryListItem()
}

class HistoryAdapter : ListAdapter<HistoryListItem, RecyclerView.ViewHolder>(Diff) {

    override fun getItemViewType(position: Int): Int = when (getItem(position)) {
        is HistoryListItem.Header -> TYPE_HEADER
        is HistoryListItem.Row -> TYPE_ROW
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val inflater = LayoutInflater.from(parent.context)
        return if (viewType == TYPE_HEADER) {
            HeaderViewHolder(ItemHistoryHeaderBinding.inflate(inflater, parent, false))
        } else {
            RowViewHolder(ItemHistoryLogBinding.inflate(inflater, parent, false))
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        when (val item = getItem(position)) {
            is HistoryListItem.Header -> (holder as HeaderViewHolder).bind(item)
            is HistoryListItem.Row -> (holder as RowViewHolder).bind(item)
        }
    }

    class HeaderViewHolder(
        private val binding: ItemHistoryHeaderBinding
    ) : RecyclerView.ViewHolder(binding.root) {
        fun bind(item: HistoryListItem.Header) {
            binding.tvHeader.text = TimeUtils.relativeDate(item.date).uppercase()
        }
    }

    class RowViewHolder(
        private val binding: ItemHistoryLogBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(item: HistoryListItem.Row) {
            val context = binding.root.context
            val log = item.item.log
            binding.tvTime.text = TimeUtils.timeText(log.timeMinutes)
            binding.tvAmPm.text = TimeUtils.amPm(log.timeMinutes)
            binding.tvMedicineName.text = item.item.medicine.name
            val detail = buildList {
                if (item.item.medicine.dosage.isNotBlank()) add(item.item.medicine.dosage)
                add(
                    if (log.doseQty == 1) context.getString(R.string.dose_count, log.doseQty)
                    else context.getString(R.string.dose_count_plural, log.doseQty)
                )
            }.joinToString(" · ")
            binding.tvDetail.text = detail

            val overdue = log.status == DoseStatus.PENDING &&
                TimeUtils.isOverdue(log.date, log.timeMinutes)
            val (label, background, textColor) = when {
                log.status == DoseStatus.TAKEN -> Triple(
                    context.getString(R.string.taken),
                    R.drawable.bg_chip_taken,
                    R.color.success_dark
                )
                log.status == DoseStatus.SKIPPED -> Triple(
                    context.getString(R.string.skipped),
                    R.drawable.bg_chip_skipped,
                    R.color.neutral_dark
                )
                overdue -> Triple(
                    context.getString(R.string.missed),
                    R.drawable.bg_chip_overdue,
                    R.color.danger_dark
                )
                else -> Triple(
                    context.getString(R.string.pending),
                    R.drawable.bg_chip_pending,
                    R.color.warning_dark
                )
            }
            binding.tvStatus.text = label
            binding.tvStatus.setBackgroundResource(background)
            binding.tvStatus.setTextColor(ContextCompat.getColor(context, textColor))
        }
    }

    private object Diff : DiffUtil.ItemCallback<HistoryListItem>() {
        override fun areItemsTheSame(oldItem: HistoryListItem, newItem: HistoryListItem): Boolean {
            return when {
                oldItem is HistoryListItem.Header && newItem is HistoryListItem.Header ->
                    oldItem.date == newItem.date
                oldItem is HistoryListItem.Row && newItem is HistoryListItem.Row ->
                    oldItem.item.log.id == newItem.item.log.id
                else -> false
            }
        }

        override fun areContentsTheSame(oldItem: HistoryListItem, newItem: HistoryListItem): Boolean {
            return when {
                oldItem is HistoryListItem.Header && newItem is HistoryListItem.Header ->
                    oldItem.date == newItem.date
                oldItem is HistoryListItem.Row && newItem is HistoryListItem.Row ->
                    oldItem.item == newItem.item
                else -> false
            }
        }
    }

    companion object {
        private const val TYPE_HEADER = 0
        private const val TYPE_ROW = 1
    }
}
