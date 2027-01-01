package vn.connectopen.nav.ui

import android.os.SystemClock
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.core.graphics.drawable.toBitmap
import vn.connectopen.nav.BuildConfig
import vn.connectopen.nav.R
import vn.connectopen.nav.data.AccurateClockSync
import vn.connectopen.nav.data.AppReleaseUpdate
import vn.connectopen.nav.data.ClockCyclePolicy
import vn.connectopen.nav.data.ClockPosition
import vn.connectopen.nav.data.ClockTimeZoneMode
import vn.connectopen.nav.data.HolidayCalendarPolicy
import vn.connectopen.nav.data.NavAction
import vn.connectopen.nav.data.NavAllAppsBehavior
import vn.connectopen.nav.data.NavBarAlignment
import vn.connectopen.nav.data.NavBarStyle
import vn.connectopen.nav.data.NavButtonOrder
import vn.connectopen.nav.data.NavDockEdge
import vn.connectopen.nav.data.NavHomeLongPressAction
import vn.connectopen.nav.data.NavIconPack
import vn.connectopen.nav.data.NavKeyLayoutMode
import vn.connectopen.nav.data.NavQuickAppsMode
import vn.connectopen.nav.data.NavSettings
import vn.connectopen.nav.data.NavSplitPairShortcutPosition
import vn.connectopen.nav.data.NavThemeMode
import vn.connectopen.nav.data.NavVisibilityMode
import vn.connectopen.nav.data.SplitAppPair
import vn.connectopen.nav.data.TimeAnchor
import vn.connectopen.nav.data.TopBannerMode
import vn.connectopen.nav.data.TopBannerSlotType
import vn.connectopen.nav.service.NavGlyphView
import vn.connectopen.nav.ui.theme.LocalApplePalette
import java.util.Locale
import kotlin.math.roundToInt

private enum class AppleSettingsTab {
    APPEARANCE,
    BUTTONS,
    CLOCK_ROAD,
    SYSTEM
}

@Composable
fun NavDashboardScreen(
    state: NavDashboardUiState,
    isDarkTheme: Boolean,
    onToggleDarkTheme: () -> Unit,
    onOpenAccessibility: () -> Unit,
    onOpenAppInfo: () -> Unit,
    onOpenCarLauncher: () -> Unit,
    onSetDefaultHome: () -> Unit,
    onRequestBatteryIgnore: () -> Unit,
    onToggleBarEnabled: (Boolean) -> Unit,
    onExpandNow: () -> Unit,
    onSelectDockEdge: (NavDockEdge) -> Unit,
    onSelectBarAlignment: (NavBarAlignment) -> Unit,
    onSelectBarStyle: (NavBarStyle) -> Unit,
    onSelectThemeMode: (NavThemeMode) -> Unit,
    onSelectVisibilityMode: (NavVisibilityMode) -> Unit,
    onAutoHideDelayChange: (Int) -> Unit,
    onToggleAutoDodgeKeyboard: (Boolean) -> Unit,
    onSelectKeyLayoutMode: (NavKeyLayoutMode) -> Unit,
    onSelectButtonOrder: (NavButtonOrder) -> Unit,
    onToggleAllApps: (Boolean) -> Unit,
    onSelectAllAppsBehavior: (NavAllAppsBehavior) -> Unit,
    onToggleLauncherAutoFilter: (Boolean) -> Unit,
    onSelectLauncherWallpaperMode: (vn.connectopen.nav.data.WallpaperMode) -> Unit,
    onToggleClock: (Boolean) -> Unit,
    onSelectClockPosition: (ClockPosition) -> Unit,
    onToggle24HourFormat: (Boolean) -> Unit,
    onToggleAutoSyncClock: (Boolean) -> Unit,
    onSelectClockTimeZoneMode: (ClockTimeZoneMode) -> Unit,
    onSyncClockNow: () -> Unit,
    onSelectTopBannerMode: (TopBannerMode) -> Unit,
    onClockFlipIntervalChange: (Int) -> Unit,
    onToggleHalfHourVoice: (Boolean) -> Unit,
    onRequestRoadLocation: () -> Unit,
    onRefreshRoadNow: () -> Unit,
    onTestSpeakTimeNow: () -> Unit,
    onToggleDrivingFatigue: (Boolean) -> Unit,
    onSelectDrivingFatigueMinutes: (Int) -> Unit,
    onTestFatigueReminder: () -> Unit,
    onToggleWelcomeAudio: (Boolean) -> Unit,
    onSelectWelcomeAudioDelaySec: (Int) -> Unit,
    onTestWelcomeAudio: () -> Unit,
    onSelectIconPack: (NavIconPack) -> Unit,
    onToggleColoredIcons: (Boolean) -> Unit,
    onToggleDockBounce: (Boolean) -> Unit,
    onToggleConnectivityShortcuts: (Boolean) -> Unit,
    onToggleWifiOfflineReminder: (Boolean) -> Unit,
    onSelectQuickAppsMode: (NavQuickAppsMode) -> Unit,
    onSelectRecentCount: (Int) -> Unit,
    onPickPinnedApp: (Int, String) -> Unit,
    onRemovePinnedApp: (String) -> Unit,
    onMovePinnedApp: (Int, Int) -> Unit,
    onToggleSplitPairEnabled: (Boolean) -> Unit,
    onSelectSplitPairPos: (NavSplitPairShortcutPosition) -> Unit,
    onSelectSplitRatioMode: (vn.connectopen.nav.data.NavSplitRatioMode) -> Unit,
    onPickSplitPairPrimary: (Int, String) -> Unit,
    onPickSplitPairSecondary: (Int, String) -> Unit,
    onSwapSplitPair: (Int) -> Unit,
    onAddSplitPair: () -> Unit,
    onRemoveSplitPair: (Int) -> Unit,
    onTestSplitPair: (Int) -> Unit,
    onToggleAutoLaunchBoot: (Boolean) -> Unit,
    onBootLaunchDelayChange: (Int) -> Unit,
    onToggleAutoHideByApp: (Boolean) -> Unit,
    onToggleAutoHidePackage: (String) -> Unit,
    onRemoveAutoHidePackage: (String) -> Unit,
    onExportBackup: () -> Unit,
    onImportBackup: () -> Unit,
    onToggleDoubleTapRecents: (Boolean) -> Unit,
    onSelectHomeLongPress: (NavHomeLongPressAction) -> Unit,
    onThicknessChange: (Int) -> Unit,
    onIconSizeChange: (Int) -> Unit,
    onSpacingChange: (Int) -> Unit,
    onOpacityChange: (Int) -> Unit,
    onToggleCollapseButton: (Boolean) -> Unit,
    onToggleHaptic: (Boolean) -> Unit,
    onTestAction: (NavAction) -> Unit,
    onResetDefaults: () -> Unit,
    onAuthorUpdateButton: () -> Unit,
    onDismissUpdateDialog: () -> Unit,
    onLaunchUpdateUrl: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalApplePalette.current
    val cfg = LocalConfiguration.current
    val isWideCockpit = cfg.screenWidthDp >= 720
    var activeTab by rememberSaveable { mutableStateOf(AppleSettingsTab.APPEARANCE) }
    var pickerSlotIndex by remember { mutableStateOf<Int?>(null) }
    var splitPickerTarget by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    var autoHidePickerOpen by remember { mutableStateOf(false) }

    if (state.showUpdateDialog && state.availableUpdate != null) {
        ConnectUpdateDialog(
            update = state.availableUpdate,
            onUpdateClick = {
                onDismissUpdateDialog()
                onLaunchUpdateUrl(state.availableUpdate.downloadUrl)
            },
            onLaterClick = onDismissUpdateDialog
        )
    }

    pickerSlotIndex?.let { slotIdx ->
        PinnedAppPickerDialog(
            title = stringResource(R.string.picker_pinned_title),
            installedApps = state.installedApps,
            highlightedPackages = state.effectivePinnedPackages,
            onPick = { pkg ->
                onPickPinnedApp(slotIdx, pkg)
                pickerSlotIndex = null
            },
            onDismiss = { pickerSlotIndex = null }
        )
    }

    splitPickerTarget?.let { (pairIdx, role) ->
        val currentPair = state.effectiveSplitPairs.getOrNull(pairIdx)
        PinnedAppPickerDialog(
            title = stringResource(
                if (role == 0) R.string.picker_split_primary_title
                else R.string.picker_split_secondary_title
            ),
            installedApps = state.installedApps,
            highlightedPackages = listOfNotNull(currentPair?.primaryPkg, currentPair?.secondaryPkg),
            onPick = { pkg ->
                if (role == 0) onPickSplitPairPrimary(pairIdx, pkg)
                else onPickSplitPairSecondary(pairIdx, pkg)
                splitPickerTarget = null
            },
            onDismiss = { splitPickerTarget = null }
        )
    }

    if (autoHidePickerOpen) {
        PinnedAppPickerDialog(
            title = stringResource(R.string.picker_auto_hide_title),
            installedApps = state.installedApps,
            highlightedPackages = state.autoHidePackages,
            onPick = { pkg -> onToggleAutoHidePackage(pkg) },
            onDismiss = { autoHidePickerOpen = false }
        )
    }

    if (isWideCockpit) {
        Row(
            modifier = modifier
                .fillMaxSize()
                .background(palette.bgGrouped)
        ) {
            // Left Apple Sidebar
            Column(
                modifier = Modifier
                    .weight(0.37f)
                    .fillMaxHeight()
                    .background(palette.bgSidebar)
                    .padding(horizontal = 14.dp, vertical = 14.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                AppleSettingsHeader(
                    state = state,
                    isDarkTheme = isDarkTheme,
                    onToggleDarkTheme = onToggleDarkTheme
                )
                AppleActivationCard(
                    state = state,
                    onOpenAccessibility = onOpenAccessibility,
                    onOpenAppInfo = onOpenAppInfo,
                    onToggleBarEnabled = onToggleBarEnabled,
                    onExpandNow = onExpandNow
                )
                AppleSidebarNavigation(
                    state = state,
                    activeTab = activeTab,
                    onSelectTab = { activeTab = it }
                )
                Spacer(Modifier.weight(1f, fill = false))
                AuthorFooterCard(
                    state = state,
                    onUpdateButtonClick = onAuthorUpdateButton
                )
            }

            // Thin Apple Vertical Hairline
            Box(
                modifier = Modifier
                    .width(0.5.dp)
                    .fillMaxHeight()
                    .background(palette.separator)
            )

            // Right Detail Pane: Pinned Preview + Active Inset Grouped Lists
            Column(
                modifier = Modifier
                    .weight(0.63f)
                    .fillMaxHeight()
                    .background(palette.bgGrouped)
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                LivePreviewCard(
                    state = state,
                    onTestAction = onTestAction
                )
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ActiveTabDetailPane(
                        tab = activeTab,
                        state = state,
                        onOpenAccessibility = onOpenAccessibility,
                        onOpenCarLauncher = onOpenCarLauncher,
                        onSetDefaultHome = onSetDefaultHome,
                        onRequestBatteryIgnore = onRequestBatteryIgnore,
                        onSelectDockEdge = onSelectDockEdge,
                        onSelectBarAlignment = onSelectBarAlignment,
                        onSelectBarStyle = onSelectBarStyle,
                        onSelectThemeMode = onSelectThemeMode,
                        onThicknessChange = onThicknessChange,
                        onIconSizeChange = onIconSizeChange,
                        onSpacingChange = onSpacingChange,
                        onOpacityChange = onOpacityChange,
                        onSelectKeyLayoutMode = onSelectKeyLayoutMode,
                        onSelectButtonOrder = onSelectButtonOrder,
                        onToggleAllApps = onToggleAllApps,
                        onSelectAllAppsBehavior = onSelectAllAppsBehavior,
                        onToggleLauncherAutoFilter = onToggleLauncherAutoFilter,
                        onSelectLauncherWallpaperMode = onSelectLauncherWallpaperMode,
                        onSelectIconPack = onSelectIconPack,
                        onToggleColoredIcons = onToggleColoredIcons,
                        onToggleDockBounce = onToggleDockBounce,
                        onToggleConnectivityShortcuts = onToggleConnectivityShortcuts,
                        onToggleWifiOfflineReminder = onToggleWifiOfflineReminder,
                        onSelectQuickAppsMode = onSelectQuickAppsMode,
                        onSelectRecentCount = onSelectRecentCount,
                        onOpenSlotPicker = { pickerSlotIndex = it },
                        onRemovePinnedApp = onRemovePinnedApp,
                        onMovePinnedApp = onMovePinnedApp,
                        onToggleSplitPairEnabled = onToggleSplitPairEnabled,
                        onSelectSplitPairPos = onSelectSplitPairPos,
                        onSelectSplitRatioMode = onSelectSplitRatioMode,
                        onOpenPrimaryPicker = { idx -> splitPickerTarget = idx to 0 },
                        onOpenSecondaryPicker = { idx -> splitPickerTarget = idx to 1 },
                        onSwapSplitPair = onSwapSplitPair,
                        onAddSplitPair = onAddSplitPair,
                        onRemoveSplitPair = onRemoveSplitPair,
                        onTestSplitPair = onTestSplitPair,
                        onToggleAutoLaunchBoot = onToggleAutoLaunchBoot,
                        onBootLaunchDelayChange = onBootLaunchDelayChange,
                        onToggleClock = onToggleClock,
                        onSelectClockPosition = onSelectClockPosition,
                        onToggle24HourFormat = onToggle24HourFormat,
                        onToggleAutoSyncClock = onToggleAutoSyncClock,
                        onSelectClockTimeZoneMode = onSelectClockTimeZoneMode,
                        onSyncClockNow = onSyncClockNow,
                        onSelectTopBannerMode = onSelectTopBannerMode,
                        onClockFlipIntervalChange = onClockFlipIntervalChange,
                        onRequestRoadLocation = onRequestRoadLocation,
                        onRefreshRoadNow = onRefreshRoadNow,
                        onToggleHalfHourVoice = onToggleHalfHourVoice,
                        onTestSpeakTimeNow = onTestSpeakTimeNow,
                        onToggleDrivingFatigue = onToggleDrivingFatigue,
                        onSelectDrivingFatigueMinutes = onSelectDrivingFatigueMinutes,
                        onTestFatigueReminder = onTestFatigueReminder,
                        onToggleWelcomeAudio = onToggleWelcomeAudio,
                        onSelectWelcomeAudioDelaySec = onSelectWelcomeAudioDelaySec,
                        onTestWelcomeAudio = onTestWelcomeAudio,
                        onSelectVisibilityMode = onSelectVisibilityMode,
                        onAutoHideDelayChange = onAutoHideDelayChange,
                        onToggleAutoDodgeKeyboard = onToggleAutoDodgeKeyboard,
                        onToggleAutoHideByApp = onToggleAutoHideByApp,
                        onOpenAutoHidePicker = { autoHidePickerOpen = true },
                        onRemoveAutoHidePackage = onRemoveAutoHidePackage,
                        onExportBackup = onExportBackup,
                        onImportBackup = onImportBackup,
                        onToggleDoubleTapRecents = onToggleDoubleTapRecents,
                        onSelectHomeLongPress = onSelectHomeLongPress,
                        onToggleCollapseButton = onToggleCollapseButton,
                        onToggleHaptic = onToggleHaptic,
                        onResetDefaults = onResetDefaults
                    )
                }
            }
        }
    } else {
        // Compact Phone Layout: Apple Header + Activation + Live Preview + Segmented Tabs + Detail
        Column(
            modifier = modifier
                .fillMaxSize()
                .background(palette.bgGrouped)
                .padding(horizontal = 14.dp, vertical = 12.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            AppleSettingsHeader(
                state = state,
                isDarkTheme = isDarkTheme,
                onToggleDarkTheme = onToggleDarkTheme
            )
            AppleActivationCard(
                state = state,
                onOpenAccessibility = onOpenAccessibility,
                onOpenAppInfo = onOpenAppInfo,
                onToggleBarEnabled = onToggleBarEnabled,
                onExpandNow = onExpandNow
            )
            LivePreviewCard(
                state = state,
                onTestAction = onTestAction
            )
            AppleSegmentedControl(
                options = listOf(
                    AppleSettingsTab.APPEARANCE to stringResource(R.string.tab_appearance),
                    AppleSettingsTab.BUTTONS to stringResource(R.string.tab_buttons),
                    AppleSettingsTab.CLOCK_ROAD to stringResource(R.string.tab_clock_road),
                    AppleSettingsTab.SYSTEM to stringResource(R.string.tab_system)
                ),
                selected = activeTab,
                onSelect = { activeTab = it },
                modifier = Modifier.fillMaxWidth()
            )
            ActiveTabDetailPane(
                tab = activeTab,
                state = state,
                onOpenAccessibility = onOpenAccessibility,
                onOpenCarLauncher = onOpenCarLauncher,
                onSetDefaultHome = onSetDefaultHome,
                onRequestBatteryIgnore = onRequestBatteryIgnore,
                onSelectDockEdge = onSelectDockEdge,
                onSelectBarAlignment = onSelectBarAlignment,
                onSelectBarStyle = onSelectBarStyle,
                onSelectThemeMode = onSelectThemeMode,
                onThicknessChange = onThicknessChange,
                onIconSizeChange = onIconSizeChange,
                onSpacingChange = onSpacingChange,
                onOpacityChange = onOpacityChange,
                onSelectKeyLayoutMode = onSelectKeyLayoutMode,
                onSelectButtonOrder = onSelectButtonOrder,
                onToggleAllApps = onToggleAllApps,
                onSelectAllAppsBehavior = onSelectAllAppsBehavior,
                onToggleLauncherAutoFilter = onToggleLauncherAutoFilter,
                onSelectLauncherWallpaperMode = onSelectLauncherWallpaperMode,
                onSelectIconPack = onSelectIconPack,
                onToggleColoredIcons = onToggleColoredIcons,
                onToggleDockBounce = onToggleDockBounce,
                onToggleConnectivityShortcuts = onToggleConnectivityShortcuts,
                onToggleWifiOfflineReminder = onToggleWifiOfflineReminder,
                onSelectQuickAppsMode = onSelectQuickAppsMode,
                onSelectRecentCount = onSelectRecentCount,
                onOpenSlotPicker = { pickerSlotIndex = it },
                onRemovePinnedApp = onRemovePinnedApp,
                onMovePinnedApp = onMovePinnedApp,
                onToggleSplitPairEnabled = onToggleSplitPairEnabled,
                onSelectSplitPairPos = onSelectSplitPairPos,
                onSelectSplitRatioMode = onSelectSplitRatioMode,
                onOpenPrimaryPicker = { idx -> splitPickerTarget = idx to 0 },
                onOpenSecondaryPicker = { idx -> splitPickerTarget = idx to 1 },
                onSwapSplitPair = onSwapSplitPair,
                onAddSplitPair = onAddSplitPair,
                onRemoveSplitPair = onRemoveSplitPair,
                onTestSplitPair = onTestSplitPair,
                onToggleAutoLaunchBoot = onToggleAutoLaunchBoot,
                onBootLaunchDelayChange = onBootLaunchDelayChange,
                onToggleClock = onToggleClock,
                onSelectClockPosition = onSelectClockPosition,
                onToggle24HourFormat = onToggle24HourFormat,
                onToggleAutoSyncClock = onToggleAutoSyncClock,
                onSelectClockTimeZoneMode = onSelectClockTimeZoneMode,
                onSyncClockNow = onSyncClockNow,
                onSelectTopBannerMode = onSelectTopBannerMode,
                onClockFlipIntervalChange = onClockFlipIntervalChange,
                onRequestRoadLocation = onRequestRoadLocation,
                onRefreshRoadNow = onRefreshRoadNow,
                onToggleHalfHourVoice = onToggleHalfHourVoice,
                onTestSpeakTimeNow = onTestSpeakTimeNow,
                onToggleDrivingFatigue = onToggleDrivingFatigue,
                onSelectDrivingFatigueMinutes = onSelectDrivingFatigueMinutes,
                onTestFatigueReminder = onTestFatigueReminder,
                onToggleWelcomeAudio = onToggleWelcomeAudio,
                onSelectWelcomeAudioDelaySec = onSelectWelcomeAudioDelaySec,
                onTestWelcomeAudio = onTestWelcomeAudio,
                onSelectVisibilityMode = onSelectVisibilityMode,
                onAutoHideDelayChange = onAutoHideDelayChange,
                onToggleAutoDodgeKeyboard = onToggleAutoDodgeKeyboard,
                onToggleAutoHideByApp = onToggleAutoHideByApp,
                onOpenAutoHidePicker = { autoHidePickerOpen = true },
                onRemoveAutoHidePackage = onRemoveAutoHidePackage,
                onExportBackup = onExportBackup,
                onImportBackup = onImportBackup,
                onToggleDoubleTapRecents = onToggleDoubleTapRecents,
                onSelectHomeLongPress = onSelectHomeLongPress,
                onToggleCollapseButton = onToggleCollapseButton,
                onToggleHaptic = onToggleHaptic,
                onResetDefaults = onResetDefaults
            )
            AuthorFooterCard(
                state = state,
                onUpdateButtonClick = onAuthorUpdateButton
            )
        }
    }
}

@Composable
private fun AppleSettingsHeader(
    state: NavDashboardUiState,
    isDarkTheme: Boolean,
    onToggleDarkTheme: () -> Unit
) {
    val palette = LocalApplePalette.current
    val active = state.isNavBarReady && state.settings.barEnabled
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.settings_title),
                color = palette.textPrimary,
                fontSize = 21.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.4).sp,
                maxLines = 1
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(if (active) palette.systemGreen else palette.systemAmber)
                )
                Text(
                    text = stringResource(R.string.settings_subtitle),
                    color = palette.textSecondary,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Surface(
            modifier = Modifier
                .clip(CircleShape)
                .clickable(onClick = onToggleDarkTheme),
            shape = CircleShape,
            color = palette.segmentTrack
        ) {
            Text(
                text = stringResource(if (isDarkTheme) R.string.theme_apple_dark else R.string.theme_apple_light),
                color = palette.accentBlue,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp)
            )
        }
    }
}

@Composable
private fun AppleActivationCard(
    state: NavDashboardUiState,
    onOpenAccessibility: () -> Unit,
    onOpenAppInfo: () -> Unit,
    onToggleBarEnabled: (Boolean) -> Unit,
    onExpandNow: () -> Unit
) {
    val palette = LocalApplePalette.current
    val isReady = state.isNavBarReady
    AppleInsetCard {
        if (!isReady) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.WarningAmber,
                        contentDescription = null,
                        tint = palette.systemAmber,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = stringResource(R.string.status_inactive),
                        color = palette.textPrimary,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Text(
                    text = stringResource(R.string.status_hint_inactive),
                    color = palette.textSecondary,
                    fontSize = 12.sp,
                    lineHeight = 16.sp
                )
                Text(
                    text = stringResource(R.string.status_hint_restricted),
                    color = palette.accentBlue,
                    fontSize = 11.5.sp,
                    lineHeight = 15.sp
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = onOpenAccessibility,
                        modifier = Modifier
                            .weight(1f)
                            .height(42.dp),
                        shape = RoundedCornerShape(11.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = palette.accentBlue)
                    ) {
                        Text(
                            text = stringResource(R.string.btn_open_accessibility),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    OutlinedButton(
                        onClick = onOpenAppInfo,
                        modifier = Modifier.height(42.dp),
                        shape = RoundedCornerShape(11.dp),
                        border = BorderStroke(0.5.dp, palette.separator)
                    ) {
                        Text(
                            text = stringResource(R.string.btn_app_info),
                            color = palette.textPrimary,
                            fontSize = 12.5.sp
                        )
                    }
                }
            }
        } else {
            AppleSwitchRow(
                title = stringResource(R.string.label_show_bar),
                subtitle = stringResource(
                    if (state.settings.barEnabled) R.string.status_active else R.string.status_paused_bar
                ),
                checked = state.settings.barEnabled,
                onCheckedChange = onToggleBarEnabled
            )
            if (state.settings.isCollapsed && state.settings.barEnabled) {
                AppleRowDivider()
                AppleActionRow(
                    title = stringResource(R.string.label_collapsed_now),
                    valueLabel = stringResource(R.string.btn_expand_now),
                    onClick = onExpandNow
                )
            }
        }
        state.serviceError?.let { err ->
            AppleRowDivider()
            Text(
                text = err,
                color = palette.systemAmber,
                fontSize = 11.5.sp,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
            )
        }
    }
}

@Composable
private fun AppleSidebarNavigation(
    state: NavDashboardUiState,
    activeTab: AppleSettingsTab,
    onSelectTab: (AppleSettingsTab) -> Unit
) {
    val palette = LocalApplePalette.current
    val settings = state.settings
    val topSummary = when (settings.topBannerMode) {
        TopBannerMode.SMART_AUTO -> stringResource(R.string.top_banner_smart_auto).substringBefore(" (")
        TopBannerMode.ROAD_ONLY -> stringResource(R.string.top_banner_road_only)
        TopBannerMode.HOLIDAY_ONLY -> stringResource(R.string.top_banner_holiday_only)
        TopBannerMode.OFF -> "1 tầng"
    }
    val keysSummary = if (settings.keyLayoutMode == NavKeyLayoutMode.FOUR_KEYS) "4 phím" else "3 phím"
    val protectionSummary = stringResource(
        if (state.isIgnoringBatteryOptimizations) R.string.action_keep_alive_ok
        else R.string.action_keep_alive_allow
    )

    Column {
        AppleSectionHeader(stringResource(R.string.section_apple_customize))
        AppleInsetCard {
            AppleSidebarRow(
                title = stringResource(R.string.tab_appearance),
                summary = "${settings.barThicknessDp} dp",
                icon = Icons.Rounded.ViewAgenda,
                iconBg = palette.accentBlue,
                selected = activeTab == AppleSettingsTab.APPEARANCE,
                onClick = { onSelectTab(AppleSettingsTab.APPEARANCE) }
            )
            AppleRowDivider(insetStart = 50.dp)
            AppleSidebarRow(
                title = stringResource(R.string.tab_buttons),
                summary = keysSummary,
                icon = Icons.Rounded.Apps,
                iconBg = palette.systemIndigo,
                selected = activeTab == AppleSettingsTab.BUTTONS,
                onClick = { onSelectTab(AppleSettingsTab.BUTTONS) }
            )
            AppleRowDivider(insetStart = 50.dp)
            AppleSidebarRow(
                title = stringResource(R.string.tab_clock_road),
                summary = topSummary,
                icon = Icons.Rounded.Schedule,
                iconBg = palette.systemAmber,
                selected = activeTab == AppleSettingsTab.CLOCK_ROAD,
                onClick = { onSelectTab(AppleSettingsTab.CLOCK_ROAD) }
            )
            AppleRowDivider(insetStart = 50.dp)
            AppleSidebarRow(
                title = stringResource(R.string.tab_system),
                summary = protectionSummary,
                icon = Icons.Rounded.Shield,
                iconBg = palette.systemGreen,
                selected = activeTab == AppleSettingsTab.SYSTEM,
                onClick = { onSelectTab(AppleSettingsTab.SYSTEM) }
            )
        }
    }
}

@Composable
private fun ActiveTabDetailPane(
    tab: AppleSettingsTab,
    state: NavDashboardUiState,
    onOpenAccessibility: () -> Unit,
    onOpenCarLauncher: () -> Unit,
    onSetDefaultHome: () -> Unit,
    onRequestBatteryIgnore: () -> Unit,
    onSelectDockEdge: (NavDockEdge) -> Unit,
    onSelectBarAlignment: (NavBarAlignment) -> Unit,
    onSelectBarStyle: (NavBarStyle) -> Unit,
    onSelectThemeMode: (NavThemeMode) -> Unit,
    onThicknessChange: (Int) -> Unit,
    onIconSizeChange: (Int) -> Unit,
    onSpacingChange: (Int) -> Unit,
    onOpacityChange: (Int) -> Unit,
    onSelectKeyLayoutMode: (NavKeyLayoutMode) -> Unit,
    onSelectButtonOrder: (NavButtonOrder) -> Unit,
    onToggleAllApps: (Boolean) -> Unit,
    onSelectAllAppsBehavior: (NavAllAppsBehavior) -> Unit,
    onToggleLauncherAutoFilter: (Boolean) -> Unit,
    onSelectLauncherWallpaperMode: (vn.connectopen.nav.data.WallpaperMode) -> Unit,
    onSelectIconPack: (NavIconPack) -> Unit,
    onToggleColoredIcons: (Boolean) -> Unit,
    onToggleDockBounce: (Boolean) -> Unit,
    onToggleConnectivityShortcuts: (Boolean) -> Unit,
    onToggleWifiOfflineReminder: (Boolean) -> Unit,
    onSelectQuickAppsMode: (NavQuickAppsMode) -> Unit,
    onSelectRecentCount: (Int) -> Unit,
    onOpenSlotPicker: (Int) -> Unit,
    onRemovePinnedApp: (String) -> Unit,
    onMovePinnedApp: (Int, Int) -> Unit,
    onToggleSplitPairEnabled: (Boolean) -> Unit,
    onSelectSplitPairPos: (NavSplitPairShortcutPosition) -> Unit,
    onSelectSplitRatioMode: (vn.connectopen.nav.data.NavSplitRatioMode) -> Unit,
    onOpenPrimaryPicker: (Int) -> Unit,
    onOpenSecondaryPicker: (Int) -> Unit,
    onSwapSplitPair: (Int) -> Unit,
    onAddSplitPair: () -> Unit,
    onRemoveSplitPair: (Int) -> Unit,
    onTestSplitPair: (Int) -> Unit,
    onToggleAutoLaunchBoot: (Boolean) -> Unit,
    onBootLaunchDelayChange: (Int) -> Unit,
    onToggleClock: (Boolean) -> Unit,
    onSelectClockPosition: (ClockPosition) -> Unit,
    onToggle24HourFormat: (Boolean) -> Unit,
    onToggleAutoSyncClock: (Boolean) -> Unit,
    onSelectClockTimeZoneMode: (ClockTimeZoneMode) -> Unit,
    onSyncClockNow: () -> Unit,
    onSelectTopBannerMode: (TopBannerMode) -> Unit,
    onClockFlipIntervalChange: (Int) -> Unit,
    onRequestRoadLocation: () -> Unit,
    onRefreshRoadNow: () -> Unit,
    onToggleHalfHourVoice: (Boolean) -> Unit,
    onTestSpeakTimeNow: () -> Unit,
    onToggleDrivingFatigue: (Boolean) -> Unit,
    onSelectDrivingFatigueMinutes: (Int) -> Unit,
    onTestFatigueReminder: () -> Unit,
    onToggleWelcomeAudio: (Boolean) -> Unit,
    onSelectWelcomeAudioDelaySec: (Int) -> Unit,
    onTestWelcomeAudio: () -> Unit,
    onSelectVisibilityMode: (NavVisibilityMode) -> Unit,
    onAutoHideDelayChange: (Int) -> Unit,
    onToggleAutoDodgeKeyboard: (Boolean) -> Unit,
    onToggleAutoHideByApp: (Boolean) -> Unit,
    onOpenAutoHidePicker: () -> Unit,
    onRemoveAutoHidePackage: (String) -> Unit,
    onExportBackup: () -> Unit,
    onImportBackup: () -> Unit,
    onToggleDoubleTapRecents: (Boolean) -> Unit,
    onSelectHomeLongPress: (NavHomeLongPressAction) -> Unit,
    onToggleCollapseButton: (Boolean) -> Unit,
    onToggleHaptic: (Boolean) -> Unit,
    onResetDefaults: () -> Unit
) {
    val settings = state.settings
    when (tab) {
        AppleSettingsTab.APPEARANCE -> AppearanceTabContent(
            settings = settings,
            isDefaultHomeLauncher = state.isDefaultHomeLauncher,
            onOpenCarLauncher = onOpenCarLauncher,
            onSetDefaultHome = onSetDefaultHome,
            onToggleLauncherAutoFilter = onToggleLauncherAutoFilter,
            onSelectLauncherWallpaperMode = onSelectLauncherWallpaperMode,
            onSelectDockEdge = onSelectDockEdge,
            onSelectBarAlignment = onSelectBarAlignment,
            onSelectBarStyle = onSelectBarStyle,
            onSelectThemeMode = onSelectThemeMode,
            onThicknessChange = onThicknessChange,
            onIconSizeChange = onIconSizeChange,
            onSpacingChange = onSpacingChange,
            onOpacityChange = onOpacityChange
        )
        AppleSettingsTab.BUTTONS -> ButtonsAndAppsTabContent(
            state = state,
            onSelectKeyLayoutMode = onSelectKeyLayoutMode,
            onSelectButtonOrder = onSelectButtonOrder,
            onToggleAllApps = onToggleAllApps,
            onSelectAllAppsBehavior = onSelectAllAppsBehavior,
            onSelectIconPack = onSelectIconPack,
            onToggleColoredIcons = onToggleColoredIcons,
            onToggleDockBounce = onToggleDockBounce,
            onToggleConnectivityShortcuts = onToggleConnectivityShortcuts,
            onToggleWifiOfflineReminder = onToggleWifiOfflineReminder,
            onSelectQuickAppsMode = onSelectQuickAppsMode,
            onSelectRecentCount = onSelectRecentCount,
            onOpenSlotPicker = onOpenSlotPicker,
            onRemovePinnedApp = onRemovePinnedApp,
            onMovePinnedApp = onMovePinnedApp,
            onToggleSplitPairEnabled = onToggleSplitPairEnabled,
            onSelectSplitPairPos = onSelectSplitPairPos,
            onSelectSplitRatioMode = onSelectSplitRatioMode,
            onOpenPrimaryPicker = onOpenPrimaryPicker,
            onOpenSecondaryPicker = onOpenSecondaryPicker,
            onSwapSplitPair = onSwapSplitPair,
            onAddSplitPair = onAddSplitPair,
            onRemoveSplitPair = onRemoveSplitPair,
            onTestSplitPair = onTestSplitPair,
            onToggleAutoLaunchBoot = onToggleAutoLaunchBoot,
            onBootLaunchDelayChange = onBootLaunchDelayChange
        )
        AppleSettingsTab.CLOCK_ROAD -> ClockRoadTabContent(
            state = state,
            onToggleClock = onToggleClock,
            onSelectClockPosition = onSelectClockPosition,
            onToggle24HourFormat = onToggle24HourFormat,
            onToggleAutoSyncClock = onToggleAutoSyncClock,
            onSelectClockTimeZoneMode = onSelectClockTimeZoneMode,
            onSyncClockNow = onSyncClockNow,
            onSelectTopBannerMode = onSelectTopBannerMode,
            onClockFlipIntervalChange = onClockFlipIntervalChange,
            onRequestRoadLocation = onRequestRoadLocation,
            onRefreshRoadNow = onRefreshRoadNow,
            onToggleHalfHourVoice = onToggleHalfHourVoice,
            onTestSpeakTimeNow = onTestSpeakTimeNow,
            onToggleDrivingFatigue = onToggleDrivingFatigue,
            onSelectDrivingFatigueMinutes = onSelectDrivingFatigueMinutes,
            onTestFatigueReminder = onTestFatigueReminder,
            onToggleWelcomeAudio = onToggleWelcomeAudio,
            onSelectWelcomeAudioDelaySec = onSelectWelcomeAudioDelaySec,
            onTestWelcomeAudio = onTestWelcomeAudio
        )
        AppleSettingsTab.SYSTEM -> SystemAndSafetyTabContent(
            state = state,
            onOpenAccessibility = onOpenAccessibility,
            onRequestBatteryIgnore = onRequestBatteryIgnore,
            onSelectVisibilityMode = onSelectVisibilityMode,
            onAutoHideDelayChange = onAutoHideDelayChange,
            onToggleAutoDodgeKeyboard = onToggleAutoDodgeKeyboard,
            onToggleAutoHideByApp = onToggleAutoHideByApp,
            onOpenAutoHidePicker = onOpenAutoHidePicker,
            onRemoveAutoHidePackage = onRemoveAutoHidePackage,
            onExportBackup = onExportBackup,
            onImportBackup = onImportBackup,
            onToggleDoubleTapRecents = onToggleDoubleTapRecents,
            onSelectHomeLongPress = onSelectHomeLongPress,
            onToggleCollapseButton = onToggleCollapseButton,
            onToggleHaptic = onToggleHaptic,
            onResetDefaults = onResetDefaults
        )
    }
}

@Composable
private fun AppearanceTabContent(
    settings: NavSettings,
    isDefaultHomeLauncher: Boolean,
    onOpenCarLauncher: () -> Unit,
    onSetDefaultHome: () -> Unit,
    onToggleLauncherAutoFilter: (Boolean) -> Unit,
    onSelectLauncherWallpaperMode: (vn.connectopen.nav.data.WallpaperMode) -> Unit,
    onSelectDockEdge: (NavDockEdge) -> Unit,
    onSelectBarAlignment: (NavBarAlignment) -> Unit,
    onSelectBarStyle: (NavBarStyle) -> Unit,
    onSelectThemeMode: (NavThemeMode) -> Unit,
    onThicknessChange: (Int) -> Unit,
    onIconSizeChange: (Int) -> Unit,
    onSpacingChange: (Int) -> Unit,
    onOpacityChange: (Int) -> Unit
) {
    val palette = LocalApplePalette.current
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Column {
            AppleSectionHeader(stringResource(R.string.section_car_launcher))
            AppleInsetCard {
                AppleActionRow(
                    title = stringResource(
                        if (isDefaultHomeLauncher) R.string.launcher_status_default
                        else R.string.launcher_status_not_default
                    ),
                    valueLabel = stringResource(
                        if (isDefaultHomeLauncher) R.string.action_keep_alive_ok
                        else R.string.action_set_default_home
                    ),
                    valueColor = if (isDefaultHomeLauncher) palette.systemGreen else palette.accentBlue,
                    onClick = onSetDefaultHome
                )
                AppleRowDivider()
                AppleActionRow(
                    title = stringResource(R.string.btn_open_car_launcher),
                    valueLabel = stringResource(R.string.action_open_now),
                    valueColor = palette.accentBlue,
                    onClick = onOpenCarLauncher
                )
                AppleRowDivider()
                AppleSwitchRow(
                    title = stringResource(R.string.toggle_launcher_auto_filter),
                    subtitle = stringResource(R.string.hint_launcher_auto_filter),
                    checked = settings.launcherAutoFilterCarApps,
                    onCheckedChange = onToggleLauncherAutoFilter
                )
                AppleRowDivider()
                AppleSegmentedRow(
                    title = stringResource(R.string.label_launcher_wallpaper_set),
                    options = listOf(
                        vn.connectopen.nav.data.WallpaperMode.DYNAMIC_XL7 to stringResource(R.string.wp_chip_xl7),
                        vn.connectopen.nav.data.WallpaperMode.DYNAMIC_UNIVERSAL to stringResource(R.string.wp_chip_universal),
                        vn.connectopen.nav.data.WallpaperMode.SYSTEM_WALLPAPER to stringResource(R.string.wp_chip_system)
                    ),
                    selected = if (settings.launcherWallpaperMode == vn.connectopen.nav.data.WallpaperMode.CUSTOM_IMAGE) {
                        vn.connectopen.nav.data.WallpaperMode.DYNAMIC_UNIVERSAL
                    } else {
                        settings.launcherWallpaperMode
                    },
                    onSelect = onSelectLauncherWallpaperMode
                )
            }
        }
        Column {
            AppleSectionHeader(stringResource(R.string.section_apple_bar_shape))
            AppleInsetCard {
                AppleSegmentedRow(
                    title = stringResource(R.string.label_dock_edge),
                    options = listOf(
                        NavDockEdge.BOTTOM to stringResource(R.string.edge_bottom),
                        NavDockEdge.LEFT to stringResource(R.string.edge_left),
                        NavDockEdge.RIGHT to stringResource(R.string.edge_right),
                        NavDockEdge.FLOATING to stringResource(R.string.edge_floating)
                    ),
                    selected = settings.dockEdge,
                    onSelect = onSelectDockEdge
                )
                if (settings.isVerticalBar()) {
                    AppleRowDivider()
                    Text(
                        text = stringResource(R.string.note_vertical_edge_adaptive),
                        color = palette.accentBlue,
                        fontSize = 11.5.sp,
                        lineHeight = 15.sp,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                    )
                }
                AppleRowDivider()
                if (settings.dockEdge == NavDockEdge.FLOATING) {
                    Text(
                        text = stringResource(R.string.hint_floating_drag),
                        color = palette.accentBlue,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                    )
                } else {
                    AppleSegmentedRow(
                        title = stringResource(R.string.label_bar_alignment),
                        options = listOf(
                            NavBarAlignment.LEFT_CORNER to stringResource(R.string.align_left_corner),
                            NavBarAlignment.CENTER to stringResource(R.string.align_center),
                            NavBarAlignment.RIGHT_CORNER to stringResource(R.string.align_right_corner)
                        ),
                        selected = settings.barAlignment,
                        onSelect = onSelectBarAlignment
                    )
                }
                AppleRowDivider()
                AppleSegmentedRow(
                    title = stringResource(R.string.label_bar_style),
                    options = listOf(
                        NavBarStyle.FULL_STRIP to stringResource(R.string.style_full_strip),
                        NavBarStyle.CAPSULE_PILL to stringResource(R.string.style_capsule)
                    ),
                    selected = settings.barStyle,
                    onSelect = onSelectBarStyle
                )
                AppleRowDivider()
                AppleSegmentedRow(
                    title = stringResource(R.string.label_theme_mode),
                    options = listOf(
                        NavThemeMode.TRANSPARENT to stringResource(R.string.theme_transparent),
                        NavThemeMode.DARK_COCKPIT to stringResource(R.string.theme_dark),
                        NavThemeMode.LIGHT_DAY to stringResource(R.string.theme_light)
                    ),
                    selected = settings.themeMode,
                    onSelect = onSelectThemeMode
                )
            }
        }

        Column {
            AppleSectionHeader(stringResource(R.string.section_apple_size))
            AppleInsetCard {
                AppleSliderRow(
                    title = stringResource(R.string.slider_thickness, settings.barThicknessDp).substringBefore(':'),
                    valueText = "${settings.barThicknessDp} dp",
                    value = settings.barThicknessDp.toFloat(),
                    range = NavSettings.MIN_THICKNESS_DP.toFloat()..NavSettings.MAX_THICKNESS_DP.toFloat(),
                    onValueChange = { onThicknessChange(it.roundToInt()) }
                )
                AppleRowDivider()
                AppleSliderRow(
                    title = stringResource(R.string.slider_icon_size, settings.iconSizeDp).substringBefore(':'),
                    valueText = "${settings.iconSizeDp} dp",
                    value = settings.iconSizeDp.toFloat(),
                    range = NavSettings.MIN_ICON_SIZE_DP.toFloat()..NavSettings.MAX_ICON_SIZE_DP.toFloat(),
                    onValueChange = { onIconSizeChange(it.roundToInt()) }
                )
                AppleRowDivider()
                AppleSliderRow(
                    title = stringResource(R.string.slider_spacing, settings.buttonSpacingDp).substringBefore(':'),
                    valueText = "${settings.buttonSpacingDp} dp",
                    value = settings.buttonSpacingDp.toFloat(),
                    range = NavSettings.MIN_SPACING_DP.toFloat()..NavSettings.MAX_SPACING_DP.toFloat(),
                    onValueChange = { onSpacingChange(it.roundToInt()) }
                )
                if (settings.themeMode != NavThemeMode.TRANSPARENT) {
                    AppleRowDivider()
                    AppleSliderRow(
                        title = stringResource(R.string.slider_opacity, settings.bgOpacityPercent).substringBefore(':'),
                        valueText = "${settings.bgOpacityPercent}%",
                        value = settings.bgOpacityPercent.toFloat(),
                        range = NavSettings.MIN_OPACITY_PERCENT.toFloat()..NavSettings.MAX_OPACITY_PERCENT.toFloat(),
                        onValueChange = { onOpacityChange(it.roundToInt()) }
                    )
                }
            }
        }
    }
}

@Composable
private fun ButtonsAndAppsTabContent(
    state: NavDashboardUiState,
    onSelectKeyLayoutMode: (NavKeyLayoutMode) -> Unit,
    onSelectButtonOrder: (NavButtonOrder) -> Unit,
    onToggleAllApps: (Boolean) -> Unit,
    onSelectAllAppsBehavior: (NavAllAppsBehavior) -> Unit,
    onSelectIconPack: (NavIconPack) -> Unit,
    onToggleColoredIcons: (Boolean) -> Unit,
    onToggleDockBounce: (Boolean) -> Unit,
    onToggleConnectivityShortcuts: (Boolean) -> Unit,
    onToggleWifiOfflineReminder: (Boolean) -> Unit,
    onSelectQuickAppsMode: (NavQuickAppsMode) -> Unit,
    onSelectRecentCount: (Int) -> Unit,
    onOpenSlotPicker: (Int) -> Unit,
    onRemovePinnedApp: (String) -> Unit,
    onMovePinnedApp: (Int, Int) -> Unit,
    onToggleSplitPairEnabled: (Boolean) -> Unit,
    onSelectSplitPairPos: (NavSplitPairShortcutPosition) -> Unit,
    onSelectSplitRatioMode: (vn.connectopen.nav.data.NavSplitRatioMode) -> Unit,
    onOpenPrimaryPicker: (Int) -> Unit,
    onOpenSecondaryPicker: (Int) -> Unit,
    onSwapSplitPair: (Int) -> Unit,
    onAddSplitPair: () -> Unit,
    onRemoveSplitPair: (Int) -> Unit,
    onTestSplitPair: (Int) -> Unit,
    onToggleAutoLaunchBoot: (Boolean) -> Unit,
    onBootLaunchDelayChange: (Int) -> Unit
) {
    val palette = LocalApplePalette.current
    val settings = state.settings
    val appMap = remember(state.installedApps) { state.installedApps.associateBy { it.packageName } }
    val splitPairs = state.effectiveSplitPairs

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Column {
            AppleSectionHeader(stringResource(R.string.section_apple_nav_keys))
            AppleInsetCard {
                AppleSegmentedRow(
                    title = stringResource(R.string.label_key_layout),
                    options = listOf(
                        NavKeyLayoutMode.FOUR_KEYS to stringResource(R.string.keys_four_mode),
                        NavKeyLayoutMode.THREE_KEYS to stringResource(R.string.keys_three_mode)
                    ),
                    selected = settings.keyLayoutMode,
                    onSelect = onSelectKeyLayoutMode
                )
                AppleRowDivider()
                AppleSegmentedRow(
                    title = stringResource(R.string.label_button_order),
                    options = listOf(
                        NavButtonOrder.BACK_HOME_THIRD to stringResource(R.string.order_standard),
                        NavButtonOrder.THIRD_HOME_BACK to stringResource(R.string.order_reversed)
                    ),
                    selected = settings.buttonOrder,
                    onSelect = onSelectButtonOrder
                )
                AppleRowDivider()
                AppleSwitchRow(
                    title = stringResource(R.string.toggle_all_apps_button),
                    checked = settings.showAllAppsButton,
                    onCheckedChange = onToggleAllApps
                )
                if (settings.showAllAppsButton) {
                    val defaultLabelText = if (!state.defaultLauncherLabel.isNullOrBlank()) {
                        stringResource(R.string.all_apps_default_launcher, state.defaultLauncherLabel)
                    } else {
                        stringResource(R.string.all_apps_default_launcher_generic)
                    }
                    AppleRowDivider()
                    AppleSegmentedRow(
                        title = stringResource(R.string.label_all_apps_behavior),
                        options = listOf(
                            NavAllAppsBehavior.DEFAULT_LAUNCHER_FIRST to defaultLabelText,
                            NavAllAppsBehavior.NAV_CONNECT_GRID to stringResource(R.string.all_apps_nav_grid)
                        ),
                        selected = settings.allAppsBehavior,
                        onSelect = onSelectAllAppsBehavior
                    )
                }
                AppleRowDivider()
                AppleSegmentedRow(
                    title = stringResource(R.string.label_icon_pack),
                    options = listOf(
                        NavIconPack.AUTOMOTIVE_PRO to stringResource(R.string.pack_auto_pro),
                        NavIconPack.APPLE_FILLED to stringResource(R.string.pack_apple_filled),
                        NavIconPack.CYBER_HUD to stringResource(R.string.pack_cyber_hud),
                        NavIconPack.STEERING_KEYCAPS to stringResource(R.string.pack_keycaps)
                    ),
                    selected = settings.iconPack,
                    onSelect = onSelectIconPack
                )
                AppleRowDivider()
                AppleSwitchRow(
                    title = stringResource(R.string.toggle_colored_icons),
                    checked = settings.coloredIcons,
                    onCheckedChange = onToggleColoredIcons
                )
                AppleRowDivider()
                AppleSwitchRow(
                    title = stringResource(R.string.toggle_dock_bounce),
                    subtitle = stringResource(R.string.hint_dock_bounce),
                    checked = settings.dockBounceEnabled,
                    onCheckedChange = onToggleDockBounce
                )
                AppleRowDivider()
                AppleSwitchRow(
                    title = stringResource(R.string.toggle_connectivity_shortcuts),
                    subtitle = stringResource(R.string.hint_connectivity_shortcuts),
                    checked = settings.showConnectivityShortcuts,
                    onCheckedChange = onToggleConnectivityShortcuts
                )
                AppleRowDivider()
                AppleSwitchRow(
                    title = stringResource(R.string.toggle_wifi_offline_reminder),
                    subtitle = stringResource(R.string.hint_wifi_offline_reminder),
                    checked = settings.wifiOfflineReminderEnabled,
                    onCheckedChange = onToggleWifiOfflineReminder
                )
            }
        }

        Column {
            AppleSectionHeader(stringResource(R.string.section_apple_apps_split))
            AppleInsetCard {
                val quickModeIdx = when {
                    settings.recentAppsCount == 0 -> -1
                    settings.quickAppsMode == NavQuickAppsMode.PINNED -> 0
                    else -> 1
                }
                AppleSegmentedRow(
                    title = stringResource(R.string.label_quick_apps_mode),
                    options = listOf(
                        0 to stringResource(R.string.quick_mode_pinned),
                        1 to stringResource(R.string.quick_mode_recent),
                        -1 to stringResource(R.string.recent_count_off)
                    ),
                    selected = quickModeIdx,
                    onSelect = { choice ->
                        when (choice) {
                            0 -> onSelectQuickAppsMode(NavQuickAppsMode.PINNED)
                            1 -> onSelectQuickAppsMode(NavQuickAppsMode.RECENT)
                            else -> onSelectRecentCount(0)
                        }
                    }
                )
                if (settings.recentAppsCount > 0) {
                    AppleRowDivider()
                    AppleSegmentedRow(
                        title = stringResource(R.string.label_recent_apps_count),
                        options = listOf(
                            3 to stringResource(R.string.recent_count_3),
                            4 to stringResource(R.string.recent_count_4)
                        ),
                        selected = settings.recentAppsCount,
                        onSelect = onSelectRecentCount
                    )
                    if (settings.quickAppsMode == NavQuickAppsMode.PINNED) {
                        AppleRowDivider()
                        PinnedAppsSlotsEditor(
                            slotCount = settings.recentAppsCount,
                            installedApps = state.installedApps,
                            pinnedPackages = state.effectivePinnedPackages,
                            onOpenSlotPicker = onOpenSlotPicker,
                            onRemovePinnedApp = onRemovePinnedApp,
                            onMovePinnedApp = onMovePinnedApp
                        )
                    }
                }
                AppleRowDivider()
                AppleSwitchRow(
                    title = stringResource(R.string.section_split_pair),
                    subtitle = stringResource(R.string.split_pair_desc),
                    checked = settings.splitPairEnabled,
                    onCheckedChange = onToggleSplitPairEnabled
                )
                if (settings.splitPairEnabled) {
                    splitPairs.forEachIndexed { idx, pair ->
                        val primaryApp = pair.primaryPkg?.let { appMap[it] }
                        val secondaryApp = pair.secondaryPkg?.let { appMap[it] }
                        AppleRowDivider()
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = stringResource(R.string.split_pair_title_index, idx + 1),
                                    color = palette.textSecondary,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    if (state.isNavBarReady && pair.isComplete) {
                                        Text(
                                            text = stringResource(R.string.btn_test_split_short),
                                            color = palette.accentBlue,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(6.dp))
                                                .clickable { onTestSplitPair(idx) }
                                                .padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                    if (splitPairs.size > 1) {
                                        Text(
                                            text = stringResource(R.string.btn_remove_split_pair),
                                            color = palette.systemRed,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Medium,
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(6.dp))
                                                .clickable { onRemoveSplitPair(idx) }
                                                .padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                SplitSlotChip(
                                    slotTitle = stringResource(R.string.split_slot_left),
                                    app = primaryApp,
                                    modifier = Modifier.weight(1f),
                                    onClick = { onOpenPrimaryPicker(idx) }
                                )
                                IconButton(
                                    onClick = { onSwapSplitPair(idx) },
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(palette.segmentTrack)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.SwapHoriz,
                                        contentDescription = stringResource(R.string.cd_swap_split),
                                        tint = palette.accentBlue
                                    )
                                }
                                SplitSlotChip(
                                    slotTitle = stringResource(R.string.split_slot_right),
                                    app = secondaryApp,
                                    modifier = Modifier.weight(1f),
                                    onClick = { onOpenSecondaryPicker(idx) }
                                )
                            }
                        }
                    }
                    if (splitPairs.size < NavSettings.MAX_SPLIT_PAIRS) {
                        AppleRowDivider()
                        AppleActionRow(
                            title = stringResource(
                                R.string.btn_add_split_pair,
                                splitPairs.size,
                                NavSettings.MAX_SPLIT_PAIRS
                            ),
                            valueLabel = "+",
                            onClick = onAddSplitPair
                        )
                    }
                    AppleRowDivider()
                    AppleSegmentedRow(
                        title = stringResource(R.string.label_split_shortcut_pos),
                        options = listOf(
                            NavSplitPairShortcutPosition.NEAR_QUICK_APPS to stringResource(R.string.split_pos_near_apps),
                            NavSplitPairShortcutPosition.NEAR_NAV_KEYS to stringResource(R.string.split_pos_near_nav),
                            NavSplitPairShortcutPosition.LONG_PRESS_ONLY to stringResource(R.string.split_pos_long_press)
                        ),
                        selected = settings.splitPairShortcutPosition,
                        onSelect = onSelectSplitPairPos
                    )
                    AppleRowDivider()
                    AppleSegmentedRow(
                        title = stringResource(R.string.label_split_ratio),
                        options = listOf(
                            vn.connectopen.nav.data.NavSplitRatioMode.MAPS_70_30 to stringResource(R.string.split_ratio_70_30),
                            vn.connectopen.nav.data.NavSplitRatioMode.MAPS_60_40 to stringResource(R.string.split_ratio_60_40),
                            vn.connectopen.nav.data.NavSplitRatioMode.BALANCED_50_50 to stringResource(R.string.split_ratio_50_50)
                        ),
                        selected = settings.splitRatioMode,
                        onSelect = onSelectSplitRatioMode
                    )
                    Text(
                        text = stringResource(R.string.hint_split_ratio),
                        color = palette.textSecondary,
                        fontSize = 11.5.sp,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                    )
                    AppleRowDivider()
                    AppleSwitchRow(
                        title = stringResource(R.string.toggle_boot_split_launch),
                        subtitle = stringResource(R.string.hint_boot_split_launch),
                        checked = settings.autoLaunchPairOnBoot,
                        onCheckedChange = onToggleAutoLaunchBoot
                    )
                    if (settings.autoLaunchPairOnBoot) {
                        AppleRowDivider()
                        AppleSliderRow(
                            title = stringResource(R.string.slider_boot_launch_delay),
                            valueText = "${settings.bootLaunchDelaySec}s",
                            value = settings.bootLaunchDelaySec.toFloat(),
                            range = NavSettings.MIN_BOOT_LAUNCH_DELAY_SEC.toFloat()..NavSettings.MAX_BOOT_LAUNCH_DELAY_SEC.toFloat(),
                            onValueChange = { onBootLaunchDelayChange(it.roundToInt()) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ClockRoadTabContent(
    state: NavDashboardUiState,
    onToggleClock: (Boolean) -> Unit,
    onSelectClockPosition: (ClockPosition) -> Unit,
    onToggle24HourFormat: (Boolean) -> Unit,
    onToggleAutoSyncClock: (Boolean) -> Unit,
    onSelectClockTimeZoneMode: (ClockTimeZoneMode) -> Unit,
    onSyncClockNow: () -> Unit,
    onSelectTopBannerMode: (TopBannerMode) -> Unit,
    onClockFlipIntervalChange: (Int) -> Unit,
    onRequestRoadLocation: () -> Unit,
    onRefreshRoadNow: () -> Unit,
    onToggleHalfHourVoice: (Boolean) -> Unit,
    onTestSpeakTimeNow: () -> Unit,
    onToggleDrivingFatigue: (Boolean) -> Unit,
    onSelectDrivingFatigueMinutes: (Int) -> Unit,
    onTestFatigueReminder: () -> Unit,
    onToggleWelcomeAudio: (Boolean) -> Unit,
    onSelectWelcomeAudioDelaySec: (Int) -> Unit,
    onTestWelcomeAudio: () -> Unit
) {
    val palette = LocalApplePalette.current
    val settings = state.settings
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Column {
            AppleSectionHeader(stringResource(R.string.section_apple_clock_top))
            AppleInsetCard {
                AppleSwitchRow(
                    title = stringResource(R.string.toggle_clock_button),
                    checked = settings.showClock,
                    onCheckedChange = onToggleClock
                )
                if (settings.showClock) {
                    AppleRowDivider()
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.label_clock_position),
                            color = palette.textPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium
                        )
                        AppleSegmentedControl(
                            options = listOf(
                                ClockPosition.TOP_LEFT to stringResource(R.string.clock_pos_top_left),
                                ClockPosition.TOP_CENTER to stringResource(R.string.clock_pos_top_center),
                                ClockPosition.TOP_RIGHT to stringResource(R.string.clock_pos_top_right)
                            ),
                            selected = settings.clockPosition,
                            onSelect = onSelectClockPosition,
                            modifier = Modifier.fillMaxWidth()
                        )
                        AppleSegmentedControl(
                            options = listOf(
                                ClockPosition.BOTTOM_LEFT to stringResource(R.string.clock_pos_bottom_left),
                                ClockPosition.BOTTOM_RIGHT to stringResource(R.string.clock_pos_bottom_right),
                                ClockPosition.FLOATING to stringResource(R.string.clock_pos_floating)
                            ),
                            selected = settings.clockPosition,
                            onSelect = onSelectClockPosition,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text(
                            text = stringResource(R.string.hint_clock_position),
                            color = palette.textSecondary,
                            fontSize = 11.5.sp,
                            lineHeight = 15.sp
                        )
                    }
                    AppleRowDivider()
                    AppleSegmentedRow(
                        title = stringResource(R.string.label_clock_format),
                        options = listOf(
                            true to stringResource(R.string.clock_24h),
                            false to stringResource(R.string.clock_12h)
                        ),
                        selected = settings.use24HourFormat,
                        onSelect = onToggle24HourFormat
                    )
                    AppleRowDivider()
                    AppleSwitchRow(
                        title = stringResource(R.string.toggle_auto_sync_clock),
                        subtitle = stringResource(R.string.hint_auto_sync_clock),
                        checked = settings.autoSyncClock,
                        onCheckedChange = onToggleAutoSyncClock
                    )
                    if (settings.autoSyncClock) {
                        val anchor = state.accurateTimeAnchor
                        val displayNow = AccurateClockSync.resolveNowMs(
                            anchor = anchor,
                            currentElapsedMs = SystemClock.elapsedRealtime(),
                            systemNowMs = System.currentTimeMillis()
                        )
                        val tz = ClockCyclePolicy.resolveTimeZone(settings.clockTimeZoneMode)
                        val syncedTime = ClockCyclePolicy.formatDigitalTime(displayNow, settings.use24HourFormat, tz)
                        AppleRowDivider()
                        AppleActionRow(
                            title = if (anchor != null) {
                                stringResource(R.string.clock_sync_ok, anchor.source, syncedTime)
                            } else {
                                stringResource(R.string.clock_sync_pending)
                            },
                            valueLabel = stringResource(R.string.btn_sync_clock_now),
                            valueColor = palette.accentBlue,
                            onClick = onSyncClockNow
                        )
                        AppleRowDivider()
                        AppleSegmentedRow(
                            title = stringResource(R.string.label_clock_tz),
                            options = listOf(
                                ClockTimeZoneMode.SMART_VIETNAM_AUTO to stringResource(R.string.tz_smart_vn),
                                ClockTimeZoneMode.VIETNAM_GMT7 to stringResource(R.string.tz_gmt7),
                                ClockTimeZoneMode.SYSTEM_DEFAULT to stringResource(R.string.tz_system)
                            ),
                            selected = settings.clockTimeZoneMode,
                            onSelect = onSelectClockTimeZoneMode
                        )
                    }
                    AppleRowDivider()
                    AppleSegmentedRow(
                        title = stringResource(R.string.label_top_banner_mode),
                        options = listOf(
                            TopBannerMode.SMART_AUTO to stringResource(R.string.top_banner_smart_auto),
                            TopBannerMode.ROAD_ONLY to stringResource(R.string.top_banner_road_only),
                            TopBannerMode.HOLIDAY_ONLY to stringResource(R.string.top_banner_holiday_only),
                            TopBannerMode.OFF to stringResource(R.string.top_banner_off)
                        ),
                        selected = settings.topBannerMode,
                        onSelect = onSelectTopBannerMode
                    )
                    if (settings.topBannerMode == TopBannerMode.SMART_AUTO) {
                        AppleRowDivider()
                        AppleSliderRow(
                            title = stringResource(R.string.slider_clock_flip_sec, settings.clockFlipIntervalSec).substringBefore(':'),
                            valueText = "${settings.clockFlipIntervalSec}s",
                            value = settings.clockFlipIntervalSec.toFloat(),
                            range = NavSettings.MIN_CLOCK_FLIP_SEC.toFloat()..NavSettings.MAX_CLOCK_FLIP_SEC.toFloat(),
                            onValueChange = { onClockFlipIntervalChange(it.roundToInt()) }
                        )
                    }
                    if (settings.topBannerMode == TopBannerMode.SMART_AUTO ||
                        settings.topBannerMode == TopBannerMode.ROAD_ONLY
                    ) {
                        AppleRowDivider()
                        val roadSummary = state.roadLabel ?: stringResource(R.string.road_waiting_summary)
                        AppleActionRow(
                            title = roadSummary,
                            valueLabel = stringResource(
                                if (state.hasLocationPermission) R.string.btn_refresh_road
                                else R.string.action_keep_alive_allow
                            ),
                            valueColor = palette.accentBlue,
                            onClick = if (state.hasLocationPermission) onRefreshRoadNow else onRequestRoadLocation
                        )
                        if (!state.hasLocationPermission) {
                            Text(
                                text = stringResource(R.string.btn_grant_road_location),
                                color = palette.textSecondary,
                                fontSize = 11.5.sp,
                                modifier = Modifier.padding(start = 14.dp, end = 14.dp, bottom = 10.dp)
                            )
                        }
                    }
                }
            }
        }

        Column {
            AppleSectionHeader(stringResource(R.string.section_apple_voice))
            AppleInsetCard {
                AppleSwitchRow(
                    title = stringResource(R.string.toggle_half_hour_voice),
                    subtitle = stringResource(R.string.hint_half_hour_voice),
                    checked = settings.halfHourVoiceChime,
                    onCheckedChange = onToggleHalfHourVoice
                )
                if (state.isNavBarReady) {
                    AppleRowDivider()
                    AppleActionRow(
                        title = stringResource(R.string.btn_test_speak_time),
                        valueLabel = stringResource(R.string.action_speak_now),
                        onClick = onTestSpeakTimeNow
                    )
                }
                AppleRowDivider()
                AppleSwitchRow(
                    title = stringResource(R.string.toggle_driving_fatigue),
                    subtitle = stringResource(R.string.hint_driving_fatigue),
                    checked = settings.drivingFatigueReminderEnabled,
                    onCheckedChange = onToggleDrivingFatigue
                )
                if (settings.drivingFatigueReminderEnabled) {
                    AppleRowDivider()
                    AppleSegmentedRow(
                        title = stringResource(R.string.label_fatigue_threshold),
                        options = listOf(
                            60 to stringResource(R.string.fatigue_1h),
                            90 to stringResource(R.string.fatigue_1h30),
                            120 to stringResource(R.string.fatigue_2h),
                            180 to stringResource(R.string.fatigue_3h)
                        ),
                        selected = settings.drivingFatigueMinutes,
                        onSelect = onSelectDrivingFatigueMinutes
                    )
                    AppleRowDivider()
                    if (state.hasLocationPermission) {
                        Text(
                            text = stringResource(R.string.fatigue_status_active, state.drivingContinuousMinutes),
                            color = palette.systemGreen,
                            fontSize = 11.5.sp,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                        )
                    } else {
                        AppleActionRow(
                            title = stringResource(R.string.fatigue_needs_location),
                            valueLabel = stringResource(R.string.action_keep_alive_allow),
                            valueColor = palette.accentBlue,
                            onClick = onRequestRoadLocation
                        )
                    }
                    if (state.isNavBarReady) {
                        AppleRowDivider()
                        AppleActionRow(
                            title = stringResource(R.string.btn_test_fatigue),
                            valueLabel = stringResource(R.string.action_speak_now),
                            onClick = onTestFatigueReminder
                        )
                    }
                }
                AppleRowDivider()
                AppleSwitchRow(
                    title = stringResource(R.string.toggle_welcome_audio),
                    subtitle = stringResource(R.string.hint_welcome_audio),
                    checked = settings.welcomeAudioEnabled,
                    onCheckedChange = onToggleWelcomeAudio
                )
                if (settings.welcomeAudioEnabled) {
                    AppleRowDivider()
                    AppleSegmentedRow(
                        title = stringResource(R.string.label_welcome_delay),
                        options = listOf(
                            15 to "15s",
                            30 to "30s",
                            45 to "45s",
                            60 to "60s"
                        ),
                        selected = settings.welcomeAudioDelaySec,
                        onSelect = onSelectWelcomeAudioDelaySec
                    )
                    AppleRowDivider()
                    AppleActionRow(
                        title = stringResource(R.string.btn_test_welcome_audio),
                        valueLabel = stringResource(R.string.action_speak_now),
                        valueColor = palette.accentBlue,
                        onClick = onTestWelcomeAudio
                    )
                }
            }
        }
    }
}

@Composable
private fun SystemAndSafetyTabContent(
    state: NavDashboardUiState,
    onOpenAccessibility: () -> Unit,
    onRequestBatteryIgnore: () -> Unit,
    onSelectVisibilityMode: (NavVisibilityMode) -> Unit,
    onAutoHideDelayChange: (Int) -> Unit,
    onToggleAutoDodgeKeyboard: (Boolean) -> Unit,
    onToggleAutoHideByApp: (Boolean) -> Unit,
    onOpenAutoHidePicker: () -> Unit,
    onRemoveAutoHidePackage: (String) -> Unit,
    onExportBackup: () -> Unit,
    onImportBackup: () -> Unit,
    onToggleDoubleTapRecents: (Boolean) -> Unit,
    onSelectHomeLongPress: (NavHomeLongPressAction) -> Unit,
    onToggleCollapseButton: (Boolean) -> Unit,
    onToggleHaptic: (Boolean) -> Unit,
    onResetDefaults: () -> Unit
) {
    val palette = LocalApplePalette.current
    val settings = state.settings
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Column {
            AppleSectionHeader(stringResource(R.string.section_smart_avoidance))
            AppleInsetCard {
                AppleSegmentedRow(
                    title = stringResource(R.string.android_resize_honest_note),
                    options = listOf(
                        NavVisibilityMode.AUTO_PEEK_SLIM to stringResource(R.string.vis_auto_peek_slim),
                        NavVisibilityMode.ALWAYS_VISIBLE to stringResource(R.string.vis_always_visible)
                    ),
                    selected = settings.visibilityMode,
                    onSelect = onSelectVisibilityMode
                )
                if (settings.visibilityMode == NavVisibilityMode.AUTO_PEEK_SLIM &&
                    settings.dockEdge != NavDockEdge.FLOATING
                ) {
                    AppleRowDivider()
                    AppleSliderRow(
                        title = stringResource(R.string.slider_auto_hide_sec, settings.autoHideDelaySec),
                        valueText = "${settings.autoHideDelaySec}s",
                        value = settings.autoHideDelaySec.toFloat(),
                        range = NavSettings.MIN_AUTO_HIDE_SEC.toFloat()..NavSettings.MAX_AUTO_HIDE_SEC.toFloat(),
                        onValueChange = { onAutoHideDelayChange(it.roundToInt()) }
                    )
                }
                AppleRowDivider()
                AppleSwitchRow(
                    title = stringResource(R.string.toggle_auto_dodge_keyboard),
                    checked = settings.autoDodgeKeyboard,
                    onCheckedChange = onToggleAutoDodgeKeyboard
                )
                AppleRowDivider()
                AppleSwitchRow(
                    title = stringResource(R.string.toggle_double_tap_recents),
                    checked = settings.doubleTapRecentsSwitch,
                    onCheckedChange = onToggleDoubleTapRecents
                )
                AppleRowDivider()
                AppleSegmentedRow(
                    title = stringResource(R.string.label_home_long_press),
                    options = listOf(
                        NavHomeLongPressAction.NOTIFICATIONS to stringResource(R.string.home_hold_notifications),
                        NavHomeLongPressAction.QUICK_SETTINGS to stringResource(R.string.home_hold_quick_settings),
                        NavHomeLongPressAction.VOICE_ASSISTANT to stringResource(R.string.home_hold_voice),
                        NavHomeLongPressAction.OPEN_NAV_SETTINGS to stringResource(R.string.home_hold_nav_settings)
                    ),
                    selected = settings.homeLongPressAction,
                    onSelect = onSelectHomeLongPress
                )
            }
        }

        Column {
            AppleSectionHeader(stringResource(R.string.section_auto_hide_apps))
            AppleInsetCard {
                AppleSwitchRow(
                    title = stringResource(R.string.toggle_auto_hide_by_app),
                    subtitle = stringResource(R.string.hint_auto_hide_by_app),
                    checked = settings.autoHideByAppEnabled,
                    onCheckedChange = onToggleAutoHideByApp
                )
                if (settings.autoHideByAppEnabled) {
                    AppleRowDivider()
                    AppleActionRow(
                        title = stringResource(R.string.btn_pick_auto_hide_apps, state.autoHidePackages.size),
                        valueLabel = "+",
                        onClick = onOpenAutoHidePicker
                    )
                    if (state.autoHidePackages.isEmpty()) {
                        AppleRowDivider()
                        Text(
                            text = stringResource(R.string.auto_hide_empty_note),
                            color = palette.textSecondary,
                            fontSize = 11.5.sp,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                        )
                    } else {
                        val appMap = remember(state.installedApps) { state.installedApps.associateBy { it.packageName } }
                        state.autoHidePackages.forEach { pkg ->
                            val item = appMap[pkg]
                            AppleRowDivider()
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (item != null) {
                                    val bmp = remember(item.packageName) {
                                        item.icon.toBitmap(width = 48, height = 48).asImageBitmap()
                                    }
                                    Image(
                                        bitmap = bmp,
                                        contentDescription = item.label,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.size(22.dp).clip(CircleShape)
                                    )
                                }
                                Text(
                                    text = item?.label ?: pkg,
                                    color = palette.textPrimary,
                                    fontSize = 13.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = stringResource(R.string.btn_remove_split_pair),
                                    color = palette.systemRed,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .clickable { onRemoveAutoHidePackage(pkg) }
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        Column {
            AppleSectionHeader(stringResource(R.string.section_backup_restore))
            AppleInsetCard {
                Text(
                    text = stringResource(R.string.backup_desc),
                    color = palette.textSecondary,
                    fontSize = 11.5.sp,
                    lineHeight = 15.sp,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                )
                AppleRowDivider()
                AppleActionRow(
                    title = stringResource(R.string.btn_export_backup),
                    valueLabel = stringResource(R.string.action_export_now),
                    valueColor = palette.accentBlue,
                    onClick = onExportBackup
                )
                AppleRowDivider()
                AppleActionRow(
                    title = stringResource(R.string.btn_import_backup),
                    valueLabel = stringResource(R.string.action_import_now),
                    valueColor = palette.systemGreen,
                    onClick = onImportBackup
                )
            }
        }

        Column {
            AppleSectionHeader(stringResource(R.string.section_apple_protection))
            AppleInsetCard {
                AppleActionRow(
                    title = stringResource(
                        if (state.isIgnoringBatteryOptimizations) R.string.keep_alive_active_title
                        else R.string.keep_alive_prompt_title
                    ),
                    subtitle = stringResource(R.string.keep_alive_hint),
                    valueLabel = stringResource(
                        if (state.isIgnoringBatteryOptimizations) R.string.action_keep_alive_ok
                        else R.string.action_keep_alive_allow
                    ),
                    valueColor = if (state.isIgnoringBatteryOptimizations) palette.systemGreen else palette.accentBlue,
                    onClick = if (state.isIgnoringBatteryOptimizations) null else onRequestBatteryIgnore
                )
                AppleRowDivider()
                AppleActionRow(
                    title = stringResource(R.string.btn_accessibility_settings),
                    valueLabel = stringResource(R.string.btn_app_info).takeIf { !state.isNavBarReady } ?: "›",
                    onClick = onOpenAccessibility
                )
                AppleRowDivider()
                AppleSwitchRow(
                    title = stringResource(R.string.toggle_collapse_btn),
                    checked = settings.showCollapseButton,
                    onCheckedChange = onToggleCollapseButton
                )
                AppleRowDivider()
                AppleSwitchRow(
                    title = stringResource(R.string.toggle_haptic),
                    checked = settings.hapticEnabled,
                    onCheckedChange = onToggleHaptic
                )
                AppleRowDivider()
                AppleActionRow(
                    title = stringResource(R.string.btn_reset_defaults),
                    titleColor = palette.systemRed,
                    valueLabel = stringResource(R.string.action_reset_now),
                    valueColor = palette.systemRed,
                    onClick = onResetDefaults
                )
            }
        }

        AppleInsetCard {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = stringResource(R.string.section_gestures_tip),
                    color = palette.textPrimary,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = stringResource(R.string.gestures_tip_body),
                    color = palette.textSecondary,
                    fontSize = 12.sp,
                    lineHeight = 17.sp
                )
            }
        }
    }
}

@Composable
private fun PinnedAppsSlotsEditor(
    slotCount: Int,
    installedApps: List<InstalledAppItem>,
    pinnedPackages: List<String>,
    onOpenSlotPicker: (Int) -> Unit,
    onRemovePinnedApp: (String) -> Unit,
    onMovePinnedApp: (Int, Int) -> Unit
) {
    val palette = LocalApplePalette.current
    val appMap = remember(installedApps) { installedApps.associateBy { it.packageName } }
    Column(
        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = stringResource(R.string.hint_pinned_slots),
            color = palette.textSecondary,
            fontSize = 11.5.sp
        )
        for (idx in 0 until slotCount) {
            val pkg = pinnedPackages.getOrNull(idx)
            val app = pkg?.let { appMap[it] }
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(11.dp))
                    .clickable { onOpenSlotPicker(idx) },
                shape = RoundedCornerShape(11.dp),
                color = palette.cardElevated
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "#${idx + 1}",
                        color = palette.accentBlue,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                    if (app != null) {
                        val bmp = remember(app.packageName) {
                            app.icon.toBitmap(width = 64, height = 64).asImageBitmap()
                        }
                        Image(
                            bitmap = bmp,
                            contentDescription = app.label,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                        )
                        Text(
                            text = app.label,
                            color = palette.textPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = { onMovePinnedApp(idx, -1) },
                            enabled = idx > 0,
                            modifier = Modifier.size(30.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                                contentDescription = stringResource(R.string.cd_move_left),
                                tint = if (idx > 0) palette.textPrimary else palette.textSecondary.copy(alpha = 0.35f)
                            )
                        }
                        IconButton(
                            onClick = { onMovePinnedApp(idx, 1) },
                            enabled = idx < pinnedPackages.lastIndex,
                            modifier = Modifier.size(30.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = stringResource(R.string.cd_move_right),
                                tint = if (idx < pinnedPackages.lastIndex) palette.textPrimary else palette.textSecondary.copy(alpha = 0.35f)
                            )
                        }
                        IconButton(
                            onClick = { onRemovePinnedApp(app.packageName) },
                            modifier = Modifier.size(30.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = stringResource(R.string.cd_remove_pinned),
                                tint = palette.systemAmber
                            )
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(palette.accentBlue.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = null,
                                tint = palette.accentBlue,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Text(
                            text = stringResource(R.string.slot_pick_app, idx + 1),
                            color = palette.textSecondary,
                            fontSize = 12.5.sp,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SplitSlotChip(
    slotTitle: String,
    app: InstalledAppItem?,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val palette = LocalApplePalette.current
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(11.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(11.dp),
        color = palette.cardElevated
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (app != null) {
                val bmp = remember(app.packageName) {
                    app.icon.toBitmap(width = 64, height = 64).asImageBitmap()
                }
                Image(
                    bitmap = bmp,
                    contentDescription = app.label,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(palette.accentBlue.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        tint = palette.accentBlue,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = slotTitle,
                    color = palette.textSecondary,
                    fontSize = 10.5.sp,
                    maxLines = 1
                )
                Text(
                    text = app?.label ?: stringResource(R.string.split_slot_empty),
                    color = palette.textPrimary,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun LivePreviewCard(
    state: NavDashboardUiState,
    onTestAction: (NavAction) -> Unit
) {
    val palette = LocalApplePalette.current
    val settings = state.settings
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = stringResource(R.string.section_preview).uppercase(),
                color = palette.textSecondary,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.4.sp
            )
            Text(
                text = stringResource(
                    if (state.isNavBarReady) R.string.preview_caption_active
                    else R.string.preview_caption_inactive
                ),
                color = palette.textSecondary,
                fontSize = 11.sp
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(132.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(
                    Brush.linearGradient(
                        listOf(Color(0xFF1F3B2C), Color(0xFF4B7F36), Color(0xFF1C2720))
                    )
                )
        ) {
            Surface(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(10.dp),
                shape = RoundedCornerShape(10.dp),
                color = Color(0xB89A5B25)
            ) {
                Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                    Text(
                        text = stringResource(R.string.preview_wallpaper_title),
                        color = Color.White,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = stringResource(R.string.preview_wallpaper_sub),
                        color = Color(0xFFE5E7EB),
                        fontSize = 10.sp
                    )
                }
            }

            val barAlign = when (settings.dockEdge) {
                NavDockEdge.BOTTOM -> when {
                    settings.barStyle == NavBarStyle.FULL_STRIP -> Alignment.BottomCenter
                    settings.barAlignment == NavBarAlignment.LEFT_CORNER -> Alignment.BottomStart
                    settings.barAlignment == NavBarAlignment.RIGHT_CORNER -> Alignment.BottomEnd
                    else -> Alignment.BottomCenter
                }
                NavDockEdge.LEFT -> Alignment.CenterStart
                NavDockEdge.RIGHT -> Alignment.CenterEnd
                NavDockEdge.FLOATING -> Alignment.BottomCenter
            }

            Box(modifier = Modifier.align(barAlign)) {
                PreviewNavBar(
                    settings = settings,
                    installedApps = state.installedApps,
                    pinnedPackages = state.effectivePinnedPackages,
                    splitPairs = state.effectiveSplitPairs,
                    onTestAction = onTestAction
                )
            }

            if (settings.showClock) {
                val clockAlign = when (settings.clockPosition) {
                    ClockPosition.TOP_LEFT -> Alignment.TopStart
                    ClockPosition.TOP_CENTER -> Alignment.TopCenter
                    ClockPosition.TOP_RIGHT -> Alignment.TopEnd
                    ClockPosition.BOTTOM_LEFT -> Alignment.BottomStart
                    ClockPosition.BOTTOM_RIGHT -> Alignment.BottomEnd
                    ClockPosition.FLOATING -> Alignment.TopCenter
                }
                Box(
                    modifier = Modifier
                        .align(clockAlign)
                        .padding(
                            horizontal = 6.dp,
                            vertical = if (settings.clockPosition == ClockPosition.TOP_RIGHT) 10.dp else 2.dp
                        )
                ) {
                    PreviewFixedClockBlock(
                        settings = settings,
                        timeAnchor = state.accurateTimeAnchor,
                        roadLabel = state.roadLabel
                    )
                }
            }
        }
    }
}

@Composable
private fun PreviewFixedClockBlock(
    settings: NavSettings,
    timeAnchor: TimeAnchor?,
    roadLabel: String?
) {
    var colonTick by remember { mutableStateOf(true) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(500L)
            colonTick = !colonTick
        }
    }
    val nowMs = remember(colonTick, timeAnchor, settings.autoSyncClock) {
        if (settings.autoSyncClock) {
            AccurateClockSync.resolveNowMs(timeAnchor, SystemClock.elapsedRealtime(), System.currentTimeMillis())
        } else {
            System.currentTimeMillis()
        }
    }
    val tz = ClockCyclePolicy.resolveTimeZone(settings.clockTimeZoneMode)
    val isEnglish = Locale.getDefault().language == "en"
    val rawTimeStr = ClockCyclePolicy.formatDigitalTime(nowMs, settings.use24HourFormat, tz)
    val timeStr = if (colonTick) rawTimeStr else rawTimeStr.replace(':', ' ')
    val dateStr = ClockCyclePolicy.formatWeekdayDate(nowMs, isEnglish, tz)
    val dayColor = Color(
        ClockCyclePolicy.weekdayColorHex(
            ClockCyclePolicy.weekdayColorCategory(nowMs, tz)
        )
    )
    val topState = ClockCyclePolicy.resolveTopBanner(
        mode = settings.topBannerMode,
        roadName = roadLabel ?: if (settings.topBannerMode != TopBannerMode.OFF && settings.topBannerMode != TopBannerMode.HOLIDAY_ONLY) "PHAN VĂN HỚN · HỒ CHÍ MINH" else null,
        holiday = HolidayCalendarPolicy.todayHoliday(nowMs),
        preferHolidayPhase = false,
        roadRecentlyChanged = true,
        isEnglish = isEnglish
    )
    val subtitleStyle = TextStyle(
        shadow = Shadow(
            color = Color(0xEB000000),
            offset = Offset(0f, 1.5f),
            blurRadius = 3f
        )
    )
    Column(horizontalAlignment = Alignment.End) {
        if (topState.type != TopBannerSlotType.NONE) {
            Text(
                text = topState.text,
                color = Color.White,
                fontSize = 8.sp,
                fontWeight = FontWeight.Black,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = subtitleStyle
            )
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = timeStr,
                color = Color(0xFFF8FAFC),
                fontSize = 15.5.sp,
                fontWeight = FontWeight.Black,
                fontFamily = FontFamily.SansSerif,
                style = subtitleStyle.copy(fontFeatureSettings = "tnum")
            )
            Text(
                text = dateStr,
                color = dayColor,
                fontSize = 15.5.sp,
                fontWeight = FontWeight.Black,
                fontFamily = FontFamily.SansSerif,
                style = subtitleStyle.copy(fontFeatureSettings = "tnum")
            )
        }
    }
}

@Composable
private fun PreviewNavBar(
    settings: NavSettings,
    installedApps: List<InstalledAppItem>,
    pinnedPackages: List<String>,
    splitPairs: List<SplitAppPair>,
    onTestAction: (NavAction) -> Unit
) {
    val isTransparent = settings.isFullyTransparentBar()
    val isLight = settings.themeMode == NavThemeMode.LIGHT_DAY
    val alpha = settings.backgroundAlpha()
    val bgColor = when {
        isTransparent -> Color.Transparent
        isLight -> Color(0xFFFAFBFD).copy(alpha = alpha)
        else -> Color(0xFF0A0C10).copy(alpha = alpha)
    }
    val monoColor = if (isLight && !isTransparent) Color(0xFF111827) else Color(0xFFF8FAFC)
    val dividerColor = if (isLight && !isTransparent) Color(0xFF111827).copy(alpha = 0.18f) else Color.White.copy(alpha = 0.25f)
    val isVertical = settings.isVerticalBar()
    val isFullStrip = settings.barStyle == NavBarStyle.FULL_STRIP && settings.dockEdge != NavDockEdge.FLOATING
    val thickness = (settings.barThicknessDp * 0.78f).roundToInt().coerceIn(20, 54).dp
    val iconSize = (settings.iconSizeDp * 0.75f).roundToInt().coerceIn(12, 22).dp
    val primaryActions = settings.orderedPrimaryActions()
    val previewQuickApps = remember(installedApps, pinnedPackages, settings.recentAppsCount) {
        val map = installedApps.associateBy { it.packageName }
        pinnedPackages.take(settings.recentAppsCount).mapNotNull { map[it] }
    }
    val previewSplitItemsList = remember(installedApps, splitPairs) {
        val map = installedApps.associateBy { it.packageName }
        splitPairs.filter { it.isComplete }.map { pair ->
            (pair.primaryPkg?.let { map[it] }) to (pair.secondaryPkg?.let { map[it] })
        }
    }
    val showSplitBadge = settings.splitPairEnabled &&
        settings.splitPairShortcutPosition != NavSplitPairShortcutPosition.LONG_PRESS_ONLY
    val fallbackColors = listOf(Color(0xFF16A34A), Color(0xFFEA580C), Color(0xFFDC2626), Color(0xFF2563EB))
        .take(settings.recentAppsCount)

    Surface(
        shape = RoundedCornerShape(if (isFullStrip || isTransparent) 0.dp else 18.dp),
        color = bgColor,
        modifier = when {
            isVertical && isFullStrip -> Modifier.width(thickness).fillMaxHeight()
            !isVertical && isFullStrip -> Modifier.fillMaxWidth().height(thickness)
            isVertical -> Modifier.width(thickness)
            else -> Modifier.height(thickness)
        }
    ) {
        if (isVertical) {
            Column(
                modifier = Modifier.padding(vertical = 4.dp, horizontal = 3.dp),
                verticalArrangement = Arrangement.SpaceEvenly,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (settings.showAllAppsButton) {
                    PreviewGlyphButton(
                        action = NavAction.ALL_APPS,
                        iconPack = settings.iconPack,
                        iconColor = previewActionColor(NavAction.ALL_APPS, settings.coloredIcons, monoColor),
                        iconSize = iconSize,
                        onClick = { onTestAction(NavAction.ALL_APPS) }
                    )
                }
                primaryActions.forEach { action ->
                    PreviewGlyphButton(
                        action = action,
                        iconPack = settings.iconPack,
                        iconColor = previewActionColor(action, settings.coloredIcons, monoColor),
                        iconSize = iconSize,
                        onClick = { onTestAction(action) }
                    )
                }
                if (showSplitBadge && previewSplitItemsList.isNotEmpty()) {
                    PreviewSplitPairBadge(previewSplitItemsList.first())
                    if (previewSplitItemsList.size > 1) {
                        Surface(
                            shape = CircleShape,
                            color = Color(0x881E1B4B),
                            border = BorderStroke(1.dp, Color(0xFFC084FC).copy(alpha = 0.85f))
                        ) {
                            Text(
                                text = "+${previewSplitItemsList.size - 1}",
                                color = Color.White,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                            )
                        }
                    }
                }
            }
        } else {
            Row(
                modifier = Modifier
                    .let { if (isFullStrip) it.fillMaxWidth() else it.padding(horizontal = 6.dp) }
                    .padding(horizontal = 8.dp, vertical = 3.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                if (settings.showAllAppsButton) {
                    PreviewGlyphButton(
                        action = NavAction.ALL_APPS,
                        iconPack = settings.iconPack,
                        iconColor = previewActionColor(NavAction.ALL_APPS, settings.coloredIcons, monoColor),
                        iconSize = iconSize,
                        onClick = { onTestAction(NavAction.ALL_APPS) }
                    )
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 4.dp, vertical = 5.dp)
                            .size(width = 1.dp, height = 14.dp)
                            .background(dividerColor)
                    )
                }

                if (isFullStrip && settings.barAlignment == NavBarAlignment.CENTER) {
                    Spacer(Modifier.weight(1f))
                } else if (isFullStrip && settings.barAlignment == NavBarAlignment.RIGHT_CORNER) {
                    if (settings.recentAppsCount > 0) PreviewQuickAppsRow(previewQuickApps, fallbackColors)
                    if (showSplitBadge && settings.splitPairShortcutPosition == NavSplitPairShortcutPosition.NEAR_QUICK_APPS) {
                        Spacer(Modifier.width(5.dp))
                        PreviewSplitPairsStrip(previewSplitItemsList)
                    }
                    Spacer(Modifier.weight(1f))
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    primaryActions.forEach { action ->
                        PreviewGlyphButton(
                            action = action,
                            iconPack = settings.iconPack,
                            iconColor = previewActionColor(action, settings.coloredIcons, monoColor),
                            iconSize = iconSize,
                            onClick = { onTestAction(action) }
                        )
                    }
                    if (showSplitBadge && settings.splitPairShortcutPosition == NavSplitPairShortcutPosition.NEAR_NAV_KEYS) {
                        Spacer(Modifier.width(4.dp))
                        PreviewSplitPairsStrip(previewSplitItemsList)
                    }
                }

                if (isFullStrip && settings.barAlignment == NavBarAlignment.LEFT_CORNER) {
                    Spacer(Modifier.weight(1f))
                    if (showSplitBadge && settings.splitPairShortcutPosition == NavSplitPairShortcutPosition.NEAR_QUICK_APPS) {
                        PreviewSplitPairsStrip(previewSplitItemsList)
                        if (settings.recentAppsCount > 0) Spacer(Modifier.width(5.dp))
                    }
                    if (settings.recentAppsCount > 0) PreviewQuickAppsRow(previewQuickApps, fallbackColors)
                    if (settings.showConnectivityShortcuts) {
                        Spacer(Modifier.width(5.dp))
                        PreviewConnectivityBadges()
                    }
                } else if (isFullStrip && settings.barAlignment == NavBarAlignment.CENTER) {
                    if (showSplitBadge && settings.splitPairShortcutPosition == NavSplitPairShortcutPosition.NEAR_QUICK_APPS) {
                        Spacer(Modifier.width(4.dp))
                        PreviewSplitPairsStrip(previewSplitItemsList)
                    }
                    if (settings.recentAppsCount > 0) {
                        Box(
                            modifier = Modifier
                                .padding(horizontal = 4.dp, vertical = 5.dp)
                                .size(width = 1.dp, height = 14.dp)
                                .background(dividerColor)
                        )
                        PreviewQuickAppsRow(previewQuickApps, fallbackColors)
                    }
                    Spacer(Modifier.weight(1f))
                } else if (!isFullStrip) {
                    if (showSplitBadge && settings.splitPairShortcutPosition == NavSplitPairShortcutPosition.NEAR_QUICK_APPS) {
                        Spacer(Modifier.width(4.dp))
                        PreviewSplitPairsStrip(previewSplitItemsList)
                    }
                    if (settings.recentAppsCount > 0) {
                        Box(
                            modifier = Modifier
                                .padding(horizontal = 4.dp, vertical = 5.dp)
                                .size(width = 1.dp, height = 14.dp)
                                .background(dividerColor)
                        )
                        PreviewQuickAppsRow(previewQuickApps, fallbackColors)
                    }
                }

                if (settings.showClock && settings.clockPosition == ClockPosition.BOTTOM_RIGHT) {
                    Spacer(Modifier.width(128.dp))
                }
            }
        }
    }
}

@Composable
private fun PreviewConnectivityBadges() {
    Box(
        modifier = Modifier
            .size(22.dp)
            .clip(CircleShape)
            .background(Color(0x99064E3B))
            .border(1.dp, Color(0xCC34D399), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Rounded.Wifi,
            contentDescription = null,
            tint = Color(0xFF34D399),
            modifier = Modifier.size(14.dp)
        )
    }
}

@Composable
private fun PreviewSplitPairsStrip(pairs: List<Pair<InstalledAppItem?, InstalledAppItem?>>) {
    if (pairs.isEmpty()) return
    Row(
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        pairs.forEach { pair ->
            PreviewSplitPairBadge(pair)
        }
    }
}

@Composable
private fun PreviewSplitPairBadge(pair: Pair<InstalledAppItem?, InstalledAppItem?>) {
    // Frameless 50/50 overlapping dual app icons matching CarNavAccessibilityService (fans out on tap)
    var popped by remember { mutableStateOf(false) }
    LaunchedEffect(popped) {
        if (popped) {
            delay(450L)
            popped = false
        }
    }
    val spreadOffset by animateDpAsState(
        targetValue = if (popped) 11.dp else 8.dp,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "splitFanOffset"
    )
    val liftScale by animateFloatAsState(
        targetValue = if (popped) 1.28f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "splitFanScale"
    )
    val iconSize = 15.dp
    Box(
        modifier = Modifier
            .size(width = iconSize + 10.dp, height = iconSize)
            .graphicsLayer {
                scaleX = liftScale
                scaleY = liftScale
                translationY = if (popped) -4f else 0f
            }
            .clickable { popped = !popped },
        contentAlignment = Alignment.CenterStart
    ) {
        Box(modifier = Modifier.offset(x = if (popped) (-3).dp else 0.dp)) {
            PreviewSplitMiniIcon(app = pair.first, fallbackColor = Color(0xFF16A34A), size = iconSize, frontRim = false)
        }
        Box(modifier = Modifier.offset(x = spreadOffset)) {
            PreviewSplitMiniIcon(app = pair.second, fallbackColor = Color(0xFFEA580C), size = iconSize, frontRim = true)
        }
    }
}

@Composable
private fun PreviewSplitMiniIcon(
    app: InstalledAppItem?,
    fallbackColor: Color,
    size: Dp = 15.dp,
    frontRim: Boolean = false
) {
    val shape = RoundedCornerShape(4.dp)
    val border = if (frontRim) BorderStroke(1.dp, Color(0xEB000000)) else BorderStroke(0.5.dp, Color(0x99000000))
    Surface(shape = shape, border = border, color = Color.Transparent, modifier = Modifier.size(size)) {
        if (app != null) {
            val bmp = remember(app.packageName) {
                app.icon.toBitmap(width = 40, height = 40).asImageBitmap()
            }
            Image(
                bitmap = bmp,
                contentDescription = app.label,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize().clip(shape)
            )
        } else {
            Box(modifier = Modifier.fillMaxSize().background(fallbackColor))
        }
    }
}

@Composable
private fun PreviewQuickAppsRow(
    apps: List<InstalledAppItem>,
    fallbackColors: List<Color>
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (apps.isNotEmpty()) {
            apps.forEach { app ->
                val bmp = remember(app.packageName) {
                    app.icon.toBitmap(width = 48, height = 48).asImageBitmap()
                }
                Image(
                    bitmap = bmp,
                    contentDescription = app.label,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.size(18.dp).clip(CircleShape)
                )
            }
        } else {
            fallbackColors.forEach { color ->
                Box(modifier = Modifier.size(16.dp).clip(CircleShape).background(color))
            }
        }
    }
}

private fun previewActionColor(action: NavAction, colored: Boolean, fallback: Color): Color {
    if (!colored) return fallback
    return when (action) {
        NavAction.ALL_APPS -> Color(0xFF38BDF8)
        NavAction.BACK -> Color(0xFFFBBF24)
        NavAction.HOME -> Color(0xFF34D399)
        NavAction.SPLIT_SCREEN -> Color(0xFFC084FC)
        NavAction.RECENTS -> Color(0xFF60A5FA)
    }
}

@Composable
private fun PreviewGlyphButton(
    action: NavAction,
    iconPack: NavIconPack,
    iconColor: Color,
    iconSize: Dp,
    onClick: () -> Unit
) {
    val colorInt = iconColor.toArgb()
    Box(
        modifier = Modifier
            .size(width = 28.dp, height = 26.dp)
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx -> NavGlyphView(ctx) },
            update = { view ->
                view.glyph = NavGlyphView.glyphFor(action)
                view.iconPack = iconPack
                view.iconColor = colorInt
                view.enableDropShadow = true
                view.glyphSizePx = iconSize.value * view.resources.displayMetrics.density
            }
        )
    }
}

@Composable
private fun AuthorFooterCard(
    state: NavDashboardUiState,
    onUpdateButtonClick: () -> Unit
) {
    val palette = LocalApplePalette.current
    val hasUpdate = state.availableUpdate != null
    AppleInsetCard {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Image(
                painter = painterResource(R.drawable.ic_launcher_fg),
                contentDescription = stringResource(R.string.app_name),
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(Color(0xFF0A111F))
            )
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = stringResource(R.string.app_name),
                        color = palette.textPrimary,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                    )
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = palette.accentBlue.copy(alpha = 0.15f)
                    ) {
                        Text(
                            text = "v${BuildConfig.VERSION_NAME}",
                            color = palette.accentBlue,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                        )
                    }
                }
                Text(
                    text = stringResource(R.string.author_name_date, BuildConfig.BUILD_DATE),
                    color = palette.textSecondary,
                    fontSize = 11.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Surface(
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable(enabled = !state.isCheckingUpdate, onClick = onUpdateButtonClick),
                shape = CircleShape,
                color = if (hasUpdate) palette.accentBlue else palette.segmentTrack
            ) {
                Text(
                    text = when {
                        state.isCheckingUpdate -> stringResource(R.string.btn_checking_update)
                        hasUpdate -> stringResource(R.string.btn_update_now)
                        else -> stringResource(R.string.btn_check_update)
                    },
                    color = if (hasUpdate) Color.White else palette.accentBlue,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                )
            }
        }
        val statusMsg = state.updateStatusMessage
        if (!hasUpdate && statusMsg == "up_to_date") {
            HorizontalDivider(thickness = 0.5.dp, color = palette.separator)
            Text(
                text = stringResource(R.string.update_up_to_date),
                color = palette.systemGreen,
                fontSize = 11.5.sp,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
            )
        } else if (!hasUpdate && statusMsg != null && statusMsg.startsWith("error:")) {
            HorizontalDivider(thickness = 0.5.dp, color = palette.separator)
            Text(
                text = stringResource(R.string.update_check_failed, statusMsg.removePrefix("error:")),
                color = palette.systemAmber,
                fontSize = 11.5.sp,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(enabled = !state.isCheckingUpdate, onClick = onUpdateButtonClick)
                    .padding(horizontal = 12.dp, vertical = 7.dp)
            )
        }
    }
}

@Composable
private fun PinnedAppPickerDialog(
    title: String,
    installedApps: List<InstalledAppItem>,
    highlightedPackages: List<String>,
    onPick: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalApplePalette.current
    var query by remember { mutableStateOf("") }
    val filtered = remember(installedApps, query) {
        val q = query.trim()
        if (q.isEmpty()) installedApps else installedApps.filter { it.label.contains(q, ignoreCase = true) }
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 520.dp),
            shape = RoundedCornerShape(20.dp),
            color = palette.cardSurface
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = title,
                        color = palette.textPrimary,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.cd_close_drawer),
                            tint = palette.textSecondary
                        )
                    }
                }
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = {
                        Text(
                            text = stringResource(R.string.all_apps_search_hint),
                            color = palette.textSecondary,
                            fontSize = 13.sp
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            tint = palette.textSecondary
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = palette.accentBlue,
                        unfocusedBorderColor = palette.separator,
                        focusedTextColor = palette.textPrimary,
                        unfocusedTextColor = palette.textPrimary,
                        focusedContainerColor = palette.cardElevated,
                        unfocusedContainerColor = palette.cardElevated
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    contentPadding = PaddingValues(bottom = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f, fill = false)
                ) {
                    items(filtered, key = { it.packageName }) { app ->
                        val isPinned = app.packageName in highlightedPackages
                        val bitmap = remember(app.packageName) {
                            app.icon.toBitmap(width = 84, height = 84).asImageBitmap()
                        }
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onPick(app.packageName) },
                            shape = RoundedCornerShape(14.dp),
                            color = if (isPinned) palette.accentBlue.copy(alpha = 0.2f) else palette.cardElevated,
                            border = BorderStroke(
                                width = if (isPinned) 1.5.dp else 0.5.dp,
                                color = if (isPinned) palette.accentBlue else palette.separator
                            )
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Image(
                                    bitmap = bitmap,
                                    contentDescription = app.label,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.size(38.dp).clip(CircleShape)
                                )
                                Spacer(Modifier.height(5.dp))
                                Text(
                                    text = app.label,
                                    color = palette.textPrimary,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ConnectUpdateDialog(
    update: AppReleaseUpdate,
    onUpdateClick: () -> Unit,
    onLaterClick: () -> Unit
) {
    val palette = LocalApplePalette.current
    AlertDialog(
        onDismissRequest = onLaterClick,
        containerColor = palette.cardSurface,
        titleContentColor = palette.textPrimary,
        textContentColor = palette.textSecondary,
        title = {
            Text(
                text = stringResource(R.string.update_dialog_title, update.latestVersion),
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(
                        R.string.update_dialog_compare,
                        update.currentVersion,
                        update.latestVersion
                    ),
                    color = palette.accentBlue,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
                if (update.releaseNotes.isNotBlank()) {
                    Text(
                        text = update.releaseNotes,
                        color = palette.textSecondary,
                        fontSize = 12.5.sp,
                        lineHeight = 18.sp
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onUpdateClick,
                colors = ButtonDefaults.buttonColors(containerColor = palette.accentBlue)
            ) {
                Text(stringResource(R.string.btn_update_now))
            }
        },
        dismissButton = {
            TextButton(onClick = onLaterClick) {
                Text(stringResource(R.string.btn_update_later), color = palette.textSecondary)
            }
        }
    )
}
