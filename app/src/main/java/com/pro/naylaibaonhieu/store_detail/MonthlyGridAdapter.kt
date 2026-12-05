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
import com.pro.naylaibaonhieu.common.DateUtils
import com.pro.naylaibaonhieu.data.model.DailySheetWithTotals
import com.pro.naylaibaonhieu.databinding.ItemDailyGridCellBinding
import com.pro.naylaibaonhieu.databinding.ItemMonthHeaderBinding

class MonthlyGridAdapter(
    private val onClickDay: (DailySheetWithTotals) -> Unit
) : ListAdapter<MonthlyGridItem, RecyclerView.ViewHolder>(DiffCallback) {

    fun isHeader(position: Int): Boolean {
        return currentList.getOrNull(position) is MonthlyGridItem.MonthHeader
    }

    override fun getItemViewType(position: Int): Int {
        return when (getItem(position)) {
            is MonthlyGridItem.MonthHeader -> VIEW_TYPE_MONTH_HEADER
            is MonthlyGridItem.DayCell -> VIEW_TYPE_DAY_CELL
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val inflater = LayoutInflater.from(parent.context)
        return when (viewType) {
            VIEW_TYPE_MONTH_HEADER -> MonthHeaderViewHolder(
                ItemMonthHeaderBinding.inflate(inflater, parent, false)
            )
            else -> DayCellViewHolder(
                ItemDailyGridCellBinding.inflate(inflater, parent, false)
            )
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        when (val item = getItem(position)) {
            is MonthlyGridItem.MonthHeader -> (holder as MonthHeaderViewHolder).bind(item)
            is MonthlyGridItem.DayCell -> (holder as DayCellViewHolder).bind(item)
        }
    }

    class MonthHeaderViewHolder(
        private val binding: ItemMonthHeaderBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(item: MonthlyGridItem.MonthHeader) {
            val context = binding.root.context
            binding.tvMonthTitle.text = DateUtils.formatMonthTitle(context, item.yearMonth)
            binding.tvMonthActiveDays.text =
                context.getString(R.string.month_active_days_format, item.activeDaysCount)
            binding.tvMonthSummary.text = context.getString(
                R.string.month_summary_format,
                CurrencyFormatter.format(item.totalRevenue),
                CurrencyFormatter.format(item.totalProfit)
            )
        }
    }

    inner class DayCellViewHolder(
        private val binding: ItemDailyGridCellBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(item: MonthlyGridItem.DayCell) {
            val context = binding.root.context
            val density = context.resources.displayMetrics.density
            val sheet = item.sheet

            binding.tvDayNumber.text =
                context.getString(R.string.day_cell_title_format, item.dayOfMonth)

            binding.viewTodayDot.visibility = if (item.isToday) View.VISIBLE else View.GONE

            if (item.hasData && sheet != null) {
                binding.cardDayCell.isEnabled = true
                binding.cardDayCell.isClickable = true
                binding.cardDayCell.setCardBackgroundColor(
                    ContextCompat.getColor(context, R.color.card_bg)
                )
                binding.cardDayCell.strokeWidth =
                    ((if (item.isToday) 2f else 1f) * density).toInt()
                binding.cardDayCell.strokeColor = ContextCompat.getColor(
                    context,
                    if (item.isToday) R.color.brand_primary else R.color.divider
                )

                binding.tvDayNumber.setTextColor(
                    ContextCompat.getColor(
                        context,
                        if (item.isToday) R.color.brand_primary_dark else R.color.text_primary
                    )
                )

                binding.tvDayOrders.visibility = View.VISIBLE
                binding.tvDayRevenue.visibility = View.VISIBLE
                binding.tvDayProfit.visibility = View.VISIBLE
                binding.tvDayNoData.visibility = View.GONE

                binding.tvDayOrders.text =
                    context.getString(R.string.day_cell_orders_format, sheet.entryCount)
                binding.tvDayRevenue.text = context.getString(
                    R.string.day_cell_rev_short,
                    CurrencyFormatter.formatCompact(sheet.totalRevenue)
                )
                binding.tvDayProfit.text = context.getString(
                    R.string.day_cell_profit_short,
                    CurrencyFormatter.formatCompact(sheet.totalProfit)
                )
                binding.tvDayProfit.setTextColor(
                    ContextCompat.getColor(
                        context,
                        if (sheet.totalProfit >= 0) R.color.profit_green else R.color.danger_red
                    )
                )

                binding.cardDayCell.setOnClickListener {
                    onClickDay(sheet)
                }
            } else {
                // Hôm nào không có data: hiện xám và không bấm được vào
                binding.cardDayCell.setOnClickListener(null)
                binding.cardDayCell.isClickable = false
                binding.cardDayCell.isEnabled = false
                binding.cardDayCell.setCardBackgroundColor(
                    ContextCompat.getColor(context, R.color.disabled_card_bg)
                )
                binding.cardDayCell.strokeWidth = (1f * density).toInt()
                binding.cardDayCell.strokeColor =
                    ContextCompat.getColor(context, R.color.disabled_border)

                binding.tvDayNumber.setTextColor(
                    ContextCompat.getColor(context, R.color.disabled_text)
                )

                binding.tvDayOrders.visibility = View.GONE
                binding.tvDayRevenue.visibility = View.GONE
                binding.tvDayProfit.visibility = View.GONE
                binding.tvDayNoData.visibility = View.VISIBLE
            }
        }
    }

    private object DiffCallback : DiffUtil.ItemCallback<MonthlyGridItem>() {
        override fun areItemsTheSame(oldItem: MonthlyGridItem, newItem: MonthlyGridItem): Boolean {
            return when {
                oldItem is MonthlyGridItem.MonthHeader && newItem is MonthlyGridItem.MonthHeader ->
                    oldItem.yearMonth == newItem.yearMonth
                oldItem is MonthlyGridItem.DayCell && newItem is MonthlyGridItem.DayCell ->
                    oldItem.dateKey == newItem.dateKey
                else -> false
            }
        }

        override fun areContentsTheSame(oldItem: MonthlyGridItem, newItem: MonthlyGridItem): Boolean {
            return oldItem == newItem
        }
    }

    companion object {
        private const val VIEW_TYPE_MONTH_HEADER = 0
        private const val VIEW_TYPE_DAY_CELL = 1
    }
}
