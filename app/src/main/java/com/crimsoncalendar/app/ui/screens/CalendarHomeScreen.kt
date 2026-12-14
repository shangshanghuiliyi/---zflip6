package com.crimsoncalendar.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.crimsoncalendar.app.data.local.CalendarEventEntity
import com.crimsoncalendar.app.data.local.RecurrenceType
import com.crimsoncalendar.app.domain.calendar.CalendarGridCell
import com.crimsoncalendar.app.domain.calendar.DayCalendarInfo
import com.crimsoncalendar.app.domain.calendar.HolidayBadge
import com.crimsoncalendar.app.domain.calendar.MonthGridData
import com.crimsoncalendar.app.domain.recurrence.EventOccurrence
import com.crimsoncalendar.app.reminder.ReminderHealthChecker
import com.crimsoncalendar.app.ui.CalendarUiState
import com.crimsoncalendar.app.ui.CalendarViewModel
import com.crimsoncalendar.app.ui.components.DuckIllustration
import com.crimsoncalendar.app.ui.components.GildedCard
import com.crimsoncalendar.app.ui.components.GildedDivider
import com.crimsoncalendar.app.ui.components.YearMonthJumpDialog
import com.crimsoncalendar.app.ui.theme.CrimsonPalette
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth
import java.util.Locale

private const val MIN_YEAR = 1900
private const val MAX_YEAR = 2100
private const val TOTAL_MONTH_PAGES = (MAX_YEAR - MIN_YEAR + 1) * 12

private fun yearMonthToPage(ym: YearMonth): Int {
    return ((ym.year - MIN_YEAR) * 12 + (ym.monthValue - 1)).coerceIn(0, TOTAL_MONTH_PAGES - 1)
}

private fun pageToYearMonth(page: Int): YearMonth {
    val safePage = page.coerceIn(0, TOTAL_MONTH_PAGES - 1)
    return YearMonth.of(MIN_YEAR + safePage / 12, (safePage % 12) + 1)
}

@Composable
fun CalendarHomeScreen(
    uiState: CalendarUiState,
    viewModel: CalendarViewModel,
    onOpenSettings: () -> Unit,
    onOpenHealthCheck: () -> Unit,
    onCreateEvent: (LocalDate) -> Unit,
    onEditEvent: (CalendarEventEntity) -> Unit
) {
    val context = LocalContext.current
    var healthStatus by remember { mutableStateOf(ReminderHealthChecker.inspect(context)) }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        viewModel.refreshTodayIfNeeded()
        healthStatus = ReminderHealthChecker.inspect(context)
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        // Automatic Z Flip 6 FlexWindow (3.4-inch near-square cover screen) detection
        val aspectRatio = if (maxWidth.value > 0f) maxHeight.value / maxWidth.value else 2f
        val isCoverScreen = (maxWidth < 360.dp && aspectRatio < 1.35f) || maxHeight < 420.dp

        if (isCoverScreen) {
            val todayInfo = remember(uiState.today) { viewModel.getDayInfo(uiState.today) }
            val currentMonthGrid = remember(uiState.today) {
                viewModel.getMonthGrid(uiState.today.year, uiState.today.monthValue, uiState.today)
            }
            val currentMonthOccurrences = remember(uiState.allEvents, uiState.today) {
                viewModel.getOccurrencesInMonth(
                    events = uiState.allEvents,
                    year = uiState.today.year,
                    month = uiState.today.monthValue,
                    today = uiState.today
                )
            }
            CoverScreenView(
                todayInfo = todayInfo,
                upcomingOccurrences = uiState.upcomingOccurrences,
                currentMonthGrid = currentMonthGrid,
                monthEventDates = currentMonthOccurrences.keys,
                onEventClick = { onEditEvent(it.event) },
                onAddEventClick = { onCreateEvent(uiState.today) }
            )
        } else {
            InnerCalendarScreen(
                uiState = uiState,
                viewModel = viewModel,
                healthAllGreen = healthStatus.allGreen,
                onOpenSettings = onOpenSettings,
                onOpenHealthCheck = onOpenHealthCheck,
                onCreateEvent = onCreateEvent,
                onEditEvent = onEditEvent
            )
        }
    }
}

@Composable
private fun InnerCalendarScreen(
    uiState: CalendarUiState,
    viewModel: CalendarViewModel,
    healthAllGreen: Boolean,
    onOpenSettings: () -> Unit,
    onOpenHealthCheck: () -> Unit,
    onCreateEvent: (LocalDate) -> Unit,
    onEditEvent: (CalendarEventEntity) -> Unit
) {
    val scope = rememberCoroutineScope()
    var showJumpDialog by remember { mutableStateOf(false) }
    var showAllUpcomingTab by remember { mutableStateOf(false) }

    val pagerState = rememberPagerState(
        initialPage = yearMonthToPage(uiState.displayedYearMonth),
        pageCount = { TOTAL_MONTH_PAGES }
    )

    // Sync ViewModel displayed month when user swipes pager
    LaunchedEffect(pagerState.currentPage) {
        val pagedYm = pageToYearMonth(pagerState.currentPage)
        if (pagedYm != uiState.displayedYearMonth) {
            viewModel.setDisplayedMonth(pagedYm)
        }
    }

    // Sync pager when user jumps via dialog, "今" button, or notification deep link
    LaunchedEffect(uiState.displayedYearMonth) {
        val targetPage = yearMonthToPage(uiState.displayedYearMonth)
        if (pagerState.currentPage != targetPage) {
            pagerState.animateScrollToPage(targetPage)
        }
    }

    val currentYm = uiState.displayedYearMonth
    val todayInfo = remember(uiState.today) { viewModel.getDayInfo(uiState.today) }
    val selectedDayInfo = remember(uiState.selectedDate) { viewModel.getDayInfo(uiState.selectedDate) }
    val selectedMonthGrid = remember(currentYm, uiState.today) {
        viewModel.getMonthGrid(currentYm.year, currentYm.monthValue, uiState.today)
    }
    val selectedDateOccurrences = remember(uiState.allEvents, uiState.selectedDate, uiState.today) {
        val monthMap = viewModel.getOccurrencesInMonth(
            events = uiState.allEvents,
            year = uiState.selectedDate.year,
            month = uiState.selectedDate.monthValue,
            today = uiState.today
        )
        monthMap[uiState.selectedDate].orEmpty()
    }

    val isNotTodayMonth = currentYm != YearMonth.from(uiState.today) || uiState.selectedDate != uiState.today

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
            contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 8.dp, bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 1. Atmospheric Visual Hero Header (designed for 22:9 tall Z Flip 6 inner screen)
            item(key = "hero_header") {
                HeroHeaderSection(
                    displayedYm = currentYm,
                    ganZhiYear = selectedMonthGrid.ganZhiYear,
                    zodiac = selectedMonthGrid.zodiac,
                    todayInfo = todayInfo,
                    nearestUpcoming = uiState.upcomingOccurrences.firstOrNull(),
                    showTodayPill = isNotTodayMonth,
                    healthAllGreen = healthAllGreen,
                    showInitialHealthHint = !uiState.preferences.hasCompletedInitialHealthCheck && !healthAllGreen,
                    onYearMonthClick = { showJumpDialog = true },
                    onTodayClick = {
                        viewModel.jumpToToday()
                        scope.launch {
                            pagerState.animateScrollToPage(yearMonthToPage(YearMonth.from(uiState.today)))
                        }
                    },
                    onOpenHealthCheck = onOpenHealthCheck,
                    onOpenSettings = onOpenSettings,
                    onNearestEventClick = { occ ->
                        viewModel.selectDate(occ.solarDate)
                    }
                )
            }

            // 2. Dual-Calendar 7-Column Swipeable Month Grid Card
            item(key = "month_grid_card") {
                GildedCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 18.dp,
                    backgroundColor = CrimsonPalette.FrostedCardBg
                ) {
                    Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 12.dp)) {
                        // Weekday header (Mon..Sun)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 6.dp)
                        ) {
                            listOf("一", "二", "三", "四", "五", "六", "日").forEachIndexed { idx, dayName ->
                                Text(
                                    text = dayName,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = if (idx >= 5) CrimsonPalette.ChampagneGold
                                    else CrimsonPalette.LunarMutedText,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        GildedDivider(modifier = Modifier.padding(horizontal = 6.dp))
                        Spacer(modifier = Modifier.height(6.dp))

                        HorizontalPager(
                            state = pagerState,
                            modifier = Modifier.fillMaxWidth()
                        ) { page ->
                            val pageYm = pageToYearMonth(page)
                            val gridData = remember(pageYm, uiState.today) {
                                viewModel.getMonthGrid(pageYm.year, pageYm.monthValue, uiState.today)
                            }
                            val monthOccurrences = remember(uiState.allEvents, pageYm, uiState.today) {
                                viewModel.getOccurrencesInMonth(
                                    events = uiState.allEvents,
                                    year = pageYm.year,
                                    month = pageYm.monthValue,
                                    today = uiState.today
                                )
                            }

                            MonthGridContent(
                                gridData = gridData,
                                selectedDate = uiState.selectedDate,
                                occurrencesByDate = monthOccurrences,
                                onDateClick = { clickedDate ->
                                    showAllUpcomingTab = false
                                    viewModel.selectDate(clickedDate)
                                }
                            )
                        }
                    }
                }
            }

            // 3. Selected Date Banner & Agenda Switcher
            item(key = "agenda_header") {
                SelectedDateAgendaHeader(
                    selectedDayInfo = selectedDayInfo,
                    showAllUpcoming = showAllUpcomingTab,
                    upcomingCount = uiState.upcomingOccurrences.size,
                    onToggleMode = { showAllUpcomingTab = it }
                )
            }

            // 4. Agenda Event Cards or Cute Minimalist Duck Empty State
            val displayedList = if (showAllUpcomingTab) {
                uiState.upcomingOccurrences
            } else {
                selectedDateOccurrences
            }

            if (displayedList.isEmpty()) {
                item(key = "empty_agenda") {
                    EmptyAgendaDuckCard(
                        isAllUpcomingMode = showAllUpcomingTab,
                        selectedDate = uiState.selectedDate,
                        onAddClick = { onCreateEvent(uiState.selectedDate) }
                    )
                }
            } else {
                items(
                    items = displayedList,
                    key = { "${it.event.id}_${it.solarDate}" }
                ) { occ ->
                    val isHighlighted = uiState.highlightedEventId == occ.event.id
                    EventAgendaCard(
                        occurrence = occ,
                        highlighted = isHighlighted,
                        onClick = {
                            if (isHighlighted) viewModel.clearHighlightedEvent()
                            onEditEvent(occ.event)
                        }
                    )
                }
            }
        }

        // Floating Gilded-Crimson "+" Button
        FloatingActionButton(
            onClick = { onCreateEvent(uiState.selectedDate) },
            containerColor = CrimsonPalette.CrimsonPrimary,
            contentColor = CrimsonPalette.IvoryText,
            shape = CircleShape,
            elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 8.dp),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(end = 18.dp, bottom = 18.dp)
                .border(1.1.dp, CrimsonPalette.ChampagneGold, CircleShape)
        ) {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = "新建日程",
                tint = CrimsonPalette.IvoryText,
                modifier = Modifier.size(26.dp)
            )
        }
    }

    if (showJumpDialog) {
        YearMonthJumpDialog(
            initialYear = currentYm.year,
            initialMonth = currentYm.monthValue,
            onDismiss = { showJumpDialog = false },
            onConfirm = { y, m ->
                showJumpDialog = false
                viewModel.jumpToYearMonth(y, m)
            }
        )
    }
}

@Composable
private fun HeroHeaderSection(
    displayedYm: YearMonth,
    ganZhiYear: String,
    zodiac: String,
    todayInfo: DayCalendarInfo,
    nearestUpcoming: EventOccurrence?,
    showTodayPill: Boolean,
    healthAllGreen: Boolean,
    showInitialHealthHint: Boolean,
    onYearMonthClick: () -> Unit,
    onTodayClick: () -> Unit,
    onOpenHealthCheck: () -> Unit,
    onOpenSettings: () -> Unit,
    onNearestEventClick: (EventOccurrence) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp, bottom = 4.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Top navigation row
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Tappable Year-Month Hero Title
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .clickable(onClick = onYearMonthClick)
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "${displayedYm.year}年 ${displayedYm.monthValue}月",
                            style = MaterialTheme.typography.headlineMedium,
                            color = CrimsonPalette.IvoryText,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.width(2.dp))
                        Icon(
                            imageVector = Icons.Rounded.ExpandMore,
                            contentDescription = "切换年月",
                            tint = CrimsonPalette.ChampagneGold,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Text(
                        text = "${ganZhiYear}年 · ${zodiac}年  |  今日 ${todayInfo.lunarBrief}",
                        fontSize = 12.sp,
                        color = CrimsonPalette.ChampagneGold.copy(alpha = 0.90f)
                    )
                }
            }

            // Right utility actions: Gilded "今" capsule, Health Check shield, Settings gear
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (showTodayPill) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(CrimsonPalette.CrimsonPrimary.copy(alpha = 0.90f))
                            .border(0.9.dp, CrimsonPalette.ChampagneGold, RoundedCornerShape(14.dp))
                            .clickable(onClick = onTodayClick)
                            .padding(horizontal = 11.dp, vertical = 5.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "今",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = CrimsonPalette.IvoryText
                        )
                    }
                }

                IconButton(onClick = onOpenHealthCheck) {
                    Box {
                        Icon(
                            imageVector = Icons.Rounded.Shield,
                            contentDescription = "提醒体检中心",
                            tint = if (healthAllGreen) CrimsonPalette.ChampagneGold
                            else CrimsonPalette.HealthWarn,
                            modifier = Modifier.size(22.dp)
                        )
                        if (!healthAllGreen) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .align(Alignment.TopEnd)
                                    .clip(CircleShape)
                                    .background(CrimsonPalette.HealthError)
                            )
                        }
                    }
                }

                IconButton(onClick = onOpenSettings) {
                    Icon(
                        imageVector = Icons.Rounded.Settings,
                        contentDescription = "外观与设置",
                        tint = CrimsonPalette.ChampagneGold,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }

        // Atmospheric Hero Strip: showcases background art + today's solar term or nearest countdown
        Spacer(modifier = Modifier.height(6.dp))
        GildedCard(
            modifier = Modifier
                .fillMaxWidth()
                .let { mod ->
                    if (nearestUpcoming != null) mod.clickable { onNearestEventClick(nearestUpcoming) }
                    else mod
                },
            cornerRadius = 14.dp,
            backgroundColor = CrimsonPalette.FrostedCardBg.copy(alpha = 0.68f)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = CrimsonPalette.ChampagneGold,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    if (nearestUpcoming != null) {
                        Column {
                            Text(
                                text = "最近大事：${nearestUpcoming.event.title}",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = CrimsonPalette.IvoryText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${nearestUpcoming.solarDate} · 农历${nearestUpcoming.lunarMonthDayDisplay}",
                                fontSize = 11.sp,
                                color = CrimsonPalette.LunarMutedText
                            )
                        }
                    } else {
                        val todayAccent = todayInfo.festivalName
                            ?: todayInfo.solarTerm
                            ?: "${todayInfo.lunar.ganZhiYear}年 ${todayInfo.lunarBrief}"
                        Column {
                            Text(
                                text = "今日节令 · $todayAccent",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = CrimsonPalette.IvoryText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "点击右下角「+」添加公历或农历重要日程与提前提醒",
                                fontSize = 11.sp,
                                color = CrimsonPalette.LunarMutedText
                            )
                        }
                    }
                }

                if (nearestUpcoming != null) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(
                                if (nearestUpcoming.daysUntil == 0L) CrimsonPalette.CrimsonPrimary
                                else CrimsonPalette.ChampagneGold.copy(alpha = 0.16f)
                            )
                            .border(
                                0.7.dp,
                                CrimsonPalette.ChampagneGold.copy(alpha = 0.8f),
                                RoundedCornerShape(10.dp)
                            )
                            .padding(horizontal = 9.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = nearestUpcoming.countdownShortText,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (nearestUpcoming.daysUntil == 0L) CrimsonPalette.IvoryText
                            else CrimsonPalette.ChampagneGold
                        )
                    }
                }
            }
        }

        // First-launch Samsung reminder health prompt banner
        if (showInitialHealthHint) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(CrimsonPalette.CrimsonPrimary.copy(alpha = 0.28f))
                    .border(0.7.dp, CrimsonPalette.ChampagneGold.copy(alpha = 0.7f), RoundedCornerShape(12.dp))
                    .clickable(onClick = onOpenHealthCheck)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Shield,
                        contentDescription = null,
                        tint = CrimsonPalette.ChampagneGold,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "首次使用建议完成「提醒体检」，防止三星息屏杀后台漏推",
                        fontSize = 11.sp,
                        color = CrimsonPalette.IvoryText
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "去体检",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = CrimsonPalette.ChampagneGold
                )
            }
        }
    }
}

@Composable
private fun MonthGridContent(
    gridData: MonthGridData,
    selectedDate: LocalDate,
    occurrencesByDate: Map<LocalDate, List<EventOccurrence>>,
    onDateClick: (LocalDate) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        gridData.cells.chunked(7).forEach { weekCells ->
            Row(modifier = Modifier.fillMaxWidth()) {
                weekCells.forEach { cell ->
                    val eventsForDay = occurrencesByDate[cell.date].orEmpty()
                    CalendarDayCell(
                        cell = cell,
                        isSelected = cell.date == selectedDate,
                        eventCount = eventsForDay.size,
                        onClick = { onDateClick(cell.date) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun CalendarDayCell(
    cell: CalendarGridCell,
    isSelected: Boolean,
    eventCount: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val alphaFactor = if (cell.isCurrentMonth) 1f else 0.34f
    val cellShape = RoundedCornerShape(12.dp)

    val bgColor = when {
        isSelected -> CrimsonPalette.CrimsonPrimary.copy(alpha = 0.90f)
        cell.isToday -> CrimsonPalette.ChampagneGold.copy(alpha = 0.12f)
        else -> Color.Transparent
    }
    val borderColor = when {
        isSelected -> CrimsonPalette.ChampagneGold
        cell.isToday -> CrimsonPalette.ChampagneGold.copy(alpha = 0.85f)
        else -> Color.Transparent
    }
    val borderWidth = when {
        isSelected -> 1.1.dp
        cell.isToday -> 1.0.dp
        else -> 0.dp
    }

    Box(
        modifier = modifier
            .height(58.dp)
            .padding(horizontal = 1.5.dp, vertical = 1.dp)
            .clip(cellShape)
            .background(bgColor)
            .then(
                if (borderWidth > 0.dp) Modifier.border(borderWidth, borderColor, cellShape)
                else Modifier
            )
            .clickable(onClick = onClick)
            .padding(top = 4.dp, bottom = 3.dp, start = 2.dp, end = 2.dp)
    ) {
        // Top-right statutory Rest (休) / Makeup Workday (班) badge
        if (cell.info.holidayBadge != HolidayBadge.NONE) {
            val isRest = cell.info.holidayBadge == HolidayBadge.REST
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(end = 2.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(
                        (if (isRest) CrimsonPalette.BadgeRestBg else CrimsonPalette.BadgeWorkBg)
                            .copy(alpha = if (isSelected) 0.95f else 0.85f * alphaFactor)
                    )
                    .padding(horizontal = 3.dp, vertical = 0.5.dp)
            ) {
                Text(
                    text = if (isRest) "休" else "班",
                    fontSize = 8.sp,
                    lineHeight = 9.sp,
                    fontWeight = FontWeight.Bold,
                    color = (if (isRest) CrimsonPalette.BadgeRestText else CrimsonPalette.BadgeWorkText)
                        .copy(alpha = alphaFactor)
                )
            }
        }

        // Centered Solar Number + Lunar/Term/Festival Label + Event Indicator Dots
        Column(
            modifier = Modifier.align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = "${cell.date.dayOfMonth}",
                fontSize = 15.sp,
                lineHeight = 17.sp,
                fontWeight = if (isSelected || cell.isToday) FontWeight.Bold else FontWeight.Medium,
                color = when {
                    isSelected -> CrimsonPalette.IvoryText
                    cell.isToday -> CrimsonPalette.ChampagneGold
                    cell.info.isWeekend && cell.isCurrentMonth -> CrimsonPalette.IvoryText.copy(alpha = 0.92f)
                    else -> CrimsonPalette.IvoryText.copy(alpha = alphaFactor)
                }
            )

            Spacer(modifier = Modifier.height(1.dp))

            Text(
                text = cell.info.gridSubLabel,
                fontSize = 9.5.sp,
                lineHeight = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Clip,
                color = when {
                    isSelected -> CrimsonPalette.IvoryText.copy(alpha = 0.94f)
                    cell.info.isGildedLabel -> CrimsonPalette.ChampagneGold.copy(alpha = alphaFactor)
                    else -> CrimsonPalette.LunarMutedText.copy(alpha = alphaFactor)
                }
            )

            Spacer(modifier = Modifier.height(2.dp))

            // Event indicator dots
            if (eventCount > 0) {
                Row(horizontalArrangement = Arrangement.spacedBy(2.5.dp)) {
                    val dots = eventCount.coerceAtMost(3)
                    repeat(dots) { idx ->
                        Box(
                            modifier = Modifier
                                .size(4.5.dp)
                                .clip(CircleShape)
                                .background(
                                    when {
                                        isSelected -> CrimsonPalette.IvoryText
                                        idx == 0 -> CrimsonPalette.ChampagneGold.copy(alpha = alphaFactor)
                                        else -> CrimsonPalette.CrimsonBright.copy(alpha = alphaFactor)
                                    }
                                )
                        )
                    }
                }
            } else {
                Spacer(modifier = Modifier.height(4.5.dp))
            }
        }
    }
}

@Composable
private fun SelectedDateAgendaHeader(
    selectedDayInfo: DayCalendarInfo,
    showAllUpcoming: Boolean,
    upcomingCount: Int,
    onToggleMode: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            val detailLine = buildString {
                append("${selectedDayInfo.date.monthValue}月${selectedDayInfo.date.dayOfMonth}日 · 周${selectedDayInfo.weekdayChinese}")
                selectedDayInfo.festivalName?.let { append(" · $it") }
                    ?: selectedDayInfo.solarTerm?.let { append(" · $it") }
            }
            Text(
                text = detailLine,
                style = MaterialTheme.typography.titleMedium,
                color = CrimsonPalette.IvoryText,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = "${selectedDayInfo.lunar.ganZhiYear}年 · ${selectedDayInfo.lunarBrief}" +
                    (selectedDayInfo.holidayName?.let { " · $it" } ?: ""),
                fontSize = 12.sp,
                color = CrimsonPalette.ChampagneGold
            )
        }

        // Toggle between Selected Day's events vs All Upcoming events
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .background(CrimsonPalette.FrostedSurfaceChip)
                .border(0.7.dp, CrimsonPalette.DeepBronzeGold, RoundedCornerShape(10.dp))
                .padding(2.dp)
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (!showAllUpcoming) CrimsonPalette.CrimsonPrimary else Color.Transparent)
                    .clickable { onToggleMode(false) }
                    .padding(horizontal = 9.dp, vertical = 4.dp)
            ) {
                Text(
                    text = "当日",
                    fontSize = 11.sp,
                    color = if (!showAllUpcoming) CrimsonPalette.IvoryText else CrimsonPalette.LunarMutedText
                )
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (showAllUpcoming) CrimsonPalette.CrimsonPrimary else Color.Transparent)
                    .clickable { onToggleMode(true) }
                    .padding(horizontal = 9.dp, vertical = 4.dp)
            ) {
                Text(
                    text = "近期($upcomingCount)",
                    fontSize = 11.sp,
                    color = if (showAllUpcoming) CrimsonPalette.IvoryText else CrimsonPalette.LunarMutedText
                )
            }
        }
    }
}

@Composable
private fun EventAgendaCard(
    occurrence: EventOccurrence,
    highlighted: Boolean,
    onClick: () -> Unit
) {
    val event = occurrence.event
    val recurrenceLabel = when (event.recurrenceType) {
        RecurrenceType.YEARLY_SOLAR -> "每年公历"
        RecurrenceType.YEARLY_LUNAR -> "每年农历"
        else -> "单次"
    }

    val remindSummary = if (event.reminderEnabled) {
        val daysText = event.parsedRemindDaysBefore().joinToString("/") {
            if (it == 0) "当天" else "提前${it}天"
        }
        val timeText = String.format(Locale.US, "%02d:%02d", event.remindHour, event.remindMinute)
        "$daysText $timeText"
    } else {
        "未开启提醒"
    }

    GildedCard(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        cornerRadius = 16.dp,
        backgroundColor = if (highlighted) CrimsonPalette.CrimsonPrimary.copy(alpha = 0.25f)
        else CrimsonPalette.FrostedCardBg,
        borderWidth = if (highlighted) 1.4.dp else 0.8.dp
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(
                                if (event.recurrenceType == RecurrenceType.YEARLY_LUNAR) CrimsonPalette.ChampagneGold
                                else CrimsonPalette.CrimsonBright
                            )
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = event.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = CrimsonPalette.IvoryText,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(
                            when {
                                occurrence.daysUntil == 0L -> CrimsonPalette.CrimsonPrimary
                                occurrence.isPast -> CrimsonPalette.FrostedSurfaceChip
                                else -> CrimsonPalette.ChampagneGold.copy(alpha = 0.16f)
                            }
                        )
                        .border(
                            0.6.dp,
                            if (occurrence.isPast) CrimsonPalette.DeepBronzeGold
                            else CrimsonPalette.ChampagneGold.copy(alpha = 0.75f),
                            RoundedCornerShape(8.dp)
                        )
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = occurrence.countdownShortText,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = when {
                            occurrence.daysUntil == 0L -> CrimsonPalette.IvoryText
                            occurrence.isPast -> CrimsonPalette.LunarMutedText
                            else -> CrimsonPalette.ChampagneGold
                        }
                    )
                }
            }

            // Mandatory next solar date + countdown text
            Text(
                text = occurrence.nextSolarSummaryText,
                fontSize = 12.sp,
                color = CrimsonPalette.ChampagneGold
            )

            // Meta tags: Recurrence + Lunar Date + Reminder Time
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Repeat,
                        contentDescription = null,
                        tint = CrimsonPalette.LunarMutedText,
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(
                        text = "$recurrenceLabel · 农历${occurrence.lunarMonthDayDisplay}",
                        fontSize = 11.sp,
                        color = CrimsonPalette.LunarMutedText
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.NotificationsActive,
                        contentDescription = null,
                        tint = if (event.reminderEnabled) CrimsonPalette.ChampagneGold else CrimsonPalette.SubtleHintText,
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(
                        text = remindSummary,
                        fontSize = 11.sp,
                        color = if (event.reminderEnabled) CrimsonPalette.IvoryText.copy(alpha = 0.85f)
                        else CrimsonPalette.SubtleHintText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (occurrence.fallbackNote != null) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Info,
                        contentDescription = null,
                        tint = CrimsonPalette.HealthWarn,
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = occurrence.fallbackNote,
                        fontSize = 11.sp,
                        color = CrimsonPalette.HealthWarn
                    )
                }
            }

            if (event.note.isNotBlank()) {
                Text(
                    text = event.note,
                    fontSize = 12.sp,
                    color = CrimsonPalette.LunarMutedText,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun EmptyAgendaDuckCard(
    isAllUpcomingMode: Boolean,
    selectedDate: LocalDate,
    onAddClick: () -> Unit
) {
    GildedCard(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onAddClick),
        cornerRadius = 16.dp,
        backgroundColor = CrimsonPalette.FrostedCardBg.copy(alpha = 0.72f)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 22.dp, horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            DuckIllustration(size = 64.dp)
            Text(
                text = if (isAllUpcomingMode) "岁月静好 · 暂无待办日程"
                else "暖烛清夜 · 当日无日程安排",
                style = MaterialTheme.typography.titleMedium,
                color = CrimsonPalette.IvoryText
            )
            Text(
                text = "轻触此处为 ${selectedDate.monthValue}月${selectedDate.dayOfMonth}日 新建公历或农历提醒",
                fontSize = 12.sp,
                color = CrimsonPalette.ChampagneGold.copy(alpha = 0.85f)
            )
        }
    }
}
