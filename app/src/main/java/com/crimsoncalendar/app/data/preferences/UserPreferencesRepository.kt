package com.crimsoncalendar.app.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.crimsoncalendar.app.data.local.CalendarEventEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.userPreferencesDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "crimson_calendar_prefs"
)

data class UserPreferences(
    val customBackgroundPath: String? = null,
    val backgroundVersion: Long = 0L,
    val scrimOpacity: Float = 0.60f,        // 0.30f .. 0.85f
    val blurRadiusDp: Float = 6f,           // 0f .. 24f
    val defaultRemindDays: List<Int> = listOf(7),
    val defaultRemindHour: Int = 19,
    val defaultRemindMinute: Int = 0,
    val hasCompletedInitialHealthCheck: Boolean = false
)

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val CUSTOM_BG_PATH = stringPreferencesKey("custom_bg_path")
        val BG_VERSION = longPreferencesKey("bg_version")
        val SCRIM_OPACITY = floatPreferencesKey("scrim_opacity")
        val BLUR_RADIUS_DP = floatPreferencesKey("blur_radius_dp")
        val DEFAULT_REMIND_DAYS_JSON = stringPreferencesKey("default_remind_days_json")
        val DEFAULT_REMIND_HOUR = intPreferencesKey("default_remind_hour")
        val DEFAULT_REMIND_MINUTE = intPreferencesKey("default_remind_minute")
        val INITIAL_HEALTH_CHECK_DONE = booleanPreferencesKey("initial_health_check_done")
    }

    val preferencesFlow: Flow<UserPreferences> = context.userPreferencesDataStore.data.map { prefs ->
        UserPreferences(
            customBackgroundPath = prefs[Keys.CUSTOM_BG_PATH]?.takeIf { it.isNotBlank() },
            backgroundVersion = prefs[Keys.BG_VERSION] ?: 0L,
            scrimOpacity = (prefs[Keys.SCRIM_OPACITY] ?: 0.60f).coerceIn(0.30f, 0.85f),
            blurRadiusDp = (prefs[Keys.BLUR_RADIUS_DP] ?: 6f).coerceIn(0f, 24f),
            defaultRemindDays = CalendarEventEntity.parseRemindDaysJson(
                prefs[Keys.DEFAULT_REMIND_DAYS_JSON] ?: "[7]"
            ).ifEmpty { listOf(7) },
            defaultRemindHour = (prefs[Keys.DEFAULT_REMIND_HOUR] ?: 19).coerceIn(0, 23),
            defaultRemindMinute = (prefs[Keys.DEFAULT_REMIND_MINUTE] ?: 0).coerceIn(0, 59),
            hasCompletedInitialHealthCheck = prefs[Keys.INITIAL_HEALTH_CHECK_DONE] ?: false
        )
    }

    suspend fun setCustomBackground(path: String) {
        context.userPreferencesDataStore.edit { prefs ->
            prefs[Keys.CUSTOM_BG_PATH] = path
            prefs[Keys.BG_VERSION] = System.currentTimeMillis()
        }
    }

    suspend fun resetToDefaultBackground() {
        context.userPreferencesDataStore.edit { prefs ->
            prefs.remove(Keys.CUSTOM_BG_PATH)
            prefs[Keys.BG_VERSION] = System.currentTimeMillis()
        }
    }

    suspend fun setScrimOpacity(opacity: Float) {
        context.userPreferencesDataStore.edit { prefs ->
            prefs[Keys.SCRIM_OPACITY] = opacity.coerceIn(0.30f, 0.85f)
        }
    }

    suspend fun setBlurRadiusDp(radiusDp: Float) {
        context.userPreferencesDataStore.edit { prefs ->
            prefs[Keys.BLUR_RADIUS_DP] = radiusDp.coerceIn(0f, 24f)
        }
    }

    suspend fun setDefaultReminder(daysBefore: List<Int>, hour: Int, minute: Int) {
        context.userPreferencesDataStore.edit { prefs ->
            prefs[Keys.DEFAULT_REMIND_DAYS_JSON] = CalendarEventEntity.serializeRemindDays(
                daysBefore.ifEmpty { listOf(7) }
            )
            prefs[Keys.DEFAULT_REMIND_HOUR] = hour.coerceIn(0, 23)
            prefs[Keys.DEFAULT_REMIND_MINUTE] = minute.coerceIn(0, 59)
        }
    }

    suspend fun markInitialHealthCheckSeen() {
        context.userPreferencesDataStore.edit { prefs ->
            prefs[Keys.INITIAL_HEALTH_CHECK_DONE] = true
        }
    }
}
