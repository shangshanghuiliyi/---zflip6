package com.crimsoncalendar.app.data.repository

import android.content.Context
import com.crimsoncalendar.app.data.local.CalendarEventDao
import com.crimsoncalendar.app.data.local.CalendarEventEntity
import com.crimsoncalendar.app.reminder.ReminderScheduler
import com.crimsoncalendar.app.widget.WidgetUpdater
import kotlinx.coroutines.flow.Flow

/**
 * Single source of truth for event CRUD.
 * Keeps Room persistence, high-reliability AlarmManager schedules, and desktop widgets in sync.
 */
class EventRepository(
    private val context: Context,
    private val dao: CalendarEventDao,
    private val reminderScheduler: ReminderScheduler
) {

    fun observeAllEvents(): Flow<List<CalendarEventEntity>> = dao.observeAllEvents()

    suspend fun getAllEventsOnce(): List<CalendarEventEntity> = dao.getAllEventsOnce()

    suspend fun getEventById(id: Long): CalendarEventEntity? = dao.getEventById(id)

    suspend fun saveEvent(event: CalendarEventEntity): Long {
        val existing = if (event.id != 0L) dao.getEventById(event.id) else null
        if (existing != null) {
            reminderScheduler.cancelRemindersForEvent(existing)
        }

        val savedId = if (event.id == 0L) {
            dao.insertEvent(event)
        } else {
            dao.updateEvent(event)
            event.id
        }

        val persisted = event.copy(id = savedId)
        reminderScheduler.scheduleRemindersForEvent(persisted)
        WidgetUpdater.refreshAllWidgets(context)
        return savedId
    }

    suspend fun deleteEvent(event: CalendarEventEntity) {
        reminderScheduler.cancelRemindersForEvent(event)
        dao.deleteEventById(event.id)
        WidgetUpdater.refreshAllWidgets(context)
    }

    suspend fun rescheduleAllReminders() {
        val allEvents = dao.getAllEventsOnce()
        reminderScheduler.rescheduleAll(allEvents)
    }
}
