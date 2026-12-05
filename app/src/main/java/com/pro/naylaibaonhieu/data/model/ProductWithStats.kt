package com.pro.naylaibaonhieu.data.model

import androidx.room.Embedded

data class ProductWithStats(
    @Embedded
    val product: ProductEntity,
    val soldQuantity: Int,
    val totalRevenue: Long,
    val totalProfit: Long
)
