package vn.connectopen.nav.service

import android.Manifest
import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.annotation.SuppressLint
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.location.GnssStatus
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.wifi.ScanResult
import android.net.wifi.WifiManager
import android.net.wifi.WifiNetworkSuggestion
import android.provider.Settings
import android.text.InputType
import android.widget.EditText
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Outline
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.Rect
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.media.AudioAttributes
import android.media.AudioDeviceInfo
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.text.SpannableString
import android.text.Spanned
import android.text.style.ReplacementSpan
import android.util.TypedValue
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.ViewOutlineProvider
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityWindowInfo
import android.view.animation.OvershootInterpolator
import android.view.inputmethod.InputMethodManager
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import vn.connectopen.nav.AllAppsActivity
import vn.connectopen.nav.CarLauncherActivity
import vn.connectopen.nav.MainActivity
import vn.connectopen.nav.R
import vn.connectopen.nav.data.AccurateClockSync
import vn.connectopen.nav.data.ClockCyclePolicy
import vn.connectopen.nav.data.ClockPosition
import vn.connectopen.nav.data.DrivingFatiguePolicy
import vn.connectopen.nav.data.HolidayCalendarPolicy
import vn.connectopen.nav.data.HolidayEmblem
import vn.connectopen.nav.data.HardwareTelemetrySnapshot
import vn.connectopen.nav.data.MajorRoadPolicy
import vn.connectopen.nav.data.MultiSourceRoadFusion
import vn.connectopen.nav.data.NavAction
import vn.connectopen.nav.data.TimeAnchor
import vn.connectopen.nav.data.NavAllAppsBehavior
import vn.connectopen.nav.data.NavBarAlignment
import vn.connectopen.nav.data.NavBarStyle
import vn.connectopen.nav.data.NavDockEdge
import vn.connectopen.nav.data.NavHomeLongPressAction
import vn.connectopen.nav.data.NavIconPack
import vn.connectopen.nav.data.NavPreferencesStore
import vn.connectopen.nav.data.NavQuickAppsMode
import vn.connectopen.nav.data.NavSettings
import vn.connectopen.nav.data.NavSplitPairShortcutPosition
import vn.connectopen.nav.data.NavThemeMode
import vn.connectopen.nav.data.NavVisibilityMode
import vn.connectopen.nav.data.RecentAppsPolicy
import vn.connectopen.nav.data.RoadConfirmationTracker
import vn.connectopen.nav.data.RoadLocationFormatter
import vn.connectopen.nav.data.RoadLocationService
import vn.connectopen.nav.data.RoadSpatialCache
import vn.connectopen.nav.data.RoadSpeechPolicy
import vn.connectopen.nav.data.RoadTrackPoint
import vn.connectopen.nav.data.SpeechTimePolicy
import vn.connectopen.nav.data.SplitAppPair
import vn.connectopen.nav.data.TopBannerMode
import vn.connectopen.nav.data.TopBannerSlotType
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * System-wide car head-unit navigation overlay service:
 * - True 0% transparent option (zero dark horizontal strip)
 * - Fixed left-corner All Apps launcher button (respecting default launcher e.g. Nova)
 * - 4 Navigation keys (Back · Home · Split Screen · Recents) + Voice Microphone
 * - Colored glowing icons with contrast drop shadows so keys stay crisp on any background
 * - Pinned 3-4 favorite apps OR automatic 3-4 most recent apps strip
 * - Right-corner Clock icon + live HH:mm time
 * - Smart Auto-Peek slim handle & Keyboard Auto-Dodge
 */
class CarNavAccessibilityService : AccessibilityService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var prefsStore: NavPreferencesStore
    private lateinit var windowManager: WindowManager
    private val mainHandler = Handler(Looper.getMainLooper())
    private val bounceInterpolator = OvershootInterpolator(1.6f)
    private val dockSpringInterpolator = OvershootInterpolator(2.1f)
    private var dockCollapseRunnable: Runnable? = null
    private var windowBounceRestoreRunnable: Runnable? = null

    private var overlayView: View? = null
    private var layoutParams: WindowManager.LayoutParams? = null
    private var secondaryOverlayView: View? = null
    private var secondaryLayoutParams: WindowManager.LayoutParams? = null
    private var clockOverlayView: View? = null
    private var clockLayoutParams: WindowManager.LayoutParams? = null
    private var wifiGlyphView: ConnectivityGlyphView? = null
    private var wifiPopupOverlay: View? = null
    private var wifiPopupListContainer: LinearLayout? = null
    private var wifiPopupStatusText: TextView? = null
    private var wifiPopupToggleBtn: TextView? = null
    private var wifiPopupPasswordTargetSsid: String? = null
    private var wifiPopupPasswordTargetSecured: Boolean = false
    private var wifiAlertPillOverlay: View? = null
    private var wifiOfflineCheckRunnable: Runnable? = null
    private var wifiAlertDismissRunnable: Runnable? = null
    private var splitDividerAdjustRunnable: Runnable? = null
    private var wifiOfflineNotifiedThisStretch: Boolean = false
    private var wifiAutoReconnectTriedThisStretch: Boolean = false
    private var lastWifiAlertElapsedMs: Long = 0L
    private var wifiOfflineRetryCount: Int = 0
    private var connectivityReceiverRegistered: Boolean = false
    private var lastMeasuredClockWidthPx: Int = 0
    private var splitDrawerOverlay: View? = null
    private var currentSettings: NavSettings = NavSettings()
    private var storedRecentPackages: List<String> = emptyList()
    private var displayQuickPackages: List<String> = emptyList()
    private var displaySplitPairs: List<SplitAppPair> = emptyList()
    private var autoHideAppSet: Set<String> = emptySet()
    private var hiddenByApp: Boolean = false
    private var homeLauncherVisible: Boolean = false
    private var activeForegroundAppPkg: String? = null
    private var bootSplitCheckedThisSession: Boolean = false
    private var bootLaunchRunnable: Runnable? = null
    private var welcomeCheckedThisSession: Boolean = false
    private var welcomeAudioRunnable: Runnable? = null
    private var drivingSession = DrivingFatiguePolicy.SessionState()
    private var currentRoadLabel: String? = null
    private var bestLocationFix: Location? = null
    private var lastRoadLat: Double? = null
    private var lastRoadLng: Double? = null
    private var lastRoadFetchElapsedMs: Long = 0L
    private val roadTraceHistory = ArrayDeque<RoadTrackPoint>(8)
    private val roadConfirmationTracker = RoadConfirmationTracker()
    private val roadSpatialCache = RoadSpatialCache()
    private var roadSpatialCacheLoaded = false
    private var gnssStatusCallback: GnssStatus.Callback? = null
    private var sensorEventListener: SensorEventListener? = null
    private var gnssSatellitesUsed: Int = 0
    private var gnssAvgCn0DbHz: Float = 0f
    private var hardwareCompassHeadingDeg: Float? = null
    private var hardwareYawRateDegPerSec: Float = 0f
    private val latestAccel = FloatArray(3)
    private val latestMag = FloatArray(3)
    private var hasAccelSample = false
    private var hasMagSample = false
    private var roadFreshUntilMs: Long = 0L
    private var observerJob: Job? = null

    private var tempHidden: Boolean = false
    private var keyboardVisible: Boolean = false
    private var autoPeekTucked: Boolean = false
    private var lastRecentsTapMs: Long = 0L

    private var activeClockFlipRunnable: Runnable? = null
    private var activeColonBlinkRunnable: Runnable? = null
    private var activeClockTimeView: SubtitleTextView? = null
    private var activeClockDateView: SubtitleTextView? = null
    private var activeClockBottomRow: LinearLayout? = null
    private var activeTierTopRow: LinearLayout? = null
    private var activeLeftEmblemView: FestiveEmblemView? = null
    private var activeRightEmblemView: FestiveEmblemView? = null
    private var activeTierTextView: SubtitleTextView? = null

    private var colonVisible: Boolean = true
    private var preferHolidayPhase: Boolean = false
    private var lastRenderedKey: RenderKey? = null
    private var lastSpokenHalfHourSlot: String? = null
    private var lastDisplayedMinuteBucket: Long = -1L
    private var lastClockSyncElapsedMs: Long = 0L
    private var isClockSyncing: Boolean = false
    private var timeTickRegistered: Boolean = false
    private var locationListener: LocationListener? = null
    private var locationListening: Boolean = false

    private var tts: TextToSpeech? = null
    private var ttsReady: Boolean = false
    private var pendingSpeechText: String? = null
    private var pendingSpeechVolume: Float = 1.0f
    private var pendingForceVietnamese: Boolean = false
    private var activeFocusRequest: AudioFocusRequest? = null

    private val timeTickReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                Intent.ACTION_TIME_TICK -> onMinuteTick()
                Intent.ACTION_TIME_CHANGED,
                Intent.ACTION_TIMEZONE_CHANGED -> {
                    refreshActiveClockBlock(animateTopSwap = false)
                    if (currentSettings.autoSyncClock) {
                        syncClockAsync(force = true)
                    }
                }
            }
        }
    }

    private val connectivityReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            mainHandler.post {
                updateConnectivityGlyphs()
                if (wifiPopupOverlay != null) {
                    refreshWifiPopupContent()
                }
            }
        }
    }

    private fun registerConnectivityReceiver() {
        if (connectivityReceiverRegistered) return
        val filter = IntentFilter().apply {
            addAction(WifiManager.WIFI_STATE_CHANGED_ACTION)
            addAction(WifiManager.SCAN_RESULTS_AVAILABLE_ACTION)
            @Suppress("DEPRECATION")
            addAction(ConnectivityManager.CONNECTIVITY_ACTION)
        }
        runCatching {
            registerReceiver(connectivityReceiver, filter)
            connectivityReceiverRegistered = true
        }
    }

    private fun unregisterConnectivityReceiver() {
        if (!connectivityReceiverRegistered) return
        runCatching { unregisterReceiver(connectivityReceiver) }
        connectivityReceiverRegistered = false
    }

    /** Returns Pair(isWifiConnected, isWifiWarningOrNoInternet) without extra runtime permissions. */
    private fun readWifiState(): Pair<Boolean, Boolean> {
        val cm = getSystemService(CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return false to false
        val activeNet = cm.activeNetwork
        val caps = if (activeNet != null) cm.getNetworkCapabilities(activeNet) else null
        val onWifi = caps?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true
        val validated = caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED) == true
        if (onWifi && validated) return true to false
        if (onWifi) return false to true
        val wm = applicationContext.getSystemService(WIFI_SERVICE) as? WifiManager
        val wifiEnabled = runCatching { wm?.isWifiEnabled == true }.getOrDefault(false)
        return if (wifiEnabled) false to true else false to false
    }

    @Suppress("DEPRECATION")
    private fun readCurrentWifiSsid(): String? {
        val wm = applicationContext.getSystemService(WIFI_SERVICE) as? WifiManager ?: return null
        val raw = runCatching { wm.connectionInfo?.ssid }.getOrNull()?.trim().orEmpty()
        if (raw.isEmpty() || raw == "<unknown ssid>" || raw == "0x") return null
        return raw.removePrefix("\"").removeSuffix("\"")
    }

    private fun readLastSavedWifiSsid(): String? =
        getSharedPreferences("nav_wifi_cache", MODE_PRIVATE)
            .getString("last_ssid", null)
            ?.takeIf { it.isNotBlank() }

    private fun saveLastWifiSsid(ssid: String) {
        if (ssid.isBlank()) return
        getSharedPreferences("nav_wifi_cache", MODE_PRIVATE)
            .edit()
            .putString("last_ssid", ssid)
            .apply()
    }

    private fun hasValidatedInternet(): Boolean {
        val cm = getSystemService(CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return false
        val net = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(net) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
    }

    private fun isAudioBusy(): Boolean {
        if (WelcomeAudioPlayer.isPlaying() || welcomeAudioRunnable != null) return true
        if (tts?.isSpeaking == true) return true
        val am = getSystemService(AUDIO_SERVICE) as? AudioManager
        return runCatching { am?.isMusicActive == true }.getOrDefault(false)
    }

    private fun isVoiceBusy(): Boolean {
        if (WelcomeAudioPlayer.isPlaying() || welcomeAudioRunnable != null) return true
        return tts?.isSpeaking == true
    }

    private fun maybeSpeakRoadAnnouncement(streetName: String?, hasStreetName: Boolean) {
        if (!currentSettings.speakRoadChangesEnabled || !hasStreetName) return
        val raw = streetName?.trim()?.takeIf { it.isNotEmpty() } ?: return
        val clean = vn.connectopen.nav.data.VietnamNavSpeechDictionary
            .normalizeRoadNameToVietnamese(raw)
            .ifBlank { raw }
        val prefs = getSharedPreferences("nav_road_speech", MODE_PRIVATE)
        val lastStreet = prefs.getString("last_spoken_street", null)
        val lastAtMs = prefs.getLong("last_spoken_at_ms", 0L)
        val nowMs = System.currentTimeMillis()
        if (!RoadSpeechPolicy.shouldSpeakRoad(clean, lastStreet, lastAtMs, nowMs)) return
        // Avoid cutting off welcome audio or another active Nav Connect voice prompt
        if (isVoiceBusy()) return
        val spoken = RoadSpeechPolicy.formatVietnameseMajorRoadSpeech(clean)
        prefs.edit()
            .putString("last_spoken_street", clean)
            .putLong("last_spoken_at_ms", nowMs)
            .apply()
        speakTextWithDucking(
            text = spoken,
            volumeFraction = RoadSpeechPolicy.ROAD_SPEECH_VOLUME_FRACTION,
            forceVietnamese = true
        )
    }

    private fun dismissWifiAlertPill() {
        wifiAlertDismissRunnable?.let { mainHandler.removeCallbacks(it) }
        wifiAlertDismissRunnable = null
        wifiAlertPillOverlay?.let { existing ->
            runCatching { windowManager.removeViewImmediate(existing) }
        }
        wifiAlertPillOverlay = null
    }

    private fun showWifiAlertPill(message: String) {
        dismissWifiAlertPill()
        val pill = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(12), dp(9), dp(14), dp(9))
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#EB0F172A"))
                cornerRadius = dp(999).toFloat()
                setStroke(dp(1), Color.parseColor("#CCFBBF24"))
            }
            setOnClickListener {
                dismissWifiAlertPill()
                if (wifiPopupOverlay == null) showWifiPopupTopRight()
            }
        }
        pill.addView(TextView(this).apply {
            text = "⚠"
            setTextColor(Color.parseColor("#FBBF24"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            setPadding(0, 0, dp(7), 0)
        })
        pill.addView(TextView(this).apply {
            text = message
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f)
            typeface = Typeface.create("sans-serif", Typeface.BOLD)
            maxLines = 1
            ellipsize = android.text.TextUtils.TruncateAt.END
        })

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.END
            x = dp(12)
            y = dp(14)
        }
        runCatching {
            windowManager.addView(pill, params)
            wifiAlertPillOverlay = pill
            val dismissRun = Runnable { dismissWifiAlertPill() }
            wifiAlertDismissRunnable = dismissRun
            mainHandler.postDelayed(dismissRun, 10_000L)
        }
    }

    private fun scheduleSmartWifiCheck(delayMs: Long, resetRetries: Boolean = false) {
        if (!currentSettings.wifiOfflineReminderEnabled) return
        if (resetRetries) wifiOfflineRetryCount = 0
        wifiOfflineCheckRunnable?.let { mainHandler.removeCallbacks(it) }
        val r = Runnable {
            wifiOfflineCheckRunnable = null
            evaluateSmartWifiReminder()
        }
        wifiOfflineCheckRunnable = r
        mainHandler.postDelayed(r, delayMs)
    }

    @Suppress("DEPRECATION")
    private fun evaluateSmartWifiReminder() {
        if (!currentSettings.wifiOfflineReminderEnabled) return
        if (hasValidatedInternet()) {
            wifiOfflineNotifiedThisStretch = false
            wifiAutoReconnectTriedThisStretch = false
            dismissWifiAlertPill()
            return
        }
        val elapsedNow = SystemClock.elapsedRealtime()
        if (wifiOfflineNotifiedThisStretch && (elapsedNow - lastWifiAlertElapsedMs) < 15 * 60_000L) {
            return
        }

        // Best-effort auto-reconnect on Android 8-9 (Android 10+ restricts silent Wi-Fi radio toggling)
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q && !wifiAutoReconnectTriedThisStretch) {
            wifiAutoReconnectTriedThisStretch = true
            val wm = applicationContext.getSystemService(WIFI_SERVICE) as? WifiManager
            if (wm != null) {
                runCatching {
                    if (!wm.isWifiEnabled) wm.isWifiEnabled = true
                    wm.reconnect()
                }
                scheduleSmartWifiCheck(5_500L)
                return
            }
        }

        // Wait cleanly if welcome audio, TTS, or any media/voice is currently active (zero overlap!)
        if (isAudioBusy() && wifiOfflineRetryCount < 5) {
            wifiOfflineRetryCount++
            scheduleSmartWifiCheck(6_000L)
            return
        }

        wifiOfflineNotifiedThisStretch = true
        lastWifiAlertElapsedMs = elapsedNow
        val lastSsid = readLastSavedWifiSsid()
        val pillMsg = if (!lastSsid.isNullOrBlank()) {
            getString(R.string.wifi_offline_pill_last, lastSsid)
        } else {
            getString(R.string.wifi_offline_pill_title)
        }
        showWifiAlertPill(pillMsg)
        // Speak ONLY when cabin audio is quiet to prevent overlapping voice/music
        if (!isAudioBusy()) {
            speakTextWithDucking(getString(R.string.wifi_offline_speech))
        }
    }

    private fun updateConnectivityGlyphs() {
        val (wifiOk, wifiWarn) = readWifiState()
        wifiGlyphView?.let { v ->
            v.isActive = wifiOk
            v.isWarning = wifiWarn
        }
        if (wifiOk) {
            readCurrentWifiSsid()?.let { saveLastWifiSsid(it) }
            wifiOfflineNotifiedThisStretch = false
            wifiAutoReconnectTriedThisStretch = false
            dismissWifiAlertPill()
        } else if (!hasValidatedInternet() && currentSettings.wifiOfflineReminderEnabled) {
            if (!wifiOfflineNotifiedThisStretch && wifiOfflineCheckRunnable == null) {
                scheduleSmartWifiCheck(12_000L, resetRetries = true)
            }
        }
    }

    private fun dismissWifiPopup() {
        wifiPopupOverlay?.let { existing ->
            runCatching { windowManager.removeViewImmediate(existing) }
        }
        wifiPopupOverlay = null
        wifiPopupListContainer = null
        wifiPopupStatusText = null
        wifiPopupToggleBtn = null
        wifiPopupPasswordTargetSsid = null
    }

    private fun toggleWifiPopup() {
        scheduleAutoPeekIfNeeded()
        if (wifiPopupOverlay != null) {
            dismissWifiPopup()
            return
        }
        dismissSplitPairDrawer()
        showWifiPopupTopRight()
    }

    private fun openFullWifiSettings() {
        dismissWifiPopup()
        runCatching {
            startActivity(Intent(Settings.ACTION_WIFI_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }

    @Suppress("DEPRECATION")
    private fun handleWifiToggleButton() {
        val wm = applicationContext.getSystemService(WIFI_SERVICE) as? WifiManager ?: return
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            val next = !runCatching { wm.isWifiEnabled }.getOrDefault(false)
            runCatching { wm.isWifiEnabled = next }
            if (next) runCatching { wm.startScan() }
            mainHandler.postDelayed({
                updateConnectivityGlyphs()
                refreshWifiPopupContent()
            }, 600L)
        } else {
            // Android 10+ prohibits regular APKs from silently toggling the system Wi-Fi radio.
            openFullWifiSettings()
        }
    }

    private fun hasFineLocation(): Boolean =
        ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED

    private fun hasAnyLocation(): Boolean =
        hasFineLocation() ||
            ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED

    private fun isSystemLocationEnabled(): Boolean {
        val lm = getSystemService(LOCATION_SERVICE) as? LocationManager ?: return true
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            runCatching { lm.isLocationEnabled }.getOrDefault(true)
        } else {
            runCatching {
                lm.isProviderEnabled(LocationManager.GPS_PROVIDER) ||
                    lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER)
            }.getOrDefault(true)
        }
    }

    private fun openAppPermissionsSettings() {
        dismissWifiPopup()
        runCatching {
            startActivity(
                Intent(
                    Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    android.net.Uri.fromParts("package", packageName, null)
                ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
    }

    private fun openSystemLocationSettings() {
        dismissWifiPopup()
        runCatching {
            startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }

    private fun isSecuredScanResult(res: ScanResult): Boolean {
        val caps = res.capabilities.orEmpty().uppercase()
        return caps.contains("WPA") || caps.contains("WEP") || caps.contains("EAP") || caps.contains("SAE")
    }

    @Suppress("DEPRECATION")
    private fun connectToWifiNetwork(ssid: String, secured: Boolean, password: String?) {
        val wm = applicationContext.getSystemService(WIFI_SERVICE) as? WifiManager ?: return
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            val savedId = try {
                if (hasFineLocation()) {
                    wm.configuredNetworks?.firstOrNull {
                        it.SSID?.removePrefix("\"")?.removeSuffix("\"") == ssid
                    }?.networkId
                } else null
            } catch (_: SecurityException) {
                null
            }
            if (savedId != null && savedId != -1) {
                runCatching {
                    wm.isWifiEnabled = true
                    wm.disconnect()
                    wm.enableNetwork(savedId, true)
                    wm.reconnect()
                }
                Toast.makeText(this, getString(R.string.wifi_connecting_toast, ssid), Toast.LENGTH_SHORT).show()
                dismissWifiPopup()
                return
            }
            openFullWifiSettings()
            return
        }

        if (secured && password.isNullOrBlank()) {
            wifiPopupPasswordTargetSsid = ssid
            wifiPopupPasswordTargetSecured = true
            refreshWifiPopupContent()
            return
        }

        val ok = runCatching {
            val builder = WifiNetworkSuggestion.Builder().setSsid(ssid)
            if (secured && !password.isNullOrBlank()) {
                builder.setWpa2Passphrase(password)
            }
            val status = wm.addNetworkSuggestions(listOf(builder.build()))
            status == WifiManager.STATUS_NETWORK_SUGGESTIONS_SUCCESS
        }.getOrDefault(false)

        if (ok) {
            Toast.makeText(this, getString(R.string.wifi_suggested_toast, ssid), Toast.LENGTH_LONG).show()
            wifiPopupPasswordTargetSsid = null
            dismissWifiPopup()
        } else {
            openFullWifiSettings()
        }
    }

    @Suppress("DEPRECATION")
    private fun showWifiPopupTopRight() {
        val wm = applicationContext.getSystemService(WIFI_SERVICE) as? WifiManager
        runCatching { wm?.startScan() }

        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(12), dp(10), dp(12), dp(10))
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#F20F172A"))
                cornerRadius = dp(20).toFloat()
                setStroke(dp(1), Color.parseColor("#5594A3B8"))
            }
        }

        // 1. Header: Wi-Fi title + status + Refresh + Close
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val titleCol = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }
        titleCol.addView(TextView(this).apply {
            text = getString(R.string.wifi_popup_title)
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
            typeface = Typeface.create("sans-serif-black", Typeface.BOLD)
        })
        val statusTv = TextView(this).apply {
            setTextColor(Color.parseColor("#94A3B8"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f)
        }
        wifiPopupStatusText = statusTv
        titleCol.addView(statusTv)
        header.addView(titleCol, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))

        val refreshBtn = TextView(this).apply {
            text = "↻"
            gravity = Gravity.CENTER
            setTextColor(Color.parseColor("#7DD3FC"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 17f)
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.parseColor("#2A38BDF8"))
            }
            setOnClickListener {
                runCatching { wm?.startScan() }
                refreshWifiPopupContent()
            }
        }
        header.addView(refreshBtn, LinearLayout.LayoutParams(dp(34), dp(34)).apply { marginEnd = dp(6) })

        val closeBtn = TextView(this).apply {
            text = "✕"
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.parseColor("#33FFFFFF"))
            }
            setOnClickListener { dismissWifiPopup() }
        }
        header.addView(closeBtn, LinearLayout.LayoutParams(dp(34), dp(34)))
        card.addView(header)

        // 2. Simple Wi-Fi On/Off button
        val toggleBtn = TextView(this).apply {
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            typeface = Typeface.create("sans-serif", Typeface.BOLD)
            setPadding(dp(12), dp(9), dp(12), dp(9))
            setOnClickListener { handleWifiToggleButton() }
        }
        wifiPopupToggleBtn = toggleBtn
        card.addView(toggleBtn, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply {
            topMargin = dp(8)
            bottomMargin = dp(6)
        })

        // 3. Scrollable list of nearby Wi-Fi networks
        val listContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }
        wifiPopupListContainer = listContainer
        val scroll = ScrollView(this).apply {
            isVerticalScrollBarEnabled = true
            addView(listContainer)
        }
        card.addView(scroll, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            dp(220)
        ))

        // 4. Footer button to open full system Wi-Fi settings
        val footerBtn = TextView(this).apply {
            text = getString(R.string.wifi_open_full_settings)
            gravity = Gravity.CENTER
            setTextColor(Color.parseColor("#7DD3FC"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f)
            typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
            setPadding(dp(8), dp(8), dp(8), dp(6))
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#1A38BDF8"))
                cornerRadius = dp(12).toFloat()
            }
            setOnClickListener { openFullWifiSettings() }
        }
        card.addView(footerBtn, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = dp(6) })

        card.setOnTouchListener { _, event ->
            if (event.action == MotionEvent.ACTION_OUTSIDE) {
                dismissWifiPopup()
                true
            } else {
                false
            }
        }

        // Anchored HIGH at TOP-RIGHT corner so it never collides with bottom navigation bar!
        val params = WindowManager.LayoutParams(
            dp(300),
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.END
            x = dp(12)
            y = dp(14)
        }

        runCatching {
            windowManager.addView(card, params)
            wifiPopupOverlay = card
            refreshWifiPopupContent()
        }
    }

    @Suppress("DEPRECATION")
    private fun refreshWifiPopupContent() {
        val list = wifiPopupListContainer ?: return
        val statusTv = wifiPopupStatusText ?: return
        val toggleBtn = wifiPopupToggleBtn ?: return
        val wm = applicationContext.getSystemService(WIFI_SERVICE) as? WifiManager

        val isEnabled = runCatching { wm?.isWifiEnabled == true }.getOrDefault(false)
        val (wifiOk, _) = readWifiState()
        val connectedSsid = if (isEnabled) readCurrentWifiSsid() else null

        statusTv.text = when {
            !isEnabled -> getString(R.string.wifi_state_off)
            connectedSsid != null -> getString(R.string.wifi_state_connected, connectedSsid)
            wifiOk -> getString(R.string.wifi_state_connected_generic)
            else -> getString(R.string.wifi_state_on_idle)
        }
        statusTv.setTextColor(
            when {
                wifiOk || connectedSsid != null -> Color.parseColor("#34D399")
                isEnabled -> Color.parseColor("#FBBF24")
                else -> Color.parseColor("#94A3B8")
            }
        )

        toggleBtn.text = when {
            Build.VERSION.SDK_INT < Build.VERSION_CODES.Q && isEnabled -> getString(R.string.wifi_btn_turn_off)
            Build.VERSION.SDK_INT < Build.VERSION_CODES.Q -> getString(R.string.wifi_btn_turn_on)
            isEnabled -> getString(R.string.wifi_btn_manage_on)
            else -> getString(R.string.wifi_btn_manage_off)
        }
        toggleBtn.background = GradientDrawable().apply {
            setColor(
                when {
                    isEnabled -> Color.parseColor("#CC059669")
                    else -> Color.parseColor("#CC334155")
                }
            )
            cornerRadius = dp(12).toFloat()
        }

        list.removeAllViews()

        if (!isEnabled) {
            list.addView(TextView(this).apply {
                text = getString(R.string.wifi_off_hint)
                setTextColor(Color.parseColor("#CBD5E1"))
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f)
                setPadding(dp(8), dp(14), dp(8), dp(14))
                gravity = Gravity.CENTER
            })
            return
        }

        val pwdTarget = wifiPopupPasswordTargetSsid
        if (pwdTarget != null) {
            val pwdBox = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(10), dp(10), dp(10), dp(10))
                background = GradientDrawable().apply {
                    setColor(Color.parseColor("#2A1E293B"))
                    cornerRadius = dp(12).toFloat()
                    setStroke(dp(1), Color.parseColor("#5538BDF8"))
                }
            }
            pwdBox.addView(TextView(this).apply {
                text = getString(R.string.wifi_password_prompt, pwdTarget)
                setTextColor(Color.WHITE)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f)
                typeface = Typeface.create("sans-serif", Typeface.BOLD)
            })
            val edit = EditText(this).apply {
                hint = getString(R.string.wifi_password_hint)
                setTextColor(Color.WHITE)
                setHintTextColor(Color.parseColor("#94A3B8"))
                inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
                isSingleLine = true
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f)
            }
            pwdBox.addView(edit, LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(4) })

            val btnRow = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.END
            }
            val cancelBtn = TextView(this).apply {
                text = getString(R.string.btn_update_later)
                setTextColor(Color.parseColor("#CBD5E1"))
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f)
                setPadding(dp(12), dp(8), dp(12), dp(8))
                setOnClickListener {
                    wifiPopupPasswordTargetSsid = null
                    refreshWifiPopupContent()
                }
            }
            val joinBtn = TextView(this).apply {
                text = getString(R.string.wifi_btn_connect)
                setTextColor(Color.WHITE)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f)
                typeface = Typeface.create("sans-serif", Typeface.BOLD)
                setPadding(dp(14), dp(8), dp(14), dp(8))
                background = GradientDrawable().apply {
                    setColor(Color.parseColor("#0284C7"))
                    cornerRadius = dp(10).toFloat()
                }
                setOnClickListener {
                    val pass = edit.text?.toString().orEmpty()
                    if (pass.isNotBlank()) {
                        connectToWifiNetwork(pwdTarget, wifiPopupPasswordTargetSecured, pass)
                    }
                }
            }
            btnRow.addView(cancelBtn)
            btnRow.addView(joinBtn)
            pwdBox.addView(btnRow, LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(6) })
            list.addView(pwdBox)
            return
        }

        val networks = if (hasAnyLocation()) {
            try {
                wm?.scanResults
                    .orEmpty()
                    .filter { !it.SSID.isNullOrBlank() }
                    .groupBy { it.SSID }
                    .map { (_, items) -> items.maxByOrNull { it.level }!! }
                    .sortedWith(
                        compareByDescending<ScanResult> { it.SSID == connectedSsid }
                            .thenByDescending { it.level }
                    )
            } catch (_: SecurityException) {
                emptyList()
            }
        } else {
            emptyList()
        }

        if (networks.isEmpty()) {
            when {
                !hasFineLocation() -> {
                    list.addView(TextView(this).apply {
                        text = getString(R.string.wifi_needs_precise_location)
                        setTextColor(Color.parseColor("#FBBF24"))
                        setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
                        setPadding(dp(8), dp(10), dp(8), dp(8))
                        gravity = Gravity.CENTER
                    })
                    list.addView(TextView(this).apply {
                        text = getString(R.string.wifi_btn_open_app_perm)
                        gravity = Gravity.CENTER
                        setTextColor(Color.WHITE)
                        setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f)
                        typeface = Typeface.create("sans-serif", Typeface.BOLD)
                        setPadding(dp(12), dp(8), dp(12), dp(8))
                        background = GradientDrawable().apply {
                            setColor(Color.parseColor("#CC0284C7"))
                            cornerRadius = dp(10).toFloat()
                        }
                        setOnClickListener { openAppPermissionsSettings() }
                    }, LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                    ).apply { bottomMargin = dp(6) })
                }
                !isSystemLocationEnabled() -> {
                    list.addView(TextView(this).apply {
                        text = getString(R.string.wifi_needs_system_location)
                        setTextColor(Color.parseColor("#FBBF24"))
                        setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
                        setPadding(dp(8), dp(10), dp(8), dp(8))
                        gravity = Gravity.CENTER
                    })
                    list.addView(TextView(this).apply {
                        text = getString(R.string.wifi_btn_open_gps)
                        gravity = Gravity.CENTER
                        setTextColor(Color.WHITE)
                        setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f)
                        typeface = Typeface.create("sans-serif", Typeface.BOLD)
                        setPadding(dp(12), dp(8), dp(12), dp(8))
                        background = GradientDrawable().apply {
                            setColor(Color.parseColor("#CC0284C7"))
                            cornerRadius = dp(10).toFloat()
                        }
                        setOnClickListener { openSystemLocationSettings() }
                    }, LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                    ).apply { bottomMargin = dp(6) })
                }
                else -> {
                    list.addView(TextView(this).apply {
                        text = getString(R.string.wifi_empty_scan)
                        setTextColor(Color.parseColor("#94A3B8"))
                        setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
                        setPadding(dp(8), dp(14), dp(8), dp(14))
                        gravity = Gravity.CENTER
                    })
                }
            }
            return
        }

        networks.forEach { sr ->
            val isConnectedHere = sr.SSID == connectedSsid
            val secured = isSecuredScanResult(sr)
            val signalDots = when {
                sr.level >= -60 -> "▂▄▆█"
                sr.level >= -72 -> "▂▄▆"
                sr.level >= -82 -> "▂▄"
                else -> "▂"
            }
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(10), dp(10), dp(10), dp(10))
                background = GradientDrawable().apply {
                    setColor(if (isConnectedHere) Color.parseColor("#33059669") else Color.parseColor("#18FFFFFF"))
                    cornerRadius = dp(12).toFloat()
                    if (isConnectedHere) setStroke(dp(1), Color.parseColor("#AA34D399"))
                }
                setOnClickListener {
                    if (isConnectedHere) {
                        dismissWifiPopup()
                    } else {
                        connectToWifiNetwork(sr.SSID, secured, password = null)
                    }
                }
            }
            val infoCol = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
            }
            infoCol.addView(TextView(this).apply {
                text = sr.SSID
                setTextColor(if (isConnectedHere) Color.parseColor("#34D399") else Color.WHITE)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f)
                typeface = Typeface.create("sans-serif", Typeface.BOLD)
                maxLines = 1
                ellipsize = android.text.TextUtils.TruncateAt.END
            })
            infoCol.addView(TextView(this).apply {
                text = buildString {
                    if (isConnectedHere) append(getString(R.string.wifi_connected_tag)).append(" · ")
                    append(signalDots)
                    if (secured) append(" · 🔒")
                }
                setTextColor(if (isConnectedHere) Color.parseColor("#6EE7B7") else Color.parseColor("#94A3B8"))
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
            })
            row.addView(infoCol, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
            row.addView(TextView(this).apply {
                text = if (isConnectedHere) "✓" else "›"
                setTextColor(if (isConnectedHere) Color.parseColor("#34D399") else Color.parseColor("#7DD3FC"))
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 17f)
                typeface = Typeface.create("sans-serif", Typeface.BOLD)
            })
            list.addView(row, LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = dp(5) })
        }
    }

    private fun buildConnectivityStrip(settings: NavSettings, breadthPx: Int): View {
        val (wifiOk, wifiWarn) = readWifiState()
        // Single bold, easy-to-tap Wi-Fi button (Bluetooth removed per user request)
        val btnW = breadthPx + dp(8)
        val btnH = breadthPx + dp(2)
        val glyphPx = dp((settings.iconSizeDp + 5).coerceIn(19, 32)).toFloat()

        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            clipChildren = false
            clipToPadding = false
        }

        val wifiBtn = ConnectivityGlyphView(this).apply {
            kind = ConnectivityGlyphView.Kind.WIFI
            isActive = wifiOk
            isWarning = wifiWarn
            glyphSizePx = glyphPx
            contentDescription = getString(R.string.cd_wifi_shortcut)
        }
        attachInteractiveTouch(
            targetView = wifiBtn,
            allowDrag = false,
            haptic = settings.hapticEnabled,
            onClick = { toggleWifiPopup() },
            onLongClick = { openFullWifiSettings() }
        )
        wifiGlyphView = wifiBtn

        row.addView(wifiBtn, LinearLayout.LayoutParams(btnW, btnH))
        return row
    }

    private val restoreBarRunnable = Runnable {
        tempHidden = false
        renderOverlay(currentSettings)
    }

    private val autoPeekRunnable = Runnable {
        if (currentSettings.visibilityMode == NavVisibilityMode.AUTO_PEEK_SLIM &&
            currentSettings.dockEdge != NavDockEdge.FLOATING &&
            !currentSettings.isCollapsed &&
            !autoPeekTucked
        ) {
            autoPeekTucked = true
            renderOverlay(currentSettings)
        }
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        prefsStore = NavPreferencesStore(applicationContext)
        NavServiceState.attach(this)
        NavKeepAliveService.start(applicationContext)
        registerTimeTickReceiver()
        registerConnectivityReceiver()
        syncClockAsync(force = false)
        scheduleSmartWifiCheck(18_000L, resetRetries = true)

        observerJob?.cancel()
        observerJob = serviceScope.launch {
            prefsStore.ensureCompactV18DefaultsIfNeeded()
            combine(
                prefsStore.settingsFlow,
                prefsStore.recentAppsFlow,
                prefsStore.pinnedAppsFlow,
                prefsStore.splitPairsFlow,
                prefsStore.roadLabelFlow,
                prefsStore.autoHideAppsFlow
            ) { values ->
                @Suppress("UNCHECKED_CAST")
                val settings = values[0] as NavSettings
                @Suppress("UNCHECKED_CAST")
                val recent = values[1] as List<String>
                @Suppress("UNCHECKED_CAST")
                val pinnedPair = values[2] as Pair<List<String>, Boolean>
                val splitPairsSnap = values[3] as NavPreferencesStore.SplitPairsSnapshot
                val road = values[4] as String?
                @Suppress("UNCHECKED_CAST")
                val autoHideApps = values[5] as List<String>
                ServiceSnapshot(settings, recent, pinnedPair, splitPairsSnap, road, autoHideApps)
            }.collectLatest { snap ->
                val settings = snap.settings
                val modeChangedToAlways =
                    currentSettings.visibilityMode != NavVisibilityMode.ALWAYS_VISIBLE &&
                        settings.visibilityMode == NavVisibilityMode.ALWAYS_VISIBLE
                currentSettings = settings
                storedRecentPackages = snap.recent
                autoHideAppSet = snap.autoHideApps.toSet()
                hiddenByApp = settings.autoHideByAppEnabled &&
                    activeForegroundAppPkg != null &&
                    activeForegroundAppPkg in autoHideAppSet
                if (snap.road != null && currentRoadLabel == null) {
                    currentRoadLabel = snap.road
                }
                val launchables = queryLaunchablePackages()
                val ignored = buildIgnoredPackageSet()
                displayQuickPackages = resolveQuickApps(
                    settings = settings,
                    recent = snap.recent,
                    pinned = snap.pinnedPair.first,
                    hasCustomizedPinned = snap.pinnedPair.second,
                    launchables = launchables,
                    ignored = ignored
                )
                displaySplitPairs = RecentAppsPolicy.resolveSplitPairs(
                    pairs = snap.splitPairsSnap.pairs,
                    hasCustomizedPairs = snap.splitPairsSnap.hasCustomizedPairs,
                    legacyPrimaryPkg = snap.splitPairsSnap.legacyPrimary,
                    legacySecondaryPkg = snap.splitPairsSnap.legacySecondary,
                    hasLegacyCustomized = snap.splitPairsSnap.hasLegacyCustomized,
                    installedLaunchables = launchables,
                    extraIgnored = ignored
                )
                maybeScheduleBootSplitLaunch(settings, fromBroadcast = false)
                maybeScheduleWelcomeAudio(settings, fromBroadcast = false)

                val needsRoad = settings.speakRoadChangesEnabled
                if (needsRoad || settings.drivingFatigueReminderEnabled) {
                    registerLocationUpdatesIfNeeded()
                    if (needsRoad && currentRoadLabel == null) {
                        refreshRoadAsync(force = false)
                    }
                } else {
                    unregisterLocationUpdates()
                }
                if (modeChangedToAlways) autoPeekTucked = false

                val newKey = RenderKey(settings, displayQuickPackages, displaySplitPairs, hiddenByApp)
                val structureChanged = newKey != lastRenderedKey
                if (!tempHidden && (structureChanged || overlayView == null)) {
                    lastRenderedKey = newKey
                    renderOverlay(settings)
                } else {
                    refreshActiveClockBlock(animateTopSwap = false)
                }
            }
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        val eventType = event?.eventType ?: return

        if (eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
            val pkg = event.packageName?.toString()
            if (!pkg.isNullOrBlank()) {
                recordForegroundPackageIfLaunchable(pkg)
                updateAutoHideForForegroundPackage(pkg)
            }
        }

        if (!currentSettings.autoDodgeKeyboard) {
            if (keyboardVisible) {
                keyboardVisible = false
                renderOverlay(currentSettings)
            }
            return
        }

        if (eventType == AccessibilityEvent.TYPE_WINDOWS_CHANGED ||
            eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED
        ) {
            val imeNow = runCatching {
                windows?.any { it.type == AccessibilityWindowInfo.TYPE_INPUT_METHOD } == true
            }.getOrDefault(false)

            if (imeNow != keyboardVisible) {
                keyboardVisible = imeNow
                renderOverlay(currentSettings)
            }
        }
    }

    override fun onInterrupt() = Unit

    override fun onUnbind(intent: Intent?): Boolean {
        unregisterTimeTickReceiver()
        unregisterConnectivityReceiver()
        unregisterLocationUpdates()
        cancelTimers()
        releaseTts()
        WelcomeAudioPlayer.stop()
        removeOverlay()
        drivingSession = DrivingFatiguePolicy.SessionState()
        NavServiceState.updateDrivingMinutes(0)
        NavKeepAliveService.stop(applicationContext)
        NavServiceState.detach(this)
        return super.onUnbind(intent)
    }

    fun onBootSignalArrived() {
        mainHandler.post {
            maybeScheduleBootSplitLaunch(currentSettings, fromBroadcast = true)
            maybeScheduleWelcomeAudio(currentSettings, fromBroadcast = true)
        }
    }

    fun playWelcomeAudioNow(): Boolean = WelcomeAudioPlayer.play(applicationContext)

    private fun maybeScheduleWelcomeAudio(settings: NavSettings, fromBroadcast: Boolean) {
        if (welcomeCheckedThisSession && !fromBroadcast) return
        if (!settings.welcomeAudioEnabled) {
            welcomeCheckedThisSession = true
            return
        }
        // Avoid double-playing if a boot broadcast arrives right after onServiceConnected already queued it.
        if (fromBroadcast && welcomeAudioRunnable != null) return
        welcomeCheckedThisSession = true
        welcomeAudioRunnable?.let { mainHandler.removeCallbacks(it) }
        val runnable = Runnable {
            welcomeAudioRunnable = null
            if (currentSettings.welcomeAudioEnabled) {
                WelcomeAudioPlayer.play(applicationContext)
            }
        }
        welcomeAudioRunnable = runnable
        val delayMs = settings.welcomeAudioDelaySec.coerceIn(
            NavSettings.MIN_WELCOME_DELAY_SEC,
            NavSettings.MAX_WELCOME_DELAY_SEC
        ) * 1_000L
        mainHandler.postDelayed(runnable, delayMs)
    }

    private fun maybeScheduleBootSplitLaunch(settings: NavSettings, fromBroadcast: Boolean) {
        if (bootSplitCheckedThisSession && !fromBroadcast) return
        bootSplitCheckedThisSession = true
        if (!settings.autoLaunchPairOnBoot) return
        val hasCompletePair = displaySplitPairs.any { it.isComplete }
        if (!hasCompletePair) return

        val bootSignal = fromBroadcast || NavServiceState.consumeBootBroadcastFlag()
        val elapsedMs = SystemClock.elapsedRealtime()
        serviceScope.launch {
            val isFreshBoot = prefsStore.checkAndMarkBootSession(elapsedMs, bootSignal)
            if (!isFreshBoot || !currentSettings.autoLaunchPairOnBoot) return@launch
            bootLaunchRunnable?.let { mainHandler.removeCallbacks(it) }
            val runnable = Runnable {
                bootLaunchRunnable = null
                if (currentSettings.autoLaunchPairOnBoot && !hiddenByApp) {
                    launchSplitPair(0)
                }
            }
            bootLaunchRunnable = runnable
            val delayMs = currentSettings.bootLaunchDelaySec.coerceIn(
                NavSettings.MIN_BOOT_LAUNCH_DELAY_SEC,
                NavSettings.MAX_BOOT_LAUNCH_DELAY_SEC
            ) * 1_000L
            mainHandler.postDelayed(runnable, delayMs)
        }
    }

    private fun updateAutoHideForForegroundPackage(pkg: String) {
        if (pkg == packageName) return
        val isIme = runCatching {
            val imm = getSystemService(INPUT_METHOD_SERVICE) as? InputMethodManager
            imm?.enabledInputMethodList?.any { it.packageName == pkg } == true
        }.getOrDefault(false)
        if (isIme) return
        // Ignore transient Android SystemUI popups (volume bar, toast/qs) unless explicitly added by user
        if (pkg == "com.android.systemui" && pkg !in autoHideAppSet) return

        activeForegroundAppPkg = pkg
        val shouldHide = currentSettings.autoHideByAppEnabled && pkg in autoHideAppSet
        if (shouldHide != hiddenByApp) {
            hiddenByApp = shouldHide
            renderOverlay(currentSettings)
        }
    }

    fun reassertOverlay() {
        mainHandler.post {
            if (!tempHidden && !hiddenByApp && currentSettings.barEnabled) {
                renderOverlay(currentSettings)
            }
        }
    }

    override fun onDestroy() {
        unregisterTimeTickReceiver()
        unregisterConnectivityReceiver()
        unregisterLocationUpdates()
        cancelTimers()
        releaseTts()
        WelcomeAudioPlayer.stop()
        observerJob?.cancel()
        removeOverlay()
        drivingSession = DrivingFatiguePolicy.SessionState()
        NavServiceState.updateDrivingMinutes(0)
        NavServiceState.detach(this)
        serviceScope.cancel()
        super.onDestroy()
    }

    fun executeNavAction(action: NavAction): Boolean {
        scheduleAutoPeekIfNeeded()
        return when (action) {
            NavAction.ALL_APPS -> openAllAppsDrawer()
            NavAction.BACK -> performGlobalAction(GLOBAL_ACTION_BACK)
            NavAction.HOME -> {
                val ok = performGlobalAction(GLOBAL_ACTION_HOME)
                if (!ok) {
                    runCatching {
                        val homeIntent = Intent(Intent.ACTION_MAIN).apply {
                            addCategory(Intent.CATEGORY_HOME)
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                        startActivity(homeIntent)
                    }
                }
                true
            }
            NavAction.SPLIT_SCREEN -> {
                val ok = performGlobalAction(GLOBAL_ACTION_TOGGLE_SPLIT_SCREEN)
                if (!ok) performGlobalAction(GLOBAL_ACTION_RECENTS) else true
            }
            NavAction.RECENTS -> handleRecentsTap()
        }
    }

    private fun openAllAppsDrawer(): Boolean {
        if (currentSettings.allAppsBehavior == NavAllAppsBehavior.DEFAULT_LAUNCHER_FIRST) {
            val defaultHomePkg = resolveDefaultHomePackage()
            if (defaultHomePkg == packageName) {
                return runCatching {
                    val intent = Intent(this, CarLauncherActivity::class.java).apply {
                        putExtra(CarLauncherActivity.EXTRA_OPEN_DRAWER, true)
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                    }
                    startActivity(intent)
                    true
                }.getOrDefault(false)
            }
            if (defaultHomePkg == NOVA_LAUNCHER_PKG && tryOpenNovaAppDrawer()) {
                return true
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                performGlobalAction(GLOBAL_ACTION_ACCESSIBILITY_ALL_APPS)
            ) {
                return true
            }
            if (defaultHomePkg == null && tryOpenNovaAppDrawer()) {
                return true
            }
        }
        return runCatching {
            val intent = Intent(this, AllAppsActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            }
            startActivity(intent)
            true
        }.getOrDefault(false)
    }

    private fun resolveDefaultHomePackage(): String? {
        return runCatching {
            val homeIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
            val resolved = packageManager.resolveActivity(homeIntent, PackageManager.MATCH_DEFAULT_ONLY)
            val pkg = resolved?.activityInfo?.packageName
            if (pkg == null || pkg == "android") null else pkg
        }.getOrNull()
    }

    private fun tryOpenNovaAppDrawer(): Boolean {
        return runCatching {
            val intent = Intent("com.teslacoilsw.launcher.ACTION").apply {
                component = ComponentName(
                    NOVA_LAUNCHER_PKG,
                    "com.teslacoilsw.launcher.NovaShortcutHandler"
                )
                putExtra("LAUNCHER_ACTION", "APP_DRAWER")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            val info = packageManager.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)
            if (info?.activityInfo?.exported == true) {
                startActivity(intent)
                true
            } else {
                false
            }
        }.getOrDefault(false)
    }

    private fun launchVoiceAssistant(): Boolean {
        val candidates = listOf(
            Intent(Intent.ACTION_VOICE_COMMAND),
            Intent(Intent.ACTION_ASSIST),
            Intent(RecognizerIntent.ACTION_WEB_SEARCH)
        )
        for (intent in candidates) {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            val resolved = packageManager.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)
            if (resolved != null) {
                val ok = runCatching { startActivity(intent) }.isSuccess
                if (ok) return true
            }
        }
        Toast.makeText(this, getString(R.string.toast_no_voice_app), Toast.LENGTH_SHORT).show()
        return false
    }

    private fun launchQuickApp(pkg: String) {
        scheduleAutoPeekIfNeeded()
        runCatching {
            val intent = packageManager.getLaunchIntentForPackage(pkg)?.apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
            }
            if (intent != null) {
                startActivity(intent)
            }
        }
    }

    private fun handleRecentsTap(): Boolean {
        val now = System.currentTimeMillis()
        val isDoubleTap = currentSettings.doubleTapRecentsSwitch && (now - lastRecentsTapMs in 80L..420L)
        lastRecentsTapMs = now
        val ok = performGlobalAction(GLOBAL_ACTION_RECENTS)
        if (isDoubleTap) {
            lastRecentsTapMs = 0L
            mainHandler.postDelayed({ performGlobalAction(GLOBAL_ACTION_RECENTS) }, 220L)
        }
        return ok
    }

    private fun executeHomeLongPress() {
        scheduleAutoPeekIfNeeded()
        when (currentSettings.homeLongPressAction) {
            NavHomeLongPressAction.NOTIFICATIONS -> performGlobalAction(GLOBAL_ACTION_NOTIFICATIONS)
            NavHomeLongPressAction.QUICK_SETTINGS -> performGlobalAction(GLOBAL_ACTION_QUICK_SETTINGS)
            NavHomeLongPressAction.VOICE_ASSISTANT -> launchVoiceAssistant()
            NavHomeLongPressAction.OPEN_NAV_SETTINGS -> openHostSettingsApp()
        }
    }

    private fun recordForegroundPackageIfLaunchable(pkg: String) {
        val ignored = buildIgnoredPackageSet()
        if (pkg in ignored) return
        if (packageManager.getLaunchIntentForPackage(pkg) == null) return

        val updated = RecentAppsPolicy.recordOpenedApp(
            current = storedRecentPackages,
            packageName = pkg,
            maxCount = 4,
            extraIgnored = ignored
        )
        if (updated != storedRecentPackages) {
            storedRecentPackages = updated
            serviceScope.launch { prefsStore.saveRecentApps(updated) }
        }
    }

    private fun queryLaunchablePackages(): List<String> {
        val mainIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        return runCatching {
            packageManager.queryIntentActivities(mainIntent, PackageManager.MATCH_ALL)
                .mapNotNull { it.activityInfo?.packageName }
                .distinct()
        }.getOrDefault(emptyList())
    }

    private fun resolveQuickApps(
        settings: NavSettings,
        recent: List<String>,
        pinned: List<String>,
        hasCustomizedPinned: Boolean,
        launchables: List<String>,
        ignored: Set<String>
    ): List<String> {
        val count = settings.recentAppsCount
        if (count <= 0) return emptyList()

        return when (settings.quickAppsMode) {
            NavQuickAppsMode.PINNED -> RecentAppsPolicy.resolvePinnedApps(
                pinned = pinned,
                hasCustomizedPinned = hasCustomizedPinned,
                installedLaunchables = launchables,
                maxCount = count,
                extraIgnored = ignored
            )
            NavQuickAppsMode.RECENT -> RecentAppsPolicy.mergeWithSeeds(
                recent = recent,
                installedLaunchables = launchables,
                maxCount = count,
                extraIgnored = ignored
            )
        }
    }

    fun setHomeLauncherVisible(visible: Boolean) {
        mainHandler.post {
            if (homeLauncherVisible != visible) {
                homeLauncherVisible = visible
                renderOverlay(currentSettings)
            }
        }
    }

    fun launchSplitMapsNavigation(destinationQuery: String, fmPkg: String?): Boolean {
        scheduleAutoPeekIfNeeded()
        val mapsPkg = "com.google.android.apps.maps"
        val mapsIntent = if (destinationQuery.isNotBlank()) {
            Intent(Intent.ACTION_VIEW, android.net.Uri.parse(vn.connectopen.nav.data.HomeLauncherPolicy.buildGoogleMapsNavUri(destinationQuery))).apply {
                setPackage(mapsPkg)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
            }
        } else {
            packageManager.getLaunchIntentForPackage(mapsPkg)?.apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
            }
        } ?: return false

        val resolvedFmIntent = fmPkg?.let { pkg ->
            packageManager.getLaunchIntentForPackage(pkg)?.apply {
                addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_LAUNCH_ADJACENT or
                        Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED
                )
            }
        }

        return runCatching {
            homeLauncherVisible = false
            startActivity(mapsIntent)
            if (resolvedFmIntent != null) {
                mainHandler.postDelayed({
                    runCatching { performGlobalAction(GLOBAL_ACTION_TOGGLE_SPLIT_SCREEN) }
                    mainHandler.postDelayed({
                        runCatching { startActivity(resolvedFmIntent) }
                        scheduleSplitDividerAdjust(currentSettings.splitRatioMode)
                    }, 460L)
                }, 400L)
            }
            true
        }.getOrDefault(false)
    }

    fun launchSplitPair(pairIndex: Int = 0): Boolean {
        scheduleAutoPeekIfNeeded()
        val targetPair = displaySplitPairs.getOrNull(pairIndex)
            ?: displaySplitPairs.firstOrNull { it.isComplete }
        val rawA = targetPair?.primaryPkg
        val rawB = targetPair?.secondaryPkg
        if (rawA.isNullOrBlank() || rawB.isNullOrBlank()) {
            Toast.makeText(this, getString(R.string.toast_split_pair_missing), Toast.LENGTH_SHORT).show()
            openHostSettingsApp()
            return false
        }
        val (pkgA, pkgB) = if (currentSettings.splitRatioMode != vn.connectopen.nav.data.NavSplitRatioMode.BALANCED_50_50) {
            RecentAppsPolicy.orderPairPrioritizingMap(rawA, rawB)
        } else {
            rawA to rawB
        }
        val intentA = packageManager.getLaunchIntentForPackage(pkgA)?.apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
        }
        val intentB = packageManager.getLaunchIntentForPackage(pkgB)?.apply {
            addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_LAUNCH_ADJACENT or
                    Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED
            )
        }
        if (intentA == null || intentB == null) {
            Toast.makeText(this, getString(R.string.toast_split_pair_missing), Toast.LENGTH_SHORT).show()
            return false
        }

        return runCatching {
            startActivity(intentA)
            mainHandler.postDelayed({
                val splitOk = performGlobalAction(GLOBAL_ACTION_TOGGLE_SPLIT_SCREEN)
                if (!splitOk) {
                    Toast.makeText(this, getString(R.string.toast_split_not_supported), Toast.LENGTH_SHORT).show()
                }
                mainHandler.postDelayed({
                    runCatching { startActivity(intentB) }
                    scheduleSplitDividerAdjust(currentSettings.splitRatioMode)
                }, 460L)
            }, 360L)
            true
        }.getOrDefault(false)
    }

    private fun scheduleSplitDividerAdjust(
        mode: vn.connectopen.nav.data.NavSplitRatioMode,
        attemptIndex: Int = 0,
        maxAttempts: Int = 3,
        initialDelayMs: Long = 1_400L
    ) {
        if (mode == vn.connectopen.nav.data.NavSplitRatioMode.BALANCED_50_50) return
        splitDividerAdjustRunnable?.let { mainHandler.removeCallbacks(it) }
        val r = Runnable {
            splitDividerAdjustRunnable = null
            val dispatched = tryAdjustSplitDividerOnce(mode, attemptIndex) {
                // Re-check actual divider position after SystemUI finishes snapping animation
                if (attemptIndex + 1 < maxAttempts) {
                    mainHandler.postDelayed({
                        if (!isSplitDividerAlreadyAtTarget(mode)) {
                            scheduleSplitDividerAdjust(
                                mode = mode,
                                attemptIndex = attemptIndex + 1,
                                maxAttempts = maxAttempts,
                                initialDelayMs = 250L
                            )
                        }
                    }, 650L)
                }
            }
            if (!dispatched && attemptIndex + 1 < maxAttempts) {
                scheduleSplitDividerAdjust(
                    mode = mode,
                    attemptIndex = attemptIndex + 1,
                    maxAttempts = maxAttempts,
                    initialDelayMs = 700L
                )
            }
        }
        splitDividerAdjustRunnable = r
        mainHandler.postDelayed(r, initialDelayMs)
    }

    @Suppress("DEPRECATION")
    private fun getRealScreenSize(): Pair<Int, Int> {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val b = runCatching { windowManager.currentWindowMetrics.bounds }.getOrNull()
            if (b != null && b.width() > 0 && b.height() > 0) b.width() to b.height()
            else resources.displayMetrics.widthPixels to resources.displayMetrics.heightPixels
        } else {
            val dm = android.util.DisplayMetrics()
            runCatching { windowManager.defaultDisplay.getRealMetrics(dm) }
            if (dm.widthPixels > 0 && dm.heightPixels > 0) dm.widthPixels to dm.heightPixels
            else resources.displayMetrics.widthPixels to resources.displayMetrics.heightPixels
        }
    }

    private fun locateSplitSeam(screenW: Int, screenH: Int): RecentAppsPolicy.SplitSeam? {
        val allWins = runCatching { windows.orEmpty() }.getOrDefault(emptyList())
        val dividerWin = allWins.firstOrNull { it.type == AccessibilityWindowInfo.TYPE_SPLIT_SCREEN_DIVIDER }
        if (dividerWin != null) {
            val bounds = Rect()
            dividerWin.getBoundsInScreen(bounds)
            if (!bounds.isEmpty) {
                val isSideBySide = bounds.height() >= bounds.width()
                val seamCoord = if (isSideBySide) bounds.centerX() else bounds.centerY()
                val crossCoord = if (isSideBySide) bounds.centerY() else bounds.centerX()
                return RecentAppsPolicy.SplitSeam(isSideBySide, seamCoord, crossCoord)
            }
        }
        // Fallback for car head-unit firmwares (TS10/FYT/Teyes) without explicit divider window type
        val appRects = allWins
            .filter { it.type == AccessibilityWindowInfo.TYPE_APPLICATION }
            .mapNotNull { win ->
                val r = Rect()
                win.getBoundsInScreen(r)
                if (!r.isEmpty) RecentAppsPolicy.RectLike(r.left, r.top, r.right, r.bottom) else null
            }
        return RecentAppsPolicy.findSplitSeamBetweenWindows(
            appWindows = appRects,
            screenW = screenW,
            screenH = screenH,
            maxGapPx = dp(48)
        )
    }

    private fun isSplitDividerAlreadyAtTarget(mode: vn.connectopen.nav.data.NavSplitRatioMode): Boolean {
        val (screenW, screenH) = getRealScreenSize()
        val seam = locateSplitSeam(screenW, screenH) ?: return false
        val axisLen = if (seam.isSideBySide) screenW else screenH
        return RecentAppsPolicy.isDividerNearTargetRatio(axisLen, seam.seamCoordPx, mode)
    }

    /**
     * Locates the exact split-screen divider (or confirmed geometric seam between two split app windows)
     * and performs a 3-phase human drag: hold (110ms) -> smooth drag (480ms) -> settle hold (140ms)
     * so SystemUI's DividerSnapAlgorithm locks onto 70/30 instead of flinging back to 50/50.
     */
    private fun tryAdjustSplitDividerOnce(
        mode: vn.connectopen.nav.data.NavSplitRatioMode,
        attemptIndex: Int,
        onGestureDone: () -> Unit
    ): Boolean {
        val (screenW, screenH) = getRealScreenSize()
        val seam = locateSplitSeam(screenW, screenH) ?: return false
        val axisLen = if (seam.isSideBySide) screenW else screenH
        val targetCoord = RecentAppsPolicy.computeSplitDividerDragTarget(
            axisLengthPx = axisLen,
            currentCenterPx = seam.seamCoordPx,
            mode = mode,
            attemptIndex = attemptIndex,
            minDeltaPx = dp(36)
        ) ?: return true

        val safeMargin = dp(48).toFloat()
        val startX: Float
        val startY: Float
        val endX: Float
        val endY: Float
        if (seam.isSideBySide) {
            val y = seam.crossCoordPx.toFloat().coerceIn(safeMargin, (screenH - safeMargin).coerceAtLeast(safeMargin))
            startX = seam.seamCoordPx.toFloat()
            startY = y
            endX = targetCoord.toFloat()
            endY = y
        } else {
            val x = seam.crossCoordPx.toFloat().coerceIn(safeMargin, (screenW - safeMargin).coerceAtLeast(safeMargin))
            startX = x
            startY = seam.seamCoordPx.toFloat()
            endX = x
            endY = targetCoord.toFloat()
        }

        // Phase 1: Press & hold on divider handle so DividerView captures ACTION_DOWN cleanly
        val holdStartPath = Path().apply {
            moveTo(startX, startY)
            lineTo(startX + 0.5f, startY)
        }
        val dragPath = Path().apply {
            moveTo(startX, startY)
            lineTo(endX, endY)
        }
        val holdEndPath = Path().apply {
            moveTo(endX, endY)
            lineTo(endX + 0.5f, endY)
        }

        val holdStartStroke = GestureDescription.StrokeDescription(holdStartPath, 0L, 110L, true)

        val callback = object : GestureResultCallback() {
            override fun onCompleted(gestureDescription: GestureDescription?) {
                onGestureDone()
            }

            override fun onCancelled(gestureDescription: GestureDescription?) {
                onGestureDone()
            }
        }

        // Sequential continued stroke chain created on demand for full API 26-35 compatibility
        val dispatched = runCatching {
            dispatchGesture(
                GestureDescription.Builder().addStroke(holdStartStroke).build(),
                object : GestureResultCallback() {
                    override fun onCompleted(gestureDescription: GestureDescription?) {
                        runCatching {
                            val dragStroke = holdStartStroke.continueStroke(dragPath, 0L, 480L, true)
                            dispatchGesture(
                                GestureDescription.Builder().addStroke(dragStroke).build(),
                                object : GestureResultCallback() {
                                    override fun onCompleted(g2: GestureDescription?) {
                                        runCatching {
                                            val holdEndStroke = dragStroke.continueStroke(holdEndPath, 0L, 140L, false)
                                            dispatchGesture(
                                                GestureDescription.Builder().addStroke(holdEndStroke).build(),
                                                callback,
                                                mainHandler
                                            )
                                        }.onFailure { onGestureDone() }
                                    }
                                    override fun onCancelled(g2: GestureDescription?) = onGestureDone()
                                },
                                mainHandler
                            )
                        }.onFailure { onGestureDone() }
                    }
                    override fun onCancelled(gestureDescription: GestureDescription?) = onGestureDone()
                },
                mainHandler
            )
        }.getOrDefault(false)
        return dispatched
    }

    private fun buildIgnoredPackageSet(): Set<String> {
        val ignored = HashSet<String>()
        ignored.add(packageName)
        runCatching {
            val homeIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
            packageManager.resolveActivity(homeIntent, PackageManager.MATCH_DEFAULT_ONLY)
                ?.activityInfo?.packageName
                ?.let { ignored.add(it) }
        }
        runCatching {
            val imm = getSystemService(INPUT_METHOD_SERVICE) as? InputMethodManager
            imm?.enabledInputMethodList?.forEach { ignored.add(it.packageName) }
        }
        return ignored
    }

    private fun renderOverlay(settings: NavSettings) {
        mainHandler.removeCallbacks(autoPeekRunnable)
        val shouldHideForKeyboard = keyboardVisible && settings.autoDodgeKeyboard

        // Tear down old overlays & timers BEFORE building new views so newly scheduled clock/colon timers are not cleared.
        removeOverlay()

        if (!settings.barEnabled || tempHidden || hiddenByApp) {
            return
        }

        // 1. Fixed, independent Clock + Road/Holiday HUD overlay window (never resized by bar thickness slider)
        val clockIsBottom = settings.clockPosition == ClockPosition.BOTTOM_LEFT ||
            settings.clockPosition == ClockPosition.BOTTOM_RIGHT
        val hideClockForHome = homeLauncherVisible && settings.hideNavClockOnHome
        val clockVisibleNow = settings.showClock && !hideClockForHome && !(shouldHideForKeyboard && clockIsBottom)
        if (clockVisibleNow) {
            val isLight = settings.themeMode == NavThemeMode.LIGHT_DAY
            val isTransparent = settings.isFullyTransparentBar()
            val clockTextColor = if (isLight && !isTransparent) Color.parseColor("#111827") else Color.parseColor("#F8FAFC")
            val cView = buildClockWidget(
                flipIntervalMs = settings.clockFlipMillis(),
                textColor = clockTextColor,
                haptic = settings.hapticEnabled,
                allowDrag = settings.clockPosition == ClockPosition.FLOATING
            )
            val cParams = buildClockLayoutParams(settings)
            try {
                windowManager.addView(cView, cParams)
                clockOverlayView = cView
                clockLayoutParams = cParams
                cView.addOnLayoutChangeListener { v, _, _, _, _, _, _, _, _ ->
                    if (v.width > 0 && v.width != lastMeasuredClockWidthPx) {
                        lastMeasuredClockWidthPx = v.width
                        syncBottomOffsetsForClock(settings)
                    }
                }
            } catch (t: Throwable) {
                NavServiceState.reportError(t.localizedMessage ?: t.javaClass.simpleName)
            }
        }

        // 2. Navigation Bar overlay window(s) — flush to bottom edge with ZERO hidden clock height wall
        val hideNavForKeyboard = shouldHideForKeyboard &&
            (settings.dockEdge == NavDockEdge.BOTTOM || settings.dockEdge == NavDockEdge.FLOATING)
        if (hideNavForKeyboard) {
            return
        }

        val showSlimHandle = settings.shouldUseSlimEdgeHandle() ||
            (autoPeekTucked && settings.visibilityMode == NavVisibilityMode.AUTO_PEEK_SLIM && settings.dockEdge != NavDockEdge.FLOATING)

        val useSplitCornerWindows = !showSlimHandle &&
            !settings.isCollapsed &&
            settings.dockEdge == NavDockEdge.BOTTOM &&
            settings.barStyle == NavBarStyle.FULL_STRIP &&
            settings.isFullyTransparentBar() &&
            settings.barAlignment != NavBarAlignment.CENTER

        if (useSplitCornerWindows) {
            val (leftCluster, rightCluster) = buildSplitCornerBarViews(settings)
            val measuredClockDp = if (lastMeasuredClockWidthPx > 0) {
                (lastMeasuredClockWidthPx / resources.displayMetrics.density).toInt()
            } else 0
            // PA A: When clock is hidden on Home, offset drops to 4dp so split pairs & favorites sit flush right!
            val leftOffsetPx = dp(
                vn.connectopen.nav.data.HomeLauncherPolicy.resolveBottomCornerOffsetDp(
                    clockVisibleNow = clockVisibleNow,
                    clockAtThisCorner = settings.clockPosition == ClockPosition.BOTTOM_LEFT,
                    measuredClockWidthDp = measuredClockDp
                )
            )
            val rightOffsetPx = dp(
                vn.connectopen.nav.data.HomeLauncherPolicy.resolveBottomCornerOffsetDp(
                    clockVisibleNow = clockVisibleNow,
                    clockAtThisCorner = settings.clockPosition == ClockPosition.BOTTOM_RIGHT,
                    measuredClockWidthDp = measuredClockDp
                )
            )
            val leftParams = buildCornerBarLayoutParams(settings, Gravity.BOTTOM or Gravity.START, leftOffsetPx)
            val rightParams = buildCornerBarLayoutParams(settings, Gravity.BOTTOM or Gravity.END, rightOffsetPx)
            try {
                windowManager.addView(leftCluster, leftParams)
                overlayView = leftCluster
                layoutParams = leftParams
                if (rightCluster != null) {
                    windowManager.addView(rightCluster, rightParams)
                    secondaryOverlayView = rightCluster
                    secondaryLayoutParams = rightParams
                }
                NavServiceState.reportError(null)
                scheduleAutoPeekIfNeeded()
            } catch (t: Throwable) {
                NavServiceState.reportError(t.localizedMessage ?: t.javaClass.simpleName)
            }
            return
        }

        val view = when {
            settings.isCollapsed && settings.dockEdge == NavDockEdge.FLOATING -> buildCollapsedFloatingBubble(settings)
            showSlimHandle -> buildSlimEdgeHandle(settings)
            else -> buildNavBarView(settings)
        }
        val params = buildLayoutParams(settings, showSlimHandle)

        try {
            windowManager.addView(view, params)
            overlayView = view
            layoutParams = params
            NavServiceState.reportError(null)
            if (!showSlimHandle && !settings.isCollapsed) {
                scheduleAutoPeekIfNeeded()
            }
        } catch (t: Throwable) {
            NavServiceState.reportError(t.localizedMessage ?: t.javaClass.simpleName)
        }
    }

    private fun syncBottomOffsetsForClock(settings: NavSettings) {
        if (settings.dockEdge != NavDockEdge.BOTTOM || clockOverlayView == null) return
        val clockW = lastMeasuredClockWidthPx
        if (clockW <= 0) return

        val rightLp = secondaryLayoutParams
        val rightView = secondaryOverlayView
        if (rightLp != null && rightView != null && settings.clockPosition == ClockPosition.BOTTOM_RIGHT) {
            val targetX = clockW + dp(6)
            if (rightLp.x != targetX) {
                rightLp.x = targetX
                runCatching { windowManager.updateViewLayout(rightView, rightLp) }
            }
        }

        val leftLp = layoutParams
        val leftView = overlayView
        if (leftLp != null && leftView != null &&
            settings.clockPosition == ClockPosition.BOTTOM_LEFT &&
            (leftLp.gravity and Gravity.HORIZONTAL_GRAVITY_MASK) == Gravity.START &&
            leftLp.width == WindowManager.LayoutParams.WRAP_CONTENT
        ) {
            val targetX = clockW + dp(6)
            if (leftLp.x != targetX) {
                leftLp.x = targetX
                runCatching { windowManager.updateViewLayout(leftView, leftLp) }
            }
        }
    }

    private fun scheduleAutoPeekIfNeeded() {
        mainHandler.removeCallbacks(autoPeekRunnable)
        if (currentSettings.visibilityMode == NavVisibilityMode.AUTO_PEEK_SLIM &&
            currentSettings.dockEdge != NavDockEdge.FLOATING &&
            !currentSettings.isCollapsed &&
            !autoPeekTucked
        ) {
            mainHandler.postDelayed(autoPeekRunnable, currentSettings.autoHideTimeoutMillis())
        }
    }

    private fun expandFromAutoPeek() {
        autoPeekTucked = false
        if (currentSettings.isCollapsed) {
            serviceScope.launch { prefsStore.update { it.copy(isCollapsed = false) } }
        } else {
            renderOverlay(currentSettings)
        }
    }

    private fun tuckToSlimHandle() {
        if (currentSettings.dockEdge == NavDockEdge.FLOATING) {
            serviceScope.launch { prefsStore.update { it.copy(isCollapsed = true) } }
            return
        }
        autoPeekTucked = true
        renderOverlay(currentSettings)
    }

    private fun removeOverlay() {
        dockCollapseRunnable?.let { mainHandler.removeCallbacks(it) }
        dockCollapseRunnable = null
        windowBounceRestoreRunnable?.let { mainHandler.removeCallbacks(it) }
        windowBounceRestoreRunnable = null
        dismissSplitPairDrawer()
        stopClockTimers()
        activeClockTimeView = null
        activeClockDateView = null
        activeClockBottomRow = null
        activeTierTopRow = null
        activeLeftEmblemView = null
        activeRightEmblemView = null
        activeTierTextView = null
        secondaryOverlayView?.let { existing ->
            runCatching { windowManager.removeViewImmediate(existing) }
        }
        secondaryOverlayView = null
        secondaryLayoutParams = null
        clockOverlayView?.let { existing ->
            runCatching { windowManager.removeViewImmediate(existing) }
        }
        clockOverlayView = null
        clockLayoutParams = null
        wifiGlyphView = null
        dismissWifiPopup()
        dismissWifiAlertPill()
        overlayView?.let { existing ->
            runCatching { windowManager.removeViewImmediate(existing) }
        }
        overlayView = null
        layoutParams = null
    }

    private fun stopClockTimers() {
        activeClockFlipRunnable?.let { mainHandler.removeCallbacks(it) }
        activeClockFlipRunnable = null
        activeColonBlinkRunnable?.let { mainHandler.removeCallbacks(it) }
        activeColonBlinkRunnable = null
    }

    private fun cancelTimers() {
        mainHandler.removeCallbacks(restoreBarRunnable)
        mainHandler.removeCallbacks(autoPeekRunnable)
        bootLaunchRunnable?.let { mainHandler.removeCallbacks(it) }
        bootLaunchRunnable = null
        welcomeAudioRunnable?.let { mainHandler.removeCallbacks(it) }
        welcomeAudioRunnable = null
        wifiOfflineCheckRunnable?.let { mainHandler.removeCallbacks(it) }
        wifiOfflineCheckRunnable = null
        wifiAlertDismissRunnable?.let { mainHandler.removeCallbacks(it) }
        wifiAlertDismissRunnable = null
        splitDividerAdjustRunnable?.let { mainHandler.removeCallbacks(it) }
        splitDividerAdjustRunnable = null
        stopClockTimers()
    }

    private fun buildLayoutParams(settings: NavSettings, showSlimHandle: Boolean): WindowManager.LayoutParams {
        val thicknessPx = dp(settings.barThicknessDp)
        val flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN

        if (settings.isCollapsed && settings.dockEdge == NavDockEdge.FLOATING) {
            val bubblePx = dp(46)
            return WindowManager.LayoutParams(
                bubblePx,
                bubblePx,
                WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                flags,
                PixelFormat.TRANSLUCENT
            ).apply {
                gravity = Gravity.TOP or Gravity.START
                x = settings.floatingX
                y = settings.floatingY
            }
        }

        if (showSlimHandle) {
            val isVertical = settings.isVerticalBar()
            val slimBreadth = dp(18)
            val slimLength = dp(132)
            val gravity = when (settings.dockEdge) {
                NavDockEdge.BOTTOM -> when (settings.barAlignment) {
                    NavBarAlignment.LEFT_CORNER -> Gravity.BOTTOM or Gravity.START
                    NavBarAlignment.CENTER -> Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
                    NavBarAlignment.RIGHT_CORNER -> Gravity.BOTTOM or Gravity.END
                }
                NavDockEdge.LEFT -> Gravity.START or Gravity.CENTER_VERTICAL
                NavDockEdge.RIGHT -> Gravity.END or Gravity.CENTER_VERTICAL
                NavDockEdge.FLOATING -> Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
            }
            return WindowManager.LayoutParams(
                if (isVertical) slimBreadth else slimLength,
                if (isVertical) slimLength else slimBreadth,
                WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                flags,
                PixelFormat.TRANSLUCENT
            ).apply {
                this.gravity = gravity
                if (isVertical) {
                    x = dp(2)
                } else {
                    y = dp(2)
                    if (settings.barAlignment != NavBarAlignment.CENTER) x = dp(16)
                }
            }
        }

        val isVertical = settings.isVerticalBar()
        val isFullStrip = settings.barStyle == NavBarStyle.FULL_STRIP && settings.dockEdge != NavDockEdge.FLOATING
        // Nav bar window strictly honors barThicknessDp (down to 22dp flush) — Clock lives in its own independent window
        val width = when {
            settings.dockEdge == NavDockEdge.FLOATING -> WindowManager.LayoutParams.WRAP_CONTENT
            isVertical -> thicknessPx
            isFullStrip -> WindowManager.LayoutParams.MATCH_PARENT
            else -> WindowManager.LayoutParams.WRAP_CONTENT
        }
        val height = when {
            settings.dockEdge == NavDockEdge.FLOATING -> WindowManager.LayoutParams.WRAP_CONTENT
            !isVertical -> thicknessPx
            isFullStrip -> WindowManager.LayoutParams.MATCH_PARENT
            else -> WindowManager.LayoutParams.WRAP_CONTENT
        }

        val gravity = when (settings.dockEdge) {
            NavDockEdge.BOTTOM -> when {
                isFullStrip -> Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
                settings.barAlignment == NavBarAlignment.LEFT_CORNER -> Gravity.BOTTOM or Gravity.START
                settings.barAlignment == NavBarAlignment.RIGHT_CORNER -> Gravity.BOTTOM or Gravity.END
                else -> Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
            }
            NavDockEdge.LEFT -> when {
                isFullStrip -> Gravity.START or Gravity.CENTER_VERTICAL
                settings.barAlignment == NavBarAlignment.LEFT_CORNER -> Gravity.START or Gravity.TOP
                settings.barAlignment == NavBarAlignment.RIGHT_CORNER -> Gravity.START or Gravity.BOTTOM
                else -> Gravity.START or Gravity.CENTER_VERTICAL
            }
            NavDockEdge.RIGHT -> when {
                isFullStrip -> Gravity.END or Gravity.CENTER_VERTICAL
                settings.barAlignment == NavBarAlignment.LEFT_CORNER -> Gravity.END or Gravity.TOP
                settings.barAlignment == NavBarAlignment.RIGHT_CORNER -> Gravity.END or Gravity.BOTTOM
                else -> Gravity.END or Gravity.CENTER_VERTICAL
            }
            NavDockEdge.FLOATING -> Gravity.TOP or Gravity.START
        }

        return WindowManager.LayoutParams(
            width,
            height,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            flags,
            PixelFormat.TRANSLUCENT
        ).apply {
            this.gravity = gravity
            if (settings.dockEdge == NavDockEdge.FLOATING) {
                x = settings.floatingX
                y = settings.floatingY
            } else if (!isFullStrip) {
                when (settings.dockEdge) {
                    NavDockEdge.BOTTOM -> {
                        // Sit flush on the absolute bottom bezel so apps like Google Maps "Bắt đầu" remain uncovered
                        y = 0
                        if (settings.barAlignment != NavBarAlignment.CENTER) x = dp(4)
                    }
                    NavDockEdge.LEFT, NavDockEdge.RIGHT -> {
                        x = 0
                        if (settings.barAlignment != NavBarAlignment.CENTER) y = dp(4)
                    }
                    NavDockEdge.FLOATING -> Unit
                }
            }
        }
    }

    private fun buildCornerBarLayoutParams(
        settings: NavSettings,
        gravity: Int,
        horizontalOffsetPx: Int
    ): WindowManager.LayoutParams {
        val flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
        return WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            dp(settings.barThicknessDp),
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            flags,
            PixelFormat.TRANSLUCENT
        ).apply {
            this.gravity = gravity
            x = horizontalOffsetPx
            y = 0
        }
    }

    private fun buildClockLayoutParams(settings: NavSettings): WindowManager.LayoutParams {
        val flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
        val (gravity, ox, oy) = when (settings.clockPosition) {
            ClockPosition.BOTTOM_RIGHT -> Triple(Gravity.BOTTOM or Gravity.END, dp(4), 0)
            ClockPosition.BOTTOM_LEFT -> Triple(Gravity.BOTTOM or Gravity.START, dp(4), 0)
            ClockPosition.TOP_RIGHT -> Triple(Gravity.TOP or Gravity.END, dp(8), dp(22))
            ClockPosition.TOP_CENTER -> Triple(Gravity.TOP or Gravity.CENTER_HORIZONTAL, 0, dp(2))
            ClockPosition.TOP_LEFT -> Triple(Gravity.TOP or Gravity.START, dp(8), dp(4))
            ClockPosition.FLOATING -> Triple(Gravity.TOP or Gravity.START, settings.clockFloatingX, settings.clockFloatingY)
        }
        return WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            flags,
            PixelFormat.TRANSLUCENT
        ).apply {
            this.gravity = gravity
            x = ox
            y = oy
        }
    }

    private fun buildSlimEdgeHandle(settings: NavSettings): View {
        val isLight = settings.themeMode == NavThemeMode.LIGHT_DAY
        val isVertical = settings.isVerticalBar()
        val pillColor = if (isLight) Color.argb(175, 245, 247, 250) else Color.argb(130, 14, 18, 26)
        val strokeColor = Color.argb(140, 56, 189, 248)
        val glyphColor = if (isLight) Color.argb(235, 17, 24, 39) else Color.argb(240, 245, 245, 247)

        val handle = FrameLayout(this).apply {
            contentDescription = getString(R.string.cd_expand_bar)
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(99).toFloat()
                setColor(pillColor)
                setStroke(dp(1), strokeColor)
            }
        }
        val glyph = NavGlyphView(this).apply {
            this.glyph = if (isVertical) {
                NavGlyphView.Glyph.SLIM_BAR_VERTICAL
            } else {
                NavGlyphView.Glyph.SLIM_BAR_HORIZONTAL
            }
            this.iconColor = glyphColor
            this.enableDropShadow = false
            this.glyphSizePx = dp(22).toFloat()
        }
        handle.addView(
            glyph,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        )

        attachInteractiveTouch(
            targetView = handle,
            allowDrag = false,
            haptic = settings.hapticEnabled,
            onClick = { expandFromAutoPeek() },
            onLongClick = { openHostSettingsApp() },
            onSwipeInward = { expandFromAutoPeek() }
        )
        return handle
    }

    private fun buildCollapsedFloatingBubble(settings: NavSettings): View {
        val isLight = settings.themeMode == NavThemeMode.LIGHT_DAY
        val alphaInt = (settings.backgroundAlpha() * 255).roundToInt().coerceIn(110, 245)
        val bgColor = if (isLight) Color.argb(alphaInt, 248, 250, 252) else Color.argb(alphaInt, 14, 17, 24)
        val strokeColor = Color.argb(145, 56, 189, 248)
        val iconColor = if (isLight) Color.parseColor("#111827") else Color.parseColor("#F5F5F7")

        val bubble = FrameLayout(this).apply {
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(bgColor)
                setStroke(dp(1), strokeColor)
            }
            contentDescription = getString(R.string.cd_expand_bar)
        }
        val glyph = NavGlyphView(this).apply {
            this.glyph = NavGlyphView.Glyph.EXPAND
            this.iconColor = iconColor
            this.enableDropShadow = true
            this.glyphSizePx = dp(22).toFloat()
        }
        bubble.addView(
            glyph,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        )
        attachInteractiveTouch(
            targetView = bubble,
            allowDrag = true,
            haptic = settings.hapticEnabled,
            onClick = { expandFromAutoPeek() },
            onLongClick = { openHostSettingsApp() }
        )
        return bubble
    }

    private fun buildNavBarView(settings: NavSettings): View {
        val isLight = settings.themeMode == NavThemeMode.LIGHT_DAY
        val isTransparent = settings.isFullyTransparentBar()
        val alphaInt = (settings.backgroundAlpha() * 255).roundToInt().coerceIn(0, 245)

        val bgColor = when {
            isTransparent -> Color.TRANSPARENT
            isLight -> Color.argb(alphaInt, 250, 251, 253)
            else -> Color.argb(alphaInt, 10, 12, 16)
        }
        val strokeColor = when {
            isTransparent -> Color.TRANSPARENT
            isLight -> Color.argb(42, 17, 24, 39)
            else -> Color.argb(48, 255, 255, 255)
        }

        val monochromeIconColor = if (isLight && !isTransparent) Color.parseColor("#111827") else Color.parseColor("#F8FAFC")
        val secondaryIconColor = if (isLight && !isTransparent) Color.parseColor("#4B5563") else Color.parseColor("#E2E8F0")
        val dividerColor = when {
            isTransparent -> Color.argb(72, 255, 255, 255)
            isLight -> Color.argb(36, 17, 24, 39)
            else -> Color.argb(44, 255, 255, 255)
        }
        val useContrastShadow = isTransparent || settings.coloredIcons
        val isVertical = settings.isVerticalBar()
        val isFullStrip = settings.barStyle == NavBarStyle.FULL_STRIP && settings.dockEdge != NavDockEdge.FLOATING
        val allowDrag = settings.dockEdge == NavDockEdge.FLOATING

        val container = LinearLayout(this).apply {
            orientation = if (isVertical) LinearLayout.VERTICAL else LinearLayout.HORIZONTAL
            gravity = if (isVertical) Gravity.CENTER_HORIZONTAL else Gravity.BOTTOM
            clipChildren = false
            clipToPadding = false
            if (isTransparent) {
                background = null
            } else {
                background = GradientDrawable().apply {
                    shape = GradientDrawable.RECTANGLE
                    setColor(bgColor)
                    if (!isFullStrip) {
                        cornerRadius = dp(24).toFloat()
                        setStroke(dp(1), strokeColor)
                    } else {
                        cornerRadius = 0f
                        setStroke(dp(1), Color.argb(24, 255, 255, 255))
                    }
                }
            }
            val padSide = if (isFullStrip) dp(6) else dp(4)
            if (isVertical) {
                setPadding(0, padSide, 0, padSide)
            } else {
                val extraStart = if (isFullStrip && settings.dockEdge == NavDockEdge.BOTTOM && settings.showClock && settings.clockPosition == ClockPosition.BOTTOM_LEFT) {
                    (if (lastMeasuredClockWidthPx > 0) lastMeasuredClockWidthPx else dp(196)) + dp(6)
                } else padSide
                val extraEnd = if (isFullStrip && settings.dockEdge == NavDockEdge.BOTTOM && settings.showClock && settings.clockPosition == ClockPosition.BOTTOM_RIGHT) {
                    (if (lastMeasuredClockWidthPx > 0) lastMeasuredClockWidthPx else dp(196)) + dp(6)
                } else padSide
                // Zero vertical dead padding so bar kisses bottom glass bezel
                setPadding(extraStart, 0, extraEnd, 0)
            }
        }

        // Uniform bottom-row slot height strictly obeying barThicknessDp (down to 22dp flush against bezel)
        val breadthPx = if (isVertical) {
            dp((settings.barThicknessDp - 2).coerceAtLeast(20))
        } else {
            dp(settings.barThicknessDp)
        }
        val effectiveIconDp = settings.iconSizeDp.coerceAtMost((settings.barThicknessDp - 2).coerceAtLeast(14))
        val keySizePx = dp(
            (effectiveIconDp + if (isVertical) 10 else 12).coerceIn(
                if (isVertical) 24 else 26,
                if (isVertical) 40 else 46
            )
        )
        val spacingPx = dp(if (isVertical) (settings.buttonSpacingDp * 0.65f).roundToInt().coerceAtLeast(3) else settings.buttonSpacingDp)
        val iconPx = dp(effectiveIconDp).toFloat()
        val quickAppIconDp = if (isVertical) {
            (settings.barThicknessDp - 4).coerceIn(18, 28)
        } else {
            (settings.barThicknessDp - 2).coerceIn(18, 34)
        }
        val splitPairIconDp = if (isVertical) {
            (settings.barThicknessDp - 4).coerceIn(16, 22)
        } else {
            (settings.barThicknessDp - 2).coerceIn(18, 26)
        }

        // 1. Fixed Left-Corner All Apps button
        val allAppsBtn = buildNavButton(
            action = NavAction.ALL_APPS,
            iconPack = settings.iconPack,
            iconColor = resolveActionColor(NavAction.ALL_APPS, settings.coloredIcons, monochromeIconColor),
            accentColor = actionAccentColor(NavAction.ALL_APPS),
            iconSizePx = iconPx,
            useShadow = useContrastShadow,
            allowDrag = allowDrag,
            haptic = settings.hapticEnabled
        )

        // 2. Navigation cluster (3 or 4 nav keys)
        val navCluster = LinearLayout(this).apply {
            orientation = if (isVertical) LinearLayout.VERTICAL else LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            clipChildren = false
            clipToPadding = false
        }
        val primaryActions = settings.orderedPrimaryActions()
        primaryActions.forEachIndexed { index, action ->
            val btn = buildNavButton(
                action = action,
                iconPack = settings.iconPack,
                iconColor = resolveActionColor(action, settings.coloredIcons, monochromeIconColor),
                accentColor = actionAccentColor(action),
                iconSizePx = iconPx,
                useShadow = useContrastShadow,
                allowDrag = allowDrag,
                haptic = settings.hapticEnabled
            )
            val lp = LinearLayout.LayoutParams(
                if (isVertical) breadthPx else keySizePx,
                if (isVertical) keySizePx else breadthPx
            ).apply {
                if (index > 0) {
                    if (isVertical) topMargin = spacingPx / 2 else marginStart = spacingPx / 2
                }
            }
            navCluster.addView(btn, lp)
        }

        // 3. Quick Apps strip (Pinned favorites OR Recent apps)
        val quickAppsStrip = buildQuickAppsStrip(
            packages = displayQuickPackages,
            isVertical = isVertical,
            breadthPx = breadthPx,
            iconDp = quickAppIconDp,
            isLight = isLight && !isTransparent,
            haptic = settings.hapticEnabled,
            allowDrag = allowDrag
        )

        // 3b. Frameless 50/50 overlapping Split-Screen App Pairs strip
        val splitPairShortcut = if (
            settings.splitPairEnabled &&
            settings.splitPairShortcutPosition != NavSplitPairShortcutPosition.LONG_PRESS_ONLY
        ) {
            buildSplitPairShortcutsStrip(
                pairs = displaySplitPairs,
                isVertical = isVertical,
                breadthPx = breadthPx,
                iconDp = splitPairIconDp,
                isLight = isLight && !isTransparent,
                haptic = settings.hapticEnabled,
                allowDrag = allowDrag
            )
        } else null

        // 4. Optional Collapse button (Clock now runs in its own independent fixed-size window)
        val collapseView = if (settings.showCollapseButton) {
            buildCollapseButton(
                iconColor = secondaryIconColor,
                useShadow = useContrastShadow,
                allowDrag = allowDrag,
                haptic = settings.hapticEnabled
            )
        } else null

        fun addDivider(target: LinearLayout) {
            val div = View(this).apply { setBackgroundColor(dividerColor) }
            val divH = (settings.barThicknessDp - 10).coerceIn(12, 20)
            val lp = if (isVertical) {
                LinearLayout.LayoutParams(dp(14), dp(1)).apply {
                    topMargin = dp(2)
                    bottomMargin = dp(2)
                }
            } else {
                LinearLayout.LayoutParams(dp(1), dp(divH)).apply {
                    marginStart = dp(5)
                    marginEnd = dp(5)
                    gravity = Gravity.CENTER_VERTICAL
                }
            }
            target.addView(div, lp)
        }

        fun addFixedButton(target: LinearLayout, view: View) {
            target.addView(
                view,
                LinearLayout.LayoutParams(
                    if (isVertical) breadthPx else keySizePx,
                    if (isVertical) keySizePx else breadthPx
                )
            )
        }

        fun addSpacer(target: LinearLayout) {
            target.addView(
                View(this),
                if (isVertical) LinearLayout.LayoutParams(1, 0, 1f)
                else LinearLayout.LayoutParams(0, 1, 1f)
            )
        }

        if (isFullStrip) {
            if (settings.showAllAppsButton) {
                addFixedButton(container, allAppsBtn)
                addDivider(container)
            }

            when (settings.barAlignment) {
                NavBarAlignment.LEFT_CORNER -> {
                    container.addView(navCluster)
                    if (splitPairShortcut != null &&
                        settings.splitPairShortcutPosition == NavSplitPairShortcutPosition.NEAR_NAV_KEYS
                    ) {
                        addDivider(container)
                        container.addView(splitPairShortcut)
                    }
                    addSpacer(container)
                    if (splitPairShortcut != null &&
                        settings.splitPairShortcutPosition == NavSplitPairShortcutPosition.NEAR_QUICK_APPS
                    ) {
                        container.addView(splitPairShortcut)
                        if (quickAppsStrip != null) addDivider(container)
                    }
                    if (quickAppsStrip != null) {
                        container.addView(quickAppsStrip)
                    }
                }
                NavBarAlignment.CENTER -> {
                    addSpacer(container)
                    container.addView(navCluster)
                    if (splitPairShortcut != null &&
                        settings.splitPairShortcutPosition == NavSplitPairShortcutPosition.NEAR_NAV_KEYS
                    ) {
                        addDivider(container)
                        container.addView(splitPairShortcut)
                    }
                    if (splitPairShortcut != null &&
                        settings.splitPairShortcutPosition == NavSplitPairShortcutPosition.NEAR_QUICK_APPS
                    ) {
                        addDivider(container)
                        container.addView(splitPairShortcut)
                    }
                    if (quickAppsStrip != null) {
                        addDivider(container)
                        container.addView(quickAppsStrip)
                    }
                    addSpacer(container)
                }
                NavBarAlignment.RIGHT_CORNER -> {
                    if (quickAppsStrip != null) {
                        container.addView(quickAppsStrip)
                    }
                    if (splitPairShortcut != null &&
                        settings.splitPairShortcutPosition == NavSplitPairShortcutPosition.NEAR_QUICK_APPS
                    ) {
                        if (quickAppsStrip != null) addDivider(container)
                        container.addView(splitPairShortcut)
                    }
                    addSpacer(container)
                    if (splitPairShortcut != null &&
                        settings.splitPairShortcutPosition == NavSplitPairShortcutPosition.NEAR_NAV_KEYS
                    ) {
                        container.addView(splitPairShortcut)
                        addDivider(container)
                    }
                    container.addView(navCluster)
                }
            }

            if (collapseView != null) {
                val cSize = dp((settings.barThicknessDp - 2).coerceIn(20, 28))
                val lp = LinearLayout.LayoutParams(cSize, cSize).apply {
                    gravity = Gravity.CENTER_VERTICAL
                    if (isVertical) topMargin = dp(2) else marginStart = dp(3)
                }
                container.addView(collapseView, lp)
            }
        } else {
            if (settings.showAllAppsButton) {
                addFixedButton(container, allAppsBtn)
                addDivider(container)
            }
            if (settings.barAlignment == NavBarAlignment.RIGHT_CORNER && quickAppsStrip != null) {
                container.addView(quickAppsStrip)
                if (splitPairShortcut != null) {
                    addDivider(container)
                    container.addView(splitPairShortcut)
                }
                addDivider(container)
                container.addView(navCluster)
            } else {
                container.addView(navCluster)
                if (splitPairShortcut != null) {
                    addDivider(container)
                    container.addView(splitPairShortcut)
                }
                if (quickAppsStrip != null) {
                    addDivider(container)
                    container.addView(quickAppsStrip)
                }
            }
            if (!isVertical && settings.showConnectivityShortcuts) {
                addDivider(container)
                container.addView(buildConnectivityStrip(settings, breadthPx))
            }
            if (collapseView != null) {
                val cSize = dp((settings.barThicknessDp - 2).coerceIn(20, 28))
                val lp = LinearLayout.LayoutParams(cSize, cSize).apply {
                    gravity = Gravity.CENTER_VERTICAL
                    if (isVertical) topMargin = dp(2) else marginStart = dp(3)
                }
                container.addView(collapseView, lp)
            }
        }

        val primaryWindowView = if (isVertical) {
            ScrollView(this).apply {
                isVerticalScrollBarEnabled = false
                isFillViewport = true
                clipChildren = false
                clipToPadding = false
                addView(container)
            }
        } else {
            val inner = if (isFullStrip) container else HorizontalScrollView(this).apply {
                isHorizontalScrollBarEnabled = false
                clipChildren = false
                clipToPadding = false
                addView(container)
            }
            wrapInBounceHeadroom(inner, isVertical = false, isRightEdge = false)
        }
        assignDockGroupMeta(container, isSecondaryWindow = false)
        return primaryWindowView
    }

    /**
     * Wraps any slim bar container in a transparent FrameLayout anchored to the screen edge
     * so during a 280ms MacBook Dock pop animation, the outer WindowManager window can expand
     * upward cleanly without stretching or shifting opaque backgrounds.
     */
    private fun wrapInBounceHeadroom(
        innerView: View,
        isVertical: Boolean,
        isRightEdge: Boolean
    ): FrameLayout {
        val edgeGravity = when {
            !isVertical -> Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
            isRightEdge -> Gravity.END or Gravity.CENTER_VERTICAL
            else -> Gravity.START or Gravity.CENTER_VERTICAL
        }
        return FrameLayout(this).apply {
            clipChildren = false
            clipToPadding = false
            background = null
            addView(
                innerView,
                FrameLayout.LayoutParams(
                    if (isVertical) FrameLayout.LayoutParams.WRAP_CONTENT else FrameLayout.LayoutParams.MATCH_PARENT,
                    FrameLayout.LayoutParams.WRAP_CONTENT,
                    edgeGravity
                )
            )
        }
    }

    /**
     * Walks rendered interactive tiles (nav keys, split pairs, quick apps, collapse) and links
     * each item's ordered sibling list so touching one triggers a MacBook Dock neighbor wave.
     */
    private fun assignDockGroupMeta(root: View, isSecondaryWindow: Boolean) {
        val ordered = ArrayList<View>()
        fun collect(view: View) {
            if (view.tag is DockBounceTag) {
                ordered.add(view)
            } else if (view is android.view.ViewGroup) {
                view.clipChildren = false
                view.clipToPadding = false
                for (i in 0 until view.childCount) {
                    collect(view.getChildAt(i))
                }
            }
        }
        collect(root)
        ordered.forEach { v ->
            val old = v.tag as? DockBounceTag ?: return@forEach
            v.tag = old.copy(group = ordered, targetWindowIsSecondary = isSecondaryWindow)
        }
    }

    /**
     * Builds two tight corner clusters for Transparent BOTTOM FULL_STRIP so the empty middle space
     * (where Google Maps "Thêm điểm dừng" / "Chia sẻ" buttons sit) stays 100% touch-pass-through.
     */
    private fun buildSplitCornerBarViews(settings: NavSettings): Pair<View, View?> {
        val monochromeIconColor = Color.parseColor("#F8FAFC")
        val secondaryIconColor = Color.parseColor("#E2E8F0")
        val dividerColor = Color.argb(72, 255, 255, 255)
        val breadthPx = dp(settings.barThicknessDp)
        val effectiveIconDp = settings.iconSizeDp.coerceAtMost((settings.barThicknessDp - 2).coerceAtLeast(14))
        val keySizePx = dp((effectiveIconDp + 12).coerceIn(26, 46))
        val spacingPx = dp(settings.buttonSpacingDp)
        val iconPx = dp(effectiveIconDp).toFloat()
        val quickAppIconDp = (settings.barThicknessDp - 2).coerceIn(18, 34)
        val splitPairIconDp = (settings.barThicknessDp - 2).coerceIn(18, 26)

        val allAppsBtn = buildNavButton(
            action = NavAction.ALL_APPS,
            iconPack = settings.iconPack,
            iconColor = resolveActionColor(NavAction.ALL_APPS, settings.coloredIcons, monochromeIconColor),
            accentColor = actionAccentColor(NavAction.ALL_APPS),
            iconSizePx = iconPx,
            useShadow = true,
            allowDrag = false,
            haptic = settings.hapticEnabled
        )
        val navCluster = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            clipChildren = false
            clipToPadding = false
        }
        settings.orderedPrimaryActions().forEachIndexed { index, action ->
            val btn = buildNavButton(
                action = action,
                iconPack = settings.iconPack,
                iconColor = resolveActionColor(action, settings.coloredIcons, monochromeIconColor),
                accentColor = actionAccentColor(action),
                iconSizePx = iconPx,
                useShadow = true,
                allowDrag = false,
                haptic = settings.hapticEnabled
            )
            navCluster.addView(
                btn,
                LinearLayout.LayoutParams(keySizePx, breadthPx).apply {
                    if (index > 0) marginStart = spacingPx / 2
                }
            )
        }
        val quickAppsStrip = buildQuickAppsStrip(
            packages = displayQuickPackages,
            isVertical = false,
            breadthPx = breadthPx,
            iconDp = quickAppIconDp,
            isLight = false,
            haptic = settings.hapticEnabled,
            allowDrag = false
        )
        val splitPairShortcut = if (
            settings.splitPairEnabled &&
            settings.splitPairShortcutPosition != NavSplitPairShortcutPosition.LONG_PRESS_ONLY
        ) {
            buildSplitPairShortcutsStrip(
                pairs = displaySplitPairs,
                isVertical = false,
                breadthPx = breadthPx,
                iconDp = splitPairIconDp,
                isLight = false,
                haptic = settings.hapticEnabled,
                allowDrag = false
            )
        } else null
        val collapseView = if (settings.showCollapseButton) {
            buildCollapseButton(
                iconColor = secondaryIconColor,
                useShadow = true,
                allowDrag = false,
                haptic = settings.hapticEnabled
            )
        } else null

        fun addMiniDivider(target: LinearLayout) {
            val divH = (settings.barThicknessDp - 10).coerceIn(12, 20)
            target.addView(
                View(this).apply { setBackgroundColor(dividerColor) },
                LinearLayout.LayoutParams(dp(1), dp(divH)).apply {
                    marginStart = dp(4)
                    marginEnd = dp(4)
                    gravity = Gravity.CENTER_VERTICAL
                }
            )
        }

        val leftContainer = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.BOTTOM or Gravity.START
            clipChildren = false
            clipToPadding = false
            setPadding(dp(6), 0, dp(6), 0)
        }
        val rightContainer = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.BOTTOM or Gravity.END
            clipChildren = false
            clipToPadding = false
            setPadding(dp(10), 0, dp(6), 0)
        }

        if (settings.barAlignment == NavBarAlignment.LEFT_CORNER) {
            if (settings.showAllAppsButton) {
                leftContainer.addView(allAppsBtn, LinearLayout.LayoutParams(keySizePx, breadthPx))
                addMiniDivider(leftContainer)
            }
            leftContainer.addView(navCluster)
            if (splitPairShortcut != null &&
                settings.splitPairShortcutPosition == NavSplitPairShortcutPosition.NEAR_NAV_KEYS
            ) {
                addMiniDivider(leftContainer)
                leftContainer.addView(splitPairShortcut)
            }

            if (splitPairShortcut != null &&
                settings.splitPairShortcutPosition == NavSplitPairShortcutPosition.NEAR_QUICK_APPS
            ) {
                rightContainer.addView(splitPairShortcut)
                if (quickAppsStrip != null) addMiniDivider(rightContainer)
            }
            if (quickAppsStrip != null) {
                rightContainer.addView(quickAppsStrip)
            }
            if (settings.showConnectivityShortcuts) {
                if (rightContainer.childCount > 0) addMiniDivider(rightContainer)
                rightContainer.addView(buildConnectivityStrip(settings, breadthPx))
            }
        } else {
            // RIGHT_CORNER
            if (settings.showAllAppsButton) {
                leftContainer.addView(allAppsBtn, LinearLayout.LayoutParams(keySizePx, breadthPx))
                if (quickAppsStrip != null || splitPairShortcut != null) addMiniDivider(leftContainer)
            }
            if (quickAppsStrip != null) {
                leftContainer.addView(quickAppsStrip)
            }
            if (splitPairShortcut != null &&
                settings.splitPairShortcutPosition == NavSplitPairShortcutPosition.NEAR_QUICK_APPS
            ) {
                if (quickAppsStrip != null) addMiniDivider(leftContainer)
                leftContainer.addView(splitPairShortcut)
            }

            if (splitPairShortcut != null &&
                settings.splitPairShortcutPosition == NavSplitPairShortcutPosition.NEAR_NAV_KEYS
            ) {
                rightContainer.addView(splitPairShortcut)
                addMiniDivider(rightContainer)
            }
            rightContainer.addView(navCluster)
            if (settings.showConnectivityShortcuts) {
                addMiniDivider(rightContainer)
                rightContainer.addView(buildConnectivityStrip(settings, breadthPx))
            }
        }

        if (collapseView != null) {
            val cSize = dp((settings.barThicknessDp - 2).coerceIn(20, 28))
            rightContainer.addView(
                collapseView,
                LinearLayout.LayoutParams(cSize, cSize).apply {
                    gravity = Gravity.CENTER_VERTICAL
                    marginStart = dp(3)
                }
            )
        }

        assignDockGroupMeta(leftContainer, isSecondaryWindow = false)
        val wrappedLeft = wrapInBounceHeadroom(leftContainer, isVertical = false, isRightEdge = false)
        val wrappedRight = if (rightContainer.childCount > 0) {
            assignDockGroupMeta(rightContainer, isSecondaryWindow = true)
            wrapInBounceHeadroom(rightContainer, isVertical = false, isRightEdge = false)
        } else null
        return wrappedLeft to wrappedRight
    }

    private fun buildSplitPairShortcutsStrip(
        pairs: List<SplitAppPair>,
        isVertical: Boolean,
        breadthPx: Int,
        iconDp: Int,
        isLight: Boolean,
        haptic: Boolean,
        allowDrag: Boolean
    ): View? {
        val validEntries = pairs.mapIndexedNotNull { idx, pair ->
            if (pair.isComplete) idx to pair else null
        }
        if (validEntries.isEmpty()) return null

        val strip = LinearLayout(this).apply {
            orientation = if (isVertical) LinearLayout.VERTICAL else LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            clipChildren = false
            clipToPadding = false
            if (!isVertical) setPadding(dp(4), 0, dp(4), 0)
        }

        // On Left/Right short vertical car edge, show Pair 1 + compact +N drawer pill so controls never overflow height.
        if (isVertical) {
            val firstEntry = validEntries.first()
            val primaryPill = buildSingleSplitPairPill(
                pair = firstEntry.second,
                pairIndex = firstEntry.first,
                isVertical = true,
                breadthPx = breadthPx,
                iconDp = iconDp,
                isLight = isLight,
                haptic = haptic,
                allowDrag = allowDrag
            )
            if (primaryPill != null) {
                strip.addView(
                    primaryPill,
                    LinearLayout.LayoutParams(breadthPx, LinearLayout.LayoutParams.WRAP_CONTENT)
                )
            }
            if (validEntries.size > 1) {
                val extraPill = buildSplitDrawerTriggerPill(
                    totalCount = validEntries.size,
                    breadthPx = breadthPx,
                    isLight = isLight,
                    haptic = haptic,
                    allowDrag = allowDrag,
                    onOpenDrawer = { showSplitPairDrawerPopup(validEntries.map { it.second }) }
                )
                strip.addView(
                    extraPill,
                    LinearLayout.LayoutParams(breadthPx, dp(22)).apply {
                        if (strip.childCount > 0) topMargin = dp(3)
                    }
                )
            }
        } else {
            validEntries.forEach { (index, pair) ->
                val pill = buildSingleSplitPairPill(
                    pair = pair,
                    pairIndex = index,
                    isVertical = false,
                    breadthPx = breadthPx,
                    iconDp = iconDp,
                    isLight = isLight,
                    haptic = haptic,
                    allowDrag = allowDrag
                ) ?: return@forEach
                val lp = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    breadthPx
                ).apply {
                    if (strip.childCount > 0) marginStart = dp(4)
                }
                strip.addView(pill, lp)
            }
        }
        return when (strip.childCount) {
            0 -> null
            1 -> strip.getChildAt(0).also { strip.removeAllViews() }
            else -> strip
        }
    }

    private fun buildSplitDrawerTriggerPill(
        totalCount: Int,
        breadthPx: Int,
        isLight: Boolean,
        haptic: Boolean,
        allowDrag: Boolean,
        onOpenDrawer: () -> Unit
    ): View {
        val accentViolet = Color.parseColor("#C084FC")
        val normalFill = if (isLight) Color.argb(60, 124, 58, 237) else Color.argb(120, 30, 27, 75)
        val normalStroke = withAlpha(accentViolet, 210)
        val bg = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dp(999).toFloat()
            setColor(normalFill)
            setStroke(dp(1), normalStroke)
        }
        val label = SubtitleTextView(this).apply {
            text = "+${totalCount - 1}"
            setTextColor(Color.WHITE)
            setOutlineWidthDp(1.8f)
            typeface = Typeface.create("sans-serif", Typeface.BOLD)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
            gravity = Gravity.CENTER
            includeFontPadding = false
        }
        val pill = FrameLayout(this).apply {
            background = bg
            contentDescription = getString(R.string.nav_split_pair)
            addView(
                label,
                FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT,
                    FrameLayout.LayoutParams.MATCH_PARENT
                )
            )
            layoutParams = LinearLayout.LayoutParams(breadthPx, dp(22))
        }
        attachInteractiveTouch(
            targetView = pill,
            pressBg = bg,
            highlightFillColor = withAlpha(accentViolet, 165),
            highlightStrokeColor = withAlpha(accentViolet, 255),
            restoreFillColor = normalFill,
            restoreStrokeColor = normalStroke,
            allowDrag = allowDrag,
            haptic = haptic,
            onClick = onOpenDrawer,
            onLongClick = { openHostSettingsApp() },
            onSwipeOutward = { tuckToSlimHandle() }
        )
        return pill
    }

    private fun dismissSplitPairDrawer() {
        splitDrawerOverlay?.let { existing ->
            runCatching { windowManager.removeViewImmediate(existing) }
        }
        splitDrawerOverlay = null
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun showSplitPairDrawerPopup(pairs: List<SplitAppPair>) {
        if (pairs.isEmpty()) return
        if (splitDrawerOverlay != null) {
            dismissSplitPairDrawer()
            return
        }
        val isLight = currentSettings.themeMode == NavThemeMode.LIGHT_DAY
        val accentViolet = Color.parseColor("#C084FC")
        val cardBg = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dp(18).toFloat()
            setColor(if (isLight) Color.argb(242, 248, 250, 252) else Color.argb(242, 24, 24, 28))
            setStroke(dp(1), withAlpha(accentViolet, 175))
        }
        val titleColor = if (isLight) Color.parseColor("#111827") else Color.WHITE
        val subtitleColor = if (isLight) Color.parseColor("#4B5563") else Color.parseColor("#CBD5E1")

        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = cardBg
            setPadding(dp(12), dp(10), dp(12), dp(10))
        }

        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val titleTv = TextView(this).apply {
            text = getString(R.string.split_drawer_title, pairs.size)
            setTextColor(titleColor)
            typeface = Typeface.DEFAULT_BOLD
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f)
        }
        val closeBtn = TextView(this).apply {
            text = "✕"
            setTextColor(subtitleColor)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            setPadding(dp(10), dp(2), dp(4), dp(2))
            setOnClickListener { dismissSplitPairDrawer() }
        }
        header.addView(titleTv, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        header.addView(closeBtn)
        card.addView(
            header,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = dp(6) }
        )

        pairs.forEachIndexed { idx, pair ->
            val pkgA = pair.primaryPkg ?: return@forEachIndexed
            val pkgB = pair.secondaryPkg ?: return@forEachIndexed
            val iconA = runCatching { packageManager.getApplicationIcon(pkgA) }.getOrNull() ?: return@forEachIndexed
            val iconB = runCatching { packageManager.getApplicationIcon(pkgB) }.getOrNull() ?: return@forEachIndexed
            val labelA = runCatching {
                packageManager.getApplicationLabel(packageManager.getApplicationInfo(pkgA, 0)).toString()
            }.getOrDefault(pkgA)
            val labelB = runCatching {
                packageManager.getApplicationLabel(packageManager.getApplicationInfo(pkgB, 0)).toString()
            }.getOrDefault(pkgB)

            val rowBg = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(12).toFloat()
                setColor(if (isLight) Color.argb(18, 15, 23, 42) else Color.argb(28, 255, 255, 255))
            }
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                background = rowBg
                setPadding(dp(8), dp(7), dp(10), dp(7))
                setOnClickListener {
                    dismissSplitPairDrawer()
                    launchSplitPair(idx)
                }
            }
            val ivA = buildCircularAppIconView(iconA, dp(24), isLight)
            val ivB = buildCircularAppIconView(iconB, dp(24), isLight)
            val sep = TextView(this).apply {
                text = "+"
                setTextColor(accentViolet)
                typeface = Typeface.DEFAULT_BOLD
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
                setPadding(dp(4), 0, dp(4), 0)
            }
            val textTv = TextView(this).apply {
                text = "$labelA + $labelB"
                setTextColor(titleColor)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
                maxLines = 1
                ellipsize = android.text.TextUtils.TruncateAt.END
            }
            row.addView(ivA, LinearLayout.LayoutParams(dp(24), dp(24)))
            row.addView(sep)
            row.addView(ivB, LinearLayout.LayoutParams(dp(24), dp(24)))
            row.addView(
                textTv,
                LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                    marginStart = dp(8)
                }
            )
            card.addView(
                row,
                LinearLayout.LayoutParams(dp(240), LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                    if (idx > 0) topMargin = dp(5)
                }
            )
        }

        card.setOnTouchListener { _, event ->
            if (event.action == MotionEvent.ACTION_OUTSIDE) {
                dismissSplitPairDrawer()
                true
            } else false
        }

        val drawerGravity = when (currentSettings.dockEdge) {
            NavDockEdge.RIGHT -> Gravity.END or Gravity.CENTER_VERTICAL
            NavDockEdge.LEFT -> Gravity.START or Gravity.CENTER_VERTICAL
            else -> Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
        }
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = drawerGravity
            if (currentSettings.isVerticalBar()) {
                x = dp(currentSettings.barThicknessDp + 8)
            } else {
                y = dp(currentSettings.barThicknessDp + 10)
            }
        }
        runCatching {
            windowManager.addView(card, params)
            splitDrawerOverlay = card
        }
    }

    /**
     * Frameless 50/50 overlapping dual app icon shortcut (no pill capsule, border, or divider)
     * so split-screen pairs shrink cleanly down to 20dp flush along the bottom edge.
     */
    private fun buildSingleSplitPairPill(
        pair: SplitAppPair,
        pairIndex: Int,
        isVertical: Boolean,
        breadthPx: Int,
        iconDp: Int,
        isLight: Boolean,
        haptic: Boolean,
        allowDrag: Boolean
    ): View? {
        val pkgA = pair.primaryPkg ?: return null
        val pkgB = pair.secondaryPkg ?: return null
        val iconA = runCatching { packageManager.getApplicationIcon(pkgA) }.getOrNull() ?: return null
        val iconB = runCatching { packageManager.getApplicationIcon(pkgB) }.getOrNull() ?: return null

        val accentViolet = Color.parseColor("#C084FC")
        val pressBg = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dp(6).toFloat()
            setColor(Color.TRANSPARENT)
        }
        val iconPx = dp(iconDp)
        val overlapStep = (iconPx * 0.50f).roundToInt()
        val totalW = if (isVertical) iconPx else iconPx + overlapStep
        val totalH = if (isVertical) iconPx + overlapStep else iconPx

        val duoHolder = FrameLayout(this).apply {
            background = pressBg
            clipChildren = false
            clipToPadding = false
            contentDescription = getString(R.string.nav_split_pair)
        }

        val ivA = buildOverlapSquareIconView(iconA, iconPx, hasFrontRim = false, isLight = isLight)
        val ivB = buildOverlapSquareIconView(iconB, iconPx, hasFrontRim = true, isLight = isLight)
        val plusBadgeSize = dp(13)
        val plusBadge = TextView(this).apply {
            text = "+"
            setTextColor(Color.WHITE)
            typeface = Typeface.DEFAULT_BOLD
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 9f)
            includeFontPadding = false
            gravity = Gravity.CENTER
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.parseColor("#9333EA"))
                setStroke(dp(1), Color.argb(235, 0, 0, 0))
            }
            alpha = 0f
            scaleX = 0.4f
            scaleY = 0.4f
            elevation = dp(4).toFloat()
        }

        duoHolder.addView(
            ivA,
            FrameLayout.LayoutParams(iconPx, iconPx, Gravity.START or Gravity.CENTER_VERTICAL).apply {
                if (isVertical) {
                    gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
                }
            }
        )
        duoHolder.addView(
            ivB,
            FrameLayout.LayoutParams(iconPx, iconPx, Gravity.START or Gravity.CENTER_VERTICAL).apply {
                if (isVertical) {
                    gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
                    topMargin = overlapStep
                } else {
                    marginStart = overlapStep
                }
            }
        )
        duoHolder.addView(
            plusBadge,
            FrameLayout.LayoutParams(plusBadgeSize, plusBadgeSize, Gravity.CENTER)
        )

        duoHolder.layoutParams = LinearLayout.LayoutParams(
            if (isVertical) breadthPx else totalW,
            if (isVertical) totalH else breadthPx
        )

        val fanShiftPx = dp(6).toFloat()
        duoHolder.tag = DockBounceTag(
            onPressExpand = {
                ivA.animate().cancel()
                ivB.animate().cancel()
                plusBadge.animate().cancel()
                if (isVertical) {
                    ivA.animate().translationY(-fanShiftPx).rotation(-6f).scaleX(1.06f).scaleY(1.06f)
                        .setInterpolator(dockSpringInterpolator).setDuration(180L).start()
                    ivB.animate().translationY(fanShiftPx).rotation(6f).scaleX(1.06f).scaleY(1.06f)
                        .setInterpolator(dockSpringInterpolator).setDuration(180L).start()
                } else {
                    ivA.animate().translationX(-fanShiftPx).rotation(-6f).scaleX(1.06f).scaleY(1.06f)
                        .setInterpolator(dockSpringInterpolator).setDuration(180L).start()
                    ivB.animate().translationX(fanShiftPx).rotation(6f).scaleX(1.06f).scaleY(1.06f)
                        .setInterpolator(dockSpringInterpolator).setDuration(180L).start()
                }
                plusBadge.animate().alpha(1f).scaleX(1f).scaleY(1f)
                    .setInterpolator(dockSpringInterpolator).setDuration(180L).start()
            },
            onReleaseCollapse = {
                ivA.animate().translationX(0f).translationY(0f).rotation(0f).scaleX(1f).scaleY(1f)
                    .setInterpolator(dockSpringInterpolator).setDuration(200L).start()
                ivB.animate().translationX(0f).translationY(0f).rotation(0f).scaleX(1f).scaleY(1f)
                    .setInterpolator(dockSpringInterpolator).setDuration(200L).start()
                plusBadge.animate().alpha(0f).scaleX(0.4f).scaleY(0.4f).setDuration(140L).start()
            }
        )

        attachInteractiveTouch(
            targetView = duoHolder,
            pressBg = pressBg,
            highlightFillColor = withAlpha(accentViolet, 90),
            highlightStrokeColor = withAlpha(accentViolet, 210),
            allowDrag = allowDrag,
            haptic = haptic,
            clickDelayMs = if (currentSettings.dockBounceEnabled) 120L else 0L,
            onClick = { launchSplitPair(pairIndex) },
            onLongClick = { openHostSettingsApp() },
            onSwipeOutward = { tuckToSlimHandle() }
        )
        return duoHolder
    }

    private fun buildOverlapSquareIconView(
        drawable: Drawable,
        sizePx: Int,
        hasFrontRim: Boolean,
        isLight: Boolean
    ): FrameLayout {
        val cornerPx = (sizePx * 0.24f).coerceAtLeast(dp(4).toFloat())
        val rimColor = when {
            hasFrontRim -> Color.argb(235, 0, 0, 0)
            isLight -> Color.argb(80, 17, 24, 39)
            else -> Color.argb(175, 0, 0, 0)
        }
        val frame = FrameLayout(this).apply {
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = cornerPx
                setColor(Color.argb(40, 15, 23, 42))
                setStroke(if (hasFrontRim) dp(1) else dp(1), rimColor)
            }
            if (hasFrontRim) {
                elevation = dp(2).toFloat()
            }
        }
        val innerPad = if (hasFrontRim) dp(1) else 0
        val iv = ImageView(this).apply {
            setImageDrawable(drawable)
            scaleType = ImageView.ScaleType.CENTER_CROP
            clipToOutline = true
            outlineProvider = object : ViewOutlineProvider() {
                override fun getOutline(view: View, outline: Outline) {
                    outline.setRoundRect(0, 0, view.width, view.height, cornerPx)
                }
            }
        }
        val innerSize = (sizePx - innerPad * 2).coerceAtLeast(dp(12))
        frame.addView(iv, FrameLayout.LayoutParams(innerSize, innerSize, Gravity.CENTER))
        return frame
    }

    private fun buildClockWidget(
        flipIntervalMs: Long,
        textColor: Int,
        haptic: Boolean,
        allowDrag: Boolean
    ): View {
        val accent = Color.parseColor("#94A3B8")
        val pressBg = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dp(12).toFloat()
            setColor(Color.TRANSPARENT)
        }
        val wrapper = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.END
            clipChildren = false
            clipToPadding = false
            background = pressBg
            setPadding(dp(4), 0, dp(4), 0)
            contentDescription = getString(R.string.nav_clock)
        }

        // Tier 1: Auto-fitting movie-subtitle white bold uppercase Road/Locality or Holiday emblem row
        val tierTopRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            clipChildren = false
            clipToPadding = false
            visibility = View.GONE
        }
        val leftEmblem = FestiveEmblemView(this)
        val tierText = SubtitleTextView(this).apply {
            setTextColor(Color.WHITE)
            setOutlineWidthDp(2.2f)
            typeface = Typeface.create("sans-serif-black", Typeface.BOLD)
            includeFontPadding = true
            maxLines = 1
            gravity = Gravity.CENTER
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f)
        }
        val rightEmblem = FestiveEmblemView(this)

        val emblemSizePx = dp(14)
        tierTopRow.addView(
            leftEmblem,
            LinearLayout.LayoutParams(emblemSizePx, emblemSizePx).apply {
                marginEnd = dp(3)
            }
        )
        tierTopRow.addView(
            tierText,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        )
        tierTopRow.addView(
            rightEmblem,
            LinearLayout.LayoutParams(emblemSizePx, emblemSizePx).apply {
                marginStart = dp(3)
            }
        )

        // Tier 2: Permanently FIXED extra-heavy Black 900 digital blinking clock (never shrinks when nav bar is lowered)
        val clockBlackTypeface = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            Typeface.create(Typeface.create("sans-serif-black", Typeface.BOLD), 900, false)
        } else {
            Typeface.create("sans-serif-black", Typeface.BOLD)
        }
        val targetClockSp = FIXED_CLOCK_SP
        val targetDateSp = FIXED_CLOCK_SP

        val bottomRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            clipChildren = false
            clipToPadding = false
        }
        val timeText = SubtitleTextView(this).apply {
            setTextColor(textColor)
            setOutlineWidthDp(3.0f)
            typeface = clockBlackTypeface
            paint.isFakeBoldText = true
            fontFeatureSettings = "tnum"
            includeFontPadding = false
            maxLines = 1
            gravity = Gravity.CENTER
            setTextSize(TypedValue.COMPLEX_UNIT_SP, targetClockSp)
        }
        val dateText = SubtitleTextView(this).apply {
            setOutlineWidthDp(3.0f)
            typeface = clockBlackTypeface
            paint.isFakeBoldText = true
            fontFeatureSettings = "tnum"
            includeFontPadding = false
            maxLines = 1
            gravity = Gravity.CENTER
            setTextSize(TypedValue.COMPLEX_UNIT_SP, targetDateSp)
        }

        bottomRow.addView(
            timeText,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        )
        bottomRow.addView(
            dateText,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                marginStart = dp(2)
            }
        )

        wrapper.addView(
            tierTopRow,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = 0
            }
        )
        wrapper.addView(
            bottomRow,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        )

        activeClockTimeView = timeText
        activeClockDateView = dateText
        activeClockBottomRow = bottomRow
        activeTierTopRow = tierTopRow
        activeLeftEmblemView = leftEmblem
        activeRightEmblemView = rightEmblem
        activeTierTextView = tierText

        refreshActiveClockBlock(animateTopSwap = false)

        stopClockTimers()
        val colonTask = object : Runnable {
            override fun run() {
                if (activeClockTimeView == null) return
                colonVisible = !colonVisible
                val displayNow = resolveDisplayNowMs()
                val minuteBucket = displayNow / 60_000L
                if (minuteBucket != lastDisplayedMinuteBucket) {
                    refreshActiveClockBlock(animateTopSwap = false)
                } else {
                    updateClockTimeColonOnly(displayNow)
                }
                mainHandler.postDelayed(this, 500L)
            }
        }
        activeColonBlinkRunnable = colonTask
        mainHandler.postDelayed(colonTask, 500L)

        val flipTask = object : Runnable {
            override fun run() {
                if (activeTierTopRow == null) return
                // Road name moved to voice announcements in v28; top banner stays clean for Holidays only.
                mainHandler.postDelayed(this, flipIntervalMs)
            }
        }
        activeClockFlipRunnable = flipTask
        mainHandler.postDelayed(flipTask, flipIntervalMs)

        attachInteractiveTouch(
            targetView = wrapper,
            pressBg = pressBg,
            highlightFillColor = withAlpha(accent, 75),
            highlightStrokeColor = withAlpha(accent, 180),
            allowDrag = allowDrag,
            haptic = haptic,
            onClick = {
                scheduleAutoPeekIfNeeded()
                openHostSettingsApp()
            },
            onLongClick = { speakCurrentTimeNow() },
            onSwipeOutward = null,
            targetWindowProvider = { clockOverlayView },
            targetParamsProvider = { clockLayoutParams },
            onDragFinished = { fx, fy ->
                serviceScope.launch {
                    prefsStore.update { it.copy(clockFloatingX = fx, clockFloatingY = fy) }
                }
            }
        )
        return wrapper
    }

    private fun resolveDisplayNowMs(): Long {
        val sysNow = System.currentTimeMillis()
        return if (currentSettings.autoSyncClock) {
            AccurateClockSync.resolveNowMs(NavServiceState.getTimeAnchor(), SystemClock.elapsedRealtime(), sysNow)
        } else {
            sysNow
        }
    }

    private fun resolveDisplayTimeZone(): TimeZone =
        ClockCyclePolicy.resolveTimeZone(
            mode = currentSettings.clockTimeZoneMode,
            countryCode = NavServiceState.getDetectedCountryCode(),
            isVietnameseLocale = Locale.getDefault().language == "vi"
        )

    fun syncClockAsync(force: Boolean) {
        if (!currentSettings.autoSyncClock) return
        val elapsedNow = SystemClock.elapsedRealtime()
        val currentAnchor = NavServiceState.getTimeAnchor()
        val ageMs = elapsedNow - lastClockSyncElapsedMs
        val needsResync = force ||
            currentAnchor == null ||
            currentAnchor.source == "GPS" ||
            ageMs >= 6 * 3_600_000L
        if (!needsResync || isClockSyncing) return

        isClockSyncing = true
        lastClockSyncElapsedMs = elapsedNow
        serviceScope.launch(Dispatchers.IO) {
            val anchor = AccurateClockSync.syncBestEffort { SystemClock.elapsedRealtime() }
            isClockSyncing = false
            if (anchor != null) {
                NavServiceState.setTimeAnchor(anchor)
                withContext(Dispatchers.Main.immediate) {
                    refreshActiveClockBlock(animateTopSwap = false)
                }
            }
        }
    }

    private fun refreshActiveClockBlock(animateTopSwap: Boolean) {
        val timeView = activeClockTimeView ?: return
        val dateView = activeClockDateView ?: return
        val nowMs = resolveDisplayNowMs()
        val tz = resolveDisplayTimeZone()
        val isEnglish = Locale.getDefault().language == "en"
        lastDisplayedMinuteBucket = nowMs / 60_000L

        updateClockTimeColonOnly(nowMs)
        dateView.text = ClockCyclePolicy.formatWeekdayDate(nowMs, isEnglish, tz)
        val dayCategory = ClockCyclePolicy.weekdayColorCategory(nowMs, tz)
        dateView.setTextColor(ClockCyclePolicy.weekdayColorHex(dayCategory))

        val tierTop = activeTierTopRow ?: return
        val tierText = activeTierTextView ?: return
        val leftEmblem = activeLeftEmblemView ?: return
        val rightEmblem = activeRightEmblemView ?: return
        val bottomRow = activeClockBottomRow ?: return

        val holiday = HolidayCalendarPolicy.todayHoliday(nowMs)
        // v28: Road names are spoken by TTS on road change / 60-min repeat rather than shown beside the clock
        val state = ClockCyclePolicy.resolveTopBanner(
            mode = if (currentSettings.topBannerMode == TopBannerMode.ROAD_ONLY) TopBannerMode.OFF else currentSettings.topBannerMode,
            roadName = null,
            holiday = holiday,
            preferHolidayPhase = true,
            roadRecentlyChanged = false,
            isEnglish = isEnglish
        )

        if (state.type == TopBannerSlotType.NONE) {
            tierTop.visibility = View.GONE
            return
        }

        val applyTop = {
            tierTop.visibility = View.VISIBLE
            tierText.text = state.text

            if (state.showGpsDot) {
                leftEmblem.visibility = View.VISIBLE
                leftEmblem.showGpsDot = true
                leftEmblem.emblem = HolidayEmblem.NONE
                (leftEmblem.layoutParams as? LinearLayout.LayoutParams)?.apply {
                    width = dp(8)
                    height = dp(8)
                    marginEnd = dp(4)
                }
            } else if (state.leftEmblem != HolidayEmblem.NONE) {
                leftEmblem.visibility = View.VISIBLE
                leftEmblem.showGpsDot = false
                leftEmblem.emblem = state.leftEmblem
                (leftEmblem.layoutParams as? LinearLayout.LayoutParams)?.apply {
                    width = dp(14)
                    height = dp(14)
                    marginEnd = dp(4)
                }
            } else {
                leftEmblem.visibility = View.GONE
            }

            if (state.rightEmblem != HolidayEmblem.NONE) {
                rightEmblem.visibility = View.VISIBLE
                rightEmblem.showGpsDot = false
                rightEmblem.emblem = state.rightEmblem
                (rightEmblem.layoutParams as? LinearLayout.LayoutParams)?.apply {
                    width = dp(14)
                    height = dp(14)
                    marginStart = dp(4)
                }
            } else {
                rightEmblem.visibility = View.GONE
            }

            bottomRow.post { autoFitTopBannerWidth() }
        }

        if (animateTopSwap && tierTop.visibility == View.VISIBLE) {
            tierTop.animate().alpha(0f).setDuration(160L).withEndAction {
                applyTop()
                tierTop.animate().alpha(1f).setDuration(200L).start()
            }.start()
        } else {
            tierTop.alpha = 1f
            applyTop()
        }
    }

    private fun autoFitTopBannerWidth() {
        val bottomRow = activeClockBottomRow ?: return
        val tierTop = activeTierTopRow ?: return
        val tierText = activeTierTextView ?: return
        val leftEmblem = activeLeftEmblemView ?: return
        val rightEmblem = activeRightEmblemView ?: return
        if (tierTop.visibility != View.VISIBLE) return

        val targetWidth = bottomRow.width
        if (targetWidth <= 0) return

        (tierTop.layoutParams as? LinearLayout.LayoutParams)?.let { lp ->
            if (lp.width != targetWidth) {
                lp.width = targetWidth
                tierTop.layoutParams = lp
            }
        }

        var reservedPx = 0
        if (leftEmblem.visibility == View.VISIBLE) {
            reservedPx += (leftEmblem.layoutParams?.width ?: dp(14)) + dp(5)
        }
        if (rightEmblem.visibility == View.VISIBLE) {
            reservedPx += (rightEmblem.layoutParams?.width ?: dp(14)) + dp(5)
        }
        val availableTextPx = (targetWidth - reservedPx - tierText.paddingLeft - tierText.paddingRight).coerceAtLeast(dp(60))

        tierText.textScaleX = 1f
        var sizeSp = 11.5f
        tierText.setTextSize(TypedValue.COMPLEX_UNIT_SP, sizeSp)
        var measured = tierText.paint.measureText(tierText.text.toString()) + dp(2)
        while (measured > availableTextPx && sizeSp > 8.5f) {
            sizeSp -= 0.5f
            tierText.setTextSize(TypedValue.COMPLEX_UNIT_SP, sizeSp)
            measured = tierText.paint.measureText(tierText.text.toString()) + dp(2)
        }
        if (measured > availableTextPx && measured > 0f) {
            tierText.textScaleX = (availableTextPx / measured).coerceIn(0.70f, 1f)
        }
    }

    private fun updateClockTimeColonOnly(nowMs: Long = resolveDisplayNowMs()) {
        val timeView = activeClockTimeView ?: return
        val tz = resolveDisplayTimeZone()
        val formatted = ClockCyclePolicy.formatDigitalTime(
            nowMs = nowMs,
            use24Hour = currentSettings.use24HourFormat,
            timeZone = tz
        )
        val colonIdx = formatted.indexOf(':')
        if (colonIdx < 0 || colonVisible) {
            timeView.text = formatted
        } else {
            val span = SpannableString(formatted)
            span.setSpan(
                InvisibleColonSpan,
                colonIdx,
                colonIdx + 1,
                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
            )
            timeView.text = span
        }
    }

    private object InvisibleColonSpan : ReplacementSpan() {
        override fun getSize(
            paint: Paint,
            text: CharSequence?,
            start: Int,
            end: Int,
            fm: Paint.FontMetricsInt?
        ): Int = paint.measureText(text, start, end).roundToInt()

        override fun draw(
            canvas: Canvas,
            text: CharSequence?,
            start: Int,
            end: Int,
            x: Float,
            top: Int,
            y: Int,
            bottom: Int,
            paint: Paint
        ) = Unit
    }

    private fun buildCircularAppIconView(
        drawable: Drawable,
        sizePx: Int,
        isLight: Boolean
    ): FrameLayout {
        val ringColor = if (isLight) Color.argb(46, 17, 24, 39) else Color.argb(72, 255, 255, 255)
        val frame = FrameLayout(this).apply {
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.argb(40, 15, 23, 42))
                setStroke(dp(1), ringColor)
            }
        }
        val innerPad = dp(1)
        val iv = ImageView(this).apply {
            setImageDrawable(drawable)
            scaleType = ImageView.ScaleType.CENTER_CROP
            clipToOutline = true
            outlineProvider = object : ViewOutlineProvider() {
                override fun getOutline(view: View, outline: Outline) {
                    outline.setOval(0, 0, view.width, view.height)
                }
            }
        }
        val innerSize = (sizePx - innerPad * 2).coerceAtLeast(dp(12))
        frame.addView(iv, FrameLayout.LayoutParams(innerSize, innerSize, Gravity.CENTER))
        return frame
    }

    private fun buildQuickAppsStrip(
        packages: List<String>,
        isVertical: Boolean,
        breadthPx: Int,
        iconDp: Int,
        isLight: Boolean,
        haptic: Boolean,
        allowDrag: Boolean
    ): LinearLayout? {
        if (packages.isEmpty()) return null
        val strip = LinearLayout(this).apply {
            orientation = if (isVertical) LinearLayout.VERTICAL else LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            clipChildren = false
            clipToPadding = false
            if (!isVertical) setPadding(dp(4), 0, dp(4), 0)
        }
        val tileSize = dp((iconDp + if (isVertical) 5 else 8).coerceAtLeast(if (isVertical) 28 else 34))
        val iconPx = dp(iconDp)
        val appAccent = Color.parseColor("#38BDF8")

        packages.forEachIndexed { idx, pkg ->
            val drawable: Drawable? = runCatching { packageManager.getApplicationIcon(pkg) }.getOrNull()
            if (drawable == null) return@forEachIndexed
            val label = runCatching {
                val appInfo = packageManager.getApplicationInfo(pkg, 0)
                packageManager.getApplicationLabel(appInfo).toString()
            }.getOrDefault(pkg)

            val holder = FrameLayout(this).apply {
                contentDescription = label
                clipChildren = false
                clipToPadding = false
                tag = DockBounceTag()
            }
            val pressBg = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.TRANSPARENT)
            }
            holder.background = pressBg

            val circularIcon = buildCircularAppIconView(drawable, iconPx, isLight)
            holder.addView(
                circularIcon,
                FrameLayout.LayoutParams(iconPx, iconPx, Gravity.CENTER)
            )
            attachInteractiveTouch(
                targetView = holder,
                pressBg = pressBg,
                highlightFillColor = withAlpha(appAccent, 78),
                highlightStrokeColor = withAlpha(appAccent, 195),
                allowDrag = allowDrag,
                haptic = haptic,
                onClick = { launchQuickApp(pkg) },
                onLongClick = { openHostSettingsApp() },
                onSwipeOutward = { tuckToSlimHandle() }
            )

            val lp = LinearLayout.LayoutParams(
                if (isVertical) breadthPx else tileSize,
                if (isVertical) tileSize else breadthPx
            ).apply {
                if (idx > 0) {
                    if (isVertical) topMargin = dp(2) else marginStart = dp(4)
                }
            }
            strip.addView(holder, lp)
        }
        return if (strip.childCount > 0) strip else null
    }

    private fun buildCollapseButton(
        iconColor: Int,
        useShadow: Boolean,
        allowDrag: Boolean,
        haptic: Boolean
    ): View {
        val pressBg = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(Color.TRANSPARENT)
        }
        val collapseBtn = FrameLayout(this).apply {
            contentDescription = getString(R.string.cd_collapse_bar)
            background = pressBg
            clipChildren = false
            clipToPadding = false
            tag = DockBounceTag()
        }
        val collapseGlyph = NavGlyphView(this).apply {
            glyph = NavGlyphView.Glyph.COLLAPSE
            this.iconColor = iconColor
            this.enableDropShadow = useShadow
            glyphSizePx = dp(16).toFloat()
        }
        collapseBtn.addView(
            collapseGlyph,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        )
        val accent = Color.parseColor("#94A3B8")
        attachInteractiveTouch(
            targetView = collapseBtn,
            pressBg = pressBg,
            highlightFillColor = withAlpha(accent, 78),
            highlightStrokeColor = withAlpha(accent, 170),
            allowDrag = allowDrag,
            haptic = haptic,
            onClick = {
                if (currentSettings.dockEdge == NavDockEdge.FLOATING) {
                    serviceScope.launch { prefsStore.update { it.copy(isCollapsed = true) } }
                } else {
                    tuckToSlimHandle()
                }
            },
            onLongClick = { openHostSettingsApp() },
            onSwipeOutward = { tuckToSlimHandle() }
        )
        return collapseBtn
    }

    private fun buildNavButton(
        action: NavAction,
        iconPack: NavIconPack,
        iconColor: Int,
        accentColor: Int,
        iconSizePx: Float,
        useShadow: Boolean,
        allowDrag: Boolean,
        haptic: Boolean
    ): View {
        val holder = FrameLayout(this).apply {
            clipChildren = false
            clipToPadding = false
            tag = DockBounceTag()
            contentDescription = when (action) {
                NavAction.ALL_APPS -> getString(R.string.nav_all_apps)
                NavAction.BACK -> getString(R.string.nav_back)
                NavAction.HOME -> getString(R.string.nav_home)
                NavAction.SPLIT_SCREEN -> getString(R.string.nav_split_screen)
                NavAction.RECENTS -> getString(R.string.nav_recents)
            }
        }
        val pressBg = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dp(14).toFloat()
            setColor(Color.TRANSPARENT)
        }
        holder.background = pressBg

        val glyphView = NavGlyphView(this).apply {
            glyph = NavGlyphView.glyphFor(action)
            this.iconPack = iconPack
            this.iconColor = iconColor
            this.enableDropShadow = useShadow
            this.glyphSizePx = iconSizePx
        }
        holder.addView(
            glyphView,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        )

        attachInteractiveTouch(
            targetView = holder,
            pressBg = pressBg,
            highlightFillColor = withAlpha(accentColor, 95),
            highlightStrokeColor = withAlpha(accentColor, 220),
            allowDrag = allowDrag,
            haptic = haptic,
            onClick = { executeNavAction(action) },
            onLongClick = {
                when (action) {
                    NavAction.ALL_APPS -> openHostSettingsApp()
                    NavAction.BACK -> temporarilyHideBar()
                    NavAction.HOME -> executeHomeLongPress()
                    NavAction.SPLIT_SCREEN -> if (currentSettings.splitPairEnabled) {
                        val validPairs = displaySplitPairs.filter { it.isComplete }
                        if (currentSettings.isVerticalBar() && validPairs.size > 1) {
                            showSplitPairDrawerPopup(validPairs)
                        } else {
                            launchSplitPair(0)
                        }
                    } else {
                        executeNavAction(NavAction.RECENTS)
                    }
                    NavAction.RECENTS -> executeNavAction(NavAction.SPLIT_SCREEN)
                }
            },
            onSwipeOutward = { tuckToSlimHandle() }
        )
        return holder
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun attachInteractiveTouch(
        targetView: View,
        pressBg: GradientDrawable? = null,
        highlightFillColor: Int = Color.TRANSPARENT,
        highlightStrokeColor: Int = Color.TRANSPARENT,
        restoreFillColor: Int = Color.TRANSPARENT,
        restoreStrokeColor: Int = Color.TRANSPARENT,
        allowDrag: Boolean,
        haptic: Boolean,
        clickDelayMs: Long = 0L,
        onClick: () -> Unit,
        onLongClick: () -> Unit,
        onSwipeInward: (() -> Unit)? = null,
        onSwipeOutward: (() -> Unit)? = null,
        targetWindowProvider: (() -> View?)? = null,
        targetParamsProvider: (() -> WindowManager.LayoutParams?)? = null,
        onDragFinished: ((Int, Int) -> Unit)? = null
    ) {
        val touchSlop = ViewConfiguration.get(this).scaledTouchSlop
        val swipeThreshold = dp(24).toFloat()
        val longPressTimeout = ViewConfiguration.getLongPressTimeout().toLong().coerceAtLeast(480L)

        var downRawX = 0f
        var downRawY = 0f
        var startWinX = 0
        var startWinY = 0
        var dragging = false
        var swiped = false
        var longPressed = false

        val clearHighlight = Runnable {
            pressBg?.setColor(restoreFillColor)
            if (restoreStrokeColor != Color.TRANSPARENT) {
                pressBg?.setStroke(dp(1), restoreStrokeColor)
            } else {
                pressBg?.setStroke(0, Color.TRANSPARENT)
            }
        }

        val longPressRunnable = Runnable {
            if (!dragging && !swiped) {
                longPressed = true
                if (haptic) targetView.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                onLongClick()
            }
        }

        targetView.setOnTouchListener { v, event ->
            val activeDockMeta = (v.tag as? DockBounceTag)?.takeIf {
                currentSettings.dockBounceEnabled && !allowDrag
            }

            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    mainHandler.removeCallbacks(autoPeekRunnable)
                    dockCollapseRunnable?.let { mainHandler.removeCallbacks(it) }
                    dockCollapseRunnable = null
                    v.removeCallbacks(clearHighlight)
                    downRawX = event.rawX
                    downRawY = event.rawY
                    val activeParams = targetParamsProvider?.invoke() ?: layoutParams
                    startWinX = activeParams?.x ?: currentSettings.floatingX
                    startWinY = activeParams?.y ?: currentSettings.floatingY
                    dragging = false
                    swiped = false
                    longPressed = false
                    if (activeDockMeta != null) {
                        setBounceWindowHeadroom(activeDockMeta.targetWindowIsSecondary, expanded = true)
                        animateDockWave(v, activeDockMeta, active = true)
                    } else {
                        v.animate()
                            .scaleX(0.84f)
                            .scaleY(0.84f)
                            .setInterpolator(null)
                            .setDuration(65)
                            .start()
                    }
                    pressBg?.setColor(highlightFillColor)
                    if (highlightStrokeColor != Color.TRANSPARENT) {
                        pressBg?.setStroke(dp(1), highlightStrokeColor)
                    }
                    mainHandler.postDelayed(longPressRunnable, longPressTimeout)
                    true
                }

                MotionEvent.ACTION_MOVE -> {
                    val dx = event.rawX - downRawX
                    val dy = event.rawY - downRawY
                    if (!dragging && !swiped && (abs(dx) > touchSlop || abs(dy) > touchSlop)) {
                        mainHandler.removeCallbacks(longPressRunnable)
                        if (allowDrag) {
                            dragging = true
                            v.animate().scaleX(1f).scaleY(1f).setDuration(70).start()
                            clearHighlight.run()
                        } else if (isInwardSwipe(dx, dy, swipeThreshold) && onSwipeInward != null) {
                            swiped = true
                            if (activeDockMeta != null) {
                                animateDockWave(v, activeDockMeta, active = false)
                                scheduleBounceHeadroomRestore(activeDockMeta.targetWindowIsSecondary, 180L)
                            }
                            if (haptic) v.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                            onSwipeInward.invoke()
                        } else if (isOutwardSwipe(dx, dy, swipeThreshold) && onSwipeOutward != null) {
                            swiped = true
                            if (activeDockMeta != null) {
                                animateDockWave(v, activeDockMeta, active = false)
                                scheduleBounceHeadroomRestore(activeDockMeta.targetWindowIsSecondary, 180L)
                            }
                            if (haptic) v.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                            onSwipeOutward.invoke()
                        }
                    }
                    if (dragging && allowDrag) {
                        val lp = targetParamsProvider?.invoke() ?: layoutParams
                        val root = targetWindowProvider?.invoke() ?: overlayView
                        if (lp != null && root != null) {
                            lp.x = (startWinX + dx.roundToInt()).coerceAtLeast(0)
                            lp.y = (startWinY + dy.roundToInt()).coerceAtLeast(0)
                            runCatching { windowManager.updateViewLayout(root, lp) }
                        }
                    }
                    true
                }

                MotionEvent.ACTION_UP -> {
                    mainHandler.removeCallbacks(longPressRunnable)
                    v.postDelayed(clearHighlight, if (activeDockMeta != null) 220L else 150L)
                    if (activeDockMeta != null) {
                        // Hold pop peak briefly so quick taps still show the MacBook Dock spring & 50/50 spread cleanly
                        val collapse = Runnable {
                            dockCollapseRunnable = null
                            animateDockWave(v, activeDockMeta, active = false)
                        }
                        dockCollapseRunnable = collapse
                        mainHandler.postDelayed(collapse, 150L)
                        scheduleBounceHeadroomRestore(activeDockMeta.targetWindowIsSecondary, 360L)
                    } else {
                        v.animate()
                            .scaleX(1f)
                            .scaleY(1f)
                            .setInterpolator(bounceInterpolator)
                            .setDuration(180)
                            .start()
                    }
                    if (dragging && allowDrag) {
                        val activeParams = targetParamsProvider?.invoke() ?: layoutParams
                        val finalX = activeParams?.x ?: currentSettings.floatingX
                        val finalY = activeParams?.y ?: currentSettings.floatingY
                        if (onDragFinished != null) {
                            onDragFinished(finalX, finalY)
                        } else {
                            serviceScope.launch {
                                prefsStore.update { it.copy(floatingX = finalX, floatingY = finalY) }
                            }
                        }
                    } else if (!longPressed && !swiped) {
                        if (haptic) v.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                        if (clickDelayMs > 0L) {
                            mainHandler.postDelayed({ onClick() }, clickDelayMs)
                        } else {
                            onClick()
                        }
                    }
                    true
                }

                MotionEvent.ACTION_CANCEL -> {
                    mainHandler.removeCallbacks(longPressRunnable)
                    if (activeDockMeta != null) {
                        animateDockWave(v, activeDockMeta, active = false)
                        scheduleBounceHeadroomRestore(activeDockMeta.targetWindowIsSecondary, 200L)
                    } else {
                        v.animate().scaleX(1f).scaleY(1f).setDuration(90).start()
                    }
                    clearHighlight.run()
                    scheduleAutoPeekIfNeeded()
                    true
                }

                else -> false
            }
        }
    }

    private fun animateDockWave(target: View, meta: DockBounceTag, active: Boolean) {
        val isVertical = currentSettings.isVerticalBar()
        val group = meta.group.ifEmpty { listOf(target) }
        val targetIndex = group.indexOf(target)

        group.forEachIndexed { idx, sibling ->
            sibling.animate().cancel()
            val dist = if (targetIndex >= 0) abs(idx - targetIndex) else if (sibling === target) 0 else 99
            if (!active) {
                sibling.translationZ = 0f
                sibling.animate()
                    .scaleX(1f)
                    .scaleY(1f)
                    .translationX(0f)
                    .translationY(0f)
                    .setInterpolator(dockSpringInterpolator)
                    .setDuration(200L)
                    .start()
            } else if (dist == 0) {
                val popScale = if (isVertical) 1.28f else 1.44f
                val liftY = if (isVertical) 0f else -dp(9).toFloat()
                val liftX = when {
                    !isVertical -> 0f
                    currentSettings.dockEdge == NavDockEdge.RIGHT -> -dp(4).toFloat()
                    else -> dp(4).toFloat()
                }
                // Raise visual Z-order with translationZ ONLY — never call bringToFront() inside LinearLayout or child order scrambles!
                sibling.translationZ = dp(12).toFloat()
                sibling.animate()
                    .scaleX(popScale)
                    .scaleY(popScale)
                    .translationX(liftX)
                    .translationY(liftY)
                    .setInterpolator(dockSpringInterpolator)
                    .setDuration(170L)
                    .start()
            } else if (dist == 1) {
                val waveScale = if (isVertical) 1.12f else 1.18f
                val waveY = if (isVertical) 0f else -dp(3).toFloat()
                sibling.translationZ = dp(4).toFloat()
                sibling.animate()
                    .scaleX(waveScale)
                    .scaleY(waveScale)
                    .translationY(waveY)
                    .setInterpolator(dockSpringInterpolator)
                    .setDuration(170L)
                    .start()
            } else {
                sibling.translationZ = 0f
                sibling.animate()
                    .scaleX(1f)
                    .scaleY(1f)
                    .translationX(0f)
                    .translationY(0f)
                    .setDuration(120L)
                    .start()
            }
        }

        if (active) {
            meta.onPressExpand?.invoke()
        } else {
            meta.onReleaseCollapse?.invoke()
        }
    }

    private fun setBounceWindowHeadroom(isSecondaryWindow: Boolean, expanded: Boolean) {
        if (currentSettings.dockEdge != NavDockEdge.BOTTOM || currentSettings.isVerticalBar()) return
        val lp = (if (isSecondaryWindow) secondaryLayoutParams else layoutParams) ?: return
        val root = (if (isSecondaryWindow) secondaryOverlayView else overlayView) ?: return
        if (!root.isAttachedToWindow) return

        windowBounceRestoreRunnable?.let { mainHandler.removeCallbacks(it) }
        windowBounceRestoreRunnable = null

        val baseHeight = dp(currentSettings.barThicknessDp)
        val desiredHeight = if (expanded) baseHeight + dp(26) else baseHeight
        if (lp.height != desiredHeight) {
            lp.height = desiredHeight
            runCatching { windowManager.updateViewLayout(root, lp) }
        }
    }

    private fun scheduleBounceHeadroomRestore(isSecondaryWindow: Boolean, delayMs: Long) {
        windowBounceRestoreRunnable?.let { mainHandler.removeCallbacks(it) }
        val r = Runnable {
            windowBounceRestoreRunnable = null
            setBounceWindowHeadroom(isSecondaryWindow, expanded = false)
        }
        windowBounceRestoreRunnable = r
        mainHandler.postDelayed(r, delayMs)
    }

    private fun actionAccentColor(action: NavAction): Int = when (action) {
        NavAction.ALL_APPS -> Color.parseColor("#38BDF8")
        NavAction.BACK -> Color.parseColor("#FBBF24")
        NavAction.HOME -> Color.parseColor("#34D399")
        NavAction.SPLIT_SCREEN -> Color.parseColor("#C084FC")
        NavAction.RECENTS -> Color.parseColor("#60A5FA")
    }

    private fun resolveActionColor(
        action: NavAction,
        colored: Boolean,
        fallbackColor: Int
    ): Int = if (colored) actionAccentColor(action) else fallbackColor

    private fun withAlpha(color: Int, alpha: Int): Int =
        Color.argb(alpha.coerceIn(0, 255), Color.red(color), Color.green(color), Color.blue(color))

    private fun isInwardSwipe(dx: Float, dy: Float, threshold: Float): Boolean =
        when (currentSettings.dockEdge) {
            NavDockEdge.BOTTOM -> dy < -threshold
            NavDockEdge.LEFT -> dx > threshold
            NavDockEdge.RIGHT -> dx < -threshold
            NavDockEdge.FLOATING -> false
        }

    private fun isOutwardSwipe(dx: Float, dy: Float, threshold: Float): Boolean =
        when (currentSettings.dockEdge) {
            NavDockEdge.BOTTOM -> dy > threshold
            NavDockEdge.LEFT -> dx < -threshold
            NavDockEdge.RIGHT -> dx > threshold
            NavDockEdge.FLOATING -> false
        }

    private fun temporarilyHideBar() {
        tempHidden = true
        removeOverlay()
        Toast.makeText(this, getString(R.string.toast_temp_hidden), Toast.LENGTH_SHORT).show()
        mainHandler.removeCallbacks(restoreBarRunnable)
        mainHandler.postDelayed(restoreBarRunnable, 5_000L)
    }

    private fun openHostSettingsApp() {
        runCatching {
            val intent = Intent(this, MainActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            }
            startActivity(intent)
        }
    }

    private fun registerTimeTickReceiver() {
        if (timeTickRegistered) return
        runCatching {
            val filter = IntentFilter().apply {
                addAction(Intent.ACTION_TIME_TICK)
                addAction(Intent.ACTION_TIME_CHANGED)
                addAction(Intent.ACTION_TIMEZONE_CHANGED)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                registerReceiver(timeTickReceiver, filter, RECEIVER_NOT_EXPORTED)
            } else {
                registerReceiver(timeTickReceiver, filter)
            }
            timeTickRegistered = true
        }
    }

    private fun unregisterTimeTickReceiver() {
        if (!timeTickRegistered) return
        runCatching { unregisterReceiver(timeTickReceiver) }
        timeTickRegistered = false
    }

    private fun onMinuteTick() {
        if (currentSettings.autoSyncClock) {
            syncClockAsync(force = false)
        }
        refreshActiveClockBlock(animateTopSwap = false)
        val nowMs = resolveDisplayNowMs()
        if (currentSettings.halfHourVoiceChime) {
            val (minute, slotKey) = SpeechTimePolicy.currentSlotKey(nowMs)
            if (SpeechTimePolicy.shouldSpeakHalfHour(minute, slotKey, lastSpokenHalfHourSlot)) {
                lastSpokenHalfHourSlot = slotKey
                speakCurrentTimeNow()
            }
        }
        evaluateFatigueReminder(nowMs)
        if (currentSettings.speakRoadChangesEnabled) {
            refreshRoadAsync(force = false)
        }
    }

    fun speakFatigueTestAlert(): Boolean {
        val isEnglish = Locale.getDefault().language == "en"
        val msg = DrivingFatiguePolicy.formatReminderSpeech(
            currentSettings.drivingFatigueMinutes,
            isEnglish
        )
        speakTextWithDucking(msg)
        Toast.makeText(this, msg, Toast.LENGTH_LONG).show()
        return true
    }

    private fun evaluateFatigueReminder(nowMs: Long) {
        val isEnglish = Locale.getDefault().language == "en"
        val (nextSession, spoken) = DrivingFatiguePolicy.evaluateReminder(
            state = drivingSession,
            enabled = currentSettings.drivingFatigueReminderEnabled,
            thresholdMinutes = currentSettings.drivingFatigueMinutes,
            nowMs = nowMs,
            isEnglish = isEnglish
        )
        drivingSession = nextSession
        NavServiceState.updateDrivingMinutes(drivingSession.continuousMinutesAt(nowMs))
        if (!spoken.isNullOrBlank()) {
            speakTextWithDucking(spoken)
            mainHandler.post {
                Toast.makeText(this, spoken, Toast.LENGTH_LONG).show()
            }
        }
    }

    fun speakCurrentTimeNow(): Boolean {
        val nowMs = resolveDisplayNowMs()
        val now = Calendar.getInstance(resolveDisplayTimeZone()).apply { timeInMillis = nowMs }
        val hour = now.get(Calendar.HOUR_OF_DAY)
        val minute = now.get(Calendar.MINUTE)
        val isEnglish = Locale.getDefault().language == "en"
        val text = SpeechTimePolicy.formatSpokenTime(
            hour24 = hour,
            minute = minute,
            isEnglish = isEnglish
        )
        speakTextWithDucking(text)
        return true
    }

    private fun speakTextWithDucking(
        text: String,
        volumeFraction: Float = 1.0f,
        forceVietnamese: Boolean = false
    ) {
        val safeVol = volumeFraction.coerceIn(0.1f, 1.0f)
        val engine = tts
        if (engine != null && ttsReady) {
            val targetLocale = if (forceVietnamese || Locale.getDefault().language != "en") {
                Locale("vi", "VN")
            } else {
                Locale.US
            }
            val langAvail = runCatching { engine.isLanguageAvailable(targetLocale) }.getOrDefault(TextToSpeech.LANG_NOT_SUPPORTED)
            if (langAvail >= TextToSpeech.LANG_AVAILABLE) {
                runCatching { engine.language = targetLocale }
            }
            requestDuckingFocus()
            val params = Bundle().apply {
                putInt(TextToSpeech.Engine.KEY_PARAM_STREAM, AudioManager.STREAM_MUSIC)
                putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, safeVol)
            }
            engine.speak(text, TextToSpeech.QUEUE_FLUSH, params, "nav_time_chime")
            return
        }
        pendingSpeechText = text
        pendingSpeechVolume = safeVol
        pendingForceVietnamese = forceVietnamese
        if (tts == null) {
            tts = TextToSpeech(applicationContext) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    val targetLocale = if (pendingForceVietnamese || Locale.getDefault().language != "en") {
                        Locale("vi", "VN")
                    } else {
                        Locale.US
                    }
                    val res = tts?.setLanguage(targetLocale)
                    if (res == TextToSpeech.LANG_MISSING_DATA || res == TextToSpeech.LANG_NOT_SUPPORTED) {
                        tts?.language = Locale.getDefault()
                    }
                    tts?.setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ASSISTANCE_NAVIGATION_GUIDANCE)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                            .build()
                    )
                    tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                        override fun onStart(utteranceId: String?) = Unit
                        override fun onDone(utteranceId: String?) = abandonDuckingFocus()
                        @Deprecated("Deprecated in Java")
                        override fun onError(utteranceId: String?) = abandonDuckingFocus()
                        override fun onError(utteranceId: String?, errorCode: Int) = abandonDuckingFocus()
                    })
                    ttsReady = true
                    val queued = pendingSpeechText
                    val queuedVol = pendingSpeechVolume
                    val queuedForceVi = pendingForceVietnamese
                    pendingSpeechText = null
                    pendingSpeechVolume = 1.0f
                    pendingForceVietnamese = false
                    if (!queued.isNullOrBlank()) {
                        mainHandler.post { speakTextWithDucking(queued, queuedVol, queuedForceVi) }
                    }
                }
            }
        }
    }

    private fun requestDuckingFocus() {
        val audio = getSystemService(AUDIO_SERVICE) as? AudioManager ?: return
        val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ASSISTANCE_NAVIGATION_GUIDANCE)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
            )
            .build()
        activeFocusRequest = req
        runCatching { audio.requestAudioFocus(req) }
    }

    private fun abandonDuckingFocus() {
        val audio = getSystemService(AUDIO_SERVICE) as? AudioManager ?: return
        val req = activeFocusRequest ?: return
        activeFocusRequest = null
        runCatching { audio.abandonAudioFocusRequest(req) }
    }

    private fun releaseTts() {
        abandonDuckingFocus()
        runCatching {
            tts?.stop()
            tts?.shutdown()
        }
        tts = null
        ttsReady = false
        pendingSpeechText = null
    }

    @SuppressLint("MissingPermission")
    private fun registerLocationUpdatesIfNeeded() {
        if (locationListening) return
        val hasPerm = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED || ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        if (!hasPerm) return

        val lm = getSystemService(LOCATION_SERVICE) as? LocationManager ?: return
        val listener = LocationListener { location ->
            handleLocationUpdate(location, force = false)
        }
        locationListener = listener
        val providers = buildList {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                add(LocationManager.FUSED_PROVIDER)
            }
            add(LocationManager.GPS_PROVIDER)
            add(LocationManager.NETWORK_PROVIDER)
            add(LocationManager.PASSIVE_PROVIDER)
        }
        var registered = false
        for (provider in providers) {
            runCatching {
                val enabled = provider == LocationManager.PASSIVE_PROVIDER || lm.isProviderEnabled(provider)
                if (enabled) {
                    lm.requestLocationUpdates(
                        provider,
                        5_000L,
                        15f,
                        listener,
                        mainHandler.looper
                    )
                    registered = true
                }
            }
        }
        locationListening = registered
        registerMultiHardwareSensors(lm)
        ensureRoadSpatialCacheLoaded()
    }

    @SuppressLint("MissingPermission")
    private fun registerMultiHardwareSensors(lm: LocationManager) {
        // 1. Live GNSS satellite count & CN0 signal telemetry (API 26+)
        if (gnssStatusCallback == null &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        ) {
            val cb = object : GnssStatus.Callback() {
                override fun onSatelliteStatusChanged(status: GnssStatus) {
                    var used = 0
                    var cn0Sum = 0f
                    for (i in 0 until status.satelliteCount) {
                        if (status.usedInFix(i)) {
                            used++
                            cn0Sum += status.getCn0DbHz(i)
                        }
                    }
                    gnssSatellitesUsed = used
                    gnssAvgCn0DbHz = if (used > 0) cn0Sum / used else 0f
                }
            }
            val ok = runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    lm.registerGnssStatusCallback(mainExecutor, cb)
                } else {
                    @Suppress("DEPRECATION")
                    lm.registerGnssStatusCallback(cb, mainHandler)
                }
            }.getOrDefault(false)
            if (ok) gnssStatusCallback = cb
        }

        // 2. Inertial compass & gyroscope heading fusion (helps under bridges / low speed)
        if (sensorEventListener == null) {
            val sm = getSystemService(SENSOR_SERVICE) as? SensorManager ?: return
            val listener = object : SensorEventListener {
                private val rotMatrix = FloatArray(9)
                private val orientation = FloatArray(3)
                override fun onSensorChanged(event: SensorEvent?) {
                    val ev = event ?: return
                    when (ev.sensor.type) {
                        Sensor.TYPE_ROTATION_VECTOR -> {
                            SensorManager.getRotationMatrixFromVector(rotMatrix, ev.values)
                            SensorManager.getOrientation(rotMatrix, orientation)
                            val azDeg = Math.toDegrees(orientation[0].toDouble()).toFloat()
                            hardwareCompassHeadingDeg = ((azDeg % 360f) + 360f) % 360f
                        }
                        Sensor.TYPE_ACCELEROMETER -> {
                            System.arraycopy(ev.values, 0, latestAccel, 0, 3)
                            hasAccelSample = true
                            updateFallbackCompass()
                        }
                        Sensor.TYPE_MAGNETIC_FIELD -> {
                            System.arraycopy(ev.values, 0, latestMag, 0, 3)
                            hasMagSample = true
                            updateFallbackCompass()
                        }
                        Sensor.TYPE_GYROSCOPE -> {
                            // Z-axis yaw angular velocity in deg/sec
                            hardwareYawRateDegPerSec = Math.toDegrees(ev.values[2].toDouble()).toFloat()
                        }
                    }
                }

                private fun updateFallbackCompass() {
                    if (!hasAccelSample || !hasMagSample) return
                    if (SensorManager.getRotationMatrix(rotMatrix, null, latestAccel, latestMag)) {
                        SensorManager.getOrientation(rotMatrix, orientation)
                        val azDeg = Math.toDegrees(orientation[0].toDouble()).toFloat()
                        hardwareCompassHeadingDeg = ((azDeg % 360f) + 360f) % 360f
                    }
                }

                override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
            }
            var attached = false
            val rotSensor = sm.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
            if (rotSensor != null) {
                attached = runCatching { sm.registerListener(listener, rotSensor, SensorManager.SENSOR_DELAY_UI) }.getOrDefault(false)
            } else {
                val acc = sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
                val mag = sm.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)
                if (acc != null && mag != null) {
                    val a = runCatching { sm.registerListener(listener, acc, SensorManager.SENSOR_DELAY_UI) }.getOrDefault(false)
                    val m = runCatching { sm.registerListener(listener, mag, SensorManager.SENSOR_DELAY_UI) }.getOrDefault(false)
                    attached = a && m
                }
            }
            sm.getDefaultSensor(Sensor.TYPE_GYROSCOPE)?.let { gyro ->
                if (runCatching { sm.registerListener(listener, gyro, SensorManager.SENSOR_DELAY_UI) }.getOrDefault(false)) {
                    attached = true
                }
            }
            if (attached) sensorEventListener = listener
        }
    }

    private fun unregisterMultiHardwareSensors(lm: LocationManager?) {
        gnssStatusCallback?.let { cb ->
            runCatching { lm?.unregisterGnssStatusCallback(cb) }
        }
        gnssStatusCallback = null
        sensorEventListener?.let { listener ->
            val sm = getSystemService(SENSOR_SERVICE) as? SensorManager
            runCatching { sm?.unregisterListener(listener) }
        }
        sensorEventListener = null
    }

    private fun ensureRoadSpatialCacheLoaded() {
        if (roadSpatialCacheLoaded) return
        roadSpatialCacheLoaded = true
        val raw = getSharedPreferences("nav_major_road_cache", MODE_PRIVATE).getString("tiles_json", null)
        roadSpatialCache.loadFromJson(raw)
    }

    private fun persistRoadSpatialCache() {
        getSharedPreferences("nav_major_road_cache", MODE_PRIVATE)
            .edit()
            .putString("tiles_json", roadSpatialCache.toJson())
            .apply()
    }

    private fun isBluetoothCarConnectedSafe(): Boolean {
        return runCatching {
            val am = getSystemService(AUDIO_SERVICE) as? AudioManager ?: return@runCatching false
            val devices = am.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
            devices.any { dev ->
                dev.type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP ||
                    dev.type == AudioDeviceInfo.TYPE_BLUETOOTH_SCO ||
                    (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && dev.type == AudioDeviceInfo.TYPE_BLE_HEADSET)
            }
        }.getOrDefault(false)
    }

    private fun captureHardwareTelemetry(): HardwareTelemetrySnapshot {
        val (wifiOk, _) = readWifiState()
        val isMapFg = RecentAppsPolicy.isMapPackage(activeForegroundAppPkg.orEmpty())
        return HardwareTelemetrySnapshot(
            gnssSatellitesUsed = gnssSatellitesUsed,
            gnssAvgCn0DbHz = gnssAvgCn0DbHz,
            compassHeadingDeg = hardwareCompassHeadingDeg,
            yawRateDegPerSec = hardwareYawRateDegPerSec,
            hasValidatedInternet = hasValidatedInternet(),
            wifiConnected = wifiOk,
            bluetoothCarConnected = isBluetoothCarConnectedSafe(),
            isNavigationAppForeground = isMapFg
        )
    }

    private fun isHighPrecisionProvider(provider: String?): Boolean {
        if (provider == LocationManager.GPS_PROVIDER) return true
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && provider == LocationManager.FUSED_PROVIDER) {
            return true
        }
        return false
    }

    private fun unregisterLocationUpdates() {
        if (!locationListening) return
        val lm = getSystemService(LOCATION_SERVICE) as? LocationManager
        val listener = locationListener
        if (lm != null && listener != null) {
            runCatching { lm.removeUpdates(listener) }
        }
        locationListener = null
        locationListening = false
        unregisterMultiHardwareSensors(lm)
    }

    fun refreshRoadAsync(force: Boolean) {
        val location = resolveBestLastLocation() ?: return
        handleLocationUpdate(location, force = force)
    }

    private fun handleLocationUpdate(location: Location, force: Boolean) {
        val nowMs = resolveDisplayNowMs()
        val elapsedNow = SystemClock.elapsedRealtime()
        val prevBest = bestLocationFix
        val isBetter = RoadLocationFormatter.isBetterLocation(
            candAccuracyM = if (location.hasAccuracy()) location.accuracy else 120f,
            candTimeMs = location.time,
            candIsHighPrecisionProvider = isHighPrecisionProvider(location.provider),
            bestAccuracyM = prevBest?.takeIf { it.hasAccuracy() }?.accuracy,
            bestTimeMs = prevBest?.time,
            bestIsHighPrecisionProvider = isHighPrecisionProvider(prevBest?.provider)
        )
        if (!force && !isBetter) {
            return
        }
        bestLocationFix = location
        if (location.latitude in 8.0..23.6 && location.longitude in 102.0..109.6) {
            NavServiceState.updateDetectedCountryCode("VN")
        }
        if (currentSettings.autoSyncClock &&
            NavServiceState.getTimeAnchor() == null &&
            location.provider == LocationManager.GPS_PROVIDER &&
            AccurateClockSync.isReasonableUtcEpoch(location.time)
        ) {
            NavServiceState.setTimeAnchor(
                TimeAnchor(
                    serverEpochMs = location.time,
                    elapsedRealtimeMs = elapsedNow,
                    source = "GPS"
                )
            )
            refreshActiveClockBlock(animateTopSwap = false)
        }
        if (!force && currentSettings.drivingFatigueReminderEnabled) {
            drivingSession = DrivingFatiguePolicy.onLocationSample(
                state = drivingSession,
                lat = location.latitude,
                lng = location.longitude,
                hasSpeed = location.hasSpeed(),
                speedMps = location.speed,
                nowMs = nowMs
            )
            evaluateFatigueReminder(nowMs)
        }
        val needsRoad = currentSettings.speakRoadChangesEnabled
        if (!needsRoad) return
        ensureRoadSpatialCacheLoaded()
        val telemetry = captureHardwareTelemetry()

        // Suppress indoor/garage Wi-Fi stationary jitter when GNSS is weak and vehicle is parked
        val liveSpeed = if (location.hasSpeed()) location.speed else null
        if (!force && MultiSourceRoadFusion.isIndoorWifiStationaryJitter(liveSpeed, telemetry)) {
            return
        }

        // Accumulate kinematically-validated GPS trajectory breadcrumbs for Valhalla + OSRM map-matching
        val acc = if (location.hasAccuracy()) location.accuracy else 40f
        val prevPt = roadTraceHistory.lastOrNull()
        val fusedHeading = MultiSourceRoadFusion.resolveFusedHeadingDeg(
            gpsBearingDeg = if (location.hasBearing()) location.bearing else null,
            gpsSpeedMps = liveSpeed,
            prevPoint = prevPt,
            curLat = location.latitude,
            curLng = location.longitude,
            compassHeadingDeg = telemetry.compassHeadingDeg
        )
        if (MultiSourceRoadFusion.isPlausibleKinematicFix(
                prev = prevPt,
                curLat = location.latitude,
                curLng = location.longitude,
                curTimeMs = elapsedNow,
                accuracyM = acc,
                telemetry = telemetry
            )
        ) {
            val gapSincePrevMs = if (prevPt != null) elapsedNow - prevPt.timeMs else 0L
            if (prevPt != null && gapSincePrevMs > 120_000L) {
                roadTraceHistory.clear()
                roadConfirmationTracker.reset()
            }
            val distFromPrev = prevPt?.let {
                RoadLocationFormatter.distanceMeters(it.lat, it.lng, location.latitude, location.longitude)
            } ?: Double.MAX_VALUE
            if (distFromPrev >= 18.0) {
                roadTraceHistory.addLast(
                    RoadTrackPoint(
                        lat = location.latitude,
                        lng = location.longitude,
                        accuracyM = acc,
                        bearingDeg = fusedHeading,
                        speedMps = liveSpeed,
                        timeMs = elapsedNow
                    )
                )
                while (roadTraceHistory.size > 6) {
                    roadTraceHistory.removeFirst()
                }
            }
        }

        if (!force && !MajorRoadPolicy.shouldFetchMajorRoad(
                lastLat = lastRoadLat,
                lastLng = lastRoadLng,
                curLat = location.latitude,
                curLng = location.longitude,
                lastFetchMs = lastRoadFetchElapsedMs,
                nowMs = elapsedNow
            )
        ) {
            return
        }
        lastRoadLat = location.latitude
        lastRoadLng = location.longitude
        lastRoadFetchElapsedMs = elapsedNow
        val traceSnapshot = roadTraceHistory.toList()

        serviceScope.launch(Dispatchers.IO) {
            val info = RoadLocationService.resolveRoadInfo(
                context = applicationContext,
                lat = location.latitude,
                lng = location.longitude,
                trace = traceSnapshot,
                telemetry = telemetry,
                fusedHeadingDeg = fusedHeading,
                spatialCache = roadSpatialCache
            ) ?: return@launch

            val trackResult = if (force && info.isMajorRoad && !info.streetName.isNullOrBlank()) {
                vn.connectopen.nav.data.RoadConfirmationResult(
                    confirmedRoadName = info.streetName,
                    newlyConfirmedToSpeak = info.streetName
                )
            } else {
                roadConfirmationTracker.onCandidateSample(
                    roadName = info.streetName,
                    isMajorRoad = info.isMajorRoad,
                    lat = location.latitude,
                    lng = location.longitude
                )
            }

            if (trackResult.newlyConfirmedToSpeak != null) {
                roadSpatialCache.recordConfirmedMajorRoad(
                    location.latitude,
                    location.longitude,
                    trackResult.newlyConfirmedToSpeak,
                    info.roadClass
                )
                persistRoadSpatialCache()
            }

            val displayToSave = trackResult.confirmedRoadName
                ?.uppercase(Locale("vi", "VN"))
                ?: info.displayLabel.takeIf { info.isMajorRoad }
            val changed = displayToSave != null && !displayToSave.equals(currentRoadLabel, ignoreCase = true)

            withContext(Dispatchers.Main.immediate) {
                if (displayToSave != null) {
                    currentRoadLabel = displayToSave
                    if (changed) {
                        roadFreshUntilMs = System.currentTimeMillis() + 5_000L
                        preferHolidayPhase = false
                    }
                }
                val toSpeak = trackResult.newlyConfirmedToSpeak
                if (!toSpeak.isNullOrBlank()) {
                    maybeSpeakRoadAnnouncement(toSpeak, hasStreetName = true)
                }
            }
            if (changed) {
                prefsStore.saveRoadLabel(displayToSave)
            }
        }
    }

    @SuppressLint("MissingPermission")
    private fun resolveBestLastLocation(): Location? {
        val hasFine = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val hasCoarse = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        if (!hasFine && !hasCoarse) return null

        val lm = getSystemService(LOCATION_SERVICE) as? LocationManager ?: return null
        val providers = buildList {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                add(LocationManager.FUSED_PROVIDER)
            }
            add(LocationManager.GPS_PROVIDER)
            add(LocationManager.NETWORK_PROVIDER)
            add(LocationManager.PASSIVE_PROVIDER)
        }
        var best: Location? = null
        for (provider in providers) {
            val loc = runCatching { lm.getLastKnownLocation(provider) }.getOrNull() ?: continue
            val candBetter = RoadLocationFormatter.isBetterLocation(
                candAccuracyM = if (loc.hasAccuracy()) loc.accuracy else 120f,
                candTimeMs = loc.time,
                candIsHighPrecisionProvider = isHighPrecisionProvider(loc.provider),
                bestAccuracyM = best?.takeIf { it.hasAccuracy() }?.accuracy,
                bestTimeMs = best?.time,
                bestIsHighPrecisionProvider = isHighPrecisionProvider(best?.provider)
            )
            if (candBetter) best = loc
        }
        return best
    }

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).roundToInt()

    companion object {
        private const val NOVA_LAUNCHER_PKG = "com.teslacoilsw.launcher"
        // Fixed permanent clock typography (matching user-approved v16 look, never shrunk by nav bar slider)
        private const val FIXED_CLOCK_SP = 30f
    }

    private data class DockBounceTag(
        val group: List<View> = emptyList(),
        val targetWindowIsSecondary: Boolean = false,
        val onPressExpand: (() -> Unit)? = null,
        val onReleaseCollapse: (() -> Unit)? = null
    )

    private data class ServiceSnapshot(
        val settings: NavSettings,
        val recent: List<String>,
        val pinnedPair: Pair<List<String>, Boolean>,
        val splitPairsSnap: NavPreferencesStore.SplitPairsSnapshot,
        val road: String?,
        val autoHideApps: List<String>
    )

    private data class RenderKey(
        val settings: NavSettings,
        val quickPackages: List<String>,
        val splitPairs: List<SplitAppPair>,
        val hiddenByApp: Boolean
    )
}
