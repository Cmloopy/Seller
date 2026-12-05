package com.pro.naylaibaonhieu.store_detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pro.naylaibaonhieu.R
import com.pro.naylaibaonhieu.common.DateUtils
import com.pro.naylaibaonhieu.common.UiText
import com.pro.naylaibaonhieu.data.model.DailySheetWithTotals
import com.pro.naylaibaonhieu.data.model.ProductEntity
import com.pro.naylaibaonhieu.data.model.SaleEntryEntity
import com.pro.naylaibaonhieu.data.repository.DailySheetRepository
import com.pro.naylaibaonhieu.data.repository.ProductRepository
import com.pro.naylaibaonhieu.data.repository.SaleItemInput
import com.pro.naylaibaonhieu.data.repository.StoreRepository
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class GroupedSaleEntry(
    val key: String,
    val productId: Long?,
    val productName: String,
    val totalQuantity: Int,
    val totalRevenue: Long,
    val totalProfit: Long,
    val minSellingPrice: Long,
    val maxSellingPrice: Long,
    val notes: List<String>,
    val entries: List<SaleEntryEntity>
)

data class DailySheetDetailUiState(
    val storeName: String = "",
    val dateKey: String = "",
    val sheet: DailySheetWithTotals? = null,
    val entries: List<SaleEntryEntity> = emptyList(),
    val groupedEntries: List<GroupedSaleEntry> = emptyList(),
    val products: List<ProductEntity> = emptyList(),
    val isLoading: Boolean = true
) {
    val totalRevenue: Long
        get() = sheet?.totalRevenue ?: entries.sumOf { it.revenue }

    val totalProfit: Long
        get() = sheet?.totalProfit ?: entries.sumOf { it.profit }

    val totalQuantity: Int
        get() = sheet?.totalQuantitySold ?: entries.sumOf { it.quantity }
}

class DailySheetDetailViewModel(
    private val storeId: Long,
    private val sheetId: Long,
    private val initialDateKey: String,
    storeRepository: StoreRepository,
    productRepository: ProductRepository,
    private val dailySheetRepository: DailySheetRepository
) : ViewModel() {

    private val _events = MutableSharedFlow<UiText>()
    val events: SharedFlow<UiText> = _events.asSharedFlow()

    val uiState: StateFlow<DailySheetDetailUiState> = combine(
        storeRepository.observeStoreSummaryById(storeId, DateUtils.todayKey()),
        dailySheetRepository.observeSheetWithTotalsById(sheetId),
        dailySheetRepository.observeEntriesBySheet(sheetId),
        productRepository.observeProducts(storeId)
    ) { storeSummary, sheet, entries, products ->
        DailySheetDetailUiState(
            storeName = storeSummary?.name ?: "",
            dateKey = sheet?.dateKey ?: initialDateKey,
            sheet = sheet,
            entries = entries,
            groupedEntries = groupEntriesByProduct(entries),
            products = products,
            isLoading = false
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = DailySheetDetailUiState(dateKey = initialDateKey)
    )

    private fun groupEntriesByProduct(entries: List<SaleEntryEntity>): List<GroupedSaleEntry> {
        if (entries.isEmpty()) return emptyList()
        val groupedMap = LinkedHashMap<String, MutableList<SaleEntryEntity>>()
        entries.forEach { entry ->
            val key = entry.productId?.let { "id:$it" }
                ?: "name:${entry.productName.trim().lowercase()}"
            groupedMap.getOrPut(key) { mutableListOf() }.add(entry)
        }
        return groupedMap.map { (key, group) ->
            val first = group.first()
            GroupedSaleEntry(
                key = key,
                productId = first.productId,
                productName = first.productName,
                totalQuantity = group.sumOf { it.quantity },
                totalRevenue = group.sumOf { it.revenue },
                totalProfit = group.sumOf { it.profit },
                minSellingPrice = group.minOf { it.sellingPrice },
                maxSellingPrice = group.maxOf { it.sellingPrice },
                notes = group.map { it.note.trim() }.filter { it.isNotEmpty() }.distinct(),
                entries = group
            )
        }
    }

    fun recordSales(items: List<SaleItemInput>) {
        viewModelScope.launch {
            val prevToday = DateUtils.todayKey()
            val result = dailySheetRepository.recordSalesForCurrentTime(
                storeId = storeId,
                items = items
            )
            result.onSuccess { res ->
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

    fun updateSaleEntry(
        entryId: Long,
        newProductId: Long?,
        newQuantity: Int,
        newSellingPrice: Long,
        newNote: String
    ) {
        viewModelScope.launch {
            val result = dailySheetRepository.updateSaleEntry(
                entryId = entryId,
                newProductId = newProductId,
                newQuantity = newQuantity,
                newSellingPrice = newSellingPrice,
                newNote = newNote
            )
            result.onSuccess {
                _events.emit(UiText.Resource(R.string.msg_sale_updated))
            }.onFailure { err ->
                _events.emit(
                    err.message?.takeIf { it.isNotBlank() }?.let { UiText.Dynamic(it) }
                        ?: UiText.Resource(R.string.err_update_sale)
                )
            }
        }
    }

    fun deleteSaleEntry(entryId: Long) {
        viewModelScope.launch {
            val result = dailySheetRepository.deleteSaleEntry(entryId)
            result.onSuccess {
                _events.emit(UiText.Resource(R.string.msg_sale_deleted))
            }.onFailure { err ->
                _events.emit(
                    err.message?.takeIf { it.isNotBlank() }?.let { UiText.Dynamic(it) }
                        ?: UiText.Resource(R.string.err_delete_sale)
                )
            }
        }
    }
}
