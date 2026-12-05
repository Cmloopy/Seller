package com.pro.naylaibaonhieu.data.repository

import androidx.room.withTransaction
import com.pro.naylaibaonhieu.common.DateUtils
import com.pro.naylaibaonhieu.data.database.AppDatabase
import com.pro.naylaibaonhieu.data.database.DailySheetDao
import com.pro.naylaibaonhieu.data.database.ProductDao
import com.pro.naylaibaonhieu.data.database.SaleEntryDao
import com.pro.naylaibaonhieu.data.model.DailySheetEntity
import com.pro.naylaibaonhieu.data.model.DailySheetWithTotals
import com.pro.naylaibaonhieu.data.model.SaleEntryEntity
import kotlinx.coroutines.flow.Flow

data class RecordSaleResult(
    val sheetId: Long,
    val dateKey: String,
    val entryId: Long
)

data class SaleItemInput(
    val productId: Long,
    val quantity: Int,
    val sellingPriceOverride: Long? = null,
    val note: String = ""
)

data class RecordMultiSaleResult(
    val sheetId: Long,
    val dateKey: String,
    val itemCount: Int,
    val totalQuantity: Int,
    val entryIds: List<Long>
)

class DailySheetRepository(
    private val database: AppDatabase,
    private val dailySheetDao: DailySheetDao,
    private val saleEntryDao: SaleEntryDao,
    private val productDao: ProductDao
) {
    fun observeSheetsWithTotals(storeId: Long): Flow<List<DailySheetWithTotals>> {
        return dailySheetDao.observeSheetsWithTotals(storeId)
    }

    fun observeSheetWithTotalsById(sheetId: Long): Flow<DailySheetWithTotals?> {
        return dailySheetDao.observeSheetWithTotalsById(sheetId)
    }

    fun observeEntriesBySheet(sheetId: Long): Flow<List<SaleEntryEntity>> {
        return saleEntryDao.observeEntriesBySheet(sheetId)
    }

    /**
     * Đảm bảo bảng cho ngày hôm nay (theo giờ hiện tại trên thiết bị, từ 00:00 đến 23:59) luôn tồn tại.
     */
    suspend fun ensureTodaySheet(storeId: Long): DailySheetEntity {
        val todayKey = DateUtils.todayKey()
        return getOrCreateSheet(storeId, todayKey)
    }

    private suspend fun getOrCreateSheet(storeId: Long, dateKey: String): DailySheetEntity {
        val existing = dailySheetDao.getByStoreAndDate(storeId, dateKey)
        if (existing != null) return existing
        dailySheetDao.insertIgnore(
            DailySheetEntity(
                storeId = storeId,
                dateKey = dateKey
            )
        )
        return requireNotNull(dailySheetDao.getByStoreAndDate(storeId, dateKey)) {
            "Không thể khởi tạo bảng ngày $dateKey"
        }
    }

    /**
     * Ghi nhận nhiều mặt hàng trong cùng 1 lần bán theo thời gian thực.
     * Toàn bộ được xử lý trong 1 transaction: kiểm tra tồn kho gộp theo từng mặt hàng,
     * trừ kho và thêm đầy đủ các dòng vào bảng hôm nay.
     */
    suspend fun recordSalesForCurrentTime(
        storeId: Long,
        items: List<SaleItemInput>
    ): Result<RecordMultiSaleResult> = runCatching {
        require(items.isNotEmpty()) { "Vui lòng chọn ít nhất 1 mặt hàng" }
        items.forEach { item ->
            require(item.quantity > 0) { "Số lượng bán phải lớn hơn 0" }
            if (item.sellingPriceOverride != null) {
                require(item.sellingPriceOverride >= 0) { "Giá bán không hợp lệ" }
            }
        }

        database.withTransaction {
            val totalRequestedByProduct = items.groupBy { it.productId }
                .mapValues { (_, list) -> list.sumOf { it.quantity } }

            val productsById = totalRequestedByProduct.keys.associateWith { productId ->
                productDao.getById(productId)
                    ?: throw IllegalStateException("Không tìm thấy mặt hàng trong kho")
            }

            totalRequestedByProduct.forEach { (productId, totalQty) ->
                val product = productsById.getValue(productId)
                if (product.remainingQuantity < totalQty) {
                    throw IllegalStateException(
                        "Không đủ hàng trong kho! '${product.name}' chỉ còn ${product.remainingQuantity}."
                    )
                }
            }

            val currentDateKey = DateUtils.todayKey()
            val todaySheet = getOrCreateSheet(storeId, currentDateKey)
            val baseSoldAt = System.currentTimeMillis()
            val entryIds = mutableListOf<Long>()
            var totalQuantity = 0

            items.forEachIndexed { index, item ->
                val product = productsById.getValue(item.productId)
                val unitSellingPrice = item.sellingPriceOverride ?: product.sellingPrice
                require(unitSellingPrice >= 0) { "Giá bán không hợp lệ" }

                productDao.adjustRemainingQuantity(product.id, -item.quantity)

                val revenue = unitSellingPrice * item.quantity
                val profit = (unitSellingPrice - product.costPrice) * item.quantity
                val trimmedNote = item.note.trim()

                val existing = if (trimmedNote.isEmpty()) {
                    saleEntryDao.findMergeableEntry(
                        sheetId = todaySheet.id,
                        productId = product.id,
                        sellingPrice = unitSellingPrice,
                        costPrice = product.costPrice
                    )
                } else {
                    null
                }

                val entryId = if (existing != null) {
                    saleEntryDao.update(
                        existing.copy(
                            quantity = existing.quantity + item.quantity,
                            revenue = existing.revenue + revenue,
                            profit = existing.profit + profit,
                            soldAt = baseSoldAt + index
                        )
                    )
                    existing.id
                } else {
                    saleEntryDao.insert(
                        SaleEntryEntity(
                            sheetId = todaySheet.id,
                            storeId = storeId,
                            productId = product.id,
                            productName = product.name,
                            quantity = item.quantity,
                            costPrice = product.costPrice,
                            sellingPrice = unitSellingPrice,
                            revenue = revenue,
                            profit = profit,
                            note = trimmedNote,
                            soldAt = baseSoldAt + index
                        )
                    )
                }
                entryIds.add(entryId)
                totalQuantity += item.quantity
            }

            RecordMultiSaleResult(
                sheetId = todaySheet.id,
                dateKey = currentDateKey,
                itemCount = items.size,
                totalQuantity = totalQuantity,
                entryIds = entryIds
            )
        }
    }

    /**
     * Ghi nhận bán hàng 1 mặt hàng theo thời gian thực.
     */
    suspend fun recordSaleForCurrentTime(
        storeId: Long,
        productId: Long,
        quantity: Int,
        sellingPriceOverride: Long? = null,
        note: String = ""
    ): Result<RecordSaleResult> {
        return recordSalesForCurrentTime(
            storeId = storeId,
            items = listOf(
                SaleItemInput(
                    productId = productId,
                    quantity = quantity,
                    sellingPriceOverride = sellingPriceOverride,
                    note = note
                )
            )
        ).map { multi ->
            RecordSaleResult(
                sheetId = multi.sheetId,
                dateKey = multi.dateKey,
                entryId = multi.entryIds.first()
            )
        }
    }

    /**
     * Sửa lại dòng bán hàng nếu nhập sai (cập nhật lại tồn kho chênh lệch tương ứng).
     */
    suspend fun updateSaleEntry(
        entryId: Long,
        newProductId: Long?,
        newQuantity: Int,
        newSellingPrice: Long,
        newNote: String
    ): Result<Unit> = runCatching {
        require(newQuantity > 0) { "Số lượng bán phải lớn hơn 0" }
        require(newSellingPrice >= 0) { "Giá bán không hợp lệ" }

        database.withTransaction {
            val oldEntry = saleEntryDao.getById(entryId)
                ?: throw IllegalStateException("Không tìm thấy dòng bán hàng này")

            if (oldEntry.productId != null && oldEntry.productId == newProductId) {
                // Cùng mặt hàng: tính phần chênh lệch cần trừ thêm hoặc hoàn trả kho
                val product = productDao.getById(oldEntry.productId)
                    ?: throw IllegalStateException("Mặt hàng không còn tồn tại trong kho")
                val delta = newQuantity - oldEntry.quantity
                if (delta > 0 && product.remainingQuantity < delta) {
                    throw IllegalStateException(
                        "Không đủ tồn kho để tăng số lượng! Chỉ còn thêm ${product.remainingQuantity}."
                    )
                }
                if (delta != 0) {
                    productDao.adjustRemainingQuantity(product.id, -delta)
                }
                val revenue = newSellingPrice * newQuantity
                val profit = (newSellingPrice - oldEntry.costPrice) * newQuantity
                saleEntryDao.update(
                    oldEntry.copy(
                        quantity = newQuantity,
                        sellingPrice = newSellingPrice,
                        revenue = revenue,
                        profit = profit,
                        note = newNote.trim()
                    )
                )
            } else {
                // Đổi sang mặt hàng khác (hoặc mặt hàng cũ đã bị xóa khỏi kho)
                if (oldEntry.productId != null) {
                    productDao.adjustRemainingQuantity(oldEntry.productId, oldEntry.quantity)
                }

                if (newProductId != null) {
                    val newProduct = productDao.getById(newProductId)
                        ?: throw IllegalStateException("Không tìm thấy mặt hàng mới")
                    if (newProduct.remainingQuantity < newQuantity) {
                        throw IllegalStateException(
                            "Không đủ hàng! '${newProduct.name}' chỉ còn ${newProduct.remainingQuantity}."
                        )
                    }
                    productDao.adjustRemainingQuantity(newProduct.id, -newQuantity)

                    val revenue = newSellingPrice * newQuantity
                    val profit = (newSellingPrice - newProduct.costPrice) * newQuantity
                    saleEntryDao.update(
                        oldEntry.copy(
                            productId = newProduct.id,
                            productName = newProduct.name,
                            quantity = newQuantity,
                            costPrice = newProduct.costPrice,
                            sellingPrice = newSellingPrice,
                            revenue = revenue,
                            profit = profit,
                            note = newNote.trim()
                        )
                    )
                } else {
                    // Mặt hàng cũ đã bị xóa khỏi kho, chỉ sửa SL/giá dựa trên snapshot giá gốc cũ
                    val revenue = newSellingPrice * newQuantity
                    val profit = (newSellingPrice - oldEntry.costPrice) * newQuantity
                    saleEntryDao.update(
                        oldEntry.copy(
                            quantity = newQuantity,
                            sellingPrice = newSellingPrice,
                            revenue = revenue,
                            profit = profit,
                            note = newNote.trim()
                        )
                    )
                }
            }
        }
    }

    /**
     * Xóa dòng bán hàng và tự động hoàn trả lại số lượng vào kho.
     */
    suspend fun deleteSaleEntry(entryId: Long): Result<Unit> = runCatching {
        database.withTransaction {
            val entry = saleEntryDao.getById(entryId) ?: return@withTransaction
            if (entry.productId != null) {
                productDao.adjustRemainingQuantity(entry.productId, entry.quantity)
            }
            saleEntryDao.deleteById(entryId)
        }
    }
}
