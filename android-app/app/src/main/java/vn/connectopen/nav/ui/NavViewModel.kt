package vn.connectopen.nav.ui

import android.Manifest
import android.annotation.SuppressLint
import android.app.Application
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import android.location.LocationManager
import android.os.PowerManager
import android.os.SystemClock
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import vn.connectopen.nav.BuildConfig
import vn.connectopen.nav.data.AccurateClockSync
import vn.connectopen.nav.data.AppReleaseUpdate
import vn.connectopen.nav.data.ClockPosition
import vn.connectopen.nav.data.ClockTimeZoneMode
import vn.connectopen.nav.data.GitHubUpdateChecker
import vn.connectopen.nav.data.NavAction
import vn.connectopen.nav.data.NavAllAppsBehavior
import vn.connectopen.nav.data.NavBackupCodec
import vn.connectopen.nav.data.NavBarAlignment
import vn.connectopen.nav.data.NavBarStyle
import vn.connectopen.nav.data.NavButtonOrder
import vn.connectopen.nav.data.NavDockEdge
import vn.connectopen.nav.data.NavHomeLongPressAction
import vn.connectopen.nav.data.NavIconPack
import vn.connectopen.nav.data.NavKeyLayoutMode
import vn.connectopen.nav.data.NavPreferencesStore
import vn.connectopen.nav.data.NavQuickAppsMode
import vn.connectopen.nav.data.NavSettings
import vn.connectopen.nav.data.NavSplitPairShortcutPosition
import vn.connectopen.nav.data.NavThemeMode
import vn.connectopen.nav.data.NavVisibilityMode
import vn.connectopen.nav.data.RecentAppsPolicy
import vn.connectopen.nav.data.RoadLocationService
import vn.connectopen.nav.data.SplitAppPair
import vn.connectopen.nav.data.TimeAnchor
import vn.connectopen.nav.data.TopBannerMode
import vn.connectopen.nav.data.UpdateCheckOutcome
import vn.connectopen.nav.service.NavServiceState

data class InstalledAppItem(
    val packageName: String,
    val label: String,
    val icon: Drawable
)

data class NavDashboardUiState(
    val settings: NavSettings = NavSettings(),
    val serviceConnected: Boolean = false,
    val serviceEnabledInSettings: Boolean = false,
    val serviceError: String? = null,
    val defaultLauncherLabel: String? = null,
    val isDefaultHomeLauncher: Boolean = false,
    val installedApps: List<InstalledAppItem> = emptyList(),
    val effectivePinnedPackages: List<String> = emptyList(),
    val effectiveSplitPairs: List<SplitAppPair> = emptyList(),
    val autoHidePackages: List<String> = emptyList(),
    val drivingContinuousMinutes: Int = 0,
    val accurateTimeAnchor: TimeAnchor? = null,
    val roadLabel: String? = null,
    val hasLocationPermission: Boolean = false,
    val isIgnoringBatteryOptimizations: Boolean = false,
    val availableUpdate: AppReleaseUpdate? = null,
    val isCheckingUpdate: Boolean = false,
    val showUpdateDialog: Boolean = false,
    val updateStatusMessage: String? = null
) {
    val isNavBarReady: Boolean
        get() = serviceConnected || serviceEnabledInSettings
}

class NavViewModel(application: Application) : AndroidViewModel(application) {

    private val store = NavPreferencesStore(application.applicationContext)
    private val settingsEnabledFlag = MutableStateFlow(
        NavServiceState.isAccessibilityEnabledInSettings(application.applicationContext)
    )
    private val defaultLauncherLabelFlow = MutableStateFlow(detectDefaultLauncherLabel())
    private val isDefaultHomeLauncherFlow = MutableStateFlow(detectIsDefaultHomeLauncher())
    private val installedAppsFlow = MutableStateFlow<List<InstalledAppItem>>(emptyList())
    private val hasLocationFlow = MutableStateFlow(checkLocationPermission())
    private val ignoringBatteryFlow = MutableStateFlow(checkIgnoringBattery())

    private val availableUpdateFlow = MutableStateFlow<AppReleaseUpdate?>(null)
    private val checkingUpdateFlow = MutableStateFlow(false)
    private val showUpdateDialogFlow = MutableStateFlow(false)
    private val updateStatusFlow = MutableStateFlow<String?>(null)
    private var lastAutoUpdateCheckElapsedMs: Long = -1L
    private var lastAutoPromptedVersion: String? = null

    init {
        viewModelScope.launch {
            store.ensureCompactV18DefaultsIfNeeded()
        }
        reloadInstalledApps()
        refreshRoadIfNeeded()
        syncClockNow(force = false)
        checkForUpdates(manual = false)
    }

    private data class UpdateUiSlice(
        val available: AppReleaseUpdate?,
        val checking: Boolean,
        val showDialog: Boolean,
        val statusMsg: String?
    )

    private data class StatusUiSlice(
        val connected: Boolean,
        val enabledInSettings: Boolean,
        val error: String?,
        val launcherLabel: String?,
        val isDefaultHome: Boolean,
        val hasLocation: Boolean,
        val ignoringBattery: Boolean
    )

    private val updateSliceFlow = combine(
        availableUpdateFlow,
        checkingUpdateFlow,
        showUpdateDialogFlow,
        updateStatusFlow
    ) { available, checking, showDialog, status ->
        UpdateUiSlice(available, checking, showDialog, status)
    }

    private val statusSliceFlow = combine(
        NavServiceState.isServiceConnected,
        settingsEnabledFlag,
        NavServiceState.lastError,
        defaultLauncherLabelFlow,
        isDefaultHomeLauncherFlow,
        hasLocationFlow,
        ignoringBatteryFlow
    ) { values ->
        StatusUiSlice(
            connected = values[0] as Boolean,
            enabledInSettings = values[1] as Boolean,
            error = values[2] as String?,
            launcherLabel = values[3] as String?,
            isDefaultHome = values[4] as Boolean,
            hasLocation = values[5] as Boolean,
            ignoringBattery = values[6] as Boolean
        )
    }

    private data class ExtraSafetySlice(
        val autoHideApps: List<String>,
        val drivingMinutes: Int,
        val roadLabel: String?,
        val timeAnchor: TimeAnchor?
    )

    private val extraSafetySliceFlow = combine(
        store.autoHideAppsFlow,
        NavServiceState.drivingContinuousMinutes,
        store.roadLabelFlow,
        NavServiceState.accurateTimeAnchor
    ) { autoHideApps, drivingMinutes, roadLabel, timeAnchor ->
        ExtraSafetySlice(autoHideApps, drivingMinutes, roadLabel, timeAnchor)
    }

    val uiState: StateFlow<NavDashboardUiState> = combine(
        store.settingsFlow,
        store.pinnedAppsFlow,
        store.splitPairsFlow,
        extraSafetySliceFlow,
        installedAppsFlow,
        statusSliceFlow,
        updateSliceFlow
    ) { values ->
        val settings = values[0] as NavSettings
        @Suppress("UNCHECKED_CAST")
        val pinnedPair = values[1] as Pair<List<String>, Boolean>
        val splitPairsSnap = values[2] as NavPreferencesStore.SplitPairsSnapshot
        val extra = values[3] as ExtraSafetySlice
        val roadLabel = extra.roadLabel
        @Suppress("UNCHECKED_CAST")
        val installed = values[4] as List<InstalledAppItem>
        val status = values[5] as StatusUiSlice
        val upd = values[6] as UpdateUiSlice

        val installedPkgs = installed.map { it.packageName }
        val maxSlots = settings.recentAppsCount.coerceIn(1, 4)
        val effectivePinned = RecentAppsPolicy.resolvePinnedApps(
            pinned = pinnedPair.first,
            hasCustomizedPinned = pinnedPair.second,
            installedLaunchables = installedPkgs,
            maxCount = maxSlots
        )
        val effectiveSplits = RecentAppsPolicy.resolveSplitPairs(
            pairs = splitPairsSnap.pairs,
            hasCustomizedPairs = splitPairsSnap.hasCustomizedPairs,
            legacyPrimaryPkg = splitPairsSnap.legacyPrimary,
            legacySecondaryPkg = splitPairsSnap.legacySecondary,
            hasLegacyCustomized = splitPairsSnap.hasLegacyCustomized,
            installedLaunchables = installedPkgs
        )

        NavDashboardUiState(
            settings = settings,
            serviceConnected = status.connected,
            serviceEnabledInSettings = status.enabledInSettings,
            serviceError = status.error,
            defaultLauncherLabel = status.launcherLabel,
            isDefaultHomeLauncher = status.isDefaultHome,
            installedApps = installed,
            effectivePinnedPackages = effectivePinned,
            effectiveSplitPairs = effectiveSplits,
            autoHidePackages = extra.autoHideApps.filter { it in installedPkgs }.ifEmpty { extra.autoHideApps },
            drivingContinuousMinutes = extra.drivingMinutes,
            accurateTimeAnchor = extra.timeAnchor,
            roadLabel = roadLabel,
            hasLocationPermission = status.hasLocation,
            isIgnoringBatteryOptimizations = status.ignoringBattery,
            availableUpdate = upd.available,
            isCheckingUpdate = upd.checking,
            showUpdateDialog = upd.showDialog,
            updateStatusMessage = upd.statusMsg
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = NavDashboardUiState(
            serviceConnected = NavServiceState.isServiceConnected.value,
            serviceEnabledInSettings = settingsEnabledFlag.value,
            defaultLauncherLabel = defaultLauncherLabelFlow.value,
            isDefaultHomeLauncher = isDefaultHomeLauncherFlow.value,
            hasLocationPermission = hasLocationFlow.value,
            isIgnoringBatteryOptimizations = ignoringBatteryFlow.value
        )
    )

    fun refreshServiceStatus() {
        settingsEnabledFlag.value =
            NavServiceState.isAccessibilityEnabledInSettings(getApplication())
        defaultLauncherLabelFlow.value = detectDefaultLauncherLabel()
        isDefaultHomeLauncherFlow.value = detectIsDefaultHomeLauncher()
        hasLocationFlow.value = checkLocationPermission()
        ignoringBatteryFlow.value = checkIgnoringBattery()
        reloadInstalledApps()
        refreshRoadIfNeeded()
        if (NavServiceState.getTimeAnchor() == null) {
            syncClockNow(force = false)
        }
        checkForUpdates(manual = false)
    }

    private fun checkIgnoringBattery(): Boolean {
        val ctx = getApplication<Application>()
        val pm = ctx.getSystemService(Application.POWER_SERVICE) as? PowerManager ?: return false
        return pm.isIgnoringBatteryOptimizations(ctx.packageName)
    }

    fun onLocationPermissionResult(granted: Boolean) {
        hasLocationFlow.value = granted || checkLocationPermission()
        refreshRoadNow()
    }

    fun refreshRoadNow() {
        refreshRoadIfNeeded()
        NavServiceState.triggerRefreshRoad()
    }

    private fun checkLocationPermission(): Boolean {
        val ctx = getApplication<Application>()
        return ContextCompat.checkSelfPermission(
            ctx,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
    }

    @SuppressLint("MissingPermission")
    private fun refreshRoadIfNeeded() {
        if (!checkLocationPermission()) return
        viewModelScope.launch(Dispatchers.IO) {
            val ctx = getApplication<Application>()
            val lm = ctx.getSystemService(Application.LOCATION_SERVICE) as? LocationManager ?: return@launch
            val providers = listOf(
                LocationManager.GPS_PROVIDER,
                LocationManager.NETWORK_PROVIDER,
                LocationManager.PASSIVE_PROVIDER
            )
            val loc = providers.firstNotNullOfOrNull { p ->
                try {
                    lm.getLastKnownLocation(p)
                } catch (_: SecurityException) {
                    null
                }
            } ?: return@launch
            val resolved = RoadLocationService.resolveRoadLabel(ctx, loc.latitude, loc.longitude)
            if (!resolved.isNullOrBlank()) {
                store.saveRoadLabel(resolved)
            }
        }
    }

    fun checkForUpdates(manual: Boolean) {
        val elapsedNow = SystemClock.elapsedRealtime()
        if (!manual && lastAutoUpdateCheckElapsedMs >= 0L && (elapsedNow - lastAutoUpdateCheckElapsedMs) < 3 * 60_000L) {
            return
        }
        if (checkingUpdateFlow.value) return
        lastAutoUpdateCheckElapsedMs = elapsedNow
        checkingUpdateFlow.value = true
        if (manual) updateStatusFlow.value = null
        viewModelScope.launch(Dispatchers.IO) {
            val outcome = GitHubUpdateChecker.checkLatestOutcome(BuildConfig.VERSION_NAME)
            checkingUpdateFlow.value = false
            when (outcome) {
                is UpdateCheckOutcome.UpdateAvailable -> {
                    availableUpdateFlow.value = outcome.update
                    updateStatusFlow.value = null
                    if (manual || lastAutoPromptedVersion != outcome.update.latestVersion) {
                        lastAutoPromptedVersion = outcome.update.latestVersion
                        showUpdateDialogFlow.value = true
                    }
                }
                is UpdateCheckOutcome.UpToDate -> {
                    availableUpdateFlow.value = null
                    if (manual) updateStatusFlow.value = "up_to_date"
                }
                is UpdateCheckOutcome.Error -> {
                    if (manual) updateStatusFlow.value = "error:${outcome.reason}"
                }
            }
        }
    }

    fun openUpdateDialog() {
        val current = availableUpdateFlow.value
        if (current != null) {
            showUpdateDialogFlow.value = true
        } else {
            checkForUpdates(manual = true)
        }
    }

    fun dismissUpdateDialog() {
        showUpdateDialogFlow.value = false
    }

    fun syncClockNow(force: Boolean = true) {
        NavServiceState.triggerClockSyncNow()
        viewModelScope.launch(Dispatchers.IO) {
            if (!force && NavServiceState.getTimeAnchor() != null) return@launch
            val anchor = AccurateClockSync.syncBestEffort { SystemClock.elapsedRealtime() }
            if (anchor != null) {
                NavServiceState.setTimeAnchor(anchor)
            }
        }
    }

    fun setUse24HourFormat(use24h: Boolean) = update { it.copy(use24HourFormat = use24h) }
    fun setAutoSyncClock(autoSync: Boolean) {
        update { it.copy(autoSyncClock = autoSync) }
        if (autoSync) syncClockNow(force = true)
    }
    fun setClockTimeZoneMode(mode: ClockTimeZoneMode) = update { it.copy(clockTimeZoneMode = mode) }

    private fun reloadInstalledApps() {
        viewModelScope.launch {
            val loaded = withContext(Dispatchers.IO) {
                val ctx = getApplication<Application>()
                val pm = ctx.packageManager
                val mainIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
                val resolved = pm.queryIntentActivities(mainIntent, PackageManager.MATCH_ALL)
                val seen = HashSet<String>()
                resolved.mapNotNull { info ->
                    val pkg = info.activityInfo?.packageName ?: return@mapNotNull null
                    if (pkg == ctx.packageName || !seen.add(pkg)) return@mapNotNull null
                    val label = info.loadLabel(pm)?.toString()?.trim().orEmpty()
                    if (label.isEmpty()) return@mapNotNull null
                    val icon = runCatching { info.loadIcon(pm) }.getOrNull() ?: return@mapNotNull null
                    InstalledAppItem(packageName = pkg, label = label, icon = icon)
                }.sortedWith(
                    compareBy<InstalledAppItem> {
                        val idx = RecentAppsPolicy.PREFERRED_CAR_SEED_PACKAGES.indexOf(it.packageName)
                        if (idx >= 0) idx else Int.MAX_VALUE
                    }.thenBy { it.label.lowercase() }
                )
            }
            installedAppsFlow.value = loaded
        }
    }

    private fun detectDefaultLauncherLabel(): String? {
        val ctx = getApplication<Application>()
        return runCatching {
            val homeIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
            val resolved = ctx.packageManager.resolveActivity(homeIntent, PackageManager.MATCH_DEFAULT_ONLY)
                ?: return null
            val pkg = resolved.activityInfo?.packageName ?: return null
            if (pkg == "android") return null
            resolved.loadLabel(ctx.packageManager)?.toString()?.takeIf { it.isNotBlank() } ?: pkg
        }.getOrNull()
    }

    private fun detectIsDefaultHomeLauncher(): Boolean {
        val ctx = getApplication<Application>()
        return runCatching {
            val homeIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
            val resolved = ctx.packageManager.resolveActivity(homeIntent, PackageManager.MATCH_DEFAULT_ONLY)
            resolved?.activityInfo?.packageName == ctx.packageName
        }.getOrDefault(false)
    }

    fun setBarEnabled(enabled: Boolean) = update { it.copy(barEnabled = enabled) }
    fun setDockEdge(edge: NavDockEdge) = update { it.copy(dockEdge = edge, isCollapsed = false) }
    fun setBarAlignment(alignment: NavBarAlignment) = update { it.copy(barAlignment = alignment) }
    fun setBarStyle(style: NavBarStyle) = update { it.copy(barStyle = style) }
    fun setThemeMode(mode: NavThemeMode) = update {
        val nextOpacity = when (mode) {
            NavThemeMode.TRANSPARENT -> 0
            NavThemeMode.DARK_COCKPIT, NavThemeMode.LIGHT_DAY ->
                if (it.bgOpacityPercent <= 0) 68 else it.bgOpacityPercent
        }
        it.copy(themeMode = mode, bgOpacityPercent = nextOpacity)
    }
    fun setKeyLayoutMode(mode: NavKeyLayoutMode) = update { it.copy(keyLayoutMode = mode) }
    fun setButtonOrder(order: NavButtonOrder) = update { it.copy(buttonOrder = order) }
    fun setShowAllAppsButton(show: Boolean) = update { it.copy(showAllAppsButton = show) }
    fun setAllAppsBehavior(behavior: NavAllAppsBehavior) = update { it.copy(allAppsBehavior = behavior) }
    fun setLauncherAutoFilterCarApps(enabled: Boolean) = update { it.copy(launcherAutoFilterCarApps = enabled) }
    fun setLauncherWallpaperMode(mode: vn.connectopen.nav.data.WallpaperMode) =
        update { it.copy(launcherWallpaperMode = mode) }
    fun setShowClock(show: Boolean) = update { it.copy(showClock = show) }
    fun setClockPosition(position: ClockPosition) = update { it.copy(clockPosition = position) }
    fun setTopBannerMode(mode: TopBannerMode) = update { it.copy(topBannerMode = mode) }
    fun setClockFlipIntervalSec(sec: Int) = update { it.copy(clockFlipIntervalSec = sec) }
    fun setSpeakRoadChangesEnabled(enabled: Boolean) = update { it.copy(speakRoadChangesEnabled = enabled) }
    fun setHalfHourVoiceChime(enabled: Boolean) = update { it.copy(halfHourVoiceChime = enabled) }
    fun setIconPack(pack: NavIconPack) = update { it.copy(iconPack = pack) }
    fun setColoredIcons(colored: Boolean) = update { it.copy(coloredIcons = colored) }
    fun setDockBounceEnabled(enabled: Boolean) = update { it.copy(dockBounceEnabled = enabled) }
    fun setShowConnectivityShortcuts(enabled: Boolean) = update { it.copy(showConnectivityShortcuts = enabled) }
    fun setWifiOfflineReminderEnabled(enabled: Boolean) = update { it.copy(wifiOfflineReminderEnabled = enabled) }
    fun setQuickAppsMode(mode: NavQuickAppsMode) = update {
        val count = if (it.recentAppsCount == 0) 4 else it.recentAppsCount
        it.copy(quickAppsMode = mode, recentAppsCount = count)
    }
    fun setRecentAppsCount(count: Int) = update { it.copy(recentAppsCount = count) }

    fun setPinnedSlotApp(slotIndex: Int, packageName: String) {
        viewModelScope.launch {
            val current = uiState.value.effectivePinnedPackages
            val maxSlots = uiState.value.settings.recentAppsCount.coerceIn(1, 4)
            val next = RecentAppsPolicy.replacePinnedAppAt(current, slotIndex, packageName, maxSlots)
            store.savePinnedApps(next)
            if (uiState.value.settings.quickAppsMode != NavQuickAppsMode.PINNED) {
                store.update { it.copy(quickAppsMode = NavQuickAppsMode.PINNED) }
            }
        }
    }

    fun removePinnedApp(packageName: String) {
        viewModelScope.launch {
            val current = uiState.value.effectivePinnedPackages
            store.savePinnedApps(current.filterNot { it == packageName })
        }
    }

    fun movePinnedApp(index: Int, delta: Int) {
        viewModelScope.launch {
            val current = uiState.value.effectivePinnedPackages
            store.savePinnedApps(RecentAppsPolicy.movePinnedApp(current, index, delta))
        }
    }

    fun setSplitPairEnabled(enabled: Boolean) = update { it.copy(splitPairEnabled = enabled) }
    fun setSplitPairShortcutPosition(pos: NavSplitPairShortcutPosition) =
        update { it.copy(splitPairShortcutPosition = pos) }
    fun setSplitRatioMode(mode: vn.connectopen.nav.data.NavSplitRatioMode) =
        update { it.copy(splitRatioMode = mode) }

    fun setSplitPairPrimary(pairIndex: Int, packageName: String) {
        viewModelScope.launch {
            val currentList = uiState.value.effectiveSplitPairs
            val target = currentList.getOrNull(pairIndex) ?: SplitAppPair(null, null)
            val secondary = if (target.secondaryPkg == packageName) target.primaryPkg else target.secondaryPkg
            val updated = RecentAppsPolicy.updateSplitPairAt(currentList, pairIndex, packageName, secondary)
            store.saveSplitPairs(updated)
        }
    }

    fun setSplitPairSecondary(pairIndex: Int, packageName: String) {
        viewModelScope.launch {
            val currentList = uiState.value.effectiveSplitPairs
            val target = currentList.getOrNull(pairIndex) ?: SplitAppPair(null, null)
            val primary = if (target.primaryPkg == packageName) target.secondaryPkg else target.primaryPkg
            val updated = RecentAppsPolicy.updateSplitPairAt(currentList, pairIndex, primary, packageName)
            store.saveSplitPairs(updated)
        }
    }

    fun swapSplitPairApps(pairIndex: Int) {
        viewModelScope.launch {
            val currentList = uiState.value.effectiveSplitPairs
            val target = currentList.getOrNull(pairIndex) ?: return@launch
            val updated = RecentAppsPolicy.updateSplitPairAt(
                currentList,
                pairIndex,
                target.secondaryPkg,
                target.primaryPkg
            )
            store.saveSplitPairs(updated)
        }
    }

    fun addSplitPairSlot() {
        viewModelScope.launch {
            val currentList = uiState.value.effectiveSplitPairs
            val installedPkgs = uiState.value.installedApps.map { it.packageName }
            val updated = RecentAppsPolicy.addSplitPairSlot(currentList, installedPkgs)
            store.saveSplitPairs(updated)
        }
    }

    fun removeSplitPairSlot(pairIndex: Int) {
        viewModelScope.launch {
            val currentList = uiState.value.effectiveSplitPairs
            if (currentList.size <= 1 || pairIndex !in currentList.indices) return@launch
            val updated = currentList.filterIndexed { idx, _ -> idx != pairIndex }
            store.saveSplitPairs(updated)
        }
    }

    fun testSplitPair(pairIndex: Int = 0): Boolean = NavServiceState.triggerSplitPair(pairIndex)
    fun testSpeakTimeNow(): Boolean = NavServiceState.triggerSpeakTimeNow()
    fun testFatigueReminder(): Boolean = NavServiceState.triggerTestFatigueReminder()

    fun setAutoHideByAppEnabled(enabled: Boolean) = update { it.copy(autoHideByAppEnabled = enabled) }

    fun toggleAutoHideApp(packageName: String) {
        viewModelScope.launch {
            val current = uiState.value.autoHidePackages
            val next = if (packageName in current) {
                current.filterNot { it == packageName }
            } else {
                (current + packageName).distinct()
            }
            store.saveAutoHideApps(next)
        }
    }

    fun removeAutoHideApp(packageName: String) {
        viewModelScope.launch {
            val current = uiState.value.autoHidePackages
            store.saveAutoHideApps(current.filterNot { it == packageName })
        }
    }

    fun setAutoLaunchPairOnBoot(enabled: Boolean) = update { it.copy(autoLaunchPairOnBoot = enabled) }
    fun setBootLaunchDelaySec(sec: Int) = update { it.copy(bootLaunchDelaySec = sec) }
    fun setDrivingFatigueReminderEnabled(enabled: Boolean) =
        update { it.copy(drivingFatigueReminderEnabled = enabled) }
    fun setDrivingFatigueMinutes(minutes: Int) =
        update { it.copy(drivingFatigueMinutes = minutes) }
    fun setWelcomeAudioEnabled(enabled: Boolean) =
        update { it.copy(welcomeAudioEnabled = enabled) }
    fun setWelcomeAudioDelaySec(sec: Int) =
        update { it.copy(welcomeAudioDelaySec = sec) }
    fun testWelcomeAudioNow() {
        val playedByService = NavServiceState.triggerPlayWelcomeAudioNow()
        if (!playedByService) {
            vn.connectopen.nav.service.WelcomeAudioPlayer.play(getApplication())
        }
    }

    suspend fun exportBackupJson(): String = NavBackupCodec.exportToJson(store.exportBackupBundle())

    suspend fun importBackupJson(rawJson: String): Boolean {
        val bundle = NavBackupCodec.importFromJson(rawJson) ?: return false
        store.applyBackupBundle(bundle)
        return true
    }

    fun setVisibilityMode(mode: NavVisibilityMode) = update { it.copy(visibilityMode = mode, isCollapsed = false) }
    fun setAutoHideDelaySec(sec: Int) = update { it.copy(autoHideDelaySec = sec) }
    fun setAutoDodgeKeyboard(dodge: Boolean) = update { it.copy(autoDodgeKeyboard = dodge) }
    fun setDoubleTapRecentsSwitch(enabled: Boolean) = update { it.copy(doubleTapRecentsSwitch = enabled) }
    fun setHomeLongPressAction(action: NavHomeLongPressAction) = update { it.copy(homeLongPressAction = action) }
    fun setThicknessDp(dp: Int) = update { it.copy(barThicknessDp = dp) }
    fun setIconSizeDp(dp: Int) = update { it.copy(iconSizeDp = dp) }
    fun setOpacityPercent(percent: Int) = update {
        val nextTheme = if (percent <= 0) {
            NavThemeMode.TRANSPARENT
        } else if (it.themeMode == NavThemeMode.TRANSPARENT) {
            NavThemeMode.DARK_COCKPIT
        } else {
            it.themeMode
        }
        it.copy(bgOpacityPercent = percent, themeMode = nextTheme)
    }
    fun setSpacingDp(dp: Int) = update { it.copy(buttonSpacingDp = dp) }
    fun setShowCollapseButton(show: Boolean) = update { it.copy(showCollapseButton = show, isCollapsed = false) }
    fun setCollapsed(collapsed: Boolean) = update { it.copy(isCollapsed = collapsed) }
    fun setHapticEnabled(enabled: Boolean) = update { it.copy(hapticEnabled = enabled) }

    fun resetDefaults() {
        viewModelScope.launch { store.resetDefaults() }
    }

    fun testAction(action: NavAction): Boolean = NavServiceState.triggerAction(action)

    private fun update(transform: (NavSettings) -> NavSettings) {
        viewModelScope.launch { store.update(transform) }
    }
}
