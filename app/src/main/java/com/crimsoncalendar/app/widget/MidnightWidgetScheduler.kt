package com.crimsoncalendar.app.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

/**
 * Schedules a daily 00:00:05 alarm so desktop widgets automatically roll over the date,
 * lunar day, solar term, holiday badges, and event countdowns right after midnight.
 */
object MidnightWidgetScheduler {

    private const val MIDNIGHT_REQUEST_CODE = 888_001

    fun scheduleNextMidnight(context: Context) {
        val appContext = context.applicationContext
        val alarmManager = appContext.getSystemService(Context.ALARM_SERVICE) as AlarmManager

        val nextMidnight = LocalDateTime.of(
            LocalDate.now().plusDays(1),
            LocalTime.of(0, 0, 5)
        )
        val triggerAtMillis = nextMidnight
            .atZone(ZoneId.systemDefault())
            .toInstant()
            .toEpochMilli()

        val intent = Intent(appContext, MidnightWidgetReceiver::class.java).apply {
            action = MidnightWidgetReceiver.ACTION_MIDNIGHT_REFRESH
        }
        val pi = PendingIntent.getBroadcast(
            appContext,
            MIDNIGHT_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val canExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }

        if (canExact) {
            try {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
                return
            } catch (_: SecurityException) {
                // Fallback below
            }
        }
        alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
    }
}
