package com.example.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.DateUtils
import com.example.ui.SankalpUiState
import com.example.ui.components.ObsidianGlassCard
import com.example.ui.theme.BorderGold
import com.example.ui.theme.BorderSlate
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.DeepEmeraldPower
import com.example.ui.theme.ElectricEmerald
import com.example.ui.theme.LightEmeraldSurvival
import com.example.ui.theme.ObsidianBackground
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.RoyalGoldDim
import com.example.ui.theme.RoyalGoldSoft
import com.example.ui.theme.TabularNumeralStyle
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.sin

@Composable
fun DashboardScreen(state: SankalpUiState) {
    val totalIgCoins = state.dailyRecords.sumOf { it.instagramCoinsSpent }
    val totalYtCoins = state.dailyRecords.sumOf { it.youtubeCoinsSpent }
    val totalBlockedAttempts = state.dailyRecords.sumOf { it.distractionBlockedCount }
    val recordByDate = state.dailyRecords.associateBy { it.dateKey }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBackground),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(
                text = "Command Analytics",
                style = MaterialTheme.typography.headlineMedium,
                color = TextPrimary
            )
            Text(
                text = "Semester Jar, Dual Streaks & Distraction Shield Metrics",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )
        }

        // 1. Top KPI Cards
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                KpiCard(
                    title = "Study Today",
                    value = "${state.todayStudyMinutes}m",
                    accent = ElectricEmerald,
                    modifier = Modifier.weight(1f)
                )
                KpiCard(
                    title = "Coins Today",
                    value = "+${state.todayCoinsEarned}",
                    accent = RoyalGold,
                    modifier = Modifier.weight(1f)
                )
                KpiCard(
                    title = "Spendable",
                    value = "${state.prefs.spendableWalletCoins}",
                    accent = if (state.prefs.spendableWalletCoins <= 0) CrimsonAlert else RoyalGoldSoft,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // 2. Semester Jar Animated Liquid / Coin Fill Container (NO rank threshold or progress bars)
        item {
            ObsidianGlassCard(glowGold = true) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "SEMESTER JAR VAULT",
                            style = MaterialTheme.typography.labelSmall,
                            color = RoyalGold,
                            letterSpacing = 1.2.sp
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "${state.prefs.semesterJarCoins} Coins",
                            style = TabularNumeralStyle.copy(fontSize = 30.sp, color = TextPrimary)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Permanent vault. Coins earned through deep study never decrease.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    SemesterJarCanvas(
                        coins = state.prefs.semesterJarCoins,
                        modifier = Modifier.size(width = 96.dp, height = 128.dp)
                    )
                }
            }
        }

        // 3. Dual Streak Calendar Heatmap (35 Days)
        item {
            ObsidianGlassCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "35-DAY DUAL STREAK HEATMAP",
                        style = MaterialTheme.typography.labelSmall,
                        color = RoyalGold,
                        letterSpacing = 1.1.sp
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))

                // 5 rows x 7 cols
                val days = (34 downTo 0).map { DateUtils.dateKeyDaysAgo(it) }
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    days.chunked(7).forEach { week ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            week.forEach { key ->
                                val rec = recordByDate[key]
                                val coins = rec?.coinsEarned ?: 0
                                val isPowerDay = coins >= 5
                                val isSurvivalDay = coins in 1..4
                                val bgColor = when {
                                    isPowerDay -> DeepEmeraldPower
                                    isSurvivalDay -> LightEmeraldSurvival
                                    else -> ObsidianBackground.copy(alpha = 0.85f)
                                }
                                val borderColor = when {
                                    isPowerDay -> BorderGold
                                    isSurvivalDay -> ElectricEmerald
                                    else -> BorderSlate.copy(alpha = 0.5f)
                                }
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(28.dp)
                                        .clip(RoundedCornerShape(7.dp))
                                        .background(bgColor)
                                        .border(1.dp, borderColor, RoundedCornerShape(7.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (coins > 0) {
                                        Text(
                                            text = "$coins",
                                            style = TabularNumeralStyle.copy(
                                                fontSize = 11.sp,
                                                color = if (isPowerDay) RoyalGoldSoft else ObsidianBackground
                                            )
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    LegendDot(color = LightEmeraldSurvival, label = "Survival (1+ coin)")
                    LegendDot(color = DeepEmeraldPower, borderColor = BorderGold, label = "Power (5+ coins)")
                }
            }
        }

        // 4. Distraction Insights
        item {
            ObsidianGlassCard {
                Text(
                    text = "DISTRACTION INSIGHTS",
                    style = MaterialTheme.typography.labelSmall,
                    color = RoyalGold,
                    letterSpacing = 1.1.sp
                )
                Spacer(modifier = Modifier.height(12.dp))

                val maxSpent = maxOf(totalIgCoins, totalYtCoins, 1)
                ComparisonBar(
                    label = "Instagram Coins Spent (5m / coin)",
                    count = totalIgCoins,
                    fraction = totalIgCoins.toFloat() / maxSpent.toFloat(),
                    barColor = CrimsonAlert
                )
                Spacer(modifier = Modifier.height(10.dp))
                ComparisonBar(
                    label = "YouTube Coins Spent (10m / coin)",
                    count = totalYtCoins,
                    fraction = totalYtCoins.toFloat() / maxSpent.toFloat(),
                    barColor = RoyalGold
                )

                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Distraction Minutes Blocked",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                    Text(
                        text = "${state.prefs.totalDistractionMinutesBlocked} mins ($totalBlockedAttempts blocks)",
                        style = TabularNumeralStyle.copy(fontSize = 13.sp, color = ElectricEmerald)
                    )
                }
            }
        }

        // 5. Recent Coin Ledger
        item {
            Text(
                text = "Recent Coin Ledger",
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary
            )
        }

        if (state.recentTransactions.isEmpty()) {
            item {
                Text(
                    text = "Complete your first 10-minute focus block to log coin transactions.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextMuted
                )
            }
        } else {
            items(state.recentTransactions.take(15), key = { it.id }) { tx ->
                Surface(
                    color = ObsidianSurface,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, BorderSlate.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = tx.description,
                                style = MaterialTheme.typography.bodyLarge,
                                color = TextPrimary
                            )
                            Text(
                                text = DateUtils.formatTimestamp(tx.timestamp),
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted
                            )
                        }
                        Text(
                            text = if (tx.amount >= 0) "+${tx.amount}" else "${tx.amount}",
                            style = TabularNumeralStyle.copy(
                                fontSize = 16.sp,
                                color = if (tx.amount >= 0) ElectricEmerald else CrimsonAlert
                            )
                        )
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

@Composable
private fun KpiCard(
    title: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    ObsidianGlassCard(modifier = modifier, cornerRadius = 16.dp) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = value,
            style = TabularNumeralStyle.copy(fontSize = 22.sp, color = accent)
        )
    }
}

@Composable
private fun SemesterJarCanvas(
    coins: Int,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "jar_wave")
    val wavePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (Math.PI * 2).toFloat(),
        animationSpec = infiniteRepeatable(tween(2600, easing = LinearEasing), RepeatMode.Restart),
        label = "wave_phase"
    )
    // Visual fill relative to ~750 semester vault capacity (for jar artwork only, not rank progress)
    val fillRatio = (coins.toFloat() / 750f).coerceIn(0.06f, 1f)

    Canvas(modifier = modifier) {
        val jarLeft = size.width * 0.12f
        val jarRight = size.width * 0.88f
        val jarTop = size.height * 0.14f
        val jarBottom = size.height * 0.94f
        val jarWidth = jarRight - jarLeft
        val jarHeight = jarBottom - jarTop

        // Jar neck
        drawRoundRect(
            color = BorderGold,
            topLeft = Offset(size.width * 0.25f, size.height * 0.04f),
            size = Size(size.width * 0.5f, size.height * 0.09f),
            cornerRadius = CornerRadius(6.dp.toPx()),
            style = Stroke(width = 2.dp.toPx())
        )

        // Liquid gold fill inside jar
        val liquidTop = jarBottom - (jarHeight * fillRatio)
        val path = Path().apply {
            moveTo(jarLeft + 2f, jarBottom - 4f)
            lineTo(jarLeft + 2f, liquidTop)
            val steps = 20
            for (i in 0..steps) {
                val x = jarLeft + 2f + ((jarWidth - 4f) * i / steps.toFloat())
                val y = liquidTop + sin(wavePhase + i * 0.55f) * 3.dp.toPx()
                lineTo(x, y)
            }
            lineTo(jarRight - 2f, jarBottom - 4f)
            close()
        }
        drawPath(
            path = path,
            brush = Brush.verticalGradient(
                colors = listOf(RoyalGoldSoft, RoyalGold, RoyalGoldDim)
            )
        )

        // Jar glass outline
        drawRoundRect(
            brush = Brush.linearGradient(listOf(BorderSlate, BorderGold)),
            topLeft = Offset(jarLeft, jarTop),
            size = Size(jarWidth, jarHeight),
            cornerRadius = CornerRadius(14.dp.toPx()),
            style = Stroke(width = 2.2.dp.toPx())
        )
    }
}

@Composable
private fun LegendDot(
    color: Color,
    borderColor: Color = color,
    label: String
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(12.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(color)
                .border(1.dp, borderColor, RoundedCornerShape(3.dp))
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary
        )
    }
}

@Composable
private fun ComparisonBar(
    label: String,
    count: Int,
    fraction: Float,
    barColor: Color
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(text = label, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
            Text(
                text = "$count coins",
                style = TabularNumeralStyle.copy(fontSize = 13.sp, color = barColor)
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(ObsidianBackground)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction = fraction.coerceAtLeast(0.03f))
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(barColor)
            )
        }
    }
}
