package vn.connectopen.nav.data

import android.content.Context
import android.location.Address
import android.location.Geocoder
import android.os.Build
import kotlinx.coroutines.suspendCancellableCoroutine
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import kotlin.coroutines.resume

/**
 * Resolves automotive road names anchored to GPS driving trajectory (like Google Maps map-matching):
 * 1. Valhalla `/trace_attributes` (`walk_or_snap`) along the last 2–5 GPS points -> inspects `road_class`
 *    to lock onto straight major highways (`motorway`, `trunk`, `primary`, `secondary`) and reject side alleys.
 * 2. OpenStreetMap Nominatim (`zoom=16&extratags=1`) checking `category="highway"` road tier.
 * 3. Android platform Geocoder candidate scoring as offline fallback, prioritizing major highway prefixes.
 */
object RoadLocationService {

    private const val VALHALLA_TRACE_URL = "https://valhalla1.openstreetmap.de/trace_attributes"
    private const val USER_AGENT = "NavConnect/29 (https://github.com/yeusaigon/Navigation-Auto-connect)"

    suspend fun resolveRoadLabel(context: Context, lat: Double, lng: Double): String? =
        resolveRoadInfo(context, lat, lng)?.displayLabel

    suspend fun resolveRoadInfo(
        context: Context,
        lat: Double,
        lng: Double,
        trace: List<RoadTrackPoint> = emptyList()
    ): RoadInfo? {
        if (trace.size >= 2) {
            fetchValhallaTraceMatch(trace)?.let { return it }
        }
        fetchNominatimWithClass(lat, lng)?.let { return it }
        return tryPlatformGeocoder(context, lat, lng)
    }

    private fun fetchValhallaTraceMatch(trace: List<RoadTrackPoint>): RoadInfo? {
        val recent = trace.takeLast(5)
        if (recent.size < 2) return null
        var conn: HttpURLConnection? = null
        return try {
            val shapeArr = JSONArray()
            for (pt in recent) {
                shapeArr.put(JSONObject().put("lat", pt.lat).put("lon", pt.lng))
            }
            val payload = JSONObject()
                .put("shape", shapeArr)
                .put("costing", "auto")
                .put("shape_match", "walk_or_snap")
                .put(
                    "trace_options",
                    JSONObject()
                        .put("search_radius", 55)
                        .put("gps_accuracy", 25)
                )
                .put(
                    "filters",
                    JSONObject()
                        .put(
                            "attributes",
                            JSONArray()
                                .put("edge.names")
                                .put("edge.road_class")
                                .put("edge.use")
                                .put("edge.length")
                                .put("matched.edge_index")
                                .put("matched.type")
                        )
                        .put("action", "include")
                )

            conn = (URL(VALHALLA_TRACE_URL).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 4_000
                readTimeout = 4_500
                doOutput = true
                useCaches = false
                setRequestProperty("Content-Type", "application/json")
                setRequestProperty("User-Agent", USER_AGENT)
            }
            conn.outputStream.use { out ->
                out.write(payload.toString().toByteArray(Charsets.UTF_8))
            }
            if (conn.responseCode !in 200..299) return null
            val body = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            MajorRoadPolicy.parseValhallaTraceMajorRoadJson(body)
        } catch (_: Exception) {
            null
        } finally {
            conn?.disconnect()
        }
    }

    private fun fetchNominatimWithClass(lat: Double, lng: Double): RoadInfo? {
        val urlStr = "https://nominatim.openstreetmap.org/reverse" +
            "?format=jsonv2&lat=$lat&lon=$lng&zoom=16&addressdetails=1&extratags=1&accept-language=vi"
        var conn: HttpURLConnection? = null
        return try {
            conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 4_500
                readTimeout = 4_500
                useCaches = false
                setRequestProperty("User-Agent", USER_AGENT)
            }
            if (conn.responseCode !in 200..299) return null
            val body = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            val root = JSONObject(body)
            val category = root.optString("category").trim().lowercase(Locale.ROOT)
            val osmType = root.optString("type").trim().lowercase(Locale.ROOT)
            val addr = root.optJSONObject("address")
            val rawRoad = addr?.optString("road")?.takeIf { it.isNotBlank() }
                ?: addr?.optString("highway")?.takeIf { it.isNotBlank() }
            val normalizedStreet = rawRoad
                ?.let { VietnamNavSpeechDictionary.normalizeRoadNameToVietnamese(it) }
                ?.takeIf { it.isNotBlank() }
            val label = RoadLocationFormatter.formatCompactUpper(
                road = normalizedStreet ?: rawRoad,
                locality = addr?.optString("suburb")?.takeIf { it.isNotBlank() }
                    ?: addr?.optString("quarter")?.takeIf { it.isNotBlank() },
                districtOrCity = addr?.optString("city_district")?.takeIf { it.isNotBlank() }
                    ?: addr?.optString("district")?.takeIf { it.isNotBlank() }
                    ?: addr?.optString("county")?.takeIf { it.isNotBlank() }
                    ?: addr?.optString("city")?.takeIf { it.isNotBlank() },
                province = addr?.optString("state")?.takeIf { it.isNotBlank() }
            ) ?: return null
            val roadClassHint = if (category == "highway" && osmType.isNotEmpty()) osmType else null
            val isMajor = normalizedStreet != null && MajorRoadPolicy.isMajorRoad(
                roadClass = roadClassHint,
                roadUse = null,
                rawName = normalizedStreet
            )
            RoadInfo(
                displayLabel = label,
                streetName = normalizedStreet,
                hasStreetName = normalizedStreet != null,
                roadClass = roadClassHint,
                isMajorRoad = isMajor
            )
        } catch (_: Exception) {
            null
        } finally {
            conn?.disconnect()
        }
    }

    @Suppress("DEPRECATION")
    private suspend fun tryPlatformGeocoder(context: Context, lat: Double, lng: Double): RoadInfo? {
        if (!Geocoder.isPresent()) return null
        val geocoder = Geocoder(context, Locale("vi", "VN"))
        val addresses: List<Address> = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            suspendCancellableCoroutine { cont ->
                runCatching {
                    geocoder.getFromLocation(lat, lng, 5) { list ->
                        if (cont.isActive) cont.resume(list)
                    }
                }.onFailure {
                    if (cont.isActive) cont.resume(emptyList())
                }
            }
        } else {
            runCatching { geocoder.getFromLocation(lat, lng, 5).orEmpty() }.getOrDefault(emptyList())
        }

        if (addresses.isEmpty()) return null
        val bestAddr = addresses
            .filter { !it.thoroughfare.isNullOrBlank() }
            .maxByOrNull { scoreGeocoderCandidate(it.thoroughfare.orEmpty()) }
            ?: addresses.first()

        val hasThoroughfare = !bestAddr.thoroughfare.isNullOrBlank()
        val normalizedStreet = if (hasThoroughfare) {
            VietnamNavSpeechDictionary.normalizeRoadNameToVietnamese(bestAddr.thoroughfare)
                .takeIf { it.isNotBlank() }
        } else {
            null
        }
        val display = RoadLocationFormatter.formatCompactUpper(
            road = normalizedStreet ?: bestAddr.featureName,
            locality = bestAddr.subLocality,
            districtOrCity = bestAddr.subAdminArea ?: bestAddr.locality,
            province = bestAddr.adminArea,
            isRoadFromFeatureName = !hasThoroughfare
        ) ?: return null
        val isMajor = normalizedStreet != null && MajorRoadPolicy.isMajorRoad(
            roadClass = null,
            roadUse = null,
            rawName = normalizedStreet,
            isFromFeatureName = !hasThoroughfare
        )
        return RoadInfo(
            displayLabel = display,
            streetName = normalizedStreet,
            hasStreetName = normalizedStreet != null,
            roadClass = null,
            isMajorRoad = isMajor
        )
    }

    private fun scoreGeocoderCandidate(raw: String): Int {
        val vn = VietnamNavSpeechDictionary.normalizeRoadNameToVietnamese(raw)
        if (!MajorRoadPolicy.isMajorRoad(roadClass = null, roadUse = null, rawName = vn)) {
            return -10
        }
        return when {
            vn.startsWith("Quốc lộ", ignoreCase = true) ||
                vn.startsWith("Cao tốc", ignoreCase = true) -> 100
            vn.startsWith("Đại lộ", ignoreCase = true) ||
                vn.startsWith("Đường tỉnh", ignoreCase = true) ||
                vn.startsWith("Tỉnh lộ", ignoreCase = true) ||
                vn.startsWith("Vành đai", ignoreCase = true) ||
                vn.startsWith("Xa lộ", ignoreCase = true) -> 80
            else -> 40
        }
    }
}
