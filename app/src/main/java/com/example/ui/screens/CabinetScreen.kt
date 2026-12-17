package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.DateUtils
import com.example.domain.PoliticalRank
import com.example.ui.SankalpUiState
import com.example.ui.components.GlowingCoinToken
import com.example.ui.components.HallOfFameCertificateDialog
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

@Composable
fun CabinetScreen(state: SankalpUiState) {
    val currentRank = PoliticalRank.fromIndex(state.prefs.currentRankIndex)
    var showCertificate by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBackground),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(
                text = "Cabinet & Political ID",
                style = MaterialTheme.typography.headlineMedium,
                color = TextPrimary
            )
            Text(
                text = "Blind progression — promotions trigger upon crossing secret thresholds",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )
        }

        // 1. Metallic Digital Political ID Card (NO rank progress bar or numeric thresholds!)
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(
                                ObsidianSurface,
                                androidx.compose.ui.graphics.Color(0xFF1E293B),
                                androidx.compose.ui.graphics.Color(0xFF28200E)
                            )
                        )
                    )
                    .border(
                        width = 1.5.dp,
                        brush = Brush.linearGradient(listOf(BorderGold, RoyalGoldSoft, BorderSlate)),
                        shape = RoundedCornerShape(22.dp)
                    )
                    .padding(20.dp)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "REPUBLIC OF SANKALP",
                                style = MaterialTheme.typography.labelSmall,
                                color = RoyalGold,
                                letterSpacing = 1.6.sp
                            )
                            Text(
                                text = "OFFICIAL CABINET CREDENTIAL",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary,
                                fontSize = 10.sp
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(RoyalGold.copy(alpha = 0.16f))
                                .border(1.dp, RoyalGold, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.MilitaryTech,
                                contentDescription = "Rank Crest",
                                tint = RoyalGold,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    Text(
                        text = currentRank.title,
                        style = MaterialTheme.typography.displaySmall,
                        color = TextPrimary
                    )
                    Text(
                        text = "${currentRank.subtitle} • Tier ${currentRank.index + 1} of 10",
                        style = MaterialTheme.typography.bodyMedium,
                        color = RoyalGoldSoft
                    )

                    Spacer(modifier = Modifier.height(18.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            GlowingCoinToken(size = 18.dp)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "${state.prefs.semesterJarCoins} Jar Coins",
                                style = TabularNumeralStyle.copy(fontSize = 14.sp, color = RoyalGold)
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            StatusPill(
                                icon = Icons.Filled.Shield,
                                text = "${state.prefs.streakShieldCount} Shield",
                                tint = if (state.prefs.streakShieldCount > 0) ElectricEmerald else TextMuted
                            )
                            StatusPill(
                                icon = Icons.Filled.Gavel,
                                text = if (state.prefs.presidentialVetoAvailable) "Veto Ready" else "No Veto",
                                tint = if (state.prefs.presidentialVetoAvailable) RoyalGold else TextMuted
                            )
                        }
                    }

                    if (state.isVeryCloseToPromotion) {
                        Spacer(modifier = Modifier.height(14.dp))
                        Surface(
                            color = RoyalGold.copy(alpha = 0.15f),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, RoyalGold),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Oath Ceremony Alert: Very Close to Next Promotion!",
                                style = MaterialTheme.typography.labelLarge,
                                color = RoyalGoldSoft,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }

                    if (currentRank == PoliticalRank.SUPREME_LEADER) {
                        Spacer(modifier = Modifier.height(14.dp))
                        Button(
                            onClick = { showCertificate = true },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = RoyalGold,
                                contentColor = ObsidianBackground
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Filled.EmojiEvents, contentDescription = "Certificate")
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("View Hall of Fame Certificate", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // 2. Unlocked Ministry Powers (NO coin numbers revealed!)
        item {
            Text(
                text = "Cabinet Hierarchy & Ministry Powers",
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary
            )
        }

        items(PoliticalRank.entries, key = { it.index }) { rank ->
            val unlocked = rank.index <= currentRank.index
            ObsidianGlassCard(
                glowGold = rank == currentRank,
                cornerRadius = 16.dp
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${rank.index + 1}. ${rank.title}",
                            style = MaterialTheme.typography.titleMedium,
                            color = if (unlocked) RoyalGoldSoft else TextMuted
                        )
                        Text(
                            text = "${rank.ministryPerkTitle}: ${rank.ministryPerkDescription}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (unlocked) TextSecondary else TextMuted
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    if (unlocked) {
                        Surface(
                            color = ElectricEmerald.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, ElectricEmerald)
                        ) {
                            Text(
                                text = if (rank == currentRank) "ACTIVE" else "UNLOCKED",
                                style = MaterialTheme.typography.labelSmall,
                                color = ElectricEmerald,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    } else {
                        Icon(
                            imageVector = Icons.Filled.Lock,
                            contentDescription = "Locked Rank",
                            tint = TextMuted,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        // 3. Oath History (Shapath Grahan Dates)
        item {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Oath Ceremony History",
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary
            )
        }

        items(state.oathHistory, key = { it.id }) { oath ->
            Surface(
                color = ObsidianSurface,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, BorderGold.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = oath.rankTitle,
                            style = MaterialTheme.typography.titleMedium,
                            color = RoyalGold
                        )
                        Text(
                            text = oath.perkDescription,
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = DateUtils.formatShortDate(oath.achievedAtMillis),
                            style = MaterialTheme.typography.labelSmall,
                            color = TextPrimary
                        )
                        Text(
                            text = "${oath.semesterCoinsAtOath} Jar Coins",
                            style = TabularNumeralStyle.copy(fontSize = 11.sp, color = TextMuted)
                        )
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }

    if (showCertificate) {
        HallOfFameCertificateDialog(
            semesterCoins = state.prefs.semesterJarCoins,
            onDismiss = { showCertificate = false }
        )
    }
}

@Composable
private fun StatusPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    text: String,
    tint: androidx.compose.ui.graphics.Color
) {
    Surface(
        color = ObsidianBackground.copy(alpha = 0.65f),
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, tint.copy(alpha = 0.5f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(imageVector = icon, contentDescription = text, tint = tint, modifier = Modifier.size(14.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text(text = text, style = MaterialTheme.typography.labelSmall, color = tint)
        }
    }
}
