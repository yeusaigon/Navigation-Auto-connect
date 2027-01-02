package vn.connectopen.nav

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import vn.connectopen.nav.service.NavKeepAliveService
import vn.connectopen.nav.ui.NavDashboardScreen
import vn.connectopen.nav.ui.NavViewModel
import vn.connectopen.nav.ui.theme.NavConnectTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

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
            val uiScope = rememberCoroutineScope()
            val locationLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.RequestMultiplePermissions()
            ) { results ->
                val granted = results.values.any { it }
                viewModel.onLocationPermissionResult(granted)
            }
            val exportBackupLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.CreateDocument("application/json")
            ) { uri ->
                if (uri == null) return@rememberLauncherForActivityResult
                uiScope.launch {
                    val ok = runCatching {
                        val json = viewModel.exportBackupJson()
                        withContext(Dispatchers.IO) {
                            contentResolver.openOutputStream(uri)?.use { out ->
                                out.write(json.toByteArray(Charsets.UTF_8))
                            } ?: error("Cannot open stream")
                        }
                    }.isSuccess
                    Toast.makeText(
                        this@MainActivity,
                        getString(if (ok) R.string.toast_backup_exported else R.string.toast_backup_failed),
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
            val importBackupLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.OpenDocument()
            ) { uri ->
                if (uri == null) return@rememberLauncherForActivityResult
                uiScope.launch {
                    val ok = runCatching {
                        val text = withContext(Dispatchers.IO) {
                            contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                        } ?: return@runCatching false
                        viewModel.importBackupJson(text)
                    }.getOrDefault(false)
                    Toast.makeText(
                        this@MainActivity,
                        getString(if (ok) R.string.toast_backup_imported else R.string.toast_backup_failed),
                        Toast.LENGTH_SHORT
                    ).show()
                }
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
                    onOpenCarLauncher = { openCarLauncher() },
                    onSetDefaultHome = { openDefaultHomeSettings() },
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
                    onToggleLauncherAutoFilter = { viewModel.setLauncherAutoFilterCarApps(it) },
                    onSelectLauncherWallpaperMode = { viewModel.setLauncherWallpaperMode(it) },
                    onToggleClock = { viewModel.setShowClock(it) },
                    onSelectClockPosition = { viewModel.setClockPosition(it) },
                    onToggle24HourFormat = { viewModel.setUse24HourFormat(it) },
                    onToggleAutoSyncClock = { viewModel.setAutoSyncClock(it) },
                    onSelectClockTimeZoneMode = { viewModel.setClockTimeZoneMode(it) },
                    onSyncClockNow = { viewModel.syncClockNow(force = true) },
                    onSelectTopBannerMode = { viewModel.setTopBannerMode(it) },
                    onClockFlipIntervalChange = { viewModel.setClockFlipIntervalSec(it) },
                    onToggleSpeakRoadChanges = { viewModel.setSpeakRoadChangesEnabled(it) },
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
                    onToggleDrivingFatigue = { viewModel.setDrivingFatigueReminderEnabled(it) },
                    onSelectDrivingFatigueMinutes = { viewModel.setDrivingFatigueMinutes(it) },
                    onTestFatigueReminder = { viewModel.testFatigueReminder() },
                    onToggleWelcomeAudio = { viewModel.setWelcomeAudioEnabled(it) },
                    onSelectWelcomeAudioDelaySec = { viewModel.setWelcomeAudioDelaySec(it) },
                    onTestWelcomeAudio = { viewModel.testWelcomeAudioNow() },
                    onSelectIconPack = { viewModel.setIconPack(it) },
                    onToggleColoredIcons = { viewModel.setColoredIcons(it) },
                    onToggleDockBounce = { viewModel.setDockBounceEnabled(it) },
                    onToggleConnectivityShortcuts = { viewModel.setShowConnectivityShortcuts(it) },
                    onToggleWifiOfflineReminder = { viewModel.setWifiOfflineReminderEnabled(it) },
                    onSelectQuickAppsMode = { viewModel.setQuickAppsMode(it) },
                    onSelectRecentCount = { viewModel.setRecentAppsCount(it) },
                    onPickPinnedApp = { slotIndex, pkg -> viewModel.setPinnedSlotApp(slotIndex, pkg) },
                    onRemovePinnedApp = { pkg -> viewModel.removePinnedApp(pkg) },
                    onMovePinnedApp = { index, delta -> viewModel.movePinnedApp(index, delta) },
                    onToggleSplitPairEnabled = { viewModel.setSplitPairEnabled(it) },
                    onSelectSplitPairPos = { viewModel.setSplitPairShortcutPosition(it) },
                    onSelectSplitRatioMode = { viewModel.setSplitRatioMode(it) },
                    onPickSplitPairPrimary = { idx, pkg -> viewModel.setSplitPairPrimary(idx, pkg) },
                    onPickSplitPairSecondary = { idx, pkg -> viewModel.setSplitPairSecondary(idx, pkg) },
                    onSwapSplitPair = { idx -> viewModel.swapSplitPairApps(idx) },
                    onAddSplitPair = { viewModel.addSplitPairSlot() },
                    onRemoveSplitPair = { idx -> viewModel.removeSplitPairSlot(idx) },
                    onTestSplitPair = { idx -> viewModel.testSplitPair(idx) },
                    onToggleAutoLaunchBoot = { viewModel.setAutoLaunchPairOnBoot(it) },
                    onBootLaunchDelayChange = { viewModel.setBootLaunchDelaySec(it) },
                    onToggleAutoHideByApp = { viewModel.setAutoHideByAppEnabled(it) },
                    onToggleAutoHidePackage = { pkg -> viewModel.toggleAutoHideApp(pkg) },
                    onRemoveAutoHidePackage = { pkg -> viewModel.removeAutoHideApp(pkg) },
                    onExportBackup = {
                        val stamp = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
                        exportBackupLauncher.launch("nav-connect-backup-$stamp.json")
                    },
                    onImportBackup = {
                        importBackupLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                    },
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

    private fun openCarLauncher() {
        runCatching {
            startActivity(Intent(this, CarLauncherActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            })
        }
    }

    private fun openDefaultHomeSettings() {
        val launched = runCatching {
            startActivity(Intent(Settings.ACTION_HOME_SETTINGS))
        }.isSuccess
        if (!launched) {
            runCatching { startActivity(Intent(Settings.ACTION_SETTINGS)) }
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
