package com.pro.naylaibaonhieu.data.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.pro.naylaibaonhieu.data.model.SaleEntryEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface SaleEntryDao {
    @Query("SELECT * FROM sale_entries WHERE sheetId = :sheetId ORDER BY soldAt DESC, id DESC")
    fun observeEntriesBySheet(sheetId: Long): Flow<List<SaleEntryEntity>>

    @Query("SELECT * FROM sale_entries WHERE id = :entryId LIMIT 1")
    suspend fun getById(entryId: Long): SaleEntryEntity?

    @Query("SELECT * FROM sale_entries WHERE sheetId = :sheetId ORDER BY soldAt ASC, id ASC")
    suspend fun getEntriesBySheetSync(sheetId: Long): List<SaleEntryEntity>

    @Query(
        """
        SELECT * FROM sale_entries
        WHERE sheetId = :sheetId
          AND productId = :productId
          AND sellingPrice = :sellingPrice
          AND costPrice = :costPrice
          AND note = ''
        LIMIT 1
        """
    )
    suspend fun findMergeableEntry(
        sheetId: Long,
        productId: Long,
        sellingPrice: Long,
        costPrice: Long
    ): SaleEntryEntity?

    @Insert
    suspend fun insert(entry: SaleEntryEntity): Long

    @Update
    suspend fun update(entry: SaleEntryEntity)

    @Query("DELETE FROM sale_entries WHERE id = :entryId")
    suspend fun deleteById(entryId: Long)

    @Query("SELECT COUNT(*) FROM sale_entries")
    suspend fun countAllSync(): Int
}
