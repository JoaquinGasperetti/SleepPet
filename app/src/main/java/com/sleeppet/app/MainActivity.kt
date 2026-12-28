package com.sleeppet.app

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.health.connect.client.PermissionController
import com.sleeppet.app.notifications.SleepAlarmScheduler
import com.sleeppet.app.ui.SleepPetViewModel
import com.sleeppet.app.ui.screens.HistoryScreen
import com.sleeppet.app.ui.screens.HomeScreen
import com.sleeppet.app.ui.screens.OnboardingScreen
import com.sleeppet.app.ui.screens.RitualScreen
import com.sleeppet.app.ui.screens.SettingsScreen
import com.sleeppet.app.ui.theme.NightSurface
import com.sleeppet.app.ui.theme.SleepPetTheme

class MainActivity : ComponentActivity() {

    private val viewModel: SleepPetViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            SleepPetTheme {
                SleepPetApp(viewModel = viewModel)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshSystemStatus()
    }
}

private enum class AppTab(val label: String, val icon: ImageVector) {
    HOME("Lumi", Icons.Rounded.Pets),
    PROGRESS("Progreso", Icons.Rounded.BarChart),
    RITUAL("Ritual", Icons.Rounded.AutoAwesome),
    SETTINGS("Ajustes", Icons.Rounded.Settings)
}

@Composable
private fun SleepPetApp(viewModel: SleepPetViewModel) {
    val context = LocalContext.current
    val state by viewModel.uiState.collectAsState()
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }

    val healthPermissionsLauncher = rememberLauncherForActivityResult(
        contract = PermissionController.createRequestPermissionResultContract()
    ) { granted ->
        viewModel.onHealthPermissionsResult(granted)
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        viewModel.onNotificationPermissionResult(granted)
    }

    val requestNotifications: () -> Unit = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            viewModel.onNotificationPermissionResult(true)
        }
    }

    if (!state.profile.onboardingCompleted) {
        OnboardingScreen(
            hasHealthPermission = state.hasHealthReadPermission,
            hasNotificationPermission = state.hasNotificationPermission,
            canScheduleExactAlarms = state.canScheduleExactAlarms,
            onRequestHealthPermission = {
                healthPermissionsLauncher.launch(viewModel.healthConnectManager.permissionsToRequest())
            },
            onRequestNotificationPermission = requestNotifications,
            onOpenExactAlarmSettings = { SleepAlarmScheduler.openExactAlarmSettings(context) },
            onComplete = { name, age, wakeH, wakeM, wantNotif, wantAlarm ->
                viewModel.completeOnboarding(name, age, wakeH, wakeM, wantNotif, wantAlarm)
            }
        )
        return
    }

    Scaffold(
        bottomBar = {
            NavigationBar(containerColor = NightSurface) {
                AppTab.entries.forEachIndexed { index, tab ->
                    NavigationBarItem(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        icon = { Icon(tab.icon, contentDescription = tab.label) },
                        label = { Text(tab.label) }
                    )
                }
            }
        }
    ) { innerPadding ->
        val modifier = Modifier.padding(innerPadding)
        when (AppTab.entries[selectedTab]) {
            AppTab.HOME -> Box(modifier) {
                HomeScreen(
                    state = state,
                    onPetTap = viewModel::onPetTapped,
                    onSyncClick = viewModel::syncRealSleepData,
                    onGoToProgress = { selectedTab = AppTab.PROGRESS.ordinal },
                    onGoToRitual = { selectedTab = AppTab.RITUAL.ordinal },
                    onGoToSettings = { selectedTab = AppTab.SETTINGS.ordinal },
                    onBreathingCompleted = viewModel::onBreathingCompleted,
                    onToggleTuckIn = viewModel::onToggleTuckIn
                )
            }
            AppTab.PROGRESS -> Box(modifier) {
                HistoryScreen(state = state)
            }
            AppTab.RITUAL -> Box(modifier) {
                RitualScreen(
                    state = state,
                    onSaveCheckIn = viewModel::onSaveCheckIn,
                    onAccessoryClick = viewModel::onAccessoryClicked,
                    onSceneClick = viewModel::onSceneClicked,
                    onUpdateGoal = viewModel::updateGoal,
                    onRequestNotificationPermission = requestNotifications,
                    onOpenExactAlarmSettings = { SleepAlarmScheduler.openExactAlarmSettings(context) }
                )
            }
            AppTab.SETTINGS -> Box(modifier) {
                SettingsScreen(
                    state = state,
                    onRequestHealthPermissions = {
                        healthPermissionsLauncher.launch(viewModel.healthConnectManager.permissionsToRequest())
                    },
                    onRequestNotificationPermission = requestNotifications,
                    onOpenExactAlarmSettings = { SleepAlarmScheduler.openExactAlarmSettings(context) },
                    onSyncReal = viewModel::syncRealSleepData,
                    onOpenHealthApp = viewModel.healthConnectManager::openApp,
                    onOpenHealthConnect = viewModel.healthConnectManager::openHealthConnectSettings,
                    onUpdateProfile = viewModel::updateProfile,
                    onUpdateGoal = viewModel::updateGoal,
                    onTestNotification = viewModel::sendTestBedtimeNotification,
                    onTestAlarm = viewModel::sendTestWakeAlarm,
                    onSendWatchPreview = viewModel::sendWatchPreviewNotification,
                    onExportWatchWallpaper = viewModel::exportWatchWallpaper,
                    onToggleBackgroundSync = viewModel::setBackgroundSyncEnabled,
                    onShareBackup = viewModel::shareProgressBackup,
                    onRestoreBackup = viewModel::restoreProgressBackup
                )
            }
        }
    }
}
