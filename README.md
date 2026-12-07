# SortIt — Smart Waste Segregation for Campus

An offline-first Android application built with **Kotlin**, **Jetpack Compose**, and **Material 3** that helps campus students identify everyday waste items, choose the right disposal bin, learn local campus rules, and locate nearby campus sorting stations.

Designed from the **SortIt Project Presentation** and mapped to **CSE226: Android App Deployment (Units I–VI)**.

---

## 1. What Was Built (Screens & User Flow)

| Screen | PPT Mockup | Key Functionality |
|---|---|---|
| **Home** (`HomeScreen`) | Mockup 1 | Primary actions (*Scan an item*, *Waste guide*, *Find nearest campus bin*), daily sustainability tip (`TODAY'S TIP`), latest `RECENT CHECK` card, and 4 campus bin category cards. |
| **Scan** (`ScanScreen`) | Mockup 2 | Requests `CAMERA` permission only when starting a scan, runs live **CameraX** preview + capture, supports **Gallery Photo Picker**, displays privacy notice, and provides offline sample chips (*Plastic bottle*, *Banana peel*, *Snack wrapper*, *Disposable coffee cup*, *Used battery*). |
| **Result** (`ResultScreen`) | Mockup 3 | Shows classified item, category badge, confidence pill, recommended action, campus rule, expandable *"Why this category?"*, **Low-confidence rule** (*Check guide* / *"I'm not sure"*), bin confirmation, and *"Report an incorrect result"* bottom sheet. |
| **Learn** (`LearnScreen`) | Mockup 4 | Real-time debounced search, category filters (`Wet`, `Dry`, `Recyclable`, `Hazardous`), featured **Popular Question** (*"Can I recycle this cup?"*), hazardous drop-off alert, and item detail bottom sheet. |
| **History** (`HistoryScreen`) | Mockup 5 | Date-grouped scan history (`Today`, `Yesterday`, `Earlier`) stored locally in Room, tap-to-reopen result, single-item delete, and clear-history confirmation dialog. |
| **Campus Bins** (`CampusMapScreen`) | Unit V Extension | Runtime location permission, **Fused Location Provider** + **Geocoder** address lookup, distance-sorted campus bins, offline **Campus Radar** canvas map, and **Google Maps Compose** toggle. |
| **Settings & Feedback** (`SettingsScreen`) | Mockup 6 | Select campus zone rules, language preference, photo privacy dialog (*"How images are used"*), on-device/history toggles, *"Report wrong guidance"* sheet, and clear-history confirmation. |

---

## 2. CSE226 Concepts Used (For Presentation Explanation)

### Unit I — Advanced Jetpack Compose UI Development
- **Material 3 Components**: `Scaffold`, `NavigationBar`, `CenterAlignedTopAppBar`, `Card`, `OutlinedCard`, `FilterChip`, `AssistChip`, `SingleChoiceSegmentedButtonRow`, `Switch`, `ListItem`.
- **Bottom Sheets & Dialogs**: `ModalBottomSheet` in `ResultScreen`, `LearnScreen`, and `SettingsScreen`; `AlertDialog` for campus/language selection, privacy explanation, and destructive clear-history confirmations.
- **Side Effects**:
  - `LaunchedEffect`: Collects one-shot `SharedFlow` events (navigation & snackbars) and checks initial runtime permissions.
  - `DisposableEffect`: Binds/unbinds CameraX (`ProcessCameraProvider.unbindAll()`) in `ScanScreen` and stops location updates (`stopLocationUpdates()`) in `CampusMapScreen`.
  - `SideEffect`: Logs the active navigation route via `SortItLogger` in `SortItApp`.
- **Compose Animation APIs**: `AnimatedVisibility` (analyzing overlay, low-confidence warning, expandable explanation), `rememberInfiniteTransition` + `animateFloat` (scanning frame pulse).

### Unit II — Kotlin Coroutines & Reactive Programming
- **Dispatchers & Structured Concurrency**:
  - `Dispatchers.Default` in `OnDeviceWasteClassifier` for image feature analysis.
  - `Dispatchers.IO` in `WasteRepository`, `LocationRepository`, and `SortItApplication` seeding.
  - `viewModelScope` and cancellable `Job` tracking (`activeJob` in `ScanViewModel`, `locationUpdatesJob` in `CampusMapViewModel`).
- **Cancellation, Timeouts & Exception Handling**: `withTimeoutOrNull(4_000L)` in `OnDeviceWasteClassifier`, explicit `CancellationException` rethrow in `ScanViewModel`, and `CoroutineExceptionHandler` via `SortItLogger.exceptionHandler(...)`.
- **Flow, StateFlow & SharedFlow**:
  - `StateFlow` via `stateIn(..., SharingStarted.WhileSubscribed(5_000L), ...)` for UI state in ViewModels.
  - `SharedFlow` for one-time UI events (`ScanEvent`, `ResultEvent`, snackbar messages).
  - `callbackFlow` in `LocationRepository.observeLocationUpdates()` wrapping `FusedLocationProviderClient` callbacks.
  - Flow operators: `combine`, `map`, `debounce(150L)`, `flatMapLatest`, `catch`.

### Unit III — Android Architecture Components
- **MVVM + Clean Package Structure**: `ui/`, `feature/`, `data/`, `core/`.
- **Lifecycle-Aware State Collection**: `collectAsStateWithLifecycle()` across screens + `LocalLifecycleOwner` for CameraX binding.
- **State Hoisting & `SavedStateHandle`**: `ResultViewModel` reads navigation argument `scanId` from `SavedStateHandle`.
- **Repository Pattern & Single Source of Truth**: `WasteRepository` merges Room DAOs, `SortItDataStore`, and `WasteClassifier` into reactive streams consumed by ViewModels.

### Unit IV — Local Data Persistence & Offline Storage
- **Room Database** (`SortItDatabase`):
  - **Entities**: `ScanRecordEntity`, `WasteGuideEntity`, `FeedbackReportEntity`, `CampusZoneEntity`, `CampusBinEntity`.
  - **Relationships**: `CampusZoneWithBins` (`@Embedded` + `@Relation`) and foreign key cascade between `CampusZoneEntity` and `CampusBinEntity`.
  - **TypeConverters**: `SortItTypeConverters` for `WasteCategory`, `ConfidenceLevel`, `ScanSource`, `List<String>`, and `List<WasteCategory>`.
  - **DAOs & Offline-First Seeding**: Reactive `Flow` queries, SQL `LIKE` search, CRUD operations, and automatic pre-population via `CampusSeedData`.
- **Preferences DataStore** (`SortItDataStore`): Persists selected campus zone, language, on-device mode, local history toggle, and privacy notice state.

### Unit V — Location-Based Android Applications
- **Runtime Permissions**: Requests `ACCESS_FINE_LOCATION` / `ACCESS_COARSE_LOCATION` on demand in `CampusMapScreen` and `CAMERA` on demand in `ScanScreen`.
- **Fused Location Provider & Geocoding**: `LocationRepository` uses `LocationServices.getFusedLocationProviderClient` + `Geocoder` reverse geocoding (`GeocodeListener` on Android 13+ with backward compatibility) + `GeoUtils.distanceMeters` (Haversine formula) to sort bins by distance.
- **Google Maps Compose**: `GoogleMap` and `Marker` composables (`maps-compose`) alongside an offline `Canvas` **Campus Radar** view.

### Unit VI — Version Control, Debugging & Testing
- **Logging & Diagnostics**: `SortItLogger` provides tag-structured Logcat logging (`SortIt/<Tag>`) and coroutine crash handling.
- **JUnit Unit Tests** (`app/src/test/java/com/example/sortit/`):
  - `OnDeviceWasteClassifierTest`: Tests category classification and low-confidence fallback rules.
  - `SortItTypeConvertersAndGeoTest`: Tests Room `TypeConverter` round-trips and Haversine distance formatting.
- **Jetpack Compose UI Tests** (`app/src/androidTest/java/com/example/sortit/`):
  - `SortItComposeUiTest`: Uses `createAndroidComposeRule<MainActivity>()` to verify Home screen rendering, Learn tab popular question, and Scan-to-Result low-confidence *"I'm not sure"* flow.

---

## 3. Internal APIs & Module Contracts

### `WasteClassifier` (`core/classifier/WasteClassifier.kt` & `core/classifier/GeminiWasteClassifier.kt`)
```kotlin
interface WasteClassifier {
    suspend fun classify(
        bitmap: Bitmap?,
        itemHint: String? = null,
        campusRuleNote: String = "",
        allowRemoteAi: Boolean = true
    ): ClassificationResult
}
```
- **`HybridWasteClassifier` (active in `AppContainer`)**: Routes real camera and gallery photos to `GeminiWasteClassifier` (`gemini-3-flash-preview` with `gemini-3.1-flash-lite-preview` fallback over `generativelanguage.googleapis.com`) when `GEMINI_API_KEY` is configured and *On-device classification only* is disabled in Settings.
- **`OnDeviceWasteClassifier`**: Runs 100% offline for sample checks, offline fallback, and when *On-device classification only* is enabled in Settings, returning `ConfidenceLevel.LOW` when visual cues are ambiguous.

### `WasteRepository` (`data/repository/WasteRepository.kt`)
- Exposed Streams (`Flow`): `preferencesFlow`, `scanHistoryFlow`, `latestScanFlow`, `campusZonesFlow`, `allBinsFlow`, `feedbackReportsFlow`, `observeScanById(id)`, `observeGuideItems(query)`, `observeBinsForCampus(campusId)`.
- Actions (`suspend`): `ensureOfflineDataSeeded()`, `classifyAndSaveScan(...)`, `decodeBitmapFromUri(...)`, `confirmScanResult(...)`, `markScanUnsure(...)`, `submitFeedback(...)`, `deleteScanRecord(...)`, `clearScanHistory()`, and preference setters.

### `LocationRepository` (`data/repository/LocationRepository.kt`)
- `suspend fun getLastKnownLocation(): StudentLocation?`
- `fun observeLocationUpdates(intervalMs: Long = 10_000L): Flow<StudentLocation>`
- `suspend fun reverseGeocode(latitude: Double, longitude: Double): String?`

---

## 4. Configuration, Build & Test Commands

### API Keys (`local.properties`, gitignored)
`app/build.gradle.kts` reads `GEMINI_API_KEY` (injected into `BuildConfig.GEMINI_API_KEY`) and `MAPS_API_KEY` (injected as `@string/google_maps_key` for `AndroidManifest.xml`) from `local.properties`:
```properties
GEMINI_API_KEY=your_gemini_api_key
MAPS_API_KEY=your_google_maps_api_key
```
`local.properties` is excluded by `.gitignore` so API keys are not committed to GitHub. The **Campus Radar** map and sample/on-device checks continue to work offline even without network access.

### Gradle Commands (Windows PowerShell)
```powershell
# Run local JUnit unit tests
.\gradlew.bat testDebugUnitTest

# Compile Compose UI instrumentation tests
.\gradlew.bat compileDebugAndroidTestKotlin

# Build debug APK (outputs to app\build\outputs\apk\debug\app-debug.apk)
.\gradlew.bat assembleDebug

# Run Compose UI tests on a connected Android device/emulator
.\gradlew.bat connectedDebugAndroidTest
```

---

## 5. Quick Presentation Pitch (30-Second Summary)

> *"SortIt solves campus bin contamination by giving students an instant, point-of-disposal answer. We built it using **Jetpack Compose + Material 3** on an **MVVM + Repository** architecture with **Room** and **DataStore** for offline-first campus rules and scan history, **CameraX** for scanning, **Kotlin Coroutines & StateFlow/SharedFlow** for reactive classification, **Fused Location + Google Maps Compose** to locate nearby bins, and **JUnit + Compose UI tests** for reliability. Importantly, when classification confidence is low, SortIt never guesses—it guides the student to the campus waste guide or lets them choose 'I'm not sure' and report feedback."*
