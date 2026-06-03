package com.batterybuddy.ui.home.components

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.batterybuddy.R
import com.batterybuddy.data.model.BatteryStatus

@Composable
fun ChargingStatusLabel(status: BatteryStatus) {
    val (text, color) = when (status) {
        BatteryStatus.CHARGING -> stringResource(R.string.charging) to Color(0xFF4CAF50)
        BatteryStatus.FULL -> stringResource(R.string.full) to Color(0xFF4CAF50)
        BatteryStatus.DISCHARGING -> stringResource(R.string.not_charging) to Color(0xFFF44336)
        BatteryStatus.NOT_CHARGING -> stringResource(R.string.not_charging) to Color(0xFFF44336)
        BatteryStatus.UNKNOWN -> stringResource(R.string.unknown) to Color.Gray
    }

    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = text,
            style = MaterialTheme.typography.titleMedium,
            color = color
        )
    }
}
