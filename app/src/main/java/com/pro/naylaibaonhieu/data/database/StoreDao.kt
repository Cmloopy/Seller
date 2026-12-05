package com.pro.naylaibaonhieu.data.database

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.pro.naylaibaonhieu.data.model.StoreEntity
import com.pro.naylaibaonhieu.data.model.StoreSummary
import kotlinx.coroutines.flow.Flow

@Dao
interface StoreDao {
    @Query(
        """
        SELECT s.id, s.name, s.description, s.createdAt,
            (SELECT COUNT(*) FROM products p WHERE p.storeId = s.id) AS productCount,
            (SELECT COALESCE(SUM(p.remainingQuantity), 0) FROM products p WHERE p.storeId = s.id) AS totalRemainingQuantity,
            (SELECT COALESCE(SUM(se.revenue), 0) FROM sale_entries se WHERE se.storeId = s.id) AS totalRevenue,
            (SELECT COALESCE(SUM(se.profit), 0) FROM sale_entries se WHERE se.storeId = s.id) AS totalProfit,
            (SELECT COALESCE(SUM(se.revenue), 0) FROM sale_entries se INNER JOIN daily_sheets ds ON se.sheetId = ds.id WHERE se.storeId = s.id AND ds.dateKey = :todayKey) AS todayRevenue,
            (SELECT COALESCE(SUM(se.profit), 0) FROM sale_entries se INNER JOIN daily_sheets ds ON se.sheetId = ds.id WHERE se.storeId = s.id AND ds.dateKey = :todayKey) AS todayProfit,
            (SELECT COUNT(*) FROM daily_sheets ds WHERE ds.storeId = s.id) AS sheetCount
        FROM stores s
        ORDER BY s.createdAt DESC
        """
    )
    fun observeStoreSummaries(todayKey: String): Flow<List<StoreSummary>>

    @Query(
        """
        SELECT s.id, s.name, s.description, s.createdAt,
            (SELECT COUNT(*) FROM products p WHERE p.storeId = s.id) AS productCount,
            (SELECT COALESCE(SUM(p.remainingQuantity), 0) FROM products p WHERE p.storeId = s.id) AS totalRemainingQuantity,
            (SELECT COALESCE(SUM(se.revenue), 0) FROM sale_entries se WHERE se.storeId = s.id) AS totalRevenue,
            (SELECT COALESCE(SUM(se.profit), 0) FROM sale_entries se WHERE se.storeId = s.id) AS totalProfit,
            (SELECT COALESCE(SUM(se.revenue), 0) FROM sale_entries se INNER JOIN daily_sheets ds ON se.sheetId = ds.id WHERE se.storeId = s.id AND ds.dateKey = :todayKey) AS todayRevenue,
            (SELECT COALESCE(SUM(se.profit), 0) FROM sale_entries se INNER JOIN daily_sheets ds ON se.sheetId = ds.id WHERE se.storeId = s.id AND ds.dateKey = :todayKey) AS todayProfit,
            (SELECT COUNT(*) FROM daily_sheets ds WHERE ds.storeId = s.id) AS sheetCount
        FROM stores s
        WHERE s.id = :storeId
        LIMIT 1
        """
    )
    fun observeStoreSummaryById(storeId: Long, todayKey: String): Flow<StoreSummary?>

    @Query("SELECT * FROM stores ORDER BY createdAt ASC")
    suspend fun getAllStoresSync(): List<StoreEntity>

    @Query("SELECT * FROM stores WHERE id = :storeId LIMIT 1")
    suspend fun getById(storeId: Long): StoreEntity?

    @Insert
    suspend fun insert(store: StoreEntity): Long

    @Update
    suspend fun update(store: StoreEntity)

    @Delete
    suspend fun delete(store: StoreEntity)

    @Query("DELETE FROM stores")
    suspend fun deleteAll()
}
