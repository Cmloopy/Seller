package com.pro.naylaibaonhieu.data.model

data class BackupData(
    val version: Int = CURRENT_VERSION,
    val exportedAt: Long = System.currentTimeMillis(),
    val stores: List<BackupStore> = emptyList()
) {
    companion object {
        const val CURRENT_VERSION = 1
    }
}

data class BackupStore(
    val name: String,
    val description: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val products: List<BackupProduct> = emptyList(),
    val sheets: List<BackupDailySheet> = emptyList()
)

data class BackupProduct(
    val originalId: Long,
    val name: String,
    val initialQuantity: Int,
    val remainingQuantity: Int,
    val costPrice: Long,
    val sellingPrice: Long,
    val imageBase64: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

data class BackupDailySheet(
    val dateKey: String,
    val createdAt: Long = System.currentTimeMillis(),
    val entries: List<BackupSaleEntry> = emptyList()
)

data class BackupSaleEntry(
    val originalProductId: Long?,
    val productName: String,
    val quantity: Int,
    val costPrice: Long,
    val sellingPrice: Long,
    val revenue: Long,
    val profit: Long,
    val note: String = "",
    val soldAt: Long = System.currentTimeMillis()
)

data class BackupPreview(
    val exportedAt: Long,
    val storeCount: Int,
    val productCount: Int,
    val sheetCount: Int,
    val entryCount: Int
)
