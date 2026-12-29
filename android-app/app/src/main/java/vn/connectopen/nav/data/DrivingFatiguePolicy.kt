package vn.connectopen.nav.data

import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Pure Kotlin continuous-driving session tracker & fatigue break alert policy.
 * - Counts continuous driving once vehicle speed >= 10 km/h (or movement >= 80 m).
 * - Resets session automatically after >= 10 continuous minutes stationary (rest stop / parked).
 * - Speaks a gentle reminder at the configured threshold (default 120 min = 2 hours),
 *   e.g. "Bạn đã lái xe liên tục 2 giờ. Nên dừng nghỉ giải lao."
 */
object DrivingFatiguePolicy {

    const val MIN_DRIVING_SPEED_MPS = 2.8f // ~10 km/h
    const val MIN_MOVEMENT_METERS = 80.0
    const val REST_RESET_IDLE_MS = 10 * 60_000L // 10 minutes stationary resets session
    const val REPEAT_REMINDER_STEP_MIN = 60

    data class SessionState(
        val drivingStartMs: Long? = null,
        val lastMovingMs: Long? = null,
        val lastLat: Double? = null,
        val lastLng: Double? = null,
        val lastRemindedMinute: Int = 0
    ) {
        fun continuousMinutesAt(nowMs: Long): Int {
            val start = drivingStartMs ?: return 0
            return ((nowMs - start).coerceAtLeast(0L) / 60_000L).toInt()
        }
    }

    fun onLocationSample(
        state: SessionState,
        lat: Double,
        lng: Double,
        hasSpeed: Boolean,
        speedMps: Float,
        nowMs: Long
    ): SessionState {
        // Reset if driver stopped continuously for >= 10 minutes before this sample
        val idleForMs = state.lastMovingMs?.let { nowMs - it } ?: 0L
        val base = if (state.drivingStartMs != null && idleForMs >= REST_RESET_IDLE_MS) {
            SessionState(lastLat = lat, lastLng = lng)
        } else {
            state
        }

        val movedMeters = if (base.lastLat != null && base.lastLng != null) {
            haversineMeters(base.lastLat, base.lastLng, lat, lng)
        } else {
            0.0
        }

        val isMoving = (hasSpeed && speedMps >= MIN_DRIVING_SPEED_MPS) ||
            (!hasSpeed && movedMeters >= MIN_MOVEMENT_METERS) ||
            (hasSpeed && speedMps >= 1.5f && movedMeters >= MIN_MOVEMENT_METERS)

        return if (isMoving) {
            base.copy(
                drivingStartMs = base.drivingStartMs ?: nowMs,
                lastMovingMs = nowMs,
                lastLat = lat,
                lastLng = lng
            )
        } else {
            base.copy(
                lastLat = base.lastLat ?: lat,
                lastLng = base.lastLng ?: lng
            )
        }
    }

    /**
     * Checks whether a rest reminder should be spoken right now; returns updated SessionState + message (or null).
     */
    fun evaluateReminder(
        state: SessionState,
        enabled: Boolean,
        thresholdMinutes: Int,
        nowMs: Long,
        isEnglish: Boolean
    ): Pair<SessionState, String?> {
        if (!enabled) return state to null
        val start = state.drivingStartMs ?: return state to null
        val lastMove = state.lastMovingMs ?: start

        if (nowMs - lastMove >= REST_RESET_IDLE_MS) {
            return SessionState() to null
        }

        val elapsedMinutes = ((nowMs - start) / 60_000L).toInt()
        val threshold = thresholdMinutes.coerceIn(60, 240)
        if (elapsedMinutes < threshold) return state to null

        val shouldRemind = if (state.lastRemindedMinute == 0) {
            true
        } else {
            elapsedMinutes - state.lastRemindedMinute >= REPEAT_REMINDER_STEP_MIN
        }
        if (!shouldRemind) return state to null

        val milestone = if (state.lastRemindedMinute == 0) threshold else elapsedMinutes
        val spoken = formatReminderSpeech(milestone, isEnglish)
        return state.copy(lastRemindedMinute = elapsedMinutes) to spoken
    }

    fun formatReminderSpeech(minutes: Int, isEnglish: Boolean): String {
        val label = formatDurationLabel(minutes, isEnglish)
        return if (isEnglish) {
            "You have been driving continuously for $label. Please stop for a short rest break."
        } else {
            "Bạn đã lái xe liên tục $label. Nên dừng nghỉ giải lao."
        }
    }

    fun formatDurationLabel(minutes: Int, isEnglish: Boolean): String {
        val h = minutes / 60
        val m = minutes % 60
        return if (isEnglish) {
            when {
                h > 0 && m == 0 -> if (h == 1) "1 hour" else "$h hours"
                h > 0 -> "$h hours $m minutes"
                else -> "$m minutes"
            }
        } else {
            when {
                h > 0 && m == 0 -> "$h giờ"
                h > 0 && m == 30 -> "$h tiếng rưỡi"
                h > 0 -> "$h giờ $m phút"
                else -> "$m phút"
            }
        }
    }

    private fun haversineMeters(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val r = 6_371_000.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2) * sin(dLat / 2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
            sin(dLon / 2) * sin(dLon / 2)
        return 2 * r * atan2(sqrt(a), sqrt(1 - a))
    }
}
