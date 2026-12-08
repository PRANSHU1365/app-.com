package com.example.util

import android.annotation.SuppressLint
import android.content.Context
import android.location.Geocoder
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

data class DetectedLocation(
    val city: String,
    val addressLine: String,
    val latitude: Double,
    val longitude: Double
)

object LocationHelper {

    val popularCities = listOf(
        DetectedLocation("Bengaluru", "Indiranagar, Bengaluru", 12.9716, 77.5946),
        DetectedLocation("Mumbai", "Bandra West, Mumbai", 19.0760, 72.8777),
        DetectedLocation("Delhi NCR", "Connaught Place, New Delhi", 28.6139, 77.2090),
        DetectedLocation("Hyderabad", "Hitech City, Hyderabad", 17.3850, 78.4867),
        DetectedLocation("Pune", "Koregaon Park, Pune", 18.5204, 73.8567),
        DetectedLocation("Chennai", "Adyar, Chennai", 13.0827, 80.2707)
    )

    @SuppressLint("MissingPermission")
    suspend fun fetchCurrentLocation(context: Context): Result<DetectedLocation> {
        return try {
            val client = LocationServices.getFusedLocationProviderClient(context)
            val tokenSource = CancellationTokenSource()
            val loc = client.getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, tokenSource.token).await()
                ?: client.lastLocation.await()
            if (loc != null) {
                val (city, line) = reverseGeocode(context, loc.latitude, loc.longitude)
                Result.success(DetectedLocation(city, line, loc.latitude, loc.longitude))
            } else {
                Result.failure(IllegalStateException("GPS fix unavailable. Select your city below."))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    @Suppress("DEPRECATION")
    private suspend fun reverseGeocode(context: Context, lat: Double, lon: Double): Pair<String, String> =
        withContext(Dispatchers.IO) {
            try {
                val geocoder = Geocoder(context, Locale.getDefault())
                val results = geocoder.getFromLocation(lat, lon, 1)
                val first = results?.firstOrNull()
                val city = first?.locality ?: first?.subAdminArea ?: first?.adminArea ?: "Nearby Location"
                val line = first?.getAddressLine(0)?.take(100) ?: "$city (${"%.3f".format(lat)}, ${"%.3f".format(lon)})"
                city to line
            } catch (_: Exception) {
                "Nearby Location" to "GPS (${"%.3f".format(lat)}, ${"%.3f".format(lon)})"
            }
        }

    fun distanceKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val earthRadiusKm = 6371.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2).pow(2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLon / 2).pow(2)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return earthRadiusKm * c
    }
}
