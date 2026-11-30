package com.example.sortit.data.repository

import android.annotation.SuppressLint
import android.content.Context
import android.location.Geocoder
import android.os.Build
import android.os.Looper
import com.example.sortit.core.util.SortItLogger
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.coroutines.resume

data class StudentLocation(
    val latitude: Double,
    val longitude: Double,
    val addressLabel: String? = null
)

/**
 * Location repository using FusedLocationProviderClient and Geocoder (CSE226 Unit V).
 */
class LocationRepository(
    private val context: Context,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) {
    private val fusedClient: FusedLocationProviderClient by lazy {
        LocationServices.getFusedLocationProviderClient(context)
    }

    @SuppressLint("MissingPermission")
    suspend fun getLastKnownLocation(): StudentLocation? = withContext(ioDispatcher) {
        runCatching {
            val loc = fusedClient.lastLocation.await()
            loc?.let {
                val label = reverseGeocode(it.latitude, it.longitude)
                StudentLocation(it.latitude, it.longitude, label)
            }
        }.onFailure {
            SortItLogger.w(TAG, "Unable to read lastKnownLocation: ${it.message}")
        }.getOrNull()
    }

    @SuppressLint("MissingPermission")
    fun observeLocationUpdates(intervalMs: Long = 10_000L): Flow<StudentLocation> = callbackFlow {
        val request = LocationRequest.Builder(Priority.PRIORITY_BALANCED_POWER_ACCURACY, intervalMs)
            .setMinUpdateIntervalMillis(5_000L)
            .build()

        val callback = object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                val location = result.lastLocation ?: return
                trySend(StudentLocation(location.latitude, location.longitude))
            }
        }

        try {
            fusedClient.requestLocationUpdates(request, callback, Looper.getMainLooper())
        } catch (se: SecurityException) {
            SortItLogger.w(TAG, "Location permission missing for updates", se)
            close(se)
        }

        awaitClose {
            fusedClient.removeLocationUpdates(callback)
        }
    }

    suspend fun reverseGeocode(latitude: Double, longitude: Double): String? = withContext(ioDispatcher) {
        if (!Geocoder.isPresent()) return@withContext null
        val geocoder = Geocoder(context, Locale.getDefault())
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                suspendCancellableCoroutine { cont ->
                    geocoder.getFromLocation(latitude, longitude, 1) { addresses ->
                        val addr = addresses.firstOrNull()
                        val formatted = listOfNotNull(
                            addr?.featureName,
                            addr?.subLocality ?: addr?.locality
                        ).distinct().joinToString(", ").ifBlank { null }
                        if (cont.isActive) cont.resume(formatted)
                    }
                }
            } else {
                @Suppress("DEPRECATION")
                val addresses = geocoder.getFromLocation(latitude, longitude, 1)
                val addr = addresses?.firstOrNull()
                listOfNotNull(
                    addr?.featureName,
                    addr?.subLocality ?: addr?.locality
                ).distinct().joinToString(", ").ifBlank { null }
            }
        }.onFailure {
            SortItLogger.w(TAG, "Reverse geocoding failed: ${it.message}")
        }.getOrNull()
    }

    companion object {
        private const val TAG = "LocationRepository"
    }
}
