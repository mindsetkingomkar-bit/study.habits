package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.QueryStats
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.service.PermissionStatus
import com.example.service.UsageStatsHelper
import com.example.ui.components.ObsidianGlassCard
import com.example.ui.theme.ElectricEmerald
import com.example.ui.theme.ObsidianBackground
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun PermissionsWizardScreen(
    permissionStatus: PermissionStatus,
    onRefresh: () -> Unit,
    onContinue: () -> Unit
) {
    BackHandler { onContinue() }

    val context = LocalContext.current
    val notifLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) {
        onRefresh()
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBackground),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(
                text = "Sankalp Focus Shield Setup",
                style = MaterialTheme.typography.displaySmall,
                color = RoyalGold
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Grant these 4 core Android permissions with one tap each to activate the floating timer pill, coin-gated app blocker, and anti-bypass shield.",
                style = MaterialTheme.typography.bodyLarge,
                color = TextSecondary
            )
        }

        item {
            PermissionStepCard(
                stepNumber = "1",
                icon = Icons.Filled.Layers,
                title = "Display Over Other Apps",
                description = "Enables the draggable floating focus bubble while reading PDFs or notes, plus the red timed-pass pill.",
                granted = permissionStatus.hasOverlay,
                testTag = "grant_overlay_button",
                onGrant = { UsageStatsHelper.openOverlaySettings(context) }
            )
        }

        item {
            PermissionStepCard(
                stepNumber = "2",
                icon = Icons.Filled.QueryStats,
                title = "Usage Access",
                description = "Monitors foreground usage and detects >5 mins of late-night phone use (11:30 PM – 6:00 AM).",
                granted = permissionStatus.hasUsageStats,
                testTag = "grant_usage_button",
                onGrant = { UsageStatsHelper.openUsageStatsSettings(context) }
            )
        }

        item {
            PermissionStepCard(
                stepNumber = "3",
                icon = Icons.Filled.Security,
                title = "Accessibility Blocker Service",
                description = "Enforces strict zero-coin locks on Instagram & YouTube, auto-returns Home on expiry, and blocks Settings bypass.",
                granted = permissionStatus.hasAccessibility,
                testTag = "grant_accessibility_button",
                onGrant = { UsageStatsHelper.openAccessibilitySettings(context) }
            )
        }

        item {
            PermissionStepCard(
                stepNumber = "4",
                icon = Icons.Filled.AdminPanelSettings,
                title = "Device Admin Anti-Uninstall",
                description = "Prevents impulsive uninstallation when Spendable Wallet <= 0 or during an active study session.",
                granted = permissionStatus.hasDeviceAdmin,
                testTag = "grant_device_admin_button",
                onGrant = { UsageStatsHelper.openDeviceAdminPrompt(context) }
            )
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            item {
                PermissionStepCard(
                    stepNumber = "5",
                    icon = Icons.Filled.Notifications,
                    title = "Notifications (Recommended)",
                    description = "Shows the persistent lock-screen study timer and 9:30 PM Honesty Check-in alerts.",
                    granted = permissionStatus.hasNotifications,
                    testTag = "grant_notifications_button",
                    onGrant = { notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) }
                )
            }
        }

        item {
            Spacer(modifier = Modifier.height(6.dp))
            Button(
                onClick = onContinue,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (permissionStatus.allCoreGranted) ElectricEmerald else RoyalGold,
                    contentColor = ObsidianBackground
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("finish_onboarding_button")
            ) {
                Text(
                    text = if (permissionStatus.allCoreGranted) "Enter Command Center" else "Continue to App",
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun PermissionStepCard(
    stepNumber: String,
    icon: ImageVector,
    title: String,
    description: String,
    granted: Boolean,
    testTag: String,
    onGrant: () -> Unit
) {
    ObsidianGlassCard(glowEmerald = granted, cornerRadius = 18.dp) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (granted) Icons.Filled.CheckCircle else icon,
                contentDescription = title,
                tint = if (granted) ElectricEmerald else RoyalGold,
                modifier = Modifier.size(28.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "STEP $stepNumber • ${if (granted) "GRANTED" else "REQUIRED"}",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (granted) ElectricEmerald else RoyalGold,
                    letterSpacing = 1.sp
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
        OutlinedButton(
            onClick = onGrant,
            border = BorderStroke(1.dp, if (granted) ElectricEmerald else RoyalGold),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag(testTag)
        ) {
            Text(
                text = if (granted) "Granted • Review in Settings" else "Grant Permission",
                color = if (granted) ElectricEmerald else RoyalGold,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}
