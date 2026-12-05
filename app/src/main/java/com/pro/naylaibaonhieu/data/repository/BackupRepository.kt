package com.pro.naylaibaonhieu.data.repository

import android.content.Context
import androidx.room.withTransaction
import com.google.gson.Gson
import com.google.gson.GsonBuilder
import com.pro.naylaibaonhieu.common.ImageStorageHelper
import com.pro.naylaibaonhieu.data.database.AppDatabase
import com.pro.naylaibaonhieu.data.database.DailySheetDao
import com.pro.naylaibaonhieu.data.database.ProductDao
import com.pro.naylaibaonhieu.data.database.SaleEntryDao
import com.pro.naylaibaonhieu.data.database.StoreDao
import com.pro.naylaibaonhieu.data.model.BackupDailySheet
import com.pro.naylaibaonhieu.data.model.BackupData
import com.pro.naylaibaonhieu.data.model.BackupPreview
import com.pro.naylaibaonhieu.data.model.BackupProduct
import com.pro.naylaibaonhieu.data.model.BackupSaleEntry
import com.pro.naylaibaonhieu.data.model.BackupStore
import com.pro.naylaibaonhieu.data.model.DailySheetEntity
import com.pro.naylaibaonhieu.data.model.ProductEntity
import com.pro.naylaibaonhieu.data.model.SaleEntryEntity
import com.pro.naylaibaonhieu.data.model.StoreEntity

data class LocalStats(
    val storeCount: Int,
    val productCount: Int,
    val sheetCount: Int,
    val entryCount: Int
)

class BackupRepository(
    private val context: Context,
    private val database: AppDatabase,
    private val storeDao: StoreDao,
    private val productDao: ProductDao,
    private val dailySheetDao: DailySheetDao,
    private val saleEntryDao: SaleEntryDao
) {
    private val gson: Gson = GsonBuilder().setPrettyPrinting().create()

    suspend fun getLocalStats(): LocalStats {
        val stores = storeDao.getAllStoresSync()
        val products = productDao.countAllSync()
        val sheets = dailySheetDao.countAllSync()
        val entries = saleEntryDao.countAllSync()
        return LocalStats(
            storeCount = stores.size,
            productCount = products,
            sheetCount = sheets,
            entryCount = entries
        )
    }

    suspend fun exportToJson(): String {
        val stores = storeDao.getAllStoresSync()
        val backupStores = stores.map { store ->
            val products = productDao.getProductsByStoreSync(store.id).map { p ->
                BackupProduct(
                    originalId = p.id,
                    name = p.name,
                    initialQuantity = p.initialQuantity,
                    remainingQuantity = p.remainingQuantity,
                    costPrice = p.costPrice,
                    sellingPrice = p.sellingPrice,
                    imageBase64 = ImageStorageHelper.encodeFileToBase64(p.imagePath),
                    createdAt = p.createdAt
                )
            }
            val sheets = dailySheetDao.getSheetsByStoreSync(store.id).map { sheet ->
                val entries = saleEntryDao.getEntriesBySheetSync(sheet.id).map { e ->
                    BackupSaleEntry(
                        originalProductId = e.productId,
                        productName = e.productName,
                        quantity = e.quantity,
                        costPrice = e.costPrice,
                        sellingPrice = e.sellingPrice,
                        revenue = e.revenue,
                        profit = e.profit,
                        note = e.note,
                        soldAt = e.soldAt
                    )
                }
                BackupDailySheet(
                    dateKey = sheet.dateKey,
                    createdAt = sheet.createdAt,
                    entries = entries
                )
            }
            BackupStore(
                name = store.name,
                description = store.description,
                createdAt = store.createdAt,
                products = products,
                sheets = sheets
            )
        }

        val data = BackupData(
            version = BackupData.CURRENT_VERSION,
            exportedAt = System.currentTimeMillis(),
            stores = backupStores
        )
        return gson.toJson(data)
    }

    fun parseBackupJson(json: String): Result<Pair<BackupData, BackupPreview>> = runCatching {
        val data = gson.fromJson(json, BackupData::class.java)
            ?: throw IllegalArgumentException("File sao lưu rỗng hoặc không đúng định dạng")
        if (data.stores.isEmpty()) {
            throw IllegalArgumentException("File sao lưu không có phiếu quản lý nào")
        }
        val preview = BackupPreview(
            exportedAt = data.exportedAt,
            storeCount = data.stores.size,
            productCount = data.stores.sumOf { it.products.size },
            sheetCount = data.stores.sumOf { it.sheets.size },
            entryCount = data.stores.sumOf { store -> store.sheets.sumOf { it.entries.size } }
        )
        data to preview
    }

    suspend fun importBackup(data: BackupData, replaceExisting: Boolean): Result<BackupPreview> = runCatching {
        database.withTransaction {
            if (replaceExisting) {
                storeDao.deleteAll()
                ImageStorageHelper.clearAllImagesAndCaches(context)
            }

            data.stores.forEach { backupStore ->
                val newStoreId = storeDao.insert(
                    StoreEntity(
                        name = backupStore.name,
                        description = backupStore.description,
                        createdAt = backupStore.createdAt
                    )
                )

                val productIdMap = mutableMapOf<Long, Long>()
                backupStore.products.forEach { bp ->
                    val restoredImagePath = ImageStorageHelper.saveBase64Image(context, bp.imageBase64)
                    val newProductId = productDao.insert(
                        ProductEntity(
                            storeId = newStoreId,
                            name = bp.name,
                            initialQuantity = bp.initialQuantity,
                            remainingQuantity = bp.remainingQuantity,
                            costPrice = bp.costPrice,
                            sellingPrice = bp.sellingPrice,
                            imagePath = restoredImagePath,
                            createdAt = bp.createdAt
                        )
                    )
                    productIdMap[bp.originalId] = newProductId
                }

                backupStore.sheets.forEach { bs ->
                    dailySheetDao.insertIgnore(
                        DailySheetEntity(
                            storeId = newStoreId,
                            dateKey = bs.dateKey,
                            createdAt = bs.createdAt
                        )
                    )
                    val newSheet = dailySheetDao.getByStoreAndDate(newStoreId, bs.dateKey)
                        ?: throw IllegalStateException("Cannot restore sheet ${bs.dateKey}")

                    bs.entries.forEach { be ->
                        val mappedProductId = be.originalProductId?.let { productIdMap[it] }
                        saleEntryDao.insert(
                            SaleEntryEntity(
                                sheetId = newSheet.id,
                                storeId = newStoreId,
                                productId = mappedProductId,
                                productName = be.productName,
                                quantity = be.quantity,
                                costPrice = be.costPrice,
                                sellingPrice = be.sellingPrice,
                                revenue = be.revenue,
                                profit = be.profit,
                                note = be.note,
                                soldAt = be.soldAt
                            )
                        )
                    }
                }
            }
        }

        BackupPreview(
            exportedAt = data.exportedAt,
            storeCount = data.stores.size,
            productCount = data.stores.sumOf { it.products.size },
            sheetCount = data.stores.sumOf { it.sheets.size },
            entryCount = data.stores.sumOf { s -> s.sheets.sumOf { it.entries.size } }
        )
    }

    suspend fun clearAllData(): Result<Unit> = runCatching {
        database.withTransaction {
            storeDao.deleteAll()
        }
        ImageStorageHelper.clearAllImagesAndCaches(context)
    }
}
