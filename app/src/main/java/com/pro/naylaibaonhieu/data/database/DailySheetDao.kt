package com.pro.naylaibaonhieu.data.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.pro.naylaibaonhieu.data.model.DailySheetEntity
import com.pro.naylaibaonhieu.data.model.DailySheetWithTotals
import kotlinx.coroutines.flow.Flow

@Dao
interface DailySheetDao {
    @Query(
        """
        SELECT ds.id, ds.storeId, ds.dateKey, ds.createdAt,
            (SELECT COUNT(*) FROM sale_entries se WHERE se.sheetId = ds.id) AS entryCount,
            (SELECT COALESCE(SUM(se.quantity), 0) FROM sale_entries se WHERE se.sheetId = ds.id) AS totalQuantitySold,
            (SELECT COALESCE(SUM(se.revenue), 0) FROM sale_entries se WHERE se.sheetId = ds.id) AS totalRevenue,
            (SELECT COALESCE(SUM(se.profit), 0) FROM sale_entries se WHERE se.sheetId = ds.id) AS totalProfit
        FROM daily_sheets ds
        WHERE ds.storeId = :storeId
        ORDER BY ds.dateKey DESC
        """
    )
    fun observeSheetsWithTotals(storeId: Long): Flow<List<DailySheetWithTotals>>

    @Query(
        """
        SELECT ds.id, ds.storeId, ds.dateKey, ds.createdAt,
            (SELECT COUNT(*) FROM sale_entries se WHERE se.sheetId = ds.id) AS entryCount,
            (SELECT COALESCE(SUM(se.quantity), 0) FROM sale_entries se WHERE se.sheetId = ds.id) AS totalQuantitySold,
            (SELECT COALESCE(SUM(se.revenue), 0) FROM sale_entries se WHERE se.sheetId = ds.id) AS totalRevenue,
            (SELECT COALESCE(SUM(se.profit), 0) FROM sale_entries se WHERE se.sheetId = ds.id) AS totalProfit
        FROM daily_sheets ds
        WHERE ds.id = :sheetId
        LIMIT 1
        """
    )
    fun observeSheetWithTotalsById(sheetId: Long): Flow<DailySheetWithTotals?>

    @Query("SELECT * FROM daily_sheets WHERE storeId = :storeId AND dateKey = :dateKey LIMIT 1")
    suspend fun getByStoreAndDate(storeId: Long, dateKey: String): DailySheetEntity?

    @Query("SELECT * FROM daily_sheets WHERE id = :sheetId LIMIT 1")
    suspend fun getById(sheetId: Long): DailySheetEntity?

    @Query("SELECT * FROM daily_sheets WHERE storeId = :storeId ORDER BY dateKey ASC")
    suspend fun getSheetsByStoreSync(storeId: Long): List<DailySheetEntity>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIgnore(sheet: DailySheetEntity): Long

    @Query("SELECT COUNT(*) FROM daily_sheets")
    suspend fun countAllSync(): Int
}
