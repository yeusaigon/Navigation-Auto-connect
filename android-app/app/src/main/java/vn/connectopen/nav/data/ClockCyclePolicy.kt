package vn.connectopen.nav.data

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

enum class TopBannerMode {
    SMART_AUTO,
    ROAD_ONLY,
    HOLIDAY_ONLY,
    OFF
}

enum class WeekdayColorCategory {
    WEEKDAY_AMBER,
    SATURDAY_GREEN,
    SUNDAY_RED
}

enum class TopBannerSlotType {
    NONE,
    ROAD,
    HOLIDAY
}

data class TopBannerRenderState(
    val type: TopBannerSlotType,
    val text: String,
    val leftEmblem: HolidayEmblem = HolidayEmblem.NONE,
    val rightEmblem: HolidayEmblem = HolidayEmblem.NONE,
    val showGpsDot: Boolean = false
)

/**
 * Pure Kotlin formatting & smart coexistence logic for the 2-tier Time/Date/Location/Holiday HUD.
 * - Digital time: "HH:mm"
 * - Weekday + Date: "T2 29/12" .. "T7 02/01", "CN 03/01" (or "MON 29/12" in English)
 * - Weekday color: Amber (Mon-Fri), Green (Saturday), Red (Sunday)
 * - Top tier coexistence: Shows new road first when driving, then alternates smoothly with Holiday emblem.
 */
object ClockCyclePolicy {

    fun formatDigitalTime(nowMs: Long): String =
        SimpleDateFormat("HH:mm", Locale.US).format(Date(nowMs))

    fun formatCompactDate(nowMs: Long): String =
        SimpleDateFormat("dd/MM", Locale.US).format(Date(nowMs))

    fun formatWeekdayDate(nowMs: Long, isEnglish: Boolean): String {
        val cal = Calendar.getInstance().apply { timeInMillis = nowMs }
        val dayPrefix = weekdayPrefix(cal.get(Calendar.DAY_OF_WEEK), isEnglish)
        val ddMm = SimpleDateFormat("dd/MM", Locale.US).format(Date(nowMs))
        return "$dayPrefix $ddMm"
    }

    fun weekdayPrefix(dayOfWeek: Int, isEnglish: Boolean): String = if (isEnglish) {
        when (dayOfWeek) {
            Calendar.MONDAY -> "MON"
            Calendar.TUESDAY -> "TUE"
            Calendar.WEDNESDAY -> "WED"
            Calendar.THURSDAY -> "THU"
            Calendar.FRIDAY -> "FRI"
            Calendar.SATURDAY -> "SAT"
            else -> "SUN"
        }
    } else {
        when (dayOfWeek) {
            Calendar.MONDAY -> "T2"
            Calendar.TUESDAY -> "T3"
            Calendar.WEDNESDAY -> "T4"
            Calendar.THURSDAY -> "T5"
            Calendar.FRIDAY -> "T6"
            Calendar.SATURDAY -> "T7"
            else -> "CN"
        }
    }

    fun weekdayColorCategory(nowMs: Long): WeekdayColorCategory {
        val cal = Calendar.getInstance().apply { timeInMillis = nowMs }
        return weekdayColorCategoryForDay(cal.get(Calendar.DAY_OF_WEEK))
    }

    fun weekdayColorCategoryForDay(dayOfWeek: Int): WeekdayColorCategory = when (dayOfWeek) {
        Calendar.SATURDAY -> WeekdayColorCategory.SATURDAY_GREEN
        Calendar.SUNDAY -> WeekdayColorCategory.SUNDAY_RED
        else -> WeekdayColorCategory.WEEKDAY_AMBER
    }

    fun weekdayColorHex(category: WeekdayColorCategory): Int = when (category) {
        WeekdayColorCategory.WEEKDAY_AMBER -> 0xFFFBBF24.toInt()
        WeekdayColorCategory.SATURDAY_GREEN -> 0xFF4ADE80.toInt()
        WeekdayColorCategory.SUNDAY_RED -> 0xFFF87171.toInt()
    }

    fun resolveTopBanner(
        mode: TopBannerMode,
        roadName: String?,
        holiday: HolidayBadge?,
        preferHolidayPhase: Boolean,
        roadRecentlyChanged: Boolean,
        isEnglish: Boolean
    ): TopBannerRenderState {
        val cleanRoad = roadName?.trim()?.takeIf { it.isNotEmpty() }
        return when (mode) {
            TopBannerMode.OFF -> TopBannerRenderState(TopBannerSlotType.NONE, "")
            TopBannerMode.ROAD_ONLY -> {
                if (cleanRoad != null) {
                    TopBannerRenderState(TopBannerSlotType.ROAD, cleanRoad, showGpsDot = true)
                } else {
                    TopBannerRenderState(TopBannerSlotType.NONE, "")
                }
            }
            TopBannerMode.HOLIDAY_ONLY -> {
                if (holiday != null) {
                    TopBannerRenderState(
                        type = TopBannerSlotType.HOLIDAY,
                        text = holiday.title(isEnglish),
                        leftEmblem = holiday.leftEmblem,
                        rightEmblem = holiday.rightEmblem
                    )
                } else {
                    TopBannerRenderState(TopBannerSlotType.NONE, "")
                }
            }
            TopBannerMode.SMART_AUTO -> {
                when {
                    cleanRoad != null && holiday != null -> {
                        if (roadRecentlyChanged || !preferHolidayPhase) {
                            TopBannerRenderState(TopBannerSlotType.ROAD, cleanRoad, showGpsDot = true)
                        } else {
                            TopBannerRenderState(
                                type = TopBannerSlotType.HOLIDAY,
                                text = holiday.title(isEnglish),
                                leftEmblem = holiday.leftEmblem,
                                rightEmblem = holiday.rightEmblem
                            )
                        }
                    }
                    cleanRoad != null -> TopBannerRenderState(TopBannerSlotType.ROAD, cleanRoad, showGpsDot = true)
                    holiday != null -> TopBannerRenderState(
                        type = TopBannerSlotType.HOLIDAY,
                        text = holiday.title(isEnglish),
                        leftEmblem = holiday.leftEmblem,
                        rightEmblem = holiday.rightEmblem
                    )
                    else -> TopBannerRenderState(TopBannerSlotType.NONE, "")
                }
            }
        }
    }
}
