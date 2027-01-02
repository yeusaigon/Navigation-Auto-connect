package vn.connectopen.nav.data

import org.json.JSONObject
import java.util.Locale
import kotlin.math.abs

/**
 * GPS breadcrumb sample used to map-match a straight driving trajectory onto major roads
 * rather than letting single-point intersections or roadside alleys hijack voice announcements.
 */
data class RoadTrackPoint(
    val lat: Double,
    val lng: Double,
    val accuracyM: Float = 20f,
    val bearingDeg: Float? = null,
    val speedMps: Float? = null,
    val timeMs: Long = 0L
)

/**
 * Pure Vietnamese road-name dictionary & English-to-Vietnamese road term translator.
 * Ensures TTS announcements never mix English words ("Street", "National Highway", "Expressway")
 * and never spell out raw abbreviations ("QL1", "ĐT.763", "Đ. 3/2").
 */
object VietnamNavSpeechDictionary {

    private val QL_REGEX = Regex("""\bQL\.?\s*-?\s*(\d+)\s*([A-Za-z])?\b""", RegexOption.IGNORE_CASE)
    private val CT_REGEX = Regex("""\bĐ?CT\.?\s*-?\s*(\d+)\s*([A-Za-z])?\b""", RegexOption.IGNORE_CASE)
    private val DT_REGEX = Regex("""\b(?:ĐT|DT)\.?\s*-?\s*(\d+)\s*([A-Za-z])?\b""", RegexOption.IGNORE_CASE)
    private val TL_REGEX = Regex("""\bTL\.?\s*-?\s*(\d+)\s*([A-Za-z])?\b""", RegexOption.IGNORE_CASE)
    private val HL_REGEX = Regex("""\bHL\.?\s*-?\s*(\d+)\s*([A-Za-z])?\b""", RegexOption.IGNORE_CASE)
    private val DH_REGEX = Regex("""\bĐH\.?\s*-?\s*(\d+)\s*([A-Za-z])?\b""", RegexOption.IGNORE_CASE)
    private val VD_REGEX = Regex("""\bVĐ\.?\s*-?\s*(\d+)\b""", RegexOption.IGNORE_CASE)
    private val AH_REGEX = Regex("""\bAH\.?\s*-?\s*(\d+)\b""", RegexOption.IGNORE_CASE)

    private val DL_PREFIX_REGEX = Regex("""\bĐL\.?\s+""", RegexOption.IGNORE_CASE)
    private val D_PREFIX_REGEX = Regex("""(?:^|(?<=[\s,(]))[Đđ]\.\s*""")
    private val XLHN_REGEX = Regex("""\bXLHN\b""", RegexOption.IGNORE_CASE)
    private val XL_PREFIX_REGEX = Regex("""\bXL\.?\s+""", RegexOption.IGNORE_CASE)

    private val KNOWN_DATE_SLASH_REGEX = Regex("""\b(\d{1,2})\s*/\s*(\d{1,2})\b""")

    // Leading English highway classifications
    private val EN_NATIONAL_HWY_REGEX = Regex(
        """\bNational\s+(?:Highway|Route|Road)\s*(?:No\.?\s*)?""",
        RegexOption.IGNORE_CASE
    )
    private val EN_PROVINCIAL_RD_REGEX = Regex(
        """\bProvincial\s+(?:Road|Route|Highway)\s*(?:No\.?\s*)?""",
        RegexOption.IGNORE_CASE
    )
    private val EN_RING_ROAD_REGEX = Regex(
        """\b(?:Ring\s+Road|Beltway)\s*(?:No\.?\s*)?""",
        RegexOption.IGNORE_CASE
    )
    private val EN_LEADING_EXP_REGEX = Regex(
        """^\s*(?:Expressway|Freeway|Motorway)\s+(.+)$""",
        RegexOption.IGNORE_CASE
    )
    private val EN_LEADING_BLVD_REGEX = Regex(
        """^\s*(?:Boulevard|Blvd\.?|Avenue|Ave\.?)\s+(.+)$""",
        RegexOption.IGNORE_CASE
    )
    private val EN_LEADING_HWY_REGEX = Regex(
        """^\s*(?:Highway|Hwy\.?|Route|Rte\.?)\s+(.+)$""",
        RegexOption.IGNORE_CASE
    )
    private val EN_LEADING_BRIDGE_REGEX = Regex(
        """^\s*Bridge\s+(.+)$""",
        RegexOption.IGNORE_CASE
    )

    // Trailing English suffixes ("Dong Khoi Street", "Le Loi Boulevard", "Saigon Bridge")
    private val EN_TRAILING_EXP_REGEX = Regex(
        """^(.+?)\s+(?:Expressway|Freeway|Motorway|Expy\.?)\s*$""",
        RegexOption.IGNORE_CASE
    )
    private val EN_TRAILING_BLVD_REGEX = Regex(
        """^(.+?)\s+(?:Boulevard|Blvd\.?|Avenue|Ave\.?)\s*$""",
        RegexOption.IGNORE_CASE
    )
    private val EN_TRAILING_HWY_REGEX = Regex(
        """^(.+?)\s+(?:Highway|Hwy\.?)\s*$""",
        RegexOption.IGNORE_CASE
    )
    private val EN_TRAILING_OVERPASS_REGEX = Regex(
        """^(.+?)\s+(?:Overpass|Flyover)\s*$""",
        RegexOption.IGNORE_CASE
    )
    private val EN_TRAILING_UNDERPASS_REGEX = Regex(
        """^(.+?)\s+Underpass\s*$""",
        RegexOption.IGNORE_CASE
    )
    private val EN_TRAILING_TUNNEL_REGEX = Regex(
        """^(.+?)\s+Tunnel\s*$""",
        RegexOption.IGNORE_CASE
    )
    private val EN_TRAILING_BRIDGE_REGEX = Regex(
        """^(.+?)\s+(?:Bridge|Brg\.?)\s*$""",
        RegexOption.IGNORE_CASE
    )
    private val EN_TRAILING_ROUNDABOUT_REGEX = Regex(
        """^(.+?)\s+(?:Roundabout|Rotary|Traffic\s+Circle)\s*$""",
        RegexOption.IGNORE_CASE
    )
    private val EN_TRAILING_STREET_REGEX = Regex(
        """^(.+?)\s+(?:Street|St\.?|Road|Rd\.?|Parkway|Pkwy\.?)\s*$""",
        RegexOption.IGNORE_CASE
    )

    private val EXISTING_VN_PREFIX_REGEX = Regex(
        """^(đường\s+tỉnh|đường\s+huyện|đường|phố|đại\s+lộ|quốc\s+lộ|tỉnh\s+lộ|hương\s+lộ|cao\s+tốc|xa\s+lộ|vành\s+đai|cầu\s+vượt|cầu|hầm\s+chui|hầm|vòng\s+xoay|nút\s+giao)\b""",
        RegexOption.IGNORE_CASE
    )

    fun normalizeRoadNameToVietnamese(rawName: String?): String {
        val initial = rawName?.trim().orEmpty()
        if (initial.isEmpty()) return ""

        var text = initial
            .replace(Regex("""\s*\([^)]*\)\s*"""), " ")
            .replace(Regex("""\s{2,}"""), " ")
            .trim()

        // 1. Multi-word English route designations
        text = EN_NATIONAL_HWY_REGEX.replace(text, "Quốc lộ ")
        text = EN_PROVINCIAL_RD_REGEX.replace(text, "Đường tỉnh ")
        text = EN_RING_ROAD_REGEX.replace(text, "Vành đai ")

        // 2. Trailing English road suffixes -> Vietnamese prefixes
        text = rewriteEnglishLeadingOrTrailing(text)

        // 3. Vietnamese highway abbreviations
        text = formatNumbered(CT_REGEX, text, "Cao tốc")
        text = formatNumbered(QL_REGEX, text, "Quốc lộ")
        text = formatNumbered(DT_REGEX, text, "Đường tỉnh")
        text = formatNumbered(TL_REGEX, text, "Tỉnh lộ")
        text = formatNumbered(HL_REGEX, text, "Hương lộ")
        text = formatNumbered(DH_REGEX, text, "Đường huyện")
        text = AH_REGEX.replace(text) { "Đường Xuyên Á ${it.groupValues[1]}" }
        text = VD_REGEX.replace(text) { "Vành đai ${it.groupValues[1]}" }

        // 4. Street shorthand & date-named avenues ("3/2", "30/4", "2/9")
        text = XLHN_REGEX.replace(text, "Xa lộ Hà Nội")
        text = XL_PREFIX_REGEX.replace(text, "Xa lộ ")
        text = DL_PREFIX_REGEX.replace(text, "Đại lộ ")
        text = D_PREFIX_REGEX.replace(text, "Đường ")
        text = KNOWN_DATE_SLASH_REGEX.replace(text) { m ->
            val day = m.groupValues[1].toIntOrNull()
            val month = m.groupValues[2].toIntOrNull()
            if (day != null && month != null && day in 1..31 && month in 1..12) {
                "$day tháng $month"
            } else {
                m.value
            }
        }

        // Remove leftover single dots after highway prefixes ("Quốc lộ 1." / "Quốc lộ .1")
        // and separate trailing highway branch letters ("Quốc lộ 1A" -> "Quốc lộ 1 A")
        text = text
            .replace(Regex("""^(Quốc lộ|Cao tốc|Đường tỉnh|Tỉnh lộ|Hương lộ|Đại lộ|Đường)\s*\.\s*"""), "$1 ")
            .replace(Regex("""\b(Quốc lộ|Đường tỉnh|Tỉnh lộ|Cao tốc|Vành đai)\s+(\d+)([A-Za-z])\b""")) { m ->
                "${m.groupValues[1]} ${m.groupValues[2]} ${m.groupValues[3].uppercase(Locale.ROOT)}"
            }
            .trimEnd('.', ',', ';', ' ')
            .replace(Regex("""\s{2,}"""), " ")
            .trim()
        return text
    }

    private fun rewriteEnglishLeadingOrTrailing(input: String): String {
        var text = input.trim()
        val hasVnPrefix = EXISTING_VN_PREFIX_REGEX.containsMatchIn(text)

        fun movePrefix(regex: Regex, vnPrefix: String, source: String): String? {
            val match = regex.matchEntire(source) ?: return null
            val body = match.groupValues[1].trim()
            if (body.isEmpty()) return null
            return if (EXISTING_VN_PREFIX_REGEX.containsMatchIn(body)) body else "$vnPrefix $body"
        }

        movePrefix(EN_TRAILING_EXP_REGEX, "Cao tốc", text)?.let { return it }
        movePrefix(EN_LEADING_EXP_REGEX, "Cao tốc", text)?.let { return it }
        movePrefix(EN_TRAILING_BLVD_REGEX, "Đại lộ", text)?.let { return it }
        movePrefix(EN_LEADING_BLVD_REGEX, "Đại lộ", text)?.let { return it }
        movePrefix(EN_TRAILING_HWY_REGEX, "Quốc lộ", text)?.let { return it }
        movePrefix(EN_LEADING_HWY_REGEX, "Quốc lộ", text)?.let { return it }
        movePrefix(EN_TRAILING_OVERPASS_REGEX, "Cầu vượt", text)?.let { return it }
        movePrefix(EN_TRAILING_UNDERPASS_REGEX, "Hầm chui", text)?.let { return it }
        movePrefix(EN_TRAILING_TUNNEL_REGEX, "Hầm", text)?.let { return it }
        movePrefix(EN_TRAILING_BRIDGE_REGEX, "Cầu", text)?.let { return it }
        movePrefix(EN_LEADING_BRIDGE_REGEX, "Cầu", text)?.let { return it }
        movePrefix(EN_TRAILING_ROUNDABOUT_REGEX, "Vòng xoay", text)?.let { return it }
        if (!hasVnPrefix) {
            movePrefix(EN_TRAILING_STREET_REGEX, "Đường", text)?.let { return it }
        } else {
            // Avoid double prefix if someone wrote "Đường Dong Khoi Street"
            EN_TRAILING_STREET_REGEX.matchEntire(text)?.let {
                return it.groupValues[1].trim()
            }
        }
        return text
    }

    private fun formatNumbered(regex: Regex, input: String, prefix: String): String {
        return regex.replace(input) { m ->
            val num = m.groupValues[1]
            val suffix = m.groupValues.getOrNull(2).orEmpty().uppercase(Locale.ROOT)
            if (suffix.isNotEmpty()) "$prefix $num $suffix" else "$prefix $num"
        }
    }
}

/**
 * Filters out alleys, side streets, residential blocks, frontage service roads, and junction stubs
 * so voice guidance strictly tracks major arterial/highway roads like Google Maps.
 */
object MajorRoadPolicy {

    const val MAJOR_FETCH_MIN_DISTANCE_METERS = 35.0
    const val MAJOR_FETCH_MIN_INTERVAL_MS = 5_000L

    fun shouldFetchMajorRoad(
        lastLat: Double?,
        lastLng: Double?,
        curLat: Double,
        curLng: Double,
        lastFetchMs: Long,
        nowMs: Long
    ): Boolean {
        if (lastLat == null || lastLng == null || lastFetchMs <= 0L) return true
        val elapsed = nowMs - lastFetchMs
        if (elapsed < MAJOR_FETCH_MIN_INTERVAL_MS) return false
        return RoadLocationFormatter.distanceMeters(lastLat, lastLng, curLat, curLng) >= MAJOR_FETCH_MIN_DISTANCE_METERS
    }

    private val MAJOR_ROAD_CLASSES = setOf("motorway", "trunk", "primary", "secondary")
    private val IGNORED_ROAD_CLASSES = setOf(
        "residential",
        "living_street",
        "service",
        "service_other",
        "unclassified",
        "track",
        "path",
        "pedestrian",
        "cycleway",
        "footway"
    )
    private val IGNORED_ROAD_USES = setOf(
        "service_road",
        "alley",
        "driveway",
        "parking_aisle",
        "track",
        "footway",
        "cycleway",
        "ramp",
        "turn_channel",
        "emergency_access"
    )

    private val EXPLICIT_MAJOR_PREFIX_REGEX = Regex(
        """^(quốc\s+lộ|cao\s+tốc|đại\s+lộ|đường\s+tỉnh|tỉnh\s+lộ|vành\s+đai|xa\s+lộ|đường\s+xuyên\s+á|ql\.?\s*\d|ct\.?\s*\d|đt\.?\s*\d|dt\.?\s*\d|tl\.?\s*\d|vđ\.?\s*\d)""",
        RegexOption.IGNORE_CASE
    )
    private val MINOR_KEYWORD_REGEX = Regex(
        """\b(hẻm|ngõ|ngách|kiệt|xóm|tổ|khu\s+phố|lối\s+vào|đường\s+gom|đường\s+nội\s+bộ|đường\s+nhánh|bãi\s+xe|cổng|alley|lane|frontage\s+road|service\s+road|unnamed\s+road|unknown\s+road)\b""",
        RegexOption.IGNORE_CASE
    )
    private val INTERSECTION_STUB_REGEX = Regex(
        """^(ngã\s+(?:tư|ba|năm|sáu|bảy|\d)|vòng\s+xoay|vòng\s+xuyến|nút\s+giao)\b""",
        RegexOption.IGNORE_CASE
    )
    private val MINOR_NUMBERED_LANE_REGEX = Regex(
        """^(?:đường\s+)?(?:số\s+\d+|[a-z]{1,2}\s*-?\s*\d{1,3}[a-z]?)$""",
        RegexOption.IGNORE_CASE
    )
    private val NUMERIC_ALLEY_SLASH_REGEX = Regex("""^\d+\s*/\s*\d+(?:\s*/\s*\d+)?$""")

    fun isMajorRoad(
        roadClass: String?,
        roadUse: String?,
        rawName: String?,
        isFromFeatureName: Boolean = false
    ): Boolean {
        if (isFromFeatureName) return false
        val raw = rawName?.trim().orEmpty()
        if (raw.isEmpty()) return false

        val normalizedUse = roadUse?.trim()?.lowercase(Locale.ROOT).orEmpty()
        if (normalizedUse in IGNORED_ROAD_USES) return false

        val normalizedClass = roadClass?.trim()?.lowercase(Locale.ROOT).orEmpty()
        if (normalizedClass in IGNORED_ROAD_CLASSES) return false

        val normalizedVi = VietnamNavSpeechDictionary.normalizeRoadNameToVietnamese(raw)
        if (normalizedVi.isEmpty()) return false
        if (MINOR_KEYWORD_REGEX.containsMatchIn(raw) || MINOR_KEYWORD_REGEX.containsMatchIn(normalizedVi)) {
            return false
        }
        if (INTERSECTION_STUB_REGEX.containsMatchIn(normalizedVi)) return false
        if (NUMERIC_ALLEY_SLASH_REGEX.matches(raw)) return false

        val hasExplicitHighwayPrefix = EXPLICIT_MAJOR_PREFIX_REGEX.containsMatchIn(normalizedVi)
        if (!hasExplicitHighwayPrefix && MINOR_NUMBERED_LANE_REGEX.matches(normalizedVi)) {
            return false
        }

        if (normalizedClass.isNotEmpty()) {
            if (normalizedClass in MAJOR_ROAD_CLASSES) return true
            if (normalizedClass == "tertiary") return hasExplicitHighwayPrefix
            return false
        }

        // Unknown road_class (offline platform Geocoder fallback):
        // reject lot codes / numbered lanes / alleys while allowing major highways & named boulevards.
        return !Regex("""^[A-Za-z]{1,2}\d{1,3}[A-Za-z]?$""").matches(raw)
    }

    /**
     * Picks the most legible Vietnamese highway/road name from Valhalla edge `names` array,
     * preferring full names ("Quốc lộ 13") over bare shields ("QL.13") and translating any code/English.
     */
    fun selectPreferredRoadName(names: List<String>): String? {
        if (names.isEmpty()) return null
        val cleaned = names.mapNotNull { candidate ->
            val trimmed = candidate.trim().takeIf { it.isNotEmpty() } ?: return@mapNotNull null
            if (MINOR_KEYWORD_REGEX.containsMatchIn(trimmed)) return@mapNotNull null
            trimmed to VietnamNavSpeechDictionary.normalizeRoadNameToVietnamese(trimmed)
        }.filter { it.second.isNotEmpty() }
        if (cleaned.isEmpty()) return null

        val best = cleaned.maxWithOrNull(
            compareBy<Pair<String, String>>(
                { (_, vn) -> EXPLICIT_MAJOR_PREFIX_REGEX.containsMatchIn(vn) },
                { (raw, _) -> !raw.contains('.') && !Regex("""^[A-Z]{1,3}\.?\d""").containsMatchIn(raw) },
                { (_, vn) -> vn.length }
            )
        )
        return best?.second
    }

    /**
     * Parses Valhalla `/trace_attributes` response along the recent GPS trace,
     * choosing the matched forward major road edge aligned with vehicleHeadingDeg
     * (rejecting perpendicular intersection snaps, far-off snaps, and short side spurs).
     */
    fun parseValhallaTraceMajorRoadJson(
        jsonText: String,
        vehicleHeadingDeg: Float? = null
    ): RoadInfo? {
        return runCatching {
            val root = JSONObject(jsonText)
            val edges = root.optJSONArray("edges") ?: return null
            if (edges.length() == 0) return null
            val matchedPoints = root.optJSONArray("matched_points")

            val candidateEntries = ArrayList<Pair<Int, Double>>()
            val seenIndices = HashSet<Int>()
            if (matchedPoints != null && matchedPoints.length() > 0) {
                for (i in matchedPoints.length() - 1 downTo 0) {
                    val mp = matchedPoints.optJSONObject(i) ?: continue
                    val idx = mp.optInt("edge_index", -1)
                    val snapDist = mp.optDouble("distance_from_trace_point", 0.0)
                    if (idx in 0 until edges.length() && seenIndices.add(idx)) {
                        candidateEntries.add(idx to snapDist)
                    }
                }
            } else {
                for (i in edges.length() - 1 downTo 0) {
                    candidateEntries.add(i to 0.0)
                }
            }

            var minorFallback: RoadInfo? = null
            for ((stepOffset, entry) in candidateEntries.withIndex()) {
                val (edgeIdx, snapDist) = entry
                if (snapDist > MultiSourceRoadFusion.MAX_VALHALLA_SNAP_DISTANCE_METERS) continue
                val edge = edges.optJSONObject(edgeIdx) ?: continue
                val roadClass = edge.optString("road_class").trim()
                val roadUse = edge.optString("use").trim()
                val lengthKm = edge.optDouble("length", 0.0)
                val beginHeading = if (edge.has("begin_heading")) edge.optDouble("begin_heading", Double.NaN) else null
                val endHeading = if (edge.has("end_heading")) edge.optDouble("end_heading", Double.NaN) else null
                val namesArr = edge.optJSONArray("names") ?: continue
                val names = buildList {
                    for (j in 0 until namesArr.length()) {
                        val s = namesArr.optString(j).trim()
                        if (s.isNotEmpty()) add(s)
                    }
                }
                val bestName = selectPreferredRoadName(names) ?: continue
                val headingOk = MultiSourceRoadFusion.isHeadingAlignedWithEdge(
                    vehicleHeadingDeg = vehicleHeadingDeg,
                    edgeBeginHeadingDeg = beginHeading,
                    edgeEndHeadingDeg = endHeading
                )
                val major = headingOk && isMajorRoad(roadClass = roadClass, roadUse = roadUse, rawName = bestName)
                if (major) {
                    val compactUpper = bestName.uppercase(Locale("vi", "VN"))
                    return RoadInfo(
                        displayLabel = compactUpper,
                        streetName = bestName,
                        hasStreetName = true,
                        roadClass = roadClass,
                        isMajorRoad = true
                    )
                }

                // Record current position's minor road (so RoadLocationService won't fall back to blind Geocoder)
                if (stepOffset == 0 && headingOk) {
                    minorFallback = RoadInfo(
                        displayLabel = bestName.uppercase(Locale("vi", "VN")),
                        streetName = bestName,
                        hasStreetName = true,
                        roadClass = roadClass,
                        isMajorRoad = false
                    )
                    // Only glance backward at 1..2 earlier matched edges if tail is a short junction/stub (< 85 m)
                    val isShortStub = lengthKm in 0.001..0.085 || INTERSECTION_STUB_REGEX.containsMatchIn(bestName)
                    if (!isShortStub) return minorFallback
                }
                if (stepOffset >= 2) break
            }
            minorFallback
        }.getOrNull()
    }

    /**
     * Checks directional consistency along a straight segment when bearing is known.
     */
    fun bearingDeltaDegrees(a: Float, b: Float): Float {
        val diff = abs(a - b) % 360f
        return if (diff > 180f) 360f - diff else diff
    }
}

data class RoadConfirmationResult(
    val confirmedRoadName: String?,
    val newlyConfirmedToSpeak: String?
)

/**
 * Pure Kotlin state machine enforcing the "straight-road priority + 100 m turn confirmation" rule:
 * - Driving straight on a confirmed major road ignores minor alleys, side streets, and brief junction blips.
 * - Entering a DIFFERENT major road only confirms & speaks after >= 2 consecutive fixes
 *   and >= 100 meters of sustained progress along that new road.
 */
class RoadConfirmationTracker(
    val minConfirmDistanceMeters: Double = MIN_CONFIRM_TURN_DISTANCE_METERS,
    val minConfirmFixes: Int = MIN_CONFIRM_CONSECUTIVE_FIXES
) {
    companion object {
        const val MIN_CONFIRM_TURN_DISTANCE_METERS = 100.0
        const val MIN_CONFIRM_CONSECUTIVE_FIXES = 2
        private const val MAX_TRANSIENT_MISSES = 1
    }

    var confirmedRoadKey: String? = null
        private set
    var confirmedRoadName: String? = null
        private set

    private var pendingRoadKey: String? = null
    private var pendingRoadName: String? = null
    private var pendingStartLat: Double = 0.0
    private var pendingStartLng: Double = 0.0
    private var pendingHits: Int = 0
    private var transientMisses: Int = 0

    fun onCandidateSample(
        roadName: String?,
        isMajorRoad: Boolean,
        lat: Double,
        lng: Double
    ): RoadConfirmationResult {
        val cleanName = roadName?.trim()?.takeIf { it.isNotEmpty() }
        if (!isMajorRoad || cleanName == null) {
            transientMisses++
            if (transientMisses > MAX_TRANSIENT_MISSES) {
                clearPending()
            }
            return RoadConfirmationResult(
                confirmedRoadName = confirmedRoadName,
                newlyConfirmedToSpeak = null
            )
        }

        val key = RoadSpeechPolicy.normalizeKey(cleanName)
        if (key.isEmpty()) {
            transientMisses++
            if (transientMisses > MAX_TRANSIENT_MISSES) clearPending()
            return RoadConfirmationResult(confirmedRoadName, null)
        }

        transientMisses = 0
        if (key == confirmedRoadKey) {
            clearPending()
            return RoadConfirmationResult(confirmedRoadName, null)
        }

        if (key == pendingRoadKey) {
            pendingHits++
            pendingRoadName = cleanName
            val distM = RoadLocationFormatter.distanceMeters(pendingStartLat, pendingStartLng, lat, lng)
            if (pendingHits >= minConfirmFixes && distM >= minConfirmDistanceMeters) {
                confirmedRoadKey = key
                confirmedRoadName = cleanName
                clearPending()
                return RoadConfirmationResult(
                    confirmedRoadName = confirmedRoadName,
                    newlyConfirmedToSpeak = cleanName
                )
            }
            return RoadConfirmationResult(confirmedRoadName, null)
        }

        // First sighting of a different major road at an intersection/turn -> do NOT speak yet.
        pendingRoadKey = key
        pendingRoadName = cleanName
        pendingStartLat = lat
        pendingStartLng = lng
        pendingHits = 1
        return RoadConfirmationResult(confirmedRoadName, null)
    }

    fun reset() {
        confirmedRoadKey = null
        confirmedRoadName = null
        clearPending()
    }

    private fun clearPending() {
        pendingRoadKey = null
        pendingRoadName = null
        pendingHits = 0
        transientMisses = 0
    }
}
