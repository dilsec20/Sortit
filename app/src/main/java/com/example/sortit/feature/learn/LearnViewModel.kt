package com.example.sortit.feature.learn

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.sortit.core.model.CampusZone
import com.example.sortit.core.model.WasteCategory
import com.example.sortit.core.model.WasteGuideItem
import com.example.sortit.data.repository.WasteRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn

data class LearnUiState(
    val searchQuery: String = "",
    val selectedCategory: WasteCategory? = null,
    val items: List<WasteGuideItem> = emptyList(),
    val popularQuestions: List<WasteGuideItem> = emptyList(),
    val activeCampus: CampusZone? = null
)

@OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
class LearnViewModel(
    wasteRepository: WasteRepository
) : ViewModel() {

    private val searchQueryFlow = MutableStateFlow("")
    private val selectedCategoryFlow = MutableStateFlow<WasteCategory?>(null)

    private val searchedItemsFlow = searchQueryFlow
        .debounce(150L)
        .flatMapLatest { query -> wasteRepository.observeGuideItems(query) }

    val uiState: StateFlow<LearnUiState> = combine(
        searchQueryFlow,
        selectedCategoryFlow,
        searchedItemsFlow,
        wasteRepository.preferencesFlow,
        wasteRepository.campusZonesFlow
    ) { query, selectedCategory, items, prefs, zones ->
        val filtered = if (selectedCategory == null) {
            items
        } else {
            items.filter { it.category == selectedCategory }
        }
        val popular = items
            .filter { it.isPopularQuestion }
            .sortedByDescending { it.id == "guide_cup" }
        val activeCampus = zones.firstOrNull { it.id == prefs.selectedCampusId } ?: zones.firstOrNull()
        LearnUiState(
            searchQuery = query,
            selectedCategory = selectedCategory,
            items = filtered,
            popularQuestions = popular,
            activeCampus = activeCampus
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = LearnUiState()
    )

    fun onSearchQueryChange(query: String) {
        searchQueryFlow.value = query
    }

    fun onCategorySelected(category: WasteCategory?) {
        selectedCategoryFlow.value = category
    }

    class Factory(private val wasteRepository: WasteRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return LearnViewModel(wasteRepository) as T
        }
    }
}
