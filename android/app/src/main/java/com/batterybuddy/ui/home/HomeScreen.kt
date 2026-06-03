package com.batterybuddy.ui.home

import android.app.Activity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.batterybuddy.ui.home.components.AppInfoFooter
import com.batterybuddy.ui.home.components.BatteryIndicator
import com.batterybuddy.ui.home.components.ChargingStatusLabel
import com.batterybuddy.ui.home.components.MonitoringToggle

@Composable
fun HomeScreen(viewModel: HomeViewModel) {
    val batteryState by viewModel.batteryState.collectAsState()
    val isMonitoring by viewModel.isMonitoring.collectAsState()
    val permissionState by viewModel.permissionState.collectAsState()
    val context = LocalContext.current
    val activity = context as? Activity

    var showPermissionDialog by remember { mutableStateOf(false) }
    var showSettingsDialog by remember { mutableStateOf(false) }

    // Handle permission state
    LaunchedEffect(permissionState) {
        when (permissionState) {
            is PermissionState.Needed -> {
                showPermissionDialog = true
            }
            is PermissionState.Denied -> {
                showSettingsDialog = true
            }
            else -> {}
        }
    }

    // Permission rationale dialog
    if (showPermissionDialog) {
        AlertDialog(
            onDismissRequest = { showPermissionDialog = false },
            title = { Text("Permissions Required") },
            text = { Text("Battery Buddy needs notification permissions to alert you when your battery is fully charged.") },
            confirmButton = {
                TextButton(onClick = {
                    showPermissionDialog = false
                    activity?.let {
                        viewModel.checkPermissions(it)
                    }
                }) {
                    Text("Allow")
                }
            },
            dismissButton = {
                TextButton(onClick = { showPermissionDialog = false }) {
                    Text("Not Now")
                }
            }
        )
    }

    // Settings redirect dialog
    if (showSettingsDialog) {
        AlertDialog(
            onDismissRequest = { showSettingsDialog = false },
            title = { Text("Notifications Disabled") },
            text = { Text("Notifications are disabled. Please enable them in Settings to receive battery alerts.") },
            confirmButton = {
                TextButton(onClick = {
                    showSettingsDialog = false
                    activity?.let { viewModel.openSettings(it) }
                }) {
                    Text("Open Settings")
                }
            },
            dismissButton = {
                TextButton(onClick = { showSettingsDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Top: Battery gauge
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Spacer(modifier = Modifier.height(48.dp))
            BatteryIndicator(batteryState.level, batteryState.isCharging)
            Spacer(modifier = Modifier.height(16.dp))
            ChargingStatusLabel(batteryState.status)
        }

        // Middle: Monitoring toggle
        MonitoringToggle(isMonitoring) { enabled ->
            if (enabled) {
                viewModel.startMonitoring()
            } else {
                viewModel.stopMonitoring()
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Bottom: App info
        AppInfoFooter()
    }
}
