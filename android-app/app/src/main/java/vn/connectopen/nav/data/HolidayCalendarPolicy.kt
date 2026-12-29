package vn.connectopen.nav.data

import android.icu.util.ChineseCalendar
import java.util.Calendar

enum class HolidayEmblem {
    NONE,
    MAI_BLOSSOM,
    DAO_BLOSSOM,
    VN_FLAG,
    MID_AUTUMN_MOON,
    PINE_TREE,
    SNOWFLAKE,
    ROSE_BLOSSOM,
    NEW_YEAR_SPARK
}

data class HolidayBadge(
    val titleVi: String,
    val titleEn: String,
    val leftEmblem: HolidayEmblem,
    val rightEmblem: HolidayEmblem = HolidayEmblem.NONE
) {
    fun title(isEnglish: Boolean): String = if (isEnglish) titleEn else titleVi
}

/**
 * Pure offline Vietnamese Lunar & Solar + World Holiday detector.
 * Uses Android built-in ICU ChineseCalendar (API 24+) to compute Lunar dates offline.
 */
object HolidayCalendarPolicy {

    fun todayHoliday(nowMs: Long = System.currentTimeMillis()): HolidayBadge? {
        val solar = Calendar.getInstance().apply { timeInMillis = nowMs }
        val sMonth = solar.get(Calendar.MONTH) + 1
        val sDay = solar.get(Calendar.DAY_OF_MONTH)

        val lunar = ChineseCalendar().apply { timeInMillis = nowMs }
        val lMonth = lunar.get(ChineseCalendar.MONTH) + 1
        val lDay = lunar.get(ChineseCalendar.DAY_OF_MONTH)
        val isLeap = lunar.get(ChineseCalendar.IS_LEAP_MONTH) == 1

        val nextDayLunar = ChineseCalendar().apply { timeInMillis = nowMs + 86_400_000L }
        val tomorrowIsLunarNewYear =
            (nextDayLunar.get(ChineseCalendar.MONTH) + 1) == 1 &&
                nextDayLunar.get(ChineseCalendar.DAY_OF_MONTH) == 1 &&
                nextDayLunar.get(ChineseCalendar.IS_LEAP_MONTH) == 0

        return resolveHoliday(
            solarMonth = sMonth,
            solarDay = sDay,
            lunarMonth = lMonth,
            lunarDay = lDay,
            isLeapLunarMonth = isLeap,
            isLunarNewYearsEve = tomorrowIsLunarNewYear
        )
    }

    fun resolveHoliday(
        solarMonth: Int,
        solarDay: Int,
        lunarMonth: Int,
        lunarDay: Int,
        isLeapLunarMonth: Boolean = false,
        isLunarNewYearsEve: Boolean = false
    ): HolidayBadge? {
        if (isLunarNewYearsEve) {
            return HolidayBadge(
                titleVi = "GIAO THỪA",
                titleEn = "TET EVE",
                leftEmblem = HolidayEmblem.MAI_BLOSSOM,
                rightEmblem = HolidayEmblem.DAO_BLOSSOM
            )
        }
        if (!isLeapLunarMonth) {
            if (lunarMonth == 1 && lunarDay in 1..5) {
                return HolidayBadge(
                    titleVi = "MÙNG $lunarDay TẾT",
                    titleEn = "LUNAR DAY $lunarDay",
                    leftEmblem = HolidayEmblem.MAI_BLOSSOM,
                    rightEmblem = HolidayEmblem.DAO_BLOSSOM
                )
            }
            if (lunarMonth == 3 && lunarDay == 10) {
                return HolidayBadge(
                    titleVi = "GIỖ TỔ 10/3",
                    titleEn = "HUNG KINGS DAY",
                    leftEmblem = HolidayEmblem.VN_FLAG
                )
            }
            if (lunarMonth == 8 && lunarDay == 15) {
                return HolidayBadge(
                    titleVi = "TRUNG THU 15/8",
                    titleEn = "MID-AUTUMN",
                    leftEmblem = HolidayEmblem.MID_AUTUMN_MOON,
                    rightEmblem = HolidayEmblem.NEW_YEAR_SPARK
                )
            }
        }

        return when (solarMonth to solarDay) {
            1 to 1 -> HolidayBadge(
                titleVi = "NĂM MỚI 1/1",
                titleEn = "NEW YEAR 1/1",
                leftEmblem = HolidayEmblem.NEW_YEAR_SPARK,
                rightEmblem = HolidayEmblem.NEW_YEAR_SPARK
            )
            2 to 14 -> HolidayBadge(
                titleVi = "VALENTINE 14/2",
                titleEn = "VALENTINE'S DAY",
                leftEmblem = HolidayEmblem.ROSE_BLOSSOM,
                rightEmblem = HolidayEmblem.ROSE_BLOSSOM
            )
            3 to 8 -> HolidayBadge(
                titleVi = "CHÚC MỪNG 8/3",
                titleEn = "WOMEN'S DAY 8/3",
                leftEmblem = HolidayEmblem.ROSE_BLOSSOM,
                rightEmblem = HolidayEmblem.ROSE_BLOSSOM
            )
            4 to 30 -> HolidayBadge(
                titleVi = "THỐNG NHẤT 30/4",
                titleEn = "REUNIFICATION 30/4",
                leftEmblem = HolidayEmblem.VN_FLAG
            )
            5 to 1 -> HolidayBadge(
                titleVi = "QUỐC TẾ LAO ĐỘNG",
                titleEn = "LABOUR DAY 1/5",
                leftEmblem = HolidayEmblem.VN_FLAG
            )
            9 to 2 -> HolidayBadge(
                titleVi = "QUỐC KHÁNH 2/9",
                titleEn = "NATIONAL DAY 2/9",
                leftEmblem = HolidayEmblem.VN_FLAG
            )
            10 to 20 -> HolidayBadge(
                titleVi = "PHỤ NỮ VN 20/10",
                titleEn = "VN WOMEN'S DAY",
                leftEmblem = HolidayEmblem.ROSE_BLOSSOM,
                rightEmblem = HolidayEmblem.ROSE_BLOSSOM
            )
            11 to 20 -> HolidayBadge(
                titleVi = "NHÀ GIÁO 20/11",
                titleEn = "TEACHERS' DAY",
                leftEmblem = HolidayEmblem.ROSE_BLOSSOM,
                rightEmblem = HolidayEmblem.NEW_YEAR_SPARK
            )
            12 to 24, 12 to 25 -> HolidayBadge(
                titleVi = "GIÁNG SINH",
                titleEn = "CHRISTMAS",
                leftEmblem = HolidayEmblem.PINE_TREE,
                rightEmblem = HolidayEmblem.SNOWFLAKE
            )
            12 to 31 -> HolidayBadge(
                titleVi = "CHÀO NĂM MỚI",
                titleEn = "NEW YEAR'S EVE",
                leftEmblem = HolidayEmblem.NEW_YEAR_SPARK,
                rightEmblem = HolidayEmblem.NEW_YEAR_SPARK
            )
            else -> null
        }
    }
}
