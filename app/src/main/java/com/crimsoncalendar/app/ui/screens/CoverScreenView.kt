package com.crimsoncalendar.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.crimsoncalendar.app.domain.calendar.DayCalendarInfo
import com.crimsoncalendar.app.domain.calendar.HolidayBadge
import com.crimsoncalendar.app.domain.calendar.MonthGridData
import com.crimsoncalendar.app.domain.recurrence.EventOccurrence
import com.crimsoncalendar.app.ui.components.DuckIllustration
import com.crimsoncalendar.app.ui.components.GildedCard
import com.crimsoncalendar.app.ui.components.GildedDivider
import com.crimsoncalendar.app.ui.theme.CrimsonPalette
import java.time.LocalDate

/**
 * Samsung Galaxy Z Flip 6 FlexWindow (3.4-inch near-square cover screen) minimal mode.
 * Triggered automatically when window width < 360dp and aspect ratio < 1.35.
 * Includes safe bottom/right padding to avoid the FlexWindow camera cutout.
 */
@Composable
fun CoverScreenView(
    todayInfo: DayCalendarInfo,
    upcomingOccurrences: List<EventOccurrence>,
    currentMonthGrid: MonthGridData,
    monthEventDates: Set<LocalDate>,
    onEventClick: (EventOccurrence) -> Unit,
    onAddEventClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showMiniMonth by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            // Reserve bottom & bottom-right safety padding to clear Z Flip 6 camera notch
            .padding(start = 10.dp, end = 12.dp, top = 8.dp, bottom = 42.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (!showMiniMonth) {
            // Today compact card
            GildedCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 14.dp,
                backgroundColor = CrimsonPalette.FrostedCardStrong
            ) {
                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.Bottom) {
                            Text(
                                text = "${todayInfo.date.monthValue}月${todayInfo.date.dayOfMonth}日",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = CrimsonPalette.IvoryText
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "周${todayInfo.weekdayChinese}",
                                fontSize = 12.sp,
                                color = CrimsonPalette.ChampagneGold,
                                modifier = Modifier.padding(bottom = 2.dp)
                            )
                        }

                        if (todayInfo.holidayBadge != HolidayBadge.NONE) {
                            val isRest = todayInfo.holidayBadge == HolidayBadge.REST
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(if (isRest) CrimsonPalette.BadgeRestBg else CrimsonPalette.BadgeWorkBg)
                                    .border(
                                        0.6.dp,
                                        if (isRest) CrimsonPalette.BadgeRestBorder else CrimsonPalette.BadgeWorkBorder,
                                        RoundedCornerShape(6.dp)
                                    )
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = if (isRest) "休" else "班",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isRest) CrimsonPalette.BadgeRestText else CrimsonPalette.BadgeWorkText
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(3.dp))

                    val lunarLine = buildString {
                        append("${todayInfo.lunar.ganZhiYear}年 · ")
                        append(todayInfo.lunarBrief)
                        todayInfo.festivalName?.let { append(" · $it") }
                            ?: todayInfo.solarTerm?.let { append(" · $it") }
                    }
                    Text(
                        text = lunarLine,
                        fontSize = 12.sp,
                        color = CrimsonPalette.ChampagneGold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Nearest 3 upcoming events card
            GildedCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 14.dp,
                backgroundColor = CrimsonPalette.FrostedCardBg
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "即将到来",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = CrimsonPalette.ChampagneGold
                        )

                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            // Compact toggle to view current month grid
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(CrimsonPalette.FrostedSurfaceChip)
                                    .border(0.6.dp, CrimsonPalette.AntiqueGold, RoundedCornerShape(10.dp))
                                    .clickable { showMiniMonth = true }
                                    .padding(horizontal = 8.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CalendarMonth,
                                    contentDescription = "查看本月",
                                    tint = CrimsonPalette.ChampagneGold,
                                    modifier = Modifier.size(12.dp)
                                )
                                Spacer(modifier = Modifier.width(3.dp))
                                Text(
                                    text = "查看本月",
                                    fontSize = 11.sp,
                                    color = CrimsonPalette.IvoryText
                                )
                            }

                            // Compact add button
                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .clip(CircleShape)
                                    .background(CrimsonPalette.CrimsonPrimary)
                                    .border(0.7.dp, CrimsonPalette.ChampagneGold, CircleShape)
                                    .clickable(onClick = onAddEventClick),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = "新建日程",
                                    tint = CrimsonPalette.IvoryText,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }

                    GildedDivider()

                    val top3 = upcomingOccurrences.take(3)
                    if (top3.isEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            DuckIllustration(size = 30.dp)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "灯暖岁安 · 暂无待办日程",
                                fontSize = 12.sp,
                                color = CrimsonPalette.LunarMutedText
                            )
                        }
                    } else {
                        top3.forEach { occ ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(CrimsonPalette.FrostedSurfaceChip.copy(alpha = 0.72f))
                                    .clickable { onEventClick(occ) }
                                    .padding(horizontal = 9.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = occ.event.title,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = CrimsonPalette.IvoryText,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${occ.solarDate} · ${occ.lunarMonthDayDisplay}",
                                        fontSize = 10.sp,
                                        color = CrimsonPalette.LunarMutedText,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(
                                            if (occ.daysUntil == 0L) CrimsonPalette.CrimsonPrimary
                                            else CrimsonPalette.ChampagneGold.copy(alpha = 0.16f)
                                        )
                                        .border(
                                            0.6.dp,
                                            CrimsonPalette.ChampagneGold.copy(alpha = 0.75f),
                                            RoundedCornerShape(8.dp)
                                        )
                                        .padding(horizontal = 7.dp, vertical = 3.dp)
                                ) {
                                    Text(
                                        text = occ.countdownShortText,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (occ.daysUntil == 0L) CrimsonPalette.IvoryText
                                        else CrimsonPalette.ChampagneGold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        } else {
            // Compact mini month view for FlexWindow
            GildedCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 14.dp,
                backgroundColor = CrimsonPalette.FrostedCardStrong
            ) {
                Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${currentMonthGrid.year}年${currentMonthGrid.month}月 · ${currentMonthGrid.ganZhiYear}年",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = CrimsonPalette.ChampagneGold
                        )
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(CrimsonPalette.FrostedSurfaceChip)
                                .clickable { showMiniMonth = false }
                                .padding(horizontal = 8.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "返回概览",
                                tint = CrimsonPalette.IvoryText,
                                modifier = Modifier.size(12.dp)
                            )
                            Spacer(modifier = Modifier.width(2.dp))
                            Text("返回", fontSize = 11.sp, color = CrimsonPalette.IvoryText)
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    // Weekday row
                    Row(modifier = Modifier.fillMaxWidth()) {
                        listOf("一", "二", "三", "四", "五", "六", "日").forEachIndexed { i, w ->
                            Text(
                                text = w,
                                fontSize = 10.sp,
                                color = if (i >= 5) CrimsonPalette.ChampagneGold else CrimsonPalette.LunarMutedText,
                                modifier = Modifier.weight(1f),
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    currentMonthGrid.cells.chunked(7).forEach { week ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 2.dp)
                        ) {
                            week.forEach { cell ->
                                val hasEvent = cell.date in monthEventDates
                                Column(
                                    modifier = Modifier.weight(1f),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(22.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (cell.isToday) CrimsonPalette.CrimsonPrimary
                                                else androidx.compose.ui.graphics.Color.Transparent
                                            )
                                            .border(
                                                width = if (cell.isToday) 0.8.dp else 0.dp,
                                                color = if (cell.isToday) CrimsonPalette.ChampagneGold
                                                else androidx.compose.ui.graphics.Color.Transparent,
                                                shape = CircleShape
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "${cell.date.dayOfMonth}",
                                            fontSize = 11.sp,
                                            fontWeight = if (cell.isToday) FontWeight.Bold else FontWeight.Normal,
                                            color = if (cell.isCurrentMonth) CrimsonPalette.IvoryText
                                            else CrimsonPalette.LunarMutedText.copy(alpha = 0.35f)
                                        )
                                    }
                                    if (hasEvent) {
                                        Box(
                                            modifier = Modifier
                                                .size(4.dp)
                                                .clip(CircleShape)
                                                .background(CrimsonPalette.ChampagneGold)
                                        )
                                    } else {
                                        Spacer(modifier = Modifier.height(4.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
