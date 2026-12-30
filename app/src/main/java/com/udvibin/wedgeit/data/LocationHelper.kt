package com.udvibin.wedgeit.data

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Geocoder
import android.location.LocationManager
import android.os.Build
import androidx.core.content.ContextCompat
import com.udvibin.wedgeit.diagnostics.DiagnosticCategory
import com.udvibin.wedgeit.diagnostics.DiagnosticsRecorder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale

data class ResolvedCoords(
    val cityName: String,
    val latitude: Double,
    val longitude: Double,
    val usedFallback: Boolean
)

class LocationHelper(
    private val context: Context,
    private val diagnostics: DiagnosticsRecorder
) {

    fun hasCoarsePermission(): Boolean =
        ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

    @SuppressLint("MissingPermission")
    suspend fun resolveCoordinates(
        useGps: Boolean,
        fallbackCity: String,
        fallbackLat: Double,
        fallbackLon: Double
    ): ResolvedCoords = withContext(Dispatchers.IO) {
        if (!useGps || !hasCoarsePermission()) {
            diagnostics.record(
                category = DiagnosticCategory.LOCATION,
                event = "location_fallback",
                detail = if (!useGps) "manual_mode:$fallbackCity" else "no_permission:$fallbackCity"
            )
            return@withContext ResolvedCoords(fallbackCity, fallbackLat, fallbackLon, usedFallback = true)
        }

        val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
        val loc = runCatching {
            listOf(LocationManager.NETWORK_PROVIDER, LocationManager.PASSIVE_PROVIDER, LocationManager.GPS_PROVIDER)
                .mapNotNull { provider ->
                    runCatching { lm?.getLastKnownLocation(provider) }.getOrNull()
                }
                .maxByOrNull { it.time }
        }.getOrNull()

        if (loc == null) {
            diagnostics.record(
                category = DiagnosticCategory.LOCATION,
                event = "location_fallback",
                detail = "no_last_known:$fallbackCity"
            )
            return@withContext ResolvedCoords(fallbackCity, fallbackLat, fallbackLon, usedFallback = true)
        }

        val city = reverseGeocodeCity(loc.latitude, loc.longitude) ?: fallbackCity
        diagnostics.record(
            category = DiagnosticCategory.LOCATION,
            event = "location_resolved",
            detail = "city=$city lat=%.2f lon=%.2f".format(Locale.US, loc.latitude, loc.longitude)
        )
        ResolvedCoords(city, loc.latitude, loc.longitude, usedFallback = false)
    }

    @Suppress("DEPRECATION")
    private fun reverseGeocodeCity(lat: Double, lon: Double): String? {
        if (!Geocoder.isPresent()) return null
        return runCatching {
            val geocoder = Geocoder(context, Locale.getDefault())
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                var result: String? = null
                val latch = java.util.concurrent.CountDownLatch(1)
                geocoder.getFromLocation(lat, lon, 1) { list ->
                    result = list.firstOrNull()?.let { it.locality ?: it.subAdminArea ?: it.adminArea }
                    latch.countDown()
                }
                latch.await(2, java.util.concurrent.TimeUnit.SECONDS)
                result
            } else {
                geocoder.getFromLocation(lat, lon, 1)
                    ?.firstOrNull()
                    ?.let { it.locality ?: it.subAdminArea ?: it.adminArea }
            }
        }.getOrNull()
    }
}
