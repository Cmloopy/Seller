package com.pro.naylaibaonhieu.backup

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pro.naylaibaonhieu.R
import com.pro.naylaibaonhieu.common.UiText
import com.pro.naylaibaonhieu.data.model.BackupData
import com.pro.naylaibaonhieu.data.model.BackupPreview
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

data class BackupUiState(
    val localStats: LocalStats = LocalStats(0, 0, 0, 0),
    val isBusy: Boolean = false
)

sealed interface BackupEvent {
    data class ExportReadyForSave(val jsonContent: String) : BackupEvent
    data class ExportReadyForShare(val jsonContent: String) : BackupEvent
    data class ImportPreviewReady(val data: BackupData, val preview: BackupPreview) : BackupEvent
    data class Message(val text: UiText) : BackupEvent
}

class BackupViewModel(
    private val backupRepository: BackupRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(BackupUiState())
    val uiState: StateFlow<BackupUiState> = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<BackupEvent>()
    val events: SharedFlow<BackupEvent> = _events.asSharedFlow()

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

    fun prepareExport(forShare: Boolean) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isBusy = true)
            runCatching {
                withContext(Dispatchers.IO) {
                    backupRepository.exportToJson()
                }
            }.onSuccess { json ->
                _uiState.value = _uiState.value.copy(isBusy = false)
                if (forShare) {
                    _events.emit(BackupEvent.ExportReadyForShare(json))
                } else {
                    _events.emit(BackupEvent.ExportReadyForSave(json))
                }
            }.onFailure { err ->
                _uiState.value = _uiState.value.copy(isBusy = false)
                _events.emit(
                    BackupEvent.Message(
                        err.message?.takeIf { it.isNotBlank() }?.let { UiText.Dynamic(it) }
                            ?: UiText.Resource(R.string.err_export_failed)
                    )
                )
            }
        }
    }

    fun parseBackupFile(jsonContent: String) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isBusy = true)
            val result = withContext(Dispatchers.IO) {
                backupRepository.parseBackupJson(jsonContent)
            }
            _uiState.value = _uiState.value.copy(isBusy = false)
            result.onSuccess { (data, preview) ->
                _events.emit(BackupEvent.ImportPreviewReady(data, preview))
            }.onFailure { err ->
                _events.emit(
                    BackupEvent.Message(
                        err.message?.takeIf { it.isNotBlank() }?.let { UiText.Dynamic(it) }
                            ?: UiText.Resource(R.string.err_invalid_backup_file)
                    )
                )
            }
        }
    }

    fun confirmImport(data: BackupData, replaceExisting: Boolean) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isBusy = true)
            val result = withContext(Dispatchers.IO) {
                backupRepository.importBackup(data, replaceExisting)
            }
            _uiState.value = _uiState.value.copy(isBusy = false)
            result.onSuccess { preview ->
                refreshLocalStats()
                _events.emit(
                    BackupEvent.Message(
                        UiText.Resource(
                            R.string.msg_import_success,
                            preview.storeCount,
                            preview.productCount,
                            preview.entryCount
                        )
                    )
                )
            }.onFailure { err ->
                _events.emit(
                    BackupEvent.Message(
                        err.message?.takeIf { it.isNotBlank() }?.let { UiText.Dynamic(it) }
                            ?: UiText.Resource(R.string.err_import_failed)
                    )
                )
            }
        }
    }
}
