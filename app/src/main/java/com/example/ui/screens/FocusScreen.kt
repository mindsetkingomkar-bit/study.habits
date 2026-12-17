package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.DateUtils
import com.example.domain.FocusRepository
import com.example.domain.PoliticalRank
import com.example.ui.SankalpUiState
import com.example.ui.components.GlowingCoinToken
import com.example.ui.components.ObsidianGlassCard
import com.example.ui.theme.BorderGold
import com.example.ui.theme.BorderSlate
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.ElectricEmerald
import com.example.ui.theme.ObsidianBackground
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.RoyalGoldSoft
import com.example.ui.theme.TabularNumeralStyle
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FocusScreen(
    state: SankalpUiState,
    onStartResume: () -> Unit,
    onPause: () -> Unit,
    onReset: () -> Unit,
    onToggleMode: () -> Unit,
    onSetTargetMinutes: (Int) -> Unit,
    onIncrementBoxA: () -> Unit,
    onToggleHabit: (Long) -> Unit,
    onAddHabit: (String) -> Unit,
    onDeleteHabit: (Long) -> Unit,
    onActivateBooster: () -> Unit,
    onSpendCoinForPass: (String) -> Unit,
    onOpenPermissionsWizard: () -> Unit
) {
    val haptics = LocalHapticFeedback.current
    var lastBurstSeen by remember { mutableStateOf(state.timer.lastCoinBurstMillis) }
    var coinTransferBounce by remember { mutableStateOf(false) }
    var showAddHabitDialog by remember { mutableStateOf(false) }

    LaunchedEffect(state.timer.lastCoinBurstMillis) {
        if (state.timer.lastCoinBurstMillis > 0L && state.timer.lastCoinBurstMillis != lastBurstSeen) {
            lastBurstSeen = state.timer.lastCoinBurstMillis
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            coinTransferBounce = true
        }
    }

    val boxBScale by animateFloatAsState(
        targetValue = if (coinTransferBounce) 1.07f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        finishedListener = { coinTransferBounce = false },
        label = "box_b_spring"
    )

    val rank = PoliticalRank.fromIndex(state.prefs.currentRankIndex)
    val now = System.currentTimeMillis()
    val boosterActive = state.prefs.activeBoosterUntilMillis > now
    val canUseWeeklyBooster =
        rank.index >= PoliticalRank.PM.index && state.prefs.lastBoosterUsedWeekKey != DateUtils.weekKey(now)

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBackground),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Top Rank & Wallet Strip (NO rank progress bar or thresholds!)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "CURRENT POST",
                        style = MaterialTheme.typography.labelSmall,
                        color = RoyalGold,
                        letterSpacing = 1.2.sp
                    )
                    Text(
                        text = rank.title,
                        style = MaterialTheme.typography.headlineMedium,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    WalletChip(
                        label = "Wallet",
                        amount = state.prefs.spendableWalletCoins,
                        accentColor = if (state.prefs.spendableWalletCoins <= 0) CrimsonAlert else RoyalGold
                    )
                    WalletChip(
                        label = "Jar",
                        amount = state.prefs.semesterJarCoins,
                        accentColor = ElectricEmerald
                    )
                }
            }
        }

        // 2. Permissions warning banner if any core permission missing
        if (!state.permissionStatus.allCoreGranted) {
            item {
                Surface(
                    color = CrimsonAlert.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, CrimsonAlert.copy(alpha = 0.6f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenPermissionsWizard() }
                        .testTag("permissions_banner")
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Security,
                            contentDescription = "Permissions Needed",
                            tint = CrimsonAlert
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Complete Anti-Bypass Setup",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary
                            )
                            Text(
                                text = "Tap to grant Overlay, Usage, Accessibility & Device Admin.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )
                        }
                    }
                }
            }
        }

        // 3. Blind Progression "Very Close" Alert ONLY (hides exact numbers)
        item {
            AnimatedVisibility(visible = state.isVeryCloseToPromotion) {
                ObsidianGlassCard(glowGold = true) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.Bolt,
                            contentDescription = "Promotion Alert",
                            tint = RoyalGold,
                            modifier = Modifier.size(26.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Oath Ceremony Alert: Very Close to Next Promotion!",
                            style = MaterialTheme.typography.titleMedium,
                            color = RoyalGoldSoft
                        )
                    }
                }
            }
        }

        // No-Confidence Warning banner if applicable
        if (state.prefs.noConfidenceWarnings > 0 || state.prefs.spendableWalletCoins <= -7) {
            item {
                Surface(
                    color = CrimsonAlert.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, CrimsonAlert),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Warning,
                            contentDescription = "No Confidence Warning",
                            tint = CrimsonAlert
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "No-Confidence Motion Risk: ${state.prefs.noConfidenceWarnings}/3 zero-study days. Study 10 mins today to clear!",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextPrimary
                        )
                    }
                }
            }
        }

        // 4. TWO-BOX TRANSFER MODULE
        item {
            val remainingInBoxA = (state.prefs.dailyMissionTarget - state.prefs.todayEarnedMissionCoins)
                .coerceAtLeast(0)
            val earnedToday = state.prefs.todayEarnedMissionCoins
            val blockSecs = state.timer.currentBlockSeconds
            val blockProgress = (blockSecs.toFloat() / FocusRepository.COIN_INTERVAL_SECONDS.toFloat())
                .coerceIn(0f, 1f)

            ObsidianGlassCard(
                glowGold = state.prefs.todayEarnedMissionCoins >= state.prefs.dailyMissionTarget
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "TWO-BOX COIN TRANSFER",
                        style = MaterialTheme.typography.labelSmall,
                        color = RoyalGold,
                        letterSpacing = 1.1.sp
                    )
                    Text(
                        text = if (boosterActive) "2x BOOSTER ACTIVE" else "10 min = +1 Coin",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (boosterActive) RoyalGold else ElectricEmerald
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Box A: Daily Mission
                    Surface(
                        color = ObsidianBackground.copy(alpha = 0.72f),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, BorderSlate),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Box A: Mission",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary
                                )
                                IconButton(
                                    onClick = onIncrementBoxA,
                                    modifier = Modifier
                                        .size(32.dp)
                                        .testTag("increment_box_a_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Add,
                                        contentDescription = "Add Mission Coin",
                                        tint = RoyalGold,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                verticalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                repeat(remainingInBoxA) {
                                    GlowingCoinToken(size = 20.dp, isDimmed = false)
                                }
                                if (remainingInBoxA == 0) {
                                    Text(
                                        text = "Mission Done! +1 Bonus",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ElectricEmerald
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "$remainingInBoxA / ${state.prefs.dailyMissionTarget} left",
                                style = TabularNumeralStyle.copy(fontSize = 12.sp, color = TextMuted)
                            )
                        }
                    }

                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = "Transfer to Box B",
                        tint = RoyalGold,
                        modifier = Modifier.size(20.dp)
                    )

                    // Box B: Earned Today
                    Surface(
                        color = ObsidianBackground.copy(alpha = 0.72f),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(
                            1.dp,
                            if (earnedToday > 0) RoyalGold.copy(alpha = 0.7f) else BorderSlate
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .scale(boxBScale)
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "Box B: Earned Today",
                                style = MaterialTheme.typography.labelSmall,
                                color = RoyalGoldSoft
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                verticalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                repeat(earnedToday.coerceAtMost(12)) {
                                    GlowingCoinToken(size = 20.dp, isDimmed = false)
                                }
                                if (earnedToday == 0) {
                                    GlowingCoinToken(size = 20.dp, isDimmed = true)
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "$earnedToday coins today",
                                style = TabularNumeralStyle.copy(fontSize = 12.sp, color = RoyalGold)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // 10-minute block progress bar
                val blockFormatted = DateUtils.formatMmSs(blockSecs)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "$blockFormatted / 10:00 to next coin",
                        style = TabularNumeralStyle.copy(fontSize = 12.sp, color = TextPrimary)
                    )
                    Text(
                        text = "${(blockProgress * 100).toInt()}%",
                        style = TabularNumeralStyle.copy(fontSize = 12.sp, color = ElectricEmerald)
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(ObsidianBackground)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(fraction = blockProgress.coerceAtLeast(0.02f))
                            .height(10.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(
                                Brush.horizontalGradient(
                                    listOf(ElectricEmerald, RoyalGold)
                                )
                            )
                    )
                }
            }
        }

        // 5. STUDY TIMER / STOPWATCH CARD
        item {
            val isRunning = state.timer.isRunning
            val isCountdown = state.timer.mode == "TIMER"
            val displaySecs = if (isCountdown) {
                (state.timer.targetSeconds - state.timer.elapsedSeconds).coerceAtLeast(0L)
            } else {
                state.timer.elapsedSeconds
            }

            ObsidianGlassCard(glowEmerald = isRunning) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isCountdown) "COUNTDOWN TIMER" else "STUDY STOPWATCH",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isRunning) ElectricEmerald else TextSecondary,
                        letterSpacing = 1.1.sp
                    )
                    OutlinedButton(
                        onClick = onToggleMode,
                        enabled = !isRunning,
                        shape = RoundedCornerShape(20.dp),
                        border = BorderStroke(1.dp, BorderSlate),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                        modifier = Modifier.testTag("toggle_timer_mode_button")
                    ) {
                        Text(
                            text = if (isCountdown) "Switch to Stopwatch" else "Switch to Timer",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (!isRunning) RoyalGold else TextMuted
                        )
                    }
                }

                if (isCountdown && !isRunning) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(15, 25, 45, 60).forEach { mins ->
                            val selected = state.timer.targetSeconds == mins * 60L
                            FilterChip(
                                selected = selected,
                                onClick = { onSetTargetMinutes(mins) },
                                label = { Text("${mins}m") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = RoyalGold,
                                    selectedLabelColor = ObsidianBackground
                                )
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = DateUtils.formatMmSs(displaySecs),
                        style = MaterialTheme.typography.displayLarge,
                        color = if (isRunning) ElectricEmerald else TextPrimary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    val comboMins = (state.timer.continuousNoPauseSeconds / 60L).toInt()
                    Text(
                        text = "Zero-Pause Combo: ${comboMins}m / 30m (+1 Bonus Coin)",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (comboMins >= 25) RoyalGold else TextSecondary
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = { if (isRunning) onPause() else onStartResume() },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isRunning) RoyalGold else ElectricEmerald,
                            contentColor = ObsidianBackground
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .testTag("timer_start_pause_button")
                    ) {
                        Icon(
                            imageVector = if (isRunning) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = if (isRunning) "Pause Study" else "Start Study"
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isRunning) "Pause" else if (state.timer.elapsedSeconds > 0L) "Resume" else "Start Focus",
                            fontWeight = FontWeight.Bold
                        )
                    }

                    OutlinedButton(
                        onClick = onReset,
                        border = BorderStroke(1.dp, BorderSlate),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .height(52.dp)
                            .testTag("timer_reset_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = "End & Reset Session",
                            tint = TextSecondary
                        )
                    }
                }

                if (rank.index >= PoliticalRank.PM.index) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = onActivateBooster,
                        enabled = canUseWeeklyBooster && !boosterActive,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = RoyalGold.copy(alpha = 0.2f),
                            contentColor = RoyalGold
                        ),
                        border = BorderStroke(1.dp, RoyalGold),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("pm_booster_button")
                    ) {
                        Icon(imageVector = Icons.Filled.Bolt, contentDescription = "2x Coin Hour")
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = when {
                                boosterActive -> "2x Coin Hour Active Now!"
                                canUseWeeklyBooster -> "Activate Weekly PM 2x Coin Hour"
                                else -> "Weekly 2x Coin Hour Used"
                            },
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        // 6. STRICT COIN-GATE QUICK PASSES
        item {
            ObsidianGlassCard {
                Text(
                    text = "APP COIN-GATE PASSES",
                    style = MaterialTheme.typography.labelSmall,
                    color = RoyalGold,
                    letterSpacing = 1.1.sp
                )
                Spacer(modifier = Modifier.height(10.dp))
                val nowMs = System.currentTimeMillis()
                val activePassRemaining = if (state.prefs.activePassExpiresAtMillis > nowMs) {
                    (state.prefs.activePassExpiresAtMillis - nowMs) / 1000L
                } else 0L

                if (activePassRemaining > 0L) {
                    val label = if (state.prefs.activePassPackage == FocusRepository.PACKAGE_INSTAGRAM) {
                        "Instagram Pass Active"
                    } else {
                        "YouTube Pass Active"
                    }
                    Surface(
                        color = CrimsonAlert.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, CrimsonAlert),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(label, color = TextPrimary, fontWeight = FontWeight.SemiBold)
                            Text(
                                text = DateUtils.formatMmSs(activePassRemaining),
                                style = TabularNumeralStyle.copy(color = CrimsonAlert, fontSize = 15.sp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { onSpendCoinForPass(FocusRepository.PACKAGE_INSTAGRAM) },
                        border = BorderStroke(1.dp, if (state.prefs.spendableWalletCoins > 0) RoyalGold else CrimsonAlert),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("unlock_instagram_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Lock,
                            contentDescription = "Unlock Instagram",
                            tint = if (state.prefs.spendableWalletCoins > 0) RoyalGold else CrimsonAlert,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("IG • 1 Coin = 5m", color = TextPrimary, fontSize = 12.sp)
                    }

                    val ytStudyFree = state.timer.isRunning &&
                        state.prefs.whitelistedApps.contains(FocusRepository.PACKAGE_YOUTUBE)
                    OutlinedButton(
                        onClick = {
                            if (!ytStudyFree) onSpendCoinForPass(FocusRepository.PACKAGE_YOUTUBE)
                        },
                        border = BorderStroke(
                            1.dp,
                            when {
                                ytStudyFree -> ElectricEmerald
                                state.prefs.spendableWalletCoins > 0 -> RoyalGold
                                else -> CrimsonAlert
                            }
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("unlock_youtube_button")
                    ) {
                        Text(
                            text = if (ytStudyFree) "YT • Study Free" else "YT • 1 Coin = 10m",
                            color = if (ytStudyFree) ElectricEmerald else TextPrimary,
                            fontSize = 12.sp
                        )
                    }
                }
            }
        }

        // 7. QUICK DAILY HABITS
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Quick Daily Habits",
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary
                    )
                    if (rank.index >= PoliticalRank.HOME_MINISTER.index) {
                        Text(
                            text = "Home Minister Perk: +1 Bonus Coin when all done",
                            style = MaterialTheme.typography.labelSmall,
                            color = ElectricEmerald
                        )
                    }
                }
                TextButton(
                    onClick = { showAddHabitDialog = true },
                    modifier = Modifier.testTag("add_habit_button")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = "Add Habit", tint = RoyalGold)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Add", color = RoyalGold)
                }
            }
        }

        items(state.habits, key = { it.id }) { habit ->
            Surface(
                color = ObsidianSurface,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(
                    1.dp,
                    if (habit.isCompletedToday) ElectricEmerald.copy(alpha = 0.6f) else BorderSlate
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onToggleHabit(habit.id) }
                    .testTag("habit_item_${habit.id}")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (habit.isCompletedToday) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
                        contentDescription = habit.title,
                        tint = if (habit.isCompletedToday) ElectricEmerald else TextMuted,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = habit.title,
                            style = MaterialTheme.typography.bodyLarge,
                            color = TextPrimary
                        )
                        Text(
                            text = "Streak: ${habit.streakCount} days",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                    }
                    IconButton(onClick = { onDeleteHabit(habit.id) }) {
                        Icon(
                            imageVector = Icons.Filled.DeleteOutline,
                            contentDescription = "Delete Habit",
                            tint = TextMuted,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }

    if (showAddHabitDialog) {
        var habitTitle by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddHabitDialog = false },
            containerColor = ObsidianSurface,
            title = { Text("New Daily Habit", color = TextPrimary) },
            text = {
                OutlinedTextField(
                    value = habitTitle,
                    onValueChange = { habitTitle = it },
                    label = { Text("Habit title (e.g., 20m Reading)") },
                    singleLine = true
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (habitTitle.isNotBlank()) {
                            onAddHabit(habitTitle)
                            showAddHabitDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RoyalGold, contentColor = ObsidianBackground)
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddHabitDialog = false }) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        )
    }
}

@Composable
private fun WalletChip(
    label: String,
    amount: Int,
    accentColor: androidx.compose.ui.graphics.Color
) {
    Surface(
        color = ObsidianSurface,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.65f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            GlowingCoinToken(size = 16.dp)
            Spacer(modifier = Modifier.width(6.dp))
            Column {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                    fontSize = 10.sp
                )
                Text(
                    text = "$amount",
                    style = TabularNumeralStyle.copy(fontSize = 14.sp, color = accentColor)
                )
            }
        }
    }
}
