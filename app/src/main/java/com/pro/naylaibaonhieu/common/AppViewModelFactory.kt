package com.pro.naylaibaonhieu.common

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.pro.naylaibaonhieu.NayLaiApplication
import com.pro.naylaibaonhieu.backup.BackupViewModel
import com.pro.naylaibaonhieu.home.HomeViewModel
import com.pro.naylaibaonhieu.product.ProductListViewModel
import com.pro.naylaibaonhieu.settings.SettingsViewModel
import com.pro.naylaibaonhieu.splash.SplashViewModel
import com.pro.naylaibaonhieu.store_detail.DailySheetDetailViewModel
import com.pro.naylaibaonhieu.store_detail.StoreDetailViewModel

class AppViewModelFactory(
    private val application: NayLaiApplication,
    private val storeId: Long = -1L,
    private val sheetId: Long = -1L,
    private val dateKey: String = ""
) : ViewModelProvider.Factory {

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return when {
            modelClass.isAssignableFrom(SplashViewModel::class.java) -> {
                SplashViewModel() as T
            }
            modelClass.isAssignableFrom(HomeViewModel::class.java) -> {
                HomeViewModel(application.storeRepository) as T
            }
            modelClass.isAssignableFrom(StoreDetailViewModel::class.java) -> {
                require(storeId > 0) { "storeId is required for StoreDetailViewModel" }
                StoreDetailViewModel(
                    storeId = storeId,
                    storeRepository = application.storeRepository,
                    productRepository = application.productRepository,
                    dailySheetRepository = application.dailySheetRepository
                ) as T
            }
            modelClass.isAssignableFrom(DailySheetDetailViewModel::class.java) -> {
                require(storeId > 0 && sheetId > 0) {
                    "storeId and sheetId are required for DailySheetDetailViewModel"
                }
                DailySheetDetailViewModel(
                    storeId = storeId,
                    sheetId = sheetId,
                    initialDateKey = dateKey,
                    storeRepository = application.storeRepository,
                    productRepository = application.productRepository,
                    dailySheetRepository = application.dailySheetRepository
                ) as T
            }
            modelClass.isAssignableFrom(ProductListViewModel::class.java) -> {
                require(storeId > 0) { "storeId is required for ProductListViewModel" }
                ProductListViewModel(
                    storeId = storeId,
                    storeRepository = application.storeRepository,
                    productRepository = application.productRepository
                ) as T
            }
            modelClass.isAssignableFrom(BackupViewModel::class.java) -> {
                BackupViewModel(application.backupRepository) as T
            }
            modelClass.isAssignableFrom(SettingsViewModel::class.java) -> {
                SettingsViewModel(application.backupRepository) as T
            }
            else -> throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}
