package vn.connectopen.nav.data

/**
 * Where the navigation bar attaches on the car head-unit or phone screen.
 */
enum class NavDockEdge {
    BOTTOM,
    LEFT,
    RIGHT,
    FLOATING
}

/**
 * Alignment of the navigation controls along the docked edge.
 */
enum class NavBarAlignment {
    LEFT_CORNER,
    CENTER,
    RIGHT_CORNER
}

/**
 * Visual container style of the navigation bar.
 */
enum class NavBarStyle {
    FULL_STRIP,
    CAPSULE_PILL
}

/**
 * Color appearance for day/night/transparent driving readability.
 */
enum class NavThemeMode {
    TRANSPARENT,
    DARK_COCKPIT,
    LIGHT_DAY
}

/**
 * Action set for the navigation bar keys.
 */
enum class NavKeyLayoutMode {
    FOUR_KEYS,
    THREE_KEYS
}

/**
 * Order of buttons along the navigation bar.
 */
enum class NavButtonOrder {
    BACK_HOME_THIRD,
    THIRD_HOME_BACK
}

/**
 * Smart visibility mode to avoid covering bottom/edge app controls while driving.
 */
enum class NavVisibilityMode {
    ALWAYS_VISIBLE,
    AUTO_PEEK_SLIM
}

/**
 * Smart action executed when long-pressing the Home button.
 */
enum class NavHomeLongPressAction {
    NOTIFICATIONS,
    QUICK_SETTINGS,
    VOICE_ASSISTANT,
    OPEN_NAV_SETTINGS
}

/**
 * How the fixed left-corner All Apps button behaves.
 */
enum class NavAllAppsBehavior {
    DEFAULT_LAUNCHER_FIRST,
    NAV_CONNECT_GRID
}

/**
 * Mode for the 3-4 quick app shortcut slots on the navigation bar.
 */
enum class NavQuickAppsMode {
    PINNED,
    RECENT
}

/**
 * Placement for the 1-tap Split-Screen App Pair mini shortcut on the navigation bar.
 */
enum class NavSplitPairShortcutPosition {
    NEAR_QUICK_APPS,
    NEAR_NAV_KEYS,
    LONG_PRESS_ONLY
}

/**
 * Preferred screen split ratio when launching a 2-app pair (Maps prioritized on primary slot).
 */
enum class NavSplitRatioMode(val primaryFraction: Float) {
    BALANCED_50_50(0.50f),
    MAPS_60_40(0.60f),
    MAPS_70_30(0.70f)
}

data class SplitAppPair(
    val primaryPkg: String?,
    val secondaryPkg: String?
) {
    val isComplete: Boolean
        get() = !primaryPkg.isNullOrBlank() && !secondaryPkg.isNullOrBlank() && primaryPkg != secondaryPkg
}

/**
 * Custom navigation key icon design personality.
 */
enum class NavIconPack {
    AUTOMOTIVE_PRO,
    APPLE_FILLED,
    CYBER_HUD,
    STEERING_KEYCAPS
}

/**
 * Independent screen zone for the fixed-size digital clock & road/holiday HUD.
 */
enum class ClockPosition {
    BOTTOM_RIGHT,
    BOTTOM_LEFT,
    TOP_RIGHT,
    TOP_CENTER,
    TOP_LEFT,
    FLOATING
}

/**
 * Logical action types rendered inside the navigation bar.
 */
enum class NavAction {
    ALL_APPS,
    BACK,
    HOME,
    SPLIT_SCREEN,
    RECENTS
}

data class NavSettings(
    val barEnabled: Boolean = true,
    val dockEdge: NavDockEdge = NavDockEdge.BOTTOM,
    val barAlignment: NavBarAlignment = NavBarAlignment.LEFT_CORNER,
    val barStyle: NavBarStyle = NavBarStyle.FULL_STRIP,
    val themeMode: NavThemeMode = NavThemeMode.TRANSPARENT,
    val keyLayoutMode: NavKeyLayoutMode = NavKeyLayoutMode.FOUR_KEYS,
    val buttonOrder: NavButtonOrder = NavButtonOrder.BACK_HOME_THIRD,
    val showAllAppsButton: Boolean = true,
    val allAppsBehavior: NavAllAppsBehavior = NavAllAppsBehavior.DEFAULT_LAUNCHER_FIRST,
    val launcherAutoFilterCarApps: Boolean = true,
    val hideNavClockOnHome: Boolean = true,
    val launcherWallpaperMode: WallpaperMode = WallpaperMode.DYNAMIC_XL7,
    val launcherCustomWallpaperUri: String = "",
    val launcherShowLabels: Boolean = true,
    val launcherZinCompactMenu: Boolean = true,
    val launcherWeatherEnabled: Boolean = true,
    val launcherWeatherTwoLevel: Boolean = true,
    val launcherHomeShortcutAddress: String = "",
    val launcherWorkShortcutAddress: String = "",
    val showClock: Boolean = true,
    val clockPosition: ClockPosition = ClockPosition.BOTTOM_RIGHT,
    val clockFloatingX: Int = 60,
    val clockFloatingY: Int = 24,
    val use24HourFormat: Boolean = true,
    val autoSyncClock: Boolean = true,
    val clockTimeZoneMode: ClockTimeZoneMode = ClockTimeZoneMode.SMART_VIETNAM_AUTO,
    val topBannerMode: TopBannerMode = TopBannerMode.SMART_AUTO,
    val clockFlipIntervalSec: Int = DEFAULT_CLOCK_FLIP_SEC,
    val speakRoadChangesEnabled: Boolean = true,
    val halfHourVoiceChime: Boolean = true,
    val iconPack: NavIconPack = NavIconPack.AUTOMOTIVE_PRO,
    val coloredIcons: Boolean = true,
    val dockBounceEnabled: Boolean = true,
    val showConnectivityShortcuts: Boolean = true,
    val wifiOfflineReminderEnabled: Boolean = true,
    val quickAppsMode: NavQuickAppsMode = NavQuickAppsMode.PINNED,
    val recentAppsCount: Int = DEFAULT_RECENT_APPS_COUNT,
    val splitPairEnabled: Boolean = true,
    val splitPairShortcutPosition: NavSplitPairShortcutPosition = NavSplitPairShortcutPosition.NEAR_QUICK_APPS,
    val splitRatioMode: NavSplitRatioMode = NavSplitRatioMode.MAPS_70_30,
    val autoHideByAppEnabled: Boolean = true,
    val autoLaunchPairOnBoot: Boolean = false,
    val bootLaunchDelaySec: Int = DEFAULT_BOOT_LAUNCH_DELAY_SEC,
    val drivingFatigueReminderEnabled: Boolean = true,
    val drivingFatigueMinutes: Int = DEFAULT_FATIGUE_MINUTES,
    val welcomeAudioEnabled: Boolean = true,
    val welcomeAudioDelaySec: Int = DEFAULT_WELCOME_DELAY_SEC,
    val visibilityMode: NavVisibilityMode = NavVisibilityMode.AUTO_PEEK_SLIM,
    val autoHideDelaySec: Int = DEFAULT_AUTO_HIDE_SEC,
    val autoDodgeKeyboard: Boolean = true,
    val doubleTapRecentsSwitch: Boolean = true,
    val homeLongPressAction: NavHomeLongPressAction = NavHomeLongPressAction.NOTIFICATIONS,
    val barThicknessDp: Int = DEFAULT_THICKNESS_DP,
    val iconSizeDp: Int = DEFAULT_ICON_SIZE_DP,
    val bgOpacityPercent: Int = DEFAULT_OPACITY_PERCENT,
    val buttonSpacingDp: Int = DEFAULT_SPACING_DP,
    val showCollapseButton: Boolean = true,
    val isCollapsed: Boolean = false,
    val hapticEnabled: Boolean = true,
    val floatingX: Int = 40,
    val floatingY: Int = 420
) {
    fun normalized(): NavSettings = copy(
        barThicknessDp = barThicknessDp.coerceIn(MIN_THICKNESS_DP, MAX_THICKNESS_DP),
        iconSizeDp = iconSizeDp.coerceIn(MIN_ICON_SIZE_DP, MAX_ICON_SIZE_DP),
        bgOpacityPercent = bgOpacityPercent.coerceIn(MIN_OPACITY_PERCENT, MAX_OPACITY_PERCENT),
        buttonSpacingDp = buttonSpacingDp.coerceIn(MIN_SPACING_DP, MAX_SPACING_DP),
        autoHideDelaySec = autoHideDelaySec.coerceIn(MIN_AUTO_HIDE_SEC, MAX_AUTO_HIDE_SEC),
        clockFlipIntervalSec = clockFlipIntervalSec.coerceIn(MIN_CLOCK_FLIP_SEC, MAX_CLOCK_FLIP_SEC),
        bootLaunchDelaySec = bootLaunchDelaySec.coerceIn(MIN_BOOT_LAUNCH_DELAY_SEC, MAX_BOOT_LAUNCH_DELAY_SEC),
        drivingFatigueMinutes = drivingFatigueMinutes.coerceIn(MIN_FATIGUE_MINUTES, MAX_FATIGUE_MINUTES),
        welcomeAudioDelaySec = welcomeAudioDelaySec.coerceIn(MIN_WELCOME_DELAY_SEC, MAX_WELCOME_DELAY_SEC),
        recentAppsCount = when {
            recentAppsCount <= 0 -> 0
            recentAppsCount <= 3 -> 3
            else -> 4
        }
    )

    fun orderedNavKeys(): List<NavAction> {
        val base = when (keyLayoutMode) {
            NavKeyLayoutMode.FOUR_KEYS -> listOf(
                NavAction.BACK,
                NavAction.HOME,
                NavAction.SPLIT_SCREEN,
                NavAction.RECENTS
            )
            NavKeyLayoutMode.THREE_KEYS -> listOf(
                NavAction.BACK,
                NavAction.HOME,
                NavAction.RECENTS
            )
        }
        return if (buttonOrder == NavButtonOrder.BACK_HOME_THIRD) base else base.asReversed()
    }

    fun orderedPrimaryActions(): List<NavAction> = orderedNavKeys()

    fun isVerticalBar(): Boolean =
        dockEdge == NavDockEdge.LEFT || dockEdge == NavDockEdge.RIGHT

    fun shouldUseSlimEdgeHandle(): Boolean =
        isCollapsed && dockEdge != NavDockEdge.FLOATING

    fun isFullyTransparentBar(): Boolean =
        themeMode == NavThemeMode.TRANSPARENT || bgOpacityPercent <= 0

    fun backgroundAlpha(): Float =
        if (themeMode == NavThemeMode.TRANSPARENT) 0f
        else (bgOpacityPercent.coerceIn(MIN_OPACITY_PERCENT, MAX_OPACITY_PERCENT) / 100f)

    fun autoHideTimeoutMillis(): Long =
        autoHideDelaySec.coerceIn(MIN_AUTO_HIDE_SEC, MAX_AUTO_HIDE_SEC) * 1_000L

    fun clockFlipMillis(): Long =
        clockFlipIntervalSec.coerceIn(MIN_CLOCK_FLIP_SEC, MAX_CLOCK_FLIP_SEC) * 1_000L

    companion object {
        const val MIN_THICKNESS_DP = 22
        const val MAX_THICKNESS_DP = 84
        const val DEFAULT_THICKNESS_DP = 48

        const val MIN_ICON_SIZE_DP = 14
        const val MAX_ICON_SIZE_DP = 32
        const val DEFAULT_ICON_SIZE_DP = 20

        const val MIN_OPACITY_PERCENT = 0
        const val MAX_OPACITY_PERCENT = 95
        const val DEFAULT_OPACITY_PERCENT = 0

        const val MIN_SPACING_DP = 4
        const val MAX_SPACING_DP = 48
        const val DEFAULT_SPACING_DP = 14

        const val MIN_AUTO_HIDE_SEC = 2
        const val MAX_AUTO_HIDE_SEC = 15
        const val DEFAULT_AUTO_HIDE_SEC = 5

        const val MIN_CLOCK_FLIP_SEC = 3
        const val MAX_CLOCK_FLIP_SEC = 15
        const val DEFAULT_CLOCK_FLIP_SEC = 5

        const val DEFAULT_RECENT_APPS_COUNT = 4
        const val DEFAULT_SPLIT_PAIRS_COUNT = 3
        const val MAX_SPLIT_PAIRS = 4

        const val MIN_BOOT_LAUNCH_DELAY_SEC = 3
        const val MAX_BOOT_LAUNCH_DELAY_SEC = 20
        const val DEFAULT_BOOT_LAUNCH_DELAY_SEC = 8

        const val MIN_FATIGUE_MINUTES = 60
        const val MAX_FATIGUE_MINUTES = 240
        const val DEFAULT_FATIGUE_MINUTES = 120

        const val MIN_WELCOME_DELAY_SEC = 10
        const val MAX_WELCOME_DELAY_SEC = 90
        const val DEFAULT_WELCOME_DELAY_SEC = 30
    }
}
