package com.meditrack.app.ui.schedule

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.meditrack.app.R
import com.meditrack.app.data.ScheduleWithMedicine
import com.meditrack.app.databinding.ItemScheduleBinding
import com.meditrack.app.util.TimeUtils

class ScheduleAdapter(
    private val onToggle: (ScheduleWithMedicine, Boolean) -> Unit,
    private val onEdit: (ScheduleWithMedicine) -> Unit,
    private val onDelete: (ScheduleWithMedicine) -> Unit
) : ListAdapter<ScheduleWithMedicine, ScheduleAdapter.ViewHolder>(Diff) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemScheduleBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class ViewHolder(
        private val binding: ItemScheduleBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(item: ScheduleWithMedicine) {
            val context = binding.root.context
            val schedule = item.schedule
            binding.tvTime.text = TimeUtils.fullTimeText(schedule.timeMinutes)
            binding.tvMedicineName.text = item.medicine.name
            binding.tvDosage.text = item.medicine.dosage.ifBlank {
                context.getString(R.string.nav_medicines)
            }
            binding.tvDays.text = TimeUtils.dayNames(schedule.daysMask)
            binding.tvDoseQty.text = if (schedule.doseQty == 1) {
                context.getString(R.string.dose_per_intake, schedule.doseQty)
            } else {
                context.getString(R.string.dose_per_intake_plural, schedule.doseQty)
            }

            binding.swEnabled.setOnCheckedChangeListener(null)
            binding.swEnabled.isChecked = schedule.enabled
            binding.swEnabled.setOnCheckedChangeListener { _, checked ->
                onToggle(item, checked)
            }

            binding.root.alpha = if (schedule.enabled) 1f else 0.6f
            binding.btnEdit.setOnClickListener { onEdit(item) }
            binding.btnDelete.setOnClickListener { onDelete(item) }
        }
    }

    private object Diff : DiffUtil.ItemCallback<ScheduleWithMedicine>() {
        override fun areItemsTheSame(
            oldItem: ScheduleWithMedicine,
            newItem: ScheduleWithMedicine
        ): Boolean = oldItem.schedule.id == newItem.schedule.id

        override fun areContentsTheSame(
            oldItem: ScheduleWithMedicine,
            newItem: ScheduleWithMedicine
        ): Boolean = oldItem == newItem
    }
}
