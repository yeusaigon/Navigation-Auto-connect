package vn.connectopen.nav.data

import org.json.JSONObject
import java.util.Locale
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Pure Kotlin road & locality name formatter and distance-based throttle policy
 * for car head-unit HUD display.
 */
object RoadLocationFormatter {

    const val MIN_DISTANCE_METERS = 250.0
    const val MIN_INTERVAL_MS = 20_000L

    private val NOISE_EXACT = setOf(
        "unnamed road",
        "đường không tên",
        "unknown road",
        "vietnam",
        "việt nam"
    )

    private val PREFIX_REGEX = Regex(
        "^(đường|phường|xã|thị trấn|quận|huyện|thị xã|thành phố|tỉnh|tp\\.|p\\.|q\\.|tx\\.)\\s+",
        RegexOption.IGNORE_CASE
    )

    fun distanceMeters(lat1: Double, lng1: Double, lat2: Double, lng2: Double): Double {
        val r = 6_371_000.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lng2 - lng1)
        val a = sin(dLat / 2) * sin(dLat / 2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
            sin(dLon / 2) * sin(dLon / 2)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return r * c
    }

    fun shouldFetchNewRoad(
        lastLat: Double?,
        lastLng: Double?,
        curLat: Double,
        curLng: Double,
        lastFetchMs: Long,
        nowMs: Long
    ): Boolean {
        if (lastLat == null || lastLng == null || lastFetchMs <= 0L) return true
        val elapsed = nowMs - lastFetchMs
        if (elapsed < MIN_INTERVAL_MS) return false
        return distanceMeters(lastLat, lastLng, curLat, curLng) >= MIN_DISTANCE_METERS
    }

    fun formatCompactUpper(
        road: String?,
        locality: String?,
        districtOrCity: String?,
        province: String? = null
    ): String? {
        val cleanRoad = sanitizeSegment(road)
        val cleanLocality = sanitizeSegment(locality)
        val cleanDistrict = sanitizeSegment(districtOrCity)
        val cleanProvince = sanitizeSegment(province)

        val parts = ArrayList<String>(2)
        if (cleanRoad != null) {
            parts.add(cleanRoad)
            val regionCandidate = listOfNotNull(cleanDistrict, cleanLocality, cleanProvince)
                .firstOrNull { !it.equals(cleanRoad, ignoreCase = true) }
            if (regionCandidate != null) parts.add(regionCandidate)
        } else {
            for (candidate in listOfNotNull(cleanLocality, cleanDistrict, cleanProvince)) {
                if (parts.none { it.equals(candidate, ignoreCase = true) }) {
                    parts.add(candidate)
                    if (parts.size == 2) break
                }
            }
        }

        if (parts.isEmpty()) return null
        return parts.joinToString(" · ").uppercase(Locale("vi", "VN"))
    }

    fun parseNominatimJson(jsonText: String): String? {
        return try {
            val root = JSONObject(jsonText)
            val addr = root.optJSONObject("address") ?: return null
            val road = addr.optString("road").takeIf { it.isNotBlank() }
                ?: addr.optString("pedestrian").takeIf { it.isNotBlank() }
                ?: addr.optString("highway").takeIf { it.isNotBlank() }
            val locality = addr.optString("suburb").takeIf { it.isNotBlank() }
                ?: addr.optString("quarter").takeIf { it.isNotBlank() }
                ?: addr.optString("neighbourhood").takeIf { it.isNotBlank() }
                ?: addr.optString("village").takeIf { it.isNotBlank() }
                ?: addr.optString("town").takeIf { it.isNotBlank() }
            val district = addr.optString("city_district").takeIf { it.isNotBlank() }
                ?: addr.optString("district").takeIf { it.isNotBlank() }
                ?: addr.optString("county").takeIf { it.isNotBlank() }
                ?: addr.optString("city").takeIf { it.isNotBlank() }
            val province = addr.optString("state").takeIf { it.isNotBlank() }
            formatCompactUpper(road, locality, district, province)
        } catch (_: Exception) {
            null
        }
    }

    internal fun sanitizeSegment(raw: String?): String? {
        val trimmed = raw?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        if (trimmed.lowercase(Locale.ROOT) in NOISE_EXACT) return null
        if (trimmed.all { it.isDigit() || it == '-' || it == ' ' }) return null
        val stripped = trimmed.replace(PREFIX_REGEX, "").trim()
        return stripped.takeIf { it.isNotEmpty() }
    }
}
