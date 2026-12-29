package vn.connectopen.nav

import android.app.Activity
import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import vn.connectopen.nav.data.CarAppFilterPolicy
import vn.connectopen.nav.data.LauncherWidgetEntry
import vn.connectopen.nav.data.NavPreferencesStore
import vn.connectopen.nav.data.NavSettings
import vn.connectopen.nav.data.RecentAppsPolicy
import vn.connectopen.nav.ui.theme.CockpitColors
import vn.connectopen.nav.ui.theme.NavConnectTheme

private data class WidgetProviderUi(
    val info: AppWidgetProviderInfo,
    val appLabel: String,
    val widgetLabel: String,
    val icon: Drawable?
)

/**
 * Simple, driver-first Car Home Launcher integrated seamlessly with Nav Connect's continuous bar:
 * - Preserves the car head unit's existing system wallpaper untouched (Theme.NavConnect.Wallpaper)
 * - Auto-clears bottom margin so docked bar & fixed clock never cover icons or widgets
 * - Hosts real Android AppWidgets (FM Live, Music, Weather, etc.) via AppWidgetHost
 * - Auto-filters car apps in the integrated App Drawer with 1-tap show/hide overrides
 */
class CarLauncherActivity : ComponentActivity() {

    private lateinit var appWidgetManager: AppWidgetManager
    private lateinit var appWidgetHost: AppWidgetHost
    private lateinit var store: NavPreferencesStore

    private val showDrawerState = mutableStateOf(false)
    private val editModeState = mutableStateOf(false)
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

    @OptIn(ExperimentalFoundationApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        appWidgetManager = AppWidgetManager.getInstance(applicationContext)
        appWidgetHost = AppWidgetHost(applicationContext, APPWIDGET_HOST_ID)
        store = NavPreferencesStore(applicationContext)
        handleIncomingIntent(intent)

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
            val savedWidgets by store.launcherWidgetsFlow.collectAsState(initial = emptyList())
            val filterPair by store.launcherFilterOverridesFlow.collectAsState(initial = emptySet<String>() to emptySet())
            val installedApps = remember { loadInstalledApps() }
            val installedByPkg = remember(installedApps) { installedApps.associateBy { it.packageName } }
            val installedPkgs = remember(installedApps) { installedApps.map { it.packageName } }
            val scope = rememberCoroutineScope()

            val homeDockPackages = remember(homeAppsPair, installedPkgs) {
                CarAppFilterPolicy.resolveHomeDockApps(
                    savedDock = homeAppsPair.first,
                    hasCustomizedDock = homeAppsPair.second,
                    installedLaunchables = installedPkgs,
                    maxCount = 5
                )
            }

            var showWidgetPicker by remember { mutableStateOf(false) }
            var showHomeAppPicker by remember { mutableStateOf(false) }
            var isEditFilterMode by remember { mutableStateOf(false) }

            val bottomSafeDp = remember(settings.barThicknessDp, settings.showClock) {
                val minForBar = settings.barThicknessDp + 10
                maxOf(minForBar, if (settings.showClock) 56 else 36)
            }

            NavConnectTheme(darkTheme = true) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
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
                        .safeDrawingPadding()
                        .padding(start = 14.dp, top = 10.dp, end = 14.dp, bottom = bottomSafeDp.dp)
                ) {
                    // 1. Subtle unobtrusive top-right quick launcher tools pill (keeps center wallpaper clear)
                    Row(
                        modifier = Modifier.align(Alignment.TopEnd),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (editModeState.value) {
                            LauncherPillButton(
                                label = stringResource(R.string.launcher_add_widget),
                                icon = { Icon(Icons.Rounded.Widgets, contentDescription = null, tint = Color.White, modifier = Modifier.size(15.dp)) },
                                accent = true,
                                onClick = { showWidgetPicker = true }
                            )
                            LauncherPillButton(
                                label = stringResource(R.string.launcher_edit_home_apps),
                                icon = { Icon(Icons.Rounded.Add, contentDescription = null, tint = Color.White, modifier = Modifier.size(15.dp)) },
                                onClick = { showHomeAppPicker = true }
                            )
                            LauncherPillButton(
                                label = stringResource(R.string.launcher_done),
                                onClick = { editModeState.value = false }
                            )
                        } else {
                            LauncherPillButton(
                                label = stringResource(R.string.launcher_customize_short),
                                icon = { Icon(Icons.Rounded.Tune, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp)) },
                                subtle = true,
                                onClick = { editModeState.value = true }
                            )
                            LauncherPillButton(
                                label = stringResource(R.string.settings_title),
                                icon = { Icon(Icons.Rounded.Settings, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp)) },
                                subtle = true,
                                onClick = { openNavSettings() }
                            )
                        }
                    }

                    // 2. Left Vertical Home Shortcut Column + Bottom-Left/Center Widget Host Row
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .width(76.dp)
                                .fillMaxHeight()
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            homeDockPackages.forEach { pkg ->
                                val item = installedByPkg[pkg] ?: return@forEach
                                val bmp = remember(pkg) { item.icon.toBitmap(width = 96, height = 96).asImageBitmap() }
                                Box {
                                    Column(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(14.dp))
                                            .combinedClickable(
                                                onClick = { launchPackage(pkg) },
                                                onLongClick = { editModeState.value = true }
                                            )
                                            .padding(horizontal = 4.dp, vertical = 4.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Image(
                                            bitmap = bmp,
                                            contentDescription = item.label,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .size(50.dp)
                                                .clip(RoundedCornerShape(13.dp))
                                        )
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            text = item.label,
                                            color = Color.White,
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            textAlign = TextAlign.Center,
                                            style = TextStyle(
                                                shadow = Shadow(
                                                    color = Color(0xE6000000),
                                                    offset = Offset(0f, 1.5f),
                                                    blurRadius = 4f
                                                )
                                            )
                                        )
                                    }
                                    if (editModeState.value) {
                                        Surface(
                                            shape = CircleShape,
                                            color = Color(0xFFDC2626),
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .size(20.dp)
                                                .clickable {
                                                    val updated = homeDockPackages.filterNot { it == pkg }
                                                    scope.launch { store.saveLauncherHomeApps(updated) }
                                                }
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Text("✕", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Right canvas bottom-aligned Android AppWidget row (keeps top wallpaper illustration clear!)
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                            contentAlignment = Alignment.BottomStart
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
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

                                if (editModeState.value) {
                                    Surface(
                                        shape = RoundedCornerShape(18.dp),
                                        color = Color(0x990B1220),
                                        border = BorderStroke(1.5.dp, Color(0xFF38BDF8)),
                                        modifier = Modifier
                                            .height(92.dp)
                                            .width(180.dp)
                                            .clickable { showWidgetPicker = true }
                                    ) {
                                        Column(
                                            modifier = Modifier.fillMaxSize().padding(12.dp),
                                            verticalArrangement = Arrangement.Center,
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            Icon(Icons.Rounded.Add, contentDescription = null, tint = Color(0xFF38BDF8), modifier = Modifier.size(24.dp))
                                            Spacer(Modifier.height(4.dp))
                                            Text(
                                                text = stringResource(R.string.launcher_add_widget),
                                                color = Color.White,
                                                fontSize = 12.5.sp,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 3. Integrated Auto-Filtered Car App Drawer Overlay (triggered by ⊞ button)
                    if (showDrawerState.value) {
                        CarAppDrawerOverlay(
                            allApps = installedApps,
                            autoFilterEnabled = settings.launcherAutoFilterCarApps,
                            manualShown = filterPair.first,
                            manualHidden = filterPair.second,
                            isEditFilterMode = isEditFilterMode,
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
                            onLaunchApp = { entry ->
                                showDrawerState.value = false
                                isEditFilterMode = false
                                launchPackage(entry.packageName)
                            },
                            onDismiss = {
                                showDrawerState.value = false
                                isEditFilterMode = false
                            }
                        )
                    }

                    // Widget Provider Picker Dialog
                    if (showWidgetPicker) {
                        val providers = remember { loadWidgetProviders() }
                        WidgetPickerDialog(
                            providers = providers,
                            onPick = { prov ->
                                showWidgetPicker = false
                                beginBindWidget(prov.info)
                            },
                            onDismiss = { showWidgetPicker = false }
                        )
                    }

                    // Home Left Dock App Picker Dialog
                    if (showHomeAppPicker) {
                        HomeAppPickerDialog(
                            apps = installedApps,
                            selectedPackages = homeDockPackages.toSet(),
                            onToggle = { pkg ->
                                val next = if (pkg in homeDockPackages) {
                                    homeDockPackages.filterNot { it == pkg }
                                } else {
                                    (homeDockPackages + pkg).take(5)
                                }
                                scope.launch { store.saveLauncherHomeApps(next) }
                            },
                            onDismiss = { showHomeAppPicker = false }
                        )
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingIntent(intent)
    }

    override fun onStart() {
        super.onStart()
        runCatching { appWidgetHost.startListening() }
    }

    override fun onStop() {
        super.onStop()
        runCatching { appWidgetHost.stopListening() }
    }

    private fun handleIncomingIntent(intent: Intent?) {
        val openDrawer = intent?.getBooleanExtra(EXTRA_OPEN_DRAWER, false) == true
        if (openDrawer) {
            editModeState.value = false
            showDrawerState.value = !showDrawerState.value
        } else if (intent?.hasCategory(Intent.CATEGORY_HOME) == true) {
            showDrawerState.value = false
            editModeState.value = false
        }
    }

    private fun beginBindWidget(info: AppWidgetProviderInfo) {
        val appWidgetId = runCatching { appWidgetHost.allocateAppWidgetId() }.getOrElse {
            Toast.makeText(this, getString(R.string.launcher_widget_error), Toast.LENGTH_SHORT).show()
            return
        }
        val bound = runCatching {
            appWidgetManager.bindAppWidgetIdIfAllowed(appWidgetId, info.provider)
        }.getOrDefault(false)

        if (bound) {
            finalizeOrConfigureWidget(appWidgetId, info)
        } else {
            pendingBindProvider = info
            val bindIntent = Intent(AppWidgetManager.ACTION_APPWIDGET_BIND).apply {
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER, info.provider)
            }
            runCatching { bindWidgetLauncher.launch(bindIntent) }.onFailure {
                pendingBindProvider = null
                runCatching { appWidgetHost.deleteAppWidgetId(appWidgetId) }
                Toast.makeText(this, getString(R.string.launcher_widget_error), Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun finalizeOrConfigureWidget(appWidgetId: Int, info: AppWidgetProviderInfo?) {
        val cfgComponent = info?.configure
        if (cfgComponent != null) {
            pendingConfigureId = appWidgetId
            val cfgIntent = Intent(AppWidgetManager.ACTION_APPWIDGET_CONFIGURE).apply {
                component = cfgComponent
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
            }
            runCatching { configureWidgetLauncher.launch(cfgIntent) }.onFailure {
                pendingConfigureId = AppWidgetManager.INVALID_APPWIDGET_ID
                persistNewWidget(appWidgetId, info)
            }
        } else {
            persistNewWidget(appWidgetId, info)
        }
    }

    private fun persistNewWidget(appWidgetId: Int, info: AppWidgetProviderInfo? = null) {
        val resolvedInfo = info ?: runCatching { appWidgetManager.getAppWidgetInfo(appWidgetId) }.getOrNull()
        val wDp = (resolvedInfo?.minWidth ?: LauncherWidgetEntry.DEFAULT_WIDTH_DP)
            .coerceIn(LauncherWidgetEntry.MIN_WIDTH_DP, LauncherWidgetEntry.MAX_WIDTH_DP)
        val hDp = (resolvedInfo?.minHeight ?: LauncherWidgetEntry.DEFAULT_HEIGHT_DP)
            .coerceIn(LauncherWidgetEntry.MIN_HEIGHT_DP, LauncherWidgetEntry.MAX_HEIGHT_DP)

        kotlinx.coroutines.CoroutineScope(Dispatchers.IO).launch {
            val current = runCatching { store.launcherWidgetsFlow.first() }.getOrDefault(emptyList())
            val updated = (current + LauncherWidgetEntry(appWidgetId, wDp, hDp)).distinctBy { it.appWidgetId }
            store.saveLauncherWidgets(updated)
        }
    }

    private fun launchPackage(pkg: String) {
        runCatching {
            val intent = packageManager.getLaunchIntentForPackage(pkg)?.apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
            }
            if (intent != null) startActivity(intent)
        }
    }

    private fun openNavSettings() {
        runCatching {
            startActivity(Intent(this, MainActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            })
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
            AppDrawerEntry(pkg, label, icon)
        }.sortedWith(
            compareBy<AppDrawerEntry> {
                val idx = RecentAppsPolicy.PREFERRED_CAR_SEED_PACKAGES.indexOf(it.packageName)
                if (idx >= 0) idx else Int.MAX_VALUE
            }.thenBy { it.label.lowercase() }
        )
    }

    private fun loadWidgetProviders(): List<WidgetProviderUi> {
        val pm = packageManager
        return runCatching {
            appWidgetManager.installedProviders.mapNotNull { info ->
                val pkg = info.provider.packageName
                val appLabel = runCatching {
                    pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString()
                }.getOrDefault(pkg)
                val widgetLabel = runCatching { info.loadLabel(pm) }.getOrDefault("").ifBlank { appLabel }
                val icon = runCatching { pm.getApplicationIcon(pkg) }.getOrNull()
                WidgetProviderUi(info, appLabel, widgetLabel, icon)
            }.sortedWith(
                compareBy<WidgetProviderUi> {
                    if (CarAppFilterPolicy.isAutoCarApp(it.info.provider.packageName, it.appLabel)) 0 else 1
                }.thenBy { it.appLabel.lowercase() }
            )
        }.getOrDefault(emptyList())
    }

    companion object {
        const val APPWIDGET_HOST_ID = 0x4E4156 // "NAV"
        const val EXTRA_OPEN_DRAWER = "extra_open_drawer"
    }
}

@Composable
private fun LauncherPillButton(
    label: String,
    icon: (@Composable () -> Unit)? = null,
    accent: Boolean = false,
    subtle: Boolean = false,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = when {
            accent -> Color(0xCC0284C7)
            subtle -> Color(0x7A090D16)
            else -> Color(0xCC111827)
        },
        border = BorderStroke(1.dp, if (accent) Color(0xFF7DD3FC) else Color.White.copy(alpha = 0.22f)),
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
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun LauncherWidgetSlot(
    entry: LauncherWidgetEntry,
    providerInfo: AppWidgetProviderInfo,
    appWidgetHost: AppWidgetHost,
    editMode: Boolean,
    onResize: (Int, Int) -> Unit,
    onRemove: () -> Unit
) {
    Box(
        modifier = Modifier
            .width(entry.widthDp.dp)
            .height(entry.heightDp.dp)
            .clip(RoundedCornerShape(18.dp))
            .then(
                if (editMode) {
                    Modifier
                        .background(Color(0x550F172A))
                } else Modifier
            )
    ) {
        AndroidView(
            factory = { ctx ->
                appWidgetHost.createView(ctx, entry.appWidgetId, providerInfo).apply {
                    setAppWidget(entry.appWidgetId, providerInfo)
                }
            },
            modifier = Modifier.fillMaxSize()
        )
        if (editMode) {
            Row(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp)
                    .background(Color(0xD9090D16), RoundedCornerShape(999.dp))
                    .padding(horizontal = 6.dp, vertical = 3.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "↔",
                    color = Color(0xFF7DD3FC),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.clickable {
                        val nextW = when {
                            entry.widthDp < 280 -> 340
                            entry.widthDp < 420 -> 460
                            else -> 220
                        }
                        onResize(nextW, entry.heightDp)
                    }
                )
                Text(
                    text = "↕",
                    color = Color(0xFF34D399),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.clickable {
                        val nextH = when {
                            entry.heightDp < 105 -> 126
                            entry.heightDp < 150 -> 170
                            else -> 88
                        }
                        onResize(entry.widthDp, nextH)
                    }
                )
                Text(
                    text = "✕",
                    color = Color(0xFFF87171),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.clickable(onClick = onRemove)
                )
            }
        }
    }
}

@Composable
private fun WidgetPickerDialog(
    providers: List<WidgetProviderUi>,
    onPick: (WidgetProviderUi) -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = Color(0xF511151E),
            border = BorderStroke(1.dp, CockpitColors.SurfaceStroke),
            modifier = Modifier.fillMaxWidth().height(420.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = stringResource(R.string.launcher_pick_widget_title),
                        color = Color.White,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.cd_close_drawer),
                        tint = Color.White,
                        modifier = Modifier.size(22.dp).clickable(onClick = onDismiss)
                    )
                }
                Spacer(Modifier.height(10.dp))
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(providers, key = { it.info.provider.flattenToString() }) { item ->
                        val bmp = item.icon?.let {
                            remember(item.info.provider) { it.toBitmap(width = 72, height = 72).asImageBitmap() }
                        }
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = CockpitColors.SurfaceElevated,
                            border = BorderStroke(1.dp, CockpitColors.SurfaceStroke),
                            modifier = Modifier.fillMaxWidth().clickable { onPick(item) }
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                if (bmp != null) {
                                    Image(
                                        bitmap = bmp,
                                        contentDescription = item.appLabel,
                                        modifier = Modifier.size(36.dp).clip(RoundedCornerShape(8.dp))
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(item.widgetLabel, color = Color.White, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(item.appLabel, color = CockpitColors.TextSecondary, fontSize = 11.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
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
    apps: List<AppDrawerEntry>,
    selectedPackages: Set<String>,
    onToggle: (String) -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = Color(0xF511151E),
            border = BorderStroke(1.dp, CockpitColors.SurfaceStroke),
            modifier = Modifier.fillMaxWidth().height(420.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = stringResource(R.string.launcher_pick_home_apps_title),
                        color = Color.White,
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = stringResource(R.string.launcher_done),
                        color = Color(0xFF38BDF8),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.clickable(onClick = onDismiss)
                    )
                }
                Spacer(Modifier.height(10.dp))
                LazyVerticalGrid(
                    columns = GridCells.Fixed(4),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(apps, key = { it.packageName }) { app ->
                        val picked = app.packageName in selectedPackages
                        val bmp = remember(app.packageName) { app.icon.toBitmap(width = 72, height = 72).asImageBitmap() }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (picked) Color(0x440284C7) else CockpitColors.SurfaceElevated,
                            border = BorderStroke(1.dp, if (picked) Color(0xFF38BDF8) else CockpitColors.SurfaceStroke),
                            modifier = Modifier.clickable { onToggle(app.packageName) }
                        ) {
                            Column(
                                modifier = Modifier.padding(8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Image(bitmap = bmp, contentDescription = app.label, modifier = Modifier.size(38.dp).clip(RoundedCornerShape(10.dp)))
                                Spacer(Modifier.height(4.dp))
                                Text(app.label, color = Color.White, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
                            }
                        }
                    }
                }
            }
        }
    }
}
