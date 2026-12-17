package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.DateUtils
import com.example.service.UsageStatsHelper
import com.example.ui.SankalpUiState
import com.example.ui.components.ObsidianGlassCard
import com.example.ui.theme.BorderSlate
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.ElectricEmerald
import com.example.ui.theme.ObsidianBackground
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun SettingsScreen(
    state: SankalpUiState,
    onToggleWhitelist: (String) -> Unit,
    onSaveAppsScriptUrl: (String) -> Unit,
    onBackupNow: () -> Unit,
    onRestoreNow: () -> Unit,
    onOpenPermissionsWizard: () -> Unit,
    onOpenHonestyCheckIn: () -> Unit,
    onRefreshPermissions: () -> Unit
) {
    val context = LocalContext.current
    var scriptUrlInput by remember(state.prefs.appsScriptUrl) {
        mutableStateOf(state.prefs.appsScriptUrl)
    }
    var appQuery by remember { mutableStateOf("") }

    val notificationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) {
        onRefreshPermissions()
    }

    val filteredApps = remember(state.installedApps, appQuery) {
        if (appQuery.isBlank()) {
            state.installedApps
        } else {
            state.installedApps.filter {
                it.label.contains(appQuery, ignoreCase = true) ||
                    it.packageName.contains(appQuery, ignoreCase = true)
            }
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBackground),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(
                text = "Command Settings",
                style = MaterialTheme.typography.headlineMedium,
                color = TextPrimary
            )
            Text(
                text = "Study Whitelist, Anti-Bypass Permissions & Google Drive Sync",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )
        }

        // 1. Permissions Wizard Summary
        item {
            ObsidianGlassCard(glowGold = !state.permissionStatus.allCoreGranted) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "PROTECTION PERMISSIONS",
                        style = MaterialTheme.typography.labelSmall,
                        color = RoyalGold,
                        letterSpacing = 1.1.sp
                    )
                    Text(
                        text = if (state.permissionStatus.allCoreGranted) "ALL ACTIVE" else "ACTION NEEDED",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (state.permissionStatus.allCoreGranted) ElectricEmerald else CrimsonAlert
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                PermissionRow(
                    title = "Floating Bubble Overlay",
                    granted = state.permissionStatus.hasOverlay,
                    onClick = { UsageStatsHelper.openOverlaySettings(context) }
                )
                PermissionRow(
                    title = "Usage Stats (Late-Night & App Monitor)",
                    granted = state.permissionStatus.hasUsageStats,
                    onClick = { UsageStatsHelper.openUsageStatsSettings(context) }
                )
                PermissionRow(
                    title = "Accessibility Blocker Service",
                    granted = state.permissionStatus.hasAccessibility,
                    onClick = { UsageStatsHelper.openAccessibilitySettings(context) }
                )
                PermissionRow(
                    title = "Device Admin Anti-Uninstall Shield",
                    granted = state.permissionStatus.hasDeviceAdmin,
                    onClick = { UsageStatsHelper.openDeviceAdminPrompt(context) }
                )
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    PermissionRow(
                        title = "Timer & Check-in Notifications",
                        granted = state.permissionStatus.hasNotifications,
                        onClick = { notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) }
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))
                OutlinedButton(
                    onClick = onOpenPermissionsWizard,
                    border = BorderStroke(1.dp, RoyalGold),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("open_permissions_wizard_button")
                ) {
                    Icon(Icons.Filled.Security, contentDescription = "Permissions Wizard", tint = RoyalGold)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Open Guided Permissions Onboarding", color = RoyalGold)
                }
            }
        }

        // 2. Drive Cloud Sync via Google Apps Script
        item {
            ObsidianGlassCard {
                Text(
                    text = "GOOGLE DRIVE CLOUD SYNC",
                    style = MaterialTheme.typography.labelSmall,
                    color = RoyalGold,
                    letterSpacing = 1.1.sp
                )
                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = scriptUrlInput,
                    onValueChange = { scriptUrlInput = it },
                    label = { Text("Apps Script Webhook URL") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("apps_script_url_input")
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Last Sync: ${DateUtils.formatTimestamp(state.prefs.lastSyncTimestamp)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                        Text(
                            text = state.prefs.lastSyncStatus,
                            style = MaterialTheme.typography.labelSmall,
                            color = ElectricEmerald
                        )
                    }
                    OutlinedButton(
                        onClick = { onSaveAppsScriptUrl(scriptUrlInput) },
                        border = BorderStroke(1.dp, BorderSlate)
                    ) {
                        Text("Save URL", color = TextPrimary)
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onBackupNow,
                        enabled = !state.isSyncing,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = RoyalGold,
                            contentColor = ObsidianBackground
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("backup_drive_button")
                    ) {
                        if (state.isSyncing) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = ObsidianBackground
                            )
                        } else {
                            Icon(Icons.Filled.CloudUpload, contentDescription = "Backup Now")
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Backup Now", fontWeight = FontWeight.Bold)
                    }

                    OutlinedButton(
                        onClick = onRestoreNow,
                        enabled = !state.isSyncing,
                        border = BorderStroke(1.dp, ElectricEmerald),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("restore_drive_button")
                    ) {
                        Icon(Icons.Filled.CloudDownload, contentDescription = "Restore", tint = ElectricEmerald)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Restore", color = ElectricEmerald, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // 3. Nightly Integrity Check-in Shortcut
        item {
            Surface(
                color = ObsidianSurface,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, BorderSlate),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenHonestyCheckIn() }
                    .testTag("manual_honesty_checkin_card")
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Filled.VerifiedUser,
                        contentDescription = "Honesty Check-in",
                        tint = RoyalGold
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "9:30 PM Honesty Check-in",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                        Text(
                            text = "Open evening integrity check-in dialog",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    }
                }
            }
        }

        // 4. Study Apps Whitelist
        item {
            Text(
                text = "Study Apps Whitelist",
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary
            )
            Text(
                text = "Whitelisted apps (PDF readers, Notes, YouTube lectures) remain unblocked while your Study Timer is running.",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = appQuery,
                onValueChange = { appQuery = it },
                placeholder = { Text("Filter installed apps...") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = "Search apps") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }

        items(filteredApps.take(40), key = { it.packageName }) { appInfo ->
            val checked = state.prefs.whitelistedApps.contains(appInfo.packageName)
            Surface(
                color = ObsidianSurface,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, if (checked) ElectricEmerald.copy(alpha = 0.6f) else BorderSlate),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onToggleWhitelist(appInfo.packageName) }
                    .testTag("whitelist_app_${appInfo.packageName}")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = checked,
                        onCheckedChange = { onToggleWhitelist(appInfo.packageName) },
                        colors = CheckboxDefaults.colors(
                            checkedColor = ElectricEmerald,
                            checkmarkColor = ObsidianBackground
                        )
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = appInfo.label,
                            style = MaterialTheme.typography.bodyLarge,
                            color = TextPrimary
                        )
                        Text(
                            text = appInfo.packageName,
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted
                        )
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

@Composable
private fun PermissionRow(
    title: String,
    granted: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyMedium,
            color = TextPrimary,
            modifier = Modifier.weight(1f)
        )
        Spacer(modifier = Modifier.width(8.dp))
        OutlinedButton(
            onClick = onClick,
            border = BorderStroke(1.dp, if (granted) ElectricEmerald else RoyalGold),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
        ) {
            Text(
                text = if (granted) "Granted" else "Grant",
                style = MaterialTheme.typography.labelSmall,
                color = if (granted) ElectricEmerald else RoyalGold
            )
        }
    }
}
