package com.crimsoncalendar.app.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.view.View
import android.widget.RemoteViews
import androidx.core.content.ContextCompat
import com.crimsoncalendar.app.CrimsonCalendarApp
import com.crimsoncalendar.app.MainActivity
import com.crimsoncalendar.app.R
import com.crimsoncalendar.app.domain.calendar.DayCalendarInfo
import com.crimsoncalendar.app.domain.calendar.HolidayBadge
import com.crimsoncalendar.app.domain.recurrence.EventOccurrence
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.time.LocalDate

/**
 * Renders both the 4x2 Wide and 2x2 Compact crimson-gilded RemoteViews widgets cleanly
 * for maximum stability on Samsung One UI Launcher and FlexWindow widget hosts.
 */
object WidgetUpdater {

    const val ACTION_WIDGET_REFRESH = "com.crimsoncalendar.app.ACTION_WIDGET_REFRESH"

    private val updaterScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    fun refreshAllWidgets(context: Context) {
        val appContext = context.applicationContext
        updaterScope.launch {
            refreshAllWidgetsSuspend(appContext)
        }
    }

    suspend fun refreshAllWidgetsSuspend(context: Context) {
        val appContext = context.applicationContext
        val appWidgetManager = AppWidgetManager.getInstance(appContext)

        val wideIds = appWidgetManager.getAppWidgetIds(
            ComponentName(appContext, WideCalendarWidgetProvider::class.java)
        )
        val compactIds = appWidgetManager.getAppWidgetIds(
            ComponentName(appContext, CompactCalendarWidgetProvider::class.java)
        )
        if (wideIds.isEmpty() && compactIds.isEmpty()) return

        val app = appContext as CrimsonCalendarApp
        val today = LocalDate.now()
        val todayInfo = app.calendarEngine.getDayInfo(today)
        val events = runCatching { app.eventRepository.getAllEventsOnce() }.getOrElse { emptyList() }
        val upcoming = app.recurrenceCalculator.getUpcomingOccurrences(
            events = events,
            fromDate = today,
            limit = 3
        )

        if (wideIds.isNotEmpty()) {
            val wideViews = buildWideRemoteViews(appContext, todayInfo, upcoming)
            wideIds.forEach { id -> appWidgetManager.updateAppWidget(id, wideViews) }
        }

        if (compactIds.isNotEmpty()) {
            val compactViews = buildCompactRemoteViews(appContext, todayInfo, upcoming.firstOrNull())
            compactIds.forEach { id -> appWidgetManager.updateAppWidget(id, compactViews) }
        }
    }

    private fun buildWideRemoteViews(
        context: Context,
        todayInfo: DayCalendarInfo,
        upcoming: List<EventOccurrence>
    ): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_wide_layout)

        views.setTextViewText(
            R.id.tv_wide_month_week,
            "${todayInfo.date.monthValue}月 · 周${todayInfo.weekdayChinese}"
        )
        views.setTextViewText(R.id.tv_wide_solar_day, todayInfo.date.dayOfMonth.toString())
        views.setTextViewText(R.id.tv_wide_lunar, todayInfo.lunarBrief)

        val termText = todayInfo.festivalName
            ?: todayInfo.solarTerm
            ?: "${todayInfo.lunar.ganZhiYear}年 · ${todayInfo.lunar.zodiac}"
        views.setTextViewText(R.id.tv_wide_term, termText)

        bindHolidayBadge(context, views, R.id.tv_wide_holiday_badge, todayInfo.holidayBadge)

        val rowIds = listOf(
            Triple(R.id.ll_wide_event_1, R.id.tv_wide_title_1, R.id.tv_wide_days_1),
            Triple(R.id.ll_wide_event_2, R.id.tv_wide_title_2, R.id.tv_wide_days_2),
            Triple(R.id.ll_wide_event_3, R.id.tv_wide_title_3, R.id.tv_wide_days_3)
        )

        if (upcoming.isEmpty()) {
            views.setViewVisibility(R.id.tv_wide_empty, View.VISIBLE)
            rowIds.forEach { (containerId, _, _) ->
                views.setViewVisibility(containerId, View.GONE)
            }
        } else {
            views.setViewVisibility(R.id.tv_wide_empty, View.GONE)
            rowIds.forEachIndexed { idx, (containerId, titleId, daysId) ->
                val occ = upcoming.getOrNull(idx)
                if (occ != null) {
                    views.setViewVisibility(containerId, View.VISIBLE)
                    views.setTextViewText(titleId, occ.event.title)
                    views.setTextViewText(daysId, occ.countdownShortText)
                } else {
                    views.setViewVisibility(containerId, View.GONE)
                }
            }
        }

        views.setOnClickPendingIntent(R.id.widget_wide_root, buildLaunchAppIntent(context, 701))
        views.setOnClickPendingIntent(
            R.id.iv_wide_refresh,
            buildRefreshIntent(context, WideCalendarWidgetProvider::class.java, 702)
        )
        return views
    }

    private fun buildCompactRemoteViews(
        context: Context,
        todayInfo: DayCalendarInfo,
        nearest: EventOccurrence?
    ): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_compact_layout)

        views.setTextViewText(
            R.id.tv_compact_month_week,
            "${todayInfo.date.monthValue}月 · 周${todayInfo.weekdayChinese}"
        )
        views.setTextViewText(R.id.tv_compact_solar_day, todayInfo.date.dayOfMonth.toString())
        views.setTextViewText(R.id.tv_compact_lunar, todayInfo.lunar.monthDayDisplay)

        val termText = todayInfo.festivalName
            ?: todayInfo.solarTerm
            ?: "${todayInfo.lunar.ganZhiYear}年"
        views.setTextViewText(R.id.tv_compact_term, termText)

        bindHolidayBadge(context, views, R.id.tv_compact_holiday_badge, todayInfo.holidayBadge)

        if (nearest != null) {
            views.setTextViewText(R.id.tv_compact_event_title, nearest.event.title)
            views.setTextViewText(R.id.tv_compact_event_days, nearest.countdownShortText)
            views.setViewVisibility(R.id.tv_compact_event_days, View.VISIBLE)
        } else {
            views.setTextViewText(R.id.tv_compact_event_title, "岁月静好 · 暂无待办")
            views.setViewVisibility(R.id.tv_compact_event_days, View.GONE)
        }

        views.setOnClickPendingIntent(R.id.widget_compact_root, buildLaunchAppIntent(context, 703))
        views.setOnClickPendingIntent(
            R.id.iv_compact_refresh,
            buildRefreshIntent(context, CompactCalendarWidgetProvider::class.java, 704)
        )
        return views
    }

    private fun bindHolidayBadge(
        context: Context,
        views: RemoteViews,
        viewId: Int,
        badge: HolidayBadge
    ) {
        when (badge) {
            HolidayBadge.REST -> {
                views.setViewVisibility(viewId, View.VISIBLE)
                views.setTextViewText(viewId, "休")
                views.setInt(viewId, "setBackgroundResource", R.drawable.bg_widget_rest_badge)
                views.setTextColor(viewId, ContextCompat.getColor(context, R.color.badge_rest_text))
            }

            HolidayBadge.WORK -> {
                views.setViewVisibility(viewId, View.VISIBLE)
                views.setTextViewText(viewId, "班")
                views.setInt(viewId, "setBackgroundResource", R.drawable.bg_widget_work_badge)
                views.setTextColor(viewId, ContextCompat.getColor(context, R.color.badge_work_text))
            }

            HolidayBadge.NONE -> {
                views.setViewVisibility(viewId, View.GONE)
            }
        }
    }

    private fun buildLaunchAppIntent(context: Context, requestCode: Int): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        return PendingIntent.getActivity(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun buildRefreshIntent(
        context: Context,
        providerClass: Class<*>,
        requestCode: Int
    ): PendingIntent {
        val intent = Intent(context, providerClass).apply {
            action = ACTION_WIDGET_REFRESH
        }
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
