package com.example.sortit.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.sortit.core.model.CampusZone
import com.example.sortit.core.model.ScanRecord
import com.example.sortit.core.model.WasteCategory
import com.example.sortit.data.repository.WasteRepository
import com.example.sortit.data.seed.CampusSeedData
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.util.Calendar

data class HomeUiState(
    val activeCampus: CampusZone? = null,
    val todaysTip: String = CampusSeedData.dailyTips.first(),
    val recentScan: ScanRecord? = null,
    val totalChecksCount: Int = 0,
    val categoryCounts: Map<WasteCategory, Int> = emptyMap()
)

class HomeViewModel(
    wasteRepository: WasteRepository
) : ViewModel() {

    private val tipIndex: Int = Calendar.getInstance().get(Calendar.DAY_OF_YEAR) % CampusSeedData.dailyTips.size

    val uiState: StateFlow<HomeUiState> = combine(
        wasteRepository.preferencesFlow,
        wasteRepository.campusZonesFlow,
        wasteRepository.latestScanFlow,
        wasteRepository.scanHistoryFlow
    ) { prefs, zones, latest, history ->
        val activeCampus = zones.firstOrNull { it.id == prefs.selectedCampusId } ?: zones.firstOrNull()
        val counts = history.groupingBy { it.category }.eachCount()
        HomeUiState(
            activeCampus = activeCampus,
            todaysTip = CampusSeedData.dailyTips[tipIndex],
            recentScan = latest,
            totalChecksCount = history.size,
            categoryCounts = counts
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = HomeUiState()
    )

    class Factory(private val wasteRepository: WasteRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return HomeViewModel(wasteRepository) as T
        }
    }
}
