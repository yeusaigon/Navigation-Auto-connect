package vn.connectopen.nav.data

import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Aggregated multi-hardware & software telemetry snapshot from the car head unit:
 * - GNSS satellite lock count + average CN0 signal strength (GnssStatus)
 * - Hardware inertial compass & gyroscope yaw-rate (SensorManager)
 * - Wi-Fi connectivity & validated internet status (WifiManager / ConnectivityManager)
 * - Bluetooth car audio / hands-free profile status (BluetoothAdapter)
 * - Foreground navigation app context (Google Maps, Vietmap, Waze...)
 */
data class HardwareTelemetrySnapshot(
    val gnssSatellitesUsed: Int = 0,
    val gnssAvgCn0DbHz: Float = 0f,
    val compassHeadingDeg: Float? = null,
    val yawRateDegPerSec: Float = 0f,
    val hasValidatedInternet: Boolean = true,
    val wifiConnected: Boolean = false,
    val bluetoothCarConnected: Boolean = false,
    val isNavigationAppForeground: Boolean = false
) {
    val hasStrongGnssLock: Boolean
        get() = gnssSatellitesUsed >= 4 && (gnssAvgCn0DbHz <= 0f || gnssAvgCn0DbHz >= 18f)
}

/**
 * Multi-hardware sensor fusion, kinematic outlier rejection, bearing-constrained OSRM matching,
 * and indoor Wi-Fi drift suppression for ultra-accurate major-road voice announcements.
 */
object MultiSourceRoadFusion {

    const val MAX_PLAUSIBLE_VEHICLE_SPEED_MPS = 55.0 // ~198 km/h
    const val HEADING_ALIGNMENT_TOLERANCE_DEG = 50f
    const val MAX_OSRM_SNAP_DISTANCE_METERS = 35.0
    const val MAX_VALHALLA_SNAP_DISTANCE_METERS = 45.0

    /**
     * Blocks physically impossible GPS/Wi-Fi teleport jumps and prevents coarse cell/Wi-Fi fixes
     * from polluting an active multi-satellite GNSS highway trajectory.
     */
    fun isPlausibleKinematicFix(
        prev: RoadTrackPoint?,
        curLat: Double,
        curLng: Double,
        curTimeMs: Long,
        accuracyM: Float,
        telemetry: HardwareTelemetrySnapshot
    ): Boolean {
        val safeAcc = if (accuracyM > 0f) accuracyM else 60f
        if (telemetry.hasStrongGnssLock && safeAcc > 55f) {
            return false
        }
        if (prev == null) return safeAcc <= 90f

        val dtMs = curTimeMs - prev.timeMs
        if (dtMs <= 0L) return true
        val dtSec = dtMs / 1000.0
        if (dtSec < 0.8) return true

        val distM = RoadLocationFormatter.distanceMeters(prev.lat, prev.lng, curLat, curLng)
        val impliedSpeedMps = distM / dtSec
        return impliedSpeedMps <= MAX_PLAUSIBLE_VEHICLE_SPEED_MPS
    }

    /**
     * Detects stationary indoor/garage Wi-Fi location drift when satellites are weak and car BT is idle.
     */
    fun isIndoorWifiStationaryJitter(
        speedMps: Float?,
        telemetry: HardwareTelemetrySnapshot
    ): Boolean {
        val stationary = speedMps != null && speedMps < 0.9f
        return stationary &&
            !telemetry.hasStrongGnssLock &&
            telemetry.wifiConnected &&
            !telemetry.bluetoothCarConnected
    }

    /**
     * Computes great-circle forward bearing [0, 360) from (lat1, lng1) to (lat2, lng2).
     */
    fun computeBearingDegrees(lat1: Double, lng1: Double, lat2: Double, lng2: Double): Float {
        val phi1 = Math.toRadians(lat1)
        val phi2 = Math.toRadians(lat2)
        val dLon = Math.toRadians(lng2 - lng1)
        val y = sin(dLon) * cos(phi2)
        val x = cos(phi1) * sin(phi2) - sin(phi1) * cos(phi2) * cos(dLon)
        val deg = Math.toDegrees(atan2(y, x))
        return (((deg % 360.0) + 360.0) % 360.0).toFloat()
    }

    /**
     * Fuses live GPS Doppler bearing, geometric GPS trail vector, and hardware magnetometer/rotation-vector compass.
     */
    fun resolveFusedHeadingDeg(
        gpsBearingDeg: Float?,
        gpsSpeedMps: Float?,
        prevPoint: RoadTrackPoint?,
        curLat: Double,
        curLng: Double,
        compassHeadingDeg: Float?
    ): Float? {
        if (gpsBearingDeg != null && gpsBearingDeg in 0f..360f && (gpsSpeedMps ?: 0f) >= 3.0f) {
            return gpsBearingDeg % 360f
        }
        if (prevPoint != null) {
            val d = RoadLocationFormatter.distanceMeters(prevPoint.lat, prevPoint.lng, curLat, curLng)
            if (d >= 20.0) {
                return computeBearingDegrees(prevPoint.lat, prevPoint.lng, curLat, curLng)
            }
        }
        return compassHeadingDeg?.let { ((it % 360f) + 360f) % 360f }
    }

    /**
     * Rejects perpendicular cross-streets (~90 deg) at intersections by checking vehicle heading
     * against Valhalla's matched edge begin_heading / end_heading.
     */
    fun isHeadingAlignedWithEdge(
        vehicleHeadingDeg: Float?,
        edgeBeginHeadingDeg: Double?,
        edgeEndHeadingDeg: Double?,
        toleranceDeg: Float = HEADING_ALIGNMENT_TOLERANCE_DEG
    ): Boolean {
        if (vehicleHeadingDeg == null) return true
        val headings = listOfNotNull(edgeBeginHeadingDeg?.toFloat(), edgeEndHeadingDeg?.toFloat())
            .filter { !it.isNaN() }
        if (headings.isEmpty()) return true
        return headings.any { h ->
            MajorRoadPolicy.bearingDeltaDegrees(vehicleHeadingDeg, h) <= toleranceDeg
        }
    }

    /**
     * Parses OSRM `/nearest/v1/driving/{lon},{lat}?number=3&bearings={heading},40` response,
     * selecting the closest bearing-aligned major road within maxSnapDistanceM.
     */
    fun parseOsrmNearestMajorRoadJson(
        jsonText: String,
        maxSnapDistanceM: Double = MAX_OSRM_SNAP_DISTANCE_METERS
    ): RoadInfo? {
        return runCatching {
            val root = JSONObject(jsonText)
            if (!root.optString("code").equals("Ok", ignoreCase = true)) return null
            val waypoints = root.optJSONArray("waypoints") ?: return null
            for (i in 0 until waypoints.length()) {
                val wp = waypoints.optJSONObject(i) ?: continue
                val dist = wp.optDouble("distance", Double.MAX_VALUE)
                if (dist > maxSnapDistanceM) continue
                val rawName = wp.optString("name").trim()
                if (rawName.isEmpty()) continue
                val vnName = VietnamNavSpeechDictionary.normalizeRoadNameToVietnamese(rawName)
                if (vnName.isEmpty()) continue
                if (!MajorRoadPolicy.isMajorRoad(roadClass = null, roadUse = null, rawName = vnName)) {
                    continue
                }
                return RoadInfo(
                    displayLabel = vnName.uppercase(Locale("vi", "VN")),
                    streetName = vnName,
                    hasStreetName = true,
                    roadClass = null,
                    isMajorRoad = true
                )
            }
            null
        }.getOrNull()
    }
}

/**
 * Compact offline spatial tile cache (~140m cells, LRU max 160 cells) of confirmed major roads.
 * Allows instant offline road recall inside tunnels, underpasses, and rural 4G dead zones.
 */
class RoadSpatialCache(private val maxEntries: Int = 160) {

    private data class CachedCell(
        val roadName: String,
        val roadClass: String?
    )

    private val cells = LinkedHashMap<String, CachedCell>(maxEntries, 0.75f, true)

    @Synchronized
    fun recordConfirmedMajorRoad(lat: Double, lng: Double, roadName: String, roadClass: String? = null) {
        val clean = VietnamNavSpeechDictionary.normalizeRoadNameToVietnamese(roadName)
        if (clean.isEmpty()) return
        val key = cellKey(lat, lng)
        cells[key] = CachedCell(clean, roadClass)
        while (cells.size > maxEntries) {
            val eldest = cells.entries.iterator().next().key
            cells.remove(eldest)
        }
    }

    @Synchronized
    fun lookupNearest(lat: Double, lng: Double): RoadInfo? {
        val baseLat = (lat * GRID_SCALE).roundToInt()
        val baseLng = (lng * GRID_SCALE).roundToInt()
        val offsets = intArrayOf(0, -1, 1)
        for (dLat in offsets) {
            for (dLng in offsets) {
                val hit = cells["${baseLat + dLat}_${baseLng + dLng}"] ?: continue
                return RoadInfo(
                    displayLabel = hit.roadName.uppercase(Locale("vi", "VN")),
                    streetName = hit.roadName,
                    hasStreetName = true,
                    roadClass = hit.roadClass,
                    isMajorRoad = true
                )
            }
        }
        return null
    }

    @Synchronized
    fun toJson(): String {
        val arr = JSONArray()
        for ((k, v) in cells) {
            val obj = JSONObject()
                .put("k", k)
                .put("n", v.roadName)
            if (!v.roadClass.isNullOrBlank()) obj.put("c", v.roadClass)
            arr.put(obj)
        }
        return arr.toString()
    }

    @Synchronized
    fun loadFromJson(raw: String?) {
        if (raw.isNullOrBlank()) return
        runCatching {
            val arr = JSONArray(raw)
            cells.clear()
            for (i in 0 until arr.length().coerceAtMost(maxEntries)) {
                val obj = arr.optJSONObject(i) ?: continue
                val k = obj.optString("k").trim()
                val n = obj.optString("n").trim()
                val c = obj.optString("c").trim().takeIf { it.isNotEmpty() }
                if (k.isNotEmpty() && n.isNotEmpty()) {
                    cells[k] = CachedCell(n, c)
                }
            }
        }
    }

    @Synchronized
    fun size(): Int = cells.size

    companion object {
        // ~1/700 deg latitude ~= 158 meters grid resolution
        private const val GRID_SCALE = 700.0

        private fun cellKey(lat: Double, lng: Double): String =
            "${(lat * GRID_SCALE).roundToInt()}_${(lng * GRID_SCALE).roundToInt()}"
    }
}
