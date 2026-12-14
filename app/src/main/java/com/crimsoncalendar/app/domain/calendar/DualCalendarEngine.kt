package com.crimsoncalendar.app.domain.calendar

import com.nlf.calendar.Lunar
import com.nlf.calendar.LunarMonth
import com.nlf.calendar.LunarYear
import com.nlf.calendar.Solar
import com.nlf.calendar.util.HolidayUtil
import java.time.LocalDate
import java.time.YearMonth
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.abs

/**
 * Core dual-calendar (Solar + Chinese Lunar) calculation engine backed by cn.6tail:lunar
 * and local assets/holidays_override.json overrides.
 * Covers 1900-2100 solar/lunar conversions, leap months, 24 solar terms, traditional festivals,
 * and Chinese statutory holiday / makeup workday badges.
 */
class DualCalendarEngine(
    private val holidayOverrides: HolidayOverrideRepository = HolidayOverrideRepository.empty()
) {

    private val dayInfoCache = ConcurrentHashMap<LocalDate, DayCalendarInfo>()

    fun getDayInfo(date: LocalDate): DayCalendarInfo {
        return dayInfoCache.getOrPut(date) { computeDayInfo(date) }
    }

    fun solarToLunar(date: LocalDate): LunarDateInfo {
        val solar = Solar.fromYmd(date.year, date.monthValue, date.dayOfMonth)
        return toLunarDateInfo(solar.lunar)
    }

    /**
     * Resolves a lunar date in a given [lunarYear] to its Gregorian [LocalDate],
     * strictly implementing the boundary rules:
     * 1. Leap month fallback: if [isLeapMonth] is true and [lunarYear] does not contain that leap
     *    month, falls back to the corresponding regular month (+lunarMonth) with a note.
     * 2. Short month (29-day) fallback: if [lunarDay] == 30 and the resolved lunar month only has
     *    29 days, falls back to day 29 (二十九) with a note.
     */
    fun lunarToSolar(
        lunarYear: Int,
        lunarMonth: Int,
        lunarDay: Int,
        isLeapMonth: Boolean
    ): LunarResolutionResult {
        val clampedMonth = lunarMonth.coerceIn(1, 12)
        val clampedDay = lunarDay.coerceIn(1, 30)
        val notes = mutableListOf<String>()

        val yearLeapMonth = getLeapMonthOfLunarYear(lunarYear)
        val actualIsLeap = if (isLeapMonth) {
            if (yearLeapMonth == clampedMonth) {
                true
            } else {
                val monthName = formatLunarMonthName(clampedMonth, false)
                notes.add("${lunarYear}年无闰${monthName}，自动回落至正${monthName}")
                false
            }
        } else {
            false
        }

        val signedMonth = if (actualIsLeap) -clampedMonth else clampedMonth
        val maxDaysInMonth = getLunarMonthDays(lunarYear, clampedMonth, actualIsLeap)
        val actualDay = if (clampedDay > maxDaysInMonth) {
            val monthName = formatLunarMonthName(clampedMonth, actualIsLeap)
            notes.add("${lunarYear}年${monthName}为小月(${maxDaysInMonth}天)，自动回退至${formatLunarDayName(maxDaysInMonth)}")
            maxDaysInMonth
        } else {
            clampedDay
        }

        val lunar = Lunar.fromYmd(lunarYear, signedMonth, actualDay)
        val solar = lunar.solar
        val solarDate = LocalDate.of(solar.year, solar.month, solar.day)

        return LunarResolutionResult(
            solarDate = solarDate,
            actualLunarYear = lunarYear,
            actualLunarMonth = clampedMonth,
            actualLunarDay = actualDay,
            actualIsLeapMonth = actualIsLeap,
            fallbackNote = notes.takeIf { it.isNotEmpty() }?.joinToString("；")
        )
    }

    /**
     * Returns 0 if [lunarYear] has no leap month, otherwise 1..12.
     */
    fun getLeapMonthOfLunarYear(lunarYear: Int): Int {
        return runCatching {
            LunarYear.fromYear(lunarYear).leapMonth
        }.getOrDefault(0)
    }

    /**
     * Returns 29 or 30 for the specified lunar year & month.
     */
    fun getLunarMonthDays(lunarYear: Int, lunarMonth: Int, isLeapMonth: Boolean): Int {
        val signedMonth = if (isLeapMonth) -abs(lunarMonth) else abs(lunarMonth)
        return runCatching {
            val monthObj = LunarMonth.fromYm(lunarYear, signedMonth)
            monthObj?.dayCount ?: 29
        }.getOrDefault(29)
    }

    /**
     * Builds a 7-column (Mon..Sun) calendar grid for [year]/[month] with adaptive 5 or 6 rows
     * so 22:9 tall displays look crisp without unnecessary empty trailing weeks.
     */
    fun buildMonthGrid(
        year: Int,
        month: Int,
        today: LocalDate = LocalDate.now()
    ): MonthGridData {
        val ym = YearMonth.of(year, month)
        val firstOfMonth = ym.atDay(1)
        val daysInMonth = ym.lengthOfMonth()

        // Monday = 1 .. Sunday = 7 -> leading offset 0..6
        val leadingDays = firstOfMonth.dayOfWeek.value - 1
        val totalFilled = leadingDays + daysInMonth
        val totalCells = if (totalFilled <= 35) 35 else 42

        val startDate = firstOfMonth.minusDays(leadingDays.toLong())
        val cells = ArrayList<CalendarGridCell>(totalCells)
        for (i in 0 until totalCells) {
            val d = startDate.plusDays(i.toLong())
            cells.add(
                CalendarGridCell(
                    date = d,
                    info = getDayInfo(d),
                    isCurrentMonth = d.year == year && d.monthValue == month,
                    isToday = d == today
                )
            )
        }

        // Use mid-month (15th) for representative GanZhi year / zodiac header
        val midInfo = getDayInfo(ym.atDay(15))
        return MonthGridData(
            year = year,
            month = month,
            cells = cells,
            ganZhiYear = midInfo.lunar.ganZhiYear,
            zodiac = midInfo.lunar.zodiac
        )
    }

    private fun computeDayInfo(date: LocalDate): DayCalendarInfo {
        val solar = Solar.fromYmd(date.year, date.monthValue, date.dayOfMonth)
        val lunar = solar.lunar
        val lunarInfo = toLunarDateInfo(lunar)

        val solarTerm = lunar.jieQi?.takeIf { it.isNotBlank() }

        // Determine statutory holiday / makeup workday badge (override JSON first, then HolidayUtil)
        val override = holidayOverrides.getOverride(date)
        val (badge, holidayName) = if (override != null) {
            val b = if (override.isWork) HolidayBadge.WORK else HolidayBadge.REST
            b to override.name
        } else {
            val builtIn = HolidayUtil.getHoliday(date.year, date.monthValue, date.dayOfMonth)
            if (builtIn != null) {
                val b = if (builtIn.isWork) HolidayBadge.WORK else HolidayBadge.REST
                b to builtIn.name
            } else {
                HolidayBadge.NONE to null
            }
        }

        val festival = pickPrimaryFestival(solar, lunar)

        // Exact PRD display priority:
        // Statutory/Traditional Festival > 24 Solar Term > Lunar 1st (month name e.g. 腊月) > Lunar day (e.g. 十五)
        val (gridSubLabel, isGilded) = when {
            festival != null -> festival to true
            solarTerm != null -> solarTerm to true
            lunarInfo.lunarDay == 1 -> lunarInfo.monthDisplay to false
            else -> lunarInfo.dayDisplay to false
        }

        return DayCalendarInfo(
            date = date,
            lunar = lunarInfo,
            solarTerm = solarTerm,
            festivalName = festival,
            gridSubLabel = gridSubLabel,
            isGildedLabel = isGilded,
            holidayBadge = badge,
            holidayName = holidayName,
            weekdayChinese = WEEKDAY_CN[(date.dayOfWeek.value - 1).coerceIn(0, 6)]
        )
    }

    private fun toLunarDateInfo(lunar: Lunar): LunarDateInfo {
        val rawMonth = lunar.month
        val isLeap = rawMonth < 0
        val monthAbs = abs(rawMonth)
        val monthDisplay = formatLunarMonthName(monthAbs, isLeap)
        val dayDisplay = lunar.dayInChinese.takeIf { !it.isNullOrBlank() }
            ?: formatLunarDayName(lunar.day)

        return LunarDateInfo(
            lunarYear = lunar.year,
            lunarMonth = monthAbs,
            lunarDay = lunar.day,
            isLeapMonth = isLeap,
            monthDisplay = monthDisplay,
            dayDisplay = dayDisplay,
            ganZhiYear = lunar.yearInGanZhi.orEmpty(),
            zodiac = lunar.yearShengXiao.orEmpty()
        )
    }

    private fun pickPrimaryFestival(solar: Solar, lunar: Lunar): String? {
        val lunarFestivals = lunar.festivals.orEmpty()
        val solarFestivals = solar.festivals.orEmpty()

        val raw = lunarFestivals.firstOrNull { it.isNotBlank() }
            ?: solarFestivals.firstOrNull { it.isNotBlank() }
            ?: return null

        return abbreviateFestival(raw)
    }

    private fun abbreviateFestival(name: String): String {
        return when (name) {
            "元旦节" -> "元旦"
            "国庆节" -> "国庆"
            "劳动节" -> "劳动节"
            "端午节" -> "端午"
            "中秋节" -> "中秋"
            "元宵节" -> "元宵"
            "重阳节" -> "重阳"
            "七夕节" -> "七夕"
            "腊八节" -> "腊八"
            "清明节" -> "清明"
            "妇女节" -> "妇女节"
            "儿童节" -> "儿童节"
            "教师节" -> "教师节"
            "建军节" -> "建军节"
            "建党节" -> "建党节"
            "青年节" -> "青年节"
            "植树节" -> "植树节"
            "情人节" -> "情人节"
            "圣诞节" -> "圣诞"
            else -> if (name.length > 4) name.take(4) else name
        }
    }

    companion object {
        private val WEEKDAY_CN = listOf("一", "二", "三", "四", "五", "六", "日")

        private val LUNAR_MONTH_NAMES = listOf(
            "正", "二", "三", "四", "五", "六", "七", "八", "九", "十", "冬", "腊"
        )

        private val LUNAR_DAY_NAMES = listOf(
            "初一", "初二", "初三", "初四", "初五", "初六", "初七", "初八", "初九", "初十",
            "十一", "十二", "十三", "十四", "十五", "十六", "十七", "十八", "十九", "二十",
            "廿一", "廿二", "廿三", "廿四", "廿五", "廿六", "廿七", "廿八", "廿九", "三十"
        )

        fun formatLunarMonthName(monthAbs: Int, isLeap: Boolean): String {
            val base = LUNAR_MONTH_NAMES[(monthAbs - 1).coerceIn(0, 11)]
            return if (isLeap) "闰${base}月" else "${base}月"
        }

        fun formatLunarDayName(day: Int): String {
            return LUNAR_DAY_NAMES[(day - 1).coerceIn(0, 29)]
        }
    }
}
