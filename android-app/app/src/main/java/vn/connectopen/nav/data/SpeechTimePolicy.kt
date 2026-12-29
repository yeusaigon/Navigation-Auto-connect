package vn.connectopen.nav.data

import java.util.Calendar
import java.util.Locale

/**
 * Pure Kotlin policy for half-hour (:30) voice time announcements.
 * Intentionally skips :00 top-of-hour chimes because FM radio already announces full hours.
 */
object SpeechTimePolicy {

    fun shouldSpeakHalfHour(
        minute: Int,
        slotKey: String,
        lastSpokenSlotKey: String?
    ): Boolean = minute == 30 && slotKey != lastSpokenSlotKey

    fun buildSlotKey(year: Int, dayOfYear: Int, hour24: Int, minute: Int): String =
        "$year-$dayOfYear-$hour24-$minute"

    fun currentSlotKey(nowMs: Long): Pair<Int, String> {
        val cal = Calendar.getInstance().apply { timeInMillis = nowMs }
        val year = cal.get(Calendar.YEAR)
        val day = cal.get(Calendar.DAY_OF_YEAR)
        val hour = cal.get(Calendar.HOUR_OF_DAY)
        val minute = cal.get(Calendar.MINUTE)
        return minute to buildSlotKey(year, day, hour, minute)
    }

    fun formatSpokenTime(
        hour24: Int,
        minute: Int,
        isEnglish: Boolean
    ): String {
        return if (isEnglish) {
            if (minute == 0) "It is $hour24 o'clock."
            else "It is $hour24:%02d.".format(Locale.US, minute)
        } else {
            if (minute == 0) "Bây giờ là $hour24 giờ đúng."
            else "Bây giờ là $hour24 giờ $minute phút."
        }
    }
}
