package com.batterybuddy.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.batterybuddy.R
import com.batterybuddy.data.model.BatteryState
import com.batterybuddy.ui.home.components.AppInfoFooter
import com.batterybuddy.ui.home.components.BatteryIndicator
import com.batterybuddy.ui.home.components.ChargingStatusLabel
import com.batterybuddy.ui.home.components.MonitoringToggle
import com.batterybuddy.ui.home.components.PermissionCard
import com.batterybuddy.ui.home.components.ThresholdSlider

@Composable
fun HomeScreen(
    batteryState: BatteryState,
    isMonitoring: Boolean,
    alertThreshold: Int,
    missingPermission: MissingPermission?,
    onMonitoringChange: (Boolean) -> Unit,
    onThresholdChange: (Int) -> Unit,
    onRequestPermission: (MissingPermission) -> Unit
) {
    Scaffold { insets ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(insets)
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(32.dp, Alignment.CenterVertically)
        ) {
            BatteryIndicator(batteryState.level, batteryState.isCharging)
            ChargingStatusLabel(batteryState.status)
            MonitoringToggle(isMonitoring, onMonitoringChange)
            if (isMonitoring && !batteryState.isPluggedIn) {
                Text(
                    text = stringResource(R.string.waiting_for_charger),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            ThresholdSlider(alertThreshold, onThresholdChange)
            if (missingPermission != null) {
                PermissionCard(missingPermission) { onRequestPermission(missingPermission) }
            }
            AppInfoFooter()
        }
    }
}
