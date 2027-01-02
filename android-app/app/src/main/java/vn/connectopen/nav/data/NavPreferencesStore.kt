package vn.connectopen.nav.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.navDataStore: DataStore<Preferences> by preferencesDataStore(name = "nav_connect_prefs")

class NavPreferencesStore(private val context: Context) {

    private object Keys {
        val BAR_ENABLED = booleanPreferencesKey("bar_enabled")
        val DOCK_EDGE = stringPreferencesKey("dock_edge")
        val BAR_ALIGNMENT = stringPreferencesKey("bar_alignment")
        val BAR_STYLE = stringPreferencesKey("bar_style")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val KEY_LAYOUT_MODE = stringPreferencesKey("key_layout_mode")
        val BUTTON_ORDER = stringPreferencesKey("button_order")
        val SHOW_ALL_APPS = booleanPreferencesKey("show_all_apps")
        val ALL_APPS_BEHAVIOR = stringPreferencesKey("all_apps_behavior")
        val LAUNCHER_AUTO_FILTER = booleanPreferencesKey("launcher_auto_filter")
        val LAUNCHER_HOME_APPS_CSV = stringPreferencesKey("launcher_home_apps_csv")
        val LAUNCHER_HOME_CUSTOMIZED = booleanPreferencesKey("launcher_home_customized")
        val LAUNCHER_HOME_GRID_SPEC = stringPreferencesKey("launcher_home_grid_spec")
        val LAUNCHER_WIDGETS_SPEC = stringPreferencesKey("launcher_widgets_spec")
        val LAUNCHER_SHOWN_APPS_CSV = stringPreferencesKey("launcher_shown_apps_csv")
        val LAUNCHER_HIDDEN_APPS_CSV = stringPreferencesKey("launcher_hidden_apps_csv")
        val HIDE_NAV_CLOCK_ON_HOME = booleanPreferencesKey("hide_nav_clock_on_home")
        val LAUNCHER_WALLPAPER_MODE = stringPreferencesKey("launcher_wallpaper_mode")
        val LAUNCHER_CUSTOM_WP_URI = stringPreferencesKey("launcher_custom_wp_uri")
        val LAUNCHER_SHOW_LABELS = booleanPreferencesKey("launcher_show_labels")
        val LAUNCHER_ZIN_COMPACT = booleanPreferencesKey("launcher_zin_compact")
        val LAUNCHER_WEATHER_ENABLED = booleanPreferencesKey("launcher_weather_enabled")
        val LAUNCHER_WEATHER_TWO_LEVEL = booleanPreferencesKey("launcher_weather_two_level")
        val LAUNCHER_HOME_SC_ADDR = stringPreferencesKey("launcher_home_sc_addr")
        val LAUNCHER_WORK_SC_ADDR = stringPreferencesKey("launcher_work_sc_addr")
        val SHOW_CLOCK = booleanPreferencesKey("show_clock")
        val CLOCK_POSITION = stringPreferencesKey("clock_position")
        val CLOCK_FLOATING_X = intPreferencesKey("clock_floating_x")
        val CLOCK_FLOATING_Y = intPreferencesKey("clock_floating_y")
        val USE_24H_FORMAT = booleanPreferencesKey("use_24h_format")
        val AUTO_SYNC_CLOCK = booleanPreferencesKey("auto_sync_clock")
        val CLOCK_TZ_MODE = stringPreferencesKey("clock_tz_mode")
        val TOP_BANNER_MODE = stringPreferencesKey("top_banner_mode")
        val CLOCK_FLIP_SEC = intPreferencesKey("clock_flip_sec")
        val SPEAK_ROAD_CHANGES_ENABLED = booleanPreferencesKey("speak_road_changes_enabled")
        val HALF_HOUR_VOICE_CHIME = booleanPreferencesKey("half_hour_voice_chime")
        val ICON_PACK = stringPreferencesKey("icon_pack")
        val COLORED_ICONS = booleanPreferencesKey("colored_icons")
        val DOCK_BOUNCE_ENABLED = booleanPreferencesKey("dock_bounce_enabled")
        val SHOW_CONNECTIVITY_SHORTCUTS = booleanPreferencesKey("show_connectivity_shortcuts")
        val WIFI_OFFLINE_REMINDER_ENABLED = booleanPreferencesKey("wifi_offline_reminder_enabled")
        val QUICK_APPS_MODE = stringPreferencesKey("quick_apps_mode")
        val RECENT_APPS_COUNT = intPreferencesKey("recent_apps_count")
        val RECENT_APPS_CSV = stringPreferencesKey("recent_apps_csv")
        val PINNED_APPS_CSV = stringPreferencesKey("pinned_apps_csv")
        val PINNED_APPS_CUSTOMIZED = booleanPreferencesKey("pinned_apps_customized")
        val SPLIT_PAIR_ENABLED = booleanPreferencesKey("split_pair_enabled")
        val SPLIT_PAIR_POS = stringPreferencesKey("split_pair_pos")
        val SPLIT_RATIO_MODE = stringPreferencesKey("split_ratio_mode")
        val SPLIT_PAIR_PRIMARY = stringPreferencesKey("split_pair_primary")
        val SPLIT_PAIR_SECONDARY = stringPreferencesKey("split_pair_secondary")
        val SPLIT_PAIR_CUSTOMIZED = booleanPreferencesKey("split_pair_customized")
        val SPLIT_PAIRS_SPEC = stringPreferencesKey("split_pairs_spec")
        val SPLIT_PAIRS_CUSTOMIZED = booleanPreferencesKey("split_pairs_customized")
        val AUTO_HIDE_APPS_CSV = stringPreferencesKey("auto_hide_apps_csv")
        val AUTO_HIDE_BY_APP_ENABLED = booleanPreferencesKey("auto_hide_by_app_enabled")
        val AUTO_LAUNCH_ON_BOOT = booleanPreferencesKey("auto_launch_on_boot")
        val BOOT_LAUNCH_DELAY_SEC = intPreferencesKey("boot_launch_delay_sec")
        val DRIVING_FATIGUE_ENABLED = booleanPreferencesKey("driving_fatigue_enabled")
        val DRIVING_FATIGUE_MINUTES = intPreferencesKey("driving_fatigue_minutes")
        val LAST_BOOT_ELAPSED_MS = stringPreferencesKey("last_boot_elapsed_ms")
        val WELCOME_AUDIO_ENABLED = booleanPreferencesKey("welcome_audio_enabled")
        val WELCOME_AUDIO_DELAY_SEC = intPreferencesKey("welcome_audio_delay_sec")
        val LAST_WELCOME_ELAPSED_MS = stringPreferencesKey("last_welcome_elapsed_ms")
        val VISIBILITY_MODE = stringPreferencesKey("visibility_mode")
        val AUTO_HIDE_SEC = intPreferencesKey("auto_hide_sec")
        val AUTO_DODGE_KEYBOARD = booleanPreferencesKey("auto_dodge_keyboard")
        val DOUBLE_TAP_RECENTS = booleanPreferencesKey("double_tap_recents")
        val HOME_LONG_PRESS = stringPreferencesKey("home_long_press")
        val THICKNESS_DP = intPreferencesKey("thickness_dp")
        val ICON_SIZE_DP = intPreferencesKey("icon_size_dp")
        val OPACITY_PERCENT = intPreferencesKey("opacity_percent")
        val SPACING_DP = intPreferencesKey("spacing_dp")
        val SHOW_COLLAPSE = booleanPreferencesKey("show_collapse")
        val IS_COLLAPSED = booleanPreferencesKey("is_collapsed")
        val HAPTIC_ENABLED = booleanPreferencesKey("haptic_enabled")
        val FLOATING_X = intPreferencesKey("floating_x")
        val FLOATING_Y = intPreferencesKey("floating_y")
        val ROAD_LABEL = stringPreferencesKey("road_label")
        val COMPACT_V18_APPLIED = booleanPreferencesKey("compact_v18_applied")
    }

    val settingsFlow: Flow<NavSettings> = context.navDataStore.data.map { prefs ->
        decode(prefs).normalized()
    }

    val recentAppsFlow: Flow<List<String>> = context.navDataStore.data.map { prefs ->
        parseCsv(prefs[Keys.RECENT_APPS_CSV])
    }

    val pinnedAppsFlow: Flow<Pair<List<String>, Boolean>> = context.navDataStore.data.map { prefs ->
        parseCsv(prefs[Keys.PINNED_APPS_CSV]) to (prefs[Keys.PINNED_APPS_CUSTOMIZED] ?: false)
    }

    data class SplitPairsSnapshot(
        val pairs: List<SplitAppPair>,
        val hasCustomizedPairs: Boolean,
        val legacyPrimary: String?,
        val legacySecondary: String?,
        val hasLegacyCustomized: Boolean
    )

    val splitPairsFlow: Flow<SplitPairsSnapshot> = context.navDataStore.data.map { prefs ->
        SplitPairsSnapshot(
            pairs = RecentAppsPolicy.parseSplitPairs(prefs[Keys.SPLIT_PAIRS_SPEC]),
            hasCustomizedPairs = prefs[Keys.SPLIT_PAIRS_CUSTOMIZED] ?: false,
            legacyPrimary = prefs[Keys.SPLIT_PAIR_PRIMARY]?.takeIf { it.isNotBlank() },
            legacySecondary = prefs[Keys.SPLIT_PAIR_SECONDARY]?.takeIf { it.isNotBlank() },
            hasLegacyCustomized = prefs[Keys.SPLIT_PAIR_CUSTOMIZED] ?: false
        )
    }

    val splitPairFlow: Flow<Triple<String?, String?, Boolean>> = context.navDataStore.data.map { prefs ->
        Triple(
            prefs[Keys.SPLIT_PAIR_PRIMARY]?.takeIf { it.isNotBlank() },
            prefs[Keys.SPLIT_PAIR_SECONDARY]?.takeIf { it.isNotBlank() },
            prefs[Keys.SPLIT_PAIR_CUSTOMIZED] ?: false
        )
    }

    val roadLabelFlow: Flow<String?> = context.navDataStore.data.map { prefs ->
        prefs[Keys.ROAD_LABEL]?.takeIf { it.isNotBlank() }
    }

    val autoHideAppsFlow: Flow<List<String>> = context.navDataStore.data.map { prefs ->
        parseCsv(prefs[Keys.AUTO_HIDE_APPS_CSV])
    }

    val launcherHomeAppsFlow: Flow<Pair<List<String>, Boolean>> = context.navDataStore.data.map { prefs ->
        parseCsv(prefs[Keys.LAUNCHER_HOME_APPS_CSV]) to (prefs[Keys.LAUNCHER_HOME_CUSTOMIZED] ?: false)
    }

    val launcherHomeGridFlow: Flow<Pair<List<HomeAppPlacement>, Boolean>> = context.navDataStore.data.map { prefs ->
        HomeLauncherPolicy.parseGrid(prefs[Keys.LAUNCHER_HOME_GRID_SPEC]) to
            (prefs[Keys.LAUNCHER_HOME_CUSTOMIZED] ?: false)
    }

    val launcherWidgetsFlow: Flow<List<LauncherWidgetEntry>> = context.navDataStore.data.map { prefs ->
        CarAppFilterPolicy.parseWidgets(prefs[Keys.LAUNCHER_WIDGETS_SPEC])
    }

    val launcherFilterOverridesFlow: Flow<Pair<Set<String>, Set<String>>> = context.navDataStore.data.map { prefs ->
        parseCsv(prefs[Keys.LAUNCHER_SHOWN_APPS_CSV]).toSet() to
            parseCsv(prefs[Keys.LAUNCHER_HIDDEN_APPS_CSV]).toSet()
    }

    private fun parseCsv(raw: String?): List<String> =
        raw?.split(',')
            ?.map { it.trim() }
            ?.filter { it.isNotEmpty() }
            .orEmpty()

    suspend fun ensureCompactV18DefaultsIfNeeded() {
        context.navDataStore.edit { prefs ->
            if (prefs[Keys.COMPACT_V18_APPLIED] != true) {
                prefs[Keys.COMPACT_V18_APPLIED] = true
                prefs[Keys.THICKNESS_DP] = NavSettings.DEFAULT_THICKNESS_DP
                prefs[Keys.ICON_SIZE_DP] = NavSettings.DEFAULT_ICON_SIZE_DP
                prefs[Keys.THEME_MODE] = NavThemeMode.TRANSPARENT.name
                prefs[Keys.OPACITY_PERCENT] = NavSettings.DEFAULT_OPACITY_PERCENT
                prefs[Keys.TOP_BANNER_MODE] = TopBannerMode.SMART_AUTO.name
            }
        }
    }

    suspend fun saveRecentApps(packages: List<String>) {
        context.navDataStore.edit { prefs ->
            prefs[Keys.RECENT_APPS_CSV] = packages.joinToString(",")
        }
    }

    suspend fun savePinnedApps(packages: List<String>) {
        context.navDataStore.edit { prefs ->
            prefs[Keys.PINNED_APPS_CSV] = packages.distinct().joinToString(",")
            prefs[Keys.PINNED_APPS_CUSTOMIZED] = true
        }
    }

    suspend fun saveSplitPairs(pairs: List<SplitAppPair>) {
        val limited = pairs.take(NavSettings.MAX_SPLIT_PAIRS)
        context.navDataStore.edit { prefs ->
            prefs[Keys.SPLIT_PAIRS_SPEC] = RecentAppsPolicy.serializeSplitPairs(limited)
            prefs[Keys.SPLIT_PAIRS_CUSTOMIZED] = true
            val first = limited.firstOrNull()
            prefs[Keys.SPLIT_PAIR_PRIMARY] = first?.primaryPkg.orEmpty()
            prefs[Keys.SPLIT_PAIR_SECONDARY] = first?.secondaryPkg.orEmpty()
            prefs[Keys.SPLIT_PAIR_CUSTOMIZED] = true
        }
    }

    suspend fun saveSplitPair(primaryPkg: String?, secondaryPkg: String?) {
        context.navDataStore.edit { prefs ->
            prefs[Keys.SPLIT_PAIR_PRIMARY] = primaryPkg.orEmpty()
            prefs[Keys.SPLIT_PAIR_SECONDARY] = secondaryPkg.orEmpty()
            prefs[Keys.SPLIT_PAIR_CUSTOMIZED] = true
        }
    }

    suspend fun saveRoadLabel(label: String?) {
        context.navDataStore.edit { prefs ->
            prefs[Keys.ROAD_LABEL] = label.orEmpty()
        }
    }

    suspend fun saveAutoHideApps(packages: List<String>) {
        context.navDataStore.edit { prefs ->
            prefs[Keys.AUTO_HIDE_APPS_CSV] = packages.distinct().joinToString(",")
        }
    }

    suspend fun saveLauncherHomeApps(packages: List<String>) {
        context.navDataStore.edit { prefs ->
            prefs[Keys.LAUNCHER_HOME_APPS_CSV] = packages.distinct().joinToString(",")
            prefs[Keys.LAUNCHER_HOME_CUSTOMIZED] = true
        }
    }

    suspend fun saveLauncherHomeGrid(items: List<HomeAppPlacement>) {
        val clean = items.distinctBy { it.packageName }
        context.navDataStore.edit { prefs ->
            prefs[Keys.LAUNCHER_HOME_GRID_SPEC] = HomeLauncherPolicy.serializeGrid(clean)
            prefs[Keys.LAUNCHER_HOME_APPS_CSV] = clean.joinToString(",") { it.packageName }
            prefs[Keys.LAUNCHER_HOME_CUSTOMIZED] = true
        }
    }

    suspend fun saveLauncherWidgets(widgets: List<LauncherWidgetEntry>) {
        context.navDataStore.edit { prefs ->
            prefs[Keys.LAUNCHER_WIDGETS_SPEC] = CarAppFilterPolicy.serializeWidgets(widgets)
        }
    }

    suspend fun saveLauncherFilterOverrides(shown: Set<String>, hidden: Set<String>) {
        context.navDataStore.edit { prefs ->
            prefs[Keys.LAUNCHER_SHOWN_APPS_CSV] = shown.sorted().joinToString(",")
            prefs[Keys.LAUNCHER_HIDDEN_APPS_CSV] = hidden.sorted().joinToString(",")
        }
    }

    suspend fun checkAndMarkBootSession(currentElapsedMs: Long, bootReceiverFired: Boolean): Boolean {
        var shouldRun = false
        context.navDataStore.edit { prefs ->
            val prevElapsed = prefs[Keys.LAST_BOOT_ELAPSED_MS]?.toLongOrNull() ?: Long.MAX_VALUE
            val freshBoot = bootReceiverFired ||
                currentElapsedMs < prevElapsed ||
                (prevElapsed == Long.MAX_VALUE && currentElapsedMs < 180_000L)
            if (freshBoot) {
                shouldRun = true
            }
            prefs[Keys.LAST_BOOT_ELAPSED_MS] = currentElapsedMs.toString()
        }
        return shouldRun
    }

    suspend fun checkAndMarkWelcomeSession(currentElapsedMs: Long, bootReceiverFired: Boolean): Boolean {
        var shouldRun = false
        context.navDataStore.edit { prefs ->
            val prevElapsed = prefs[Keys.LAST_WELCOME_ELAPSED_MS]?.toLongOrNull() ?: Long.MAX_VALUE
            val freshBoot = bootReceiverFired ||
                currentElapsedMs < prevElapsed ||
                (prevElapsed == Long.MAX_VALUE && currentElapsedMs < 180_000L)
            if (freshBoot) {
                shouldRun = true
            }
            prefs[Keys.LAST_WELCOME_ELAPSED_MS] = currentElapsedMs.toString()
        }
        return shouldRun
    }

    suspend fun exportBackupBundle(): NavBackupBundle {
        val prefs = context.navDataStore.data.first()
        return NavBackupBundle(
            settings = decode(prefs).normalized(),
            pinnedApps = parseCsv(prefs[Keys.PINNED_APPS_CSV]),
            pinnedCustomized = prefs[Keys.PINNED_APPS_CUSTOMIZED] ?: false,
            splitPairs = RecentAppsPolicy.parseSplitPairs(prefs[Keys.SPLIT_PAIRS_SPEC]),
            splitPairsCustomized = prefs[Keys.SPLIT_PAIRS_CUSTOMIZED] ?: false,
            autoHideApps = parseCsv(prefs[Keys.AUTO_HIDE_APPS_CSV]),
            launcherHomeApps = parseCsv(prefs[Keys.LAUNCHER_HOME_APPS_CSV]),
            launcherHomeCustomized = prefs[Keys.LAUNCHER_HOME_CUSTOMIZED] ?: false,
            launcherShownApps = parseCsv(prefs[Keys.LAUNCHER_SHOWN_APPS_CSV]),
            launcherHiddenApps = parseCsv(prefs[Keys.LAUNCHER_HIDDEN_APPS_CSV])
        )
    }

    suspend fun applyBackupBundle(bundle: NavBackupBundle) {
        val next = bundle.settings.normalized()
        context.navDataStore.edit { prefs ->
            writeSettings(prefs, next)
            prefs[Keys.COMPACT_V18_APPLIED] = true
            prefs[Keys.PINNED_APPS_CSV] = bundle.pinnedApps.distinct().joinToString(",")
            prefs[Keys.PINNED_APPS_CUSTOMIZED] = bundle.pinnedCustomized
            val limitedPairs = bundle.splitPairs.take(NavSettings.MAX_SPLIT_PAIRS)
            prefs[Keys.SPLIT_PAIRS_SPEC] = RecentAppsPolicy.serializeSplitPairs(limitedPairs)
            prefs[Keys.SPLIT_PAIRS_CUSTOMIZED] = bundle.splitPairsCustomized
            val firstPair = limitedPairs.firstOrNull()
            prefs[Keys.SPLIT_PAIR_PRIMARY] = firstPair?.primaryPkg.orEmpty()
            prefs[Keys.SPLIT_PAIR_SECONDARY] = firstPair?.secondaryPkg.orEmpty()
            prefs[Keys.SPLIT_PAIR_CUSTOMIZED] = bundle.splitPairsCustomized && firstPair != null
            prefs[Keys.AUTO_HIDE_APPS_CSV] = bundle.autoHideApps.distinct().joinToString(",")
            prefs[Keys.LAUNCHER_HOME_APPS_CSV] = bundle.launcherHomeApps.distinct().joinToString(",")
            prefs[Keys.LAUNCHER_HOME_CUSTOMIZED] = bundle.launcherHomeCustomized
            prefs[Keys.LAUNCHER_SHOWN_APPS_CSV] = bundle.launcherShownApps.distinct().joinToString(",")
            prefs[Keys.LAUNCHER_HIDDEN_APPS_CSV] = bundle.launcherHiddenApps.distinct().joinToString(",")
        }
    }

    suspend fun update(transform: (NavSettings) -> NavSettings) {
        context.navDataStore.edit { prefs ->
            prefs[Keys.COMPACT_V18_APPLIED] = true
            val current = decode(prefs)
            val next = transform(current).normalized()
            writeSettings(prefs, next)
        }
    }

    private fun writeSettings(
        prefs: androidx.datastore.preferences.core.MutablePreferences,
        next: NavSettings
    ) {
        prefs[Keys.BAR_ENABLED] = next.barEnabled
        prefs[Keys.DOCK_EDGE] = next.dockEdge.name
        prefs[Keys.BAR_ALIGNMENT] = next.barAlignment.name
        prefs[Keys.BAR_STYLE] = next.barStyle.name
        prefs[Keys.THEME_MODE] = next.themeMode.name
        prefs[Keys.KEY_LAYOUT_MODE] = next.keyLayoutMode.name
        prefs[Keys.BUTTON_ORDER] = next.buttonOrder.name
        prefs[Keys.SHOW_ALL_APPS] = next.showAllAppsButton
        prefs[Keys.ALL_APPS_BEHAVIOR] = next.allAppsBehavior.name
        prefs[Keys.LAUNCHER_AUTO_FILTER] = next.launcherAutoFilterCarApps
        prefs[Keys.HIDE_NAV_CLOCK_ON_HOME] = next.hideNavClockOnHome
        prefs[Keys.LAUNCHER_WALLPAPER_MODE] = next.launcherWallpaperMode.name
        prefs[Keys.LAUNCHER_CUSTOM_WP_URI] = next.launcherCustomWallpaperUri
        prefs[Keys.LAUNCHER_SHOW_LABELS] = next.launcherShowLabels
        prefs[Keys.LAUNCHER_ZIN_COMPACT] = next.launcherZinCompactMenu
        prefs[Keys.LAUNCHER_WEATHER_ENABLED] = next.launcherWeatherEnabled
        prefs[Keys.LAUNCHER_WEATHER_TWO_LEVEL] = next.launcherWeatherTwoLevel
        prefs[Keys.LAUNCHER_HOME_SC_ADDR] = next.launcherHomeShortcutAddress
        prefs[Keys.LAUNCHER_WORK_SC_ADDR] = next.launcherWorkShortcutAddress
        prefs[Keys.SHOW_CLOCK] = next.showClock
        prefs[Keys.CLOCK_POSITION] = next.clockPosition.name
        prefs[Keys.CLOCK_FLOATING_X] = next.clockFloatingX
        prefs[Keys.CLOCK_FLOATING_Y] = next.clockFloatingY
        prefs[Keys.USE_24H_FORMAT] = next.use24HourFormat
        prefs[Keys.AUTO_SYNC_CLOCK] = next.autoSyncClock
        prefs[Keys.CLOCK_TZ_MODE] = next.clockTimeZoneMode.name
        prefs[Keys.TOP_BANNER_MODE] = next.topBannerMode.name
        prefs[Keys.CLOCK_FLIP_SEC] = next.clockFlipIntervalSec
        prefs[Keys.SPEAK_ROAD_CHANGES_ENABLED] = next.speakRoadChangesEnabled
        prefs[Keys.HALF_HOUR_VOICE_CHIME] = next.halfHourVoiceChime
        prefs[Keys.ICON_PACK] = next.iconPack.name
        prefs[Keys.COLORED_ICONS] = next.coloredIcons
        prefs[Keys.DOCK_BOUNCE_ENABLED] = next.dockBounceEnabled
        prefs[Keys.SHOW_CONNECTIVITY_SHORTCUTS] = next.showConnectivityShortcuts
        prefs[Keys.WIFI_OFFLINE_REMINDER_ENABLED] = next.wifiOfflineReminderEnabled
        prefs[Keys.QUICK_APPS_MODE] = next.quickAppsMode.name
        prefs[Keys.RECENT_APPS_COUNT] = next.recentAppsCount
        prefs[Keys.SPLIT_PAIR_ENABLED] = next.splitPairEnabled
        prefs[Keys.SPLIT_PAIR_POS] = next.splitPairShortcutPosition.name
        prefs[Keys.SPLIT_RATIO_MODE] = next.splitRatioMode.name
        prefs[Keys.AUTO_HIDE_BY_APP_ENABLED] = next.autoHideByAppEnabled
        prefs[Keys.AUTO_LAUNCH_ON_BOOT] = next.autoLaunchPairOnBoot
        prefs[Keys.BOOT_LAUNCH_DELAY_SEC] = next.bootLaunchDelaySec
        prefs[Keys.DRIVING_FATIGUE_ENABLED] = next.drivingFatigueReminderEnabled
        prefs[Keys.DRIVING_FATIGUE_MINUTES] = next.drivingFatigueMinutes
        prefs[Keys.WELCOME_AUDIO_ENABLED] = next.welcomeAudioEnabled
        prefs[Keys.WELCOME_AUDIO_DELAY_SEC] = next.welcomeAudioDelaySec
        prefs[Keys.VISIBILITY_MODE] = next.visibilityMode.name
        prefs[Keys.AUTO_HIDE_SEC] = next.autoHideDelaySec
        prefs[Keys.AUTO_DODGE_KEYBOARD] = next.autoDodgeKeyboard
        prefs[Keys.DOUBLE_TAP_RECENTS] = next.doubleTapRecentsSwitch
        prefs[Keys.HOME_LONG_PRESS] = next.homeLongPressAction.name
        prefs[Keys.THICKNESS_DP] = next.barThicknessDp
        prefs[Keys.ICON_SIZE_DP] = next.iconSizeDp
        prefs[Keys.OPACITY_PERCENT] = next.bgOpacityPercent
        prefs[Keys.SPACING_DP] = next.buttonSpacingDp
        prefs[Keys.SHOW_COLLAPSE] = next.showCollapseButton
        prefs[Keys.IS_COLLAPSED] = next.isCollapsed
        prefs[Keys.HAPTIC_ENABLED] = next.hapticEnabled
        prefs[Keys.FLOATING_X] = next.floatingX
        prefs[Keys.FLOATING_Y] = next.floatingY
    }

    suspend fun resetDefaults() {
        update { NavSettings() }
    }

    private fun decode(prefs: Preferences): NavSettings = NavSettings(
        barEnabled = prefs[Keys.BAR_ENABLED] ?: true,
        dockEdge = enumOrDefault(prefs[Keys.DOCK_EDGE], NavDockEdge.BOTTOM),
        barAlignment = enumOrDefault(prefs[Keys.BAR_ALIGNMENT], NavBarAlignment.LEFT_CORNER),
        barStyle = enumOrDefault(prefs[Keys.BAR_STYLE], NavBarStyle.FULL_STRIP),
        themeMode = enumOrDefault(prefs[Keys.THEME_MODE], NavThemeMode.TRANSPARENT),
        keyLayoutMode = enumOrDefault(prefs[Keys.KEY_LAYOUT_MODE], NavKeyLayoutMode.FOUR_KEYS),
        buttonOrder = enumOrDefault(prefs[Keys.BUTTON_ORDER], NavButtonOrder.BACK_HOME_THIRD),
        showAllAppsButton = prefs[Keys.SHOW_ALL_APPS] ?: true,
        allAppsBehavior = enumOrDefault(prefs[Keys.ALL_APPS_BEHAVIOR], NavAllAppsBehavior.DEFAULT_LAUNCHER_FIRST),
        launcherAutoFilterCarApps = prefs[Keys.LAUNCHER_AUTO_FILTER] ?: true,
        hideNavClockOnHome = prefs[Keys.HIDE_NAV_CLOCK_ON_HOME] ?: true,
        launcherWallpaperMode = enumOrDefault(prefs[Keys.LAUNCHER_WALLPAPER_MODE], WallpaperMode.DYNAMIC_XL7),
        launcherCustomWallpaperUri = prefs[Keys.LAUNCHER_CUSTOM_WP_URI].orEmpty(),
        launcherShowLabels = prefs[Keys.LAUNCHER_SHOW_LABELS] ?: true,
        launcherZinCompactMenu = prefs[Keys.LAUNCHER_ZIN_COMPACT] ?: true,
        launcherWeatherEnabled = prefs[Keys.LAUNCHER_WEATHER_ENABLED] ?: true,
        launcherWeatherTwoLevel = prefs[Keys.LAUNCHER_WEATHER_TWO_LEVEL] ?: true,
        launcherHomeShortcutAddress = prefs[Keys.LAUNCHER_HOME_SC_ADDR].orEmpty(),
        launcherWorkShortcutAddress = prefs[Keys.LAUNCHER_WORK_SC_ADDR].orEmpty(),
        showClock = prefs[Keys.SHOW_CLOCK] ?: true,
        clockPosition = enumOrDefault(prefs[Keys.CLOCK_POSITION], ClockPosition.BOTTOM_RIGHT),
        clockFloatingX = prefs[Keys.CLOCK_FLOATING_X] ?: 60,
        clockFloatingY = prefs[Keys.CLOCK_FLOATING_Y] ?: 24,
        use24HourFormat = prefs[Keys.USE_24H_FORMAT] ?: true,
        autoSyncClock = prefs[Keys.AUTO_SYNC_CLOCK] ?: true,
        clockTimeZoneMode = enumOrDefault(prefs[Keys.CLOCK_TZ_MODE], ClockTimeZoneMode.SMART_VIETNAM_AUTO),
        topBannerMode = enumOrDefault(prefs[Keys.TOP_BANNER_MODE], TopBannerMode.SMART_AUTO),
        clockFlipIntervalSec = prefs[Keys.CLOCK_FLIP_SEC] ?: NavSettings.DEFAULT_CLOCK_FLIP_SEC,
        speakRoadChangesEnabled = prefs[Keys.SPEAK_ROAD_CHANGES_ENABLED] ?: true,
        halfHourVoiceChime = prefs[Keys.HALF_HOUR_VOICE_CHIME] ?: true,
        iconPack = enumOrDefault(prefs[Keys.ICON_PACK], NavIconPack.AUTOMOTIVE_PRO),
        coloredIcons = prefs[Keys.COLORED_ICONS] ?: true,
        dockBounceEnabled = prefs[Keys.DOCK_BOUNCE_ENABLED] ?: true,
        showConnectivityShortcuts = prefs[Keys.SHOW_CONNECTIVITY_SHORTCUTS] ?: true,
        wifiOfflineReminderEnabled = prefs[Keys.WIFI_OFFLINE_REMINDER_ENABLED] ?: true,
        quickAppsMode = enumOrDefault(prefs[Keys.QUICK_APPS_MODE], NavQuickAppsMode.PINNED),
        recentAppsCount = prefs[Keys.RECENT_APPS_COUNT] ?: NavSettings.DEFAULT_RECENT_APPS_COUNT,
        splitPairEnabled = prefs[Keys.SPLIT_PAIR_ENABLED] ?: true,
        splitPairShortcutPosition = enumOrDefault(
            prefs[Keys.SPLIT_PAIR_POS],
            NavSplitPairShortcutPosition.NEAR_QUICK_APPS
        ),
        splitRatioMode = enumOrDefault(
            prefs[Keys.SPLIT_RATIO_MODE],
            NavSplitRatioMode.MAPS_70_30
        ),
        autoHideByAppEnabled = prefs[Keys.AUTO_HIDE_BY_APP_ENABLED] ?: true,
        autoLaunchPairOnBoot = prefs[Keys.AUTO_LAUNCH_ON_BOOT] ?: false,
        bootLaunchDelaySec = prefs[Keys.BOOT_LAUNCH_DELAY_SEC] ?: NavSettings.DEFAULT_BOOT_LAUNCH_DELAY_SEC,
        drivingFatigueReminderEnabled = prefs[Keys.DRIVING_FATIGUE_ENABLED] ?: true,
        drivingFatigueMinutes = prefs[Keys.DRIVING_FATIGUE_MINUTES] ?: NavSettings.DEFAULT_FATIGUE_MINUTES,
        welcomeAudioEnabled = prefs[Keys.WELCOME_AUDIO_ENABLED] ?: true,
        welcomeAudioDelaySec = prefs[Keys.WELCOME_AUDIO_DELAY_SEC] ?: NavSettings.DEFAULT_WELCOME_DELAY_SEC,
        visibilityMode = enumOrDefault(prefs[Keys.VISIBILITY_MODE], NavVisibilityMode.AUTO_PEEK_SLIM),
        autoHideDelaySec = prefs[Keys.AUTO_HIDE_SEC] ?: NavSettings.DEFAULT_AUTO_HIDE_SEC,
        autoDodgeKeyboard = prefs[Keys.AUTO_DODGE_KEYBOARD] ?: true,
        doubleTapRecentsSwitch = prefs[Keys.DOUBLE_TAP_RECENTS] ?: true,
        homeLongPressAction = enumOrDefault(prefs[Keys.HOME_LONG_PRESS], NavHomeLongPressAction.NOTIFICATIONS),
        barThicknessDp = prefs[Keys.THICKNESS_DP] ?: NavSettings.DEFAULT_THICKNESS_DP,
        iconSizeDp = prefs[Keys.ICON_SIZE_DP] ?: NavSettings.DEFAULT_ICON_SIZE_DP,
        bgOpacityPercent = prefs[Keys.OPACITY_PERCENT] ?: NavSettings.DEFAULT_OPACITY_PERCENT,
        buttonSpacingDp = prefs[Keys.SPACING_DP] ?: NavSettings.DEFAULT_SPACING_DP,
        showCollapseButton = prefs[Keys.SHOW_COLLAPSE] ?: true,
        isCollapsed = prefs[Keys.IS_COLLAPSED] ?: false,
        hapticEnabled = prefs[Keys.HAPTIC_ENABLED] ?: true,
        floatingX = prefs[Keys.FLOATING_X] ?: 40,
        floatingY = prefs[Keys.FLOATING_Y] ?: 420
    )

    private inline fun <reified T : Enum<T>> enumOrDefault(raw: String?, default: T): T {
        if (raw == null) return default
        return enumValues<T>().firstOrNull { it.name == raw } ?: default
    }
}
