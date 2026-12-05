package com.pro.naylaibaonhieu.store_detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pro.naylaibaonhieu.R
import com.pro.naylaibaonhieu.common.DateUtils
import com.pro.naylaibaonhieu.common.UiText
import com.pro.naylaibaonhieu.data.model.DailySheetWithTotals
import com.pro.naylaibaonhieu.data.model.ProductEntity
import com.pro.naylaibaonhieu.data.model.StoreSummary
import com.pro.naylaibaonhieu.data.repository.DailySheetRepository
import com.pro.naylaibaonhieu.data.repository.ProductRepository
import com.pro.naylaibaonhieu.data.repository.SaleItemInput
import com.pro.naylaibaonhieu.data.repository.StoreRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.YearMonth

data class StoreDetailUiState(
    val storeName: String = "",
    val storeDescription: String = "",
    val totalStoreRevenue: Long = 0L,
    val totalStoreProfit: Long = 0L,
    val totalRemainingStock: Int = 0,
    val productCount: Int = 0,
    val todayKey: String = DateUtils.todayKey(),
    val selectedFilterMonth: YearMonth? = null,
    val todaySheet: DailySheetWithTotals? = null,
    val gridItems: List<MonthlyGridItem> = emptyList(),
    val products: List<ProductEntity> = emptyList(),
    val isLoading: Boolean = true
)

@OptIn(ExperimentalCoroutinesApi::class)
class StoreDetailViewModel(
    private val storeId: Long,
    private val storeRepository: StoreRepository,
    productRepository: ProductRepository,
    private val dailySheetRepository: DailySheetRepository
) : ViewModel() {

    private val todayKeyFlow = MutableStateFlow(DateUtils.todayKey())
    private val filterMonthFlow = MutableStateFlow<YearMonth?>(null)

    private val _events = MutableSharedFlow<UiText>()
    val events: SharedFlow<UiText> = _events.asSharedFlow()

    private val storeSummaryFlow = todayKeyFlow.flatMapLatest { todayKey ->
        storeRepository.observeStoreSummaryById(storeId, todayKey)
    }

    private val sheetsFlow = dailySheetRepository.observeSheetsWithTotals(storeId)
    private val productsFlow = productRepository.observeProducts(storeId)

    val uiState: StateFlow<StoreDetailUiState> = combine(
        storeSummaryFlow,
        sheetsFlow,
        productsFlow,
        todayKeyFlow,
        filterMonthFlow
    ) { storeSummary: StoreSummary?, sheets: List<DailySheetWithTotals>, products: List<ProductEntity>, todayKey: String, filterMonth: YearMonth? ->
        val gridItems = MonthlySheetGridBuilder.buildGridItems(sheets, todayKey, filterMonth)
        val todaySheet = sheets.firstOrNull { it.dateKey == todayKey }

        StoreDetailUiState(
            storeName = storeSummary?.name ?: "",
            storeDescription = storeSummary?.description ?: "",
            totalStoreRevenue = storeSummary?.totalRevenue ?: 0L,
            totalStoreProfit = storeSummary?.totalProfit ?: 0L,
            totalRemainingStock = storeSummary?.totalRemainingQuantity ?: 0,
            productCount = storeSummary?.productCount ?: products.size,
            todayKey = todayKey,
            selectedFilterMonth = filterMonth,
            todaySheet = todaySheet,
            gridItems = gridItems,
            products = products,
            isLoading = false
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = StoreDetailUiState()
    )

    init {
        ensureTodaySheet()
    }

    fun setFilterMonth(yearMonth: YearMonth?) {
        filterMonthFlow.value = yearMonth
    }

    fun ensureTodaySheet() {
        viewModelScope.launch {
            val previousToday = todayKeyFlow.value
            val actualToday = DateUtils.todayKey()
            val dayChanged = previousToday != actualToday
            todayKeyFlow.value = actualToday

            dailySheetRepository.ensureTodaySheet(storeId)
            if (dayChanged) {
                _events.emit(
                    UiText.Resource(
                        R.string.msg_new_day_rollover,
                        DateUtils.formatDisplayDate(actualToday)
                    )
                )
            }
        }
    }

    fun recordSales(items: List<SaleItemInput>) {
        viewModelScope.launch {
            val prevToday = todayKeyFlow.value
            val result = dailySheetRepository.recordSalesForCurrentTime(
                storeId = storeId,
                items = items
            )
            result.onSuccess { res ->
                todayKeyFlow.value = res.dateKey
                if (prevToday != res.dateKey) {
                    _events.emit(
                        UiText.Resource(
                            R.string.msg_midnight_sale_rollover,
                            DateUtils.formatDisplayDate(res.dateKey)
                        )
                    )
                } else if (res.itemCount > 1) {
                    _events.emit(
                        UiText.Resource(
                            R.string.msg_multi_sale_saved,
                            res.itemCount,
                            DateUtils.formatDisplayDate(res.dateKey)
                        )
                    )
                } else {
                    _events.emit(
                        UiText.Resource(
                            R.string.msg_sale_saved,
                            DateUtils.formatDisplayDate(res.dateKey)
                        )
                    )
                }
            }.onFailure { err ->
                _events.emit(
                    err.message?.takeIf { it.isNotBlank() }?.let { UiText.Dynamic(it) }
                        ?: UiText.Resource(R.string.err_record_sale)
                )
            }
        }
    }

    fun recordSale(
        productId: Long,
        quantity: Int,
        sellingPriceOverride: Long?,
        note: String
    ) {
        recordSales(
            listOf(
                SaleItemInput(
                    productId = productId,
                    quantity = quantity,
                    sellingPriceOverride = sellingPriceOverride,
                    note = note
                )
            )
        )
    }
}
