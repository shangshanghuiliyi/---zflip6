package com.crimsoncalendar.app.domain.recurrence

import com.crimsoncalendar.app.data.local.CalendarEventEntity
import com.crimsoncalendar.app.data.local.RecurrenceType
import com.crimsoncalendar.app.domain.calendar.DualCalendarEngine
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.YearMonth
import java.time.ZoneId
import java.time.temporal.ChronoUnit

data class EventOccurrence(
    val event: CalendarEventEntity,
    val solarDate: LocalDate,
    val daysUntil: Long,             // 0 = today, >0 = future, <0 = past ONCE event
    val lunarMonthDayDisplay: String,
    val fallbackNote: String? = null
) {
    val isPast: Boolean
        get() = daysUntil < 0L

    val countdownShortText: String
        get() = when {
            daysUntil == 0L -> "就在今天"
            daysUntil > 0L -> "还剩 ${daysUntil} 天"
            else -> "已过 ${-daysUntil} 天"
        }

    val nextSolarSummaryText: String
        get() = when {
            daysUntil == 0L -> "下次公历日期：${solarDate}（就在今天）"
            daysUntil > 0L -> "下次公历日期：${solarDate}（距今还有 ${daysUntil} 天）"
            else -> "事件公历日期：${solarDate}（已过期 ${-daysUntil} 天）"
        }
}

data class ScheduledReminderTrigger(
    val event: CalendarEventEntity,
    val occurrence: EventOccurrence,
    val daysBefore: Int,
    val triggerDateTime: LocalDateTime,
    val triggerAtMillis: Long
)

/**
 * Pure domain calculator for single & yearly (Solar / Lunar) event occurrences and reminder timestamps.
 */
class RecurrenceCalculator(
    private val calendarEngine: DualCalendarEngine
) {

    /**
     * Computes the next (or sole) occurrence of [event] relative to [fromDate].
     * For recurring events, always returns the earliest occurrence >= [fromDate].
     * For ONCE events, returns its exact date (with negative [EventOccurrence.daysUntil] if past).
     */
    fun resolveNextOccurrence(
        event: CalendarEventEntity,
        fromDate: LocalDate = LocalDate.now()
    ): EventOccurrence {
        return when (event.recurrenceType) {
            RecurrenceType.YEARLY_SOLAR -> resolveNextYearlySolar(event, fromDate)
            RecurrenceType.YEARLY_LUNAR -> resolveNextYearlyLunar(event, fromDate)
            else -> resolveOnce(event, fromDate)
        }
    }

    /**
     * Resolves all event occurrences that fall within Gregorian [year]/[month], keyed by [LocalDate].
     */
    fun getOccurrencesInMonth(
        events: List<CalendarEventEntity>,
        year: Int,
        month: Int,
        today: LocalDate = LocalDate.now()
    ): Map<LocalDate, List<EventOccurrence>> {
        val ym = YearMonth.of(year, month)
        val start = ym.atDay(1)
        val end = ym.atEndOfMonth()
        val map = mutableMapOf<LocalDate, MutableList<EventOccurrence>>()

        for (event in events) {
            val matched = resolveOccurrencesInRange(event, start, end, today)
            for (occ in matched) {
                map.getOrPut(occ.solarDate) { mutableListOf() }.add(occ)
            }
        }
        return map
    }

    /**
     * Returns all non-expired (today or future) occurrences sorted chronologically.
     */
    fun getUpcomingOccurrences(
        events: List<CalendarEventEntity>,
        fromDate: LocalDate = LocalDate.now(),
        limit: Int = 30
    ): List<EventOccurrence> {
        return events
            .map { resolveNextOccurrence(it, fromDate) }
            .filter { !it.isPast }
            .sortedWith(compareBy<EventOccurrence> { it.solarDate }.thenBy { it.event.createdAt })
            .take(limit)
    }

    /**
     * Computes the exact next reminder trigger time strictly after [now] for a specific [daysBefore] tier.
     * If a recurring event's reminder for this year has already passed (e.g. event is 3 days away
     * but this tier is 7 days before), this automatically advances to next year's occurrence!
     */
    fun computeNextReminderTrigger(
        event: CalendarEventEntity,
        daysBefore: Int,
        now: LocalDateTime = LocalDateTime.now(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): ScheduledReminderTrigger? {
        if (!event.reminderEnabled) return null
        val safeDaysBefore = daysBefore.coerceIn(0, 365)
        val remindTime = LocalTime.of(
            event.remindHour.coerceIn(0, 23),
            event.remindMinute.coerceIn(0, 59)
        )
        val today = now.toLocalDate()

        if (!event.isRecurring) {
            val occ = resolveOnce(event, today)
            val triggerDt = LocalDateTime.of(occ.solarDate.minusDays(safeDaysBefore.toLong()), remindTime)
            if (!triggerDt.isAfter(now)) return null
            val millis = triggerDt.atZone(zoneId).toInstant().toEpochMilli()
            return ScheduledReminderTrigger(event, occ, safeDaysBefore, triggerDt, millis)
        }

        // For recurring events, search starting from today's occurrence; if reminder timestamp already
        // elapsed, advance search anchor to day after that occurrence and repeat (at most 3 iterations).
        var searchAnchor = today
        repeat(3) {
            val occ = resolveNextOccurrence(event, searchAnchor)
            val triggerDt = LocalDateTime.of(occ.solarDate.minusDays(safeDaysBefore.toLong()), remindTime)
            if (triggerDt.isAfter(now)) {
                val millis = triggerDt.atZone(zoneId).toInstant().toEpochMilli()
                return ScheduledReminderTrigger(event, occ, safeDaysBefore, triggerDt, millis)
            }
            searchAnchor = occ.solarDate.plusDays(1)
        }
        return null
    }

    private fun resolveOnce(event: CalendarEventEntity, fromDate: LocalDate): EventOccurrence {
        val date = safeSolarDate(event.solarYear, event.solarMonth, event.solarDay).first
        val lunar = calendarEngine.solarToLunar(date)
        return EventOccurrence(
            event = event,
            solarDate = date,
            daysUntil = ChronoUnit.DAYS.between(fromDate, date),
            lunarMonthDayDisplay = lunar.monthDayDisplay,
            fallbackNote = null
        )
    }

    private fun resolveNextYearlySolar(event: CalendarEventEntity, fromDate: LocalDate): EventOccurrence {
        val candidateYears = listOf(fromDate.year, fromDate.year + 1, fromDate.year + 2)
        for (y in candidateYears) {
            val (date, note) = safeSolarDate(y, event.solarMonth, event.solarDay)
            if (!date.isBefore(fromDate)) {
                val lunar = calendarEngine.solarToLunar(date)
                return EventOccurrence(
                    event = event,
                    solarDate = date,
                    daysUntil = ChronoUnit.DAYS.between(fromDate, date),
                    lunarMonthDayDisplay = lunar.monthDayDisplay,
                    fallbackNote = note
                )
            }
        }
        val (fallbackDate, note) = safeSolarDate(fromDate.year + 1, event.solarMonth, event.solarDay)
        val lunar = calendarEngine.solarToLunar(fallbackDate)
        return EventOccurrence(
            event = event,
            solarDate = fallbackDate,
            daysUntil = ChronoUnit.DAYS.between(fromDate, fallbackDate),
            lunarMonthDayDisplay = lunar.monthDayDisplay,
            fallbackNote = note
        )
    }

    /**
     * Rigorously handles cross-Gregorian-year lunar dates (e.g. 腊月 falling in Jan/Feb of next
     * Gregorian year) by searching from (todayLunar.year - 1) through (todayLunar.year + 2).
     */
    private fun resolveNextYearlyLunar(event: CalendarEventEntity, fromDate: LocalDate): EventOccurrence {
        val anchorLunarYear = calendarEngine.solarToLunar(fromDate).lunarYear
        val candidates = ((anchorLunarYear - 1)..(anchorLunarYear + 2)).mapNotNull { lYear ->
            runCatching {
                calendarEngine.lunarToSolar(
                    lunarYear = lYear,
                    lunarMonth = event.lunarMonth,
                    lunarDay = event.lunarDay,
                    isLeapMonth = event.isLeapMonth
                )
            }.getOrNull()
        }.sortedBy { it.solarDate }

        val picked = candidates.firstOrNull { !it.solarDate.isBefore(fromDate) }
            ?: candidates.last()

        val lunarDisplay = DualCalendarEngine.formatLunarMonthName(
            picked.actualLunarMonth,
            picked.actualIsLeapMonth
        ) + DualCalendarEngine.formatLunarDayName(picked.actualLunarDay)

        return EventOccurrence(
            event = event,
            solarDate = picked.solarDate,
            daysUntil = ChronoUnit.DAYS.between(fromDate, picked.solarDate),
            lunarMonthDayDisplay = lunarDisplay,
            fallbackNote = picked.fallbackNote
        )
    }

    private fun resolveOccurrencesInRange(
        event: CalendarEventEntity,
        start: LocalDate,
        end: LocalDate,
        today: LocalDate
    ): List<EventOccurrence> {
        return when (event.recurrenceType) {
            RecurrenceType.ONCE -> {
                val occ = resolveOnce(event, today)
                if (!occ.solarDate.isBefore(start) && !occ.solarDate.isAfter(end)) listOf(occ) else emptyList()
            }

            RecurrenceType.YEARLY_SOLAR -> {
                val years = (start.year..end.year).toList()
                years.mapNotNull { y ->
                    val (date, note) = safeSolarDate(y, event.solarMonth, event.solarDay)
                    if (!date.isBefore(start) && !date.isAfter(end)) {
                        val lunar = calendarEngine.solarToLunar(date)
                        EventOccurrence(
                            event = event,
                            solarDate = date,
                            daysUntil = ChronoUnit.DAYS.between(today, date),
                            lunarMonthDayDisplay = lunar.monthDayDisplay,
                            fallbackNote = note
                        )
                    } else null
                }
            }

            RecurrenceType.YEARLY_LUNAR -> {
                val years = ((start.year - 1)..(end.year + 1)).toList()
                years.mapNotNull { lYear ->
                    runCatching {
                        val res = calendarEngine.lunarToSolar(
                            lunarYear = lYear,
                            lunarMonth = event.lunarMonth,
                            lunarDay = event.lunarDay,
                            isLeapMonth = event.isLeapMonth
                        )
                        if (!res.solarDate.isBefore(start) && !res.solarDate.isAfter(end)) {
                            val lunarDisplay = DualCalendarEngine.formatLunarMonthName(
                                res.actualLunarMonth,
                                res.actualIsLeapMonth
                            ) + DualCalendarEngine.formatLunarDayName(res.actualLunarDay)
                            EventOccurrence(
                                event = event,
                                solarDate = res.solarDate,
                                daysUntil = ChronoUnit.DAYS.between(today, res.solarDate),
                                lunarMonthDayDisplay = lunarDisplay,
                                fallbackNote = res.fallbackNote
                            )
                        } else null
                    }.getOrNull()
                }.distinctBy { it.solarDate }
            }

            else -> emptyList()
        }
    }

    private fun safeSolarDate(year: Int, month: Int, day: Int): Pair<LocalDate, String?> {
        val safeYear = year.coerceIn(1900, 2100)
        val safeMonth = month.coerceIn(1, 12)
        val maxDay = YearMonth.of(safeYear, safeMonth).lengthOfMonth()
        return if (day > maxDay) {
            LocalDate.of(safeYear, safeMonth, maxDay) to
                "${safeYear}年${safeMonth}月仅${maxDay}天，自动回落至${safeMonth}月${maxDay}日"
        } else {
            LocalDate.of(safeYear, safeMonth, day.coerceAtLeast(1)) to null
        }
    }
}
