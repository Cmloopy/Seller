package com.pro.naylaibaonhieu.product

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pro.naylaibaonhieu.R
import com.pro.naylaibaonhieu.common.DateUtils
import com.pro.naylaibaonhieu.common.UiText
import com.pro.naylaibaonhieu.data.model.ProductEntity
import com.pro.naylaibaonhieu.data.model.ProductWithStats
import com.pro.naylaibaonhieu.data.repository.ProductRepository
import com.pro.naylaibaonhieu.data.repository.StoreRepository
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ProductListUiState(
    val storeName: String = "",
    val products: List<ProductWithStats> = emptyList(),
    val allProducts: List<ProductEntity> = emptyList(),
    val totalProductTypes: Int = 0,
    val totalRemainingQuantity: Int = 0,
    val totalImportValue: Long = 0L,
    val totalRevenue: Long = 0L,
    val totalProfit: Long = 0L,
    val isLoading: Boolean = true
)

class ProductListViewModel(
    private val storeId: Long,
    storeRepository: StoreRepository,
    private val productRepository: ProductRepository
) : ViewModel() {

    private val searchQueryFlow = MutableStateFlow("")
    private val _events = MutableSharedFlow<UiText>()
    val events: SharedFlow<UiText> = _events.asSharedFlow()

    val uiState: StateFlow<ProductListUiState> = combine(
        storeRepository.observeStoreSummaryById(storeId, DateUtils.todayKey()),
        productRepository.observeProductsWithStats(storeId),
        searchQueryFlow
    ) { storeSummary, allProducts, query ->
        val trimmed = query.trim().lowercase()
        val filtered = if (trimmed.isEmpty()) {
            allProducts
        } else {
            allProducts.filter {
                it.product.name.lowercase().contains(trimmed)
            }
        }

        ProductListUiState(
            storeName = storeSummary?.name ?: "",
            products = filtered,
            allProducts = allProducts.map { it.product },
            totalProductTypes = allProducts.size,
            totalRemainingQuantity = allProducts.sumOf { it.product.remainingQuantity },
            totalImportValue = allProducts.sumOf {
                it.product.remainingQuantity.toLong() * it.product.costPrice
            },
            totalRevenue = storeSummary?.totalRevenue ?: allProducts.sumOf { it.totalRevenue },
            totalProfit = storeSummary?.totalProfit ?: allProducts.sumOf { it.totalProfit },
            isLoading = false
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = ProductListUiState()
    )

    fun setSearchQuery(query: String) {
        searchQueryFlow.value = query
    }

    fun isDuplicateProductName(name: String, excludeProductId: Long? = null): Boolean {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return false
        return uiState.value.allProducts.any {
            it.id != excludeProductId && it.name.trim().equals(trimmed, ignoreCase = true)
        }
    }

    fun createProduct(
        name: String,
        quantity: Int,
        costPrice: Long,
        sellingPrice: Long,
        imagePath: String = ""
    ) {
        viewModelScope.launch {
            runCatching {
                productRepository.createProduct(
                    storeId = storeId,
                    name = name,
                    quantity = quantity,
                    costPrice = costPrice,
                    sellingPrice = sellingPrice,
                    imagePath = imagePath
                )
            }.onSuccess {
                _events.emit(UiText.Resource(R.string.msg_product_added, name))
            }.onFailure { err ->
                _events.emit(
                    err.message?.takeIf { it.isNotBlank() }?.let { UiText.Dynamic(it) }
                        ?: UiText.Resource(R.string.err_add_product)
                )
            }
        }
    }

    fun updateProduct(
        product: ProductEntity,
        name: String,
        remainingQuantity: Int,
        costPrice: Long,
        sellingPrice: Long,
        imagePath: String = product.imagePath
    ) {
        viewModelScope.launch {
            runCatching {
                productRepository.updateProduct(
                    product = product,
                    name = name,
                    remainingQuantity = remainingQuantity,
                    costPrice = costPrice,
                    sellingPrice = sellingPrice,
                    imagePath = imagePath
                )
            }.onSuccess {
                _events.emit(UiText.Resource(R.string.msg_product_updated, name))
            }.onFailure { err ->
                _events.emit(
                    err.message?.takeIf { it.isNotBlank() }?.let { UiText.Dynamic(it) }
                        ?: UiText.Resource(R.string.err_update_product)
                )
            }
        }
    }

    fun restockProduct(product: ProductEntity, addedQuantity: Int) {
        viewModelScope.launch {
            runCatching {
                productRepository.restockProduct(product.id, addedQuantity)
            }.onSuccess {
                _events.emit(UiText.Resource(R.string.msg_product_restocked, addedQuantity, product.name))
            }.onFailure { err ->
                _events.emit(
                    err.message?.takeIf { it.isNotBlank() }?.let { UiText.Dynamic(it) }
                        ?: UiText.Resource(R.string.err_restock)
                )
            }
        }
    }

    fun deleteProduct(product: ProductEntity) {
        viewModelScope.launch {
            runCatching {
                productRepository.deleteProduct(product)
            }.onSuccess {
                _events.emit(UiText.Resource(R.string.msg_product_deleted, product.name))
            }.onFailure { err ->
                _events.emit(
                    err.message?.takeIf { it.isNotBlank() }?.let { UiText.Dynamic(it) }
                        ?: UiText.Resource(R.string.err_delete_product)
                )
            }
        }
    }
}
