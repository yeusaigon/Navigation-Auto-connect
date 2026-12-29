package vn.connectopen.nav.data

import android.content.Context
import android.location.Address
import android.location.Geocoder
import android.os.Build
import kotlinx.coroutines.suspendCancellableCoroutine
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import kotlin.coroutines.resume

/**
 * Resolves compact automotive road/locality display names from GPS coordinates:
 * 1. Android platform Geocoder (fast, cached on GMS devices)
 * 2. OpenStreetMap Nominatim reverse lookup fallback (for AOSP car head units without GMS)
 */
object RoadLocationService {

    suspend fun resolveRoadLabel(context: Context, lat: Double, lng: Double): String? {
        val geocoded = tryPlatformGeocoder(context, lat, lng)
        if (!geocoded.isNullOrBlank()) return geocoded
        return fetchNominatimFallback(lat, lng)
    }

    @Suppress("DEPRECATION")
    private suspend fun tryPlatformGeocoder(context: Context, lat: Double, lng: Double): String? {
        if (!Geocoder.isPresent()) return null
        val geocoder = Geocoder(context, Locale("vi", "VN"))
        val addresses: List<Address> = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            suspendCancellableCoroutine { cont ->
                runCatching {
                    geocoder.getFromLocation(lat, lng, 1) { list ->
                        if (cont.isActive) cont.resume(list)
                    }
                }.onFailure {
                    if (cont.isActive) cont.resume(emptyList())
                }
            }
        } else {
            runCatching { geocoder.getFromLocation(lat, lng, 1).orEmpty() }.getOrDefault(emptyList())
        }

        val addr = addresses.firstOrNull() ?: return null
        return RoadLocationFormatter.formatCompactUpper(
            road = addr.thoroughfare ?: addr.featureName,
            locality = addr.subLocality,
            districtOrCity = addr.subAdminArea ?: addr.locality,
            province = addr.adminArea
        )
    }

    private fun fetchNominatimFallback(lat: Double, lng: Double): String? {
        val urlStr = "https://nominatim.openstreetmap.org/reverse" +
            "?format=jsonv2&lat=$lat&lon=$lng&zoom=16&addressdetails=1&accept-language=vi"
        var conn: HttpURLConnection? = null
        return try {
            conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 5_000
                readTimeout = 5_000
                useCaches = false
                setRequestProperty("User-Agent", "NavConnect/1.8 (https://github.com/yeusaigon/Navigation-Auto-connect)")
            }
            if (conn.responseCode !in 200..299) return null
            val body = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            RoadLocationFormatter.parseNominatimJson(body)
        } catch (_: Exception) {
            null
        } finally {
            conn?.disconnect()
        }
    }
}
