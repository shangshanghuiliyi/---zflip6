package com.crimsoncalendar.app.domain.calendar

import android.content.Context
import org.json.JSONObject
import java.time.LocalDate
import java.time.format.DateTimeFormatter

/**
 * Loads optional statutory holiday & makeup-workday overrides from assets/holidays_override.json.
 * Overrides take precedence over cn.6tail:lunar's built-in HolidayUtil so future State Council
 * announcements can be added without modifying Kotlin code.
 */
class HolidayOverrideRepository(
    private val overrides: Map<LocalDate, HolidayOverrideEntry>
) {

    fun getOverride(date: LocalDate): HolidayOverrideEntry? = overrides[date]

    companion object {
        private const val ASSET_FILE_NAME = "holidays_override.json"
        private val ISO_FORMATTER: DateTimeFormatter = DateTimeFormatter.ISO_LOCAL_DATE

        fun fromAssets(context: Context): HolidayOverrideRepository {
            return runCatching {
                val jsonText = context.assets.open(ASSET_FILE_NAME).bufferedReader(Charsets.UTF_8).use {
                    it.readText()
                }
                fromJsonString(jsonText)
            }.getOrElse {
                HolidayOverrideRepository(emptyMap())
            }
        }

        fun fromJsonString(jsonText: String): HolidayOverrideRepository {
            val result = mutableMapOf<LocalDate, HolidayOverrideEntry>()
            val root = JSONObject(jsonText)
            val overridesObj = root.optJSONObject("overrides") ?: return HolidayOverrideRepository(emptyMap())
            val keys = overridesObj.keys()
            while (keys.hasNext()) {
                val dateKey = keys.next()
                val entryObj = overridesObj.optJSONObject(dateKey) ?: continue
                runCatching {
                    val date = LocalDate.parse(dateKey, ISO_FORMATTER)
                    val name = entryObj.optString("name", "")
                    val isWork = entryObj.optBoolean("isWork", false)
                    result[date] = HolidayOverrideEntry(name = name, isWork = isWork)
                }
            }
            return HolidayOverrideRepository(result)
        }

        fun empty(): HolidayOverrideRepository = HolidayOverrideRepository(emptyMap())
    }
}
