package com.batterybuddy.ui.home.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.batterybuddy.R
import com.batterybuddy.data.model.AlertThreshold
import kotlin.math.roundToInt

@Composable
fun ThresholdSlider(threshold: Int, onThresholdChange: (Int) -> Unit) {
    // Saved only on release, so dragging past the current level does not set off the alert
    var position by remember(threshold) { mutableFloatStateOf(threshold.toFloat()) }
    val label = stringResource(R.string.alert_threshold_label)

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(label, style = MaterialTheme.typography.bodyLarge)
            Text(
                text = stringResource(R.string.percentage, position.roundToInt()),
                style = MaterialTheme.typography.titleLarge
            )
        }
        Slider(
            value = position,
            onValueChange = { position = it },
            onValueChangeFinished = { onThresholdChange(position.roundToInt()) },
            valueRange = AlertThreshold.MIN.toFloat()..AlertThreshold.MAX.toFloat(),
            modifier = Modifier.semantics { contentDescription = label }
        )
    }
}
