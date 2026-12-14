package com.crimsoncalendar.app.reminder

import android.app.AlarmManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.UserManager
import com.crimsoncalendar.app.CrimsonCalendarApp
import com.crimsoncalendar.app.widget.MidnightWidgetScheduler
import com.crimsoncalendar.app.widget.WidgetUpdater
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * System-level self-recovery receiver.
 * Re-scans Room database and restores all future alarms + midnight widget refresh after:
 * - Device reboot (BOOT_COMPLETED / LOCKED_BOOT_COMPLETED)
 * - Manual time or timezone adjustment (TIME_SET / TIMEZONE_CHANGED)
 * - APK upgrade / reinstall over existing data (MY_PACKAGE_REPLACED)
 * - Exact alarm permission grant (SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED)
 */
class BootAndSystemReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action !in HANDLED_ACTIONS) return

        val appContext = context.applicationContext
        val userManager = appContext.getSystemService(Context.USER_SERVICE) as? UserManager
        // During LOCKED_BOOT_COMPLETED before user unlock, credential-encrypted Room DB is unavailable.
        // BOOT_COMPLETED will fire right after unlock and complete full restoration.
        if (userManager != null && !userManager.isUserUnlocked) {
            return
        }

        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val app = appContext as CrimsonCalendarApp
                app.eventRepository.rescheduleAllReminders()
                MidnightWidgetScheduler.scheduleNextMidnight(appContext)
                WidgetUpdater.refreshAllWidgets(appContext)
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        private const val ACTION_EXACT_ALARM_PERMISSION_CHANGED =
            "android.app.action.SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED"

        private val HANDLED_ACTIONS = setOf(
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_LOCKED_BOOT_COMPLETED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            ACTION_EXACT_ALARM_PERMISSION_CHANGED
        )
    }
}
