package vn.connectopen.nav.data

import org.json.JSONObject
import java.util.Locale
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Pure Kotlin road & locality name formatter, lot-code noise filter,
 * and multi-hardware (GPS / Fused / Wi-Fi-Cell / Passive) best-location fusion policy.
 */
object RoadLocationFormatter {

    const val MIN_DISTANCE_METERS = 80.0
    const val MIN_INTERVAL_MS = 12_000L
    const val MAX_ACCEPTABLE_ACCURACY_METERS = 150f
    private const val STALE_THRESHOLD_MS = 90_000L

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

    // Matches lot/building codes like "DN6", "A12", "B4", "L08", "D3A" that Geocoder featureName emits
    private val LOT_CODE_REGEX = Regex("^[A-Za-z]{1,2}\\d{1,3}[A-Za-z]?$")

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

    /**
     * Evaluates whether a new candidate fix from any hardware source (GPS, Fused, Wi-Fi/Cell, Passive)
     * should replace the current best fix, blocking coarse cell jumps from corrupting a crisp GPS lock.
     */
    fun isBetterLocation(
        candAccuracyM: Float,
        candTimeMs: Long,
        candIsHighPrecisionProvider: Boolean,
        bestAccuracyM: Float?,
        bestTimeMs: Long?,
        bestIsHighPrecisionProvider: Boolean
    ): Boolean {
        val safeCandAcc = if (candAccuracyM > 0f) candAccuracyM else 100f
        if (bestAccuracyM == null || bestTimeMs == null) {
            return safeCandAcc <= MAX_ACCEPTABLE_ACCURACY_METERS * 3f
        }
        val safeBestAcc = if (bestAccuracyM > 0f) bestAccuracyM else 100f
        val timeDelta = candTimeMs - bestTimeMs
        val isSignificantlyNewer = timeDelta > STALE_THRESHOLD_MS
        val isSignificantlyOlder = timeDelta < -STALE_THRESHOLD_MS
        val isNewer = timeDelta > 0L

        if (isSignificantlyNewer) {
            // Even when older lock is stale, don't let a terrible 500m+ cell jump overwrite a good lock immediately
            return safeCandAcc <= MAX_ACCEPTABLE_ACCURACY_METERS || safeCandAcc <= safeBestAcc
        }
        if (isSignificantlyOlder) return false

        val accDelta = safeCandAcc - safeBestAcc
        val isMoreAccurate = accDelta < 0f
        val isSignificantlyLessAccurate = accDelta > 40f
        val isSimilarAccuracy = accDelta <= 25f

        return when {
            isMoreAccurate -> true
            isNewer && candIsHighPrecisionProvider && safeCandAcc <= 60f -> true
            isNewer && !isSignificantlyLessAccurate && (candIsHighPrecisionProvider || !bestIsHighPrecisionProvider) -> true
            isNewer && isSimilarAccuracy && safeCandAcc <= MAX_ACCEPTABLE_ACCURACY_METERS -> true
            else -> false
        }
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
        province: String? = null,
        isRoadFromFeatureName: Boolean = false
    ): String? {
        val cleanRoad = sanitizeSegment(road, isFeatureNameFallback = isRoadFromFeatureName)
        val cleanLocality = sanitizeSegment(locality, isFeatureNameFallback = false)
        val cleanDistrict = sanitizeSegment(districtOrCity, isFeatureNameFallback = false)
        val cleanProvince = sanitizeSegment(province, isFeatureNameFallback = false)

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

    internal fun sanitizeSegment(raw: String?, isFeatureNameFallback: Boolean = false): String? {
        val trimmed = raw?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        if (trimmed.lowercase(Locale.ROOT) in NOISE_EXACT) return null
        if (trimmed.all { it.isDigit() || it == '-' || it == ' ' || it == '/' }) return null
        if (isFeatureNameFallback && LOT_CODE_REGEX.matches(trimmed)) return null
        val stripped = trimmed.replace(PREFIX_REGEX, "").trim()
        if (isFeatureNameFallback && LOT_CODE_REGEX.matches(stripped)) return null
        return stripped.takeIf { it.isNotEmpty() }
    }
}

/**
 * Resolved road lookup result preserving original mixed-case street name for natural TTS speech.
 */
data class RoadInfo(
    val displayLabel: String,
    val streetName: String?,
    val hasStreetName: Boolean,
    val roadClass: String? = null,
    val isMajorRoad: Boolean = false
)

/**
 * Pure Kotlin policy for speaking road changes via TTS instead of crowding the clock HUD.
 * - Speaks only confirmed major roads strictly in Vietnamese at 50% playback volume.
 * - Repeats the same street at most once every 60 minutes.
 */
object RoadSpeechPolicy {
    const val SAME_ROAD_REPEAT_MS = 60L * 60_000L
    const val ROAD_SPEECH_VOLUME_FRACTION = 0.5f

    private val CLEAN_PREFIX_REGEX = Regex(
        "^(đường\\s+tỉnh|đường\\s+huyện|đường|phố|đại\\s+lộ|quốc\\s+lộ|tỉnh\\s+lộ|hương\\s+lộ|cao\\s+tốc|xa\\s+lộ|vành\\s+đai|cầu\\s+vượt|cầu|hầm\\s+chui|hầm)\\s+",
        RegexOption.IGNORE_CASE
    )

    fun normalizeKey(rawStreet: String?): String {
        val vietnamese = VietnamNavSpeechDictionary.normalizeRoadNameToVietnamese(rawStreet)
        if (vietnamese.isEmpty()) return ""
        return vietnamese
            .replace(CLEAN_PREFIX_REGEX, "")
            .replace(Regex("\\s+"), " ")
            .lowercase(Locale("vi", "VN"))
    }

    fun shouldSpeakRoad(
        streetName: String?,
        lastSpokenStreet: String?,
        lastSpokenAtMs: Long,
        nowMs: Long
    ): Boolean {
        val newKey = normalizeKey(streetName)
        if (newKey.isEmpty()) return false
        val oldKey = normalizeKey(lastSpokenStreet)
        if (oldKey.isEmpty() || newKey != oldKey) return true
        if (lastSpokenAtMs <= 0L) return true
        return (nowMs - lastSpokenAtMs) >= SAME_ROAD_REPEAT_MS
    }

    fun formatSpokenRoad(streetName: String, isEnglish: Boolean): String {
        val clean = streetName.trim()
        val hasRoadPrefix = CLEAN_PREFIX_REGEX.containsMatchIn(clean)
        return if (isEnglish) {
            "Now on $clean."
        } else if (hasRoadPrefix) {
            "Đang đi trên $clean."
        } else {
            "Đang đi trên đường $clean."
        }
    }

    fun formatVietnameseMajorRoadSpeech(rawStreetName: String): String {
        val normalized = VietnamNavSpeechDictionary.normalizeRoadNameToVietnamese(rawStreetName)
        val clean = normalized.ifBlank { rawStreetName.trim() }
        return formatSpokenRoad(clean, isEnglish = false)
    }
}
