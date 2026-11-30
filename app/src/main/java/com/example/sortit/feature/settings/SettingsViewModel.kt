package com.example.sortit.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.sortit.core.model.CampusZone
import com.example.sortit.core.model.FeedbackReport
import com.example.sortit.core.model.UserPreferences
import com.example.sortit.core.model.WasteCategory
import com.example.sortit.data.repository.WasteRepository
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SettingsUiState(
    val preferences: UserPreferences = UserPreferences(),
    val campusZones: List<CampusZone> = emptyList(),
    val feedbackReports: List<FeedbackReport> = emptyList()
)

class SettingsViewModel(
    private val wasteRepository: WasteRepository
) : ViewModel() {

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    val uiState: StateFlow<SettingsUiState> = combine(
        wasteRepository.preferencesFlow,
        wasteRepository.campusZonesFlow,
        wasteRepository.feedbackReportsFlow
    ) { prefs, zones, reports ->
        SettingsUiState(
            preferences = prefs,
            campusZones = zones,
            feedbackReports = reports
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = SettingsUiState()
    )

    fun selectCampus(campusId: String) {
        viewModelScope.launch {
            wasteRepository.setSelectedCampus(campusId)
            _messages.emit("Campus disposal rules updated.")
        }
    }

    fun selectLanguage(language: String) {
        viewModelScope.launch {
            wasteRepository.setLanguage(language)
            _messages.emit("Language set to $language.")
        }
    }

    fun toggleOnDeviceOnly(enabled: Boolean) {
        viewModelScope.launch {
            wasteRepository.setOnDeviceOnlyMode(enabled)
        }
    }

    fun toggleKeepLocalHistory(enabled: Boolean) {
        viewModelScope.launch {
            wasteRepository.setKeepLocalHistory(enabled)
        }
    }

    fun submitWrongGuidanceReport(
        itemName: String,
        suggestedCategory: WasteCategory?,
        comment: String
    ) {
        viewModelScope.launch {
            wasteRepository.submitFeedback(
                scanRecordId = null,
                itemName = itemName.ifBlank { "General campus rule" },
                reportedCategory = null,
                suggestedCategory = suggestedCategory,
                comment = comment
            )
            _messages.emit("Thank you! Feedback saved for campus review.")
        }
    }

    fun clearScanHistory() {
        viewModelScope.launch {
            wasteRepository.clearScanHistory()
            _messages.emit("All local scan history cleared.")
        }
    }

    class Factory(private val wasteRepository: WasteRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return SettingsViewModel(wasteRepository) as T
        }
    }
}
