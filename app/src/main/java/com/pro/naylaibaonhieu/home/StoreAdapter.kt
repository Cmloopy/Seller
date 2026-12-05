package com.pro.naylaibaonhieu.home

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.PopupMenu
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.pro.naylaibaonhieu.R
import com.pro.naylaibaonhieu.common.CurrencyFormatter
import com.pro.naylaibaonhieu.data.model.StoreSummary
import com.pro.naylaibaonhieu.databinding.ItemStoreBinding

class StoreAdapter(
    private val onClickStore: (StoreSummary) -> Unit,
    private val onEditStore: (StoreSummary) -> Unit,
    private val onDeleteStore: (StoreSummary) -> Unit
) : ListAdapter<StoreSummary, StoreAdapter.StoreViewHolder>(DiffCallback) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): StoreViewHolder {
        val binding = ItemStoreBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return StoreViewHolder(binding)
    }

    override fun onBindViewHolder(holder: StoreViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class StoreViewHolder(
        private val binding: ItemStoreBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(item: StoreSummary) {
            val context = binding.root.context
            binding.tvStoreName.text = item.name
            if (item.description.isBlank()) {
                binding.tvStoreDescription.visibility = View.GONE
            } else {
                binding.tvStoreDescription.visibility = View.VISIBLE
                binding.tvStoreDescription.text = item.description
            }

            binding.tvStoreInventoryMeta.text = context.getString(
                R.string.store_item_inventory_meta,
                item.productCount,
                item.totalRemainingQuantity
            )
            binding.tvStoreSheetCount.text = context.getString(
                R.string.store_item_sheet_count,
                item.sheetCount
            )

            binding.tvStoreTotalRevenue.text = CurrencyFormatter.format(item.totalRevenue)
            binding.tvStoreTotalProfit.text = CurrencyFormatter.format(item.totalProfit)
            binding.tvStoreTotalProfit.setTextColor(
                ContextCompat.getColor(
                    context,
                    if (item.totalProfit >= 0) R.color.profit_green else R.color.danger_red
                )
            )

            binding.root.setOnClickListener { onClickStore(item) }

            binding.btnStoreMore.setOnClickListener { anchor ->
                val popup = PopupMenu(anchor.context, anchor)
                popup.menu.add(0, 1, 0, R.string.store_menu_edit)
                popup.menu.add(0, 2, 1, R.string.store_menu_delete)
                popup.setOnMenuItemClickListener { menuItem ->
                    when (menuItem.itemId) {
                        1 -> {
                            onEditStore(item)
                            true
                        }
                        2 -> {
                            onDeleteStore(item)
                            true
                        }
                        else -> false
                    }
                }
                popup.show()
            }
        }
    }

    private object DiffCallback : DiffUtil.ItemCallback<StoreSummary>() {
        override fun areItemsTheSame(oldItem: StoreSummary, newItem: StoreSummary): Boolean {
            return oldItem.id == newItem.id
        }

        override fun areContentsTheSame(oldItem: StoreSummary, newItem: StoreSummary): Boolean {
            return oldItem == newItem
        }
    }
}
