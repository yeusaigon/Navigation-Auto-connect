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
}
