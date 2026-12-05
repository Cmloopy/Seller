package com.pro.naylaibaonhieu.store_detail

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.pro.naylaibaonhieu.R
import com.pro.naylaibaonhieu.common.CurrencyFormatter
import com.pro.naylaibaonhieu.databinding.ItemSaleEntryBinding

class SaleEntryAdapter(
    private val onClickEntry: (GroupedSaleEntry) -> Unit
) : ListAdapter<GroupedSaleEntry, SaleEntryAdapter.SaleEntryViewHolder>(DiffCallback) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): SaleEntryViewHolder {
        val binding = ItemSaleEntryBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return SaleEntryViewHolder(binding)
    }

    override fun onBindViewHolder(holder: SaleEntryViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class SaleEntryViewHolder(
        private val binding: ItemSaleEntryBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(item: GroupedSaleEntry) {
            val context = binding.root.context
            binding.tvEntryProductName.text = item.productName
            binding.tvEntryMeta.text = if (item.minSellingPrice == item.maxSellingPrice) {
                context.getString(
                    R.string.entry_price_meta_format,
                    CurrencyFormatter.format(item.minSellingPrice)
                )
            } else {
                context.getString(
                    R.string.entry_price_range_meta_format,
                    CurrencyFormatter.format(item.minSellingPrice),
                    CurrencyFormatter.format(item.maxSellingPrice)
                )
            }

            if (item.notes.isEmpty()) {
                binding.tvEntryNote.visibility = View.GONE
            } else {
                binding.tvEntryNote.visibility = View.VISIBLE
                binding.tvEntryNote.text = item.notes.joinToString(" • ")
            }

            binding.tvEntryQty.text = item.totalQuantity.toString()
            binding.tvEntryRevenue.text = CurrencyFormatter.formatCompact(item.totalRevenue)
            binding.tvEntryProfit.text = CurrencyFormatter.formatCompact(item.totalProfit)
            binding.tvEntryProfit.setTextColor(
                ContextCompat.getColor(
                    context,
                    if (item.totalProfit >= 0) R.color.profit_green else R.color.danger_red
                )
            )

            binding.root.setOnClickListener { onClickEntry(item) }
        }
    }

    private object DiffCallback : DiffUtil.ItemCallback<GroupedSaleEntry>() {
        override fun areItemsTheSame(oldItem: GroupedSaleEntry, newItem: GroupedSaleEntry): Boolean {
            return oldItem.key == newItem.key
        }

        override fun areContentsTheSame(
            oldItem: GroupedSaleEntry,
            newItem: GroupedSaleEntry
        ): Boolean = oldItem == newItem
    }
}
