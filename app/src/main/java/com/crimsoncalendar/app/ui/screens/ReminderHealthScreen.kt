package com.crimsoncalendar.app.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.crimsoncalendar.app.reminder.ReminderHealthChecker
import com.crimsoncalendar.app.ui.components.GildedCard
import com.crimsoncalendar.app.ui.components.GildedDivider
import com.crimsoncalendar.app.ui.theme.CrimsonPalette
import kotlinx.coroutines.delay

/**
 * Samsung One UI dedicated "提醒体检中心":
 * - Live status checks & one-tap authorization for POST_NOTIFICATIONS, SCHEDULE_EXACT_ALARM,
 *   and IGNORE_BATTERY_OPTIMIZATIONS.
 * - Step-by-step Samsung Galaxy Z Flip 6 One UI anti-kill guide.
 * - Real 10-second AlarmManager.setAlarmClock() test reminder button.
 */
@Composable
fun ReminderHealthScreen(
    onBack: () -> Unit,
    onTestReminderTrigger: () -> Unit,
    onAllCheckedReschedule: () -> Unit,
    onMarkVisited: () -> Unit
) {
    val context = LocalContext.current
    var status by remember { mutableStateOf(ReminderHealthChecker.inspect(context)) }
    var testCountdownSec by remember { mutableIntStateOf(0) }

    LaunchedEffect(Unit) {
        onMarkVisited()
    }

    // Automatically refresh permission status whenever returning from Android/One UI Settings
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        val refreshed = ReminderHealthChecker.inspect(context)
        if (!status.exactAlarmGranted && refreshed.exactAlarmGranted) {
            onAllCheckedReschedule()
        }
        status = refreshed
    }

    LaunchedEffect(testCountdownSec) {
        if (testCountdownSec > 0) {
            delay(1_000L)
            testCountdownSec--
        }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ ->
        status = ReminderHealthChecker.inspect(context)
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
                    text = "提醒体检中心",
                    style = MaterialTheme.typography.headlineSmall,
                    color = CrimsonPalette.IvoryText
                )
                Text(
                    text = "三星 One UI 后台防杀与高可靠推送保障",
                    style = MaterialTheme.typography.bodyMedium,
                    fontSize = 12.sp
                )
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Overall status summary card
            GildedCard(
                modifier = Modifier.fillMaxWidth(),
                backgroundColor = CrimsonPalette.FrostedCardStrong
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(
                                if (status.allGreen) CrimsonPalette.HealthOk.copy(alpha = 0.18f)
                                else CrimsonPalette.HealthWarn.copy(alpha = 0.20f)
                            )
                            .border(
                                1.dp,
                                if (status.allGreen) CrimsonPalette.HealthOk else CrimsonPalette.ChampagneGold,
                                CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Shield,
                            contentDescription = null,
                            tint = if (status.allGreen) CrimsonPalette.HealthOk else CrimsonPalette.ChampagneGold,
                            modifier = Modifier.size(24.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(14.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (status.allGreen) "核心通道全部就绪（3/3）"
                            else "检测到 ${3 - status.scoreCount} 项关键权限待开启（${status.scoreCount}/3）",
                            style = MaterialTheme.typography.titleMedium,
                            color = if (status.allGreen) CrimsonPalette.HealthOk else CrimsonPalette.ChampagneGold,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = if (status.allGreen) {
                                "已启用最高唤醒级闹钟调度，可穿透三星深度休眠准时提醒。"
                            } else {
                                "请完成下方权限授权，确保锁屏和后台清理后仍可准时推送。"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            fontSize = 12.sp
                        )
                    }
                }
            }

            // 1. Notification permission
            PermissionChecklistCard(
                icon = Icons.Rounded.NotificationsActive,
                title = "1. 通知发送权限",
                description = "允许在锁屏与通知栏高优先级弹出提前日程提醒（含响铃与震动）。",
                granted = status.notificationGranted,
                actionLabel = "前往开启",
                onAction = {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !status.notificationGranted) {
                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else {
                        ReminderHealthChecker.openNotificationSettings(context)
                    }
                },
                onSecondarySettings = { ReminderHealthChecker.openNotificationSettings(context) }
            )

            // 2. Exact Alarm permission
            PermissionChecklistCard(
                icon = Icons.Rounded.Alarm,
                title = "2. 精确闹钟权限",
                description = "使用系统级 setAlarmClock 闹钟通道，避免被 Doze 模式延迟推送。",
                granted = status.exactAlarmGranted,
                actionLabel = "立即授权",
                onAction = { ReminderHealthChecker.openExactAlarmSettings(context) }
            )

            // 3. Battery optimization whitelist
            PermissionChecklistCard(
                icon = Icons.Rounded.BatteryChargingFull,
                title = "3. 忽略电池优化",
                description = "防止系统在长时间息屏后冻结闹钟重排与桌面小组件跨天更新。",
                granted = status.ignoringBatteryOptimizations,
                actionLabel = "设为不受限制",
                onAction = { ReminderHealthChecker.requestIgnoreBatteryOptimizations(context) }
            )

            // 10-second real alarm test card
            GildedCard(
                modifier = Modifier.fillMaxWidth(),
                backgroundColor = CrimsonPalette.FrostedCardStrong
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "实机息屏防杀测试",
                        style = MaterialTheme.typography.titleMedium,
                        color = CrimsonPalette.ChampagneGold,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "点击下方按钮后，应用将通过真实系统闹钟在 10 秒后触发一条高优先级通知。您可以立刻锁屏或返回桌面验证三星手机是否准时推送。",
                        style = MaterialTheme.typography.bodyMedium,
                        fontSize = 12.sp
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = {
                            onTestReminderTrigger()
                            testCountdownSec = 10
                        },
                        enabled = testCountdownSec == 0,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CrimsonPalette.CrimsonPrimary,
                            contentColor = CrimsonPalette.IvoryText,
                            disabledContainerColor = CrimsonPalette.CrimsonPrimary.copy(alpha = 0.55f),
                            disabledContentColor = CrimsonPalette.IvoryText
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = if (testCountdownSec > 0) {
                                "已预约闹钟 · ${testCountdownSec} 秒后推送（可立即锁屏测试）"
                            } else {
                                "测试提醒（10 秒后推送）"
                            },
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            // Samsung One UI manual anti-kill checklist card
            GildedCard(
                modifier = Modifier.fillMaxWidth(),
                backgroundColor = CrimsonPalette.FrostedCardBg
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "三星 Galaxy Z Flip 6 / One UI 专属保活指南",
                        style = MaterialTheme.typography.titleMedium,
                        color = CrimsonPalette.ChampagneGold,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    GildedDivider()
                    Spacer(modifier = Modifier.height(10.dp))

                    GuideStepItem(
                        step = "①",
                        text = "加入「从不休眠的应用」：打开系统【设置 → 电池 → 后台使用限制 → 从不休眠的应用】，点击右上角「+」勾选「绯金双历」。"
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    GuideStepItem(
                        step = "②",
                        text = "电池策略设为不受限制：打开【设置 → 应用程序 → 绯金双历 → 电池】，选择「不受限制」。"
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    GuideStepItem(
                        step = "③",
                        text = "多任务界面加锁（可选）：上滑进入最近使用任务页，轻触「绯金双历」顶部图标，点击「锁定此应用程序」。"
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedButton(
                        onClick = { ReminderHealthChecker.openAppDetailsSettings(context) },
                        border = BorderStroke(1.dp, CrimsonPalette.AntiqueGold),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = null,
                            tint = CrimsonPalette.ChampagneGold,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "一键打开本应用系统详情页",
                            color = CrimsonPalette.ChampagneGold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun PermissionChecklistCard(
    icon: ImageVector,
    title: String,
    description: String,
    granted: Boolean,
    actionLabel: String,
    onAction: () -> Unit,
    onSecondarySettings: (() -> Unit)? = null
) {
    GildedCard(
        modifier = Modifier.fillMaxWidth(),
        backgroundColor = CrimsonPalette.FrostedCardBg
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (granted) CrimsonPalette.HealthOk else CrimsonPalette.ChampagneGold,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = CrimsonPalette.IvoryText,
                    modifier = Modifier.weight(1f)
                )
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(
                            if (granted) CrimsonPalette.HealthOk.copy(alpha = 0.16f)
                            else CrimsonPalette.HealthError.copy(alpha = 0.18f)
                        )
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (granted) Icons.Rounded.CheckCircle else Icons.Rounded.WarningAmber,
                        contentDescription = null,
                        tint = if (granted) CrimsonPalette.HealthOk else CrimsonPalette.HealthError,
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (granted) "已授权" else "未开启",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (granted) CrimsonPalette.HealthOk else CrimsonPalette.HealthError
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                fontSize = 12.sp
            )

            if (!granted || onSecondarySettings != null) {
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    if (!granted) {
                        Button(
                            onClick = onAction,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CrimsonPalette.CrimsonPrimary,
                                contentColor = CrimsonPalette.IvoryText
                            ),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(text = actionLabel, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                    } else if (onSecondarySettings != null) {
                        OutlinedButton(
                            onClick = onSecondarySettings,
                            border = BorderStroke(0.9.dp, CrimsonPalette.DeepBronzeGold),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(
                                text = "检查通知渠道",
                                fontSize = 12.sp,
                                color = CrimsonPalette.LunarMutedText
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GuideStepItem(step: String, text: String) {
    Row(verticalAlignment = Alignment.Top) {
        Text(
            text = step,
            color = CrimsonPalette.ChampagneGold,
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp,
            modifier = Modifier.padding(end = 6.dp)
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = CrimsonPalette.IvoryText.copy(alpha = 0.90f),
            fontSize = 12.sp,
            lineHeight = 18.sp
        )
    }
}
