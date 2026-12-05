package com.pro.naylaibaonhieu.data.model

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "sale_entries",
    foreignKeys = [
        ForeignKey(
            entity = DailySheetEntity::class,
            parentColumns = ["id"],
            childColumns = ["sheetId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = ProductEntity::class,
            parentColumns = ["id"],
            childColumns = ["productId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [
        Index("sheetId"),
        Index("storeId"),
        Index("productId")
    ]
)
data class SaleEntryEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val sheetId: Long,
    val storeId: Long,
    val productId: Long?,
    val productName: String,
    val quantity: Int,
    val costPrice: Long,
    val sellingPrice: Long,
    val revenue: Long,
    val profit: Long,
    val note: String = "",
    val soldAt: Long = System.currentTimeMillis()
)
