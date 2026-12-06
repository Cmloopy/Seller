package com.pro.naylaibaonhieu.data.repository

import com.pro.naylaibaonhieu.common.ImageStorageHelper
import com.pro.naylaibaonhieu.data.database.ProductDao
import com.pro.naylaibaonhieu.data.model.ProductEntity
import com.pro.naylaibaonhieu.data.model.ProductWithStats
import kotlinx.coroutines.flow.Flow

class ProductRepository(
    private val productDao: ProductDao
) {
    fun observeProductsWithStats(storeId: Long): Flow<List<ProductWithStats>> {
        return productDao.observeProductsWithStats(storeId)
    }

    fun observeProducts(storeId: Long): Flow<List<ProductEntity>> {
        return productDao.observeProducts(storeId)
    }

    suspend fun createProduct(
        storeId: Long,
        name: String,
        quantity: Int,
        costPrice: Long,
        sellingPrice: Long,
        imagePath: String = ""
    ): Long {
        val trimmedName = name.trim()
        require(trimmedName.isNotEmpty()) { "Tên hàng không được để trống" }
        require(quantity >= 0) { "Số lượng không hợp lệ" }
        require(costPrice >= 0) { "Giá gốc không hợp lệ" }
        require(sellingPrice >= 0) { "Giá bán không hợp lệ" }

        val isDuplicate = productDao.getProductsByStoreSync(storeId).any {
            it.name.trim().equals(trimmedName, ignoreCase = true)
        }
        require(!isDuplicate) { "Đã tồn tại loại vật phẩm này rồi" }

        return productDao.insert(
            ProductEntity(
                storeId = storeId,
                name = trimmedName,
                initialQuantity = quantity,
                remainingQuantity = quantity,
                costPrice = costPrice,
                sellingPrice = sellingPrice,
                imagePath = imagePath
            )
        )
    }

    suspend fun updateProduct(
        product: ProductEntity,
        name: String,
        remainingQuantity: Int,
        costPrice: Long,
        sellingPrice: Long,
        imagePath: String = product.imagePath
    ) {
        val trimmedName = name.trim()
        require(trimmedName.isNotEmpty()) { "Tên hàng không được để trống" }
        require(remainingQuantity >= 0) { "Số lượng còn lại không được âm" }
        require(costPrice >= 0) { "Giá gốc không hợp lệ" }
        require(sellingPrice >= 0) { "Giá bán không hợp lệ" }

        val isDuplicate = productDao.getProductsByStoreSync(product.storeId).any {
            it.id != product.id && it.name.trim().equals(trimmedName, ignoreCase = true)
        }
        require(!isDuplicate) { "Đã tồn tại loại vật phẩm này rồi" }

        val soldAlready = (product.initialQuantity - product.remainingQuantity).coerceAtLeast(0)
        val updatedInitial = remainingQuantity + soldAlready

        productDao.update(
            product.copy(
                name = trimmedName,
                initialQuantity = updatedInitial,
                remainingQuantity = remainingQuantity,
                costPrice = costPrice,
                sellingPrice = sellingPrice,
                imagePath = imagePath
            )
        )

        if (product.imagePath.isNotBlank() && product.imagePath != imagePath) {
            ImageStorageHelper.deleteImageQuietly(product.imagePath)
        }
    }

    suspend fun restockProduct(productId: Long, addedQuantity: Int) {
        require(addedQuantity > 0) { "Số lượng nhập thêm phải lớn hơn 0" }
        productDao.restockProduct(productId, addedQuantity)
    }

    suspend fun deleteProduct(product: ProductEntity) {
        productDao.delete(product)
        ImageStorageHelper.deleteImageQuietly(product.imagePath)
    }
}
