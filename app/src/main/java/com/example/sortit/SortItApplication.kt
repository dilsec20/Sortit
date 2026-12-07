package com.example.sortit

import android.app.Application
import android.content.Context
import com.example.sortit.core.classifier.GeminiWasteClassifier
import com.example.sortit.core.classifier.HybridWasteClassifier
import com.example.sortit.core.classifier.OnDeviceWasteClassifier
import com.example.sortit.core.classifier.WasteClassifier
import com.example.sortit.core.util.SortItLogger
import com.example.sortit.data.local.SortItDataStore
import com.example.sortit.data.local.SortItDatabase
import com.example.sortit.data.repository.LocationRepository
import com.example.sortit.data.repository.WasteRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class AppContainer(context: Context) {
    private val appContext: Context = context.applicationContext
    private val database: SortItDatabase = SortItDatabase.getInstance(appContext)
    private val dataStore: SortItDataStore = SortItDataStore(appContext)
    private val classifier: WasteClassifier = HybridWasteClassifier(
        geminiClassifier = GeminiWasteClassifier(apiKey = BuildConfig.GEMINI_API_KEY),
        onDeviceFallback = OnDeviceWasteClassifier()
    )

    val wasteRepository: WasteRepository = WasteRepository(
        database = database,
        dataStore = dataStore,
        classifier = classifier
    )

    val locationRepository: LocationRepository = LocationRepository(appContext)
}

class SortItApplication : Application() {
    lateinit var container: AppContainer
        private set

    private val appScope = CoroutineScope(
        SupervisorJob() + Dispatchers.IO + SortItLogger.exceptionHandler("AppInit")
    )

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        appScope.launch {
            container.wasteRepository.ensureOfflineDataSeeded()
        }
    }
}
