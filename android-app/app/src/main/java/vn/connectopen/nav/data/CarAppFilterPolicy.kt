package vn.connectopen.nav.data

/**
 * Widget placement metadata hosted inside CarLauncherActivity's AppWidgetHost.
 */
data class LauncherWidgetEntry(
    val appWidgetId: Int,
    val widthDp: Int = DEFAULT_WIDTH_DP,
    val heightDp: Int = DEFAULT_HEIGHT_DP
) {
    fun normalized(): LauncherWidgetEntry = copy(
        widthDp = widthDp.coerceIn(MIN_WIDTH_DP, MAX_WIDTH_DP),
        heightDp = heightDp.coerceIn(MIN_HEIGHT_DP, MAX_HEIGHT_DP)
    )

    companion object {
        const val MIN_WIDTH_DP = 180
        const val MAX_WIDTH_DP = 520
        const val DEFAULT_WIDTH_DP = 340
        const val MIN_HEIGHT_DP = 76
        const val MAX_HEIGHT_DP = 220
        const val DEFAULT_HEIGHT_DP = 96
    }
}

/**
 * Pure Kotlin auto-filtering & curation policy for the Car Launcher App Drawer & Home Dock.
 * Automatically surfaces driving, navigation, radio/music, dashcam, and car-link apps while
 * hiding mobile/system clutter unless explicitly overridden by the driver.
 */
object CarAppFilterPolicy {

    private val HARD_CAR_PACKAGES = setOf(
        "com.google.android.apps.maps",
        "vn.vietmap.s2",
        "com.vietmap.live",
        "com.navitel",
        "com.waze",
        "com.sygic.aura",
        "com.here.app.maps",
        "vn.personal.vohradio",
        "vn.connectopen.pod",
        "vn.connectopen.care",
        "vn.connectopen.doc",
        "com.google.android.youtube",
        "com.google.android.apps.youtube.music",
        "com.spotify.music",
        "com.zing.mp3",
        "ht.nct",
        "com.apple.android.music",
        "com.maxmpz.audioplayer",
        "org.videolan.vlc",
        "cn.manstep.phonemirrorBox", // AutoKit
        "com.zjinnova.zlink",
        "com.carlinkit.autokit",
        "com.zing.zalo",
        "org.telegram.messenger",
        "com.android.chrome",
        "com.android.settings"
    )

    private val CAR_PACKAGE_TOKENS = listOf(
        "maps", "vietmap", "navitel", "waze", "sygic", "navi", "gps",
        "radio", "voh", "vov", "music", "spotify", "zing", "youtube", "podcast",
        "autokit", "carlink", "zlink", "tlink", "phonemirror", "carplay", "androidauto",
        "dashcam", "dvr", "adas", "obd", "torque", "tpms", "cam360", "camera360",
        "connectopen"
    )

    private val CLUTTER_TOKENS = listOf(
        "calculator", "calendar", "deskclock", "clock", "contacts", "soundrecorder",
        "recorder", "stk", "sim", "documentsui", "files", "gallery", "photos",
        "vending", "feedback", "bugreport", "backup", "printspooler", "stkapp",
        "compass", "weather"
    )

    private val HOME_DOCK_SEEDS = listOf(
        "com.google.android.apps.maps",
        "com.vietmap.live",
        "vn.vietmap.s2",
        "cn.manstep.phonemirrorBox",
        "vn.personal.vohradio",
        "com.google.android.youtube"
    )

    fun isAutoCarApp(packageName: String, label: String = ""): Boolean {
        val pkgLower = packageName.lowercase()
        val labelLower = label.lowercase()
        if (pkgLower in HARD_CAR_PACKAGES) return true
        if (CLUTTER_TOKENS.any { pkgLower.contains(it) }) return false
        if (CAR_PACKAGE_TOKENS.any { pkgLower.contains(it) || labelLower.contains(it) }) return true
        if (labelLower.contains("bản đồ") ||
            labelLower.contains("dẫn đường") ||
            labelLower.contains("đài") ||
            labelLower.contains("nhạc") ||
            labelLower.contains("camera") ||
            labelLower.contains("cài đặt") ||
            labelLower.contains("điện thoại")
        ) {
            return true
        }
        return false
    }

    fun shouldDisplayInDrawer(
        packageName: String,
        label: String,
        autoFilterEnabled: Boolean,
        manualShown: Set<String>,
        manualHidden: Set<String>
    ): Boolean {
        if (packageName in manualHidden) return false
        if (!autoFilterEnabled) return true
        if (packageName in manualShown) return true
        return isAutoCarApp(packageName, label)
    }

    fun resolveHomeDockApps(
        savedDock: List<String>,
        hasCustomizedDock: Boolean,
        installedLaunchables: List<String>,
        maxCount: Int = 5
    ): List<String> {
        val installedSet = installedLaunchables.toSet()
        val limit = maxCount.coerceIn(1, 6)
        val cleaned = savedDock
            .filter { it in installedSet }
            .distinct()
            .take(limit)
        if (hasCustomizedDock || cleaned.isNotEmpty()) return cleaned

        val seeded = ArrayList<String>(limit)
        for (pkg in HOME_DOCK_SEEDS) {
            if (pkg in installedSet && pkg !in seeded) {
                seeded.add(pkg)
                if (seeded.size >= limit) return seeded
            }
        }
        for (pkg in installedLaunchables) {
            if (pkg !in seeded && isAutoCarApp(pkg)) {
                seeded.add(pkg)
                if (seeded.size >= limit) return seeded
            }
        }
        return seeded
    }

    fun serializeWidgets(widgets: List<LauncherWidgetEntry>): String =
        widgets.joinToString(";") { entry ->
            val n = entry.normalized()
            "${n.appWidgetId},${n.widthDp},${n.heightDp}"
        }

    fun parseWidgets(raw: String?): List<LauncherWidgetEntry> {
        if (raw.isNullOrBlank()) return emptyList()
        return raw.split(';')
            .mapNotNull { token ->
                val parts = token.split(',')
                val id = parts.getOrNull(0)?.trim()?.toIntOrNull() ?: return@mapNotNull null
                val w = parts.getOrNull(1)?.trim()?.toIntOrNull() ?: LauncherWidgetEntry.DEFAULT_WIDTH_DP
                val h = parts.getOrNull(2)?.trim()?.toIntOrNull() ?: LauncherWidgetEntry.DEFAULT_HEIGHT_DP
                LauncherWidgetEntry(id, w, h).normalized()
            }
            .distinctBy { it.appWidgetId }
    }
}
