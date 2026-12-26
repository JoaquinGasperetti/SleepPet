package com.sleeppet.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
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
import androidx.health.connect.client.PermissionController
import com.sleeppet.app.ui.SleepPetViewModel
import com.sleeppet.app.ui.screens.HistoryScreen
import com.sleeppet.app.ui.screens.HomeScreen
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
        viewModel.refreshHealthConnectStatus()
    }
}

private enum class AppTab(val label: String, val icon: ImageVector) {
    HOME("Mascota", Icons.Rounded.Pets),
    HISTORY("Historial", Icons.Rounded.BarChart),
    SETTINGS("Fit2 & Ajustes", Icons.Rounded.Settings)
}

@Composable
private fun SleepPetApp(viewModel: SleepPetViewModel) {
    val state by viewModel.uiState.collectAsState()
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }

    val permissionsLauncher = rememberLauncherForActivityResult(
        contract = PermissionController.createRequestPermissionResultContract()
    ) { granted ->
        viewModel.onPermissionsResult(granted)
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
            AppTab.HOME -> androidx.compose.foundation.layout.Box(modifier) {
                HomeScreen(
                    state = state,
                    onPetTap = viewModel::onPetTapped,
                    onSelectPreset = viewModel::selectSimulationPreset,
                    onSyncClick = viewModel::syncRealSleepData,
                    onGoToSettings = { selectedTab = AppTab.SETTINGS.ordinal }
                )
            }
            AppTab.HISTORY -> androidx.compose.foundation.layout.Box(modifier) {
                HistoryScreen(state = state)
            }
            AppTab.SETTINGS -> androidx.compose.foundation.layout.Box(modifier) {
                SettingsScreen(
                    state = state,
                    onRequestPermissions = {
                        permissionsLauncher.launch(viewModel.healthConnectManager.permissions)
                    },
                    onSyncReal = viewModel::syncRealSleepData,
                    onToggleSimulator = viewModel::setSimulatorMode,
                    onInjectTestSession = viewModel::injectTestSessionToHealthConnect,
                    onOpenSamsungHealth = viewModel.healthConnectManager::openSamsungHealth,
                    onOpenHealthConnect = viewModel.healthConnectManager::openHealthConnectSettings,
                    onUpdateTargetHours = viewModel::updateTargetHours,
                    onUpdateBedtimeHour = viewModel::updateTargetBedtimeHour
                )
            }
        }
    }
}
