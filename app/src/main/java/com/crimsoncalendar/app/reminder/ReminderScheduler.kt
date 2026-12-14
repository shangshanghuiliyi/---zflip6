package com.crimsoncalendar.app.reminder

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.crimsoncalendar.app.MainActivity
import com.crimsoncalendar.app.data.local.CalendarEventEntity
import com.crimsoncalendar.app.domain.recurrence.RecurrenceCalculator
import java.time.LocalDate
import java.time.LocalDateTime

/**
 * Registers exact high-priority alarms via [AlarmManager.setAlarmClock] to reliably penetrate
 * Android Doze mode and Samsung One UI background freeze policies.
 */
class ReminderScheduler(
    private val context: Context,
    private val recurrenceCalculator: RecurrenceCalculator
) {

    private val alarmManager: AlarmManager
        get() = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    fun canUseExactAlarms(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }
    }

    fun scheduleRemindersForEvent(
        event: CalendarEventEntity,
        now: LocalDateTime = LocalDateTime.now()
    ) {
        if (!event.reminderEnabled || event.id <= 0L) return

        for (daysBefore in event.parsedRemindDaysBefore()) {
            val trigger = recurrenceCalculator.computeNextReminderTrigger(
                event = event,
                daysBefore = daysBefore,
                now = now
            ) ?: continue

            scheduleSingleAlarm(
                eventId = event.id,
                daysBefore = daysBefore,
                occurrenceDate = trigger.occurrence.solarDate,
                lunarMonthDay = trigger.occurrence.lunarMonthDayDisplay,
                triggerAtMillis = trigger.triggerAtMillis
            )
        }
    }

    fun cancelRemindersForEvent(event: CalendarEventEntity) {
        if (event.id <= 0L) return
        val candidateDays = (event.parsedRemindDaysBefore() + DEFAULT_CANCEL_TIERS).distinct()
        for (daysBefore in candidateDays) {
            val pi = buildReminderPendingIntent(
                eventId = event.id,
                daysBefore = daysBefore,
                occurrenceDate = null,
                lunarMonthDay = null,
                flags = PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
            )
            if (pi != null) {
                alarmManager.cancel(pi)
                pi.cancel()
            }
        }
    }

    fun rescheduleAll(events: List<CalendarEventEntity>) {
        val now = LocalDateTime.now()
        for (event in events) {
            cancelRemindersForEvent(event)
            if (event.reminderEnabled) {
                scheduleRemindersForEvent(event, now)
            }
        }
    }

    /**
     * Schedules a real high-priority alarm 10 seconds from now so the user can lock the screen
     * or swipe-kill the app on Galaxy Z Flip 6 and verify timely notification delivery.
     */
    fun scheduleTestReminderIn10Seconds(): Long {
        val triggerAtMillis = System.currentTimeMillis() + 10_000L
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            action = ReminderReceiver.ACTION_FIRE_TEST_REMINDER
        }
        val pi = PendingIntent.getBroadcast(
            context,
            TEST_ALARM_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        scheduleRawAlarm(triggerAtMillis, pi, targetDateIso = LocalDate.now().toString())
        return triggerAtMillis
    }

    private fun scheduleSingleAlarm(
        eventId: Long,
        daysBefore: Int,
        occurrenceDate: LocalDate,
        lunarMonthDay: String,
        triggerAtMillis: Long
    ) {
        val pi = buildReminderPendingIntent(
            eventId = eventId,
            daysBefore = daysBefore,
            occurrenceDate = occurrenceDate,
            lunarMonthDay = lunarMonthDay,
            flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        ) ?: return

        scheduleRawAlarm(triggerAtMillis, pi, targetDateIso = occurrenceDate.toString())
    }

    private fun scheduleRawAlarm(
        triggerAtMillis: Long,
        operation: PendingIntent,
        targetDateIso: String
    ) {
        val showIntent = PendingIntent.getActivity(
            context,
            SHOW_INTENT_REQUEST_CODE,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(NotificationHelper.EXTRA_TARGET_DATE, targetDateIso)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        if (canUseExactAlarms()) {
            try {
                val alarmClockInfo = AlarmManager.AlarmClockInfo(triggerAtMillis, showIntent)
                alarmManager.setAlarmClock(alarmClockInfo, operation)
                return
            } catch (_: SecurityException) {
                // Fall through to inexact idle-safe alarm below if permission was revoked concurrently.
            }
        }
        alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, operation)
    }

    private fun buildReminderPendingIntent(
        eventId: Long,
        daysBefore: Int,
        occurrenceDate: LocalDate?,
        lunarMonthDay: String?,
        flags: Int
    ): PendingIntent? {
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            action = ReminderReceiver.ACTION_FIRE_REMINDER
            putExtra(ReminderReceiver.EXTRA_EVENT_ID, eventId)
            putExtra(ReminderReceiver.EXTRA_DAYS_BEFORE, daysBefore)
            if (occurrenceDate != null) {
                putExtra(ReminderReceiver.EXTRA_OCCURRENCE_DATE, occurrenceDate.toString())
            }
            if (lunarMonthDay != null) {
                putExtra(ReminderReceiver.EXTRA_LUNAR_MONTH_DAY, lunarMonthDay)
            }
        }
        return PendingIntent.getBroadcast(
            context,
            requestCodeFor(eventId, daysBefore),
            intent,
            flags
        )
    }

    companion object {
        private const val TEST_ALARM_REQUEST_CODE = 999_901
        private const val SHOW_INTENT_REQUEST_CODE = 999_900
        private val DEFAULT_CANCEL_TIERS = listOf(0, 1, 3, 7, 15, 30)

        fun requestCodeFor(eventId: Long, daysBefore: Int): Int {
            return ((eventId % 1_000_000L).toInt() * 400) + daysBefore.coerceIn(0, 399)
        }
    }
}
