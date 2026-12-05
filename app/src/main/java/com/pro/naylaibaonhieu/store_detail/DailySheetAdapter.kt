package com.pro.naylaibaonhieu.store_detail

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.pro.naylaibaonhieu.R
import com.pro.naylaibaonhieu.common.CurrencyFormatter
import com.pro.naylaibaonhieu.common.DateUtils
import com.pro.naylaibaonhieu.data.model.DailySheetWithTotals
import com.pro.naylaibaonhieu.databinding.ItemDailySheetTabBinding

class DailySheetAdapter(
    private val onSelectSheet: (DailySheetWithTotals) -> Unit
) : ListAdapter<DailySheetWithTotals, DailySheetAdapter.SheetTabViewHolder>(DiffCallback) {

    private var selectedSheetId: Long? = null

    fun setSelectedSheetId(sheetId: Long?) {
        if (selectedSheetId == sheetId) return
        selectedSheetId = sheetId
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): SheetTabViewHolder {
        val binding = ItemDailySheetTabBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return SheetTabViewHolder(binding)
    }

    override fun onBindViewHolder(holder: SheetTabViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class SheetTabViewHolder(
        private val binding: ItemDailySheetTabBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(item: DailySheetWithTotals) {
            val context = binding.root.context
            val isSelected = item.id == selectedSheetId

            binding.tvTabDateLabel.text = DateUtils.formatShortTabLabel(context, item.dateKey)
            binding.tvTabProfitSummary.text = context.getString(
                R.string.tab_profit_summary,
                item.entryCount,
                CurrencyFormatter.formatCompact(item.totalProfit)
            )

            if (isSelected) {
                binding.cardSheetTab.setCardBackgroundColor(
                    ContextCompat.getColor(context, R.color.brand_primary)
                )
                binding.cardSheetTab.strokeWidth = 0
                binding.tvTabDateLabel.setTextColor(ContextCompat.getColor(context, R.color.white))
                binding.tvTabProfitSummary.setTextColor(
                    ContextCompat.getColor(context, R.color.brand_primary_container)
                )
            } else {
                binding.cardSheetTab.setCardBackgroundColor(
                    ContextCompat.getColor(context, R.color.card_bg)
                )
                binding.cardSheetTab.strokeWidth =
                    (1 * context.resources.displayMetrics.density).toInt()
                binding.cardSheetTab.strokeColor =
                    ContextCompat.getColor(context, R.color.divider)
                binding.tvTabDateLabel.setTextColor(
                    ContextCompat.getColor(context, R.color.text_primary)
                )
                binding.tvTabProfitSummary.setTextColor(
                    ContextCompat.getColor(context, R.color.text_secondary)
                )
            }

            binding.root.setOnClickListener { onSelectSheet(item) }
        }
    }

    private object DiffCallback : DiffUtil.ItemCallback<DailySheetWithTotals>() {
        override fun areItemsTheSame(
            oldItem: DailySheetWithTotals,
            newItem: DailySheetWithTotals
        ): Boolean = oldItem.id == newItem.id

        override fun areContentsTheSame(
            oldItem: DailySheetWithTotals,
            newItem: DailySheetWithTotals
        ): Boolean = oldItem == newItem
    }
}
