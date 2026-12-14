package com.crimsoncalendar.app

import android.app.Application
import com.crimsoncalendar.app.data.local.AppDatabase
import com.crimsoncalendar.app.data.preferences.UserPreferencesRepository
import com.crimsoncalendar.app.data.repository.EventRepository
import com.crimsoncalendar.app.domain.calendar.DualCalendarEngine
import com.crimsoncalendar.app.domain.calendar.HolidayOverrideRepository
import com.crimsoncalendar.app.domain.recurrence.RecurrenceCalculator
import com.crimsoncalendar.app.reminder.NotificationHelper
import com.crimsoncalendar.app.reminder.ReminderScheduler
import com.crimsoncalendar.app.widget.MidnightWidgetScheduler

class CrimsonCalendarApp : Application() {

    lateinit var holidayOverrideRepository: HolidayOverrideRepository
        private set
    lateinit var calendarEngine: DualCalendarEngine
        private set
    lateinit var recurrenceCalculator: RecurrenceCalculator
        private set
    lateinit var database: AppDatabase
        private set
    lateinit var preferencesRepository: UserPreferencesRepository
        private set
    lateinit var reminderScheduler: ReminderScheduler
        private set
    lateinit var eventRepository: EventRepository
        private set

    override fun onCreate() {
        super.onCreate()
        NotificationHelper.ensureChannel(this)

        holidayOverrideRepository = HolidayOverrideRepository.fromAssets(this)
        calendarEngine = DualCalendarEngine(holidayOverrideRepository)
        recurrenceCalculator = RecurrenceCalculator(calendarEngine)
        database = AppDatabase.getInstance(this)
        preferencesRepository = UserPreferencesRepository(this)
        reminderScheduler = ReminderScheduler(this, recurrenceCalculator)
        eventRepository = EventRepository(
            context = this,
            dao = database.calendarEventDao(),
            reminderScheduler = reminderScheduler
        )

        // Ensure daily 00:00:05 desktop widget refresh alarm is active
        MidnightWidgetScheduler.scheduleNextMidnight(this)
    }
}
