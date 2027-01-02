package vn.connectopen.nav.data

import org.json.JSONArray
import org.json.JSONObject

data class NavBackupBundle(
    val settings: NavSettings,
    val pinnedApps: List<String>,
    val pinnedCustomized: Boolean,
    val splitPairs: List<SplitAppPair>,
    val splitPairsCustomized: Boolean,
    val autoHideApps: List<String>,
    val launcherHomeApps: List<String> = emptyList(),
    val launcherHomeCustomized: Boolean = false,
    val launcherShownApps: List<String> = emptyList(),
    val launcherHiddenApps: List<String> = emptyList()
)

/**
 * Pure JSON serializer / deserializer for exporting & restoring Nav Connect user configurations.
 */
object NavBackupCodec {

    const val SCHEMA_VERSION = 1
    const val APP_SIGNATURE = "vn.connectopen.nav"

    fun exportToJson(bundle: NavBackupBundle): String {
        val s = bundle.settings.normalized()
        val settingsObj = JSONObject().apply {
            put("barEnabled", s.barEnabled)
            put("dockEdge", s.dockEdge.name)
            put("barAlignment", s.barAlignment.name)
            put("barStyle", s.barStyle.name)
            put("themeMode", s.themeMode.name)
            put("keyLayoutMode", s.keyLayoutMode.name)
            put("buttonOrder", s.buttonOrder.name)
            put("showAllAppsButton", s.showAllAppsButton)
            put("allAppsBehavior", s.allAppsBehavior.name)
            put("launcherAutoFilterCarApps", s.launcherAutoFilterCarApps)
            put("hideNavClockOnHome", s.hideNavClockOnHome)
            put("launcherWallpaperMode", s.launcherWallpaperMode.name)
            put("launcherCustomWallpaperUri", s.launcherCustomWallpaperUri)
            put("launcherShowLabels", s.launcherShowLabels)
            put("launcherZinCompactMenu", s.launcherZinCompactMenu)
            put("launcherWeatherEnabled", s.launcherWeatherEnabled)
            put("launcherWeatherTwoLevel", s.launcherWeatherTwoLevel)
            put("launcherHomeShortcutAddress", s.launcherHomeShortcutAddress)
            put("launcherWorkShortcutAddress", s.launcherWorkShortcutAddress)
            put("showClock", s.showClock)
            put("clockPosition", s.clockPosition.name)
            put("clockFloatingX", s.clockFloatingX)
            put("clockFloatingY", s.clockFloatingY)
            put("use24HourFormat", s.use24HourFormat)
            put("autoSyncClock", s.autoSyncClock)
            put("clockTimeZoneMode", s.clockTimeZoneMode.name)
            put("topBannerMode", s.topBannerMode.name)
            put("clockFlipIntervalSec", s.clockFlipIntervalSec)
            put("speakRoadChangesEnabled", s.speakRoadChangesEnabled)
            put("halfHourVoiceChime", s.halfHourVoiceChime)
            put("iconPack", s.iconPack.name)
            put("coloredIcons", s.coloredIcons)
            put("dockBounceEnabled", s.dockBounceEnabled)
            put("showConnectivityShortcuts", s.showConnectivityShortcuts)
            put("wifiOfflineReminderEnabled", s.wifiOfflineReminderEnabled)
            put("quickAppsMode", s.quickAppsMode.name)
            put("recentAppsCount", s.recentAppsCount)
            put("splitPairEnabled", s.splitPairEnabled)
            put("splitPairShortcutPosition", s.splitPairShortcutPosition.name)
            put("splitRatioMode", s.splitRatioMode.name)
            put("autoHideByAppEnabled", s.autoHideByAppEnabled)
            put("autoLaunchPairOnBoot", s.autoLaunchPairOnBoot)
            put("bootLaunchDelaySec", s.bootLaunchDelaySec)
            put("drivingFatigueReminderEnabled", s.drivingFatigueReminderEnabled)
            put("drivingFatigueMinutes", s.drivingFatigueMinutes)
            put("welcomeAudioEnabled", s.welcomeAudioEnabled)
            put("welcomeAudioDelaySec", s.welcomeAudioDelaySec)
            put("visibilityMode", s.visibilityMode.name)
            put("autoHideDelaySec", s.autoHideDelaySec)
            put("autoDodgeKeyboard", s.autoDodgeKeyboard)
            put("doubleTapRecentsSwitch", s.doubleTapRecentsSwitch)
            put("homeLongPressAction", s.homeLongPressAction.name)
            put("barThicknessDp", s.barThicknessDp)
            put("iconSizeDp", s.iconSizeDp)
            put("bgOpacityPercent", s.bgOpacityPercent)
            put("buttonSpacingDp", s.buttonSpacingDp)
            put("showCollapseButton", s.showCollapseButton)
            put("hapticEnabled", s.hapticEnabled)
            put("floatingX", s.floatingX)
            put("floatingY", s.floatingY)
        }

        val pairsArr = JSONArray().apply {
            bundle.splitPairs.take(NavSettings.MAX_SPLIT_PAIRS).forEach { pair ->
                put(
                    JSONObject().apply {
                        put("primary", pair.primaryPkg.orEmpty())
                        put("secondary", pair.secondaryPkg.orEmpty())
                    }
                )
            }
        }

        val root = JSONObject().apply {
            put("app", APP_SIGNATURE)
            put("schemaVersion", SCHEMA_VERSION)
            put("exportedAtMs", System.currentTimeMillis())
            put("settings", settingsObj)
            put("pinnedApps", JSONArray(bundle.pinnedApps))
            put("pinnedCustomized", bundle.pinnedCustomized)
            put("splitPairs", pairsArr)
            put("splitPairsCustomized", bundle.splitPairsCustomized)
            put("autoHideApps", JSONArray(bundle.autoHideApps))
            put("launcherHomeApps", JSONArray(bundle.launcherHomeApps))
            put("launcherHomeCustomized", bundle.launcherHomeCustomized)
            put("launcherShownApps", JSONArray(bundle.launcherShownApps))
            put("launcherHiddenApps", JSONArray(bundle.launcherHiddenApps))
        }
        return root.toString(2)
    }

    fun importFromJson(rawJson: String): NavBackupBundle? {
        if (rawJson.isBlank()) return null
        return runCatching {
            val root = JSONObject(rawJson)
            val appId = root.optString("app", "")
            if (appId.isNotEmpty() && appId != APP_SIGNATURE) return null
            val sObj = root.optJSONObject("settings") ?: return null
            val defaults = NavSettings()

            val settings = NavSettings(
                barEnabled = sObj.optBoolean("barEnabled", defaults.barEnabled),
                dockEdge = enumOrDefault(sObj.optString("dockEdge"), defaults.dockEdge),
                barAlignment = enumOrDefault(sObj.optString("barAlignment"), defaults.barAlignment),
                barStyle = enumOrDefault(sObj.optString("barStyle"), defaults.barStyle),
                themeMode = enumOrDefault(sObj.optString("themeMode"), defaults.themeMode),
                keyLayoutMode = enumOrDefault(sObj.optString("keyLayoutMode"), defaults.keyLayoutMode),
                buttonOrder = enumOrDefault(sObj.optString("buttonOrder"), defaults.buttonOrder),
                showAllAppsButton = sObj.optBoolean("showAllAppsButton", defaults.showAllAppsButton),
                allAppsBehavior = enumOrDefault(sObj.optString("allAppsBehavior"), defaults.allAppsBehavior),
                launcherAutoFilterCarApps = sObj.optBoolean("launcherAutoFilterCarApps", defaults.launcherAutoFilterCarApps),
                hideNavClockOnHome = sObj.optBoolean("hideNavClockOnHome", defaults.hideNavClockOnHome),
                launcherWallpaperMode = enumOrDefault(sObj.optString("launcherWallpaperMode"), defaults.launcherWallpaperMode),
                launcherCustomWallpaperUri = sObj.optString("launcherCustomWallpaperUri", defaults.launcherCustomWallpaperUri),
                launcherShowLabels = sObj.optBoolean("launcherShowLabels", defaults.launcherShowLabels),
                launcherZinCompactMenu = sObj.optBoolean("launcherZinCompactMenu", defaults.launcherZinCompactMenu),
                launcherWeatherEnabled = sObj.optBoolean("launcherWeatherEnabled", defaults.launcherWeatherEnabled),
                launcherWeatherTwoLevel = sObj.optBoolean("launcherWeatherTwoLevel", defaults.launcherWeatherTwoLevel),
                launcherHomeShortcutAddress = sObj.optString("launcherHomeShortcutAddress", defaults.launcherHomeShortcutAddress),
                launcherWorkShortcutAddress = sObj.optString("launcherWorkShortcutAddress", defaults.launcherWorkShortcutAddress),
                showClock = sObj.optBoolean("showClock", defaults.showClock),
                clockPosition = enumOrDefault(sObj.optString("clockPosition"), defaults.clockPosition),
                clockFloatingX = sObj.optInt("clockFloatingX", defaults.clockFloatingX),
                clockFloatingY = sObj.optInt("clockFloatingY", defaults.clockFloatingY),
                use24HourFormat = sObj.optBoolean("use24HourFormat", defaults.use24HourFormat),
                autoSyncClock = sObj.optBoolean("autoSyncClock", defaults.autoSyncClock),
                clockTimeZoneMode = enumOrDefault(sObj.optString("clockTimeZoneMode"), defaults.clockTimeZoneMode),
                topBannerMode = enumOrDefault(sObj.optString("topBannerMode"), defaults.topBannerMode),
                clockFlipIntervalSec = sObj.optInt("clockFlipIntervalSec", defaults.clockFlipIntervalSec),
                speakRoadChangesEnabled = sObj.optBoolean("speakRoadChangesEnabled", defaults.speakRoadChangesEnabled),
                halfHourVoiceChime = sObj.optBoolean("halfHourVoiceChime", defaults.halfHourVoiceChime),
                iconPack = enumOrDefault(sObj.optString("iconPack"), defaults.iconPack),
                coloredIcons = sObj.optBoolean("coloredIcons", defaults.coloredIcons),
                dockBounceEnabled = sObj.optBoolean("dockBounceEnabled", defaults.dockBounceEnabled),
                showConnectivityShortcuts = sObj.optBoolean("showConnectivityShortcuts", defaults.showConnectivityShortcuts),
                wifiOfflineReminderEnabled = sObj.optBoolean("wifiOfflineReminderEnabled", defaults.wifiOfflineReminderEnabled),
                quickAppsMode = enumOrDefault(sObj.optString("quickAppsMode"), defaults.quickAppsMode),
                recentAppsCount = sObj.optInt("recentAppsCount", defaults.recentAppsCount),
                splitPairEnabled = sObj.optBoolean("splitPairEnabled", defaults.splitPairEnabled),
                splitPairShortcutPosition = enumOrDefault(
                    sObj.optString("splitPairShortcutPosition"),
                    defaults.splitPairShortcutPosition
                ),
                splitRatioMode = enumOrDefault(
                    sObj.optString("splitRatioMode"),
                    defaults.splitRatioMode
                ),
                autoHideByAppEnabled = sObj.optBoolean("autoHideByAppEnabled", defaults.autoHideByAppEnabled),
                autoLaunchPairOnBoot = sObj.optBoolean("autoLaunchPairOnBoot", defaults.autoLaunchPairOnBoot),
                bootLaunchDelaySec = sObj.optInt("bootLaunchDelaySec", defaults.bootLaunchDelaySec),
                drivingFatigueReminderEnabled = sObj.optBoolean(
                    "drivingFatigueReminderEnabled",
                    defaults.drivingFatigueReminderEnabled
                ),
                drivingFatigueMinutes = sObj.optInt("drivingFatigueMinutes", defaults.drivingFatigueMinutes),
                welcomeAudioEnabled = sObj.optBoolean("welcomeAudioEnabled", defaults.welcomeAudioEnabled),
                welcomeAudioDelaySec = sObj.optInt("welcomeAudioDelaySec", defaults.welcomeAudioDelaySec),
                visibilityMode = enumOrDefault(sObj.optString("visibilityMode"), defaults.visibilityMode),
                autoHideDelaySec = sObj.optInt("autoHideDelaySec", defaults.autoHideDelaySec),
                autoDodgeKeyboard = sObj.optBoolean("autoDodgeKeyboard", defaults.autoDodgeKeyboard),
                doubleTapRecentsSwitch = sObj.optBoolean("doubleTapRecentsSwitch", defaults.doubleTapRecentsSwitch),
                homeLongPressAction = enumOrDefault(
                    sObj.optString("homeLongPressAction"),
                    defaults.homeLongPressAction
                ),
                barThicknessDp = sObj.optInt("barThicknessDp", defaults.barThicknessDp),
                iconSizeDp = sObj.optInt("iconSizeDp", defaults.iconSizeDp),
                bgOpacityPercent = sObj.optInt("bgOpacityPercent", defaults.bgOpacityPercent),
                buttonSpacingDp = sObj.optInt("buttonSpacingDp", defaults.buttonSpacingDp),
                showCollapseButton = sObj.optBoolean("showCollapseButton", defaults.showCollapseButton),
                isCollapsed = false,
                hapticEnabled = sObj.optBoolean("hapticEnabled", defaults.hapticEnabled),
                floatingX = sObj.optInt("floatingX", defaults.floatingX),
                floatingY = sObj.optInt("floatingY", defaults.floatingY)
            ).normalized()

            val pinnedApps = readStringArray(root.optJSONArray("pinnedApps")).distinct().take(6)
            val autoHideApps = readStringArray(root.optJSONArray("autoHideApps")).distinct()
            val launcherHomeApps = readStringArray(root.optJSONArray("launcherHomeApps")).distinct().take(32)
            val launcherShownApps = readStringArray(root.optJSONArray("launcherShownApps")).distinct()
            val launcherHiddenApps = readStringArray(root.optJSONArray("launcherHiddenApps")).distinct()

            val pairsArr = root.optJSONArray("splitPairs")
            val splitPairs = buildList {
                if (pairsArr != null) {
                    for (i in 0 until pairsArr.length()) {
                        val item = pairsArr.optJSONObject(i) ?: continue
                        val p = item.optString("primary", "").trim().takeIf { it.isNotEmpty() }
                        val s = item.optString("secondary", "").trim().takeIf { it.isNotEmpty() }
                        if (p != null || s != null) add(SplitAppPair(p, s))
                    }
                }
            }.take(NavSettings.MAX_SPLIT_PAIRS)

            NavBackupBundle(
                settings = settings,
                pinnedApps = pinnedApps,
                pinnedCustomized = root.optBoolean("pinnedCustomized", pinnedApps.isNotEmpty()),
                splitPairs = splitPairs,
                splitPairsCustomized = root.optBoolean("splitPairsCustomized", splitPairs.isNotEmpty()),
                autoHideApps = autoHideApps,
                launcherHomeApps = launcherHomeApps,
                launcherHomeCustomized = root.optBoolean("launcherHomeCustomized", launcherHomeApps.isNotEmpty()),
                launcherShownApps = launcherShownApps,
                launcherHiddenApps = launcherHiddenApps
            )
        }.getOrNull()
    }

    private fun readStringArray(arr: JSONArray?): List<String> {
        if (arr == null) return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                arr.optString(i, "").trim().takeIf { it.isNotEmpty() }?.let { add(it) }
            }
        }
    }

    private inline fun <reified T : Enum<T>> enumOrDefault(raw: String?, default: T): T {
        if (raw.isNullOrBlank()) return default
        return enumValues<T>().firstOrNull { it.name == raw } ?: default
    }
}
