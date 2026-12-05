package com.pro.naylaibaonhieu.data.model

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "products",
    foreignKeys = [
        ForeignKey(
            entity = StoreEntity::class,
            parentColumns = ["id"],
            childColumns = ["storeId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("storeId")]
)
data class ProductEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val storeId: Long,
    val name: String,
    val initialQuantity: Int,
    val remainingQuantity: Int,
    val costPrice: Long,
    val sellingPrice: Long,
    val imagePath: String = "",
    val createdAt: Long = System.currentTimeMillis()
) {
    val unitProfit: Long
        get() = sellingPrice - costPrice
}
