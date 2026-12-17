package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.domain.DateUtils
import com.example.service.StudyTimerService
import com.example.ui.SankalpViewModel
import com.example.ui.components.HonestyCheckInDialog
import com.example.ui.components.OathCeremonyModal
import com.example.ui.screens.CabinetScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.FocusScreen
import com.example.ui.screens.PermissionsWizardScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.BorderSlate
import com.example.ui.theme.ObsidianBackground
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.SankalpFocusTheme
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary

object NavRoutes {
    const val FOCUS = "focus"
    const val DASHBOARD = "dashboard"
    const val CABINET = "cabinet"
    const val SETTINGS = "settings"
    const val PERMISSIONS_WIZARD = "permissions_wizard"
}

private data class BottomNavTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: SankalpViewModel = viewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val lifecycleOwner = LocalLifecycleOwner.current

            DisposableEffect(lifecycleOwner) {
                val observer = LifecycleEventObserver { _, event ->
                    when (event) {
                        Lifecycle.Event.ON_RESUME -> {
                            StudyTimerService.updateForegroundState(this@MainActivity, true)
                            viewModel.refreshPermissionsAndApps()
                        }
                        Lifecycle.Event.ON_PAUSE -> {
                            StudyTimerService.updateForegroundState(this@MainActivity, false)
                        }
                        else -> Unit
                    }
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose {
                    lifecycleOwner.lifecycle.removeObserver(observer)
                }
            }

            SankalpFocusTheme(supremeGoldUnlocked = uiState.prefs.supremeGoldThemeUnlocked) {
                val navController = rememberNavController()
                val backStackEntry by navController.currentBackStackEntryAsState()
                val currentRoute = backStackEntry?.destination?.route ?: NavRoutes.FOCUS
                val snackbarHostState = remember { SnackbarHostState() }

                LaunchedEffect(uiState.statusBanner) {
                    val msg = uiState.statusBanner ?: return@LaunchedEffect
                    snackbarHostState.showSnackbar(msg)
                    viewModel.clearStatusBanner()
                }

                val tabs = remember {
                    listOf(
                        BottomNavTab(
                            route = NavRoutes.FOCUS,
                            label = "Focus",
                            selectedIcon = Icons.Filled.Timer,
                            unselectedIcon = Icons.Outlined.Timer,
                            testTag = "nav_focus"
                        ),
                        BottomNavTab(
                            route = NavRoutes.DASHBOARD,
                            label = "Dashboard",
                            selectedIcon = Icons.Filled.Analytics,
                            unselectedIcon = Icons.Outlined.Analytics,
                            testTag = "nav_dashboard"
                        ),
                        BottomNavTab(
                            route = NavRoutes.CABINET,
                            label = "Cabinet",
                            selectedIcon = Icons.Filled.Badge,
                            unselectedIcon = Icons.Outlined.Badge,
                            testTag = "nav_cabinet"
                        ),
                        BottomNavTab(
                            route = NavRoutes.SETTINGS,
                            label = "Settings",
                            selectedIcon = Icons.Filled.Settings,
                            unselectedIcon = Icons.Outlined.Settings,
                            testTag = "nav_settings"
                        )
                    )
                }

                val showBottomBar = currentRoute != NavRoutes.PERMISSIONS_WIZARD

                Scaffold(
                    containerColor = ObsidianBackground,
                    contentWindowInsets = WindowInsets.safeDrawing,
                    snackbarHost = {
                        SnackbarHost(hostState = snackbarHostState) { data ->
                            Snackbar(
                                snackbarData = data,
                                containerColor = ObsidianSurface,
                                contentColor = RoyalGold
                            )
                        }
                    },
                    bottomBar = {
                        if (showBottomBar) {
                            ObsidianBottomNavigationBar(
                                tabs = tabs,
                                currentRoute = currentRoute,
                                onSelectTab = { route ->
                                    navController.navigate(route) {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                }
                            )
                        }
                    }
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        NavHost(
                            navController = navController,
                            startDestination = NavRoutes.FOCUS
                        ) {
                            composable(NavRoutes.FOCUS) {
                                FocusScreen(
                                    state = uiState,
                                    onStartResume = viewModel::startOrResumeTimer,
                                    onPause = viewModel::pauseTimer,
                                    onReset = viewModel::resetTimer,
                                    onToggleMode = viewModel::toggleTimerMode,
                                    onSetTargetMinutes = viewModel::setTimerTargetMinutes,
                                    onIncrementBoxA = viewModel::incrementDailyMissionTarget,
                                    onToggleHabit = viewModel::toggleHabit,
                                    onAddHabit = viewModel::addHabit,
                                    onDeleteHabit = viewModel::deleteHabit,
                                    onActivateBooster = viewModel::activatePmBooster,
                                    onSpendCoinForPass = viewModel::spendCoinForAppPass,
                                    onOpenPermissionsWizard = {
                                        navController.navigate(NavRoutes.PERMISSIONS_WIZARD)
                                    }
                                )
                            }
                            composable(NavRoutes.DASHBOARD) {
                                DashboardScreen(state = uiState)
                            }
                            composable(NavRoutes.CABINET) {
                                CabinetScreen(state = uiState)
                            }
                            composable(NavRoutes.SETTINGS) {
                                SettingsScreen(
                                    state = uiState,
                                    onToggleWhitelist = viewModel::toggleWhitelistedApp,
                                    onSaveAppsScriptUrl = viewModel::updateAppsScriptUrl,
                                    onBackupNow = viewModel::backupToDriveNow,
                                    onRestoreNow = viewModel::restoreFromDriveNow,
                                    onOpenPermissionsWizard = {
                                        navController.navigate(NavRoutes.PERMISSIONS_WIZARD)
                                    },
                                    onOpenHonestyCheckIn = viewModel::openHonestyCheckInNow,
                                    onRefreshPermissions = viewModel::refreshPermissionsAndApps
                                )
                            }
                            composable(NavRoutes.PERMISSIONS_WIZARD) {
                                PermissionsWizardScreen(
                                    permissionStatus = uiState.permissionStatus,
                                    onRefresh = viewModel::refreshPermissionsAndApps,
                                    onContinue = {
                                        viewModel.dismissOnboarding()
                                        navController.popBackStack()
                                    }
                                )
                            }
                        }
                    }
                }

                // Shapath Grahan (Oath Ceremony) Modal on crossing hidden rank threshold
                if (uiState.prefs.pendingOathRankIndex > 0) {
                    OathCeremonyModal(
                        rankIndex = uiState.prefs.pendingOathRankIndex,
                        semesterCoins = uiState.prefs.semesterJarCoins,
                        onDismiss = viewModel::dismissPendingOath
                    )
                }

                // 9:30 PM Honesty Check-in Dialog
                if (uiState.prefs.pendingHonestyDialogDateKey == DateUtils.todayKey()) {
                    HonestyCheckInDialog(
                        onStayedClean = { viewModel.submitHonestyCheckIn(badHabitOccurred = false) },
                        onAdmitBadHabit = { viewModel.submitHonestyCheckIn(badHabitOccurred = true) }
                    )
                }
            }
        }
    }
}

@Composable
private fun ObsidianBottomNavigationBar(
    tabs: List<BottomNavTab>,
    currentRoute: String,
    onSelectTab: (String) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(ObsidianSurface)
            .navigationBarsPadding()
    ) {
        HorizontalDivider(color = BorderSlate.copy(alpha = 0.7f), thickness = 1.dp)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically
        ) {
            tabs.forEach { tab ->
                val selected = currentRoute == tab.route
                val pillBg by animateColorAsState(
                    targetValue = if (selected) RoyalGold.copy(alpha = 0.16f) else Color.Transparent,
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                    label = "pill_bg"
                )
                val tint by animateColorAsState(
                    targetValue = if (selected) RoyalGold else TextMuted,
                    label = "tab_tint"
                )

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .background(pillBg)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { onSelectTab(tab.route) }
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                        .testTag(tab.testTag)
                ) {
                    Icon(
                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                        contentDescription = tab.label,
                        tint = tint,
                        modifier = Modifier.size(22.dp)
                    )
                    Text(
                        text = tab.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (selected) TextPrimary else TextMuted,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        fontSize = 11.sp
                    )
                }
            }
        }
    }
}
