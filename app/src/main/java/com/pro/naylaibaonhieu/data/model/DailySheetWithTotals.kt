package com.pro.naylaibaonhieu.data.model

data class DailySheetWithTotals(
    val id: Long,
    val storeId: Long,
    val dateKey: String,
    val createdAt: Long,
    val entryCount: Int,
    val totalQuantitySold: Int,
    val totalRevenue: Long,
    val totalProfit: Long
)
