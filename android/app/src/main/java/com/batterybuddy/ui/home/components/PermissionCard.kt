package com.batterybuddy.ui.home.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.batterybuddy.R
import com.batterybuddy.ui.home.MissingPermission

@Composable
fun PermissionCard(missing: MissingPermission, onAllow: () -> Unit) {
    val (title, message) = when (missing) {
        MissingPermission.NOTIFICATIONS ->
            R.string.permission_notifications_title to R.string.permission_notifications_message
        MissingPermission.FULL_SCREEN_ALERT ->
            R.string.permission_full_screen_title to R.string.permission_full_screen_message
        MissingPermission.START_ON_CHARGE ->
            R.string.permission_start_on_charge_title to R.string.permission_start_on_charge_message
    }
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(stringResource(title), style = MaterialTheme.typography.titleMedium)
            Text(stringResource(message), style = MaterialTheme.typography.bodyMedium)
            TextButton(onClick = onAllow, modifier = Modifier.align(Alignment.End)) {
                Text(stringResource(R.string.permission_allow))
            }
        }
    }
}
