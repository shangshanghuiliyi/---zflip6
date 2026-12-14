package com.crimsoncalendar.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.crimsoncalendar.app.ui.theme.CrimsonPalette
import java.time.LocalDate

@Composable
fun YearMonthJumpDialog(
    initialYear: Int,
    initialMonth: Int,
    onDismiss: () -> Unit,
    onConfirm: (year: Int, month: Int) -> Unit
) {
    var year by remember { mutableIntStateOf(initialYear.coerceIn(1900, 2100)) }
    var month by remember { mutableIntStateOf(initialMonth.coerceIn(1, 12)) }
    val currentYear = remember { LocalDate.now().year }

    Dialog(onDismissRequest = onDismiss) {
        GildedCard(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 20.dp,
            backgroundColor = CrimsonPalette.DialogSurface,
            borderWidth = 1.dp
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "快速跳转年月",
                    style = MaterialTheme.typography.titleLarge,
                    color = CrimsonPalette.ChampagneGold
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Year selector row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(
                        onClick = { if (year > 1900) year-- },
                        enabled = year > 1900
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                            contentDescription = "上一年",
                            tint = CrimsonPalette.ChampagneGold
                        )
                    }

                    Text(
                        text = "${year}年",
                        style = MaterialTheme.typography.headlineSmall,
                        color = CrimsonPalette.IvoryText,
                        fontWeight = FontWeight.SemiBold
                    )

                    IconButton(
                        onClick = { if (year < 2100) year++ },
                        enabled = year < 2100
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = "下一年",
                            tint = CrimsonPalette.ChampagneGold
                        )
                    }
                }

                // Quick year pills around current year
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)
                ) {
                    listOf(currentYear - 1, currentYear, currentYear + 1, currentYear + 2).forEach { y ->
                        val selected = y == year
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (selected) CrimsonPalette.CrimsonPrimary.copy(alpha = 0.85f)
                                    else CrimsonPalette.FrostedSurfaceChip
                                )
                                .border(
                                    width = 0.7.dp,
                                    color = if (selected) CrimsonPalette.ChampagneGold else CrimsonPalette.DeepBronzeGold,
                                    shape = RoundedCornerShape(10.dp)
                                )
                                .clickable { year = y }
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Text(
                                text = "$y",
                                fontSize = 12.sp,
                                color = if (selected) CrimsonPalette.IvoryText else CrimsonPalette.LunarMutedText
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                GildedDivider()
                Spacer(modifier = Modifier.height(12.dp))

                // 3x4 Month Grid
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (row in 0 until 4) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            for (col in 0 until 3) {
                                val m = row * 3 + col + 1
                                val isSelected = m == month
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(
                                            if (isSelected) CrimsonPalette.CrimsonPrimary
                                            else CrimsonPalette.FrostedSurfaceChip
                                        )
                                        .border(
                                            width = if (isSelected) 1.dp else 0.6.dp,
                                            color = if (isSelected) CrimsonPalette.ChampagneGold
                                            else CrimsonPalette.DeepBronzeGold.copy(alpha = 0.6f),
                                            shape = RoundedCornerShape(12.dp)
                                        )
                                        .clickable { month = m }
                                        .padding(vertical = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "${m}月",
                                        fontSize = 14.sp,
                                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                        color = if (isSelected) CrimsonPalette.IvoryText else CrimsonPalette.LunarMutedText
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("取消", color = CrimsonPalette.LunarMutedText)
                    }
                    TextButton(onClick = { onConfirm(year, month) }) {
                        Text(
                            "前往 ${year}年${month}月",
                            color = CrimsonPalette.ChampagneGold,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}
