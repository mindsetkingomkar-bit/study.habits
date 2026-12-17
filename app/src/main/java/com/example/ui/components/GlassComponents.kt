package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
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
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.domain.PoliticalRank
import com.example.ui.theme.BorderGold
import com.example.ui.theme.BorderSlate
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.ElectricEmerald
import com.example.ui.theme.GlassCardBackground
import com.example.ui.theme.ObsidianBackground
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.RoyalGoldDim
import com.example.ui.theme.RoyalGoldSoft
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun ObsidianGlassCard(
    modifier: Modifier = Modifier,
    glowGold: Boolean = false,
    glowEmerald: Boolean = false,
    cornerRadius: Dp = 20.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    val infiniteTransition = rememberInfiniteTransition(label = "card_pulse")
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.45f,
        targetValue = 0.95f,
        animationSpec = infiniteRepeatable(
            animation = tween(1600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_alpha"
    )

    val borderBrush = when {
        glowGold -> Brush.linearGradient(
            listOf(RoyalGold.copy(alpha = pulseAlpha), BorderGold, RoyalGoldSoft.copy(alpha = pulseAlpha))
        )
        glowEmerald -> Brush.linearGradient(
            listOf(ElectricEmerald.copy(alpha = pulseAlpha), BorderSlate, ElectricEmerald.copy(alpha = pulseAlpha))
        )
        else -> Brush.linearGradient(
            listOf(BorderSlate, BorderGold.copy(alpha = 0.55f))
        )
    }

    val shape = RoundedCornerShape(cornerRadius)
    Column(
        modifier = modifier
            .clip(shape)
            .background(GlassCardBackground)
            .border(width = 1.dp, brush = borderBrush, shape = shape)
            .padding(16.dp),
        content = content
    )
}

@Composable
fun GlowingCoinToken(
    size: Dp = 22.dp,
    isDimmed: Boolean = false
) {
    Canvas(modifier = Modifier.size(size)) {
        val radius = this.size.minDimension / 2f
        val center = Offset(this.size.width / 2f, this.size.height / 2f)
        if (isDimmed) {
            drawCircle(
                color = BorderSlate.copy(alpha = 0.5f),
                radius = radius * 0.9f,
                center = center,
                style = Stroke(width = 2.dp.toPx())
            )
        } else {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(RoyalGoldSoft, RoyalGold, RoyalGoldDim),
                    center = Offset(center.x - radius * 0.25f, center.y - radius * 0.25f),
                    radius = radius * 1.1f
                ),
                radius = radius * 0.92f,
                center = center
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.45f),
                radius = radius * 0.52f,
                center = center,
                style = Stroke(width = 1.2.dp.toPx())
            )
        }
    }
}

@Composable
fun OathCeremonyModal(
    rankIndex: Int,
    semesterCoins: Int,
    onDismiss: () -> Unit
) {
    val rank = PoliticalRank.fromIndex(rankIndex)
    val infiniteTransition = rememberInfiniteTransition(label = "oath_confetti")
    val phase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(4500, easing = FastOutSlowInEasing)),
        label = "phase"
    )

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(ObsidianBackground.copy(alpha = 0.96f))
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            // Animated Royal Gold particle halo
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cx = size.width / 2f
                val cy = size.height / 2.2f
                for (i in 0 until 22) {
                    val angle = Math.toRadians((phase + i * 16.36).toDouble())
                    val dist = (110 + (i % 5) * 42).dp.toPx()
                    val x = cx + (cos(angle) * dist).toFloat()
                    val y = cy + (sin(angle) * dist).toFloat()
                    val color = if (i % 3 == 0) ElectricEmerald else RoyalGold
                    drawCircle(
                        color = color.copy(alpha = 0.7f),
                        radius = (3 + (i % 4)).dp.toPx(),
                        center = Offset(x, y)
                    )
                }
            }

            ObsidianGlassCard(
                glowGold = true,
                cornerRadius = 28.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .clip(CircleShape)
                            .background(RoyalGold.copy(alpha = 0.16f))
                            .border(1.5.dp, RoyalGold, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.EmojiEvents,
                            contentDescription = "Oath Ceremony Crest",
                            tint = RoyalGold,
                            modifier = Modifier.size(38.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Text(
                        text = "SHAPATH GRAHAN • OATH CEREMONY",
                        style = MaterialTheme.typography.labelSmall,
                        color = RoyalGold,
                        letterSpacing = 1.6.sp,
                        fontWeight = FontWeight.Bold
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = rank.title,
                        style = MaterialTheme.typography.displaySmall,
                        color = TextPrimary,
                        textAlign = TextAlign.Center
                    )

                    Text(
                        text = rank.subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = ElectricEmerald,
                        fontWeight = FontWeight.SemiBold
                    )

                    Spacer(modifier = Modifier.height(18.dp))

                    Surface(
                        color = ObsidianBackground.copy(alpha = 0.7f),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, BorderGold.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "UNLOCKED MINISTRY POWER",
                                style = MaterialTheme.typography.labelSmall,
                                color = RoyalGoldSoft
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = rank.ministryPerkTitle,
                                style = MaterialTheme.typography.titleLarge,
                                color = TextPrimary,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = rank.ministryPerkDescription,
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary,
                                textAlign = TextAlign.Center
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Text(
                        text = "Semester Jar Standing: $semesterCoins Coins",
                        style = MaterialTheme.typography.labelLarge,
                        color = TextSecondary
                    )

                    Spacer(modifier = Modifier.height(22.dp))

                    Button(
                        onClick = onDismiss,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = RoyalGold,
                            contentColor = ObsidianBackground
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("take_oath_button")
                    ) {
                        Text(
                            text = "Take Oath & Assume Office",
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun HonestyCheckInDialog(
    onStayedClean: () -> Unit,
    onAdmitBadHabit: () -> Unit
) {
    AlertDialog(
        onDismissRequest = {},
        containerColor = Color(0xFF131B2E),
        titleContentColor = TextPrimary,
        textContentColor = TextSecondary,
        icon = {
            Icon(
                imageVector = Icons.Filled.VerifiedUser,
                contentDescription = "Honesty Check-in",
                tint = RoyalGold,
                modifier = Modifier.size(32.dp)
            )
        },
        title = {
            Text(
                text = "9:30 PM Honesty Check-in",
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Text(
                text = "Did any custom bad habits or unplanned distractions occur today? Uphold your Sankalp with complete honesty.",
                style = MaterialTheme.typography.bodyLarge
            )
        },
        confirmButton = {
            Button(
                onClick = onStayedClean,
                colors = ButtonDefaults.buttonColors(
                    containerColor = ElectricEmerald,
                    contentColor = ObsidianBackground
                ),
                modifier = Modifier.testTag("honesty_clean_button")
            ) {
                Text("No, Stayed Clean", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onAdmitBadHabit,
                border = BorderStroke(1.dp, CrimsonAlert),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = CrimsonAlert),
                modifier = Modifier.testTag("honesty_admit_button")
            ) {
                Text("Yes (-2 Coins)")
            }
        }
    )
}

@Composable
fun HallOfFameCertificateDialog(
    semesterCoins: Int,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        ObsidianGlassCard(
            glowGold = true,
            cornerRadius = 24.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "PERMANENT HALL OF FAME",
                    style = MaterialTheme.typography.labelSmall,
                    color = RoyalGold,
                    letterSpacing = 1.5.sp
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "SUPREME LEADER CERTIFICATE",
                    style = MaterialTheme.typography.headlineMedium,
                    color = TextPrimary,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "Conferred for mastering unwavering academic discipline, overcoming every distraction, and ascending through all 10 ranks of the Cabinet.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(16.dp))
                Row(
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    GlowingCoinToken(size = 20.dp)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "$semesterCoins Semester Jar Coins",
                        style = MaterialTheme.typography.titleMedium,
                        color = RoyalGold
                    )
                }
                Spacer(modifier = Modifier.height(20.dp))
                Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = RoyalGold,
                        contentColor = ObsidianBackground
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Close Certificate", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
