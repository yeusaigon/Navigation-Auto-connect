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
 * Resolves compact automotive road/locality display names from fused GPS/Wi-Fi/Cell coordinates:
 * 1. Android platform Geocoder requesting 3 candidates to prefer real street thoroughfare over lot codes (e.g. "DN6")
 * 2. OpenStreetMap Nominatim reverse lookup fallback (for AOSP car head units without GMS)
 */
object RoadLocationService {

    suspend fun resolveRoadLabel(context: Context, lat: Double, lng: Double): String? =
        resolveRoadInfo(context, lat, lng)?.displayLabel

    suspend fun resolveRoadInfo(context: Context, lat: Double, lng: Double): RoadInfo? {
        val geocoded = tryPlatformGeocoder(context, lat, lng)
        if (geocoded != null) return geocoded
        return fetchNominatimFallback(lat, lng)
    }

    @Suppress("DEPRECATION")
    private suspend fun tryPlatformGeocoder(context: Context, lat: Double, lng: Double): RoadInfo? {
        if (!Geocoder.isPresent()) return null
        val geocoder = Geocoder(context, Locale("vi", "VN"))
        val addresses: List<Address> = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            suspendCancellableCoroutine { cont ->
                runCatching {
                    geocoder.getFromLocation(lat, lng, 3) { list ->
                        if (cont.isActive) cont.resume(list)
                    }
                }.onFailure {
                    if (cont.isActive) cont.resume(emptyList())
                }
            }
        } else {
            runCatching { geocoder.getFromLocation(lat, lng, 3).orEmpty() }.getOrDefault(emptyList())
        }

        if (addresses.isEmpty()) return null
        // Prefer the first address with a genuine thoroughfare street name instead of lot/building code
        val bestAddr = addresses.firstOrNull { !it.thoroughfare.isNullOrBlank() } ?: addresses.first()
        val hasThoroughfare = !bestAddr.thoroughfare.isNullOrBlank()
        val display = RoadLocationFormatter.formatCompactUpper(
            road = if (hasThoroughfare) bestAddr.thoroughfare else bestAddr.featureName,
            locality = bestAddr.subLocality,
            districtOrCity = bestAddr.subAdminArea ?: bestAddr.locality,
            province = bestAddr.adminArea,
            isRoadFromFeatureName = !hasThoroughfare
        ) ?: return null
        val cleanStreet = if (hasThoroughfare) {
            RoadLocationFormatter.sanitizeSegment(bestAddr.thoroughfare, isFeatureNameFallback = false)
        } else {
            null
        }
        return RoadInfo(
            displayLabel = display,
            streetName = cleanStreet,
            hasStreetName = !cleanStreet.isNullOrBlank()
        )
    }

    private fun fetchNominatimFallback(lat: Double, lng: Double): RoadInfo? {
        val urlStr = "https://nominatim.openstreetmap.org/reverse" +
            "?format=jsonv2&lat=$lat&lon=$lng&zoom=17&addressdetails=1&accept-language=vi"
        var conn: HttpURLConnection? = null
        return try {
            conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 5_000
                readTimeout = 5_000
                useCaches = false
                setRequestProperty("User-Agent", "NavConnect/28 (https://github.com/yeusaigon/Navigation-Auto-connect)")
            }
            if (conn.responseCode !in 200..299) return null
            val body = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            val label = RoadLocationFormatter.parseNominatimJson(body) ?: return null
            val rawRoad = runCatching {
                val addr = org.json.JSONObject(body).optJSONObject("address")
                addr?.optString("road")?.takeIf { it.isNotBlank() }
                    ?: addr?.optString("pedestrian")?.takeIf { it.isNotBlank() }
            }.getOrNull()
            val cleanStreet = RoadLocationFormatter.sanitizeSegment(rawRoad, isFeatureNameFallback = false)
            RoadInfo(
                displayLabel = label,
                streetName = cleanStreet,
                hasStreetName = !cleanStreet.isNullOrBlank()
            )
        } catch (_: Exception) {
            null
        } finally {
            conn?.disconnect()
        }
    }
}
