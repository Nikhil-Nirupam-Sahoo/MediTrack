package com.meditrack.app.ui.home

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
import com.meditrack.app.databinding.ItemTodayDoseBinding
import com.meditrack.app.util.TimeUtils

class TodayDoseAdapter(
    private val onTake: (DoseLogWithMedicine) -> Unit,
    private val onSkip: (DoseLogWithMedicine) -> Unit
) : ListAdapter<DoseLogWithMedicine, TodayDoseAdapter.ViewHolder>(Diff) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemTodayDoseBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class ViewHolder(
        private val binding: ItemTodayDoseBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(item: DoseLogWithMedicine) {
            val context = binding.root.context
            val log = item.log
            binding.tvTime.text = TimeUtils.timeText(log.timeMinutes)
            binding.tvAmPm.text = TimeUtils.amPm(log.timeMinutes)

            binding.tvMedicineName.text = item.medicine.name
            val detail = buildList {
                if (item.medicine.dosage.isNotBlank()) add(item.medicine.dosage)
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
                    context.getString(R.string.overdue),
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

            val isPending = log.status == DoseStatus.PENDING
            binding.rowActions.visibility = if (isPending) View.VISIBLE else View.GONE
            binding.btnTake.setOnClickListener { onTake(item) }
            binding.btnSkip.setOnClickListener { onSkip(item) }
        }
    }

    private object Diff : DiffUtil.ItemCallback<DoseLogWithMedicine>() {
        override fun areItemsTheSame(
            oldItem: DoseLogWithMedicine,
            newItem: DoseLogWithMedicine
        ): Boolean = oldItem.log.id == newItem.log.id

        override fun areContentsTheSame(
            oldItem: DoseLogWithMedicine,
            newItem: DoseLogWithMedicine
        ): Boolean = oldItem == newItem
    }
}
