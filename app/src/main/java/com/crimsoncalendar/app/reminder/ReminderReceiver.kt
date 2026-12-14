package com.crimsoncalendar.app.reminder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.PowerManager
import com.crimsoncalendar.app.CrimsonCalendarApp
import com.crimsoncalendar.app.widget.WidgetUpdater
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalDateTime

/**
 * Receives exact alarm triggers, posts high-priority notifications, and immediately
 * re-registers the next annual alarm for YEARLY_SOLAR / YEARLY_LUNAR recurring events.
 */
class ReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val appContext = context.applicationContext
        val action = intent.action ?: return

        if (action == ACTION_FIRE_TEST_REMINDER) {
            NotificationHelper.showTestReminder(appContext)
            return
        }

        if (action != ACTION_FIRE_REMINDER) return

        val eventId = intent.getLongExtra(EXTRA_EVENT_ID, -1L)
        val daysBefore = intent.getIntExtra(EXTRA_DAYS_BEFORE, 7)
        val occDateStr = intent.getStringExtra(EXTRA_OCCURRENCE_DATE)
        val lunarMonthDayExtra = intent.getStringExtra(EXTRA_LUNAR_MONTH_DAY)
        if (eventId <= 0L) return

        val pendingResult = goAsync()
        val powerManager = appContext.getSystemService(Context.POWER_SERVICE) as PowerManager
        val wakeLock = powerManager.newWakeLock(
            PowerManager.PARTIAL_WAKE_LOCK,
            "CrimsonCalendar:ReminderWakeLock"
        )
        runCatching { wakeLock.acquire(10_000L) }

        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val app = appContext as CrimsonCalendarApp
                val event = app.eventRepository.getEventById(eventId)
                if (event != null && event.reminderEnabled) {
                    val occurrenceDate = occDateStr?.let {
                        runCatching { LocalDate.parse(it) }.getOrNull()
                    } ?: app.recurrenceCalculator.resolveNextOccurrence(event).solarDate

                    val lunarMonthDay = lunarMonthDayExtra?.takeIf { it.isNotBlank() }
                        ?: app.calendarEngine.solarToLunar(occurrenceDate).monthDayDisplay

                    NotificationHelper.showEventReminder(
                        context = appContext,
                        eventId = event.id,
                        eventTitle = event.title,
                        eventNote = event.note,
                        occurrenceDate = occurrenceDate,
                        lunarMonthDay = lunarMonthDay,
                        daysBefore = daysBefore
                    )

                    // Immediately schedule next year's reminder for recurring events
                    // (offset by +2 minutes so current trigger won't re-match)
                    if (event.isRecurring) {
                        app.reminderScheduler.scheduleRemindersForEvent(
                            event = event,
                            now = LocalDateTime.now().plusMinutes(2)
                        )
                    }
                    WidgetUpdater.refreshAllWidgets(appContext)
                }
            } finally {
                runCatching {
                    if (wakeLock.isHeld) wakeLock.release()
                }
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val ACTION_FIRE_REMINDER = "com.crimsoncalendar.app.ACTION_FIRE_REMINDER"
        const val ACTION_FIRE_TEST_REMINDER = "com.crimsoncalendar.app.ACTION_FIRE_TEST_REMINDER"
        const val EXTRA_EVENT_ID = "extra_event_id"
        const val EXTRA_DAYS_BEFORE = "extra_days_before"
        const val EXTRA_OCCURRENCE_DATE = "extra_occurrence_date"
        const val EXTRA_LUNAR_MONTH_DAY = "extra_lunar_month_day"
    }
}
