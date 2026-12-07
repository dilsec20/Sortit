package com.example.sortit.feature.map

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.sortit.core.model.CampusZone
import com.example.sortit.core.model.NearbyBinUi
import com.example.sortit.core.model.WasteCategory
import com.example.sortit.core.util.GeoUtils
import com.example.sortit.core.util.SortItLogger
import com.example.sortit.data.repository.LocationRepository
import com.example.sortit.data.repository.StudentLocation
import com.example.sortit.data.repository.WasteRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class CampusMapUiState(
    val activeCampus: CampusZone? = null,
    val studentLocation: StudentLocation? = null,
    val hasLocationPermission: Boolean = false,
    val isLocating: Boolean = false,
    val selectedCategory: WasteCategory? = null,
    val bins: List<NearbyBinUi> = emptyList(),
    val showGoogleMap: Boolean = true,
    val selectedBinId: String? = null
)

class CampusMapViewModel(
    wasteRepository: WasteRepository,
    private val locationRepository: LocationRepository
) : ViewModel() {

    private val hasPermissionFlow = MutableStateFlow(false)
    private val isLocatingFlow = MutableStateFlow(false)
    private val studentLocationFlow = MutableStateFlow<StudentLocation?>(null)
    private val selectedCategoryFlow = MutableStateFlow<WasteCategory?>(null)
    private val showGoogleMapFlow = MutableStateFlow(true)
    private val selectedBinIdFlow = MutableStateFlow<String?>(null)

    private var locationUpdatesJob: Job? = null

    val uiState: StateFlow<CampusMapUiState> = combine(
        wasteRepository.preferencesFlow,
        wasteRepository.campusZonesFlow,
        wasteRepository.allBinsFlow,
        combine(
            hasPermissionFlow,
            isLocatingFlow,
            studentLocationFlow,
            selectedCategoryFlow,
            combine(showGoogleMapFlow, selectedBinIdFlow) { googleMap, binId -> googleMap to binId }
        ) { hasPerm, locating, loc, category, mapAndBin ->
            LocationControls(hasPerm, locating, loc, category, mapAndBin.first, mapAndBin.second)
        }
    ) { prefs, zones, allBins, controls ->
        val activeCampus = zones.firstOrNull { it.id == prefs.selectedCampusId } ?: zones.firstOrNull()
        val refLat = controls.location?.latitude ?: activeCampus?.centerLat
        val refLng = controls.location?.longitude ?: activeCampus?.centerLng

        val filteredBins = allBins
            .filter { bin ->
                controls.selectedCategory == null || controls.selectedCategory in bin.acceptedCategories
            }
            .map { bin ->
                val dist = if (refLat != null && refLng != null) {
                    GeoUtils.distanceMeters(refLat, refLng, bin.latitude, bin.longitude)
                } else {
                    null
                }
                NearbyBinUi(bin = bin, distanceMeters = dist)
            }
            .sortedBy { it.distanceMeters ?: Double.MAX_VALUE }

        CampusMapUiState(
            activeCampus = activeCampus,
            studentLocation = controls.location,
            hasLocationPermission = controls.hasPermission,
            isLocating = controls.isLocating,
            selectedCategory = controls.selectedCategory,
            bins = filteredBins,
            showGoogleMap = controls.showGoogleMap,
            selectedBinId = controls.selectedBinId
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = CampusMapUiState()
    )

    fun onPermissionResult(granted: Boolean) {
        hasPermissionFlow.value = granted
        if (granted) {
            refreshLocation()
            startLocationUpdates()
        }
    }

    fun refreshLocation() {
        if (!hasPermissionFlow.value) return
        viewModelScope.launch(SortItLogger.exceptionHandler("CampusMapVM")) {
            isLocatingFlow.value = true
            val loc = locationRepository.getLastKnownLocation()
            if (loc != null) {
                studentLocationFlow.value = loc
            }
            isLocatingFlow.value = false
        }
    }

    private fun startLocationUpdates() {
        locationUpdatesJob?.cancel()
        locationUpdatesJob = viewModelScope.launch {
            locationRepository.observeLocationUpdates()
                .catch { e -> SortItLogger.w("CampusMapVM", "Location stream error: ${e.message}") }
                .collect { update ->
                    val label = studentLocationFlow.value?.addressLabel
                        ?: locationRepository.reverseGeocode(update.latitude, update.longitude)
                    studentLocationFlow.value = update.copy(addressLabel = label)
                }
        }
    }

    fun stopLocationUpdates() {
        locationUpdatesJob?.cancel()
        locationUpdatesJob = null
    }

    fun selectCategory(category: WasteCategory?) {
        selectedCategoryFlow.value = category
    }

    fun toggleMapMode(useGoogleMap: Boolean) {
        showGoogleMapFlow.value = useGoogleMap
    }

    fun focusBin(binId: String) {
        selectedBinIdFlow.value = binId
    }

    private data class LocationControls(
        val hasPermission: Boolean,
        val isLocating: Boolean,
        val location: StudentLocation?,
        val selectedCategory: WasteCategory?,
        val showGoogleMap: Boolean,
        val selectedBinId: String?
    )

    class Factory(
        private val wasteRepository: WasteRepository,
        private val locationRepository: LocationRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return CampusMapViewModel(wasteRepository, locationRepository) as T
        }
    }
}
