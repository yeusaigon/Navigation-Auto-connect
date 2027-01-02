package vn.connectopen.nav.data

/**
 * Pure Kotlin MRU recent-apps & pinned-apps list policy for the car head-unit quick switcher.
 */
object RecentAppsPolicy {

    private val SYSTEM_IGNORED_PACKAGES = setOf(
        "com.android.systemui",
        "com.android.settings.intelligence",
        "com.google.android.permissioncontroller",
        "com.android.permissioncontroller"
    )

    val PREFERRED_CAR_SEED_PACKAGES = listOf(
        "com.google.android.apps.maps",
        "vn.personal.vohradio",
        "vn.connectopen.pod",
        "vn.connectopen.care",
        "vn.connectopen.doc",
        "com.google.android.youtube",
        "com.spotify.music",
        "com.waze",
        "com.zing.mp3",
        "vn.vietmap.s2",
        "com.vietmap.live"
    )

    val PREFERRED_NAV_SPLIT_PRIMARY = listOf(
        "com.google.android.apps.maps",
        "vn.vietmap.s2",
        "com.vietmap.live",
        "com.waze"
    )

    val PREFERRED_NAV_SPLIT_SECONDARY = listOf(
        "vn.personal.vohradio",
        "vn.connectopen.pod",
        "com.google.android.youtube",
        "com.spotify.music",
        "com.zing.mp3"
    )

    private val DEFAULT_SPLIT_RECIPES: List<Pair<List<String>, List<String>>> = listOf(
        PREFERRED_NAV_SPLIT_PRIMARY to listOf(
            "com.google.android.youtube",
            "com.spotify.music",
            "com.zing.mp3",
            "vn.personal.vohradio",
            "vn.connectopen.pod"
        ),
        PREFERRED_NAV_SPLIT_PRIMARY to listOf(
            "vn.personal.vohradio",
            "vn.connectopen.pod",
            "com.zing.mp3",
            "com.spotify.music",
            "com.google.android.youtube"
        ),
        listOf(
            "com.google.android.youtube",
            "com.spotify.music",
            "com.zing.mp3",
            "vn.connectopen.care"
        ) to listOf(
            "vn.personal.vohradio",
            "vn.connectopen.pod",
            "vn.connectopen.doc",
            "com.google.android.apps.maps"
        )
    )

    fun parseSplitPairs(raw: String?): List<SplitAppPair> {
        if (raw.isNullOrBlank()) return emptyList()
        return raw.split(';')
            .mapNotNull { entry ->
                val parts = entry.split('|')
                val left = parts.getOrNull(0)?.trim()?.takeIf { it.isNotEmpty() }
                val right = parts.getOrNull(1)?.trim()?.takeIf { it.isNotEmpty() }
                if (left == null && right == null) null else SplitAppPair(left, right)
            }
            .take(NavSettings.MAX_SPLIT_PAIRS)
    }

    fun serializeSplitPairs(pairs: List<SplitAppPair>): String =
        pairs.take(NavSettings.MAX_SPLIT_PAIRS)
            .joinToString(";") { "${it.primaryPkg.orEmpty()}|${it.secondaryPkg.orEmpty()}" }

    /**
     * Resolves 3 default (or 1..4 user-customized) distinct split-screen app pairs.
     * Backward-compatible with legacy single-pair preferences.
     */
    fun resolveSplitPairs(
        pairs: List<SplitAppPair>,
        hasCustomizedPairs: Boolean,
        legacyPrimaryPkg: String?,
        legacySecondaryPkg: String?,
        hasLegacyCustomized: Boolean,
        installedLaunchables: List<String>,
        extraIgnored: Set<String> = emptySet(),
        defaultCount: Int = NavSettings.DEFAULT_SPLIT_PAIRS_COUNT
    ): List<SplitAppPair> {
        val installedSet = installedLaunchables.toSet()
        fun cleanPkg(pkg: String?): String? =
            pkg?.takeIf { it in installedSet && it !in SYSTEM_IGNORED_PACKAGES && it !in extraIgnored }

        if (hasCustomizedPairs) {
            val cleaned = pairs.take(NavSettings.MAX_SPLIT_PAIRS).mapNotNull { pair ->
                val p = cleanPkg(pair.primaryPkg)
                val s = cleanPkg(pair.secondaryPkg)?.takeIf { it != p }
                if (p == null && s == null) null else SplitAppPair(p, s)
            }
            if (cleaned.isNotEmpty()) return cleaned
        }

        val targetCount = defaultCount.coerceIn(1, NavSettings.MAX_SPLIT_PAIRS)
        val result = ArrayList<SplitAppPair>(targetCount)
        val usedSignatures = HashSet<Pair<String, String>>()

        fun addIfDistinct(p: String?, s: String?): Boolean {
            if (p == null || s == null || p == s) return false
            val sig = p to s
            if (sig in usedSignatures) return false
            usedSignatures.add(sig)
            result.add(SplitAppPair(p, s))
            return true
        }

        if (hasLegacyCustomized) {
            val lp = cleanPkg(legacyPrimaryPkg)
            val ls = cleanPkg(legacySecondaryPkg)?.takeIf { it != lp }
            if (lp != null && ls != null) {
                addIfDistinct(lp, ls)
            }
        }

        val candidates = installedLaunchables.filter {
            it !in SYSTEM_IGNORED_PACKAGES && it !in extraIgnored
        }

        for ((leftPrefs, rightPrefs) in DEFAULT_SPLIT_RECIPES) {
            if (result.size >= targetCount) break
            val left = leftPrefs.firstOrNull { it in installedSet && it !in extraIgnored }
                ?: candidates.firstOrNull()
            val right = rightPrefs.firstOrNull { it in installedSet && it !in extraIgnored && it != left }
                ?: candidates.firstOrNull { it != left && (left to it) !in usedSignatures }
            addIfDistinct(left, right)
        }

        outer@ for (i in candidates.indices) {
            for (j in candidates.indices) {
                if (result.size >= targetCount) break@outer
                if (i == j) continue
                addIfDistinct(candidates[i], candidates[j])
            }
        }

        if (result.isEmpty()) {
            val fallback = resolveSplitPair(
                primaryPkg = legacyPrimaryPkg,
                secondaryPkg = legacySecondaryPkg,
                hasCustomizedPair = hasLegacyCustomized,
                installedLaunchables = installedLaunchables,
                extraIgnored = extraIgnored
            )
            if (fallback.first != null || fallback.second != null) {
                result.add(SplitAppPair(fallback.first, fallback.second))
            }
        }
        return result
    }

    fun updateSplitPairAt(
        current: List<SplitAppPair>,
        index: Int,
        primaryPkg: String?,
        secondaryPkg: String?
    ): List<SplitAppPair> {
        val mutable = current.toMutableList()
        while (mutable.size <= index && mutable.size < NavSettings.MAX_SPLIT_PAIRS) {
            mutable.add(SplitAppPair(null, null))
        }
        if (index in mutable.indices) {
            val safeSecondary = secondaryPkg?.takeIf { it != primaryPkg }
            mutable[index] = SplitAppPair(primaryPkg, safeSecondary)
        }
        return mutable.take(NavSettings.MAX_SPLIT_PAIRS)
    }

    fun addSplitPairSlot(
        current: List<SplitAppPair>,
        installedLaunchables: List<String>,
        extraIgnored: Set<String> = emptySet()
    ): List<SplitAppPair> {
        if (current.size >= NavSettings.MAX_SPLIT_PAIRS) return current
        val existingSigs = current.mapNotNull {
            val p = it.primaryPkg
            val s = it.secondaryPkg
            if (p != null && s != null) p to s else null
        }.toSet()
        val candidates = installedLaunchables.filter {
            it !in SYSTEM_IGNORED_PACKAGES && it !in extraIgnored
        }
        var nextPair: SplitAppPair? = null
        outer@ for (p in candidates) {
            for (s in candidates) {
                if (p != s && (p to s) !in existingSigs) {
                    nextPair = SplitAppPair(p, s)
                    break@outer
                }
            }
        }
        val toAdd = nextPair ?: SplitAppPair(candidates.getOrNull(0), candidates.getOrNull(1))
        return (current + toAdd).take(NavSettings.MAX_SPLIT_PAIRS)
    }

    /**
     * Resolves a valid pair of distinct installed apps for 1-tap split screen.
     */
    fun resolveSplitPair(
        primaryPkg: String?,
        secondaryPkg: String?,
        hasCustomizedPair: Boolean,
        installedLaunchables: List<String>,
        extraIgnored: Set<String> = emptySet()
    ): Pair<String?, String?> {
        val installedSet = installedLaunchables.toSet()
        val cleanPrimary = primaryPkg?.takeIf {
            it in installedSet && it !in SYSTEM_IGNORED_PACKAGES && it !in extraIgnored
        }
        val cleanSecondary = secondaryPkg?.takeIf {
            it in installedSet && it !in SYSTEM_IGNORED_PACKAGES && it !in extraIgnored && it != cleanPrimary
        }

        if (hasCustomizedPair && cleanPrimary != null && cleanSecondary != null) {
            return cleanPrimary to cleanSecondary
        }

        val candidates = installedLaunchables.filter {
            it !in SYSTEM_IGNORED_PACKAGES && it !in extraIgnored
        }
        val autoPrimary = cleanPrimary
            ?: PREFERRED_NAV_SPLIT_PRIMARY.firstOrNull { it in installedSet && it !in extraIgnored }
            ?: candidates.firstOrNull()

        val autoSecondary = cleanSecondary
            ?: PREFERRED_NAV_SPLIT_SECONDARY.firstOrNull {
                it in installedSet && it !in extraIgnored && it != autoPrimary
            }
            ?: candidates.firstOrNull { it != autoPrimary }

        return autoPrimary to autoSecondary
    }

    fun recordOpenedApp(
        current: List<String>,
        packageName: String?,
        maxCount: Int = 4,
        extraIgnored: Set<String> = emptySet()
    ): List<String> {
        val pkg = packageName?.trim().orEmpty()
        if (pkg.isEmpty()) return current.take(maxCount.coerceAtLeast(0))
        if (pkg in SYSTEM_IGNORED_PACKAGES || pkg in extraIgnored) {
            return current.take(maxCount.coerceAtLeast(0))
        }
        val limit = maxCount.coerceIn(0, 6)
        if (limit == 0) return emptyList()

        val result = ArrayList<String>(limit)
        result.add(pkg)
        for (existing in current) {
            if (existing != pkg && existing !in SYSTEM_IGNORED_PACKAGES && existing !in extraIgnored) {
                result.add(existing)
                if (result.size >= limit) break
            }
        }
        return result
    }

    fun mergeWithSeeds(
        recent: List<String>,
        installedLaunchables: List<String>,
        maxCount: Int,
        extraIgnored: Set<String> = emptySet()
    ): List<String> {
        val limit = maxCount.coerceIn(0, 6)
        if (limit == 0) return emptyList()

        val installedSet = installedLaunchables.toSet()
        val result = ArrayList<String>(limit)

        for (pkg in recent) {
            if (pkg in installedSet && pkg !in SYSTEM_IGNORED_PACKAGES && pkg !in extraIgnored && pkg !in result) {
                result.add(pkg)
                if (result.size >= limit) return result
            }
        }

        for (preferred in PREFERRED_CAR_SEED_PACKAGES) {
            if (preferred in installedSet && preferred !in extraIgnored && preferred !in result) {
                result.add(preferred)
                if (result.size >= limit) return result
            }
        }

        for (pkg in installedLaunchables) {
            if (pkg !in SYSTEM_IGNORED_PACKAGES && pkg !in extraIgnored && pkg !in result) {
                result.add(pkg)
                if (result.size >= limit) return result
            }
        }

        return result
    }

    /**
     * Resolves user-pinned favorite apps. If the user has not customized pinned apps yet,
     * falls back to car-friendly installed seeds; once customized, preserves exact order.
     */
    fun resolvePinnedApps(
        pinned: List<String>,
        hasCustomizedPinned: Boolean,
        installedLaunchables: List<String>,
        maxCount: Int,
        extraIgnored: Set<String> = emptySet()
    ): List<String> {
        val limit = maxCount.coerceIn(0, 6)
        if (limit == 0) return emptyList()
        val installedSet = installedLaunchables.toSet()
        val cleanedPinned = pinned
            .filter { it in installedSet && it !in SYSTEM_IGNORED_PACKAGES && it !in extraIgnored }
            .distinct()
            .take(limit)

        if (hasCustomizedPinned || cleanedPinned.isNotEmpty()) {
            return cleanedPinned
        }
        return mergeWithSeeds(
            recent = emptyList(),
            installedLaunchables = installedLaunchables,
            maxCount = limit,
            extraIgnored = extraIgnored
        )
    }

    fun togglePinnedApp(
        current: List<String>,
        packageName: String,
        maxCount: Int = 4
    ): List<String> {
        val limit = maxCount.coerceIn(1, 4)
        return if (packageName in current) {
            current.filterNot { it == packageName }
        } else {
            (current + packageName).distinct().take(limit)
        }
    }

    fun replacePinnedAppAt(
        current: List<String>,
        index: Int,
        packageName: String,
        maxCount: Int = 4
    ): List<String> {
        val limit = maxCount.coerceIn(1, 4)
        val filtered = current.toMutableList()
        val existingIdx = filtered.indexOf(packageName)
        if (index in filtered.indices) {
            if (existingIdx >= 0 && existingIdx != index) {
                val displaced = filtered[index]
                filtered[index] = packageName
                filtered[existingIdx] = displaced
            } else {
                filtered[index] = packageName
            }
        } else if (packageName !in filtered) {
            filtered.add(packageName)
        }
        return filtered.distinct().take(limit)
    }

    fun movePinnedApp(
        current: List<String>,
        index: Int,
        delta: Int
    ): List<String> {
        val target = index + delta
        if (index !in current.indices || target !in current.indices) return current
        val mutable = current.toMutableList()
        val item = mutable.removeAt(index)
        mutable.add(target, item)
        return mutable
    }

    private val KNOWN_MAP_PACKAGES = setOf(
        "com.google.android.apps.maps",
        "vn.vietmap.live",
        "vn.vietmap.s2",
        "com.vietmap.s1",
        "com.waze",
        "com.navitel",
        "com.gofa",
        "vn.gofa.android",
        "com.here.app.maps",
        "ru.yandex.yandexmaps",
        "com.sygic.aura"
    )

    fun isMapPackage(packageName: String?): Boolean {
        val pkg = packageName?.lowercase()?.trim().orEmpty()
        if (pkg.isEmpty()) return false
        return pkg in KNOWN_MAP_PACKAGES ||
            pkg.contains("vietmap") ||
            pkg.contains("navitel") ||
            pkg.contains("waze") ||
            pkg.endsWith(".maps")
    }

    /**
     * Ensures any navigation/map app is always launched in the primary (left/top) slot
     * so 70/30 or 60/40 ratios always give the larger area to the map.
     */
    fun orderPairPrioritizingMap(primaryPkg: String, secondaryPkg: String): Pair<String, String> {
        return if (isMapPackage(secondaryPkg) && !isMapPackage(primaryPkg)) {
            secondaryPkg to primaryPkg
        } else {
            primaryPkg to secondaryPkg
        }
    }

    /**
     * Computes target divider coordinate along the split axis, or null when no drag is needed.
     * Clamps target safely inside [0.30, 0.78] so Android head units settle smoothly without overshooting.
     */
    fun computeSplitDividerTarget(
        axisLengthPx: Int,
        currentCenterPx: Int,
        mode: NavSplitRatioMode,
        minDeltaPx: Int = 40
    ): Int? {
        if (mode == NavSplitRatioMode.BALANCED_50_50 || axisLengthPx <= 0) return null
        val fraction = mode.primaryFraction.coerceIn(0.30f, 0.78f)
        val target = (axisLengthPx * fraction).toInt()
        return if (kotlin.math.abs(target - currentCenterPx) >= minDeltaPx) target else null
    }

    /**
     * Computes drag release target with slight controlled overshoot on retries so Android's
     * DividerSnapAlgorithm cleanly crosses out of the 50/50 snap zone into 70/30 (or 60/40).
     */
    fun computeSplitDividerDragTarget(
        axisLengthPx: Int,
        currentCenterPx: Int,
        mode: NavSplitRatioMode,
        attemptIndex: Int = 0,
        minDeltaPx: Int = 36
    ): Int? {
        if (mode == NavSplitRatioMode.BALANCED_50_50 || axisLengthPx <= 0) return null
        val boost = when (attemptIndex.coerceIn(0, 3)) {
            0 -> 0.03f
            1 -> 0.07f
            else -> 0.11f
        }
        val fraction = (mode.primaryFraction + boost).coerceIn(0.30f, 0.83f)
        val target = (axisLengthPx * fraction).toInt()
        return if (kotlin.math.abs(target - currentCenterPx) >= minDeltaPx) target else null
    }

    /**
     * Checks whether the divider has settled away from 50/50 toward the desired primary fraction.
     */
    fun isDividerNearTargetRatio(
        axisLengthPx: Int,
        dividerCenterPx: Int,
        mode: NavSplitRatioMode
    ): Boolean {
        if (mode == NavSplitRatioMode.BALANCED_50_50 || axisLengthPx <= 0) return true
        val actual = dividerCenterPx.toFloat() / axisLengthPx.toFloat()
        val threshold = when (mode) {
            NavSplitRatioMode.MAPS_70_30 -> 0.59f
            NavSplitRatioMode.MAPS_60_40 -> 0.55f
            NavSplitRatioMode.BALANCED_50_50 -> 0.0f
        }
        return actual >= threshold
    }

    data class RectLike(val left: Int, val top: Int, val right: Int, val bottom: Int) {
        val width: Int get() = right - left
        val height: Int get() = bottom - top
    }

    data class SplitSeam(
        val isSideBySide: Boolean,
        val seamCoordPx: Int,
        val crossCoordPx: Int
    )

    /**
     * Fallback geometry check for car head-unit firmwares (TS10/FYT/Teyes) that don't expose
     * TYPE_SPLIT_SCREEN_DIVIDER as a separate AccessibilityWindowInfo.
     * Confirms two non-overlapping app windows spanning >= 75% of the screen before returning a seam.
     */
    fun findSplitSeamBetweenWindows(
        appWindows: List<RectLike>,
        screenW: Int,
        screenH: Int,
        maxGapPx: Int = 80
    ): SplitSeam? {
        if (appWindows.size < 2 || screenW <= 0 || screenH <= 0) return null
        val meaningful = appWindows.filter {
            it.width >= screenW * 0.22 && it.height >= screenH * 0.22
        }
        if (meaningful.size < 2) return null

        // Check side-by-side split first (most common on landscape car head units)
        for (i in meaningful.indices) {
            for (j in meaningful.indices) {
                if (i == j) continue
                val a = meaningful[i]
                val b = meaningful[j]
                val gapX = b.left - a.right
                val overlapY = minOf(a.bottom, b.bottom) - maxOf(a.top, b.top)
                if (gapX in -12..maxGapPx &&
                    overlapY >= screenH * 0.55 &&
                    (a.width + b.width) >= screenW * 0.78
                ) {
                    val seamX = (a.right + b.left) / 2
                    val midY = (maxOf(a.top, b.top) + minOf(a.bottom, b.bottom)) / 2
                    return SplitSeam(isSideBySide = true, seamCoordPx = seamX, crossCoordPx = midY)
                }
            }
        }
        // Check top/bottom split
        for (i in meaningful.indices) {
            for (j in meaningful.indices) {
                if (i == j) continue
                val a = meaningful[i]
                val b = meaningful[j]
                val gapY = b.top - a.bottom
                val overlapX = minOf(a.right, b.right) - maxOf(a.left, b.left)
                if (gapY in -12..maxGapPx &&
                    overlapX >= screenW * 0.55 &&
                    (a.height + b.height) >= screenH * 0.78
                ) {
                    val seamY = (a.bottom + b.top) / 2
                    val midX = (maxOf(a.left, b.left) + minOf(a.right, b.right)) / 2
                    return SplitSeam(isSideBySide = false, seamCoordPx = seamY, crossCoordPx = midX)
                }
            }
        }
        return null
    }
}
