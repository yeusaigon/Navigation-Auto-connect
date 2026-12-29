package vn.connectopen.nav

import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import vn.connectopen.nav.data.CarAppFilterPolicy
import vn.connectopen.nav.data.NavPreferencesStore
import vn.connectopen.nav.data.NavSettings
import vn.connectopen.nav.data.RecentAppsPolicy
import vn.connectopen.nav.ui.theme.CockpitColors
import vn.connectopen.nav.ui.theme.NavConnectTheme

data class AppDrawerEntry(
    val packageName: String,
    val label: String,
    val icon: Drawable
)

/**
 * Driver-first All Apps quick-launch grid opened from the fixed left-corner All Apps button.
 */
class AllAppsActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val apps = loadLaunchableApps()
        val store = NavPreferencesStore(applicationContext)

        setContent {
            val settings by store.settingsFlow.collectAsState(initial = NavSettings())
            val filterPair by store.launcherFilterOverridesFlow.collectAsState(initial = emptySet<String>() to emptySet())
            var isEditFilterMode by remember { mutableStateOf(false) }
            val scope = rememberCoroutineScope()

            NavConnectTheme {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .safeDrawingPadding()
                ) {
                    CarAppDrawerOverlay(
                        allApps = apps,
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
                            runCatching {
                                val launchIntent = packageManager.getLaunchIntentForPackage(entry.packageName)?.apply {
                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
                                }
                                if (launchIntent != null) {
                                    startActivity(launchIntent)
                                    CoroutineScope(Dispatchers.IO).launch {
                                        store.update { it }
                                    }
                                }
                            }
                            finish()
                        },
                        onDismiss = { finish() }
                    )
                }
            }
        }
    }

    private fun loadLaunchableApps(): List<AppDrawerEntry> {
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
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun CarAppDrawerOverlay(
    allApps: List<AppDrawerEntry>,
    autoFilterEnabled: Boolean,
    manualShown: Set<String>,
    manualHidden: Set<String>,
    isEditFilterMode: Boolean,
    homePinnedPackages: Set<String> = emptySet(),
    onToggleAutoFilter: (Boolean) -> Unit,
    onToggleEditFilter: () -> Unit,
    onToggleAppVisibility: (packageName: String, currentlyVisible: Boolean) -> Unit,
    onToggleHomePin: ((String) -> Unit)? = null,
    onOpenAppInfo: ((String) -> Unit)? = null,
    onUninstallApp: ((String) -> Unit)? = null,
    onLaunchApp: (AppDrawerEntry) -> Unit,
    onDismiss: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    var searchExpanded by remember { mutableStateOf(false) }
    var menuTarget by remember { mutableStateOf<AppDrawerEntry?>(null) }
    val filtered = remember(allApps, query, autoFilterEnabled, manualShown, manualHidden, isEditFilterMode) {
        val q = query.trim()
        allApps.filter { app ->
            val matchesQuery = q.isEmpty() || app.label.contains(q, ignoreCase = true)
            if (!matchesQuery) return@filter false
            if (isEditFilterMode) return@filter true
            CarAppFilterPolicy.shouldDisplayInDrawer(
                packageName = app.packageName,
                label = app.label,
                autoFilterEnabled = autoFilterEnabled,
                manualShown = manualShown,
                manualHidden = manualHidden
            )
        }
    }
    val visibleCount = remember(allApps, autoFilterEnabled, manualShown, manualHidden) {
        allApps.count {
            CarAppFilterPolicy.shouldDisplayInDrawer(
                packageName = it.packageName,
                label = it.label,
                autoFilterEnabled = autoFilterEnabled,
                manualShown = manualShown,
                manualHidden = manualHidden
            )
        }
    }
    val cfg = LocalConfiguration.current
    val columns = when {
        cfg.screenWidthDp >= 1000 -> 6
        cfg.screenWidthDp >= 700 -> 5
        else -> 4
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xD905080F))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            )
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                ),
            shape = RoundedCornerShape(24.dp),
            color = Color(0xF211151E),
            border = BorderStroke(1.dp, CockpitColors.SurfaceStroke)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = stringResource(R.string.all_apps_title),
                        color = CockpitColors.TextPrimary,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (autoFilterEnabled) Color(0x3310B981) else Color(0x22FFFFFF),
                        border = BorderStroke(1.dp, if (autoFilterEnabled) Color(0xFF34D399) else CockpitColors.SurfaceStroke),
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .clickable { onToggleAutoFilter(!autoFilterEnabled) }
                    ) {
                        Text(
                            text = if (autoFilterEnabled) {
                                stringResource(R.string.drawer_auto_filter_on, visibleCount, allApps.size)
                            } else {
                                stringResource(R.string.drawer_auto_filter_off, allApps.size)
                            },
                            color = if (autoFilterEnabled) Color(0xFF6EE7B7) else CockpitColors.TextPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (isEditFilterMode) Color(0x440284C7) else Color(0x22FFFFFF),
                        border = BorderStroke(1.dp, if (isEditFilterMode) Color(0xFF38BDF8) else CockpitColors.SurfaceStroke),
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .clickable(onClick = onToggleEditFilter)
                    ) {
                        Text(
                            text = stringResource(if (isEditFilterMode) R.string.launcher_done else R.string.drawer_edit_filter),
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                    Spacer(Modifier.weight(1f))
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (searchExpanded) Color(0x440284C7) else Color(0x22FFFFFF),
                        border = BorderStroke(1.dp, if (searchExpanded) Color(0xFF38BDF8) else CockpitColors.SurfaceStroke),
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .clickable {
                                searchExpanded = !searchExpanded
                                if (!searchExpanded) query = ""
                            }
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = stringResource(R.string.drawer_search_toggle),
                                tint = if (searchExpanded) Color(0xFF7DD3FC) else Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = stringResource(R.string.drawer_search_toggle),
                                color = if (searchExpanded) Color(0xFF7DD3FC) else Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(CockpitColors.TonalButtonBg)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.cd_close_drawer),
                            tint = CockpitColors.TextPrimary
                        )
                    }
                }

                if (searchExpanded) {
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        placeholder = {
                            Text(
                                text = stringResource(R.string.all_apps_search_hint),
                                color = CockpitColors.TextSecondary,
                                fontSize = 12.5.sp
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = null,
                                tint = CockpitColors.TextSecondary
                            )
                        },
                        trailingIcon = if (query.isNotEmpty()) {
                            {
                                IconButton(onClick = { query = "" }) {
                                    Icon(Icons.Rounded.Close, contentDescription = null, tint = CockpitColors.TextSecondary)
                                }
                            }
                        } else null,
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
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
                }

                Spacer(Modifier.height(10.dp))

                LazyVerticalGrid(
                    columns = GridCells.Fixed(columns),
                    contentPadding = PaddingValues(bottom = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(filtered, key = { it.packageName }) { app ->
                        val currentlyVisible = CarAppFilterPolicy.shouldDisplayInDrawer(
                            packageName = app.packageName,
                            label = app.label,
                            autoFilterEnabled = autoFilterEnabled,
                            manualShown = manualShown,
                            manualHidden = manualHidden
                        )
                        val bitmap = remember(app.packageName) {
                            app.icon.toBitmap(width = 96, height = 96).asImageBitmap()
                        }
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .combinedClickable(
                                    onClick = {
                                        if (isEditFilterMode) {
                                            onToggleAppVisibility(app.packageName, currentlyVisible)
                                        } else {
                                            onLaunchApp(app)
                                        }
                                    },
                                    onLongClick = {
                                        if (!isEditFilterMode && (onToggleHomePin != null || onOpenAppInfo != null || onUninstallApp != null)) {
                                            menuTarget = app
                                        }
                                    }
                                ),
                            shape = RoundedCornerShape(16.dp),
                            color = when {
                                isEditFilterMode && currentlyVisible -> Color(0x3310B981)
                                isEditFilterMode -> Color(0x220F172A)
                                else -> CockpitColors.SurfaceElevated.copy(alpha = 0.72f)
                            },
                            border = BorderStroke(
                                1.dp,
                                when {
                                    isEditFilterMode && currentlyVisible -> Color(0xFF34D399)
                                    else -> CockpitColors.SurfaceStroke
                                }
                            )
                        ) {
                            Box {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 8.dp, vertical = 12.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Image(
                                        bitmap = bitmap,
                                        contentDescription = app.label,
                                        contentScale = ContentScale.Crop,
                                        alpha = if (!isEditFilterMode || currentlyVisible) 1f else 0.42f,
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clip(CircleShape)
                                    )
                                    Spacer(Modifier.height(7.dp))
                                    Text(
                                        text = app.label,
                                        color = if (!isEditFilterMode || currentlyVisible) CockpitColors.TextPrimary else CockpitColors.TextSecondary,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        textAlign = TextAlign.Center
                                    )
                                }
                                if (isEditFilterMode) {
                                    Surface(
                                        shape = CircleShape,
                                        color = if (currentlyVisible) Color(0xFF10B981) else Color(0xFF475569),
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(6.dp)
                                            .size(18.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = if (currentlyVisible) "✓" else "✕",
                                                color = Color.White,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                } else if (app.packageName in homePinnedPackages) {
                                    Text(
                                        text = "★",
                                        color = Color(0xFFFBBF24),
                                        fontSize = 12.sp,
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(6.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    val activeMenu = menuTarget
    if (activeMenu != null) {
        AppQuickActionDialog(
            appLabel = activeMenu.label,
            isPinnedOnHome = activeMenu.packageName in homePinnedPackages,
            onTogglePin = onToggleHomePin?.let { cb ->
                {
                    cb(activeMenu.packageName)
                    menuTarget = null
                }
            },
            onAppInfo = onOpenAppInfo?.let { cb ->
                {
                    cb(activeMenu.packageName)
                    menuTarget = null
                }
            },
            onUninstall = onUninstallApp?.let { cb ->
                {
                    cb(activeMenu.packageName)
                    menuTarget = null
                }
            },
            onDismiss = { menuTarget = null }
        )
    }
}

@Composable
fun AppQuickActionDialog(
    appLabel: String,
    isPinnedOnHome: Boolean,
    onTogglePin: (() -> Unit)?,
    onAppInfo: (() -> Unit)?,
    onUninstall: (() -> Unit)?,
    onDismiss: () -> Unit
) {
    androidx.compose.ui.window.Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = Color(0xF511151E),
            border = BorderStroke(1.dp, CockpitColors.SurfaceStroke),
            modifier = Modifier.fillMaxWidth(0.72f)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = appLabel,
                    color = Color(0xFF7DD3FC),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (onTogglePin != null) {
                    QuickMenuRow(
                        label = stringResource(
                            if (isPinnedOnHome) R.string.qm_unpin_home else R.string.qm_pin_home
                        ),
                        accent = Color(0xFFFBBF24),
                        onClick = onTogglePin
                    )
                }
                if (onAppInfo != null) {
                    QuickMenuRow(
                        label = stringResource(R.string.qm_app_info),
                        accent = Color(0xFF93C5FD),
                        onClick = onAppInfo
                    )
                }
                if (onUninstall != null) {
                    QuickMenuRow(
                        label = stringResource(R.string.qm_uninstall),
                        accent = Color(0xFFF87171),
                        onClick = onUninstall
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickMenuRow(
    label: String,
    accent: Color,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = Color(0x1EFFFFFF),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
    ) {
        Text(
            text = label,
            color = accent,
            fontSize = 13.5.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp)
        )
    }
}
