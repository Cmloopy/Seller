package com.pro.naylaibaonhieu.store_detail

import com.pro.naylaibaonhieu.common.DateUtils
import com.pro.naylaibaonhieu.data.model.DailySheetWithTotals
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter

sealed interface MonthlyGridItem {
    data class MonthHeader(
        val yearMonth: YearMonth,
        val activeDaysCount: Int,
        val totalRevenue: Long,
        val totalProfit: Long
    ) : MonthlyGridItem

    data class DayCell(
        val dateKey: String,
        val dayOfMonth: Int,
        val isToday: Boolean,
        val sheet: DailySheetWithTotals?,
        val hasData: Boolean
    ) : MonthlyGridItem
}

object MonthlySheetGridBuilder {
    private val keyFormatter: DateTimeFormatter = DateTimeFormatter.ISO_LOCAL_DATE

    fun buildGridItems(
        sheets: List<DailySheetWithTotals>,
        todayKey: String,
        filterMonth: YearMonth? = null
    ): List<MonthlyGridItem> {
        val todayDate = DateUtils.parseDate(todayKey) ?: LocalDate.now()
        val currentMonth = YearMonth.from(todayDate)
        val sheetByDate = sheets.associateBy { it.dateKey }

        val activeMonths = if (filterMonth != null) {
            listOf(filterMonth)
        } else {
            sheets
                .asSequence()
                .filter { it.entryCount > 0 }
                .mapNotNull { DateUtils.parseYearMonth(it.dateKey) }
                .toMutableSet()
                .apply { add(currentMonth) }
                .sortedDescending()
        }

        val result = ArrayList<MonthlyGridItem>()
        for (month in activeMonths) {
            val activeInMonth = sheets.filter {
                it.entryCount > 0 && DateUtils.parseYearMonth(it.dateKey) == month
            }
            result.add(
                MonthlyGridItem.MonthHeader(
                    yearMonth = month,
                    activeDaysCount = activeInMonth.size,
                    totalRevenue = activeInMonth.sumOf { it.totalRevenue },
                    totalProfit = activeInMonth.sumOf { it.totalProfit }
                )
            )

            val daysInMonth = month.lengthOfMonth()
            for (day in 1..daysInMonth) {
                val dateKey = month.atDay(day).format(keyFormatter)
                val sheet = sheetByDate[dateKey]
                val hasData = (sheet?.entryCount ?: 0) > 0
                result.add(
                    MonthlyGridItem.DayCell(
                        dateKey = dateKey,
                        dayOfMonth = day,
                        isToday = dateKey == todayKey,
                        sheet = sheet,
                        hasData = hasData
                    )
                )
            }
        }
        return result
    }
}
