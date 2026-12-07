package com.example.sortit.feature.map

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.sortit.R
import com.example.sortit.core.model.NearbyBinUi
import com.example.sortit.core.model.WasteCategory
import com.example.sortit.core.util.GeoUtils
import com.example.sortit.data.repository.StudentLocation
import com.example.sortit.ui.components.CategoryBadge
import com.example.sortit.ui.components.SortItTopBar
import com.example.sortit.ui.theme.colors
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapProperties
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.MarkerState
import com.google.maps.android.compose.rememberCameraPositionState

@Composable
fun CampusMapScreen(
    viewModel: CampusMapViewModel,
    onSettingsClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        val granted = result[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            result[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        viewModel.onPermissionResult(granted)
    }

    LaunchedEffect(Unit) {
        val hasFine = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val hasCoarse = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        if (hasFine || hasCoarse) {
            viewModel.onPermissionResult(true)
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            viewModel.stopLocationUpdates()
        }
    }

    val mapsKey = context.getString(R.string.google_maps_key)
    val hasConfiguredMapsKey = !mapsKey.startsWith("YOUR_")

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            SortItTopBar(
                title = "Campus bins",
                subtitle = state.activeCampus?.name ?: "Location & Map",
                onSettingsClick = onSettingsClick
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Location status bar (FusedLocationProvider + Geocoder)
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (state.hasLocationPermission) {
                                    state.studentLocation?.addressLabel
                                        ?: state.studentLocation?.let {
                                            "GPS: ${"%.4f".format(it.latitude)}, ${"%.4f".format(it.longitude)}"
                                        }
                                        ?: "Locating campus position…"
                                } else {
                                    "Enable location to sort bins by walking distance"
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        if (state.hasLocationPermission) {
                            IconButton(onClick = viewModel::refreshLocation) {
                                Icon(Icons.Outlined.Refresh, contentDescription = "Refresh location")
                            }
                        } else {
                            Button(
                                onClick = {
                                    permissionLauncher.launch(
                                        arrayOf(
                                            Manifest.permission.ACCESS_FINE_LOCATION,
                                            Manifest.permission.ACCESS_COARSE_LOCATION
                                        )
                                    )
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.MyLocation,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Locate")
                            }
                        }
                    }
                }
            }

            // Toggle between Google Maps Compose & Offline Campus Radar Map
            item {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = state.showGoogleMap,
                        onClick = { viewModel.toggleMapMode(true) },
                        shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2)
                    ) {
                        Text("Google Maps")
                    }
                    SegmentedButton(
                        selected = !state.showGoogleMap,
                        onClick = { viewModel.toggleMapMode(false) },
                        shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2)
                    ) {
                        Text("Campus Radar")
                    }
                }
            }

            // Map surface
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(240.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                ) {
                    if (state.showGoogleMap && hasConfiguredMapsKey) {
                        GoogleMapsBinView(
                            bins = state.bins,
                            studentLocation = state.studentLocation,
                            selectedBinId = state.selectedBinId,
                            hasLocationPermission = state.hasLocationPermission,
                            fallbackCenter = LatLng(
                                state.activeCampus?.centerLat ?: 31.2554,
                                state.activeCampus?.centerLng ?: 75.7049
                            )
                        )
                    } else if (state.showGoogleMap) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(20.dp),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "Google Maps Compose Ready",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Add your Maps API key to strings.xml (google_maps_key) to load satellite/street tiles. Use Campus Radar for offline bin plotting.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        OfflineCampusRadarCanvas(
                            bins = state.bins,
                            studentLocation = state.studentLocation,
                            centerLat = state.activeCampus?.centerLat ?: 31.2554,
                            centerLng = state.activeCampus?.centerLng ?: 75.7049
                        )
                    }
                }
            }

            // Category filter
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = state.selectedCategory == null,
                        onClick = { viewModel.selectCategory(null) },
                        label = { Text("All bins") }
                    )
                    WasteCategory.entries.forEach { category ->
                        FilterChip(
                            selected = state.selectedCategory == category,
                            onClick = {
                                viewModel.selectCategory(
                                    if (state.selectedCategory == category) null else category
                                )
                            },
                            label = { Text(category.shortLabel) }
                        )
                    }
                }
            }

            items(state.bins, key = { it.bin.id }) { item ->
                OutlinedCard(
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { viewModel.focusBin(item.bin.id) }
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = item.bin.buildingName,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.weight(1f)
                            )
                            item.distanceMeters?.let { dist ->
                                Text(
                                    text = GeoUtils.formatDistance(dist),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = item.bin.floorOrSpot,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            item.bin.acceptedCategories.forEach { cat ->
                                CategoryBadge(category = cat, useShortLabel = true)
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = item.bin.note,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GoogleMapsBinView(
    bins: List<NearbyBinUi>,
    studentLocation: StudentLocation?,
    selectedBinId: String?,
    hasLocationPermission: Boolean,
    fallbackCenter: LatLng
) {
    val selectedBinLatLng = selectedBinId?.let { id ->
        bins.firstOrNull { it.bin.id == id }?.let {
            LatLng(it.bin.latitude, it.bin.longitude)
        }
    }
    val target = selectedBinLatLng
        ?: studentLocation?.let { LatLng(it.latitude, it.longitude) }
        ?: fallbackCenter
    val cameraState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(target, 16.5f)
    }

    LaunchedEffect(target) {
        cameraState.animate(
            update = CameraUpdateFactory.newLatLngZoom(target, 17f),
            durationMs = 500
        )
    }

    GoogleMap(
        modifier = Modifier.fillMaxSize(),
        cameraPositionState = cameraState,
        properties = MapProperties(isMyLocationEnabled = hasLocationPermission)
    ) {
        bins.forEach { nearby ->
            val hue = when (nearby.bin.acceptedCategories.firstOrNull()) {
                WasteCategory.WET -> BitmapDescriptorFactory.HUE_GREEN
                WasteCategory.RECYCLABLE -> BitmapDescriptorFactory.HUE_AZURE
                WasteCategory.HAZARDOUS -> BitmapDescriptorFactory.HUE_RED
                WasteCategory.DRY, null -> BitmapDescriptorFactory.HUE_ORANGE
            }
            Marker(
                state = MarkerState(position = LatLng(nearby.bin.latitude, nearby.bin.longitude)),
                title = nearby.bin.buildingName,
                snippet = nearby.bin.acceptedCategories.joinToString { it.shortLabel },
                icon = BitmapDescriptorFactory.defaultMarker(hue)
            )
        }
    }
}

@Composable
private fun OfflineCampusRadarCanvas(
    bins: List<NearbyBinUi>,
    studentLocation: StudentLocation?,
    centerLat: Double,
    centerLng: Double
) {
    val primaryColor = MaterialTheme.colorScheme.primary
    val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.18f)
    val binColors = bins.map { nearby ->
        nearby.bin.acceptedCategories.firstOrNull()?.colors()?.accent ?: primaryColor
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val center = Offset(w / 2f, h / 2f)

            // Campus grid rings
            listOf(0.22f, 0.36f, 0.48f).forEach { factor ->
                drawCircle(
                    color = gridColor,
                    radius = minOf(w, h) * factor,
                    center = center,
                    style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2f)
                )
            }

            val refLat = studentLocation?.latitude ?: centerLat
            val refLng = studentLocation?.longitude ?: centerLng
            val scale = 28_000f

            bins.forEachIndexed { index, nearby ->
                val dx = ((nearby.bin.longitude - refLng) * scale).toFloat()
                    .coerceIn(-w * 0.42f, w * 0.42f)
                val dy = (-(nearby.bin.latitude - refLat) * scale).toFloat()
                    .coerceIn(-h * 0.40f, h * 0.40f)
                val pinPos = Offset(center.x + dx, center.y + dy)
                drawCircle(
                    color = binColors[index],
                    radius = 16f,
                    center = pinPos
                )
                drawCircle(
                    color = Color.White,
                    radius = 6f,
                    center = pinPos
                )
            }

            // Student position at center
            drawCircle(
                color = primaryColor.copy(alpha = 0.22f),
                radius = 26f,
                center = center
            )
            drawCircle(
                color = primaryColor,
                radius = 12f,
                center = center
            )
        }

        Surface(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(10.dp),
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f)
        ) {
            Text(
                text = "Blue/Green dots: campus sorting stations • Center: you",
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                style = MaterialTheme.typography.labelSmall
            )
        }
    }
}
