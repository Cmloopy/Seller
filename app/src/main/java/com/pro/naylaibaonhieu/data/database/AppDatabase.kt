package com.pro.naylaibaonhieu.data.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.pro.naylaibaonhieu.data.model.DailySheetEntity
import com.pro.naylaibaonhieu.data.model.ProductEntity
import com.pro.naylaibaonhieu.data.model.SaleEntryEntity
import com.pro.naylaibaonhieu.data.model.StoreEntity

@Database(
    entities = [
        StoreEntity::class,
        ProductEntity::class,
        DailySheetEntity::class,
        SaleEntryEntity::class
    ],
    version = 3,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun storeDao(): StoreDao
    abstract fun productDao(): ProductDao
    abstract fun dailySheetDao(): DailySheetDao
    abstract fun saleEntryDao(): SaleEntryDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "nay_lai_bao_nhieu.db"
                )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
