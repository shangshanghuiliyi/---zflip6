package com.crimsoncalendar.app.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import org.json.JSONArray

object RecurrenceType {
    const val ONCE = "ONCE"
    const val YEARLY_SOLAR = "YEARLY_SOLAR"
    const val YEARLY_LUNAR = "YEARLY_LUNAR"
}

@Entity(tableName = "calendar_events")
data class CalendarEventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val note: String = "",
    val recurrenceType: String,     // "ONCE" | "YEARLY_SOLAR" | "YEARLY_LUNAR"
    // 基准日期（按公历存储用于 ONCE / YEARLY_SOLAR）
    val solarYear: Int,
    val solarMonth: Int,            // 1..12
    val solarDay: Int,              // 1..31
    // 基准日期（按农历存储用于 YEARLY_LUNAR）
    val lunarYear: Int,
    val lunarMonth: Int,            // 1..12（配合 isLeapMonth 标记闰月）
    val lunarDay: Int,              // 1..30
    val isLeapMonth: Boolean = false,
    // 提醒配置
    val reminderEnabled: Boolean = true,
    val remindDaysBeforeJson: String = "[7]", // 支持单档或多档提前天数，默认提前7天
    val remindHour: Int = 19,                 // 默认 19:00
    val remindMinute: Int = 0,
    val createdAt: Long = System.currentTimeMillis()
) {
    fun parsedRemindDaysBefore(): List<Int> = parseRemindDaysJson(remindDaysBeforeJson)

    val isRecurring: Boolean
        get() = recurrenceType == RecurrenceType.YEARLY_SOLAR ||
            recurrenceType == RecurrenceType.YEARLY_LUNAR

    companion object {
        fun parseRemindDaysJson(json: String): List<Int> {
            return runCatching {
                val array = JSONArray(json)
                val set = linkedSetOf<Int>()
                for (i in 0 until array.length()) {
                    val v = array.optInt(i, -1)
                    if (v in 0..365) set.add(v)
                }
                set.sorted()
            }.getOrElse { listOf(7) }
        }

        fun serializeRemindDays(days: Collection<Int>): String {
            val cleaned = days.filter { it in 0..365 }.distinct().sorted()
            val array = JSONArray()
            cleaned.forEach { array.put(it) }
            return array.toString()
        }
    }
}
