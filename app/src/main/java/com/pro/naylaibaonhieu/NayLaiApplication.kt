package com.pro.naylaibaonhieu

import android.app.Application
import com.pro.naylaibaonhieu.common.LocaleHelper
import com.pro.naylaibaonhieu.data.database.AppDatabase
import com.pro.naylaibaonhieu.data.repository.BackupRepository
import com.pro.naylaibaonhieu.data.repository.DailySheetRepository
import com.pro.naylaibaonhieu.data.repository.ProductRepository
import com.pro.naylaibaonhieu.data.repository.StoreRepository

class NayLaiApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        LocaleHelper.applySavedLocale(this)
    }

    val database: AppDatabase by lazy { AppDatabase.getInstance(this) }

    val storeRepository: StoreRepository by lazy {
        StoreRepository(database.storeDao(), database.dailySheetDao())
    }

    val productRepository: ProductRepository by lazy {
        ProductRepository(database.productDao())
    }

    val dailySheetRepository: DailySheetRepository by lazy {
        DailySheetRepository(
            database = database,
            dailySheetDao = database.dailySheetDao(),
            saleEntryDao = database.saleEntryDao(),
            productDao = database.productDao()
        )
    }

    val backupRepository: BackupRepository by lazy {
        BackupRepository(
            context = this,
            database = database,
            storeDao = database.storeDao(),
            productDao = database.productDao(),
            dailySheetDao = database.dailySheetDao(),
            saleEntryDao = database.saleEntryDao()
        )
    }
}
