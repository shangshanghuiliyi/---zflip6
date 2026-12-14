package com.crimsoncalendar.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerDefaults
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.crimsoncalendar.app.data.local.CalendarEventEntity
import com.crimsoncalendar.app.data.local.RecurrenceType
import com.crimsoncalendar.app.data.preferences.UserPreferences
import com.crimsoncalendar.app.domain.calendar.DualCalendarEngine
import com.crimsoncalendar.app.domain.recurrence.RecurrenceCalculator
import com.crimsoncalendar.app.ui.components.GildedCard
import com.crimsoncalendar.app.ui.components.GildedDivider
import com.crimsoncalendar.app.ui.theme.CrimsonPalette
import java.time.LocalDate
import java.time.YearMonth
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun EventEditorDialog(
    initialDate: LocalDate,
    existingEvent: CalendarEventEntity?,
    userPreferences: UserPreferences,
    calendarEngine: DualCalendarEngine,
    recurrenceCalculator: RecurrenceCalculator,
    onDismiss: () -> Unit,
    onSave: (CalendarEventEntity) -> Unit,
    onDelete: ((CalendarEventEntity) -> Unit)? = null
) {
    val isEditing = existingEvent != null
    val initialLunar = remember(initialDate, existingEvent) {
        if (existingEvent != null) {
            Triple(existingEvent.lunarYear, existingEvent.lunarMonth, existingEvent.lunarDay)
        } else {
            val l = calendarEngine.solarToLunar(initialDate)
            Triple(l.lunarYear, l.lunarMonth, l.lunarDay)
        }
    }
    val initialIsLeap = remember(initialDate, existingEvent) {
        existingEvent?.isLeapMonth ?: calendarEngine.solarToLunar(initialDate).isLeapMonth
    }

    var title by remember { mutableStateOf(existingEvent?.title.orEmpty()) }
    var note by remember { mutableStateOf(existingEvent?.note.orEmpty()) }
    var titleError by remember { mutableStateOf(false) }

    // Date input mode: false = Solar (公历), true = Lunar (农历)
    var useLunarPicker by remember {
        mutableStateOf(existingEvent?.recurrenceType == RecurrenceType.YEARLY_LUNAR)
    }

    // Solar date state
    var solarYear by remember { mutableIntStateOf(existingEvent?.solarYear ?: initialDate.year) }
    var solarMonth by remember { mutableIntStateOf(existingEvent?.solarMonth ?: initialDate.monthValue) }
    var solarDay by remember { mutableIntStateOf(existingEvent?.solarDay ?: initialDate.dayOfMonth) }

    // Lunar date state
    var lunarYear by remember { mutableIntStateOf(initialLunar.first) }
    var lunarMonth by remember { mutableIntStateOf(initialLunar.second) }
    var lunarDay by remember { mutableIntStateOf(initialLunar.third) }
    var isLeapMonth by remember { mutableStateOf(initialIsLeap) }

    // Recurrence state: ONCE vs YEARLY (SOLAR / LUNAR)
    var isYearly by remember {
        mutableStateOf(existingEvent != null && existingEvent.recurrenceType != RecurrenceType.ONCE)
    }
    var yearlyByLunar by remember {
        mutableStateOf(existingEvent?.recurrenceType == RecurrenceType.YEARLY_LUNAR)
    }

    // Reminder config (defaults to enabled, [7], 19:00 or user's default preference)
    var reminderEnabled by remember { mutableStateOf(existingEvent?.reminderEnabled ?: true) }
    var selectedRemindDays by remember {
        mutableStateOf(
            existingEvent?.parsedRemindDaysBefore() ?: userPreferences.defaultRemindDays.ifEmpty { listOf(7) }
        )
    }
    var remindHour by remember {
        mutableIntStateOf(existingEvent?.remindHour ?: userPreferences.defaultRemindHour)
    }
    var remindMinute by remember {
        mutableIntStateOf(existingEvent?.remindMinute ?: userPreferences.defaultRemindMinute)
    }

    var showTimePicker by remember { mutableStateOf(false) }
    var showCustomDaysDialog by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    // Sync helpers between Solar and Lunar pickers
    fun syncSolarFromLunar(ly: Int, lm: Int, ld: Int, leap: Boolean) {
        val res = calendarEngine.lunarToSolar(ly, lm, ld, leap)
        solarYear = res.solarDate.year
        solarMonth = res.solarDate.monthValue
        solarDay = res.solarDate.dayOfMonth
    }

    fun syncLunarFromSolar(sy: Int, sm: Int, sd: Int) {
        val maxD = YearMonth.of(sy.coerceIn(1900, 2100), sm.coerceIn(1, 12)).lengthOfMonth()
        val safeDate = LocalDate.of(sy.coerceIn(1900, 2100), sm.coerceIn(1, 12), sd.coerceIn(1, maxD))
        val l = calendarEngine.solarToLunar(safeDate)
        lunarYear = l.lunarYear
        lunarMonth = l.lunarMonth
        lunarDay = l.lunarDay
        isLeapMonth = l.isLeapMonth
    }

    val effectiveRecurrenceType = when {
        !isYearly -> RecurrenceType.ONCE
        yearlyByLunar -> RecurrenceType.YEARLY_LUNAR
        else -> RecurrenceType.YEARLY_SOLAR
    }

    // Build draft entity for real-time next-occurrence & fallback preview
    val draftEntity = CalendarEventEntity(
        id = existingEvent?.id ?: 0L,
        title = title.trim().ifBlank { "未命名日程" },
        note = note.trim(),
        recurrenceType = effectiveRecurrenceType,
        solarYear = solarYear,
        solarMonth = solarMonth,
        solarDay = solarDay.coerceAtMost(YearMonth.of(solarYear, solarMonth).lengthOfMonth()),
        lunarYear = lunarYear,
        lunarMonth = lunarMonth,
        lunarDay = lunarDay,
        isLeapMonth = isLeapMonth,
        reminderEnabled = reminderEnabled,
        remindDaysBeforeJson = CalendarEventEntity.serializeRemindDays(
            selectedRemindDays.ifEmpty { listOf(7) }
        ),
        remindHour = remindHour,
        remindMinute = remindMinute,
        createdAt = existingEvent?.createdAt ?: System.currentTimeMillis()
    )

    val livePreview = remember(
        draftEntity.recurrenceType,
        draftEntity.solarYear,
        draftEntity.solarMonth,
        draftEntity.solarDay,
        draftEntity.lunarYear,
        draftEntity.lunarMonth,
        draftEntity.lunarDay,
        draftEntity.isLeapMonth
    ) {
        recurrenceCalculator.resolveNextOccurrence(draftEntity, LocalDate.now())
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        GildedCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 20.dp)
                .heightIn(max = 760.dp),
            cornerRadius = 22.dp,
            backgroundColor = CrimsonPalette.DialogSurface,
            borderWidth = 1.dp
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isEditing) "日程详情与编辑" else "新建双历日程",
                        style = MaterialTheme.typography.headlineSmall,
                        color = CrimsonPalette.ChampagneGold
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (isEditing && onDelete != null) {
                            IconButton(onClick = { showDeleteConfirm = true }) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = "删除日程",
                                    tint = CrimsonPalette.HealthError
                                )
                            }
                        }
                        IconButton(onClick = onDismiss) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "关闭",
                                tint = CrimsonPalette.LunarMutedText
                            )
                        }
                    }
                }

                GildedDivider()
                Spacer(modifier = Modifier.height(12.dp))

                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Title field
                    OutlinedTextField(
                        value = title,
                        onValueChange = {
                            title = it
                            if (titleError && it.isNotBlank()) titleError = false
                        },
                        label = { Text("事件标题（必填）") },
                        placeholder = { Text("如：妈妈农历生日、结婚纪念日、体检预约") },
                        singleLine = true,
                        isError = titleError,
                        supportingText = if (titleError) {
                            { Text("请输入事件标题", color = CrimsonPalette.HealthError) }
                        } else null,
                        colors = crimsonTextFieldColors(),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    // Date Picker Mode Toggle: Solar vs Lunar
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "事件日期",
                                style = MaterialTheme.typography.titleMedium,
                                color = CrimsonPalette.ChampagneGold
                            )
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(CrimsonPalette.FrostedSurfaceChip)
                                    .border(0.7.dp, CrimsonPalette.DeepBronzeGold, RoundedCornerShape(10.dp))
                                    .padding(2.dp)
                            ) {
                                SegmentedPill(
                                    label = "按公历选日",
                                    selected = !useLunarPicker,
                                    onClick = { useLunarPicker = false }
                                )
                                SegmentedPill(
                                    label = "按农历选日",
                                    selected = useLunarPicker,
                                    onClick = {
                                        syncLunarFromSolar(solarYear, solarMonth, solarDay)
                                        useLunarPicker = true
                                    }
                                )
                            }
                        }

                        if (!useLunarPicker) {
                            // Solar steppers
                            val maxSolarDay = YearMonth.of(solarYear, solarMonth).lengthOfMonth()
                            if (solarDay > maxSolarDay) solarDay = maxSolarDay

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                NumberStepperBox(
                                    label = "公历年",
                                    valueText = "${solarYear}年",
                                    onMinus = {
                                        if (solarYear > 1900) {
                                            solarYear--
                                            solarDay = solarDay.coerceAtMost(YearMonth.of(solarYear, solarMonth).lengthOfMonth())
                                            syncLunarFromSolar(solarYear, solarMonth, solarDay)
                                        }
                                    },
                                    onPlus = {
                                        if (solarYear < 2100) {
                                            solarYear++
                                            solarDay = solarDay.coerceAtMost(YearMonth.of(solarYear, solarMonth).lengthOfMonth())
                                            syncLunarFromSolar(solarYear, solarMonth, solarDay)
                                        }
                                    },
                                    modifier = Modifier.weight(1.2f)
                                )
                                NumberStepperBox(
                                    label = "月",
                                    valueText = "${solarMonth}月",
                                    onMinus = {
                                        solarMonth = if (solarMonth > 1) solarMonth - 1 else 12
                                        solarDay = solarDay.coerceAtMost(YearMonth.of(solarYear, solarMonth).lengthOfMonth())
                                        syncLunarFromSolar(solarYear, solarMonth, solarDay)
                                    },
                                    onPlus = {
                                        solarMonth = if (solarMonth < 12) solarMonth + 1 else 1
                                        solarDay = solarDay.coerceAtMost(YearMonth.of(solarYear, solarMonth).lengthOfMonth())
                                        syncLunarFromSolar(solarYear, solarMonth, solarDay)
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                                NumberStepperBox(
                                    label = "日",
                                    valueText = "${solarDay}日",
                                    onMinus = {
                                        solarDay = if (solarDay > 1) solarDay - 1 else maxSolarDay
                                        syncLunarFromSolar(solarYear, solarMonth, solarDay)
                                    },
                                    onPlus = {
                                        solarDay = if (solarDay < maxSolarDay) solarDay + 1 else 1
                                        syncLunarFromSolar(solarYear, solarMonth, solarDay)
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            val convertedLunar = calendarEngine.solarToLunar(
                                LocalDate.of(solarYear, solarMonth, solarDay)
                            )
                            Text(
                                text = "对应农历：${convertedLunar.fullLunarDisplay}",
                                fontSize = 12.sp,
                                color = CrimsonPalette.LunarMutedText
                            )
                        } else {
                            // Lunar steppers
                            val leapMonthOfYear = calendarEngine.getLeapMonthOfLunarYear(lunarYear)
                            val canBeLeap = leapMonthOfYear == lunarMonth
                            if (!canBeLeap && isLeapMonth) isLeapMonth = false
                            val maxLunarDay = calendarEngine.getLunarMonthDays(lunarYear, lunarMonth, isLeapMonth)
                            // Allow selecting day 30 when yearly lunar recurrence is active so user can test/set 腊月三十 etc.
                            val selectableMaxLunarDay = if (isYearly && yearlyByLunar) 30 else maxLunarDay
                            if (lunarDay > selectableMaxLunarDay) lunarDay = selectableMaxLunarDay

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                NumberStepperBox(
                                    label = "农历年",
                                    valueText = "${lunarYear}年",
                                    onMinus = {
                                        if (lunarYear > 1900) {
                                            lunarYear--
                                            if (calendarEngine.getLeapMonthOfLunarYear(lunarYear) != lunarMonth) {
                                                isLeapMonth = false
                                            }
                                            syncSolarFromLunar(lunarYear, lunarMonth, lunarDay, isLeapMonth)
                                        }
                                    },
                                    onPlus = {
                                        if (lunarYear < 2100) {
                                            lunarYear++
                                            if (calendarEngine.getLeapMonthOfLunarYear(lunarYear) != lunarMonth) {
                                                isLeapMonth = false
                                            }
                                            syncSolarFromLunar(lunarYear, lunarMonth, lunarDay, isLeapMonth)
                                        }
                                    },
                                    modifier = Modifier.weight(1.15f)
                                )
                                NumberStepperBox(
                                    label = "农历月",
                                    valueText = DualCalendarEngine.formatLunarMonthName(lunarMonth, isLeapMonth),
                                    onMinus = {
                                        lunarMonth = if (lunarMonth > 1) lunarMonth - 1 else 12
                                        if (calendarEngine.getLeapMonthOfLunarYear(lunarYear) != lunarMonth) {
                                            isLeapMonth = false
                                        }
                                        syncSolarFromLunar(lunarYear, lunarMonth, lunarDay, isLeapMonth)
                                    },
                                    onPlus = {
                                        lunarMonth = if (lunarMonth < 12) lunarMonth + 1 else 1
                                        if (calendarEngine.getLeapMonthOfLunarYear(lunarYear) != lunarMonth) {
                                            isLeapMonth = false
                                        }
                                        syncSolarFromLunar(lunarYear, lunarMonth, lunarDay, isLeapMonth)
                                    },
                                    modifier = Modifier.weight(1.05f)
                                )
                                NumberStepperBox(
                                    label = "农历日",
                                    valueText = DualCalendarEngine.formatLunarDayName(lunarDay),
                                    onMinus = {
                                        lunarDay = if (lunarDay > 1) lunarDay - 1 else selectableMaxLunarDay
                                        syncSolarFromLunar(lunarYear, lunarMonth, lunarDay, isLeapMonth)
                                    },
                                    onPlus = {
                                        lunarDay = if (lunarDay < selectableMaxLunarDay) lunarDay + 1 else 1
                                        syncSolarFromLunar(lunarYear, lunarMonth, lunarDay, isLeapMonth)
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            if (canBeLeap) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    SelectableChip(
                                        label = "闰${DualCalendarEngine.formatLunarMonthName(lunarMonth, false)}（${lunarYear}年存在此闰月）",
                                        selected = isLeapMonth,
                                        onClick = {
                                            isLeapMonth = !isLeapMonth
                                            syncSolarFromLunar(lunarYear, lunarMonth, lunarDay, isLeapMonth)
                                        }
                                    )
                                }
                            }

                            val resolvedBase = calendarEngine.lunarToSolar(lunarYear, lunarMonth, lunarDay, isLeapMonth)
                            Text(
                                text = "基准对应公历：${resolvedBase.solarDate}" +
                                    (resolvedBase.fallbackNote?.let { "（$it）" } ?: ""),
                                fontSize = 12.sp,
                                color = CrimsonPalette.LunarMutedText
                            )
                        }
                    }

                    // Recurrence Mode Selection
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "重复模式",
                            style = MaterialTheme.typography.titleMedium,
                            color = CrimsonPalette.ChampagneGold
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            SelectableChip(
                                label = "单次触发",
                                selected = !isYearly,
                                onClick = { isYearly = false },
                                modifier = Modifier.weight(1f)
                            )
                            SelectableChip(
                                label = "每年触发",
                                selected = isYearly,
                                onClick = {
                                    isYearly = true
                                    yearlyByLunar = useLunarPicker
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }

                        if (isYearly) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                SelectableChip(
                                    label = "每年公历（${solarMonth}月${solarDay}日）",
                                    selected = !yearlyByLunar,
                                    onClick = { yearlyByLunar = false },
                                    modifier = Modifier.weight(1f)
                                )
                                SelectableChip(
                                    label = "每年农历（${DualCalendarEngine.formatLunarMonthName(lunarMonth, isLeapMonth)}${DualCalendarEngine.formatLunarDayName(lunarDay)}）",
                                    selected = yearlyByLunar,
                                    onClick = { yearlyByLunar = true },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    // Next Occurrence Live Preview Box (PRD mandatory clarity)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(CrimsonPalette.ChampagneGold.copy(alpha = 0.10f))
                            .border(
                                0.7.dp,
                                CrimsonPalette.ChampagneGold.copy(alpha = 0.55f),
                                RoundedCornerShape(12.dp)
                            )
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = livePreview.nextSolarSummaryText,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = CrimsonPalette.ChampagneGold
                            )
                            Text(
                                text = "对应农历：${livePreview.lunarMonthDayDisplay}",
                                fontSize = 12.sp,
                                color = CrimsonPalette.IvoryText.copy(alpha = 0.85f)
                            )
                            if (livePreview.fallbackNote != null) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Rounded.Info,
                                        contentDescription = null,
                                        tint = CrimsonPalette.HealthWarn,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = livePreview.fallbackNote!!,
                                        fontSize = 11.sp,
                                        color = CrimsonPalette.HealthWarn
                                    )
                                }
                            }
                            if (effectiveRecurrenceType == RecurrenceType.YEARLY_LUNAR && livePreview.fallbackNote == null) {
                                Text(
                                    text = "规则说明：闰月年份默认以正月份重复；若设定三十遇小月（29天）自动回退至二十九。",
                                    fontSize = 11.sp,
                                    color = CrimsonPalette.LunarMutedText
                                )
                            }
                        }
                    }

                    // Reminder Configuration Section
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.NotificationsActive,
                                    contentDescription = null,
                                    tint = CrimsonPalette.ChampagneGold,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "提前推送提醒",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = CrimsonPalette.ChampagneGold
                                )
                            }
                            Switch(
                                checked = reminderEnabled,
                                onCheckedChange = { reminderEnabled = it },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = CrimsonPalette.IvoryText,
                                    checkedTrackColor = CrimsonPalette.CrimsonPrimary,
                                    uncheckedThumbColor = CrimsonPalette.LunarMutedText,
                                    uncheckedTrackColor = CrimsonPalette.FrostedSurfaceChip
                                )
                            )
                        }

                        if (reminderEnabled) {
                            val presets = listOf(0, 1, 3, 7, 15)
                            val customTiers = selectedRemindDays.filter { it !in presets }

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                presets.forEach { d ->
                                    val chosen = d in selectedRemindDays
                                    SelectableChip(
                                        label = if (d == 0) "当天" else "提前${d}天",
                                        selected = chosen,
                                        onClick = {
                                            selectedRemindDays = if (chosen) {
                                                if (selectedRemindDays.size > 1) selectedRemindDays - d else selectedRemindDays
                                            } else {
                                                (selectedRemindDays + d).sorted()
                                            }
                                        }
                                    )
                                }
                                customTiers.forEach { d ->
                                    SelectableChip(
                                        label = "提前${d}天 ×",
                                        selected = true,
                                        onClick = {
                                            if (selectedRemindDays.size > 1) {
                                                selectedRemindDays = selectedRemindDays - d
                                            }
                                        }
                                    )
                                }
                                // Custom days button
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(CrimsonPalette.FrostedSurfaceChip)
                                        .border(0.7.dp, CrimsonPalette.AntiqueGold, RoundedCornerShape(10.dp))
                                        .clickable { showCustomDaysDialog = true }
                                        .padding(horizontal = 10.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Add,
                                        contentDescription = "自定义天数",
                                        tint = CrimsonPalette.ChampagneGold,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(3.dp))
                                    Text(
                                        text = "自定义天数",
                                        fontSize = 12.sp,
                                        color = CrimsonPalette.ChampagneGold
                                    )
                                }
                            }

                            // Trigger Time Row
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(CrimsonPalette.FrostedSurfaceChip)
                                    .border(0.7.dp, CrimsonPalette.DeepBronzeGold, RoundedCornerShape(12.dp))
                                    .clickable { showTimePicker = true }
                                    .padding(horizontal = 12.dp, vertical = 11.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Rounded.AccessTime,
                                        contentDescription = null,
                                        tint = CrimsonPalette.ChampagneGold,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "推送时刻",
                                        fontSize = 13.sp,
                                        color = CrimsonPalette.IvoryText
                                    )
                                }
                                Text(
                                    text = String.format(Locale.US, "%02d:%02d", remindHour, remindMinute),
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = CrimsonPalette.ChampagneGold
                                )
                            }
                        }
                    }

                    // Note field
                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it },
                        label = { Text("备注说明（选填）") },
                        placeholder = { Text("准备礼物、订餐厅或特别叮嘱...") },
                        minLines = 2,
                        maxLines = 4,
                        colors = crimsonTextFieldColors(),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Button(
                    onClick = {
                        if (title.isBlank()) {
                            titleError = true
                            return@Button
                        }
                        onSave(draftEntity.copy(title = title.trim(), note = note.trim()))
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CrimsonPalette.CrimsonPrimary,
                        contentColor = CrimsonPalette.IvoryText
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Text(
                        text = if (isEditing) "保存修改并更新提醒" else "保存日程并开启提醒",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }

    if (showTimePicker) {
        val timeState = rememberTimePickerState(
            initialHour = remindHour,
            initialMinute = remindMinute,
            is24Hour = true
        )
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            containerColor = CrimsonPalette.DialogSurface,
            title = {
                Text("选择提醒时刻", color = CrimsonPalette.ChampagneGold)
            },
            text = {
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    TimePicker(
                        state = timeState,
                        colors = TimePickerDefaults.colors(
                            clockDialColor = CrimsonPalette.FrostedSurfaceChip,
                            selectorColor = CrimsonPalette.CrimsonPrimary,
                            containerColor = CrimsonPalette.DialogSurface,
                            clockDialSelectedContentColor = CrimsonPalette.IvoryText,
                            clockDialUnselectedContentColor = CrimsonPalette.LunarMutedText,
                            timeSelectorSelectedContainerColor = CrimsonPalette.CrimsonPrimary.copy(alpha = 0.85f),
                            timeSelectorUnselectedContainerColor = CrimsonPalette.FrostedSurfaceChip,
                            timeSelectorSelectedContentColor = CrimsonPalette.IvoryText,
                            timeSelectorUnselectedContentColor = CrimsonPalette.LunarMutedText
                        )
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        remindHour = timeState.hour
                        remindMinute = timeState.minute
                        showTimePicker = false
                    }
                ) {
                    Text("确定", color = CrimsonPalette.ChampagneGold, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) {
                    Text("取消", color = CrimsonPalette.LunarMutedText)
                }
            }
        )
    }

    if (showCustomDaysDialog) {
        CustomRemindDaysDialog(
            onDismiss = { showCustomDaysDialog = false },
            onAddDays = { customDay ->
                selectedRemindDays = (selectedRemindDays + customDay).distinct().sorted()
                showCustomDaysDialog = false
            }
        )
    }

    if (showDeleteConfirm && existingEvent != null && onDelete != null) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            containerColor = CrimsonPalette.DialogSurface,
            title = { Text("确认删除日程？", color = CrimsonPalette.ChampagneGold) },
            text = {
                Text(
                    "删除「${existingEvent.title}」后，关联的本地定时提醒也将一并取消。",
                    color = CrimsonPalette.IvoryText
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirm = false
                        onDelete(existingEvent)
                    }
                ) {
                    Text("确认删除", color = CrimsonPalette.HealthError, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("取消", color = CrimsonPalette.LunarMutedText)
                }
            }
        )
    }
}

@Composable
fun CustomRemindDaysDialog(
    onDismiss: () -> Unit,
    onAddDays: (Int) -> Unit
) {
    var input by remember { mutableStateOf("") }
    var invalid by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CrimsonPalette.DialogSurface,
        title = { Text("自定义提前天数", color = CrimsonPalette.ChampagneGold) },
        text = {
            Column {
                OutlinedTextField(
                    value = input,
                    onValueChange = {
                        input = it.filter { ch -> ch.isDigit() }.take(3)
                        invalid = false
                    },
                    label = { Text("输入 0–365 之间的整数") },
                    placeholder = { Text("例如：10 或 30") },
                    singleLine = true,
                    isError = invalid,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    colors = crimsonTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                if (invalid) {
                    Text(
                        text = "请输入 0 到 365 之间的有效天数",
                        fontSize = 11.sp,
                        color = CrimsonPalette.HealthError,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val value = input.toIntOrNull()
                    if (value != null && value in 0..365) {
                        onAddDays(value)
                    } else {
                        invalid = true
                    }
                }
            ) {
                Text("添加", color = CrimsonPalette.ChampagneGold, fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("取消", color = CrimsonPalette.LunarMutedText)
            }
        }
    )
}

@Composable
private fun SegmentedPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(if (selected) CrimsonPalette.CrimsonPrimary else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 5.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            color = if (selected) CrimsonPalette.IvoryText else CrimsonPalette.LunarMutedText
        )
    }
}

@Composable
private fun NumberStepperBox(
    label: String,
    valueText: String,
    onMinus: () -> Unit,
    onPlus: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(CrimsonPalette.FrostedSurfaceChip)
            .border(0.7.dp, CrimsonPalette.DeepBronzeGold, RoundedCornerShape(12.dp))
            .padding(vertical = 6.dp, horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = label,
            fontSize = 10.sp,
            color = CrimsonPalette.LunarMutedText
        )
        Spacer(modifier = Modifier.height(4.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .clip(RoundedCornerShape(7.dp))
                    .background(CrimsonPalette.VelvetDeep.copy(alpha = 0.65f))
                    .clickable(onClick = onMinus),
                contentAlignment = Alignment.Center
            ) {
                Text("-", color = CrimsonPalette.ChampagneGold, fontWeight = FontWeight.Bold, fontSize = 15.sp)
            }
            Text(
                text = valueText,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = CrimsonPalette.IvoryText
            )
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .clip(RoundedCornerShape(7.dp))
                    .background(CrimsonPalette.VelvetDeep.copy(alpha = 0.65f))
                    .clickable(onClick = onPlus),
                contentAlignment = Alignment.Center
            ) {
                Text("+", color = CrimsonPalette.ChampagneGold, fontWeight = FontWeight.Bold, fontSize = 15.sp)
            }
        }
    }
}

@Composable
fun SelectableChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(
                if (selected) CrimsonPalette.CrimsonPrimary.copy(alpha = 0.88f)
                else CrimsonPalette.FrostedSurfaceChip
            )
            .border(
                width = if (selected) 0.9.dp else 0.7.dp,
                color = if (selected) CrimsonPalette.ChampagneGold else CrimsonPalette.DeepBronzeGold,
                shape = RoundedCornerShape(10.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 11.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            color = if (selected) CrimsonPalette.IvoryText else CrimsonPalette.LunarMutedText
        )
    }
}

@Composable
fun crimsonTextFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = CrimsonPalette.IvoryText,
    unfocusedTextColor = CrimsonPalette.IvoryText,
    focusedBorderColor = CrimsonPalette.ChampagneGold,
    unfocusedBorderColor = CrimsonPalette.DeepBronzeGold,
    focusedLabelColor = CrimsonPalette.ChampagneGold,
    unfocusedLabelColor = CrimsonPalette.LunarMutedText,
    cursorColor = CrimsonPalette.ChampagneGold,
    focusedPlaceholderColor = CrimsonPalette.SubtleHintText,
    unfocusedPlaceholderColor = CrimsonPalette.SubtleHintText
)
