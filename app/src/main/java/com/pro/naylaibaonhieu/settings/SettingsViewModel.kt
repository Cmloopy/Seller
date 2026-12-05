package com.pro.naylaibaonhieu.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pro.naylaibaonhieu.R
import com.pro.naylaibaonhieu.common.UiText
import com.pro.naylaibaonhieu.data.repository.BackupRepository
import com.pro.naylaibaonhieu.data.repository.LocalStats
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class SettingsUiState(
    val localStats: LocalStats = LocalStats(0, 0, 0, 0),
    val isBusy: Boolean = false
)

class SettingsViewModel(
    private val backupRepository: BackupRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<UiText>()
    val events: SharedFlow<UiText> = _events.asSharedFlow()

    init {
        refreshLocalStats()
    }

    fun refreshLocalStats() {
        viewModelScope.launch {
            val stats = withContext(Dispatchers.IO) {
                backupRepository.getLocalStats()
            }
            _uiState.value = _uiState.value.copy(localStats = stats)
        }
    }

    fun clearAllData() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isBusy = true)
            val result = withContext(Dispatchers.IO) {
                backupRepository.clearAllData()
            }
            _uiState.value = _uiState.value.copy(isBusy = false)
            result.onSuccess {
                refreshLocalStats()
                _events.emit(UiText.Resource(R.string.msg_all_data_cleared))
            }.onFailure { err ->
                _events.emit(
                    err.message?.takeIf { it.isNotBlank() }?.let { UiText.Dynamic(it) }
                        ?: UiText.Resource(R.string.err_clear_data)
                )
            }
        }
    }
}
