package com.crimsoncalendar.app.ui.screens

import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerDefaults
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.crimsoncalendar.app.data.preferences.UserPreferences
import com.crimsoncalendar.app.reminder.ReminderHealthChecker
import com.crimsoncalendar.app.ui.components.AtmosphericBackground
import com.crimsoncalendar.app.ui.components.DuckIllustration
import com.crimsoncalendar.app.ui.components.GildedCard
import com.crimsoncalendar.app.ui.components.GildedDivider
import com.crimsoncalendar.app.ui.theme.CrimsonPalette
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    preferences: UserPreferences,
    onBack: () -> Unit,
    onOpenHealthCheck: () -> Unit,
    onPickBackgroundUri: (Uri, (Boolean) -> Unit) -> Unit,
    onResetDefaultBackground: () -> Unit,
    onScrimOpacityChange: (Float) -> Unit,
    onBlurRadiusChange: (Float) -> Unit,
    onDefaultReminderChange: (days: List<Int>, hour: Int, minute: Int) -> Unit
) {
    val context = LocalContext.current
    var healthStatus by remember { mutableStateOf(ReminderHealthChecker.inspect(context)) }
    var showDefaultTimePicker by remember { mutableStateOf(false) }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        healthStatus = ReminderHealthChecker.inspect(context)
    }

    // Native Android Photo Picker (requires zero storage permissions)
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onPickBackgroundUri(uri) { ok ->
                Toast.makeText(
                    context,
                    if (ok) "自定义相册背景已应用并持久化保存" else "读取图片失败，请换一张图片重试",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp)
    ) {
        // Top Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "返回",
                    tint = CrimsonPalette.ChampagneGold
                )
            }
            Spacer(modifier = Modifier.width(4.dp))
            Column {
                Text(
                    text = "外观与提醒设置",
                    style = MaterialTheme.typography.headlineSmall,
                    color = CrimsonPalette.IvoryText
                )
                Text(
                    text = "相册换肤 · 可读性调节 · 默认提醒规则",
                    style = MaterialTheme.typography.bodyMedium,
                    fontSize = 12.sp
                )
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Reminder Health Check shortcut card
            GildedCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpenHealthCheck),
                backgroundColor = CrimsonPalette.FrostedCardStrong
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Shield,
                        contentDescription = null,
                        tint = if (healthStatus.allGreen) CrimsonPalette.HealthOk else CrimsonPalette.ChampagneGold,
                        modifier = Modifier.size(26.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "三星 One UI 提醒体检中心",
                            style = MaterialTheme.typography.titleMedium,
                            color = CrimsonPalette.IvoryText,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = if (healthStatus.allGreen) "权限全部就绪（3/3）· 可进行 10 秒推送测试"
                            else "当前已就绪 ${healthStatus.scoreCount}/3 项 · 点击一键优化防杀后台",
                            fontSize = 12.sp,
                            color = if (healthStatus.allGreen) CrimsonPalette.HealthOk else CrimsonPalette.ChampagneGold
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = null,
                        tint = CrimsonPalette.ChampagneGold
                    )
                }
            }

            // 2. Theme & Custom Gallery Background Card
            GildedCard(
                modifier = Modifier.fillMaxWidth(),
                backgroundColor = CrimsonPalette.FrostedCardBg
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "主题背景与相册换肤",
                        style = MaterialTheme.typography.titleMedium,
                        color = CrimsonPalette.ChampagneGold,
                        fontWeight = FontWeight.SemiBold
                    )

                    // Live miniature preview box
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(126.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .border(0.9.dp, CrimsonPalette.ChampagneGold.copy(alpha = 0.7f), RoundedCornerShape(14.dp))
                    ) {
                        AtmosphericBackground(
                            customBackgroundPath = preferences.customBackgroundPath,
                            backgroundVersion = preferences.backgroundVersion,
                            scrimOpacity = preferences.scrimOpacity,
                            blurRadiusDp = preferences.blurRadiusDp
                        )
                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(12.dp)
                        ) {
                            Text(
                                text = if (preferences.customBackgroundPath != null) "当前：自定义相册背景"
                                else "当前：暗红鎏金自绘暖烛主题",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = CrimsonPalette.IvoryText
                            )
                            Text(
                                text = "日历文字清晰度实时预览 · 农历腊月初一 · 冬至",
                                fontSize = 11.sp,
                                color = CrimsonPalette.ChampagneGold
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CrimsonPalette.CrimsonPrimary,
                                contentColor = CrimsonPalette.IvoryText
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Image,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("从相册选择背景", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        }

                        if (preferences.customBackgroundPath != null) {
                            OutlinedButton(
                                onClick = {
                                    onResetDefaultBackground()
                                    Toast.makeText(context, "已恢复默认暗红鎏金自绘背景", Toast.LENGTH_SHORT).show()
                                },
                                border = BorderStroke(1.dp, CrimsonPalette.AntiqueGold),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = null,
                                    tint = CrimsonPalette.ChampagneGold,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("恢复默认", fontSize = 12.sp, color = CrimsonPalette.ChampagneGold)
                            }
                        }
                    }

                    if (preferences.customBackgroundPath != null) {
                        GildedDivider()

                        // Scrim Opacity Slider (30% - 85%, default 60%)
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "暗红保护遮罩浓度",
                                    fontSize = 13.sp,
                                    color = CrimsonPalette.IvoryText
                                )
                                Text(
                                    text = "${(preferences.scrimOpacity * 100).roundToInt()}%",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = CrimsonPalette.ChampagneGold
                                )
                            }
                            Slider(
                                value = preferences.scrimOpacity,
                                onValueChange = onScrimOpacityChange,
                                valueRange = 0.30f..0.85f,
                                colors = SliderDefaults.colors(
                                    thumbColor = CrimsonPalette.ChampagneGold,
                                    activeTrackColor = CrimsonPalette.CrimsonPrimary,
                                    inactiveTrackColor = CrimsonPalette.DeepBronzeGold
                                )
                            )
                        }

                        // Background Gaussian Blur Slider (Android 12+ RenderEffect)
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                        "背景高斯模糊度（实时 RenderEffect）"
                                    } else {
                                        "背景模糊度（需 Android 12+）"
                                    },
                                    fontSize = 13.sp,
                                    color = CrimsonPalette.IvoryText
                                )
                                Text(
                                    text = "${preferences.blurRadiusDp.roundToInt()} dp",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = CrimsonPalette.ChampagneGold
                                )
                            }
                            Slider(
                                value = preferences.blurRadiusDp,
                                onValueChange = onBlurRadiusChange,
                                valueRange = 0f..24f,
                                enabled = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S,
                                colors = SliderDefaults.colors(
                                    thumbColor = CrimsonPalette.ChampagneGold,
                                    activeTrackColor = CrimsonPalette.CrimsonPrimary,
                                    inactiveTrackColor = CrimsonPalette.DeepBronzeGold
                                )
                            )
                        }

                        OutlinedButton(
                            onClick = {
                                onResetDefaultBackground()
                                Toast.makeText(context, "已恢复默认暗红鎏金自绘背景", Toast.LENGTH_SHORT).show()
                            },
                            border = BorderStroke(1.dp, CrimsonPalette.AntiqueGold),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "一键恢复默认暗红鎏金自绘背景",
                                color = CrimsonPalette.ChampagneGold,
                                fontSize = 13.sp
                            )
                        }
                    } else {
                        Text(
                            text = "使用系统原生相册选择器，无需存储权限。选图后自动压缩持久化到应用私有目录，重启手机也不会失效。",
                            fontSize = 11.sp,
                            color = CrimsonPalette.LunarMutedText
                        )
                    }
                }
            }

            // 3. Default Reminder Settings Card
            GildedCard(
                modifier = Modifier.fillMaxWidth(),
                backgroundColor = CrimsonPalette.FrostedCardBg
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "新建日程默认提醒配置",
                        style = MaterialTheme.typography.titleMedium,
                        color = CrimsonPalette.ChampagneGold,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "新建事件时自动预选的提前天数与推送时刻（出厂默认：提前 7 天 19:00）。",
                        fontSize = 12.sp,
                        color = CrimsonPalette.LunarMutedText
                    )

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(0, 1, 3, 7, 15).forEach { d ->
                            val chosen = d in preferences.defaultRemindDays
                            SelectableChip(
                                label = if (d == 0) "当天" else "提前${d}天",
                                selected = chosen,
                                onClick = {
                                    val updated = if (chosen) {
                                        if (preferences.defaultRemindDays.size > 1) {
                                            preferences.defaultRemindDays - d
                                        } else {
                                            preferences.defaultRemindDays
                                        }
                                    } else {
                                        (preferences.defaultRemindDays + d).sorted()
                                    }
                                    onDefaultReminderChange(
                                        updated,
                                        preferences.defaultRemindHour,
                                        preferences.defaultRemindMinute
                                    )
                                }
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(CrimsonPalette.FrostedSurfaceChip)
                            .border(0.7.dp, CrimsonPalette.DeepBronzeGold, RoundedCornerShape(12.dp))
                            .clickable { showDefaultTimePicker = true }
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
                            Text("默认推送时刻", fontSize = 13.sp, color = CrimsonPalette.IvoryText)
                        }
                        Text(
                            text = String.format(
                                Locale.US,
                                "%02d:%02d",
                                preferences.defaultRemindHour,
                                preferences.defaultRemindMinute
                            ),
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = CrimsonPalette.ChampagneGold
                        )
                    }
                }
            }

            // Footer with subtle duck Easter egg & offline privacy badge
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                DuckIllustration(size = 28.dp)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "绯金双历 v1.0 · 纯本地离线运行 · 专为 Z Flip 6 精调",
                    fontSize = 11.sp,
                    color = CrimsonPalette.SubtleHintText
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }

    if (showDefaultTimePicker) {
        val timeState = rememberTimePickerState(
            initialHour = preferences.defaultRemindHour,
            initialMinute = preferences.defaultRemindMinute,
            is24Hour = true
        )
        AlertDialog(
            onDismissRequest = { showDefaultTimePicker = false },
            containerColor = CrimsonPalette.DialogSurface,
            title = { Text("设置默认推送时刻", color = CrimsonPalette.ChampagneGold) },
            text = {
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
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
                        onDefaultReminderChange(
                            preferences.defaultRemindDays,
                            timeState.hour,
                            timeState.minute
                        )
                        showDefaultTimePicker = false
                    }
                ) {
                    Text("保存", color = CrimsonPalette.ChampagneGold, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDefaultTimePicker = false }) {
                    Text("取消", color = CrimsonPalette.LunarMutedText)
                }
            }
        )
    }
}
