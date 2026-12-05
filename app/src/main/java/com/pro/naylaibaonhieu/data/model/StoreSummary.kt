package com.pro.naylaibaonhieu.data.model

data class StoreSummary(
    val id: Long,
    val name: String,
    val description: String,
    val createdAt: Long,
    val productCount: Int,
    val totalRemainingQuantity: Int,
    val totalRevenue: Long,
    val totalProfit: Long,
    val todayRevenue: Long,
    val todayProfit: Long,
    val sheetCount: Int
)
