package vn.connectopen.nav

import android.app.Activity
import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EditLocationAlt
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material.icons.rounded.Work
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.zIndex
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import vn.connectopen.nav.data.CarAppFilterPolicy
import vn.connectopen.nav.data.DayPhase
import vn.connectopen.nav.data.DeferredWeatherService
import vn.connectopen.nav.data.HomeAppPlacement
import vn.connectopen.nav.data.HomeLauncherPolicy
import vn.connectopen.nav.data.HomeWeatherSnapshot
import vn.connectopen.nav.data.LauncherWidgetEntry
import vn.connectopen.nav.data.NavPreferencesStore
import vn.connectopen.nav.data.NavSettings
import vn.connectopen.nav.data.RecentAppsPolicy
import vn.connectopen.nav.data.WallpaperMode
import vn.connectopen.nav.data.WeatherEffect
import vn.connectopen.nav.service.NavServiceState
import vn.connectopen.nav.ui.AnalogCarDialClock
import vn.connectopen.nav.ui.HomeDynamicSkyCanvas
import vn.connectopen.nav.ui.theme.CockpitColors
import vn.connectopen.nav.ui.theme.NavConnectTheme
import java.util.Calendar
import kotlin.math.roundToInt

private data class WidgetProviderUi(
    val info: AppWidgetProviderInfo,
    val appLabel: String,
    val widgetLabel: String,
    val icon: Drawable?
)

/**
 * Nav Connect v21 Car Home Launcher:
 * - Dynamic 4-phase 16:9 XL7 Art wallpaper (Dawn/Noon/Sunset/Night, 100% no-crop)
 *   + Custom gallery wallpaper (100% Fit no-crop) or System wallpaper
 * - Animated Sun arc, live Weather atmosphere FX & flying red kite tied to kids' hands
 * - Centered 12-numeral round AnalogCarDialClock + auto-hides bottom nav clock while on Home
 * - Deferred plain 2-line Weather & 2-level Locality (no fill, no pill, zero boot delay)
 * - Cute 1-tap Home & Work shortcuts opening Google Maps navigation split with FM Connect
 * - Free 8x4 drag-and-drop grid (no 5-app cap, swap on drop), Quick Menu on hold, Swipe-up drawer
 */
class CarLauncherActivity : ComponentActivity() {

    private lateinit var appWidgetManager: AppWidgetManager
    private lateinit var appWidgetHost: AppWidgetHost
    private lateinit var store: NavPreferencesStore

    private val showDrawerState = mutableStateOf(false)
    private val editModeState = mutableStateOf(false)
    private val isResumedState = mutableStateOf(false)
    private val installedRefreshTick = mutableIntStateOf(0)

    private var pendingBindProvider: AppWidgetProviderInfo? = null
    private var pendingConfigureId: Int = AppWidgetManager.INVALID_APPWIDGET_ID

    private val bindWidgetLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val widgetId = result.data?.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, -1)
            ?: AppWidgetManager.INVALID_APPWIDGET_ID
        val provider = pendingBindProvider
        pendingBindProvider = null
        if (result.resultCode == Activity.RESULT_OK && widgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
            finalizeOrConfigureWidget(widgetId, provider)
        } else if (widgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
            runCatching { appWidgetHost.deleteAppWidgetId(widgetId) }
        }
    }

    private val configureWidgetLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val widgetId = pendingConfigureId
        pendingConfigureId = AppWidgetManager.INVALID_APPWIDGET_ID
        if (result.resultCode == Activity.RESULT_OK && widgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
            persistNewWidget(widgetId)
        } else if (widgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
            runCatching { appWidgetHost.deleteAppWidgetId(widgetId) }
        }
    }

    private val pickWallpaperLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            kotlinx.coroutines.CoroutineScope(Dispatchers.IO).launch {
                store.update {
                    it.copy(
                        launcherWallpaperMode = WallpaperMode.CUSTOM_IMAGE,
                        launcherCustomWallpaperUri = uri.toString()
                    )
                }
            }
        }
    }

    private val packageChangeReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            installedRefreshTick.intValue++
        }
    }

    @OptIn(ExperimentalFoundationApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        appWidgetManager = AppWidgetManager.getInstance(applicationContext)
        appWidgetHost = AppWidgetHost(applicationContext, APPWIDGET_HOST_ID)
        store = NavPreferencesStore(applicationContext)
        handleIncomingIntent(intent)

        val pkgFilter = IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addAction(Intent.ACTION_PACKAGE_CHANGED)
            addDataScheme("package")
        }
        registerReceiver(packageChangeReceiver, pkgFilter)

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                when {
                    showDrawerState.value -> showDrawerState.value = false
                    editModeState.value -> editModeState.value = false
                }
            }
        })

        setContent {
            val settings by store.settingsFlow.collectAsState(initial = NavSettings())
            val homeAppsPair by store.launcherHomeAppsFlow.collectAsState(initial = emptyList<String>() to false)
            val homeGridPair by store.launcherHomeGridFlow.collectAsState(initial = emptyList<HomeAppPlacement>() to false)
            val savedWidgets by store.launcherWidgetsFlow.collectAsState(initial = emptyList())
            val filterPair by store.launcherFilterOverridesFlow.collectAsState(initial = emptySet<String>() to emptySet())
            val refreshTick by installedRefreshTick
            val installedApps = remember(refreshTick) { loadInstalledApps() }
            val installedByPkg = remember(installedApps) { installedApps.associateBy { it.packageName } }
            val installedPkgs = remember(installedApps) { installedApps.map { it.packageName } }
            val fmPackage = remember(installedPkgs) { HomeLauncherPolicy.findBestFmPackage(installedPkgs) }
            val scope = rememberCoroutineScope()

            val gridItems = remember(homeGridPair, homeAppsPair, installedPkgs) {
                HomeLauncherPolicy.resolveInitialGrid(
                    savedGrid = homeGridPair.first,
                    legacyDock = homeAppsPair.first,
                    hasCustomized = homeGridPair.second || homeAppsPair.second,
                    installedLaunchables = installedPkgs
                )
            }
            val pinnedPkgSet = remember(gridItems) { gridItems.map { it.packageName }.toSet() }

            var dayPhase by remember { mutableStateOf(currentDayPhase()) }
            var weatherSnapshot by remember { mutableStateOf<HomeWeatherSnapshot?>(null) }

            LaunchedEffect(Unit) {
                while (true) {
                    dayPhase = currentDayPhase()
                    delay(60_000L)
                }
            }

            // Strictly deferred weather loader (0 ms boot cost: shows immediately ONLY from cache,
            // waits 10s after Home stabilizes before hitting network once validated!).
            LaunchedEffect(settings.launcherWeatherEnabled, settings.launcherWeatherTwoLevel) {
                if (!settings.launcherWeatherEnabled) {
                    weatherSnapshot = null
                    return@LaunchedEffect
                }
                val cached = withContext(Dispatchers.IO) {
                    DeferredWeatherService.readCached(applicationContext)
                }
                if (cached != null) weatherSnapshot = cached
                delay(HomeLauncherPolicy.WEATHER_STARTUP_DELAY_MS)
                val fresh = DeferredWeatherService.fetchIfConnected(
                    context = applicationContext,
                    twoLevelLocality = settings.launcherWeatherTwoLevel,
                    forceRefresh = cached == null
                )
                if (fresh != null) weatherSnapshot = fresh
            }

            var customWpBitmap by remember { mutableStateOf<ImageBitmap?>(null) }
            LaunchedEffect(settings.launcherWallpaperMode, settings.launcherCustomWallpaperUri) {
                customWpBitmap = if (settings.launcherWallpaperMode == WallpaperMode.CUSTOM_IMAGE &&
                    settings.launcherCustomWallpaperUri.isNotBlank()
                ) {
                    withContext(Dispatchers.IO) {
                        runCatching {
                            contentResolver.openInputStream(Uri.parse(settings.launcherCustomWallpaperUri))?.use { stream ->
                                BitmapFactory.decodeStream(stream)?.asImageBitmap()
                            }
                        }.getOrNull()
                    }
                } else null
            }

            var showWidgetPicker by remember { mutableStateOf(false) }
            var showHomeAppPicker by remember { mutableStateOf(false) }
            var showWallpaperDialog by remember { mutableStateOf(false) }
            var showShortcutEditor by remember { mutableStateOf(false) }
            var menuTargetApp by remember { mutableStateOf<AppDrawerEntry?>(null) }
            var isEditFilterMode by remember { mutableStateOf(false) }

            val skyActive = isResumedState.value && !showDrawerState.value
            val isDarkDial = settings.launcherWallpaperMode == WallpaperMode.SYSTEM_WALLPAPER ||
                settings.launcherWallpaperMode == WallpaperMode.CUSTOM_IMAGE ||
                HomeLauncherPolicy.isDarkDialForPhase(dayPhase)

            val bottomSafeDp = remember(settings.barThicknessDp, settings.showClock, settings.hideNavClockOnHome) {
                val navClockShowing = settings.showClock && !settings.hideNavClockOnHome
                val minForBar = settings.barThicknessDp + 8
                maxOf(minForBar, if (navClockShowing) 54 else 30)
            }

            val swipeThresholdPx = with(LocalDensity.current) { 56.dp.toPx() }
            var swipeAccum by remember { mutableFloatStateOf(0f) }

            NavConnectTheme(darkTheme = true) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(Unit) {
                            detectVerticalDragGestures(
                                onDragStart = { swipeAccum = 0f },
                                onVerticalDrag = { _, dragAmount ->
                                    if (!editModeState.value && !showDrawerState.value && dragAmount < 0f) {
                                        swipeAccum += -dragAmount
                                        if (swipeAccum >= swipeThresholdPx) {
                                            swipeAccum = 0f
                                            showDrawerState.value = true
                                        }
                                    }
                                }
                            )
                        }
                        .combinedClickable(
                            interactionSource = null,
                            indication = null,
                            onClick = {
                                if (editModeState.value) editModeState.value = false
                            },
                            onLongClick = {
                                editModeState.value = !editModeState.value
                            }
                        )
                ) {
                    // 1. Background Wallpaper Layer (100% NO CROP!)
                    when (settings.launcherWallpaperMode) {
                        WallpaperMode.DYNAMIC_XL7, WallpaperMode.DYNAMIC_UNIVERSAL -> {
                            val isUniversal = settings.launcherWallpaperMode == WallpaperMode.DYNAMIC_UNIVERSAL
                            Crossfade(
                                targetState = dayPhase to isUniversal,
                                animationSpec = tween(durationMillis = 800),
                                label = "dynamic_phase_bg"
                            ) { (phase, useUniversal) ->
                                val resId = if (useUniversal) {
                                    when (phase) {
                                        DayPhase.DAWN -> R.drawable.universal_art_dawn
                                        DayPhase.NOON -> R.drawable.universal_art_noon
                                        DayPhase.SUNSET -> R.drawable.universal_art_sunset
                                        DayPhase.NIGHT -> R.drawable.universal_art_night
                                    }
                                } else {
                                    when (phase) {
                                        DayPhase.DAWN -> R.drawable.xl7_art_dawn
                                        DayPhase.NOON -> R.drawable.xl7_art_noon
                                        DayPhase.SUNSET -> R.drawable.xl7_art_sunset
                                        DayPhase.NIGHT -> R.drawable.xl7_art_night
                                    }
                                }
                                Image(
                                    painter = painterResource(resId),
                                    contentDescription = null,
                                    contentScale = ContentScale.FillBounds,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            HomeDynamicSkyCanvas(
                                phase = dayPhase,
                                weatherEffect = if (settings.launcherWeatherEnabled) {
                                    weatherSnapshot?.effect ?: WeatherEffect.SUNNY
                                } else {
                                    WeatherEffect.NONE
                                },
                                isActive = skyActive,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        WallpaperMode.CUSTOM_IMAGE -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Color(0xFF070B12)),
                                contentAlignment = Alignment.Center
                            ) {
                                customWpBitmap?.let { bmp ->
                                    Image(
                                        bitmap = bmp,
                                        contentDescription = null,
                                        contentScale = ContentScale.Fit, // 100% uncropped!
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                            }
                        }
                        WallpaperMode.SYSTEM_WALLPAPER -> Unit // Theme.NavConnect.Wallpaper shines through untouched!
                    }

                    // 2. Main Foreground Canvas padded cleanly above continuous slim bar
                    BoxWithConstraints(
                        modifier = Modifier
                            .fillMaxSize()
                            .safeDrawingPadding()
                            .padding(start = 10.dp, top = 8.dp, end = 10.dp, bottom = bottomSafeDp.dp)
                    ) {
                        // +40% enlarged round clock (194dp -> 272dp), capped gracefully on ultra-compact displays
                        val homeDialSize = (maxHeight - 102.dp).coerceIn(190.dp, 272.dp)
                        // A. Centered Round Analog Clock (12 numerals) + Plain 2-Line Weather + 2 Cute Clean Shortcuts
                        if (!editModeState.value) {
                            Column(
                                modifier = Modifier
                                    .align(Alignment.Center)
                                    .padding(top = 6.dp)
                                    .zIndex(2f),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                AnalogCarDialClock(
                                    isDarkDial = isDarkDial,
                                    isActive = skyActive,
                                    modifier = Modifier
                                        .size(homeDialSize)
                                        .clip(CircleShape)
                                        .clickable { openNavSettings() }
                                )
                                val snap = weatherSnapshot
                                if (settings.launcherWeatherEnabled && snap != null) {
                                    val emoji = when (snap.effect) {
                                        WeatherEffect.SUNNY -> "☀️"
                                        WeatherEffect.CLOUDY -> "⛅"
                                        WeatherEffect.RAIN -> "🌧"
                                        WeatherEffect.STORM -> "⛈"
                                        WeatherEffect.NONE -> "🌤"
                                    }
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier.clickable {
                                            scope.launch {
                                                store.update { it.copy(launcherWeatherTwoLevel = !it.launcherWeatherTwoLevel) }
                                                val updated = DeferredWeatherService.fetchIfConnected(
                                                    context = applicationContext,
                                                    twoLevelLocality = !settings.launcherWeatherTwoLevel,
                                                    forceRefresh = true
                                                )
                                                if (updated != null) weatherSnapshot = updated
                                            }
                                        }
                                    ) {
                                        Text(
                                            text = "$emoji ${snap.tempC}°C · ${snap.labelVi}",
                                            color = Color.White,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            style = TextStyle(
                                                shadow = Shadow(Color(0xEB000000), Offset(0f, 1.4f), 5f)
                                            )
                                        )
                                        if (snap.localityLabel.isNotBlank()) {
                                            Text(
                                                text = snap.localityLabel,
                                                color = Color(0xF5FFFFFF),
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                textAlign = TextAlign.Center,
                                                style = TextStyle(
                                                    shadow = Shadow(Color(0xEB000000), Offset(0f, 1.4f), 5f)
                                                )
                                            )
                                        }
                                    }
                                }
                                Spacer(Modifier.height(2.dp))
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    CuteNavShortcutPill(
                                        icon = Icons.Rounded.Home,
                                        iconBg = Color(0xFFD1FAE5),
                                        iconTint = Color(0xFF047857),
                                        label = stringResource(R.string.shortcut_home),
                                        onClick = {
                                            launchSplitMaps(
                                                query = settings.launcherHomeShortcutAddress,
                                                fmPkg = fmPackage
                                            )
                                        },
                                        onLongClick = { showShortcutEditor = true }
                                    )
                                    CuteNavShortcutPill(
                                        icon = Icons.Rounded.Work,
                                        iconBg = Color(0xFFE0F2FE),
                                        iconTint = Color(0xFF0369A1),
                                        label = stringResource(R.string.shortcut_work),
                                        onClick = {
                                            launchSplitMaps(
                                                query = settings.launcherWorkShortcutAddress,
                                                fmPkg = fmPackage
                                            )
                                        },
                                        onLongClick = { showShortcutEditor = true }
                                    )
                                }
                            }
                        }

                        // B. Free 8x4 Drag-and-Drop App Grid (NO 5-app cap, drag anywhere or swap on drop!)
                        HomeFreeDragGrid(
                            placements = gridItems,
                            appsByPkg = installedByPkg,
                            editMode = editModeState.value,
                            showLabels = settings.launcherShowLabels,
                            onLaunch = { pkg -> launchPackage(pkg) },
                            onLongPressApp = { entry -> menuTargetApp = entry },
                            onMoveOrSwap = { pkg, targetCol, targetRow ->
                                val next = HomeLauncherPolicy.moveOrSwap(gridItems, pkg, targetCol, targetRow)
                                scope.launch { store.saveLauncherHomeGrid(next) }
                            },
                            onRemove = { pkg ->
                                val next = gridItems.filterNot { it.packageName == pkg }
                                scope.launch { store.saveLauncherHomeGrid(next) }
                            }
                        )

                        // C. Bottom-left Android AppWidgetHost row (stays clear of centered dial & right kite kids)
                        if (savedWidgets.isNotEmpty()) {
                            Row(
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .padding(start = 86.dp)
                                    .horizontalScroll(rememberScrollState())
                                    .alpha(if (editModeState.value) 0.55f else 1f)
                                    .zIndex(1f),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.Bottom
                            ) {
                                savedWidgets.forEach { entry ->
                                    val info = remember(entry.appWidgetId) {
                                        runCatching { appWidgetManager.getAppWidgetInfo(entry.appWidgetId) }.getOrNull()
                                    }
                                    if (info != null) {
                                        LauncherWidgetSlot(
                                            entry = entry,
                                            providerInfo = info,
                                            appWidgetHost = appWidgetHost,
                                            editMode = editModeState.value,
                                            onResize = { nextWidth, nextHeight ->
                                                val updated = savedWidgets.map {
                                                    if (it.appWidgetId == entry.appWidgetId) {
                                                        it.copy(widthDp = nextWidth, heightDp = nextHeight).normalized()
                                                    } else it
                                                }
                                                scope.launch { store.saveLauncherWidgets(updated) }
                                            },
                                            onRemove = {
                                                runCatching { appWidgetHost.deleteAppWidgetId(entry.appWidgetId) }
                                                val updated = savedWidgets.filterNot { it.appWidgetId == entry.appWidgetId }
                                                scope.launch { store.saveLauncherWidgets(updated) }
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        // D. Top-right Edit Controls (shown ONLY after long-pressing empty Home wallpaper — no ⋮ button!)
                        if (editModeState.value) {
                            Row(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .zIndex(10f),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                LauncherPillButton(
                                    label = stringResource(R.string.launcher_change_wallpaper),
                                    icon = { Icon(Icons.Rounded.Wallpaper, null, tint = Color.White, modifier = Modifier.size(14.dp)) },
                                    accentColor = Color(0xFF059669),
                                    onClick = { showWallpaperDialog = true }
                                )
                                LauncherPillButton(
                                    label = stringResource(R.string.launcher_edit_home_apps),
                                    icon = { Icon(Icons.Rounded.Add, null, tint = Color.White, modifier = Modifier.size(14.dp)) },
                                    accentColor = Color(0xFF0284C7),
                                    onClick = { showHomeAppPicker = true }
                                )
                                LauncherPillButton(
                                    label = stringResource(R.string.launcher_add_widget),
                                    icon = { Icon(Icons.Rounded.Widgets, null, tint = Color.White, modifier = Modifier.size(14.dp)) },
                                    onClick = { showWidgetPicker = true }
                                )
                                LauncherPillButton(
                                    label = stringResource(R.string.launcher_addresses_short),
                                    icon = { Icon(Icons.Rounded.EditLocationAlt, null, tint = Color.White, modifier = Modifier.size(14.dp)) },
                                    onClick = { showShortcutEditor = true }
                                )
                                LauncherPillButton(
                                    label = stringResource(
                                        if (settings.launcherShowLabels) R.string.launcher_hide_labels else R.string.launcher_show_labels
                                    ),
                                    onClick = {
                                        scope.launch { store.update { it.copy(launcherShowLabels = !it.launcherShowLabels) } }
                                    }
                                )
                                LauncherPillButton(
                                    label = stringResource(R.string.launcher_done),
                                    onClick = { editModeState.value = false }
                                )
                            }
                        }
                    }

                    // 3. Integrated Auto-Filtered App Drawer Overlay (with collapsible search + hold quick menu)
                    if (showDrawerState.value) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .safeDrawingPadding()
                                .padding(bottom = bottomSafeDp.dp)
                                .zIndex(20f)
                        ) {
                            CarAppDrawerOverlay(
                                allApps = installedApps,
                                autoFilterEnabled = settings.launcherAutoFilterCarApps,
                                manualShown = filterPair.first,
                                manualHidden = filterPair.second,
                                isEditFilterMode = isEditFilterMode,
                                homePinnedPackages = pinnedPkgSet,
                                onToggleAutoFilter = { enabled ->
                                    scope.launch { store.update { it.copy(launcherAutoFilterCarApps = enabled) } }
                                },
                                onToggleEditFilter = { isEditFilterMode = !isEditFilterMode },
                                onToggleAppVisibility = { pkg, currentlyVisible ->
                                    val nextShown = filterPair.first.toMutableSet()
                                    val nextHidden = filterPair.second.toMutableSet()
                                    if (currentlyVisible) {
                                        nextShown.remove(pkg)
                                        nextHidden.add(pkg)
                                    } else {
                                        nextHidden.remove(pkg)
                                        nextShown.add(pkg)
                                    }
                                    scope.launch { store.saveLauncherFilterOverrides(nextShown, nextHidden) }
                                },
                                onToggleHomePin = { pkg ->
                                    val next = if (pkg in pinnedPkgSet) {
                                        gridItems.filterNot { it.packageName == pkg }
                                    } else {
                                        val slot = HomeLauncherPolicy.findNextFreeCell(gridItems)
                                        if (slot != null) gridItems + HomeAppPlacement(pkg, slot.first, slot.second)
                                        else gridItems
                                    }
                                    scope.launch { store.saveLauncherHomeGrid(next) }
                                },
                                onOpenAppInfo = { pkg -> openSystemAppInfo(pkg) },
                                onUninstallApp = { pkg -> requestUninstall(pkg) },
                                onLaunchApp = { entry ->
                                    launchPackage(entry.packageName)
                                    showDrawerState.value = false
                                },
                                onDismiss = {
                                    isEditFilterMode = false
                                    showDrawerState.value = false
                                }
                            )
                        }
                    }

                    // 4. App Quick Menu Dialog on long-press of Home icon
                    val menuApp = menuTargetApp
                    if (menuApp != null) {
                        AppQuickActionDialog(
                            appLabel = menuApp.label,
                            isPinnedOnHome = menuApp.packageName in pinnedPkgSet,
                            onTogglePin = {
                                val next = gridItems.filterNot { it.packageName == menuApp.packageName }
                                scope.launch { store.saveLauncherHomeGrid(next) }
                                menuTargetApp = null
                            },
                            onAppInfo = {
                                openSystemAppInfo(menuApp.packageName)
                                menuTargetApp = null
                            },
                            onUninstall = {
                                requestUninstall(menuApp.packageName)
                                menuTargetApp = null
                            },
                            onDismiss = { menuTargetApp = null }
                        )
                    }

                    // 5. Widget Picker Dialog
                    if (showWidgetPicker) {
                        val providers = remember { loadWidgetProviders() }
                        WidgetPickerDialog(
                            providers = providers,
                            onPick = { provider ->
                                showWidgetPicker = false
                                requestBindWidget(provider)
                            },
                            onDismiss = { showWidgetPicker = false }
                        )
                    }

                    // 6. Add / Remove Unlimited Home Apps Picker Dialog
                    if (showHomeAppPicker) {
                        HomeAppPickerDialog(
                            allApps = installedApps,
                            selected = pinnedPkgSet,
                            onToggle = { pkg ->
                                val next = if (pkg in pinnedPkgSet) {
                                    gridItems.filterNot { it.packageName == pkg }
                                } else {
                                    val slot = HomeLauncherPolicy.findNextFreeCell(gridItems)
                                    if (slot != null) gridItems + HomeAppPlacement(pkg, slot.first, slot.second)
                                    else gridItems
                                }
                                scope.launch { store.saveLauncherHomeGrid(next) }
                            },
                            onDismiss = { showHomeAppPicker = false }
                        )
                    }

                    // 7. Wallpaper Chooser Dialog (XL7 / Universal 4-Phase / Custom 100% No-Crop / System)
                    if (showWallpaperDialog) {
                        WallpaperModeDialog(
                            currentMode = settings.launcherWallpaperMode,
                            onSelectDynamic = {
                                showWallpaperDialog = false
                                scope.launch { store.update { it.copy(launcherWallpaperMode = WallpaperMode.DYNAMIC_XL7) } }
                            },
                            onSelectUniversal = {
                                showWallpaperDialog = false
                                scope.launch { store.update { it.copy(launcherWallpaperMode = WallpaperMode.DYNAMIC_UNIVERSAL) } }
                            },
                            onPickGallery = {
                                showWallpaperDialog = false
                                runCatching { pickWallpaperLauncher.launch(arrayOf("image/*")) }
                            },
                            onUseSystem = {
                                showWallpaperDialog = false
                                scope.launch { store.update { it.copy(launcherWallpaperMode = WallpaperMode.SYSTEM_WALLPAPER) } }
                                runCatching { startActivity(Intent(Intent.ACTION_SET_WALLPAPER)) }
                            },
                            onDismiss = { showWallpaperDialog = false }
                        )
                    }

                    // 8. Home & Work Address Dialog
                    if (showShortcutEditor) {
                        ShortcutAddressDialog(
                            initialHome = settings.launcherHomeShortcutAddress,
                            initialWork = settings.launcherWorkShortcutAddress,
                            onSave = { homeAddr, workAddr ->
                                showShortcutEditor = false
                                scope.launch {
                                    store.update {
                                        it.copy(
                                            launcherHomeShortcutAddress = homeAddr.trim(),
                                            launcherWorkShortcutAddress = workAddr.trim()
                                        )
                                    }
                                }
                            },
                            onDismiss = { showShortcutEditor = false }
                        )
                    }
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        runCatching { appWidgetHost.startListening() }
    }

    override fun onResume() {
        super.onResume()
        isResumedState.value = true
        NavServiceState.setHomeLauncherVisible(true)
    }

    override fun onPause() {
        isResumedState.value = false
        NavServiceState.setHomeLauncherVisible(false)
        super.onPause()
    }

    override fun onStop() {
        runCatching { appWidgetHost.stopListening() }
        super.onStop()
    }

    override fun onDestroy() {
        runCatching { unregisterReceiver(packageChangeReceiver) }
        super.onDestroy()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingIntent(intent)
    }

    private fun handleIncomingIntent(intent: Intent?) {
        if (intent?.getBooleanExtra(EXTRA_OPEN_DRAWER, false) == true) {
            showDrawerState.value = true
            editModeState.value = false
            intent.removeExtra(EXTRA_OPEN_DRAWER)
        } else {
            showDrawerState.value = false
            editModeState.value = false
        }
    }

    private fun currentDayPhase(): DayPhase {
        val cal = Calendar.getInstance()
        return HomeLauncherPolicy.resolveDayPhase(
            hour = cal.get(Calendar.HOUR_OF_DAY),
            minute = cal.get(Calendar.MINUTE)
        )
    }

    private fun launchSplitMaps(query: String, fmPkg: String?) {
        if (query.isBlank()) {
            Toast.makeText(this, getString(R.string.shortcut_edit_hint), Toast.LENGTH_SHORT).show()
        }
        val ok = NavServiceState.triggerSplitMapsNavigation(query, fmPkg)
        if (!ok) {
            // Fallback direct Maps launch if accessibility service is off
            val mapsIntent = if (query.isNotBlank()) {
                Intent(Intent.ACTION_VIEW, Uri.parse(HomeLauncherPolicy.buildGoogleMapsNavUri(query))).apply {
                    setPackage("com.google.android.apps.maps")
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            } else {
                packageManager.getLaunchIntentForPackage("com.google.android.apps.maps")
                    ?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (mapsIntent != null) {
                runCatching { startActivity(mapsIntent) }
            }
        }
    }

    private fun requestBindWidget(provider: AppWidgetProviderInfo) {
        val widgetId = runCatching { appWidgetHost.allocateAppWidgetId() }
            .getOrDefault(AppWidgetManager.INVALID_APPWIDGET_ID)
        if (widgetId == AppWidgetManager.INVALID_APPWIDGET_ID) return
        val bound = runCatching {
            appWidgetManager.bindAppWidgetIdIfAllowed(widgetId, provider.provider)
        }.getOrDefault(false)
        if (bound) {
            finalizeOrConfigureWidget(widgetId, provider)
        } else {
            pendingBindProvider = provider
            val bindIntent = Intent(AppWidgetManager.ACTION_APPWIDGET_BIND).apply {
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER, provider.provider)
            }
            runCatching { bindWidgetLauncher.launch(bindIntent) }
                .onFailure {
                    pendingBindProvider = null
                    runCatching { appWidgetHost.deleteAppWidgetId(widgetId) }
                }
        }
    }

    private fun finalizeOrConfigureWidget(widgetId: Int, provider: AppWidgetProviderInfo?) {
        val configureComponent = provider?.configure
        if (configureComponent != null) {
            pendingConfigureId = widgetId
            val cfgIntent = Intent(AppWidgetManager.ACTION_APPWIDGET_CONFIGURE).apply {
                component = configureComponent
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
            }
            runCatching { configureWidgetLauncher.launch(cfgIntent) }
                .onFailure {
                    pendingConfigureId = AppWidgetManager.INVALID_APPWIDGET_ID
                    persistNewWidget(widgetId)
                }
        } else {
            persistNewWidget(widgetId)
        }
    }

    private fun persistNewWidget(appWidgetId: Int) {
        val info = runCatching { appWidgetManager.getAppWidgetInfo(appWidgetId) }.getOrNull()
        val wDp = ((info?.minWidth ?: 260) / resources.displayMetrics.density).roundToInt()
            .coerceIn(LauncherWidgetEntry.MIN_WIDTH_DP, LauncherWidgetEntry.MAX_WIDTH_DP)
        val hDp = ((info?.minHeight ?: 90) / resources.displayMetrics.density).roundToInt()
            .coerceIn(LauncherWidgetEntry.MIN_HEIGHT_DP, LauncherWidgetEntry.MAX_HEIGHT_DP)
        kotlinx.coroutines.CoroutineScope(Dispatchers.IO).launch {
            val current = runCatching { store.launcherWidgetsFlow.first() }.getOrDefault(emptyList())
            val updated = (current + LauncherWidgetEntry(appWidgetId, wDp, hDp)).distinctBy { it.appWidgetId }
            store.saveLauncherWidgets(updated)
        }
    }

    private fun loadInstalledApps(): List<AppDrawerEntry> {
        val mainIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val resolved = packageManager.queryIntentActivities(mainIntent, PackageManager.MATCH_ALL)
        val seen = HashSet<String>()
        return resolved.mapNotNull { info ->
            val pkg = info.activityInfo?.packageName ?: return@mapNotNull null
            if (pkg == packageName || !seen.add(pkg)) return@mapNotNull null
            val label = info.loadLabel(packageManager)?.toString()?.trim().orEmpty()
            if (label.isEmpty()) return@mapNotNull null
            val icon = runCatching { info.loadIcon(packageManager) }.getOrNull() ?: return@mapNotNull null
            AppDrawerEntry(packageName = pkg, label = label, icon = icon)
        }.sortedWith(
            compareBy<AppDrawerEntry> {
                val idx = RecentAppsPolicy.PREFERRED_CAR_SEED_PACKAGES.indexOf(it.packageName)
                if (idx >= 0) idx else Int.MAX_VALUE
            }.thenBy { it.label.lowercase() }
        )
    }

    private fun loadWidgetProviders(): List<WidgetProviderUi> {
        return runCatching {
            appWidgetManager.installedProviders.mapNotNull { info ->
                val pkg = info.provider?.packageName ?: return@mapNotNull null
                val appLabel = runCatching {
                    val appInfo = packageManager.getApplicationInfo(pkg, 0)
                    packageManager.getApplicationLabel(appInfo).toString()
                }.getOrDefault(pkg)
                val widgetLabel = runCatching {
                    info.loadLabel(packageManager)?.toString()?.trim().orEmpty()
                }.getOrDefault("").ifEmpty { appLabel }
                val icon = runCatching {
                    info.loadIcon(this, resources.displayMetrics.densityDpi)
                }.getOrNull()
                WidgetProviderUi(info = info, appLabel = appLabel, widgetLabel = widgetLabel, icon = icon)
            }.sortedWith(compareBy({ it.appLabel.lowercase() }, { it.widgetLabel.lowercase() }))
        }.getOrDefault(emptyList())
    }

    private fun launchPackage(pkg: String) {
        val launchIntent = packageManager.getLaunchIntentForPackage(pkg)?.apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
        }
        if (launchIntent != null) {
            runCatching { startActivity(launchIntent) }
        } else {
            Toast.makeText(this, getString(R.string.toast_split_pair_missing), Toast.LENGTH_SHORT).show()
        }
    }

    private fun openSystemAppInfo(pkg: String) {
        runCatching {
            startActivity(
                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$pkg"))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
    }

    private fun requestUninstall(pkg: String) {
        runCatching {
            startActivity(
                Intent(Intent.ACTION_DELETE, Uri.parse("package:$pkg"))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
    }

    private fun openNavSettings() {
        startActivity(
            Intent(this, MainActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            }
        )
    }

    companion object {
        const val APPWIDGET_HOST_ID = 0x4E4156 // "NAV"
        const val EXTRA_OPEN_DRAWER = "extra_open_drawer"
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CuteNavShortcutPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconBg: Color,
    iconTint: Color,
    label: String,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    Surface(
        shape = CircleShape,
        color = Color(0xEBFFFFFF),
        border = BorderStroke(1.dp, Color.White),
        shadowElevation = 4.dp,
        modifier = Modifier
            .clip(CircleShape)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp),
            modifier = Modifier.padding(start = 7.dp, top = 6.dp, end = 14.dp, bottom = 6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(iconBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(15.dp))
            }
            Text(
                text = label,
                color = Color(0xFF0F172A),
                fontSize = 12.5.sp,
                fontWeight = FontWeight.ExtraBold
            )
        }
    }
}

/**
 * Free 8x4 desktop grid supporting direct drag-and-drop repositioning & drop-to-swap
 * (no arrow buttons, no 5-app cap). Empty cells stay 100% transparent when not editing.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun HomeFreeDragGrid(
    placements: List<HomeAppPlacement>,
    appsByPkg: Map<String, AppDrawerEntry>,
    editMode: Boolean,
    showLabels: Boolean,
    onLaunch: (String) -> Unit,
    onLongPressApp: (AppDrawerEntry) -> Unit,
    onMoveOrSwap: (String, Int, Int) -> Unit,
    onRemove: (String) -> Unit
) {
    val cols = HomeLauncherPolicy.GRID_COLS
    val rows = HomeLauncherPolicy.GRID_ROWS

    var draggingPkg by remember { mutableStateOf<String?>(null) }
    var dragOriginOffset by remember { mutableStateOf(Offset.Zero) }
    var dragDelta by remember { mutableStateOf(Offset.Zero) }
    val haptic = LocalHapticFeedback.current

    val currentOnMoveOrSwap by rememberUpdatedState(onMoveOrSwap)
    val currentOnLongPressApp by rememberUpdatedState(onLongPressApp)
    val currentOnLaunch by rememberUpdatedState(onLaunch)

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val density = LocalDensity.current
        val cellW = constraints.maxWidth.toFloat() / cols
        val cellH = constraints.maxHeight.toFloat() / rows
        val latestCellW by rememberUpdatedState(cellW)
        val latestCellH by rememberUpdatedState(cellH)
        val occupiedCells = remember(placements) {
            placements.map { (it.col to it.row) to it.packageName }.toMap()
        }

        val hoveredCell = remember(draggingPkg, dragOriginOffset, dragDelta, cellW, cellH) {
            val pkg = draggingPkg ?: return@remember null
            val cx = dragOriginOffset.x + dragDelta.x + cellW / 2f
            val cy = dragOriginOffset.y + dragDelta.y + cellH / 2f
            val col = (cx / cellW).toInt().coerceIn(0, cols - 1)
            val row = (cy / cellH).toInt().coerceIn(0, rows - 1)
            pkg to (col to row)
        }

        // Subtle dashed slots shown in Edit mode OR automatically while directly dragging any app icon
        if (editMode || draggingPkg != null) {
            for (r in 0 until rows) {
                for (c in 0 until cols) {
                    val isHovered = hoveredCell?.second == (c to r)
                    val occupantPkg = occupiedCells[c to r]
                    val isSwapTarget = isHovered && occupantPkg != null && occupantPkg != draggingPkg
                    Box(
                        modifier = Modifier
                            .offset { IntOffset((c * cellW).roundToInt(), (r * cellH).roundToInt()) }
                            .size(with(density) { cellW.toDp() }, with(density) { cellH.toDp() })
                            .padding(3.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                when {
                                    isSwapTarget -> Color(0x66FBBF24)
                                    isHovered -> Color(0x5538BDF8)
                                    else -> Color(0x18090D16)
                                }
                            )
                            .border(
                                width = if (isHovered) 2.dp else 1.dp,
                                color = when {
                                    isSwapTarget -> Color(0xFFFBBF24)
                                    isHovered -> Color(0xFF38BDF8)
                                    else -> Color(0x38FFFFFF)
                                },
                                shape = RoundedCornerShape(14.dp)
                            )
                    )
                }
            }
        }

        val cellWDp = with(density) { cellW.toDp() }
        val cellHDp = with(density) { cellH.toDp() }
        val maxIconByCell = (minOf(cellWDp, cellHDp) - if (showLabels) 20.dp else 8.dp).coerceAtLeast(38.dp)
        // +20% enlarged Home icons (46dp -> 55dp with labels, 54dp -> 65dp without labels)
        val iconSize = (if (showLabels) 55.dp else 65.dp).coerceAtMost(maxIconByCell)

        // Placed app icons (keyed by packageName so swaps never mix up gesture state)
        placements.forEach { placement ->
            val entry = appsByPkg[placement.packageName] ?: return@forEach
            key(placement.packageName) {
                val bmp = remember(entry.packageName) {
                    entry.icon.toBitmap(width = 128, height = 128).asImageBitmap()
                }
                val isDragging = draggingPkg == placement.packageName
                val baseX = placement.col * cellW
                val baseY = placement.row * cellH
                val offX = if (isDragging) baseX + dragDelta.x else baseX
                val offY = if (isDragging) baseY + dragDelta.y else baseY

                Box(
                    modifier = Modifier
                        .offset { IntOffset(offX.roundToInt(), offY.roundToInt()) }
                        .size(cellWDp, cellHDp)
                        .zIndex(if (isDragging) 30f else 5f)
                        .padding(2.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Box {
                        Column(
                            modifier = Modifier
                                .graphicsLayer {
                                    val sc = if (isDragging) 1.12f else 1f
                                    scaleX = sc
                                    scaleY = sc
                                }
                                .clip(RoundedCornerShape(15.dp))
                                .then(
                                    if (editMode) {
                                        Modifier.pointerInput(placement.packageName, placement.col, placement.row) {
                                            var localDelta = Offset.Zero
                                            detectDragGestures(
                                                onDragStart = {
                                                    localDelta = Offset.Zero
                                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                    draggingPkg = placement.packageName
                                                    dragOriginOffset = Offset(placement.col * latestCellW, placement.row * latestCellH)
                                                    dragDelta = Offset.Zero
                                                },
                                                onDrag = { change, amount ->
                                                    change.consume()
                                                    localDelta += amount
                                                    dragDelta = localDelta
                                                },
                                                onDragEnd = {
                                                    val cw = latestCellW.coerceAtLeast(1f)
                                                    val ch = latestCellH.coerceAtLeast(1f)
                                                    val cx = placement.col * cw + localDelta.x + cw / 2f
                                                    val cy = placement.row * ch + localDelta.y + ch / 2f
                                                    val targetCol = (cx / cw).toInt().coerceIn(0, cols - 1)
                                                    val targetRow = (cy / ch).toInt().coerceIn(0, rows - 1)
                                                    draggingPkg = null
                                                    dragDelta = Offset.Zero
                                                    if (targetCol != placement.col || targetRow != placement.row) {
                                                        currentOnMoveOrSwap(placement.packageName, targetCol, targetRow)
                                                    }
                                                },
                                                onDragCancel = {
                                                    draggingPkg = null
                                                    dragDelta = Offset.Zero
                                                }
                                            )
                                        }
                                    } else {
                                        val tapOpenMenuThresholdPx = with(density) { 14.dp.toPx() }
                                        Modifier
                                            .pointerInput(placement.packageName) {
                                                detectTapGestures(onTap = { currentOnLaunch(placement.packageName) })
                                            }
                                            .pointerInput(placement.packageName, placement.col, placement.row) {
                                                var localDelta = Offset.Zero
                                                var dragMovedPx = 0f
                                                detectDragGesturesAfterLongPress(
                                                    onDragStart = {
                                                        localDelta = Offset.Zero
                                                        dragMovedPx = 0f
                                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                        draggingPkg = placement.packageName
                                                        dragOriginOffset = Offset(placement.col * latestCellW, placement.row * latestCellH)
                                                        dragDelta = Offset.Zero
                                                    },
                                                    onDrag = { change, amount ->
                                                        change.consume()
                                                        localDelta += amount
                                                        dragDelta = localDelta
                                                        dragMovedPx += amount.getDistance()
                                                    },
                                                    onDragEnd = {
                                                        val cw = latestCellW.coerceAtLeast(1f)
                                                        val ch = latestCellH.coerceAtLeast(1f)
                                                        val cx = placement.col * cw + localDelta.x + cw / 2f
                                                        val cy = placement.row * ch + localDelta.y + ch / 2f
                                                        val targetCol = (cx / cw).toInt().coerceIn(0, cols - 1)
                                                        val targetRow = (cy / ch).toInt().coerceIn(0, rows - 1)
                                                        val releasedInPlace = dragMovedPx < tapOpenMenuThresholdPx
                                                        draggingPkg = null
                                                        dragDelta = Offset.Zero
                                                        if (releasedInPlace) {
                                                            currentOnLongPressApp(entry)
                                                        } else if (targetCol != placement.col || targetRow != placement.row) {
                                                            currentOnMoveOrSwap(placement.packageName, targetCol, targetRow)
                                                        }
                                                    },
                                                    onDragCancel = {
                                                        draggingPkg = null
                                                        dragDelta = Offset.Zero
                                                    }
                                                )
                                            }
                                    }
                                )
                                .padding(horizontal = 4.dp, vertical = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Image(
                                bitmap = bmp,
                                contentDescription = entry.label,
                                contentScale = ContentScale.Crop,
                                alpha = if (isDragging) 0.92f else 1f,
                                modifier = Modifier
                                    .size(iconSize)
                                    .clip(RoundedCornerShape(15.dp))
                            )
                            if (showLabels) {
                                Spacer(Modifier.height(3.dp))
                                Text(
                                    text = entry.label,
                                    color = Color.White,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Center,
                                    style = TextStyle(
                                        shadow = Shadow(
                                            color = Color(0xF0000000),
                                            offset = Offset(0f, 1.4f),
                                            blurRadius = 5f
                                        )
                                    )
                                )
                            }
                        }

                        if (editMode && !isDragging) {
                            Surface(
                                shape = CircleShape,
                                color = Color(0xFFDC2626),
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .size(22.dp)
                                    .clickable { onRemove(placement.packageName) }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text("✕", color = Color.White, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LauncherWidgetSlot(
    entry: LauncherWidgetEntry,
    providerInfo: AppWidgetProviderInfo,
    appWidgetHost: AppWidgetHost,
    editMode: Boolean,
    onResize: (nextWidthDp: Int, nextHeightDp: Int) -> Unit,
    onRemove: () -> Unit
) {
    Box(modifier = Modifier.width(entry.widthDp.dp)) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = Color(0x00000000),
            border = if (editMode) BorderStroke(1.5.dp, Color(0xFF38BDF8)) else null,
            modifier = Modifier
                .fillMaxWidth()
                .height(entry.heightDp.dp)
        ) {
            AndroidView(
                factory = { ctx ->
                    appWidgetHost.createView(ctx, entry.appWidgetId, providerInfo).apply {
                        setAppWidget(entry.appWidgetId, providerInfo)
                    }
                },
                modifier = Modifier.fillMaxSize()
            )
        }
        if (editMode) {
            Row(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                SmallBadgeButton("↔") {
                    val nextW = if (entry.widthDp + 48 > LauncherWidgetEntry.MAX_WIDTH_DP) {
                        LauncherWidgetEntry.MIN_WIDTH_DP
                    } else entry.widthDp + 48
                    onResize(nextW, entry.heightDp)
                }
                SmallBadgeButton("↕") {
                    val nextH = if (entry.heightDp + 28 > LauncherWidgetEntry.MAX_HEIGHT_DP) {
                        LauncherWidgetEntry.MIN_HEIGHT_DP
                    } else entry.heightDp + 28
                    onResize(entry.widthDp, nextH)
                }
                SmallBadgeButton("✕", Color(0xFFDC2626), onRemove)
            }
        }
    }
}

@Composable
private fun SmallBadgeButton(
    text: String,
    bgColor: Color = Color(0xDD0F172A),
    onClick: () -> Unit
) {
    Surface(
        shape = CircleShape,
        color = bgColor,
        border = BorderStroke(1.dp, Color(0x66FFFFFF)),
        modifier = Modifier
            .size(24.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(text, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun LauncherPillButton(
    label: String,
    icon: (@Composable () -> Unit)? = null,
    accentColor: Color? = null,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = accentColor ?: Color(0x99090D16),
        border = BorderStroke(1.dp, if (accentColor != null) Color(0x88FFFFFF) else Color(0x44FFFFFF)),
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            icon?.invoke()
            Text(
                text = label,
                color = Color.White,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
private fun WallpaperModeDialog(
    currentMode: WallpaperMode,
    onSelectDynamic: () -> Unit,
    onSelectUniversal: () -> Unit,
    onPickGallery: () -> Unit,
    onUseSystem: () -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = Color(0xF511151E),
            border = BorderStroke(1.dp, CockpitColors.SurfaceStroke),
            modifier = Modifier.fillMaxWidth(0.84f)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = stringResource(R.string.wp_dialog_title),
                    color = Color.White,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
                WallpaperOptionRow(
                    title = stringResource(R.string.wp_mode_universal),
                    subtitle = stringResource(R.string.wp_mode_universal_desc),
                    selected = currentMode == WallpaperMode.DYNAMIC_UNIVERSAL,
                    onClick = onSelectUniversal
                )
                WallpaperOptionRow(
                    title = stringResource(R.string.wp_mode_dynamic_xl7),
                    subtitle = stringResource(R.string.wp_mode_dynamic_xl7_desc),
                    selected = currentMode == WallpaperMode.DYNAMIC_XL7,
                    onClick = onSelectDynamic
                )
                WallpaperOptionRow(
                    title = stringResource(R.string.wp_mode_custom),
                    subtitle = stringResource(R.string.wp_mode_custom_desc),
                    selected = currentMode == WallpaperMode.CUSTOM_IMAGE,
                    onClick = onPickGallery
                )
                WallpaperOptionRow(
                    title = stringResource(R.string.wp_mode_system),
                    subtitle = stringResource(R.string.wp_mode_system_desc),
                    selected = currentMode == WallpaperMode.SYSTEM_WALLPAPER,
                    onClick = onUseSystem
                )
                TextButton(onClick = onDismiss, modifier = Modifier.align(Alignment.End)) {
                    Text(stringResource(R.string.launcher_done), color = Color(0xFF7DD3FC))
                }
            }
        }
    }
}

@Composable
private fun WallpaperOptionRow(
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (selected) Color(0x330284C7) else Color(0x18FFFFFF),
        border = BorderStroke(1.dp, if (selected) Color(0xFF38BDF8) else Color(0x28FFFFFF)),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(title, color = Color.White, fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
            Text(subtitle, color = Color(0xFFB6C2D4), fontSize = 11.5.sp)
        }
    }
}

@Composable
private fun ShortcutAddressDialog(
    initialHome: String,
    initialWork: String,
    onSave: (String, String) -> Unit,
    onDismiss: () -> Unit
) {
    var home by remember { mutableStateOf(initialHome) }
    var work by remember { mutableStateOf(initialWork) }
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = Color(0xF511151E),
            border = BorderStroke(1.dp, CockpitColors.SurfaceStroke),
            modifier = Modifier.fillMaxWidth(0.86f)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = stringResource(R.string.shortcut_dialog_title),
                    color = Color.White,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
                OutlinedTextField(
                    value = home,
                    onValueChange = { home = it },
                    label = { Text(stringResource(R.string.shortcut_home_label)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = work,
                    onValueChange = { work = it },
                    label = { Text(stringResource(R.string.shortcut_work_label)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    OutlinedButton(onClick = onDismiss) {
                        Text(stringResource(R.string.btn_update_later))
                    }
                    Spacer(Modifier.width(8.dp))
                    Button(onClick = { onSave(home, work) }) {
                        Text(stringResource(R.string.launcher_done))
                    }
                }
            }
        }
    }
}

@Composable
private fun WidgetPickerDialog(
    providers: List<WidgetProviderUi>,
    onPick: (AppWidgetProviderInfo) -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = Color(0xF511151E),
            border = BorderStroke(1.dp, CockpitColors.SurfaceStroke),
            modifier = Modifier
                .fillMaxWidth(0.9f)
                .fillMaxHeight(0.8f)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = stringResource(R.string.launcher_pick_widget_title),
                        color = CockpitColors.TextPrimary,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.cd_close_drawer),
                        tint = CockpitColors.TextPrimary,
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onDismiss)
                            .padding(4.dp)
                    )
                }
                Spacer(Modifier.height(10.dp))
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(providers, key = { it.info.provider.flattenToString() }) { p ->
                        val bmp = remember(p.info.provider.flattenToString()) {
                            p.icon?.toBitmap(width = 72, height = 72)?.asImageBitmap()
                        }
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = CockpitColors.SurfaceElevated,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onPick(p.info) }
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                if (bmp != null) {
                                    Image(
                                        bitmap = bmp,
                                        contentDescription = null,
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = p.widgetLabel,
                                        color = CockpitColors.TextPrimary,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${p.appLabel} · ${(p.info.minWidth / 70).coerceAtLeast(1)}×${(p.info.minHeight / 70).coerceAtLeast(1)}",
                                        color = CockpitColors.TextSecondary,
                                        fontSize = 12.sp,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeAppPickerDialog(
    allApps: List<AppDrawerEntry>,
    selected: Set<String>,
    onToggle: (String) -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = Color(0xF511151E),
            border = BorderStroke(1.dp, CockpitColors.SurfaceStroke),
            modifier = Modifier
                .fillMaxWidth(0.9f)
                .fillMaxHeight(0.8f)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = stringResource(R.string.launcher_pick_home_apps_title, selected.size),
                        color = CockpitColors.TextPrimary,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.cd_close_drawer),
                        tint = CockpitColors.TextPrimary,
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onDismiss)
                            .padding(4.dp)
                    )
                }
                Spacer(Modifier.height(10.dp))
                LazyVerticalGrid(
                    columns = GridCells.Fixed(4),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(allApps, key = { it.packageName }) { app ->
                        val isSelected = app.packageName in selected
                        val bmp = remember(app.packageName) {
                            app.icon.toBitmap(width = 80, height = 80).asImageBitmap()
                        }
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (isSelected) Color(0x330284C7) else CockpitColors.SurfaceElevated,
                            border = BorderStroke(1.dp, if (isSelected) Color(0xFF38BDF8) else Color.Transparent),
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onToggle(app.packageName) }
                        ) {
                            Column(
                                modifier = Modifier.padding(8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Image(
                                    bitmap = bmp,
                                    contentDescription = app.label,
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = app.label,
                                    color = Color.White,
                                    fontSize = 11.sp,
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
