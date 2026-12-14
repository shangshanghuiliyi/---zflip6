package com.crimsoncalendar.app.domain.calendar

import java.time.LocalDate

enum class HolidayBadge {
    NONE,
    REST, // 休
    WORK  // 班
}

data class HolidayOverrideEntry(
    val name: String,
    val isWork: Boolean
)

data class LunarDateInfo(
    val lunarYear: Int,
    val lunarMonth: Int,       // Always positive 1..12
    val lunarDay: Int,         // 1..30
    val isLeapMonth: Boolean,
    val monthDisplay: String,  // e.g. "正月", "闰二月", "冬月", "腊月"
    val dayDisplay: String,    // e.g. "初一", "十五", "三十"
    val ganZhiYear: String,    // e.g. "丙午"
    val zodiac: String         // e.g. "马"
) {
    val monthDayDisplay: String
        get() = "$monthDisplay$dayDisplay"

    val fullLunarDisplay: String
        get() = "${ganZhiYear}年($zodiac) $monthDisplay$dayDisplay"
}

data class LunarResolutionResult(
    val solarDate: LocalDate,
    val actualLunarYear: Int,
    val actualLunarMonth: Int,
    val actualLunarDay: Int,
    val actualIsLeapMonth: Boolean,
    val fallbackNote: String? = null
)

data class DayCalendarInfo(
    val date: LocalDate,
    val lunar: LunarDateInfo,
    val solarTerm: String?,        // 24节气, e.g. "冬至"
    val festivalName: String?,     // 法定/传统节日, e.g. "春节" / "国庆"
    val gridSubLabel: String,      // 格子底部展示文本（优先级：节日 > 节气 > 农历月份(初一) > 农历日）
    val isGildedLabel: Boolean,    // 节日或节气使用鎏金色高亮
    val holidayBadge: HolidayBadge,
    val holidayName: String?,      // 放假或调休归属的法定节假日名称
    val weekdayChinese: String     // "一".."日"
) {
    val isWeekend: Boolean
        get() = date.dayOfWeek.value >= 6

    val solarFormattedYmd: String
        get() = "${date.year}年${date.monthValue}月${date.dayOfMonth}日"

    val lunarBrief: String
        get() = "农历${lunar.monthDisplay}${lunar.dayDisplay}"
}

data class CalendarGridCell(
    val date: LocalDate,
    val info: DayCalendarInfo,
    val isCurrentMonth: Boolean,
    val isToday: Boolean
)

data class MonthGridData(
    val year: Int,
    val month: Int,
    val cells: List<CalendarGridCell>,
    val ganZhiYear: String,
    val zodiac: String
)
