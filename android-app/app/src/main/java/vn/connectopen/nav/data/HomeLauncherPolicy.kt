package vn.connectopen.nav.data

import java.net.URI
import java.net.URLEncoder

enum class DayPhase {
    DAWN,
    NOON,
    SUNSET,
    NIGHT
}

enum class WeatherEffect {
    NONE,
    SUNNY,
    CLOUDY,
    RAIN,
    STORM
}

enum class WallpaperMode {
    DYNAMIC_XL7,
    DYNAMIC_UNIVERSAL,
    SYSTEM_WALLPAPER,
    CUSTOM_IMAGE
}

data class HomeWeatherSnapshot(
    val tempC: Int,
    val labelVi: String,
    val effect: WeatherEffect,
    val localityLabel: String,
    val fetchedAtMs: Long
)

data class HomeAppPlacement(
    val packageName: String,
    val col: Int,
    val row: Int
) {
    fun normalized(cols: Int = HomeLauncherPolicy.GRID_COLS, rows: Int = HomeLauncherPolicy.GRID_ROWS): HomeAppPlacement =
        copy(
            col = col.coerceIn(0, cols - 1),
            row = row.coerceIn(0, rows - 1)
        )
}

/**
 * Pure Kotlin policy powering Nav Connect v21 Car Launcher:
 * - Time-of-day dynamic wallpaper phase (Dawn / Noon / Sunset / Night)
 * - Weather effect mapping & clean 2-level Vietnamese administrative locality formatting
 * - Free 8x4 desktop grid placement with drag-to-move / drag-to-swap (no 5-app cap)
 * - 1-tap Navigation + FM Split-Screen URI builder
 */
object HomeLauncherPolicy {

    const val GRID_COLS = 8
    const val GRID_ROWS = 4
    const val WEATHER_STARTUP_DELAY_MS = 10_000L
    const val WEATHER_CACHE_TTL_MS = 30 * 60_000L

    fun resolveDayPhase(hour: Int, minute: Int): DayPhase {
        val total = (hour.coerceIn(0, 23) * 60) + minute.coerceIn(0, 59)
        return when {
            total in 300 until 510 -> DayPhase.DAWN    // 05:00 - 08:29
            total in 510 until 990 -> DayPhase.NOON    // 08:30 - 16:29
            total in 990 until 1140 -> DayPhase.SUNSET // 16:30 - 18:59
            else -> DayPhase.NIGHT                     // 19:00 - 04:59
        }
    }

    fun isDarkDialForPhase(phase: DayPhase): Boolean =
        phase == DayPhase.SUNSET || phase == DayPhase.NIGHT

    fun weatherEffectFromWmoCode(code: Int): Pair<WeatherEffect, String> = when (code) {
        0 -> WeatherEffect.SUNNY to "Trời quang"
        1 -> WeatherEffect.SUNNY to "Nắng nhẹ"
        2 -> WeatherEffect.CLOUDY to "Ít mây"
        3 -> WeatherEffect.CLOUDY to "Nhiều mây"
        45, 48 -> WeatherEffect.CLOUDY to "Sương mù"
        51, 53, 55, 56, 57, 61, 63, 65, 66, 67, 80, 81, 82 -> WeatherEffect.RAIN to "Mưa rào"
        71, 73, 75, 77, 85, 86 -> WeatherEffect.CLOUDY to "Có tuyết"
        95, 96, 99 -> WeatherEffect.STORM to "Mưa giông"
        else -> WeatherEffect.CLOUDY to "Nhiều mây"
    }

    /**
     * Formats clean Vietnamese locality for Home Weather (NEVER includes street/house/lot codes):
     * - twoLevel = true:  "Phường Sài Gòn, TP. Hồ Chí Minh" or "Thành phố Biên Hòa, Đồng Nai"
     * - twoLevel = false: "Thành phố Hồ Chí Minh" or "Đồng Nai"
     */
    fun formatTwoLevelLocality(
        subLocality: String?,
        districtOrCity: String?,
        province: String?,
        twoLevel: Boolean = true
    ): String {
        val cleanProv = normalizeProvince(province)
        if (!twoLevel) {
            return cleanProv.ifBlank { normalizeAdminUnit(districtOrCity).ifBlank { "Việt Nam" } }
        }
        val wardOrCity = normalizeAdminUnit(subLocality).ifBlank { normalizeAdminUnit(districtOrCity) }
        return when {
            wardOrCity.isNotBlank() && cleanProv.isNotBlank() &&
                !wardOrCity.equals(cleanProv, ignoreCase = true) &&
                !cleanProv.contains(wardOrCity, ignoreCase = true) -> {
                val shortProv = if (cleanProv.equals("Thành phố Hồ Chí Minh", ignoreCase = true)) {
                    "TP. Hồ Chí Minh"
                } else {
                    cleanProv
                }
                "$wardOrCity, $shortProv"
            }
            cleanProv.isNotBlank() -> cleanProv
            wardOrCity.isNotBlank() -> wardOrCity
            else -> ""
        }
    }

    private fun normalizeProvince(raw: String?): String {
        val s = raw?.trim().orEmpty()
        if (s.isBlank()) return ""
        return when {
            s.equals("Ho Chi Minh", ignoreCase = true) ||
                s.equals("Ho Chi Minh City", ignoreCase = true) ||
                s.equals("TP. Hồ Chí Minh", ignoreCase = true) ||
                s.equals("TP.HCM", ignoreCase = true) ||
                s.equals("TPHCM", ignoreCase = true) -> "Thành phố Hồ Chí Minh"
            s.startsWith("Tỉnh ", ignoreCase = true) -> s.removeRange(0, 5).trim()
            else -> s
        }
    }

    private fun normalizeAdminUnit(raw: String?): String {
        val s = raw?.trim().orEmpty()
        if (s.isBlank()) return ""
        // Skip postal/lot codes like "70000" or "DN6"
        if (s.all { it.isDigit() || it == '-' || it == ' ' }) return ""
        if (s.length <= 4 && s.any { it.isDigit() }) return ""
        return s
    }

    fun serializeGrid(items: List<HomeAppPlacement>): String =
        items.distinctBy { it.packageName }
            .joinToString(";") { p ->
                val n = p.normalized()
                "${n.packageName}@${n.col},${n.row}"
            }

    fun parseGrid(raw: String?): List<HomeAppPlacement> {
        if (raw.isNullOrBlank()) return emptyList()
        val usedCells = HashSet<Pair<Int, Int>>()
        val result = ArrayList<HomeAppPlacement>()
        raw.split(';').forEach { token ->
            val atIdx = token.lastIndexOf('@')
            if (atIdx <= 0) return@forEach
            val pkg = token.substring(0, atIdx).trim()
            if (pkg.isEmpty()) return@forEach
            val coords = token.substring(atIdx + 1).split(',')
            val col = coords.getOrNull(0)?.trim()?.toIntOrNull()?.coerceIn(0, GRID_COLS - 1) ?: return@forEach
            val row = coords.getOrNull(1)?.trim()?.toIntOrNull()?.coerceIn(0, GRID_ROWS - 1) ?: return@forEach
            val cell = col to row
            if (usedCells.add(cell) && result.none { it.packageName == pkg }) {
                result.add(HomeAppPlacement(pkg, col, row))
            }
        }
        return result
    }

    /**
     * Migrates legacy 1D dock list into the new free 8x4 grid starting along column 0 (and spilling cleanly
     * into column 1, 7, 6... while keeping center title & analog clock unobstructed).
     */
    fun resolveInitialGrid(
        savedGrid: List<HomeAppPlacement>,
        legacyDock: List<String>,
        hasCustomized: Boolean,
        installedLaunchables: List<String>
    ): List<HomeAppPlacement> {
        val installedSet = installedLaunchables.toSet()
        val fromGrid = savedGrid.filter { it.packageName in installedSet }.distinctBy { it.packageName }
        if (fromGrid.isNotEmpty() || hasCustomized) return fromGrid

        val seedPkgs = if (legacyDock.isNotEmpty()) {
            legacyDock.filter { it in installedSet }.distinct()
        } else {
            CarAppFilterPolicy.resolveHomeDockApps(
                savedDock = emptyList(),
                hasCustomizedDock = false,
                installedLaunchables = installedLaunchables,
                maxCount = 5
            )
        }
        val placements = ArrayList<HomeAppPlacement>(seedPkgs.size)
        for (pkg in seedPkgs) {
            val slot = findNextFreeCell(placements) ?: break
            placements.add(HomeAppPlacement(pkg, slot.first, slot.second))
        }
        return placements
    }

    /**
     * Preferred column fill order keeps the top-center Art title & centered analog clock open.
     */
    fun findNextFreeCell(existing: List<HomeAppPlacement>): Pair<Int, Int>? {
        val occupied = existing.map { it.col to it.row }.toSet()
        val preferredCols = listOf(0, 1, 7, 6, 2, 5, 3, 4)
        for (c in preferredCols) {
            for (r in 0 until GRID_ROWS) {
                if (c in 2..5 && r in 0..2) continue // preserve centered title + round clock
                if ((c to r) !in occupied) return c to r
            }
        }
        for (c in 0 until GRID_COLS) {
            for (r in 0 until GRID_ROWS) {
                if ((c to r) !in occupied) return c to r
            }
        }
        return null
    }

    fun moveOrSwap(
        items: List<HomeAppPlacement>,
        movingPkg: String,
        targetCol: Int,
        targetRow: Int
    ): List<HomeAppPlacement> {
        val clampedCol = targetCol.coerceIn(0, GRID_COLS - 1)
        val clampedRow = targetRow.coerceIn(0, GRID_ROWS - 1)
        val moving = items.firstOrNull { it.packageName == movingPkg } ?: return items
        if (moving.col == clampedCol && moving.row == clampedRow) return items
        val occupant = items.firstOrNull {
            it.col == clampedCol && it.row == clampedRow && it.packageName != movingPkg
        }
        return items.map { entry ->
            when (entry.packageName) {
                movingPkg -> entry.copy(col = clampedCol, row = clampedRow)
                occupant?.packageName -> entry.copy(col = moving.col, row = moving.row)
                else -> entry
            }
        }
    }

    fun buildGoogleMapsNavUri(destinationQuery: String): String {
        val clean = destinationQuery.trim()
        val encoded = URLEncoder.encode(clean, "UTF-8")
        return "google.navigation:q=$encoded"
    }

    const val DEFAULT_MINI_MAP_URL = "https://www.google.com/maps"

    private val ALLOWED_MAPS_HOSTS = setOf(
        "google.com",
        "www.google.com",
        "maps.google.com",
        "m.google.com",
        "google.com.vn",
        "www.google.com.vn",
        "maps.google.com.vn",
        "maps.app.goo.gl",
        "goo.gl"
    )

    fun buildGoogleMapsWebUrl(query: String? = null): String {
        val clean = query?.trim().orEmpty()
        if (clean.isEmpty()) return DEFAULT_MINI_MAP_URL
        val encoded = URLEncoder.encode(clean, "UTF-8")
        return "https://www.google.com/maps/search/?api=1&query=$encoded"
    }

    fun isAllowedMapsWebUrl(rawUrl: String?): Boolean {
        if (rawUrl.isNullOrBlank()) return false
        return runCatching {
            val uri = URI(rawUrl.trim())
            if (!uri.scheme.equals("https", ignoreCase = true)) return false
            val host = uri.host?.lowercase()?.trimEnd('.') ?: return false
            host in ALLOWED_MAPS_HOSTS || host.endsWith(".google.com") || host.endsWith(".google.com.vn")
        }.getOrDefault(false)
    }

    fun isAllowedMapsGeolocationOrigin(origin: String?): Boolean = isAllowedMapsWebUrl(origin)

    fun findBestFmPackage(installedPackages: Collection<String>): String? {
        val preferred = listOf("vn.personal.vohradio", "vn.connectopen.fm", "vn.vov.media")
        return preferred.firstOrNull { it in installedPackages }
            ?: installedPackages.firstOrNull { it.contains("vohradio", ignoreCase = true) || it.contains("fmradio", ignoreCase = true) }
    }
}
