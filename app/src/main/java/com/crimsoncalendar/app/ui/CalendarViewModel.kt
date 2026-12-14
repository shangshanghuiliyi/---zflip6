package com.crimsoncalendar.app.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.crimsoncalendar.app.CrimsonCalendarApp
import com.crimsoncalendar.app.data.local.CalendarEventEntity
import com.crimsoncalendar.app.data.preferences.BackgroundImageStorage
import com.crimsoncalendar.app.data.preferences.UserPreferences
import com.crimsoncalendar.app.domain.calendar.DayCalendarInfo
import com.crimsoncalendar.app.domain.calendar.MonthGridData
import com.crimsoncalendar.app.domain.recurrence.EventOccurrence
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth

data class CalendarUiState(
    val today: LocalDate = LocalDate.now(),
    val selectedDate: LocalDate = LocalDate.now(),
    val displayedYearMonth: YearMonth = YearMonth.now(),
    val allEvents: List<CalendarEventEntity> = emptyList(),
    val upcomingOccurrences: List<EventOccurrence> = emptyList(),
    val preferences: UserPreferences = UserPreferences(),
    val highlightedEventId: Long? = null
)

class CalendarViewModel(application: Application) : AndroidViewModel(application) {

    private val app: CrimsonCalendarApp = application as CrimsonCalendarApp
    val calendarEngine = app.calendarEngine
    val recurrenceCalculator = app.recurrenceCalculator
    private val eventRepository = app.eventRepository
    private val prefsRepository = app.preferencesRepository
    private val reminderScheduler = app.reminderScheduler

    private val todayFlow = MutableStateFlow(LocalDate.now())
    private val selectedDateFlow = MutableStateFlow(LocalDate.now())
    private val displayedMonthFlow = MutableStateFlow(YearMonth.now())
    private val highlightedEventIdFlow = MutableStateFlow<Long?>(null)

    private val navigationStateFlow = combine(
        todayFlow,
        selectedDateFlow,
        displayedMonthFlow,
        highlightedEventIdFlow
    ) { today, selectedDate, displayedYm, highlightedId ->
        NavigationSlice(today, selectedDate, displayedYm, highlightedId)
    }

    val uiState: StateFlow<CalendarUiState> = combine(
        navigationStateFlow,
        eventRepository.observeAllEvents(),
        prefsRepository.preferencesFlow
    ) { nav, events, prefs ->
        val upcoming = recurrenceCalculator.getUpcomingOccurrences(
            events = events,
            fromDate = nav.today,
            limit = 50
        )
        CalendarUiState(
            today = nav.today,
            selectedDate = nav.selectedDate,
            displayedYearMonth = nav.displayedYm,
            allEvents = events,
            upcomingOccurrences = upcoming,
            preferences = prefs,
            highlightedEventId = nav.highlightedId
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = CalendarUiState()
    )

    fun refreshTodayIfNeeded() {
        val now = LocalDate.now()
        if (todayFlow.value != now) {
            todayFlow.value = now
        }
    }

    fun selectDate(date: LocalDate) {
        selectedDateFlow.value = date
        displayedMonthFlow.value = YearMonth.from(date)
        highlightedEventIdFlow.value = null
    }

    fun setDisplayedMonth(yearMonth: YearMonth) {
        displayedMonthFlow.value = yearMonth
    }

    fun jumpToYearMonth(year: Int, month: Int) {
        val safeYear = year.coerceIn(1900, 2100)
        val safeMonth = month.coerceIn(1, 12)
        val ym = YearMonth.of(safeYear, safeMonth)
        displayedMonthFlow.value = ym
        val targetDay = selectedDateFlow.value.dayOfMonth.coerceAtMost(ym.lengthOfMonth())
        selectedDateFlow.value = ym.atDay(targetDay)
    }

    fun jumpToToday() {
        val now = LocalDate.now()
        todayFlow.value = now
        selectedDateFlow.value = now
        displayedMonthFlow.value = YearMonth.from(now)
    }

    fun handleDeepLink(targetDateIso: String?, eventId: Long?) {
        val parsedDate = targetDateIso?.let {
            runCatching { LocalDate.parse(it) }.getOrNull()
        }
        if (parsedDate != null) {
            selectedDateFlow.value = parsedDate
            displayedMonthFlow.value = YearMonth.from(parsedDate)
        }
        if (eventId != null && eventId > 0L) {
            highlightedEventIdFlow.value = eventId
        }
    }

    fun clearHighlightedEvent() {
        highlightedEventIdFlow.value = null
    }

    fun getMonthGrid(year: Int, month: Int, today: LocalDate): MonthGridData {
        return calendarEngine.buildMonthGrid(year, month, today)
    }

    fun getDayInfo(date: LocalDate): DayCalendarInfo {
        return calendarEngine.getDayInfo(date)
    }

    fun getOccurrencesInMonth(
        events: List<CalendarEventEntity>,
        year: Int,
        month: Int,
        today: LocalDate
    ): Map<LocalDate, List<EventOccurrence>> {
        return recurrenceCalculator.getOccurrencesInMonth(events, year, month, today)
    }

    fun saveEvent(event: CalendarEventEntity, onSaved: () -> Unit = {}) {
        viewModelScope.launch {
            eventRepository.saveEvent(event)
            onSaved()
        }
    }

    fun deleteEvent(event: CalendarEventEntity, onDeleted: () -> Unit = {}) {
        viewModelScope.launch {
            eventRepository.deleteEvent(event)
            onDeleted()
        }
    }

    fun importCustomBackground(uri: Uri, onResult: (Boolean) -> Unit = {}) {
        viewModelScope.launch {
            val savedPath = BackgroundImageStorage.importFromUri(app, uri)
            if (savedPath != null) {
                prefsRepository.setCustomBackground(savedPath)
                onResult(true)
            } else {
                onResult(false)
            }
        }
    }

    fun resetBackgroundToDefault() {
        viewModelScope.launch {
            BackgroundImageStorage.deleteCustomBackground(app)
            prefsRepository.resetToDefaultBackground()
        }
    }

    fun setScrimOpacity(opacity: Float) {
        viewModelScope.launch {
            prefsRepository.setScrimOpacity(opacity)
        }
    }

    fun setBlurRadiusDp(radiusDp: Float) {
        viewModelScope.launch {
            prefsRepository.setBlurRadiusDp(radiusDp)
        }
    }

    fun setDefaultReminder(daysBefore: List<Int>, hour: Int, minute: Int) {
        viewModelScope.launch {
            prefsRepository.setDefaultReminder(daysBefore, hour, minute)
        }
    }

    fun markInitialHealthCheckSeen() {
        viewModelScope.launch {
            prefsRepository.markInitialHealthCheckSeen()
        }
    }

    fun scheduleTestReminderIn10Seconds(): Long {
        return reminderScheduler.scheduleTestReminderIn10Seconds()
    }

    fun rescheduleAllReminders() {
        viewModelScope.launch {
            eventRepository.rescheduleAllReminders()
        }
    }

    private data class NavigationSlice(
        val today: LocalDate,
        val selectedDate: LocalDate,
        val displayedYm: YearMonth,
        val highlightedId: Long?
    )
}
