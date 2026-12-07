package com.example.sortit.feature.scan

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.sortit.BuildConfig
import com.example.sortit.core.model.ScanSource
import com.example.sortit.core.util.SortItLogger
import com.example.sortit.data.repository.WasteRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ScanUiState(
    val isCameraActive: Boolean = false,
    val isAnalyzing: Boolean = false,
    val statusText: String = "Place one waste item in the frame",
    val errorMessage: String? = null,
    val isGeminiAiEnabled: Boolean = BuildConfig.GEMINI_API_KEY.isNotBlank()
)

sealed interface ScanEvent {
    data class NavigateToResult(val scanId: Long) : ScanEvent
    data class ShowMessage(val message: String) : ScanEvent
}

class ScanViewModel(
    private val wasteRepository: WasteRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(ScanUiState())
    val uiState: StateFlow<ScanUiState> = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<ScanEvent>(extraBufferCapacity = 4)
    val events: SharedFlow<ScanEvent> = _events.asSharedFlow()

    private var activeJob: Job? = null

    init {
        viewModelScope.launch {
            wasteRepository.preferencesFlow.collect { prefs ->
                _uiState.update {
                    it.copy(
                        isGeminiAiEnabled = BuildConfig.GEMINI_API_KEY.isNotBlank() && !prefs.onDeviceOnlyMode
                    )
                }
            }
        }
    }

    fun setCameraActive(active: Boolean) {
        _uiState.update { it.copy(isCameraActive = active, errorMessage = null) }
    }

    fun analyzeCapturedBitmap(bitmap: Bitmap) {
        launchAnalysis(source = ScanSource.CAMERA, statusLabel = "Analyzing captured waste item...") {
            wasteRepository.classifyAndSaveScan(
                bitmap = bitmap,
                itemHint = null,
                source = ScanSource.CAMERA
            )
        }
    }

    fun analyzeGalleryImage(context: Context, uri: Uri) {
        launchAnalysis(source = ScanSource.GALLERY, statusLabel = "Reading gallery photo...") {
            val bitmap = wasteRepository.decodeBitmapFromUri(context, uri)
            if (bitmap == null) {
                throw IllegalStateException("Could not decode the selected image.")
            }
            wasteRepository.classifyAndSaveScan(
                bitmap = bitmap,
                itemHint = null,
                source = ScanSource.GALLERY,
                imageUri = uri.toString()
            )
        }
    }

    fun analyzeSampleItem(sampleName: String) {
        launchAnalysis(source = ScanSource.SAMPLE, statusLabel = "Checking \"$sampleName\"...") {
            wasteRepository.classifyAndSaveScan(
                bitmap = null,
                itemHint = sampleName,
                source = ScanSource.SAMPLE
            )
        }
    }

    fun cancelActiveScan() {
        activeJob?.cancel()
        _uiState.update {
            it.copy(
                isAnalyzing = false,
                statusText = "Scan cancelled. Place one item in the frame."
            )
        }
    }

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    private fun launchAnalysis(
        source: ScanSource,
        statusLabel: String,
        block: suspend () -> Long
    ) {
        activeJob?.cancel()
        activeJob = viewModelScope.launch(SortItLogger.exceptionHandler("ScanVM")) {
            _uiState.update {
                it.copy(
                    isAnalyzing = true,
                    statusText = statusLabel,
                    errorMessage = null
                )
            }
            try {
                val scanId = block()
                _uiState.update {
                    it.copy(
                        isAnalyzing = false,
                        statusText = "Place one waste item in the frame"
                    )
                }
                _events.emit(ScanEvent.NavigateToResult(scanId))
            } catch (ce: CancellationException) {
                SortItLogger.d("ScanVM", "Scan cancelled for $source")
                throw ce
            } catch (e: Exception) {
                SortItLogger.e("ScanVM", "Classification failed", e)
                _uiState.update {
                    it.copy(
                        isAnalyzing = false,
                        errorMessage = e.message ?: "Unable to analyze photo."
                    )
                }
                _events.emit(ScanEvent.ShowMessage("Analysis failed. Try another photo or the Waste Guide."))
            }
        }
    }

    class Factory(private val wasteRepository: WasteRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return ScanViewModel(wasteRepository) as T
        }
    }
}
