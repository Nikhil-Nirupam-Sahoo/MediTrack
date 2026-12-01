package com.meditrack.app.ui.shop

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.meditrack.app.R
import com.meditrack.app.data.CatalogMedicine
import com.meditrack.app.databinding.ItemShopMedicineBinding

class ShopAdapter(
    private val onAdd: (CatalogMedicine) -> Unit
) : ListAdapter<CatalogMedicine, ShopAdapter.ViewHolder>(Diff) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemShopMedicineBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class ViewHolder(
        private val binding: ItemShopMedicineBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(item: CatalogMedicine) {
            val context = binding.root.context
            binding.tvShopName.text = item.name
            binding.tvShopGeneric.text = item.generic
            binding.tvShopPrice.text = context.getString(R.string.shop_price, item.price)
            binding.tvRx.isVisible = item.requiresRx
            binding.root.setOnClickListener { onAdd(item) }
            binding.btnAddToCart.setOnClickListener { onAdd(item) }
        }
    }

    private object Diff : DiffUtil.ItemCallback<CatalogMedicine>() {
        override fun areItemsTheSame(oldItem: CatalogMedicine, newItem: CatalogMedicine) =
            oldItem.id == newItem.id

        override fun areContentsTheSame(oldItem: CatalogMedicine, newItem: CatalogMedicine) =
            oldItem == newItem
    }
}
