package vn.connectopen.nav

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import vn.connectopen.nav.data.AccurateClockSync
import vn.connectopen.nav.data.CarAppFilterPolicy
import vn.connectopen.nav.data.ClockCyclePolicy
import vn.connectopen.nav.data.ClockPosition
import vn.connectopen.nav.data.ClockTimeZoneMode
import vn.connectopen.nav.data.DrivingFatiguePolicy
import vn.connectopen.nav.data.GitHubUpdateChecker
import vn.connectopen.nav.data.HolidayCalendarPolicy
import vn.connectopen.nav.data.HolidayEmblem
import vn.connectopen.nav.data.LauncherWidgetEntry
import vn.connectopen.nav.data.NavAction
import vn.connectopen.nav.data.NavAllAppsBehavior
import vn.connectopen.nav.data.NavBackupBundle
import vn.connectopen.nav.data.NavBackupCodec
import vn.connectopen.nav.data.NavBarAlignment
import vn.connectopen.nav.data.NavButtonOrder
import vn.connectopen.nav.data.NavDockEdge
import vn.connectopen.nav.data.NavHomeLongPressAction
import vn.connectopen.nav.data.NavIconPack
import vn.connectopen.nav.data.NavKeyLayoutMode
import vn.connectopen.nav.data.NavQuickAppsMode
import vn.connectopen.nav.data.NavSettings
import vn.connectopen.nav.data.NavSplitPairShortcutPosition
import vn.connectopen.nav.data.NavThemeMode
import vn.connectopen.nav.data.NavVisibilityMode
import vn.connectopen.nav.data.RecentAppsPolicy
import vn.connectopen.nav.data.RoadLocationFormatter
import vn.connectopen.nav.data.SpeechTimePolicy
import vn.connectopen.nav.data.SplitAppPair
import vn.connectopen.nav.data.TimeAnchor
import vn.connectopen.nav.data.TopBannerMode
import vn.connectopen.nav.data.TopBannerSlotType
import vn.connectopen.nav.data.WeekdayColorCategory
import java.util.Calendar
import java.util.TimeZone

class NavSettingsTest {

    @Test
    fun `default ordered keys have 4 actions Back, Home, Split Screen, and Recents without Mic`() {
        val settings = NavSettings()
        assertEquals(
            listOf(NavAction.BACK, NavAction.HOME, NavAction.SPLIT_SCREEN, NavAction.RECENTS),
            settings.orderedNavKeys()
        )
        assertEquals(
            listOf(NavAction.BACK, NavAction.HOME, NavAction.SPLIT_SCREEN, NavAction.RECENTS),
            settings.orderedPrimaryActions()
        )
    }

    @Test
    fun `three-key mode and reversed order behave cleanly`() {
        val settings = NavSettings(
            keyLayoutMode = NavKeyLayoutMode.THREE_KEYS,
            buttonOrder = NavButtonOrder.THIRD_HOME_BACK
        )
        assertEquals(
            listOf(NavAction.RECENTS, NavAction.HOME, NavAction.BACK),
            settings.orderedPrimaryActions()
        )
    }

    @Test
    fun `v18 defaults use 48dp bottom-anchored bar, 20dp icons, 0 percent transparent background, and smart HUD`() {
        val settings = NavSettings()
        assertEquals(48, settings.barThicknessDp)
        assertEquals(20, settings.iconSizeDp)
        assertEquals(NavThemeMode.TRANSPARENT, settings.themeMode)
        assertEquals(0, settings.bgOpacityPercent)
        assertTrue(settings.isFullyTransparentBar())
        assertEquals(0f, settings.backgroundAlpha(), 0.0001f)
        assertTrue(settings.showClock)
        assertEquals(TopBannerMode.SMART_AUTO, settings.topBannerMode)
        assertTrue(settings.halfHourVoiceChime)
        assertEquals(5, settings.clockFlipIntervalSec)
        assertEquals(5_000L, settings.clockFlipMillis())
        assertTrue(settings.coloredIcons)
        assertEquals(NavIconPack.AUTOMOTIVE_PRO, settings.iconPack)
        assertEquals(4, NavIconPack.entries.size)
        assertTrue(settings.autoHideByAppEnabled)
        assertFalse(settings.autoLaunchPairOnBoot)
        assertEquals(8, settings.bootLaunchDelaySec)
        assertTrue(settings.drivingFatigueReminderEnabled)
        assertEquals(120, settings.drivingFatigueMinutes)
        assertTrue(settings.use24HourFormat)
        assertTrue(settings.autoSyncClock)
        assertEquals(ClockTimeZoneMode.SMART_VIETNAM_AUTO, settings.clockTimeZoneMode)
        assertEquals(NavQuickAppsMode.PINNED, settings.quickAppsMode)
        assertTrue(settings.splitPairEnabled)
        assertEquals(NavSplitPairShortcutPosition.NEAR_QUICK_APPS, settings.splitPairShortcutPosition)
        assertEquals(NavAllAppsBehavior.DEFAULT_LAUNCHER_FIRST, settings.allAppsBehavior)
        assertEquals(NavBarAlignment.LEFT_CORNER, settings.barAlignment)
        assertTrue(settings.showAllAppsButton)
        assertEquals(4, settings.recentAppsCount)
        assertEquals(NavVisibilityMode.AUTO_PEEK_SLIM, settings.visibilityMode)
        assertTrue(settings.autoDodgeKeyboard)
        assertTrue(settings.doubleTapRecentsSwitch)
        assertEquals(NavHomeLongPressAction.NOTIFICATIONS, settings.homeLongPressAction)
    }

    @Test
    fun `transparent bar helper handles both TRANSPARENT mode and 0 percent opacity`() {
        assertTrue(NavSettings(themeMode = NavThemeMode.TRANSPARENT, bgOpacityPercent = 50).isFullyTransparentBar())
        assertTrue(NavSettings(themeMode = NavThemeMode.DARK_COCKPIT, bgOpacityPercent = 0).isFullyTransparentBar())
        assertFalse(NavSettings(themeMode = NavThemeMode.DARK_COCKPIT, bgOpacityPercent = 40).isFullyTransparentBar())
    }

    @Test
    fun `normalized clamps recent apps count and allows 0 percent opacity`() {
        assertEquals(0, NavSettings(recentAppsCount = -1).normalized().recentAppsCount)
        assertEquals(3, NavSettings(recentAppsCount = 2).normalized().recentAppsCount)
        assertEquals(4, NavSettings(recentAppsCount = 8).normalized().recentAppsCount)

        val extreme = NavSettings(
            barThicknessDp = 200,
            iconSizeDp = 5,
            bgOpacityPercent = -20,
            buttonSpacingDp = 0,
            autoHideDelaySec = 99,
            clockFlipIntervalSec = 100
        ).normalized()

        assertEquals(NavSettings.MAX_THICKNESS_DP, extreme.barThicknessDp)
        assertEquals(NavSettings.MIN_ICON_SIZE_DP, extreme.iconSizeDp)
        assertEquals(0, extreme.bgOpacityPercent)
        assertEquals(NavSettings.MIN_SPACING_DP, extreme.buttonSpacingDp)
        assertEquals(NavSettings.MAX_AUTO_HIDE_SEC, extreme.autoHideDelaySec)
        assertEquals(NavSettings.MAX_CLOCK_FLIP_SEC, extreme.clockFlipIntervalSec)
    }

    @Test
    fun `recent apps policy moves latest app to front, ignores systemui and self, and caps size`() {
        val ignored = setOf("vn.connectopen.nav", "com.android.launcher")
        var list = emptyList<String>()
        list = RecentAppsPolicy.recordOpenedApp(list, "com.google.android.apps.maps", 4, ignored)
        list = RecentAppsPolicy.recordOpenedApp(list, "vn.personal.vohradio", 4, ignored)
        list = RecentAppsPolicy.recordOpenedApp(list, "com.android.systemui", 4, ignored)
        list = RecentAppsPolicy.recordOpenedApp(list, "vn.connectopen.nav", 4, ignored)
        list = RecentAppsPolicy.recordOpenedApp(list, "com.google.android.youtube", 4, ignored)
        list = RecentAppsPolicy.recordOpenedApp(list, "com.spotify.music", 4, ignored)
        list = RecentAppsPolicy.recordOpenedApp(list, "com.waze", 4, ignored)
        list = RecentAppsPolicy.recordOpenedApp(list, "vn.personal.vohradio", 4, ignored)

        assertEquals(
            listOf(
                "vn.personal.vohradio",
                "com.waze",
                "com.spotify.music",
                "com.google.android.youtube"
            ),
            list
        )
    }

    @Test
    fun `mergeWithSeeds fills remaining slots from installed car apps`() {
        val merged = RecentAppsPolicy.mergeWithSeeds(
            recent = listOf("com.custom.dashcam"),
            installedLaunchables = listOf(
                "com.custom.dashcam",
                "com.google.android.apps.maps",
                "vn.personal.vohradio",
                "com.google.android.youtube",
                "com.random.tool"
            ),
            maxCount = 4
        )
        assertEquals(
            listOf(
                "com.custom.dashcam",
                "com.google.android.apps.maps",
                "vn.personal.vohradio",
                "com.google.android.youtube"
            ),
            merged
        )
    }

    @Test
    fun `pinned apps policy preserves custom order, swaps duplicates, and moves cleanly`() {
        val installed = listOf(
            "com.google.android.apps.maps",
            "vn.personal.vohradio",
            "com.google.android.youtube",
            "com.spotify.music",
            "com.waze"
        )
        val seeded = RecentAppsPolicy.resolvePinnedApps(
            pinned = emptyList(),
            hasCustomizedPinned = false,
            installedLaunchables = installed,
            maxCount = 4
        )
        assertEquals(4, seeded.size)

        var custom = RecentAppsPolicy.replacePinnedAppAt(seeded, 0, "com.waze", 4)
        assertEquals("com.waze", custom[0])

        custom = RecentAppsPolicy.movePinnedApp(custom, 0, 1)
        assertEquals("com.waze", custom[1])

        val resolved = RecentAppsPolicy.resolvePinnedApps(
            pinned = listOf("com.waze", "com.removed.app", "vn.personal.vohradio"),
            hasCustomizedPinned = true,
            installedLaunchables = installed,
            maxCount = 4
        )
        assertEquals(listOf("com.waze", "vn.personal.vohradio"), resolved)
    }

    @Test
    fun `split pair policy selects Maps and FM Connect automatically and honors custom distinct pair`() {
        val installed = listOf(
            "com.google.android.youtube",
            "vn.personal.vohradio",
            "com.google.android.apps.maps",
            "com.spotify.music"
        )
        val auto = RecentAppsPolicy.resolveSplitPair(
            primaryPkg = null,
            secondaryPkg = null,
            hasCustomizedPair = false,
            installedLaunchables = installed
        )
        assertEquals("com.google.android.apps.maps", auto.first)
        assertEquals("vn.personal.vohradio", auto.second)

        val custom = RecentAppsPolicy.resolveSplitPair(
            primaryPkg = "com.google.android.apps.maps",
            secondaryPkg = "com.google.android.youtube",
            hasCustomizedPair = true,
            installedLaunchables = installed
        )
        assertEquals("com.google.android.apps.maps", custom.first)
        assertEquals("com.google.android.youtube", custom.second)

        val dedup = RecentAppsPolicy.resolveSplitPair(
            primaryPkg = "com.google.android.apps.maps",
            secondaryPkg = "com.google.android.apps.maps",
            hasCustomizedPair = true,
            installedLaunchables = installed
        )
        assertEquals("com.google.android.apps.maps", dedup.first)
        assertEquals("vn.personal.vohradio", dedup.second)
    }

    @Test
    fun `half hour speech policy speaks only at minute 30 once per slot and skips full hour 00`() {
        val slot2230 = SpeechTimePolicy.buildSlotKey(2026, 362, 22, 30)
        val slot2300 = SpeechTimePolicy.buildSlotKey(2026, 362, 23, 0)

        assertFalse(SpeechTimePolicy.shouldSpeakHalfHour(0, slot2300, null))
        assertFalse(SpeechTimePolicy.shouldSpeakHalfHour(29, "2026-362-22-29", null))
        assertFalse(SpeechTimePolicy.shouldSpeakHalfHour(31, "2026-362-22-31", null))
        assertTrue(SpeechTimePolicy.shouldSpeakHalfHour(30, slot2230, null))
        assertFalse(SpeechTimePolicy.shouldSpeakHalfHour(30, slot2230, slot2230))

        assertEquals(
            "Bây giờ là 22 giờ 30 phút.",
            SpeechTimePolicy.formatSpokenTime(22, 30, isEnglish = false)
        )
        assertEquals(
            "It is 22:30.",
            SpeechTimePolicy.formatSpokenTime(22, 30, isEnglish = true)
        )
    }

    @Test
    fun `weekday color policy assigns Amber for Mon-Fri, Green for Saturday, and Red for Sunday`() {
        assertEquals(WeekdayColorCategory.WEEKDAY_AMBER, ClockCyclePolicy.weekdayColorCategoryForDay(Calendar.TUESDAY))
        assertEquals(WeekdayColorCategory.SATURDAY_GREEN, ClockCyclePolicy.weekdayColorCategoryForDay(Calendar.SATURDAY))
        assertEquals(WeekdayColorCategory.SUNDAY_RED, ClockCyclePolicy.weekdayColorCategoryForDay(Calendar.SUNDAY))
        assertEquals(0xFFFBBF24.toInt(), ClockCyclePolicy.weekdayColorHex(WeekdayColorCategory.WEEKDAY_AMBER))
        assertEquals(0xFF4ADE80.toInt(), ClockCyclePolicy.weekdayColorHex(WeekdayColorCategory.SATURDAY_GREEN))
        assertEquals(0xFFF87171.toInt(), ClockCyclePolicy.weekdayColorHex(WeekdayColorCategory.SUNDAY_RED))
        assertEquals("T3", ClockCyclePolicy.weekdayPrefix(Calendar.TUESDAY, isEnglish = false))
        assertEquals("T7", ClockCyclePolicy.weekdayPrefix(Calendar.SATURDAY, isEnglish = false))
        assertEquals("CN", ClockCyclePolicy.weekdayPrefix(Calendar.SUNDAY, isEnglish = false))
    }

    @Test
    fun `holiday calendar resolves Lunar Tet with Mai and Dao emblems plus Solar VN and World holidays`() {
        val tet1 = HolidayCalendarPolicy.resolveHoliday(solarMonth = 2, solarDay = 17, lunarMonth = 1, lunarDay = 1)
        assertEquals("MÙNG 1 TẾT", tet1?.titleVi)
        assertEquals(HolidayEmblem.MAI_BLOSSOM, tet1?.leftEmblem)
        assertEquals(HolidayEmblem.DAO_BLOSSOM, tet1?.rightEmblem)

        val tetEve = HolidayCalendarPolicy.resolveHoliday(
            solarMonth = 2, solarDay = 16, lunarMonth = 12, lunarDay = 29, isLunarNewYearsEve = true
        )
        assertEquals("GIAO THỪA", tetEve?.titleVi)

        val sep2 = HolidayCalendarPolicy.resolveHoliday(solarMonth = 9, solarDay = 2, lunarMonth = 7, lunarDay = 21)
        assertEquals("QUỐC KHÁNH 2/9", sep2?.titleVi)
        assertEquals(HolidayEmblem.VN_FLAG, sep2?.leftEmblem)

        val midAutumn = HolidayCalendarPolicy.resolveHoliday(solarMonth = 9, solarDay = 25, lunarMonth = 8, lunarDay = 15)
        assertEquals(HolidayEmblem.MID_AUTUMN_MOON, midAutumn?.leftEmblem)

        val xmas = HolidayCalendarPolicy.resolveHoliday(solarMonth = 12, solarDay = 25, lunarMonth = 11, lunarDay = 17)
        assertEquals(HolidayEmblem.PINE_TREE, xmas?.leftEmblem)
        assertEquals(HolidayEmblem.SNOWFLAKE, xmas?.rightEmblem)

        val normal = HolidayCalendarPolicy.resolveHoliday(solarMonth = 12, solarDay = 29, lunarMonth = 11, lunarDay = 21)
        assertNull(normal)
    }

    @Test
    fun `smart top banner prioritizes new road first then alternates cleanly with holiday`() {
        val tet = HolidayCalendarPolicy.resolveHoliday(2, 17, 1, 1)
        // New road always takes priority even during holiday flip phase
        val freshRoad = ClockCyclePolicy.resolveTopBanner(
            mode = TopBannerMode.SMART_AUTO,
            roadName = "PHẠM VĂN ĐỒNG · THỦ ĐỨC",
            holiday = tet,
            preferHolidayPhase = true,
            roadRecentlyChanged = true,
            isEnglish = false
        )
        assertEquals(TopBannerSlotType.ROAD, freshRoad.type)
        assertEquals("PHẠM VĂN ĐỒNG · THỦ ĐỨC", freshRoad.text)

        // After road dwell window, holiday phase displays Mai/Dao Tet emblem
        val holidayPhase = ClockCyclePolicy.resolveTopBanner(
            mode = TopBannerMode.SMART_AUTO,
            roadName = "PHẠM VĂN ĐỒNG · THỦ ĐỨC",
            holiday = tet,
            preferHolidayPhase = true,
            roadRecentlyChanged = false,
            isEnglish = false
        )
        assertEquals(TopBannerSlotType.HOLIDAY, holidayPhase.type)
        assertEquals("MÙNG 1 TẾT", holidayPhase.text)
        assertEquals(HolidayEmblem.MAI_BLOSSOM, holidayPhase.leftEmblem)

        // OFF forces 1-tier clock-only layout
        val off = ClockCyclePolicy.resolveTopBanner(
            mode = TopBannerMode.OFF,
            roadName = "PHẠM VĂN ĐỒNG · THỦ ĐỨC",
            holiday = tet,
            preferHolidayPhase = true,
            roadRecentlyChanged = false,
            isEnglish = false
        )
        assertEquals(TopBannerSlotType.NONE, off.type)
    }

    @Test
    fun `road location formatter trims Vietnamese prefixes, ignores unnamed road, and parses Nominatim`() {
        val formatted = RoadLocationFormatter.formatCompactUpper(
            road = "Đường Phạm Văn Đồng",
            locality = "Phường Linh Tây",
            districtOrCity = "Thành phố Thủ Đức",
            province = "TP. Hồ Chí Minh"
        )
        assertEquals("PHẠM VĂN ĐỒNG · THỦ ĐỨC", formatted)

        val nominatimJson = """
            {
              "address": {
                "road": "Unnamed Road",
                "suburb": "Phường Linh Xuân",
                "city_district": "Quận Thủ Đức"
              }
            }
        """.trimIndent()
        assertEquals("LINH XUÂN · THỦ ĐỨC", RoadLocationFormatter.parseNominatimJson(nominatimJson))

        // Distance throttle checks 80m and 12s minimum (0.0005 deg ~ 78m -> false, 0.004 deg ~ 620m -> true)
        assertFalse(RoadLocationFormatter.shouldFetchNewRoad(10.8, 106.7, 10.8005, 106.7005, 100_000L, 125_000L))
        assertTrue(RoadLocationFormatter.shouldFetchNewRoad(10.8, 106.7, 10.804, 106.704, 100_000L, 125_000L))
    }

    @Test
    fun `github update checker parses newer release and strips markdown and technical filenames`() {
        val json = """
            {
              "tag_name": "v1.9.0",
              "html_url": "https://github.com/yeusaigon/Navigation-Auto-connect/releases/tag/v1.9.0",
              "body": "## What's New\n- **Đồng hồ mới** rõ hơn trên xe\n- Sửa lỗi `CarNavAccessibilityService.kt`\n- SHA-256: abc123",
              "assets": [
                {"name": "Nav-Connect_v1.9.0.apk", "browser_download_url": "https://github.com/yeusaigon/Navigation-Auto-connect/releases/download/v1.9.0/app.apk"}
              ]
            }
        """.trimIndent()
        val parsed = GitHubUpdateChecker.parseReleaseJson(json, "1.8.0")
        assertNotNull(parsed)
        assertEquals("1.9.0", parsed?.latestVersion)
        assertEquals("• Đồng hồ mới rõ hơn trên xe", parsed?.releaseNotes)
        assertTrue(parsed?.downloadUrl?.endsWith("app.apk") == true)

        assertNull(GitHubUpdateChecker.parseReleaseJson(json, "1.9.0"))

        assertTrue(GitHubUpdateChecker.isNewerVersion("11", "1.9.0"))
        assertTrue(GitHubUpdateChecker.isNewerVersion("12", "11"))
        assertFalse(GitHubUpdateChecker.isNewerVersion("11", "11"))
    }

    @Test
    fun `resolveSplitPairs yields 3 distinct car pairs by default and supports adding 4th`() {
        val installed = listOf(
            "com.google.android.apps.maps",
            "com.google.android.youtube",
            "vn.personal.vohradio",
            "com.spotify.music",
            "com.zing.mp3"
        )
        val resolved = RecentAppsPolicy.resolveSplitPairs(
            pairs = emptyList(),
            hasCustomizedPairs = false,
            legacyPrimaryPkg = null,
            legacySecondaryPkg = null,
            hasLegacyCustomized = false,
            installedLaunchables = installed
        )
        assertEquals(3, resolved.size)
        assertTrue(resolved.all { it.isComplete })
        assertEquals(3, resolved.map { it.primaryPkg to it.secondaryPkg }.distinct().size)

        val encoded = RecentAppsPolicy.serializeSplitPairs(resolved)
        val decoded = RecentAppsPolicy.parseSplitPairs(encoded)
        assertEquals(resolved, decoded)

        val four = RecentAppsPolicy.addSplitPairSlot(resolved, installed)
        assertEquals(4, four.size)
        assertTrue(four.last().isComplete)
        assertEquals(4, four.map { it.primaryPkg to it.secondaryPkg }.distinct().size)

        val updated = RecentAppsPolicy.updateSplitPairAt(
            four,
            index = 1,
            primaryPkg = "com.spotify.music",
            secondaryPkg = "vn.personal.vohradio"
        )
        assertEquals(SplitAppPair("com.spotify.music", "vn.personal.vohradio"), updated[1])
    }

    @Test
    fun `compact date formats ddMM for narrow left or right vertical edge`() {
        val cal = Calendar.getInstance().apply {
            set(2026, Calendar.DECEMBER, 29, 18, 0, 0)
        }
        assertEquals("29/12", ClockCyclePolicy.formatCompactDate(cal.timeInMillis))
    }

    @Test
    fun `backup codec round-trips all settings, split pairs, pinned apps, and auto-hide apps`() {
        val original = NavBackupBundle(
            settings = NavSettings(
                iconPack = NavIconPack.CYBER_HUD,
                dockEdge = NavDockEdge.BOTTOM,
                autoLaunchPairOnBoot = true,
                bootLaunchDelaySec = 10,
                drivingFatigueReminderEnabled = true,
                drivingFatigueMinutes = 120,
                autoHideByAppEnabled = true
            ),
            pinnedApps = listOf("com.google.android.apps.maps", "vn.personal.vohradio"),
            pinnedCustomized = true,
            splitPairs = listOf(
                SplitAppPair("com.google.android.apps.maps", "com.google.android.youtube"),
                SplitAppPair("com.google.android.apps.maps", "vn.personal.vohradio"),
                SplitAppPair("com.google.android.youtube", "com.spotify.music")
            ),
            splitPairsCustomized = true,
            autoHideApps = listOf("com.example.camera360", "com.example.reverse")
        )
        val json = NavBackupCodec.exportToJson(original)
        val restored = NavBackupCodec.importFromJson(json)
        assertNotNull(restored)
        assertEquals(original.settings, restored?.settings)
        assertEquals(original.pinnedApps, restored?.pinnedApps)
        assertEquals(original.splitPairs, restored?.splitPairs)
        assertEquals(original.autoHideApps, restored?.autoHideApps)
        assertNull(NavBackupCodec.importFromJson("not valid json"))
    }

    @Test
    fun `driving fatigue tracker speaks 2h break reminder and resets after 10 min rest`() {
        val t0 = 1_700_000_000_000L
        var session = DrivingFatiguePolicy.onLocationSample(
            state = DrivingFatiguePolicy.SessionState(),
            lat = 10.80,
            lng = 106.70,
            hasSpeed = true,
            speedMps = 8.0f, // ~29 km/h
            nowMs = t0
        )
        assertEquals(0, session.continuousMinutesAt(t0))

        // Continuous driving for 116 minutes (periodic GPS updates + brief 3-min traffic stop)
        for (min in 5..115 step 5) {
            session = DrivingFatiguePolicy.onLocationSample(
                state = session,
                lat = 10.80 + min * 0.001,
                lng = 106.70 + min * 0.001,
                hasSpeed = true,
                speedMps = 12.0f,
                nowMs = t0 + min * 60_000L
            )
        }
        val t116Move = t0 + 116 * 60_000L
        session = DrivingFatiguePolicy.onLocationSample(session, 10.92, 106.82, true, 12.0f, t116Move)
        val t119Check = t0 + 119 * 60_000L
        val (s119, msg119) = DrivingFatiguePolicy.evaluateReminder(session, true, 120, t119Check, isEnglish = false)
        assertNull(msg119)

        // At 120 minutes, gentle Vietnamese reminder fires
        val t120Check = t0 + 120 * 60_000L
        val (s120, msg120) = DrivingFatiguePolicy.evaluateReminder(s119, true, 120, t120Check, isEnglish = false)
        assertEquals("Bạn đã lái xe liên tục 2 giờ. Nên dừng nghỉ giải lao.", msg120)

        // Next minute (121m) does not repeat immediately
        val (s121, msg121) = DrivingFatiguePolicy.evaluateReminder(s120, true, 120, t0 + 121 * 60_000L, isEnglish = false)
        assertNull(msg121)

        // Resting stationary >= 10 minutes resets session cleanly
        val (sReset, msgAfterRest) = DrivingFatiguePolicy.evaluateReminder(
            s121,
            true,
            120,
            t116Move + DrivingFatiguePolicy.REST_RESET_IDLE_MS,
            isEnglish = false
        )
        assertNull(msgAfterRest)
        assertNull(sReset.drivingStartMs)
    }

    @Test
    fun `accurate clock sync resolves 24h time from monotonic anchor and parses NTP packet`() {
        val anchor = TimeAnchor(
            serverEpochMs = 1_775_829_060_000L, // 2026-04-10 20:51:00 GMT+7
            elapsedRealtimeMs = 10_000L,
            source = "NTP:time.google.com"
        )
        // Even if system head-unit clock is off by -12 hours, accurate clock shows 20:51 GMT+7 in 24h format
        val nowMs = AccurateClockSync.resolveNowMs(anchor, currentElapsedMs = 70_000L, systemNowMs = 1000L)
        assertEquals(1_775_829_120_000L, nowMs)
        val tz = TimeZone.getTimeZone("Asia/Ho_Chi_Minh")
        assertEquals("20:52", ClockCyclePolicy.formatDigitalTime(nowMs, use24Hour = true, timeZone = tz))
        assertEquals("08:52", ClockCyclePolicy.formatDigitalTime(nowMs, use24Hour = false, timeZone = tz))

        val vnResolved = ClockCyclePolicy.resolveTimeZone(
            mode = ClockTimeZoneMode.SMART_VIETNAM_AUTO,
            countryCode = "VN",
            isVietnameseLocale = false
        )
        assertEquals("Asia/Ho_Chi_Minh", vnResolved.id)

        // Verify 48-byte NTP transmit timestamp decoding
        val fakePacket = ByteArray(48)
        val ntpSeconds = (1_775_829_060L + 2_208_988_800L)
        fakePacket[40] = ((ntpSeconds shr 24) and 0xFF).toByte()
        fakePacket[41] = ((ntpSeconds shr 16) and 0xFF).toByte()
        fakePacket[42] = ((ntpSeconds shr 8) and 0xFF).toByte()
        fakePacket[43] = (ntpSeconds and 0xFF).toByte()
        val parsed = AccurateClockSync.parseNtpTransmitTimestampMs(fakePacket)
        assertEquals(1_775_829_060_000L, parsed)
    }

    @Test
    fun `github updater extracts redirect tag and apk url cleanly`() {
        assertEquals(
            "v14",
            GitHubUpdateChecker.extractTagFromLocationUrl("https://github.com/yeusaigon/Navigation-Auto-connect/releases/tag/v14")
        )
        val html = """<a href="/yeusaigon/Navigation-Auto-connect/releases/download/v14/Nav-Connect_2026-12-29_v14_release.apk">APK</a>"""
        assertEquals(
            "https://github.com/yeusaigon/Navigation-Auto-connect/releases/download/v14/Nav-Connect_2026-12-29_v14_release.apk",
            GitHubUpdateChecker.extractApkUrlFromExpandedAssetsHtml(html)
        )
    }

    @Test
    fun `location fusion rejects coarse cell jumps over fresh GPS and filters lot codes like DN6`() {
        val baseTime = 1_775_829_060_000L
        assertFalse(
            RoadLocationFormatter.isBetterLocation(
                candAccuracyM = 350f,
                candTimeMs = baseTime + 10_000L,
                candIsHighPrecisionProvider = false,
                bestAccuracyM = 12f,
                bestTimeMs = baseTime,
                bestIsHighPrecisionProvider = true
            )
        )
        assertTrue(
            RoadLocationFormatter.isBetterLocation(
                candAccuracyM = 8f,
                candTimeMs = baseTime + 5_000L,
                candIsHighPrecisionProvider = true,
                bestAccuracyM = 180f,
                bestTimeMs = baseTime,
                bestIsHighPrecisionProvider = false
            )
        )
        assertEquals(
            "HỒ CHÍ MINH",
            RoadLocationFormatter.formatCompactUpper(
                road = "DN6",
                locality = null,
                districtOrCity = "Hồ Chí Minh",
                isRoadFromFeatureName = true
            )
        )
        assertEquals(
            "PHAN VĂN HỚN · HỒ CHÍ MINH",
            RoadLocationFormatter.formatCompactUpper(
                road = "Đường Phan Văn Hớn",
                locality = null,
                districtOrCity = "Hồ Chí Minh",
                isRoadFromFeatureName = false
            )
        )
    }

    @Test
    fun `v17 allows ultra-slim 22dp bar and persists independent ClockPosition in backup`() {
        assertEquals(22, NavSettings.MIN_THICKNESS_DP)
        assertEquals(14, NavSettings.MIN_ICON_SIZE_DP)
        assertEquals(4, NavSettings.MIN_SPACING_DP)
        assertEquals(6, ClockPosition.entries.size)

        val slim = NavSettings(
            barThicknessDp = 22,
            iconSizeDp = 14,
            buttonSpacingDp = 4,
            clockPosition = ClockPosition.TOP_CENTER,
            clockFloatingX = 180,
            clockFloatingY = 28
        ).normalized()
        assertEquals(22, slim.barThicknessDp)
        assertEquals(14, slim.iconSizeDp)
        assertEquals(4, slim.buttonSpacingDp)
        assertEquals(ClockPosition.TOP_CENTER, slim.clockPosition)

        val json = NavBackupCodec.exportToJson(
            NavBackupBundle(
                settings = slim,
                pinnedApps = emptyList(),
                pinnedCustomized = false,
                splitPairs = emptyList(),
                splitPairsCustomized = false,
                autoHideApps = emptyList()
            )
        )
        val restored = NavBackupCodec.importFromJson(json)
        assertEquals(ClockPosition.TOP_CENTER, restored?.settings?.clockPosition)
        assertEquals(180, restored?.settings?.clockFloatingX)
        assertEquals(28, restored?.settings?.clockFloatingY)

        // Legacy backup JSON without clockPosition defaults safely to BOTTOM_RIGHT
        val legacyJson = """{"app":"vn.connectopen.nav","settings":{"showClock":true}}"""
        val legacyRestored = NavBackupCodec.importFromJson(legacyJson)
        assertEquals(ClockPosition.BOTTOM_RIGHT, legacyRestored?.settings?.clockPosition)
    }

    @Test
    fun `v18 dockBounceEnabled defaults true and round-trips through backup JSON`() {
        assertTrue(NavSettings().dockBounceEnabled)
        val custom = NavSettings(dockBounceEnabled = false).normalized()
        assertFalse(custom.dockBounceEnabled)
        val json = NavBackupCodec.exportToJson(
            NavBackupBundle(
                settings = custom,
                pinnedApps = emptyList(),
                pinnedCustomized = false,
                splitPairs = emptyList(),
                splitPairsCustomized = false,
                autoHideApps = emptyList()
            )
        )
        val restored = NavBackupCodec.importFromJson(json)
        assertEquals(false, restored?.settings?.dockBounceEnabled)
    }

    @Test
    fun `v20 CarAppFilterPolicy auto-filters car apps, honors overrides, and serializes widgets`() {
        assertTrue(CarAppFilterPolicy.isAutoCarApp("com.google.android.apps.maps", "Maps"))
        assertTrue(CarAppFilterPolicy.isAutoCarApp("vn.personal.vohradio", "FM Connect"))
        assertTrue(CarAppFilterPolicy.isAutoCarApp("cn.manstep.phonemirrorBox", "AutoKit"))
        assertFalse(CarAppFilterPolicy.isAutoCarApp("com.google.android.calculator", "Calculator"))
        assertFalse(CarAppFilterPolicy.isAutoCarApp("com.android.stk", "SIM Toolkit"))

        // Manual overrides beat auto-filter cleanly
        assertTrue(
            CarAppFilterPolicy.shouldDisplayInDrawer(
                packageName = "com.google.android.calculator",
                label = "Calculator",
                autoFilterEnabled = true,
                manualShown = setOf("com.google.android.calculator"),
                manualHidden = emptySet()
            )
        )
        assertFalse(
            CarAppFilterPolicy.shouldDisplayInDrawer(
                packageName = "com.google.android.apps.maps",
                label = "Maps",
                autoFilterEnabled = true,
                manualShown = emptySet(),
                manualHidden = setOf("com.google.android.apps.maps")
            )
        )

        val widgets = listOf(
            LauncherWidgetEntry(appWidgetId = 12, widthDp = 340, heightDp = 96),
            LauncherWidgetEntry(appWidgetId = 18, widthDp = 240, heightDp = 120)
        )
        val encoded = CarAppFilterPolicy.serializeWidgets(widgets)
        val decoded = CarAppFilterPolicy.parseWidgets(encoded)
        assertEquals(widgets, decoded)
    }

    @Test
    fun `v21 HomeLauncherPolicy resolves day phases, 2-level locality, free 8x4 grid swap, and split maps uri`() {
        assertEquals(vn.connectopen.nav.data.DayPhase.DAWN, vn.connectopen.nav.data.HomeLauncherPolicy.resolveDayPhase(6, 15))
        assertEquals(vn.connectopen.nav.data.DayPhase.NOON, vn.connectopen.nav.data.HomeLauncherPolicy.resolveDayPhase(12, 0))
        assertEquals(vn.connectopen.nav.data.DayPhase.SUNSET, vn.connectopen.nav.data.HomeLauncherPolicy.resolveDayPhase(17, 45))
        assertEquals(vn.connectopen.nav.data.DayPhase.NIGHT, vn.connectopen.nav.data.HomeLauncherPolicy.resolveDayPhase(21, 30))
        assertTrue(vn.connectopen.nav.data.HomeLauncherPolicy.isDarkDialForPhase(vn.connectopen.nav.data.DayPhase.NIGHT))
        assertFalse(vn.connectopen.nav.data.HomeLauncherPolicy.isDarkDialForPhase(vn.connectopen.nav.data.DayPhase.NOON))

        assertEquals(
            "Phường Sài Gòn, TP. Hồ Chí Minh",
            vn.connectopen.nav.data.HomeLauncherPolicy.formatTwoLevelLocality(
                subLocality = "Phường Sài Gòn",
                districtOrCity = null,
                province = "Thành phố Hồ Chí Minh",
                twoLevel = true
            )
        )
        assertEquals(
            "Đồng Nai",
            vn.connectopen.nav.data.HomeLauncherPolicy.formatTwoLevelLocality(
                subLocality = "Phường Trảng Dài",
                districtOrCity = "Thành phố Biên Hòa",
                province = "Tỉnh Đồng Nai",
                twoLevel = false
            )
        )

        val grid = listOf(
            vn.connectopen.nav.data.HomeAppPlacement("com.a", 0, 0),
            vn.connectopen.nav.data.HomeAppPlacement("com.b", 0, 1),
            vn.connectopen.nav.data.HomeAppPlacement("com.c", 1, 0)
        )
        val swapped = vn.connectopen.nav.data.HomeLauncherPolicy.moveOrSwap(grid, "com.a", 0, 1)
        assertEquals(1, swapped.first { it.packageName == "com.a" }.row)
        assertEquals(0, swapped.first { it.packageName == "com.b" }.row)
        val moved = vn.connectopen.nav.data.HomeLauncherPolicy.moveOrSwap(swapped, "com.c", 7, 2)
        assertEquals(7, moved.first { it.packageName == "com.c" }.col)
        assertEquals(2, moved.first { it.packageName == "com.c" }.row)

        val roundTrip = vn.connectopen.nav.data.HomeLauncherPolicy.parseGrid(
            vn.connectopen.nav.data.HomeLauncherPolicy.serializeGrid(moved)
        )
        assertEquals(moved, roundTrip)

        val nextFree = vn.connectopen.nav.data.HomeLauncherPolicy.findNextFreeCell(moved)
        assertNotNull(nextFree)
        assertEquals(0, nextFree?.first)
        assertEquals(2, nextFree?.second)

        assertTrue(
            vn.connectopen.nav.data.HomeLauncherPolicy.buildGoogleMapsNavUri("Trường ĐH Công nghiệp TP.HCM")
                .startsWith("google.navigation:q=")
        )
        assertEquals(
            "vn.personal.vohradio",
            vn.connectopen.nav.data.HomeLauncherPolicy.findBestFmPackage(
                listOf("com.google.android.apps.maps", "vn.personal.vohradio")
            )
        )
        assertEquals(
            vn.connectopen.nav.data.WeatherEffect.RAIN,
            vn.connectopen.nav.data.HomeLauncherPolicy.weatherEffectFromWmoCode(61).first
        )
        assertEquals(
            vn.connectopen.nav.data.WeatherEffect.STORM,
            vn.connectopen.nav.data.HomeLauncherPolicy.weatherEffectFromWmoCode(95).first
        )
    }

    @Test
    fun `v23 universal wallpaper and connectivity shortcuts round-trip and PA A drops bottom corner offset to 4dp when clock hidden`() {
        assertEquals(4, vn.connectopen.nav.data.WallpaperMode.entries.size)
        assertTrue(NavSettings().showConnectivityShortcuts)

        val custom = NavSettings(
            launcherWallpaperMode = vn.connectopen.nav.data.WallpaperMode.DYNAMIC_UNIVERSAL,
            showConnectivityShortcuts = false
        ).normalized()
        val json = NavBackupCodec.exportToJson(
            NavBackupBundle(
                settings = custom,
                pinnedApps = emptyList(),
                pinnedCustomized = false,
                splitPairs = emptyList(),
                splitPairsCustomized = false,
                autoHideApps = emptyList()
            )
        )
        val restored = NavBackupCodec.importFromJson(json)
        assertEquals(
            vn.connectopen.nav.data.WallpaperMode.DYNAMIC_UNIVERSAL,
            restored?.settings?.launcherWallpaperMode
        )
        assertEquals(false, restored?.settings?.showConnectivityShortcuts)

        // PA A: On Home when bottom-right clock hides, right dock slides flush to 4dp edge
        assertEquals(
            4,
            vn.connectopen.nav.data.HomeLauncherPolicy.resolveBottomCornerOffsetDp(
                clockVisibleNow = false,
                clockAtThisCorner = true,
                measuredClockWidthDp = 180
            )
        )
        // On Maps/apps when clock reappears, right dock clears the measured clock width + 6dp
        assertEquals(
            186,
            vn.connectopen.nav.data.HomeLauncherPolicy.resolveBottomCornerOffsetDp(
                clockVisibleNow = true,
                clockAtThisCorner = true,
                measuredClockWidthDp = 180
            )
        )
        // Fallback width when clock not measured yet
        assertEquals(
            202,
            vn.connectopen.nav.data.HomeLauncherPolicy.resolveBottomCornerOffsetDp(
                clockVisibleNow = true,
                clockAtThisCorner = true,
                measuredClockWidthDp = 0
            )
        )
        // Opposite corner stays flush at 4dp
        assertEquals(
            4,
            vn.connectopen.nav.data.HomeLauncherPolicy.resolveBottomCornerOffsetDp(
                clockVisibleNow = true,
                clockAtThisCorner = false,
                measuredClockWidthDp = 180
            )
        )
    }

    @Test
    fun `v24 welcomeAudioEnabled defaults true at 30s, clamps delay safely, and round-trips in backup`() {
        val defaults = NavSettings()
        assertTrue(defaults.welcomeAudioEnabled)
        assertEquals(30, defaults.welcomeAudioDelaySec)
        assertEquals(10, NavSettings(welcomeAudioDelaySec = 1).normalized().welcomeAudioDelaySec)
        assertEquals(90, NavSettings(welcomeAudioDelaySec = 300).normalized().welcomeAudioDelaySec)

        val custom = NavSettings(welcomeAudioEnabled = false, welcomeAudioDelaySec = 45).normalized()
        val json = NavBackupCodec.exportToJson(
            NavBackupBundle(
                settings = custom,
                pinnedApps = emptyList(),
                pinnedCustomized = false,
                splitPairs = emptyList(),
                splitPairsCustomized = false,
                autoHideApps = emptyList()
            )
        )
        val restored = NavBackupCodec.importFromJson(json)
        assertEquals(false, restored?.settings?.welcomeAudioEnabled)
        assertEquals(45, restored?.settings?.welcomeAudioDelaySec)
    }

    @Test
    fun `v26 wifiOfflineReminderEnabled defaults true and round-trips in backup`() {
        assertTrue(NavSettings().wifiOfflineReminderEnabled)
        val custom = NavSettings(wifiOfflineReminderEnabled = false).normalized()
        val json = NavBackupCodec.exportToJson(
            NavBackupBundle(
                settings = custom,
                pinnedApps = emptyList(),
                pinnedCustomized = false,
                splitPairs = emptyList(),
                splitPairsCustomized = false,
                autoHideApps = emptyList()
            )
        )
        val restored = NavBackupCodec.importFromJson(json)
        assertEquals(false, restored?.settings?.wifiOfflineReminderEnabled)
    }

    @Test
    fun `v27 split ratio defaults to 70-30, prioritizes Maps in primary slot, and computes safe divider target`() {
        assertEquals(vn.connectopen.nav.data.NavSplitRatioMode.MAPS_70_30, NavSettings().splitRatioMode)

        assertTrue(RecentAppsPolicy.isMapPackage("com.google.android.apps.maps"))
        assertTrue(RecentAppsPolicy.isMapPackage("vn.vietmap.live"))
        assertTrue(RecentAppsPolicy.isMapPackage("com.waze"))
        assertFalse(RecentAppsPolicy.isMapPackage("vn.personal.vohradio"))

        // Swaps so Maps always opens in primary (70%) slot
        assertEquals(
            "com.google.android.apps.maps" to "vn.personal.vohradio",
            RecentAppsPolicy.orderPairPrioritizingMap("vn.personal.vohradio", "com.google.android.apps.maps")
        )
        assertEquals(
            "vn.vietmap.live" to "com.google.android.youtube",
            RecentAppsPolicy.orderPairPrioritizingMap("vn.vietmap.live", "com.google.android.youtube")
        )

        // Divider target calculation (1280px landscape head unit)
        assertEquals(
            896,
            RecentAppsPolicy.computeSplitDividerTarget(1280, 640, vn.connectopen.nav.data.NavSplitRatioMode.MAPS_70_30)
        )
        assertEquals(
            768,
            RecentAppsPolicy.computeSplitDividerTarget(1280, 640, vn.connectopen.nav.data.NavSplitRatioMode.MAPS_60_40)
        )
        assertNull(
            RecentAppsPolicy.computeSplitDividerTarget(1280, 640, vn.connectopen.nav.data.NavSplitRatioMode.BALANCED_50_50)
        )

        val custom = NavSettings(splitRatioMode = vn.connectopen.nav.data.NavSplitRatioMode.MAPS_60_40).normalized()
        val json = NavBackupCodec.exportToJson(
            NavBackupBundle(
                settings = custom,
                pinnedApps = emptyList(),
                pinnedCustomized = false,
                splitPairs = emptyList(),
                splitPairsCustomized = false,
                autoHideApps = emptyList()
            )
        )
        val restored = NavBackupCodec.importFromJson(json)
        assertEquals(
            vn.connectopen.nav.data.NavSplitRatioMode.MAPS_60_40,
            restored?.settings?.splitRatioMode
        )
    }

    @Test
    fun `v28 road speech policy announces new streets, enforces 60m repeat, and avoids double prefix`() {
        val t0 = 1_700_000_000_000L
        assertTrue(vn.connectopen.nav.data.RoadSpeechPolicy.shouldSpeakRoad("Phạm Văn Đồng", null, 0L, t0))
        // Same street within 60 minutes -> muted
        assertFalse(
            vn.connectopen.nav.data.RoadSpeechPolicy.shouldSpeakRoad(
                "Đường Phạm Văn Đồng",
                "Phạm Văn Đồng",
                t0,
                t0 + 59 * 60_000L
            )
        )
        // Same street after 60 minutes -> repeat once
        assertTrue(
            vn.connectopen.nav.data.RoadSpeechPolicy.shouldSpeakRoad(
                "Phạm Văn Đồng",
                "Phạm Văn Đồng",
                t0,
                t0 + 60 * 60_000L
            )
        )
        // Entering a new street -> speaks immediately
        assertTrue(
            vn.connectopen.nav.data.RoadSpeechPolicy.shouldSpeakRoad(
                "Phan Văn Hớn",
                "Phạm Văn Đồng",
                t0,
                t0 + 2 * 60_000L
            )
        )
        assertFalse(vn.connectopen.nav.data.RoadSpeechPolicy.shouldSpeakRoad("   ", "Phạm Văn Đồng", t0, t0))
        assertEquals(
            "Đang đi trên đường Phan Văn Hớn.",
            vn.connectopen.nav.data.RoadSpeechPolicy.formatSpokenRoad("Phan Văn Hớn", isEnglish = false)
        )
        assertEquals(
            "Đang đi trên Đại lộ Phạm Văn Đồng.",
            vn.connectopen.nav.data.RoadSpeechPolicy.formatSpokenRoad("Đại lộ Phạm Văn Đồng", isEnglish = false)
        )
        assertEquals(
            "Now on Phan Văn Hớn.",
            vn.connectopen.nav.data.RoadSpeechPolicy.formatSpokenRoad("Phan Văn Hớn", isEnglish = true)
        )

        // Backup round-trip for speakRoadChangesEnabled
        assertTrue(NavSettings().speakRoadChangesEnabled)
        val json = NavBackupCodec.exportToJson(
            NavBackupBundle(
                settings = NavSettings(speakRoadChangesEnabled = false).normalized(),
                pinnedApps = emptyList(),
                pinnedCustomized = false,
                splitPairs = emptyList(),
                splitPairsCustomized = false,
                autoHideApps = emptyList()
            )
        )
        assertEquals(false, NavBackupCodec.importFromJson(json)?.settings?.speakRoadChangesEnabled)
    }

    @Test
    fun `v28 split divider overshoot ladder and dual-window seam detection work safely`() {
        val t0 = RecentAppsPolicy.computeSplitDividerDragTarget(
            axisLengthPx = 1280,
            currentCenterPx = 640,
            mode = vn.connectopen.nav.data.NavSplitRatioMode.MAPS_70_30,
            attemptIndex = 0
        )
        val t2 = RecentAppsPolicy.computeSplitDividerDragTarget(
            axisLengthPx = 1280,
            currentCenterPx = 640,
            mode = vn.connectopen.nav.data.NavSplitRatioMode.MAPS_70_30,
            attemptIndex = 2
        )
        assertNotNull(t0)
        assertNotNull(t2)
        assertTrue(t0!! > 896 && t2!! > t0) // overshoots 70% slightly to clear 50/50 snap threshold
        assertFalse(
            RecentAppsPolicy.isDividerNearTargetRatio(
                1280,
                640,
                vn.connectopen.nav.data.NavSplitRatioMode.MAPS_70_30
            )
        )
        assertTrue(
            RecentAppsPolicy.isDividerNearTargetRatio(
                1280,
                880,
                vn.connectopen.nav.data.NavSplitRatioMode.MAPS_70_30
            )
        )

        // Side-by-side seam between two app windows (for firmwares missing TYPE_SPLIT_SCREEN_DIVIDER)
        val seam = RecentAppsPolicy.findSplitSeamBetweenWindows(
            appWindows = listOf(
                RecentAppsPolicy.RectLike(0, 0, 632, 720),
                RecentAppsPolicy.RectLike(648, 0, 1280, 720)
            ),
            screenW = 1280,
            screenH = 720,
            maxGapPx = 48
        )
        assertNotNull(seam)
        assertTrue(seam!!.isSideBySide)
        assertEquals(640, seam.seamCoordPx)
        assertEquals(360, seam.crossCoordPx)

        // Single fullscreen window returns null safely
        assertNull(
            RecentAppsPolicy.findSplitSeamBetweenWindows(
                appWindows = listOf(RecentAppsPolicy.RectLike(0, 0, 1280, 720)),
                screenW = 1280,
                screenH = 720
            )
        )
    }

    @Test
    fun `slim edge handle applies only when collapsed and docked to an edge`() {
        assertTrue(NavSettings(dockEdge = NavDockEdge.BOTTOM, isCollapsed = true).shouldUseSlimEdgeHandle())
        assertFalse(NavSettings(dockEdge = NavDockEdge.FLOATING, isCollapsed = true).shouldUseSlimEdgeHandle())
        assertFalse(NavSettings(dockEdge = NavDockEdge.BOTTOM, isCollapsed = false).shouldUseSlimEdgeHandle())
    }

    @Test
    fun `v29 major road filter rejects alleys and minor roads while translating English names to Vietnamese at 50 percent volume`() {
        assertEquals(0.5f, vn.connectopen.nav.data.RoadSpeechPolicy.ROAD_SPEECH_VOLUME_FRACTION, 0.001f)

        assertTrue(vn.connectopen.nav.data.MajorRoadPolicy.isMajorRoad("trunk", "road", "Quốc lộ 1"))
        assertTrue(vn.connectopen.nav.data.MajorRoadPolicy.isMajorRoad("primary", "road", "ĐT.763"))
        assertTrue(vn.connectopen.nav.data.MajorRoadPolicy.isMajorRoad("motorway", "road", "Long Thanh Expressway"))
        assertFalse(vn.connectopen.nav.data.MajorRoadPolicy.isMajorRoad("residential", "road", "Đường Số 5"))
        assertFalse(vn.connectopen.nav.data.MajorRoadPolicy.isMajorRoad("service_other", "service_road", "Hẻm 8 Đường số 3"))
        assertFalse(vn.connectopen.nav.data.MajorRoadPolicy.isMajorRoad(null, null, "Hẻm 42 Quốc lộ 1"))
        assertFalse(vn.connectopen.nav.data.MajorRoadPolicy.isMajorRoad(null, null, "123/4"))
        assertFalse(vn.connectopen.nav.data.MajorRoadPolicy.isMajorRoad("trunk", "road", "Ngã Tư Bình Triệu"))

        assertEquals(
            "Quốc lộ 1 A",
            vn.connectopen.nav.data.VietnamNavSpeechDictionary.normalizeRoadNameToVietnamese("National Highway 1A")
        )
        assertEquals(
            "Đường Dong Khoi",
            vn.connectopen.nav.data.VietnamNavSpeechDictionary.normalizeRoadNameToVietnamese("Dong Khoi Street")
        )
        assertEquals(
            "Đại lộ Le Loi",
            vn.connectopen.nav.data.VietnamNavSpeechDictionary.normalizeRoadNameToVietnamese("Le Loi Boulevard")
        )
        assertEquals(
            "Cao tốc Vo Nguyen Giap",
            vn.connectopen.nav.data.VietnamNavSpeechDictionary.normalizeRoadNameToVietnamese("Vo Nguyen Giap Expressway")
        )
        assertEquals(
            "Đường tỉnh 763",
            vn.connectopen.nav.data.VietnamNavSpeechDictionary.normalizeRoadNameToVietnamese("ĐT.763")
        )
        assertEquals(
            "Đang đi trên Quốc lộ 1.",
            vn.connectopen.nav.data.RoadSpeechPolicy.formatVietnameseMajorRoadSpeech("National Highway 1")
        )
        assertEquals(
            vn.connectopen.nav.data.RoadSpeechPolicy.normalizeKey("QL1"),
            vn.connectopen.nav.data.RoadSpeechPolicy.normalizeKey("National Highway 1")
        )
    }

    @Test
    fun `v29 trajectory Valhalla matcher and 100m turn confirmation ignore side-street noise`() {
        val valhallaJson = """
            {
              "edges": [
                {"use": "road", "road_class": "trunk", "length": 0.14, "names": ["QL.13", "Quốc lộ 13"]},
                {"use": "road", "road_class": "trunk", "length": 0.035, "names": ["Ngã Tư Bình Triệu"]}
              ],
              "matched_points": [
                {"type": "matched", "edge_index": 0},
                {"type": "matched", "edge_index": 1}
              ]
            }
        """.trimIndent()
        val parsed = vn.connectopen.nav.data.MajorRoadPolicy.parseValhallaTraceMajorRoadJson(valhallaJson)
        assertNotNull(parsed)
        assertTrue(parsed!!.isMajorRoad)
        assertEquals("Quốc lộ 13", parsed.streetName)

        val tracker = vn.connectopen.nav.data.RoadConfirmationTracker()
        // Moving along QL1 (~0m -> +115m): locks cleanly after >= 2 hits & >= 100m
        assertNull(tracker.onCandidateSample("Quốc lộ 1", true, 10.9278, 107.3765).newlyConfirmedToSpeak)
        val lock = tracker.onCandidateSample("Quốc lộ 1", true, 10.9278, 107.3776) // ~120m east
        assertEquals("Quốc lộ 1", lock.newlyConfirmedToSpeak)

        // Fleeting side street & intersection cross-street hit while staying straight -> stays quiet
        assertNull(tracker.onCandidateSample("Hẻm 8", false, 10.9278, 107.3780).newlyConfirmedToSpeak)
        assertNull(tracker.onCandidateSample("Đường tỉnh 763", true, 10.9278, 107.3782).newlyConfirmedToSpeak)
        assertNull(tracker.onCandidateSample("Quốc lộ 1", true, 10.9278, 107.3788).newlyConfirmedToSpeak)
        assertEquals("Quốc lộ 1", tracker.confirmedRoadName)

        // Actually turns onto ĐT.763 and drives ~50m -> not confirmed yet
        assertNull(tracker.onCandidateSample("Đường tỉnh 763", true, 10.9282, 107.3790).newlyConfirmedToSpeak)
        assertNull(tracker.onCandidateSample("Đường tỉnh 763", true, 10.92865, 107.3790).newlyConfirmedToSpeak)
        // Continues past 100m along ĐT.763 -> confirms and speaks!
        val turned = tracker.onCandidateSample("Đường tỉnh 763", true, 10.9293, 107.3790)
        assertEquals("Đường tỉnh 763", turned.newlyConfirmedToSpeak)
    }

    @Test
    fun `v30 multi-sensor fusion rejects perpendicular snaps, teleports, indoor Wi-Fi jitter and recalls offline spatial cache`() {
        val strongGnss = vn.connectopen.nav.data.HardwareTelemetrySnapshot(
            gnssSatellitesUsed = 8,
            gnssAvgCn0DbHz = 32f,
            compassHeadingDeg = 90f,
            wifiConnected = true,
            bluetoothCarConnected = true
        )
        val prev = vn.connectopen.nav.data.RoadTrackPoint(10.9278, 107.3765, accuracyM = 10f, timeMs = 10_000L)

        // Coarse cell/Wi-Fi jump (95m) blocked while 8 GNSS satellites are locked
        assertFalse(
            vn.connectopen.nav.data.MultiSourceRoadFusion.isPlausibleKinematicFix(
                prev = prev,
                curLat = 10.9279,
                curLng = 107.3770,
                curTimeMs = 15_000L,
                accuracyM = 95f,
                telemetry = strongGnss
            )
        )
        // Impossible 500 m/s teleport rejected
        assertFalse(
            vn.connectopen.nav.data.MultiSourceRoadFusion.isPlausibleKinematicFix(
                prev = prev,
                curLat = 10.9500,
                curLng = 107.4000,
                curTimeMs = 12_000L,
                accuracyM = 10f,
                telemetry = strongGnss
            )
        )
        // Normal 15 m/s highway movement accepted
        assertTrue(
            vn.connectopen.nav.data.MultiSourceRoadFusion.isPlausibleKinematicFix(
                prev = prev,
                curLat = 10.9278,
                curLng = 107.3772,
                curTimeMs = 15_000L,
                accuracyM = 12f,
                telemetry = strongGnss
            )
        )

        // Indoor stationary Wi-Fi jitter suppressed when GNSS weak & car BT disconnected
        val indoorWeak = vn.connectopen.nav.data.HardwareTelemetrySnapshot(
            gnssSatellitesUsed = 1,
            gnssAvgCn0DbHz = 12f,
            wifiConnected = true,
            bluetoothCarConnected = false
        )
        assertTrue(vn.connectopen.nav.data.MultiSourceRoadFusion.isIndoorWifiStationaryJitter(0.2f, indoorWeak))
        assertFalse(vn.connectopen.nav.data.MultiSourceRoadFusion.isIndoorWifiStationaryJitter(12.0f, strongGnss))

        // Heading alignment rejects perpendicular cross-street (heading 90° east vs 180° north-south crossroad)
        assertTrue(vn.connectopen.nav.data.MultiSourceRoadFusion.isHeadingAlignedWithEdge(90f, 88.0, 95.0))
        assertFalse(vn.connectopen.nav.data.MultiSourceRoadFusion.isHeadingAlignedWithEdge(90f, 180.0, 182.0))

        val crossStreetValhalla = """
            {
              "edges": [
                {"use": "road", "road_class": "trunk", "length": 0.2, "begin_heading": 90, "end_heading": 92, "names": ["Quốc lộ 1"]},
                {"use": "road", "road_class": "primary", "length": 0.15, "begin_heading": 180, "end_heading": 182, "names": ["Đường tỉnh 763"]}
              ],
              "matched_points": [
                {"type": "matched", "edge_index": 0, "distance_from_trace_point": 4.0},
                {"type": "matched", "edge_index": 1, "distance_from_trace_point": 12.0}
              ]
            }
        """.trimIndent()
        val aligned = vn.connectopen.nav.data.MajorRoadPolicy.parseValhallaTraceMajorRoadJson(
            crossStreetValhalla,
            vehicleHeadingDeg = 90f
        )
        assertEquals("Quốc lộ 1", aligned?.streetName)

        // OSRM bearing-constrained parser picks aligned major road and skips far/minor alleys
        val osrmJson = """
            {
              "code": "Ok",
              "waypoints": [
                {"name": "Hẻm 8", "distance": 5.0},
                {"name": "QL1A", "distance": 18.4}
              ]
            }
        """.trimIndent()
        val osrmHit = vn.connectopen.nav.data.MultiSourceRoadFusion.parseOsrmNearestMajorRoadJson(osrmJson)
        assertEquals("Quốc lộ 1 A", osrmHit?.streetName)

        // Offline spatial cache persists & recalls nearby confirmed major road
        val cache = vn.connectopen.nav.data.RoadSpatialCache()
        cache.recordConfirmedMajorRoad(10.9278, 107.3765, "QL1", "trunk")
        val restored = vn.connectopen.nav.data.RoadSpatialCache()
        restored.loadFromJson(cache.toJson())
        assertEquals("Quốc lộ 1", restored.lookupNearest(10.9279, 107.3766)?.streetName)
    }
}
