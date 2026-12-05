package com.pro.naylaibaonhieu.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pro.naylaibaonhieu.R
import com.pro.naylaibaonhieu.common.DateUtils
import com.pro.naylaibaonhieu.common.UiText
import com.pro.naylaibaonhieu.data.model.StoreEntity
import com.pro.naylaibaonhieu.data.model.StoreSummary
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

data class HomeUiState(
    val stores: List<StoreSummary> = emptyList(),
    val todayDisplayDate: String = DateUtils.formatDisplayDate(DateUtils.todayKey()),
    val searchQuery: String = "",
    val isLoading: Boolean = true
)

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModel(
    private val storeRepository: StoreRepository
) : ViewModel() {

    private val todayKeyFlow = MutableStateFlow(DateUtils.todayKey())
    private val searchQueryFlow = MutableStateFlow("")

    private val _events = MutableSharedFlow<UiText>()
    val events: SharedFlow<UiText> = _events.asSharedFlow()

    private val allStoresFlow = todayKeyFlow.flatMapLatest { todayKey ->
        storeRepository.observeStoreSummaries(todayKey)
    }

    val uiState: StateFlow<HomeUiState> = combine(
        allStoresFlow,
        searchQueryFlow,
        todayKeyFlow
    ) { allStores, query, todayKey ->
        val trimmed = query.trim().lowercase()
        val filtered = if (trimmed.isEmpty()) {
            allStores
        } else {
            allStores.filter {
                it.name.lowercase().contains(trimmed) ||
                    it.description.lowercase().contains(trimmed)
            }
        }

        HomeUiState(
            stores = filtered,
            todayDisplayDate = DateUtils.formatDisplayDate(todayKey),
            searchQuery = query,
            isLoading = false
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = HomeUiState()
    )

    fun refreshTodayDate() {
        val current = DateUtils.todayKey()
        if (todayKeyFlow.value != current) {
            todayKeyFlow.value = current
        }
    }

    fun setSearchQuery(query: String) {
        searchQueryFlow.value = query
    }

    fun createStore(name: String, description: String) {
        viewModelScope.launch {
            runCatching {
                storeRepository.createStore(name, description)
            }.onSuccess {
                _events.emit(UiText.Resource(R.string.msg_store_created, name))
            }.onFailure { err ->
                _events.emit(
                    err.message?.takeIf { it.isNotBlank() }?.let { UiText.Dynamic(it) }
                        ?: UiText.Resource(R.string.err_create_store)
                )
            }
        }
    }

    fun updateStore(summary: StoreSummary, newName: String, newDescription: String) {
        viewModelScope.launch {
            runCatching {
                val entity = StoreEntity(
                    id = summary.id,
                    name = summary.name,
                    description = summary.description,
                    createdAt = summary.createdAt
                )
                storeRepository.updateStore(entity, newName, newDescription)
            }.onSuccess {
                _events.emit(UiText.Resource(R.string.msg_store_updated, newName))
            }.onFailure { err ->
                _events.emit(
                    err.message?.takeIf { it.isNotBlank() }?.let { UiText.Dynamic(it) }
                        ?: UiText.Resource(R.string.err_update_store)
                )
            }
        }
    }

    fun deleteStore(summary: StoreSummary) {
        viewModelScope.launch {
            runCatching {
                val entity = StoreEntity(
                    id = summary.id,
                    name = summary.name,
                    description = summary.description,
                    createdAt = summary.createdAt
                )
                storeRepository.deleteStore(entity)
            }.onSuccess {
                _events.emit(UiText.Resource(R.string.msg_store_deleted, summary.name))
            }.onFailure { err ->
                _events.emit(
                    err.message?.takeIf { it.isNotBlank() }?.let { UiText.Dynamic(it) }
                        ?: UiText.Resource(R.string.err_delete_store)
                )
            }
        }
    }
}
