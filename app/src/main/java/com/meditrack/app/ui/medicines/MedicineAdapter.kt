package com.meditrack.app.ui.medicines

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.PopupMenu
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.meditrack.app.R
import com.meditrack.app.data.Medicine
import com.meditrack.app.databinding.ItemMedicineBinding

class MedicineAdapter(
    private val onClick: (Medicine) -> Unit,
    private val onEdit: (Medicine) -> Unit,
    private val onDelete: (Medicine) -> Unit
) : ListAdapter<Medicine, MedicineAdapter.ViewHolder>(Diff) {

    private var frequencies: Map<Long, String> = emptyMap()

    fun setFrequencies(map: Map<Long, String>) {
        frequencies = map
        notifyItemRangeChanged(0, itemCount, PAYLOAD_FREQUENCY)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemMedicineBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int, payloads: MutableList<Any>) {
        if (payloads.contains(PAYLOAD_FREQUENCY)) {
            holder.bindFrequency(getItem(position))
        } else {
            super.onBindViewHolder(holder, position, payloads)
        }
    }

    inner class ViewHolder(
        private val binding: ItemMedicineBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(medicine: Medicine) {
            val context = binding.root.context
            binding.tvName.text = medicine.name
            binding.tvDosage.text = if (medicine.dosage.isBlank()) {
                context.getString(R.string.medicines_subtitle)
            } else {
                medicine.dosage
            }

            binding.tvStock.text = context.getString(
                R.string.stock_summary,
                medicine.remainingStock,
                medicine.totalStock
            )

            val isLow = medicine.remainingStock <= medicine.lowStockThreshold
            binding.tvLowStockBadge.visibility = if (isLow) View.VISIBLE else View.GONE
            val percent = if (medicine.totalStock > 0) {
                ((medicine.remainingStock.toFloat() / medicine.totalStock) * 100).toInt().coerceIn(0, 100)
            } else {
                0
            }
            binding.progressStock.max = 100
            binding.progressStock.setProgressCompat(percent, false)
            binding.progressStock.setIndicatorColor(
                ContextCompat.getColor(
                    context,
                    if (isLow) R.color.danger else R.color.primary
                )
            )

            bindFrequency(medicine)

            binding.root.setOnClickListener { onClick(medicine) }
            binding.btnMore.setOnClickListener { anchor ->
                val popup = PopupMenu(context, anchor)
                popup.menuInflater.inflate(R.menu.menu_medicine_actions, popup.menu)
                popup.setOnMenuItemClickListener { item ->
                    when (item.itemId) {
                        R.id.action_edit -> {
                            onEdit(medicine)
                            true
                        }
                        R.id.action_delete -> {
                            onDelete(medicine)
                            true
                        }
                        else -> false
                    }
                }
                popup.show()
            }
        }

        fun bindFrequency(medicine: Medicine) {
            binding.tvFrequency.text = frequencies[medicine.id]
                ?: binding.root.context.getString(R.string.no_doses_today)
        }
    }

    private object Diff : DiffUtil.ItemCallback<Medicine>() {
        override fun areItemsTheSame(oldItem: Medicine, newItem: Medicine): Boolean =
            oldItem.id == newItem.id

        override fun areContentsTheSame(oldItem: Medicine, newItem: Medicine): Boolean =
            oldItem == newItem
    }

    companion object {
        private const val PAYLOAD_FREQUENCY = "frequency"
    }
}
