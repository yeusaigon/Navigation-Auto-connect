package vn.connectopen.nav

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import vn.connectopen.nav.service.NavKeepAliveService
import vn.connectopen.nav.ui.NavDashboardScreen
import vn.connectopen.nav.ui.NavViewModel
import vn.connectopen.nav.ui.theme.NavConnectTheme

class MainActivity : ComponentActivity() {

    private val viewModel: NavViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val state by viewModel.uiState.collectAsState()
            var isAppleDark by rememberSaveable { mutableStateOf(true) }
            val lifecycleOwner = LocalLifecycleOwner.current
            val locationLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.RequestMultiplePermissions()
            ) { results ->
                val granted = results.values.any { it }
                viewModel.onLocationPermissionResult(granted)
            }

            DisposableEffect(lifecycleOwner) {
                val observer = LifecycleEventObserver { _, event ->
                    if (event == Lifecycle.Event.ON_RESUME) {
                        viewModel.refreshServiceStatus()
                    }
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
            }

            if (state.isNavBarReady && state.settings.barEnabled) {
                NavKeepAliveService.start(applicationContext)
            }

            NavConnectTheme(darkTheme = isAppleDark) {
                NavDashboardScreen(
                    state = state,
                    isDarkTheme = isAppleDark,
                    onToggleDarkTheme = { isAppleDark = !isAppleDark },
                    onOpenAccessibility = { openAccessibilitySettings() },
                    onOpenAppInfo = { openAppInfoSettings() },
                    onRequestBatteryIgnore = { requestIgnoreBatteryOptimizations() },
                    onToggleBarEnabled = { viewModel.setBarEnabled(it) },
                    onExpandNow = { viewModel.setCollapsed(false) },
                    onSelectDockEdge = { viewModel.setDockEdge(it) },
                    onSelectBarAlignment = { viewModel.setBarAlignment(it) },
                    onSelectBarStyle = { viewModel.setBarStyle(it) },
                    onSelectThemeMode = { viewModel.setThemeMode(it) },
                    onSelectVisibilityMode = { viewModel.setVisibilityMode(it) },
                    onAutoHideDelayChange = { viewModel.setAutoHideDelaySec(it) },
                    onToggleAutoDodgeKeyboard = { viewModel.setAutoDodgeKeyboard(it) },
                    onSelectKeyLayoutMode = { viewModel.setKeyLayoutMode(it) },
                    onSelectButtonOrder = { viewModel.setButtonOrder(it) },
                    onToggleAllApps = { viewModel.setShowAllAppsButton(it) },
                    onSelectAllAppsBehavior = { viewModel.setAllAppsBehavior(it) },
                    onToggleClock = { viewModel.setShowClock(it) },
                    onSelectTopBannerMode = { viewModel.setTopBannerMode(it) },
                    onClockFlipIntervalChange = { viewModel.setClockFlipIntervalSec(it) },
                    onToggleHalfHourVoice = { viewModel.setHalfHourVoiceChime(it) },
                    onRequestRoadLocation = {
                        locationLauncher.launch(
                            arrayOf(
                                Manifest.permission.ACCESS_FINE_LOCATION,
                                Manifest.permission.ACCESS_COARSE_LOCATION
                            )
                        )
                    },
                    onRefreshRoadNow = { viewModel.refreshRoadNow() },
                    onTestSpeakTimeNow = { viewModel.testSpeakTimeNow() },
                    onSelectIconPack = { viewModel.setIconPack(it) },
                    onToggleColoredIcons = { viewModel.setColoredIcons(it) },
                    onSelectQuickAppsMode = { viewModel.setQuickAppsMode(it) },
                    onSelectRecentCount = { viewModel.setRecentAppsCount(it) },
                    onPickPinnedApp = { slotIndex, pkg -> viewModel.setPinnedSlotApp(slotIndex, pkg) },
                    onRemovePinnedApp = { pkg -> viewModel.removePinnedApp(pkg) },
                    onMovePinnedApp = { index, delta -> viewModel.movePinnedApp(index, delta) },
                    onToggleSplitPairEnabled = { viewModel.setSplitPairEnabled(it) },
                    onSelectSplitPairPos = { viewModel.setSplitPairShortcutPosition(it) },
                    onPickSplitPairPrimary = { idx, pkg -> viewModel.setSplitPairPrimary(idx, pkg) },
                    onPickSplitPairSecondary = { idx, pkg -> viewModel.setSplitPairSecondary(idx, pkg) },
                    onSwapSplitPair = { idx -> viewModel.swapSplitPairApps(idx) },
                    onAddSplitPair = { viewModel.addSplitPairSlot() },
                    onRemoveSplitPair = { idx -> viewModel.removeSplitPairSlot(idx) },
                    onTestSplitPair = { idx -> viewModel.testSplitPair(idx) },
                    onToggleDoubleTapRecents = { viewModel.setDoubleTapRecentsSwitch(it) },
                    onSelectHomeLongPress = { viewModel.setHomeLongPressAction(it) },
                    onThicknessChange = { viewModel.setThicknessDp(it) },
                    onIconSizeChange = { viewModel.setIconSizeDp(it) },
                    onSpacingChange = { viewModel.setSpacingDp(it) },
                    onOpacityChange = { viewModel.setOpacityPercent(it) },
                    onToggleCollapseButton = { viewModel.setShowCollapseButton(it) },
                    onToggleHaptic = { viewModel.setHapticEnabled(it) },
                    onTestAction = { action -> viewModel.testAction(action) },
                    onResetDefaults = { viewModel.resetDefaults() },
                    onAuthorUpdateButton = { viewModel.openUpdateDialog() },
                    onDismissUpdateDialog = { viewModel.dismissUpdateDialog() },
                    onLaunchUpdateUrl = { url -> openUrl(url) },
                    modifier = Modifier.safeDrawingPadding()
                )
            }
        }
    }

    private fun openAccessibilitySettings() {
        runCatching {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        }
    }

    private fun openAppInfoSettings() {
        runCatching {
            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.fromParts("package", packageName, null)
            }
            startActivity(intent)
        }
    }

    private fun requestIgnoreBatteryOptimizations() {
        val launched = runCatching {
            val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                data = Uri.parse("package:$packageName")
            }
            startActivity(intent)
        }.isSuccess
        if (!launched) {
            runCatching {
                startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
            }
        }
    }

    private fun openUrl(url: String) {
        runCatching {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        }
    }
}
