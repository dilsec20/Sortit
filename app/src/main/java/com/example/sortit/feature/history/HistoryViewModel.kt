package com.example.sortit.feature.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.sortit.core.model.ScanRecord
import com.example.sortit.data.repository.WasteRepository
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Calendar

data class HistorySection(
    val title: String,
    val records: List<ScanRecord>
)

data class HistoryUiState(
    val sections: List<HistorySection> = emptyList(),
    val totalCount: Int = 0
)

class HistoryViewModel(
    private val wasteRepository: WasteRepository
) : ViewModel() {

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    val uiState: StateFlow<HistoryUiState> = wasteRepository.scanHistoryFlow
        .map { records ->
            HistoryUiState(
                sections = groupByDate(records),
                totalCount = records.size
            )
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = HistoryUiState()
        )

    fun deleteRecord(id: Long) {
        viewModelScope.launch {
            wasteRepository.deleteScanRecord(id)
            _messages.emit("Removed item from history.")
        }
    }

    fun clearAllHistory() {
        viewModelScope.launch {
            wasteRepository.clearScanHistory()
            _messages.emit("Scan history cleared.")
        }
    }

    private fun groupByDate(records: List<ScanRecord>): List<HistorySection> {
        if (records.isEmpty()) return emptyList()
        val startOfToday = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val startOfYesterday = startOfToday - 86_400_000L

        val today = mutableListOf<ScanRecord>()
        val yesterday = mutableListOf<ScanRecord>()
        val earlier = mutableListOf<ScanRecord>()

        records.forEach { record ->
            when {
                record.timestampMillis >= startOfToday -> today.add(record)
                record.timestampMillis >= startOfYesterday -> yesterday.add(record)
                else -> earlier.add(record)
            }
        }

        return buildList {
            if (today.isNotEmpty()) add(HistorySection("Today", today))
            if (yesterday.isNotEmpty()) add(HistorySection("Yesterday", yesterday))
            if (earlier.isNotEmpty()) add(HistorySection("Earlier", earlier))
        }
    }

    class Factory(private val wasteRepository: WasteRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return HistoryViewModel(wasteRepository) as T
        }
    }
}
