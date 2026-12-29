package vn.connectopen.nav.service

import android.content.ComponentName
import android.content.Context
import android.provider.Settings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import vn.connectopen.nav.data.NavAction

object NavServiceState {
    private val _isServiceConnected = MutableStateFlow(false)
    val isServiceConnected: StateFlow<Boolean> = _isServiceConnected.asStateFlow()

    private val _lastError = MutableStateFlow<String?>(null)
    val lastError: StateFlow<String?> = _lastError.asStateFlow()

    @Volatile
    private var activeService: CarNavAccessibilityService? = null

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

    fun triggerSpeakTimeNow(): Boolean {
        return activeService?.speakCurrentTimeNow() ?: false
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
