package vn.connectopen.nav.service

import android.content.ComponentName
import android.content.Context
import android.provider.Settings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import vn.connectopen.nav.data.NavAction
import vn.connectopen.nav.data.TimeAnchor

object NavServiceState {
    private val _isServiceConnected = MutableStateFlow(false)
    val isServiceConnected: StateFlow<Boolean> = _isServiceConnected.asStateFlow()

    private val _lastError = MutableStateFlow<String?>(null)
    val lastError: StateFlow<String?> = _lastError.asStateFlow()

    private val _drivingContinuousMinutes = MutableStateFlow(0)
    val drivingContinuousMinutes: StateFlow<Int> = _drivingContinuousMinutes.asStateFlow()

    private val _accurateTimeAnchor = MutableStateFlow<TimeAnchor?>(null)
    val accurateTimeAnchor: StateFlow<TimeAnchor?> = _accurateTimeAnchor.asStateFlow()

    @Volatile
    private var bootBroadcastReceived: Boolean = false

    @Volatile
    private var detectedCountryCode: String? = null

    @Volatile
    private var activeService: CarNavAccessibilityService? = null

    fun markBootBroadcastReceived() {
        bootBroadcastReceived = true
        activeService?.onBootSignalArrived()
    }

    fun consumeBootBroadcastFlag(): Boolean {
        val had = bootBroadcastReceived
        bootBroadcastReceived = false
        return had
    }

    fun updateDrivingMinutes(minutes: Int) {
        _drivingContinuousMinutes.value = minutes.coerceAtLeast(0)
    }

    fun setTimeAnchor(anchor: TimeAnchor?) {
        _accurateTimeAnchor.value = anchor
    }

    fun getTimeAnchor(): TimeAnchor? = _accurateTimeAnchor.value

    fun updateDetectedCountryCode(code: String?) {
        if (!code.isNullOrBlank()) {
            detectedCountryCode = code
        }
    }

    fun getDetectedCountryCode(): String? = detectedCountryCode

    fun triggerClockSyncNow() {
        activeService?.syncClockAsync(force = true)
    }

    fun attach(service: CarNavAccessibilityService) {
        activeService = service
        _isServiceConnected.value = true
        _lastError.value = null
    }

    fun detach(service: CarNavAccessibilityService) {
        if (activeService === service) {
            activeService = null
        }
        _isServiceConnected.value = false
    }

    fun reportError(message: String?) {
        _lastError.value = message
    }

    fun triggerAction(action: NavAction): Boolean {
        return activeService?.executeNavAction(action) ?: false
    }

    fun triggerSplitPair(index: Int = 0): Boolean {
        return activeService?.launchSplitPair(index) ?: false
    }

    fun triggerSplitMapsNavigation(destinationQuery: String, fmPackage: String?): Boolean {
        return activeService?.launchSplitMapsNavigation(destinationQuery, fmPackage) ?: false
    }

    fun setHomeLauncherVisible(visible: Boolean) {
        activeService?.setHomeLauncherVisible(visible)
    }

    fun triggerSpeakTimeNow(): Boolean {
        return activeService?.speakCurrentTimeNow() ?: false
    }

    fun triggerTestFatigueReminder(): Boolean {
        return activeService?.speakFatigueTestAlert() ?: false
    }

    fun triggerPlayWelcomeAudioNow(): Boolean {
        return activeService?.playWelcomeAudioNow() ?: false
    }

    fun triggerRefreshRoad() {
        activeService?.refreshRoadAsync(force = true)
    }

    fun requestOverlayRefresh() {
        activeService?.reassertOverlay()
    }

    fun isAccessibilityEnabledInSettings(context: Context): Boolean {
        val expected = ComponentName(context, CarNavAccessibilityService::class.java).flattenToString()
        val enabledServices = Settings.Secure.getString(
            context.contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ) ?: return false
        return enabledServices.split(':').any { it.equals(expected, ignoreCase = true) }
    }
}
