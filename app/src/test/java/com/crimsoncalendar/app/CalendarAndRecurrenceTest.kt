package com.crimsoncalendar.app

import com.crimsoncalendar.app.data.local.CalendarEventEntity
import com.crimsoncalendar.app.data.local.RecurrenceType
import com.crimsoncalendar.app.domain.calendar.DualCalendarEngine
import com.crimsoncalendar.app.domain.calendar.HolidayBadge
import com.crimsoncalendar.app.domain.calendar.HolidayOverrideRepository
import com.crimsoncalendar.app.domain.recurrence.RecurrenceCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

class CalendarAndRecurrenceTest {

    private val overrideJson = """
        {
          "overrides": {
            "2027-01-31": { "name": "春节调休", "isWork": true },
            "2027-02-05": { "name": "春节", "isWork": false }
          }
        }
    """.trimIndent()

    private val engine = DualCalendarEngine(HolidayOverrideRepository.fromJsonString(overrideJson))
    private val calculator = RecurrenceCalculator(engine)

    @Test
    fun holidayOverrideTakesPrecedenceOverBuiltIn() {
        val restDay = engine.getDayInfo(LocalDate.of(2027, 2, 5))
        assertEquals(HolidayBadge.REST, restDay.holidayBadge)
        assertEquals("春节", restDay.holidayName)

        val workDay = engine.getDayInfo(LocalDate.of(2027, 1, 31))
        assertEquals(HolidayBadge.WORK, workDay.holidayBadge)
    }

    @Test
    fun solarToLunarMatchesKnownSpringFestivalDates() {
        // 2026-02-17 is Lunar 2026-01-01 (正月初一)
        val sf2026 = engine.getDayInfo(LocalDate.of(2026, 2, 17))
        assertEquals(2026, sf2026.lunar.lunarYear)
        assertEquals(1, sf2026.lunar.lunarMonth)
        assertEquals(1, sf2026.lunar.lunarDay)
        assertFalse(sf2026.lunar.isLeapMonth)
        assertEquals("春节", sf2026.gridSubLabel)
        assertTrue(sf2026.isGildedLabel)

        // 2027-02-06 is Lunar 2027-01-01 (正月初一)
        val sf2027 = engine.solarToLunar(LocalDate.of(2027, 2, 6))
        assertEquals(2027, sf2027.lunarYear)
        assertEquals(1, sf2027.lunarMonth)
        assertEquals(1, sf2027.lunarDay)
    }

    @Test
    fun lunarDay30FallsBackToDay29InShortMonth() {
        // Find a month in lunar year 2026 that has 29 days
        val shortMonth = (1..12).first { m -> engine.getLunarMonthDays(2026, m, false) == 29 }
        val resolved = engine.lunarToSolar(
            lunarYear = 2026,
            lunarMonth = shortMonth,
            lunarDay = 30,
            isLeapMonth = false
        )
        assertEquals(29, resolved.actualLunarDay)
        assertNotNull(resolved.fallbackNote)
        assertTrue(resolved.fallbackNote!!.contains("二十九"))
    }

    @Test
    fun explicitLeapMonthEventFallsBackToNormalMonthWhenNoLeapExists() {
        // Lunar year 2025 has leap 6th month (闰六月); Lunar year 2026 has no leap month (0)
        assertEquals(6, engine.getLeapMonthOfLunarYear(2025))
        assertEquals(0, engine.getLeapMonthOfLunarYear(2026))

        val inLeapYear = engine.lunarToSolar(2025, 6, 15, isLeapMonth = true)
        assertTrue(inLeapYear.actualIsLeapMonth)
        assertNull(inLeapYear.fallbackNote)

        val inNormalYear = engine.lunarToSolar(2026, 6, 15, isLeapMonth = true)
        assertFalse(inNormalYear.actualIsLeapMonth)
        assertNotNull(inNormalYear.fallbackNote)
        assertTrue(inNormalYear.fallbackNote!!.contains("回落至正六月"))
    }

    @Test
    fun yearlyLunarHandlesCrossGregorianYearLaYueCorrectly() {
        // 2027-01-15 is still Lunar 2026 腊月初八.
        // An annual lunar event on 腊月二十 should resolve to late Jan 2027 (Lunar 2026), NOT Jan 2028!
        val event = CalendarEventEntity(
            id = 10L,
            title = "腊月二十家宴",
            recurrenceType = RecurrenceType.YEARLY_LUNAR,
            solarYear = 2026,
            solarMonth = 2,
            solarDay = 7,
            lunarYear = 2025,
            lunarMonth = 12,
            lunarDay = 20,
            isLeapMonth = false
        )
        val fromDate = LocalDate.of(2027, 1, 15)
        val next = calculator.resolveNextOccurrence(event, fromDate)
        assertEquals(2027, next.solarDate.year)
        assertEquals(1, next.solarDate.monthValue)
        assertTrue(next.daysUntil in 1..20)
    }

    @Test
    fun yearlySolarFeb29FallsBackToFeb28InNonLeapYear() {
        val event = CalendarEventEntity(
            id = 20L,
            title = "闰日纪念",
            recurrenceType = RecurrenceType.YEARLY_SOLAR,
            solarYear = 2024,
            solarMonth = 2,
            solarDay = 29,
            lunarYear = 2024,
            lunarMonth = 1,
            lunarDay = 20
        )
        val next = calculator.resolveNextOccurrence(event, LocalDate.of(2026, 2, 1))
        assertEquals(LocalDate.of(2026, 2, 28), next.solarDate)
        assertNotNull(next.fallbackNote)
    }

    @Test
    fun multiTierReminderAdvancesElapsedTierToNextYearForRecurringEvent() {
        val event = CalendarEventEntity(
            id = 30L,
            title = "年度周年",
            recurrenceType = RecurrenceType.YEARLY_SOLAR,
            solarYear = 2025,
            solarMonth = 12,
            solarDay = 20,
            lunarYear = 2025,
            lunarMonth = 11,
            lunarDay = 1,
            reminderEnabled = true,
            remindDaysBeforeJson = "[0,3,7]",
            remindHour = 19,
            remindMinute = 0
        )

        val now = LocalDateTime.of(2026, 12, 16, 10, 0) // 4 days before 2026-12-20
        val zone = ZoneId.of("Asia/Shanghai")

        // 3 days before = 2026-12-17 19:00 (still in future this year!)
        val t3 = calculator.computeNextReminderTrigger(event, 3, now, zone)
        assertNotNull(t3)
        assertEquals(LocalDateTime.of(2026, 12, 17, 19, 0), t3!!.triggerDateTime)

        // 7 days before for 2026-12-20 was 2026-12-13 19:00 (already passed), so must roll to 2027-12-13 19:00!
        val t7 = calculator.computeNextReminderTrigger(event, 7, now, zone)
        assertNotNull(t7)
        assertEquals(LocalDateTime.of(2027, 12, 13, 19, 0), t7!!.triggerDateTime)
    }
}
