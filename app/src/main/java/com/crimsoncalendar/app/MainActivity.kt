package com.crimsoncalendar.app

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.crimsoncalendar.app.data.local.CalendarEventEntity
import com.crimsoncalendar.app.reminder.NotificationHelper
import com.crimsoncalendar.app.ui.CalendarViewModel
import com.crimsoncalendar.app.ui.components.AtmosphericBackground
import com.crimsoncalendar.app.ui.screens.CalendarHomeScreen
import com.crimsoncalendar.app.ui.screens.EventEditorDialog
import com.crimsoncalendar.app.ui.screens.ReminderHealthScreen
import com.crimsoncalendar.app.ui.screens.SettingsScreen
import com.crimsoncalendar.app.ui.theme.CrimsonGildedTheme
import java.time.LocalDate

private enum class ActiveScreen {
    HOME,
    SETTINGS,
    HEALTH_CHECK
}

class MainActivity : ComponentActivity() {

    private val viewModel: CalendarViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        super.onCreate(savedInstanceState)

        handleIncomingIntent(intent)

        setContent {
            CrimsonGildedTheme {
                CrimsonCalendarRoot(viewModel = viewModel)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingIntent(intent)
    }

    private fun handleIncomingIntent(intent: Intent?) {
        if (intent == null) return
        val targetDate = intent.getStringExtra(NotificationHelper.EXTRA_TARGET_DATE)
        val eventId = intent.getLongExtra(NotificationHelper.EXTRA_EVENT_ID, -1L)
            .takeIf { it > 0L }
        if (targetDate != null || eventId != null) {
            viewModel.handleDeepLink(targetDate, eventId)
        }
    }
}

@Composable
private fun CrimsonCalendarRoot(viewModel: CalendarViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var activeScreen by remember { mutableStateOf(ActiveScreen.HOME) }
    var editorTargetDate by remember { mutableStateOf<LocalDate?>(null) }
    var editingEvent by remember { mutableStateOf<CalendarEventEntity?>(null) }

    BackHandler(enabled = activeScreen != ActiveScreen.HOME) {
        activeScreen = ActiveScreen.HOME
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Unified atmospheric crimson-gilded bokeh or custom gallery backdrop across all screens
        AtmosphericBackground(
            customBackgroundPath = uiState.preferences.customBackgroundPath,
            backgroundVersion = uiState.preferences.backgroundVersion,
            scrimOpacity = uiState.preferences.scrimOpacity,
            blurRadiusDp = uiState.preferences.blurRadiusDp
        )

        when (activeScreen) {
            ActiveScreen.HOME -> {
                CalendarHomeScreen(
                    uiState = uiState,
                    viewModel = viewModel,
                    onOpenSettings = { activeScreen = ActiveScreen.SETTINGS },
                    onOpenHealthCheck = { activeScreen = ActiveScreen.HEALTH_CHECK },
                    onCreateEvent = { date ->
                        editingEvent = null
                        editorTargetDate = date
                    },
                    onEditEvent = { event ->
                        editingEvent = event
                        editorTargetDate = uiState.selectedDate
                    }
                )
            }

            ActiveScreen.SETTINGS -> {
                SettingsScreen(
                    preferences = uiState.preferences,
                    onBack = { activeScreen = ActiveScreen.HOME },
                    onOpenHealthCheck = { activeScreen = ActiveScreen.HEALTH_CHECK },
                    onPickBackgroundUri = { uri, cb -> viewModel.importCustomBackground(uri, cb) },
                    onResetDefaultBackground = { viewModel.resetBackgroundToDefault() },
                    onScrimOpacityChange = { viewModel.setScrimOpacity(it) },
                    onBlurRadiusChange = { viewModel.setBlurRadiusDp(it) },
                    onDefaultReminderChange = { days, h, m ->
                        viewModel.setDefaultReminder(days, h, m)
                    }
                )
            }

            ActiveScreen.HEALTH_CHECK -> {
                ReminderHealthScreen(
                    onBack = { activeScreen = ActiveScreen.HOME },
                    onTestReminderTrigger = { viewModel.scheduleTestReminderIn10Seconds() },
                    onAllCheckedReschedule = { viewModel.rescheduleAllReminders() },
                    onMarkVisited = { viewModel.markInitialHealthCheckSeen() }
                )
            }
        }

        // Event Create / Edit Modal Dialog
        val activeEditorDate = editorTargetDate
        if (activeEditorDate != null) {
            EventEditorDialog(
                initialDate = activeEditorDate,
                existingEvent = editingEvent,
                userPreferences = uiState.preferences,
                calendarEngine = viewModel.calendarEngine,
                recurrenceCalculator = viewModel.recurrenceCalculator,
                onDismiss = {
                    editorTargetDate = null
                    editingEvent = null
                },
                onSave = { savedEntity ->
                    viewModel.saveEvent(savedEntity) {
                        editorTargetDate = null
                        editingEvent = null
                    }
                },
                onDelete = if (editingEvent != null) {
                    { toDelete ->
                        viewModel.deleteEvent(toDelete) {
                            editorTargetDate = null
                            editingEvent = null
                        }
                    }
                } else null
            )
        }
    }
}
