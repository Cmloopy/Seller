package com.pro.naylaibaonhieu.data.repository

import com.pro.naylaibaonhieu.common.DateUtils
import com.pro.naylaibaonhieu.data.database.DailySheetDao
import com.pro.naylaibaonhieu.data.database.StoreDao
import com.pro.naylaibaonhieu.data.model.DailySheetEntity
import com.pro.naylaibaonhieu.data.model.StoreEntity
import com.pro.naylaibaonhieu.data.model.StoreSummary
import kotlinx.coroutines.flow.Flow

class StoreRepository(
    private val storeDao: StoreDao,
    private val dailySheetDao: DailySheetDao
) {
    fun observeStoreSummaries(todayKey: String = DateUtils.todayKey()): Flow<List<StoreSummary>> {
        return storeDao.observeStoreSummaries(todayKey)
    }

    fun observeStoreSummaryById(
        storeId: Long,
        todayKey: String = DateUtils.todayKey()
    ): Flow<StoreSummary?> {
        return storeDao.observeStoreSummaryById(storeId, todayKey)
    }

    suspend fun getById(storeId: Long): StoreEntity? = storeDao.getById(storeId)

    suspend fun createStore(name: String, description: String): Long {
        val trimmedName = name.trim()
        require(trimmedName.isNotEmpty()) { "Tên phiếu không được để trống" }
        val storeId = storeDao.insert(
            StoreEntity(
                name = trimmedName,
                description = description.trim()
            )
        )
        // Tự động tạo sẵn bảng hôm nay cho phiếu mới
        dailySheetDao.insertIgnore(
            DailySheetEntity(
                storeId = storeId,
                dateKey = DateUtils.todayKey()
            )
        )
        return storeId
    }

    suspend fun updateStore(store: StoreEntity, newName: String, newDescription: String) {
        val trimmedName = newName.trim()
        require(trimmedName.isNotEmpty()) { "Tên phiếu không được để trống" }
        storeDao.update(
            store.copy(
                name = trimmedName,
                description = newDescription.trim()
            )
        )
    }

    suspend fun deleteStore(store: StoreEntity) {
        storeDao.delete(store)
    }
}
