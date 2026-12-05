package com.pro.naylaibaonhieu.data.database

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.pro.naylaibaonhieu.data.model.ProductEntity
import com.pro.naylaibaonhieu.data.model.ProductWithStats
import kotlinx.coroutines.flow.Flow

@Dao
interface ProductDao {
    @Query(
        """
        SELECT p.*,
            (SELECT COALESCE(SUM(se.quantity), 0) FROM sale_entries se WHERE se.productId = p.id) AS soldQuantity,
            (SELECT COALESCE(SUM(se.revenue), 0) FROM sale_entries se WHERE se.productId = p.id) AS totalRevenue,
            (SELECT COALESCE(SUM(se.profit), 0) FROM sale_entries se WHERE se.productId = p.id) AS totalProfit
        FROM products p
        WHERE p.storeId = :storeId
        ORDER BY p.createdAt DESC
        """
    )
    fun observeProductsWithStats(storeId: Long): Flow<List<ProductWithStats>>

    @Query("SELECT * FROM products WHERE storeId = :storeId ORDER BY name ASC")
    fun observeProducts(storeId: Long): Flow<List<ProductEntity>>

    @Query("SELECT * FROM products WHERE storeId = :storeId ORDER BY createdAt ASC")
    suspend fun getProductsByStoreSync(storeId: Long): List<ProductEntity>

    @Query("SELECT * FROM products WHERE id = :productId LIMIT 1")
    suspend fun getById(productId: Long): ProductEntity?

    @Insert
    suspend fun insert(product: ProductEntity): Long

    @Update
    suspend fun update(product: ProductEntity)

    @Delete
    suspend fun delete(product: ProductEntity)

    @Query("UPDATE products SET remainingQuantity = remainingQuantity + :delta WHERE id = :productId")
    suspend fun adjustRemainingQuantity(productId: Long, delta: Int)

    @Query(
        """
        UPDATE products
        SET initialQuantity = initialQuantity + :addedQuantity,
            remainingQuantity = remainingQuantity + :addedQuantity
        WHERE id = :productId
        """
    )
    suspend fun restockProduct(productId: Long, addedQuantity: Int)

    @Query("SELECT COUNT(*) FROM products")
    suspend fun countAllSync(): Int
}
