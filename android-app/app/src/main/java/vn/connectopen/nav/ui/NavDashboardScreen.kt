package vn.connectopen.nav.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import androidx.compose.ui.window.Dialog
import androidx.core.graphics.drawable.toBitmap
import vn.connectopen.nav.BuildConfig
import vn.connectopen.nav.R
import vn.connectopen.nav.data.AppReleaseUpdate
import vn.connectopen.nav.data.ClockCyclePolicy
import vn.connectopen.nav.data.HolidayCalendarPolicy
import vn.connectopen.nav.data.NavAction
import vn.connectopen.nav.data.NavAllAppsBehavior
import vn.connectopen.nav.data.NavBarAlignment
import vn.connectopen.nav.data.NavBarStyle
import vn.connectopen.nav.data.NavButtonOrder
import vn.connectopen.nav.data.NavDockEdge
import vn.connectopen.nav.data.NavHomeLongPressAction
import vn.connectopen.nav.data.NavKeyLayoutMode
import vn.connectopen.nav.data.NavQuickAppsMode
import vn.connectopen.nav.data.NavSettings
import vn.connectopen.nav.data.NavSplitPairShortcutPosition
import vn.connectopen.nav.data.NavThemeMode
import vn.connectopen.nav.data.NavVisibilityMode
import vn.connectopen.nav.data.TopBannerMode
import vn.connectopen.nav.data.TopBannerSlotType
import vn.connectopen.nav.ui.theme.CockpitColors
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun NavDashboardScreen(
    state: NavDashboardUiState,
    onOpenAccessibility: () -> Unit,
    onOpenAppInfo: () -> Unit,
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
    onToggleClock: (Boolean) -> Unit,
    onSelectTopBannerMode: (TopBannerMode) -> Unit,
    onClockFlipIntervalChange: (Int) -> Unit,
    onToggleHalfHourVoice: (Boolean) -> Unit,
    onRequestRoadLocation: () -> Unit,
    onRefreshRoadNow: () -> Unit,
    onTestSpeakTimeNow: () -> Unit,
    onToggleColoredIcons: (Boolean) -> Unit,
    onSelectQuickAppsMode: (NavQuickAppsMode) -> Unit,
    onSelectRecentCount: (Int) -> Unit,
    onPickPinnedApp: (Int, String) -> Unit,
    onRemovePinnedApp: (String) -> Unit,
    onMovePinnedApp: (Int, Int) -> Unit,
    onToggleSplitPairEnabled: (Boolean) -> Unit,
    onSelectSplitPairPos: (NavSplitPairShortcutPosition) -> Unit,
    onPickSplitPairPrimary: (String) -> Unit,
    onPickSplitPairSecondary: (String) -> Unit,
    onSwapSplitPair: () -> Unit,
    onTestSplitPair: () -> Unit,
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
    val cfg = LocalConfiguration.current
    val isWideCockpit = cfg.screenWidthDp >= 720
    var pickerSlotIndex by remember { mutableStateOf<Int?>(null) }
    var splitPickerRole by remember { mutableStateOf<Int?>(null) } // 0 = left/top, 1 = right/bottom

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

    splitPickerRole?.let { role ->
        PinnedAppPickerDialog(
            title = stringResource(
                if (role == 0) R.string.picker_split_primary_title
                else R.string.picker_split_secondary_title
            ),
            installedApps = state.installedApps,
            highlightedPackages = listOfNotNull(state.effectiveSplitPair.first, state.effectiveSplitPair.second),
            onPick = { pkg ->
                if (role == 0) onPickSplitPairPrimary(pkg) else onPickSplitPairSecondary(pkg)
                splitPickerRole = null
            },
            onDismiss = { splitPickerRole = null }
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(CockpitColors.BgPrimary)
            .padding(horizontal = if (isWideCockpit) 20.dp else 14.dp, vertical = 12.dp)
    ) {
        CockpitHeaderRow(state = state)
        Spacer(Modifier.height(12.dp))

        if (isWideCockpit) {
            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Column(
                    modifier = Modifier
                        .weight(0.45f)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    StatusAndActivationCard(
                        state = state,
                        onOpenAccessibility = onOpenAccessibility,
                        onOpenAppInfo = onOpenAppInfo,
                        onRequestBatteryIgnore = onRequestBatteryIgnore,
                        onToggleBarEnabled = onToggleBarEnabled,
                        onExpandNow = onExpandNow
                    )
                    LivePreviewCard(
                        state = state,
                        onTestAction = onTestAction
                    )
                    GesturesTipCard()
                    AuthorFooterCard(
                        state = state,
                        onUpdateButtonClick = onAuthorUpdateButton
                    )
                }
                Column(
                    modifier = Modifier
                        .weight(0.55f)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    PositionAndStyleCard(
                        settings = state.settings,
                        onSelectDockEdge = onSelectDockEdge,
                        onSelectBarAlignment = onSelectBarAlignment,
                        onSelectBarStyle = onSelectBarStyle,
                        onSelectThemeMode = onSelectThemeMode
                    )
                    SmartButtonsCard(
                        settings = state.settings,
                        defaultLauncherLabel = state.defaultLauncherLabel,
                        installedApps = state.installedApps,
                        effectivePinnedPackages = state.effectivePinnedPackages,
                        onSelectKeyLayoutMode = onSelectKeyLayoutMode,
                        onSelectButtonOrder = onSelectButtonOrder,
                        onToggleAllApps = onToggleAllApps,
                        onSelectAllAppsBehavior = onSelectAllAppsBehavior,
                        onToggleColoredIcons = onToggleColoredIcons,
                        onSelectQuickAppsMode = onSelectQuickAppsMode,
                        onSelectRecentCount = onSelectRecentCount,
                        onOpenSlotPicker = { pickerSlotIndex = it },
                        onRemovePinnedApp = onRemovePinnedApp,
                        onMovePinnedApp = onMovePinnedApp,
                        onToggleDoubleTapRecents = onToggleDoubleTapRecents,
                        onSelectHomeLongPress = onSelectHomeLongPress
                    )
                    ClockRoadHolidayVoiceCard(
                        settings = state.settings,
                        isServiceReady = state.isNavBarReady,
                        roadLabel = state.roadLabel,
                        hasLocationPermission = state.hasLocationPermission,
                        onToggleClock = onToggleClock,
                        onSelectTopBannerMode = onSelectTopBannerMode,
                        onFlipIntervalChange = onClockFlipIntervalChange,
                        onToggleHalfHourVoice = onToggleHalfHourVoice,
                        onRequestLocation = onRequestRoadLocation,
                        onRefreshRoad = onRefreshRoadNow,
                        onTestSpeakTime = onTestSpeakTimeNow
                    )
                    SplitPairCard(
                        settings = state.settings,
                        isServiceReady = state.isNavBarReady,
                        installedApps = state.installedApps,
                        splitPair = state.effectiveSplitPair,
                        onToggleEnabled = onToggleSplitPairEnabled,
                        onSelectPosition = onSelectSplitPairPos,
                        onOpenPrimaryPicker = { splitPickerRole = 0 },
                        onOpenSecondaryPicker = { splitPickerRole = 1 },
                        onSwap = onSwapSplitPair,
                        onTestLaunch = onTestSplitPair
                    )
                    SmartAvoidanceCard(
                        settings = state.settings,
                        onSelectVisibilityMode = onSelectVisibilityMode,
                        onAutoHideDelayChange = onAutoHideDelayChange,
                        onToggleAutoDodgeKeyboard = onToggleAutoDodgeKeyboard
                    )
                    ErgonomicsCard(
                        settings = state.settings,
                        onThicknessChange = onThicknessChange,
                        onIconSizeChange = onIconSizeChange,
                        onSpacingChange = onSpacingChange,
                        onOpacityChange = onOpacityChange,
                        onToggleCollapseButton = onToggleCollapseButton,
                        onToggleHaptic = onToggleHaptic,
                        onResetDefaults = onResetDefaults
                    )
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                StatusAndActivationCard(
                    state = state,
                    onOpenAccessibility = onOpenAccessibility,
                    onOpenAppInfo = onOpenAppInfo,
                    onRequestBatteryIgnore = onRequestBatteryIgnore,
                    onToggleBarEnabled = onToggleBarEnabled,
                    onExpandNow = onExpandNow
                )
                LivePreviewCard(
                    state = state,
                    onTestAction = onTestAction
                )
                PositionAndStyleCard(
                    settings = state.settings,
                    onSelectDockEdge = onSelectDockEdge,
                    onSelectBarAlignment = onSelectBarAlignment,
                    onSelectBarStyle = onSelectBarStyle,
                    onSelectThemeMode = onSelectThemeMode
                )
                SmartButtonsCard(
                    settings = state.settings,
                    defaultLauncherLabel = state.defaultLauncherLabel,
                    installedApps = state.installedApps,
                    effectivePinnedPackages = state.effectivePinnedPackages,
                    onSelectKeyLayoutMode = onSelectKeyLayoutMode,
                    onSelectButtonOrder = onSelectButtonOrder,
                    onToggleAllApps = onToggleAllApps,
                    onSelectAllAppsBehavior = onSelectAllAppsBehavior,
                    onToggleColoredIcons = onToggleColoredIcons,
                    onSelectQuickAppsMode = onSelectQuickAppsMode,
                    onSelectRecentCount = onSelectRecentCount,
                    onOpenSlotPicker = { pickerSlotIndex = it },
                    onRemovePinnedApp = onRemovePinnedApp,
                    onMovePinnedApp = onMovePinnedApp,
                    onToggleDoubleTapRecents = onToggleDoubleTapRecents,
                    onSelectHomeLongPress = onSelectHomeLongPress
                )
                ClockRoadHolidayVoiceCard(
                    settings = state.settings,
                    isServiceReady = state.isNavBarReady,
                    roadLabel = state.roadLabel,
                    hasLocationPermission = state.hasLocationPermission,
                    onToggleClock = onToggleClock,
                    onSelectTopBannerMode = onSelectTopBannerMode,
                    onFlipIntervalChange = onClockFlipIntervalChange,
                    onToggleHalfHourVoice = onToggleHalfHourVoice,
                    onRequestLocation = onRequestRoadLocation,
                    onRefreshRoad = onRefreshRoadNow,
                    onTestSpeakTime = onTestSpeakTimeNow
                )
                SplitPairCard(
                    settings = state.settings,
                    isServiceReady = state.isNavBarReady,
                    installedApps = state.installedApps,
                    splitPair = state.effectiveSplitPair,
                    onToggleEnabled = onToggleSplitPairEnabled,
                    onSelectPosition = onSelectSplitPairPos,
                    onOpenPrimaryPicker = { splitPickerRole = 0 },
                    onOpenSecondaryPicker = { splitPickerRole = 1 },
                    onSwap = onSwapSplitPair,
                    onTestLaunch = onTestSplitPair
                )
                SmartAvoidanceCard(
                    settings = state.settings,
                    onSelectVisibilityMode = onSelectVisibilityMode,
                    onAutoHideDelayChange = onAutoHideDelayChange,
                    onToggleAutoDodgeKeyboard = onToggleAutoDodgeKeyboard
                )
                ErgonomicsCard(
                    settings = state.settings,
                    onThicknessChange = onThicknessChange,
                    onIconSizeChange = onIconSizeChange,
                    onSpacingChange = onSpacingChange,
                    onOpacityChange = onOpacityChange,
                    onToggleCollapseButton = onToggleCollapseButton,
                    onToggleHaptic = onToggleHaptic,
                    onResetDefaults = onResetDefaults
                )
                GesturesTipCard()
                AuthorFooterCard(
                    state = state,
                    onUpdateButtonClick = onAuthorUpdateButton
                )
            }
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
            shape = RoundedCornerShape(22.dp),
            color = CockpitColors.SurfaceCard,
            border = BorderStroke(1.dp, CockpitColors.SurfaceStroke)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = title,
                        color = CockpitColors.TextPrimary,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.cd_close_drawer),
                            tint = CockpitColors.TextSecondary
                        )
                    }
                }
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = {
                        Text(
                            text = stringResource(R.string.all_apps_search_hint),
                            color = CockpitColors.TextSecondary,
                            fontSize = 13.sp
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            tint = CockpitColors.TextSecondary
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = CockpitColors.AccentCyan,
                        unfocusedBorderColor = CockpitColors.SurfaceStroke,
                        focusedTextColor = CockpitColors.TextPrimary,
                        unfocusedTextColor = CockpitColors.TextPrimary,
                        focusedContainerColor = CockpitColors.SurfaceElevated,
                        unfocusedContainerColor = CockpitColors.SurfaceElevated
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
                            color = if (isPinned) CockpitColors.AccentPrimary.copy(alpha = 0.22f) else CockpitColors.SurfaceElevated,
                            border = BorderStroke(
                                width = if (isPinned) 1.5.dp else 1.dp,
                                color = if (isPinned) CockpitColors.AccentCyan else CockpitColors.SurfaceStroke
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
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                )
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = app.label,
                                    color = CockpitColors.TextPrimary,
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
private fun CockpitHeaderRow(state: NavDashboardUiState) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.weight(1f)
        ) {
            Image(
                painter = painterResource(R.drawable.ic_launcher_fg),
                contentDescription = stringResource(R.string.app_name),
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFF0A111F))
            )
            Column {
                Text(
                    text = stringResource(R.string.app_name),
                    color = CockpitColors.TextPrimary,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
                Text(
                    text = stringResource(R.string.app_subtitle),
                    color = CockpitColors.TextSecondary,
                    fontSize = 12.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        val active = state.isNavBarReady && state.settings.barEnabled
        Surface(
            shape = RoundedCornerShape(999.dp),
            color = if (active) CockpitColors.SuccessGreen.copy(alpha = 0.16f) else CockpitColors.WarningAmber.copy(alpha = 0.16f),
            border = BorderStroke(
                1.dp,
                if (active) CockpitColors.SuccessGreen.copy(alpha = 0.5f) else CockpitColors.WarningAmber.copy(alpha = 0.5f)
            )
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(if (active) CockpitColors.SuccessGreen else CockpitColors.WarningAmber)
                )
                Text(
                    text = if (active) "ON" else "OFF",
                    color = if (active) CockpitColors.SuccessGreen else CockpitColors.WarningAmber,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun StatusAndActivationCard(
    state: NavDashboardUiState,
    onOpenAccessibility: () -> Unit,
    onOpenAppInfo: () -> Unit,
    onRequestBatteryIgnore: () -> Unit,
    onToggleBarEnabled: (Boolean) -> Unit,
    onExpandNow: () -> Unit
) {
    val isReady = state.isNavBarReady
    val statusText = when {
        !isReady -> stringResource(R.string.status_inactive)
        !state.settings.barEnabled -> stringResource(R.string.status_paused_bar)
        else -> stringResource(R.string.status_active)
    }
    val statusColor = when {
        !isReady -> CockpitColors.WarningAmber
        !state.settings.barEnabled -> CockpitColors.TextSecondary
        else -> CockpitColors.SuccessGreen
    }

    CockpitCard {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = if (isReady) Icons.Rounded.CheckCircle else Icons.Rounded.WarningAmber,
                contentDescription = null,
                tint = statusColor,
                modifier = Modifier.size(26.dp)
            )
            Text(
                text = statusText,
                color = CockpitColors.TextPrimary,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
        }

        if (!isReady) {
            Spacer(Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.status_hint_inactive),
                color = CockpitColors.TextSecondary,
                fontSize = 13.sp,
                lineHeight = 18.sp
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.status_hint_restricted),
                color = CockpitColors.AccentCyan,
                fontSize = 12.sp,
                lineHeight = 17.sp
            )
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onOpenAccessibility,
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = CockpitColors.AccentPrimary)
                ) {
                    Text(
                        text = stringResource(R.string.btn_open_accessibility),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                OutlinedButton(
                    onClick = onOpenAppInfo,
                    modifier = Modifier.height(50.dp),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, CockpitColors.SurfaceStroke)
                ) {
                    Text(
                        text = stringResource(R.string.btn_app_info),
                        color = CockpitColors.TextPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        } else {
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = stringResource(R.string.label_show_bar),
                    color = CockpitColors.TextPrimary,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.Medium
                )
                Switch(
                    checked = state.settings.barEnabled,
                    onCheckedChange = onToggleBarEnabled,
                    colors = SwitchDefaults.colors(checkedTrackColor = CockpitColors.AccentPrimary)
                )
            }

            if (state.settings.isCollapsed && state.settings.barEnabled) {
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = stringResource(R.string.label_collapsed_now),
                        color = CockpitColors.AccentCyan,
                        fontSize = 13.sp
                    )
                    Button(
                        onClick = onExpandNow,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = CockpitColors.AccentPrimary)
                    ) {
                        Text(stringResource(R.string.btn_expand_now), fontSize = 13.sp)
                    }
                }
            }

            Spacer(Modifier.height(8.dp))
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = CockpitColors.SurfaceElevated,
                border = BorderStroke(
                    1.dp,
                    if (state.isIgnoringBatteryOptimizations) {
                        CockpitColors.SuccessGreen.copy(alpha = 0.45f)
                    } else {
                        CockpitColors.AccentCyan.copy(alpha = 0.45f)
                    }
                )
            ) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Shield,
                            contentDescription = null,
                            tint = if (state.isIgnoringBatteryOptimizations) CockpitColors.SuccessGreen else CockpitColors.AccentCyan,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = stringResource(
                                if (state.isIgnoringBatteryOptimizations) R.string.keep_alive_active_title
                                else R.string.keep_alive_prompt_title
                            ),
                            color = CockpitColors.TextPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.keep_alive_hint),
                        color = CockpitColors.TextSecondary,
                        fontSize = 11.5.sp,
                        lineHeight = 16.sp
                    )
                    if (!state.isIgnoringBatteryOptimizations) {
                        Spacer(Modifier.height(8.dp))
                        Button(
                            onClick = onRequestBatteryIgnore,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(40.dp),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = CockpitColors.AccentPrimary)
                        ) {
                            Text(
                                text = stringResource(R.string.btn_allow_keep_alive),
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(8.dp))
            OutlinedButton(
                onClick = onOpenAccessibility,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, CockpitColors.SurfaceStroke)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Settings,
                    contentDescription = null,
                    tint = CockpitColors.TextSecondary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.btn_accessibility_settings),
                    color = CockpitColors.TextSecondary,
                    fontSize = 13.sp
                )
            }
        }

        state.serviceError?.let { err ->
            Spacer(Modifier.height(8.dp))
            Text(text = err, color = CockpitColors.WarningAmber, fontSize = 12.sp)
        }
    }
}

@Composable
private fun SmartAvoidanceCard(
    settings: NavSettings,
    onSelectVisibilityMode: (NavVisibilityMode) -> Unit,
    onAutoHideDelayChange: (Int) -> Unit,
    onToggleAutoDodgeKeyboard: (Boolean) -> Unit
) {
    CockpitCard {
        SectionTitle(stringResource(R.string.section_smart_avoidance))
        Spacer(Modifier.height(4.dp))
        Text(
            text = stringResource(R.string.android_resize_honest_note),
            color = CockpitColors.TextSecondary,
            fontSize = 12.sp,
            lineHeight = 17.sp
        )
        Spacer(Modifier.height(10.dp))

        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SelectChip(
                text = stringResource(R.string.vis_auto_peek_slim),
                selected = settings.visibilityMode == NavVisibilityMode.AUTO_PEEK_SLIM,
                onClick = { onSelectVisibilityMode(NavVisibilityMode.AUTO_PEEK_SLIM) }
            )
            SelectChip(
                text = stringResource(R.string.vis_always_visible),
                selected = settings.visibilityMode == NavVisibilityMode.ALWAYS_VISIBLE,
                onClick = { onSelectVisibilityMode(NavVisibilityMode.ALWAYS_VISIBLE) }
            )
        }

        if (settings.visibilityMode == NavVisibilityMode.AUTO_PEEK_SLIM) {
            Spacer(Modifier.height(10.dp))
            TuningSlider(
                label = stringResource(R.string.slider_auto_hide_sec, settings.autoHideDelaySec),
                value = settings.autoHideDelaySec.toFloat(),
                range = NavSettings.MIN_AUTO_HIDE_SEC.toFloat()..NavSettings.MAX_AUTO_HIDE_SEC.toFloat(),
                onValueChange = { onAutoHideDelayChange(it.roundToInt()) }
            )
        } else {
            Spacer(Modifier.height(8.dp))
        }

        SwitchSettingRow(
            title = stringResource(R.string.toggle_auto_dodge_keyboard),
            checked = settings.autoDodgeKeyboard,
            onCheckedChange = onToggleAutoDodgeKeyboard
        )
    }
}

@Composable
private fun LivePreviewCard(
    state: NavDashboardUiState,
    onTestAction: (NavAction) -> Unit
) {
    val settings = state.settings
    CockpitCard {
        Text(
            text = stringResource(R.string.section_preview),
            color = CockpitColors.TextPrimary,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = stringResource(
                if (state.isNavBarReady) R.string.preview_caption_active
                else R.string.preview_caption_inactive
            ),
            color = CockpitColors.TextSecondary,
            fontSize = 12.sp
        )
        Spacer(Modifier.height(10.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(175.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(
                    Brush.linearGradient(
                        listOf(Color(0xFF1F3B2C), Color(0xFF4B7F36), Color(0xFF28492A))
                    )
                )
        ) {
            Surface(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(14.dp),
                shape = RoundedCornerShape(14.dp),
                color = Color(0xB89A5B25)
            ) {
                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                    Text(
                        text = stringResource(R.string.preview_wallpaper_title),
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = stringResource(R.string.preview_wallpaper_sub),
                        color = Color(0xFFE5E7EB),
                        fontSize = 11.sp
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

            Box(
                modifier = Modifier
                    .align(barAlign)
                    .let { base ->
                        if (settings.barStyle == NavBarStyle.CAPSULE_PILL || settings.dockEdge == NavDockEdge.FLOATING) {
                            base.padding(8.dp)
                        } else {
                            base
                        }
                    }
            ) {
                PreviewNavBar(
                    settings = settings,
                    installedApps = state.installedApps,
                    pinnedPackages = state.effectivePinnedPackages,
                    splitPair = state.effectiveSplitPair,
                    roadLabel = state.roadLabel,
                    onTestAction = onTestAction
                )
            }
        }
    }
}

@Composable
private fun PreviewNavBar(
    settings: NavSettings,
    installedApps: List<InstalledAppItem>,
    pinnedPackages: List<String>,
    splitPair: Pair<String?, String?>,
    roadLabel: String?,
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
    val strokeColor = when {
        isTransparent -> Color.Transparent
        isLight -> Color(0xFF111827).copy(alpha = 0.18f)
        else -> Color.White.copy(alpha = 0.22f)
    }
    val dividerColor = if (isLight && !isTransparent) Color(0xFF111827).copy(alpha = 0.18f) else Color.White.copy(alpha = 0.22f)

    val isVertical = settings.isVerticalBar()
    val isFullStrip = settings.barStyle == NavBarStyle.FULL_STRIP && settings.dockEdge != NavDockEdge.FLOATING
    val thickness = (settings.barThicknessDp * 0.72f).roundToInt().coerceIn(30, 54).dp
    val iconSize = (settings.iconSizeDp * 0.72f).roundToInt().coerceIn(13, 22).dp
    val primaryActions = settings.orderedPrimaryActions()
    val corner = if (isFullStrip || isTransparent) 0.dp else 18.dp
    val previewQuickApps = remember(installedApps, pinnedPackages, settings.recentAppsCount) {
        val map = installedApps.associateBy { it.packageName }
        pinnedPackages.take(settings.recentAppsCount).mapNotNull { map[it] }
    }
    val previewSplitItems = remember(installedApps, splitPair) {
        val map = installedApps.associateBy { it.packageName }
        (splitPair.first?.let { map[it] }) to (splitPair.second?.let { map[it] })
    }
    val showSplitBadge = settings.splitPairEnabled &&
        settings.splitPairShortcutPosition != NavSplitPairShortcutPosition.LONG_PRESS_ONLY
    val fallbackColors = listOf(Color(0xFF16A34A), Color(0xFFEA580C), Color(0xFFDC2626), Color(0xFF2563EB))
        .take(settings.recentAppsCount)

    Surface(
        shape = RoundedCornerShape(corner),
        color = bgColor,
        border = if (isTransparent) null else BorderStroke(1.dp, strokeColor),
        modifier = when {
            isVertical && isFullStrip -> Modifier
                .width(thickness)
                .fillMaxHeight()
            !isVertical && isFullStrip -> Modifier
                .fillMaxWidth()
                .height(thickness)
            isVertical -> Modifier.width(thickness)
            else -> Modifier.height(thickness)
        }
    ) {
        if (isVertical) {
            Column(
                modifier = Modifier
                    .let { if (isFullStrip) it.fillMaxHeight() else it.padding(vertical = 6.dp) }
                    .padding(horizontal = 3.dp),
                verticalArrangement = if (isFullStrip) Arrangement.SpaceEvenly else Arrangement.spacedBy(4.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (settings.showAllAppsButton) {
                    PreviewGlyphButton(
                        action = NavAction.ALL_APPS,
                        iconColor = previewActionColor(NavAction.ALL_APPS, settings.coloredIcons, monoColor),
                        hasGlow = settings.coloredIcons,
                        iconSize = iconSize,
                        compact = true,
                        onClick = { onTestAction(NavAction.ALL_APPS) }
                    )
                }
                primaryActions.forEach { action ->
                    PreviewGlyphButton(
                        action = action,
                        iconColor = previewActionColor(action, settings.coloredIcons, monoColor),
                        hasGlow = settings.coloredIcons,
                        iconSize = iconSize,
                        compact = true,
                        onClick = { onTestAction(action) }
                    )
                }
            }
        } else {
            Row(
                modifier = Modifier
                    .let { if (isFullStrip) it.fillMaxWidth() else it.padding(horizontal = 6.dp) }
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 6.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (settings.showAllAppsButton) {
                    PreviewGlyphButton(
                        action = NavAction.ALL_APPS,
                        iconColor = previewActionColor(NavAction.ALL_APPS, settings.coloredIcons, monoColor),
                        hasGlow = settings.coloredIcons,
                        iconSize = iconSize,
                        compact = true,
                        onClick = { onTestAction(NavAction.ALL_APPS) }
                    )
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 4.dp)
                            .size(width = 1.dp, height = 14.dp)
                            .background(dividerColor)
                    )
                }

                if (isFullStrip && settings.barAlignment == NavBarAlignment.CENTER) {
                    Spacer(Modifier.weight(1f))
                } else if (isFullStrip && settings.barAlignment == NavBarAlignment.RIGHT_CORNER) {
                    if (settings.recentAppsCount > 0) {
                        PreviewQuickAppsRow(previewQuickApps, fallbackColors)
                    }
                    if (showSplitBadge && settings.splitPairShortcutPosition == NavSplitPairShortcutPosition.NEAR_QUICK_APPS) {
                        Spacer(Modifier.width(5.dp))
                        PreviewSplitPairBadge(previewSplitItems)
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
                            iconColor = previewActionColor(action, settings.coloredIcons, monoColor),
                            hasGlow = settings.coloredIcons,
                            iconSize = iconSize,
                            compact = true,
                            onClick = { onTestAction(action) }
                        )
                    }
                    if (showSplitBadge && settings.splitPairShortcutPosition == NavSplitPairShortcutPosition.NEAR_NAV_KEYS) {
                        Spacer(Modifier.width(4.dp))
                        PreviewSplitPairBadge(previewSplitItems)
                    }
                }

                if (isFullStrip && settings.barAlignment == NavBarAlignment.LEFT_CORNER) {
                    Spacer(Modifier.weight(1f))
                    if (showSplitBadge && settings.splitPairShortcutPosition == NavSplitPairShortcutPosition.NEAR_QUICK_APPS) {
                        PreviewSplitPairBadge(previewSplitItems)
                        if (settings.recentAppsCount > 0) Spacer(Modifier.width(5.dp))
                    }
                    if (settings.recentAppsCount > 0) {
                        PreviewQuickAppsRow(previewQuickApps, fallbackColors)
                    }
                } else if (isFullStrip && settings.barAlignment == NavBarAlignment.CENTER) {
                    if (showSplitBadge && settings.splitPairShortcutPosition == NavSplitPairShortcutPosition.NEAR_QUICK_APPS) {
                        Spacer(Modifier.width(4.dp))
                        PreviewSplitPairBadge(previewSplitItems)
                    }
                    if (settings.recentAppsCount > 0) {
                        Box(
                            modifier = Modifier
                                .padding(horizontal = 4.dp)
                                .size(width = 1.dp, height = 14.dp)
                                .background(dividerColor)
                        )
                        PreviewQuickAppsRow(previewQuickApps, fallbackColors)
                    }
                    Spacer(Modifier.weight(1f))
                } else if (!isFullStrip) {
                    if (showSplitBadge && settings.splitPairShortcutPosition == NavSplitPairShortcutPosition.NEAR_QUICK_APPS) {
                        Spacer(Modifier.width(4.dp))
                        PreviewSplitPairBadge(previewSplitItems)
                    }
                    if (settings.recentAppsCount > 0) {
                        Box(
                            modifier = Modifier
                                .padding(horizontal = 4.dp)
                                .size(width = 1.dp, height = 14.dp)
                                .background(dividerColor)
                        )
                        PreviewQuickAppsRow(previewQuickApps, fallbackColors)
                    }
                }

                if (settings.showClock) {
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 4.dp)
                            .size(width = 1.dp, height = 14.dp)
                            .background(dividerColor)
                    )
                    val nowMs = System.currentTimeMillis()
                    val isEnglish = Locale.getDefault().language == "en"
                    val timeStr = ClockCyclePolicy.formatDigitalTime(nowMs)
                    val dateStr = ClockCyclePolicy.formatWeekdayDate(nowMs, isEnglish)
                    val dayColor = Color(
                        ClockCyclePolicy.weekdayColorHex(
                            ClockCyclePolicy.weekdayColorCategory(nowMs)
                        )
                    )
                    val topState = ClockCyclePolicy.resolveTopBanner(
                        mode = settings.topBannerMode,
                        roadName = roadLabel ?: if (settings.topBannerMode == TopBannerMode.ROAD_ONLY || settings.topBannerMode == TopBannerMode.SMART_AUTO) "PHẠM VĂN ĐỒNG · THỦ ĐỨC" else null,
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
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        if (topState.type != TopBannerSlotType.NONE) {
                            Text(
                                text = topState.text,
                                color = Color.White,
                                fontSize = 8.5.sp,
                                fontWeight = FontWeight.Black,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                style = subtitleStyle
                            )
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = timeStr,
                                color = monoColor,
                                fontSize = 15.5.sp,
                                fontWeight = FontWeight.Black,
                                fontFamily = FontFamily.Monospace,
                                style = subtitleStyle
                            )
                            Text(
                                text = dateStr,
                                color = dayColor,
                                fontSize = 15.5.sp,
                                fontWeight = FontWeight.Black,
                                fontFamily = FontFamily.Monospace,
                                style = subtitleStyle
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PreviewSplitPairBadge(pair: Pair<InstalledAppItem?, InstalledAppItem?>) {
    Surface(
        shape = CircleShape,
        color = Color(0x55111827),
        border = BorderStroke(1.dp, Color(0xFFC084FC).copy(alpha = 0.78f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            PreviewSplitMiniIcon(app = pair.first, fallbackColor = Color(0xFF16A34A))
            Box(
                modifier = Modifier
                    .size(width = 1.dp, height = 11.dp)
                    .background(Color(0xFFC084FC).copy(alpha = 0.85f))
            )
            PreviewSplitMiniIcon(app = pair.second, fallbackColor = Color(0xFFEA580C))
        }
    }
}

@Composable
private fun PreviewSplitMiniIcon(app: InstalledAppItem?, fallbackColor: Color) {
    if (app != null) {
        val bmp = remember(app.packageName) {
            app.icon.toBitmap(width = 40, height = 40).asImageBitmap()
        }
        Image(
            bitmap = bmp,
            contentDescription = app.label,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(13.dp)
                .clip(CircleShape)
        )
    } else {
        Box(
            modifier = Modifier
                .size(12.dp)
                .clip(CircleShape)
                .background(fallbackColor)
        )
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
                    modifier = Modifier
                        .size(18.dp)
                        .clip(CircleShape)
                )
            }
        } else {
            fallbackColors.forEach { color ->
                Box(
                    modifier = Modifier
                        .size(16.dp)
                        .clip(CircleShape)
                        .background(color)
                )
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
    iconColor: Color,
    hasGlow: Boolean,
    iconSize: Dp,
    compact: Boolean = false,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(width = if (compact) 26.dp else 40.dp, height = if (compact) 26.dp else 36.dp)
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(iconSize)) {
            val baseWidth = (size.minDimension * 0.125f).coerceAtLeast(2.2f)
            val outlineStroke = Stroke(
                width = baseWidth + 2.4f,
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
            val stroke = Stroke(
                width = baseWidth,
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
            val cx = size.width / 2f
            val cy = size.height / 2f
            val r = size.minDimension * 0.36f
            val backdropColor = Color(0xEB000000)

            fun drawBack(color: Color, s: Stroke) {
                val path = Path().apply {
                    moveTo(cx - r * 0.9f, cy)
                    lineTo(cx + r * 0.72f, cy - r * 0.92f)
                    lineTo(cx + r * 0.72f, cy + r * 0.92f)
                    close()
                }
                drawPath(path, color = color, style = s)
            }

            when (action) {
                NavAction.ALL_APPS -> {
                    val step = size.minDimension * 0.33f
                    val dot = (size.minDimension * 0.105f).coerceAtLeast(1.8f)
                    for (row in -1..1) {
                        for (col in -1..1) {
                            drawRoundRect(
                                color = backdropColor,
                                topLeft = Offset(cx + col * step - dot - 1.1f, cy + row * step - dot - 1.1f),
                                size = Size((dot + 1.1f) * 2f, (dot + 1.1f) * 2f),
                                cornerRadius = CornerRadius(dot * 0.45f, dot * 0.45f)
                            )
                            drawRoundRect(
                                color = iconColor,
                                topLeft = Offset(cx + col * step - dot, cy + row * step - dot),
                                size = Size(dot * 2f, dot * 2f),
                                cornerRadius = CornerRadius(dot * 0.45f, dot * 0.45f)
                            )
                        }
                    }
                }
                NavAction.BACK -> {
                    drawBack(backdropColor, outlineStroke)
                    drawBack(iconColor, stroke)
                }
                NavAction.HOME -> {
                    drawCircle(color = backdropColor, radius = r * 0.88f, style = outlineStroke)
                    drawCircle(color = iconColor, radius = r * 0.88f, style = stroke)
                }
                NavAction.SPLIT_SCREEN -> {
                    drawRoundRect(
                        color = backdropColor,
                        topLeft = Offset(cx - r * 0.82f, cy - r * 0.82f),
                        size = Size(r * 1.64f, r * 1.64f),
                        cornerRadius = CornerRadius(r * 0.3f, r * 0.3f),
                        style = outlineStroke
                    )
                    drawLine(
                        color = backdropColor,
                        start = Offset(cx, cy - r * 0.82f),
                        end = Offset(cx, cy + r * 0.82f),
                        strokeWidth = outlineStroke.width
                    )
                    drawRoundRect(
                        color = iconColor,
                        topLeft = Offset(cx - r * 0.82f, cy - r * 0.82f),
                        size = Size(r * 1.64f, r * 1.64f),
                        cornerRadius = CornerRadius(r * 0.3f, r * 0.3f),
                        style = stroke
                    )
                    drawLine(
                        color = iconColor,
                        start = Offset(cx, cy - r * 0.82f),
                        end = Offset(cx, cy + r * 0.82f),
                        strokeWidth = stroke.width
                    )
                }
                NavAction.RECENTS -> {
                    drawRoundRect(
                        color = backdropColor,
                        topLeft = Offset(cx - r * 0.82f, cy - r * 0.82f),
                        size = Size(r * 1.64f, r * 1.64f),
                        cornerRadius = CornerRadius(r * 0.32f, r * 0.32f),
                        style = outlineStroke
                    )
                    drawRoundRect(
                        color = iconColor,
                        topLeft = Offset(cx - r * 0.82f, cy - r * 0.82f),
                        size = Size(r * 1.64f, r * 1.64f),
                        cornerRadius = CornerRadius(r * 0.32f, r * 0.32f),
                        style = stroke
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PositionAndStyleCard(
    settings: NavSettings,
    onSelectDockEdge: (NavDockEdge) -> Unit,
    onSelectBarAlignment: (NavBarAlignment) -> Unit,
    onSelectBarStyle: (NavBarStyle) -> Unit,
    onSelectThemeMode: (NavThemeMode) -> Unit
) {
    CockpitCard {
        SectionTitle(stringResource(R.string.section_position_style))
        Spacer(Modifier.height(10.dp))

        SubLabel(stringResource(R.string.label_dock_edge))
        Spacer(Modifier.height(6.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SelectChip(
                text = stringResource(R.string.edge_bottom),
                selected = settings.dockEdge == NavDockEdge.BOTTOM,
                onClick = { onSelectDockEdge(NavDockEdge.BOTTOM) }
            )
            SelectChip(
                text = stringResource(R.string.edge_left),
                selected = settings.dockEdge == NavDockEdge.LEFT,
                onClick = { onSelectDockEdge(NavDockEdge.LEFT) }
            )
            SelectChip(
                text = stringResource(R.string.edge_right),
                selected = settings.dockEdge == NavDockEdge.RIGHT,
                onClick = { onSelectDockEdge(NavDockEdge.RIGHT) }
            )
            SelectChip(
                text = stringResource(R.string.edge_floating),
                selected = settings.dockEdge == NavDockEdge.FLOATING,
                onClick = { onSelectDockEdge(NavDockEdge.FLOATING) }
            )
        }

        if (settings.dockEdge == NavDockEdge.FLOATING) {
            Spacer(Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.hint_floating_drag),
                color = CockpitColors.AccentCyan,
                fontSize = 12.sp
            )
        } else {
            Spacer(Modifier.height(12.dp))
            SubLabel(stringResource(R.string.label_bar_alignment))
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SelectChip(
                    text = stringResource(R.string.align_left_corner),
                    selected = settings.barAlignment == NavBarAlignment.LEFT_CORNER,
                    onClick = { onSelectBarAlignment(NavBarAlignment.LEFT_CORNER) }
                )
                SelectChip(
                    text = stringResource(R.string.align_center),
                    selected = settings.barAlignment == NavBarAlignment.CENTER,
                    onClick = { onSelectBarAlignment(NavBarAlignment.CENTER) }
                )
                SelectChip(
                    text = stringResource(R.string.align_right_corner),
                    selected = settings.barAlignment == NavBarAlignment.RIGHT_CORNER,
                    onClick = { onSelectBarAlignment(NavBarAlignment.RIGHT_CORNER) }
                )
            }
        }

        Spacer(Modifier.height(12.dp))
        SubLabel(stringResource(R.string.label_bar_style))
        Spacer(Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SelectChip(
                text = stringResource(R.string.style_full_strip),
                selected = settings.barStyle == NavBarStyle.FULL_STRIP,
                onClick = { onSelectBarStyle(NavBarStyle.FULL_STRIP) }
            )
            SelectChip(
                text = stringResource(R.string.style_capsule),
                selected = settings.barStyle == NavBarStyle.CAPSULE_PILL,
                onClick = { onSelectBarStyle(NavBarStyle.CAPSULE_PILL) }
            )
        }

        Spacer(Modifier.height(12.dp))
        SubLabel(stringResource(R.string.label_theme_mode))
        Spacer(Modifier.height(6.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SelectChip(
                text = stringResource(R.string.theme_transparent),
                selected = settings.themeMode == NavThemeMode.TRANSPARENT,
                onClick = { onSelectThemeMode(NavThemeMode.TRANSPARENT) }
            )
            SelectChip(
                text = stringResource(R.string.theme_dark),
                selected = settings.themeMode == NavThemeMode.DARK_COCKPIT,
                onClick = { onSelectThemeMode(NavThemeMode.DARK_COCKPIT) }
            )
            SelectChip(
                text = stringResource(R.string.theme_light),
                selected = settings.themeMode == NavThemeMode.LIGHT_DAY,
                onClick = { onSelectThemeMode(NavThemeMode.LIGHT_DAY) }
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SmartButtonsCard(
    settings: NavSettings,
    defaultLauncherLabel: String?,
    installedApps: List<InstalledAppItem>,
    effectivePinnedPackages: List<String>,
    onSelectKeyLayoutMode: (NavKeyLayoutMode) -> Unit,
    onSelectButtonOrder: (NavButtonOrder) -> Unit,
    onToggleAllApps: (Boolean) -> Unit,
    onSelectAllAppsBehavior: (NavAllAppsBehavior) -> Unit,
    onToggleColoredIcons: (Boolean) -> Unit,
    onSelectQuickAppsMode: (NavQuickAppsMode) -> Unit,
    onSelectRecentCount: (Int) -> Unit,
    onOpenSlotPicker: (Int) -> Unit,
    onRemovePinnedApp: (String) -> Unit,
    onMovePinnedApp: (Int, Int) -> Unit,
    onToggleDoubleTapRecents: (Boolean) -> Unit,
    onSelectHomeLongPress: (NavHomeLongPressAction) -> Unit
) {
    CockpitCard {
        SectionTitle(stringResource(R.string.section_buttons))
        Spacer(Modifier.height(10.dp))

        SubLabel(stringResource(R.string.label_key_layout))
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SelectChip(
                text = stringResource(R.string.keys_four_mode),
                selected = settings.keyLayoutMode == NavKeyLayoutMode.FOUR_KEYS,
                onClick = { onSelectKeyLayoutMode(NavKeyLayoutMode.FOUR_KEYS) }
            )
            SelectChip(
                text = stringResource(R.string.keys_three_mode),
                selected = settings.keyLayoutMode == NavKeyLayoutMode.THREE_KEYS,
                onClick = { onSelectKeyLayoutMode(NavKeyLayoutMode.THREE_KEYS) }
            )
        }

        Spacer(Modifier.height(12.dp))
        SubLabel(stringResource(R.string.label_button_order))
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SelectChip(
                text = stringResource(R.string.order_standard),
                selected = settings.buttonOrder == NavButtonOrder.BACK_HOME_THIRD,
                onClick = { onSelectButtonOrder(NavButtonOrder.BACK_HOME_THIRD) }
            )
            SelectChip(
                text = stringResource(R.string.order_reversed),
                selected = settings.buttonOrder == NavButtonOrder.THIRD_HOME_BACK,
                onClick = { onSelectButtonOrder(NavButtonOrder.THIRD_HOME_BACK) }
            )
        }

        Spacer(Modifier.height(12.dp))
        SwitchSettingRow(
            title = stringResource(R.string.toggle_all_apps_button),
            checked = settings.showAllAppsButton,
            onCheckedChange = onToggleAllApps
        )

        if (settings.showAllAppsButton) {
            Spacer(Modifier.height(6.dp))
            SubLabel(stringResource(R.string.label_all_apps_behavior))
            Spacer(Modifier.height(6.dp))
            val defaultLabelText = if (!defaultLauncherLabel.isNullOrBlank()) {
                stringResource(R.string.all_apps_default_launcher, defaultLauncherLabel)
            } else {
                stringResource(R.string.all_apps_default_launcher_generic)
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SelectChip(
                    text = defaultLabelText,
                    selected = settings.allAppsBehavior == NavAllAppsBehavior.DEFAULT_LAUNCHER_FIRST,
                    onClick = { onSelectAllAppsBehavior(NavAllAppsBehavior.DEFAULT_LAUNCHER_FIRST) }
                )
                SelectChip(
                    text = stringResource(R.string.all_apps_nav_grid),
                    selected = settings.allAppsBehavior == NavAllAppsBehavior.NAV_CONNECT_GRID,
                    onClick = { onSelectAllAppsBehavior(NavAllAppsBehavior.NAV_CONNECT_GRID) }
                )
            }
            Spacer(Modifier.height(8.dp))
        }

        SwitchSettingRow(
            title = stringResource(R.string.toggle_colored_icons),
            checked = settings.coloredIcons,
            onCheckedChange = onToggleColoredIcons
        )

        Spacer(Modifier.height(12.dp))
        SubLabel(stringResource(R.string.label_quick_apps_mode))
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SelectChip(
                text = stringResource(R.string.quick_mode_pinned),
                selected = settings.quickAppsMode == NavQuickAppsMode.PINNED && settings.recentAppsCount > 0,
                onClick = { onSelectQuickAppsMode(NavQuickAppsMode.PINNED) }
            )
            SelectChip(
                text = stringResource(R.string.quick_mode_recent),
                selected = settings.quickAppsMode == NavQuickAppsMode.RECENT && settings.recentAppsCount > 0,
                onClick = { onSelectQuickAppsMode(NavQuickAppsMode.RECENT) }
            )
            SelectChip(
                text = stringResource(R.string.recent_count_off),
                selected = settings.recentAppsCount == 0,
                onClick = { onSelectRecentCount(0) }
            )
        }

        if (settings.recentAppsCount > 0) {
            Spacer(Modifier.height(10.dp))
            SubLabel(stringResource(R.string.label_recent_apps_count))
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SelectChip(
                    text = stringResource(R.string.recent_count_3),
                    selected = settings.recentAppsCount == 3,
                    onClick = { onSelectRecentCount(3) }
                )
                SelectChip(
                    text = stringResource(R.string.recent_count_4),
                    selected = settings.recentAppsCount == 4,
                    onClick = { onSelectRecentCount(4) }
                )
            }

            if (settings.quickAppsMode == NavQuickAppsMode.PINNED) {
                Spacer(Modifier.height(10.dp))
                PinnedAppsSlotsEditor(
                    slotCount = settings.recentAppsCount,
                    installedApps = installedApps,
                    pinnedPackages = effectivePinnedPackages,
                    onOpenSlotPicker = onOpenSlotPicker,
                    onRemovePinnedApp = onRemovePinnedApp,
                    onMovePinnedApp = onMovePinnedApp
                )
            }
        }

        Spacer(Modifier.height(12.dp))
        SwitchSettingRow(
            title = stringResource(R.string.toggle_double_tap_recents),
            checked = settings.doubleTapRecentsSwitch,
            onCheckedChange = onToggleDoubleTapRecents
        )

        Spacer(Modifier.height(10.dp))
        SubLabel(stringResource(R.string.label_home_long_press))
        Spacer(Modifier.height(6.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SelectChip(
                text = stringResource(R.string.home_hold_notifications),
                selected = settings.homeLongPressAction == NavHomeLongPressAction.NOTIFICATIONS,
                onClick = { onSelectHomeLongPress(NavHomeLongPressAction.NOTIFICATIONS) }
            )
            SelectChip(
                text = stringResource(R.string.home_hold_quick_settings),
                selected = settings.homeLongPressAction == NavHomeLongPressAction.QUICK_SETTINGS,
                onClick = { onSelectHomeLongPress(NavHomeLongPressAction.QUICK_SETTINGS) }
            )
            SelectChip(
                text = stringResource(R.string.home_hold_voice),
                selected = settings.homeLongPressAction == NavHomeLongPressAction.VOICE_ASSISTANT,
                onClick = { onSelectHomeLongPress(NavHomeLongPressAction.VOICE_ASSISTANT) }
            )
            SelectChip(
                text = stringResource(R.string.home_hold_nav_settings),
                selected = settings.homeLongPressAction == NavHomeLongPressAction.OPEN_NAV_SETTINGS,
                onClick = { onSelectHomeLongPress(NavHomeLongPressAction.OPEN_NAV_SETTINGS) }
            )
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
    val appMap = remember(installedApps) { installedApps.associateBy { it.packageName } }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = stringResource(R.string.hint_pinned_slots),
            color = CockpitColors.AccentCyan,
            fontSize = 12.sp
        )
        for (idx in 0 until slotCount) {
            val pkg = pinnedPackages.getOrNull(idx)
            val app = pkg?.let { appMap[it] }
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onOpenSlotPicker(idx) },
                shape = RoundedCornerShape(12.dp),
                color = CockpitColors.SurfaceElevated,
                border = BorderStroke(1.dp, CockpitColors.SurfaceStroke)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (app != null) {
                        val bmp = remember(app.packageName) {
                            app.icon.toBitmap(width = 72, height = 72).asImageBitmap()
                        }
                        Image(
                            bitmap = bmp,
                            contentDescription = app.label,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                        )
                        Text(
                            text = app.label,
                            color = CockpitColors.TextPrimary,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        if (idx > 0) {
                            IconButton(
                                onClick = { onMovePinnedApp(idx, -1) },
                                modifier = Modifier.size(30.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                                    contentDescription = stringResource(R.string.cd_move_left),
                                    tint = CockpitColors.TextSecondary
                                )
                            }
                        }
                        if (idx < pinnedPackages.lastIndex) {
                            IconButton(
                                onClick = { onMovePinnedApp(idx, 1) },
                                modifier = Modifier.size(30.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                    contentDescription = stringResource(R.string.cd_move_right),
                                    tint = CockpitColors.TextSecondary
                                )
                            }
                        }
                        IconButton(
                            onClick = { onRemovePinnedApp(app.packageName) },
                            modifier = Modifier.size(30.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = stringResource(R.string.cd_remove_pinned),
                                tint = CockpitColors.WarningAmber
                            )
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(CockpitColors.AccentPrimary.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = null,
                                tint = CockpitColors.AccentCyan,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Text(
                            text = stringResource(R.string.slot_pick_app, idx + 1),
                            color = CockpitColors.TextSecondary,
                            fontSize = 13.sp,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ClockRoadHolidayVoiceCard(
    settings: NavSettings,
    isServiceReady: Boolean,
    roadLabel: String?,
    hasLocationPermission: Boolean,
    onToggleClock: (Boolean) -> Unit,
    onSelectTopBannerMode: (TopBannerMode) -> Unit,
    onFlipIntervalChange: (Int) -> Unit,
    onToggleHalfHourVoice: (Boolean) -> Unit,
    onRequestLocation: () -> Unit,
    onRefreshRoad: () -> Unit,
    onTestSpeakTime: () -> Unit
) {
    CockpitCard {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Schedule,
                contentDescription = null,
                tint = CockpitColors.AccentCyan,
                modifier = Modifier.size(20.dp)
            )
            SectionTitle(stringResource(R.string.section_clock_road_voice))
        }
        Spacer(Modifier.height(6.dp))
        SwitchSettingRow(
            title = stringResource(R.string.toggle_clock_button),
            checked = settings.showClock,
            onCheckedChange = onToggleClock
        )
        if (settings.showClock) {
            Spacer(Modifier.height(6.dp))
            SubLabel(stringResource(R.string.label_top_banner_mode))
            Spacer(Modifier.height(6.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SelectChip(
                    text = stringResource(R.string.top_banner_smart_auto),
                    selected = settings.topBannerMode == TopBannerMode.SMART_AUTO,
                    onClick = { onSelectTopBannerMode(TopBannerMode.SMART_AUTO) }
                )
                SelectChip(
                    text = stringResource(R.string.top_banner_road_only),
                    selected = settings.topBannerMode == TopBannerMode.ROAD_ONLY,
                    onClick = { onSelectTopBannerMode(TopBannerMode.ROAD_ONLY) }
                )
                SelectChip(
                    text = stringResource(R.string.top_banner_holiday_only),
                    selected = settings.topBannerMode == TopBannerMode.HOLIDAY_ONLY,
                    onClick = { onSelectTopBannerMode(TopBannerMode.HOLIDAY_ONLY) }
                )
                SelectChip(
                    text = stringResource(R.string.top_banner_off),
                    selected = settings.topBannerMode == TopBannerMode.OFF,
                    onClick = { onSelectTopBannerMode(TopBannerMode.OFF) }
                )
            }

            if (settings.topBannerMode == TopBannerMode.SMART_AUTO) {
                Spacer(Modifier.height(6.dp))
                TuningSlider(
                    label = stringResource(R.string.slider_clock_flip_sec, settings.clockFlipIntervalSec),
                    value = settings.clockFlipIntervalSec.toFloat(),
                    range = NavSettings.MIN_CLOCK_FLIP_SEC.toFloat()..NavSettings.MAX_CLOCK_FLIP_SEC.toFloat(),
                    onValueChange = { onFlipIntervalChange(it.roundToInt()) }
                )
            }

            if (settings.topBannerMode == TopBannerMode.SMART_AUTO ||
                settings.topBannerMode == TopBannerMode.ROAD_ONLY
            ) {
                Spacer(Modifier.height(6.dp))
                val roadSummary = if (!roadLabel.isNullOrBlank()) {
                    stringResource(R.string.road_live_summary, roadLabel)
                } else {
                    stringResource(R.string.road_waiting_summary)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = roadSummary,
                        color = CockpitColors.AccentCyan,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedButton(
                        onClick = onRefreshRoad,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, CockpitColors.SurfaceStroke)
                    ) {
                        Text(stringResource(R.string.btn_refresh_road), fontSize = 12.sp, color = CockpitColors.TextPrimary)
                    }
                }
                if (!hasLocationPermission) {
                    Spacer(Modifier.height(6.dp))
                    OutlinedButton(
                        onClick = onRequestLocation,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, CockpitColors.AccentCyan.copy(alpha = 0.45f))
                    ) {
                        Text(
                            text = stringResource(R.string.btn_grant_road_location),
                            color = CockpitColors.AccentCyan,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(8.dp))
        SwitchSettingRow(
            title = stringResource(R.string.toggle_half_hour_voice),
            checked = settings.halfHourVoiceChime,
            onCheckedChange = onToggleHalfHourVoice
        )
        Text(
            text = stringResource(R.string.hint_half_hour_voice),
            color = CockpitColors.TextSecondary,
            fontSize = 12.sp,
            lineHeight = 17.sp
        )
        if (isServiceReady) {
            Spacer(Modifier.height(8.dp))
            OutlinedButton(
                onClick = onTestSpeakTime,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, CockpitColors.AccentCyan.copy(alpha = 0.55f))
            ) {
                Icon(
                    imageVector = Icons.Rounded.RecordVoiceOver,
                    contentDescription = null,
                    tint = CockpitColors.AccentCyan,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.btn_test_speak_time),
                    color = CockpitColors.TextPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SplitPairCard(
    settings: NavSettings,
    isServiceReady: Boolean,
    installedApps: List<InstalledAppItem>,
    splitPair: Pair<String?, String?>,
    onToggleEnabled: (Boolean) -> Unit,
    onSelectPosition: (NavSplitPairShortcutPosition) -> Unit,
    onOpenPrimaryPicker: () -> Unit,
    onOpenSecondaryPicker: () -> Unit,
    onSwap: () -> Unit,
    onTestLaunch: () -> Unit
) {
    val appMap = remember(installedApps) { installedApps.associateBy { it.packageName } }
    val primaryApp = splitPair.first?.let { appMap[it] }
    val secondaryApp = splitPair.second?.let { appMap[it] }

    CockpitCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Rounded.ViewAgenda,
                    contentDescription = null,
                    tint = Color(0xFFC084FC),
                    modifier = Modifier.size(20.dp)
                )
                SectionTitle(stringResource(R.string.section_split_pair))
            }
            Switch(
                checked = settings.splitPairEnabled,
                onCheckedChange = onToggleEnabled,
                colors = SwitchDefaults.colors(checkedTrackColor = CockpitColors.AccentPrimary)
            )
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = stringResource(R.string.split_pair_desc),
            color = CockpitColors.TextSecondary,
            fontSize = 12.sp,
            lineHeight = 17.sp
        )

        if (settings.splitPairEnabled) {
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SplitSlotChip(
                    slotTitle = stringResource(R.string.split_slot_left),
                    app = primaryApp,
                    modifier = Modifier.weight(1f),
                    onClick = onOpenPrimaryPicker
                )
                IconButton(
                    onClick = onSwap,
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(CockpitColors.TonalButtonBg)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SwapHoriz,
                        contentDescription = stringResource(R.string.cd_swap_split),
                        tint = CockpitColors.AccentCyan
                    )
                }
                SplitSlotChip(
                    slotTitle = stringResource(R.string.split_slot_right),
                    app = secondaryApp,
                    modifier = Modifier.weight(1f),
                    onClick = onOpenSecondaryPicker
                )
            }

            Spacer(Modifier.height(10.dp))
            SubLabel(stringResource(R.string.label_split_shortcut_pos))
            Spacer(Modifier.height(6.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SelectChip(
                    text = stringResource(R.string.split_pos_near_apps),
                    selected = settings.splitPairShortcutPosition == NavSplitPairShortcutPosition.NEAR_QUICK_APPS,
                    onClick = { onSelectPosition(NavSplitPairShortcutPosition.NEAR_QUICK_APPS) }
                )
                SelectChip(
                    text = stringResource(R.string.split_pos_near_nav),
                    selected = settings.splitPairShortcutPosition == NavSplitPairShortcutPosition.NEAR_NAV_KEYS,
                    onClick = { onSelectPosition(NavSplitPairShortcutPosition.NEAR_NAV_KEYS) }
                )
                SelectChip(
                    text = stringResource(R.string.split_pos_long_press),
                    selected = settings.splitPairShortcutPosition == NavSplitPairShortcutPosition.LONG_PRESS_ONLY,
                    onClick = { onSelectPosition(NavSplitPairShortcutPosition.LONG_PRESS_ONLY) }
                )
            }

            if (isServiceReady && primaryApp != null && secondaryApp != null) {
                Spacer(Modifier.height(10.dp))
                OutlinedButton(
                    onClick = onTestLaunch,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, Color(0xFFC084FC).copy(alpha = 0.65f))
                ) {
                    Text(
                        text = stringResource(R.string.btn_test_split_pair, primaryApp.label, secondaryApp.label),
                        color = CockpitColors.TextPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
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
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = CockpitColors.SurfaceElevated,
        border = BorderStroke(1.dp, CockpitColors.SurfaceStroke)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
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
                        .size(28.dp)
                        .clip(CircleShape)
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(CockpitColors.AccentPrimary.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        tint = CockpitColors.AccentCyan,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = slotTitle,
                    color = CockpitColors.TextSecondary,
                    fontSize = 10.5.sp,
                    maxLines = 1
                )
                Text(
                    text = app?.label ?: stringResource(R.string.split_slot_empty),
                    color = CockpitColors.TextPrimary,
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
private fun ErgonomicsCard(
    settings: NavSettings,
    onThicknessChange: (Int) -> Unit,
    onIconSizeChange: (Int) -> Unit,
    onSpacingChange: (Int) -> Unit,
    onOpacityChange: (Int) -> Unit,
    onToggleCollapseButton: (Boolean) -> Unit,
    onToggleHaptic: (Boolean) -> Unit,
    onResetDefaults: () -> Unit
) {
    CockpitCard {
        SectionTitle(stringResource(R.string.section_ergonomics))
        Spacer(Modifier.height(10.dp))

        TuningSlider(
            label = stringResource(R.string.slider_thickness, settings.barThicknessDp),
            value = settings.barThicknessDp.toFloat(),
            range = NavSettings.MIN_THICKNESS_DP.toFloat()..NavSettings.MAX_THICKNESS_DP.toFloat(),
            onValueChange = { onThicknessChange(it.roundToInt()) }
        )
        TuningSlider(
            label = stringResource(R.string.slider_icon_size, settings.iconSizeDp),
            value = settings.iconSizeDp.toFloat(),
            range = NavSettings.MIN_ICON_SIZE_DP.toFloat()..NavSettings.MAX_ICON_SIZE_DP.toFloat(),
            onValueChange = { onIconSizeChange(it.roundToInt()) }
        )
        TuningSlider(
            label = stringResource(R.string.slider_spacing, settings.buttonSpacingDp),
            value = settings.buttonSpacingDp.toFloat(),
            range = NavSettings.MIN_SPACING_DP.toFloat()..NavSettings.MAX_SPACING_DP.toFloat(),
            onValueChange = { onSpacingChange(it.roundToInt()) }
        )
        TuningSlider(
            label = stringResource(R.string.slider_opacity, settings.bgOpacityPercent),
            value = settings.bgOpacityPercent.toFloat(),
            range = NavSettings.MIN_OPACITY_PERCENT.toFloat()..NavSettings.MAX_OPACITY_PERCENT.toFloat(),
            onValueChange = { onOpacityChange(it.roundToInt()) }
        )

        Spacer(Modifier.height(6.dp))
        SwitchSettingRow(
            title = stringResource(R.string.toggle_collapse_btn),
            checked = settings.showCollapseButton,
            onCheckedChange = onToggleCollapseButton
        )
        SwitchSettingRow(
            title = stringResource(R.string.toggle_haptic),
            checked = settings.hapticEnabled,
            onCheckedChange = onToggleHaptic
        )

        Spacer(Modifier.height(10.dp))
        OutlinedButton(
            onClick = onResetDefaults,
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp),
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, CockpitColors.SurfaceStroke)
        ) {
            Icon(
                imageVector = Icons.Rounded.Refresh,
                contentDescription = null,
                tint = CockpitColors.TextSecondary,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = stringResource(R.string.btn_reset_defaults),
                color = CockpitColors.TextSecondary,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
private fun GesturesTipCard() {
    CockpitCard {
        SectionTitle(stringResource(R.string.section_gestures_tip))
        Spacer(Modifier.height(6.dp))
        Text(
            text = stringResource(R.string.gestures_tip_body),
            color = CockpitColors.TextSecondary,
            fontSize = 12.5.sp,
            lineHeight = 19.sp
        )
    }
}

@Composable
private fun AuthorFooterCard(
    state: NavDashboardUiState,
    onUpdateButtonClick: () -> Unit
) {
    val hasUpdate = state.availableUpdate != null
    CockpitCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Image(
                painter = painterResource(R.drawable.ic_launcher_fg),
                contentDescription = stringResource(R.string.app_name),
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFF0A111F))
            )
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = stringResource(R.string.app_name),
                        color = CockpitColors.TextPrimary,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = CockpitColors.AccentPrimary.copy(alpha = 0.16f)
                    ) {
                        Text(
                            text = "v${BuildConfig.VERSION_NAME}",
                            color = CockpitColors.AccentCyan,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                }
                Text(
                    text = stringResource(R.string.author_name_date, BuildConfig.BUILD_DATE),
                    color = CockpitColors.TextSecondary,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Button(
                onClick = onUpdateButtonClick,
                enabled = !state.isCheckingUpdate,
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (hasUpdate) CockpitColors.AccentPrimary else CockpitColors.TonalButtonBg,
                    contentColor = if (hasUpdate) Color.White else CockpitColors.TextPrimary
                ),
                modifier = Modifier.heightIn(min = 40.dp)
            ) {
                Text(
                    text = when {
                        state.isCheckingUpdate -> stringResource(R.string.btn_checking_update)
                        hasUpdate -> stringResource(R.string.btn_update_now)
                        else -> stringResource(R.string.btn_check_update)
                    },
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
        if (state.updateStatusMessage == "up_to_date" && !hasUpdate) {
            Spacer(Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.update_up_to_date),
                color = CockpitColors.SuccessGreen,
                fontSize = 11.5.sp
            )
        }
    }
}

@Composable
private fun ConnectUpdateDialog(
    update: AppReleaseUpdate,
    onUpdateClick: () -> Unit,
    onLaterClick: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onLaterClick,
        containerColor = Color(0xFF141821),
        titleContentColor = CockpitColors.TextPrimary,
        textContentColor = CockpitColors.TextSecondary,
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
                    color = CockpitColors.AccentCyan,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
                if (update.releaseNotes.isNotBlank()) {
                    Text(
                        text = update.releaseNotes,
                        color = CockpitColors.TextSecondary,
                        fontSize = 12.5.sp,
                        lineHeight = 18.sp
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onUpdateClick,
                colors = ButtonDefaults.buttonColors(containerColor = CockpitColors.AccentPrimary)
            ) {
                Text(stringResource(R.string.btn_update_now))
            }
        },
        dismissButton = {
            TextButton(onClick = onLaterClick) {
                Text(stringResource(R.string.btn_update_later), color = CockpitColors.TextSecondary)
            }
        }
    )
}

@Composable
private fun CockpitCard(content: @Composable () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = CockpitColors.SurfaceCard,
        border = BorderStroke(1.dp, CockpitColors.SurfaceStroke)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            content()
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        color = CockpitColors.TextPrimary,
        fontSize = 15.sp,
        fontWeight = FontWeight.Bold
    )
}

@Composable
private fun SubLabel(text: String) {
    Text(
        text = text,
        color = CockpitColors.TextSecondary,
        fontSize = 12.5.sp,
        fontWeight = FontWeight.Medium
    )
}

@Composable
private fun SelectChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .height(42.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = if (selected) CockpitColors.AccentPrimary.copy(alpha = 0.22f) else CockpitColors.TonalButtonBg,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) CockpitColors.AccentCyan else CockpitColors.SurfaceStroke
        )
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 14.dp)
        ) {
            Text(
                text = text,
                color = if (selected) CockpitColors.TextPrimary else CockpitColors.TextSecondary,
                fontSize = 13.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun TuningSlider(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = label,
            color = CockpitColors.TextPrimary,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium
        )
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = CockpitColors.AccentCyan,
                activeTrackColor = CockpitColors.AccentPrimary,
                inactiveTrackColor = CockpitColors.SurfaceElevated
            )
        )
    }
}

@Composable
private fun SwitchSettingRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title,
            color = CockpitColors.TextPrimary,
            fontSize = 13.5.sp,
            modifier = Modifier
                .weight(1f)
                .padding(end = 10.dp)
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedTrackColor = CockpitColors.AccentPrimary)
        )
    }
}
