package com.example.sortit.feature.result

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.CreationExtras
import com.example.sortit.core.model.ScanRecord
import com.example.sortit.core.model.WasteCategory
import com.example.sortit.data.repository.WasteRepository
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ResultUiState(
    val record: ScanRecord? = null,
    val showExplanation: Boolean = false,
    val isLoading: Boolean = true
)

sealed interface ResultEvent {
    data class ShowMessage(val message: String) : ResultEvent
    data object NavigateToGuide : ResultEvent
}

class ResultViewModel(
    savedStateHandle: SavedStateHandle,
    private val wasteRepository: WasteRepository
) : ViewModel() {

    private val scanId: Long = savedStateHandle.get<Long>("scanId") ?: -1L
    private val showExplanationState = MutableStateFlow(false)

    private val _events = MutableSharedFlow<ResultEvent>(extraBufferCapacity = 4)
    val events: SharedFlow<ResultEvent> = _events.asSharedFlow()

    val uiState: StateFlow<ResultUiState> = combine(
        wasteRepository.observeScanById(scanId),
        showExplanationState
    ) { record, showWhy ->
        ResultUiState(
            record = record,
            showExplanation = showWhy,
            isLoading = false
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = ResultUiState()
    )

    fun toggleExplanation() {
        showExplanationState.value = !showExplanationState.value
    }

    fun confirmResult() {
        val current = uiState.value.record ?: return
        viewModelScope.launch {
            wasteRepository.confirmScanResult(current.id, confirmed = true)
            _events.emit(ResultEvent.ShowMessage("Thanks! Confirmed ${current.category.shortLabel}."))
        }
    }

    fun chooseNotSure() {
        val current = uiState.value.record ?: return
        viewModelScope.launch {
            wasteRepository.markScanUnsure(current.id)
            _events.emit(ResultEvent.ShowMessage("Marked as unsure — opening Waste Guide."))
            _events.emit(ResultEvent.NavigateToGuide)
        }
    }

    fun submitIncorrectReport(suggestedCategory: WasteCategory, comment: String) {
        val current = uiState.value.record ?: return
        viewModelScope.launch {
            wasteRepository.submitFeedback(
                scanRecordId = current.id,
                itemName = current.itemName,
                reportedCategory = current.category,
                suggestedCategory = suggestedCategory,
                comment = comment
            )
            _events.emit(ResultEvent.ShowMessage("Report saved locally to improve campus guidance."))
        }
    }

    class Factory(private val wasteRepository: WasteRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>, extras: CreationExtras): T {
            val savedStateHandle = extras.createSavedStateHandle()
            return ResultViewModel(savedStateHandle, wasteRepository) as T
        }
    }
}
