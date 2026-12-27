package com.batterybuddy.ui.home.components

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.batterybuddy.R

@Composable
fun MonitoringToggle(isEnabled: Boolean, onToggle: (Boolean) -> Unit) {
    // The whole row is the control, so screen readers announce the label with the switch.
    Row(
        modifier = Modifier
            .toggleable(value = isEnabled, role = Role.Switch, onValueChange = onToggle)
            .padding(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = stringResource(
                if (isEnabled) R.string.monitoring_enabled else R.string.monitoring_disabled
            ),
            style = MaterialTheme.typography.bodyLarge
        )
        Spacer(modifier = Modifier.width(16.dp))
        Switch(
            checked = isEnabled,
            onCheckedChange = null,
            colors = SwitchDefaults.colors(
                checkedTrackColor = Color(0xFF4CAF50),
                checkedThumbColor = Color.White
            )
        )
    }
}
