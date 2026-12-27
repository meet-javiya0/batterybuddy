package com.batterybuddy.ui.home.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.batterybuddy.R
import com.batterybuddy.data.model.BatteryStatus

@Composable
fun BatteryIndicator(percentage: Int, isCharging: Boolean) {
    val backgroundColor = Color.LightGray.copy(alpha = 0.3f)
    val fillColor = when {
        isCharging -> Color(0xFF4CAF50) // Green when charging
        percentage <= 20 -> Color(0xFFF44336) // Red when low
        percentage <= 50 -> Color(0xFFFF9800) // Orange when medium
        else -> Color(0xFF4CAF50) // Green when good
    }

    val textColor = MaterialTheme.colorScheme.onSurface
    val textMeasurer = rememberTextMeasurer()
    val description = stringResource(R.string.battery_level_description, percentage)

    Canvas(
        modifier = Modifier
            .size(200.dp)
            .semantics { contentDescription = description }
    ) {
        val strokeWidth = 16.dp.toPx()
        val radius = (size.minDimension - strokeWidth) / 2
        val center = Offset(size.width / 2, size.height / 2)

        // Background arc
        drawArc(
            color = backgroundColor,
            startAngle = -90f,
            sweepAngle = 360f,
            useCenter = false,
            topLeft = Offset(center.x - radius, center.y - radius),
            size = Size(radius * 2, radius * 2),
            style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
        )

        // Fill arc
        val sweepAngle = (percentage / 100f) * 360f
        drawArc(
            color = fillColor,
            startAngle = -90f,
            sweepAngle = sweepAngle,
            useCenter = false,
            topLeft = Offset(center.x - radius, center.y - radius),
            size = Size(radius * 2, radius * 2),
            style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
        )

        // Percentage text
        val textResult = textMeasurer.measure(
            text = "$percentage%",
            style = androidx.compose.ui.text.TextStyle(
                fontSize = 42.sp,
                color = textColor
            )
        )
        drawText(
            textLayoutResult = textResult,
            topLeft = Offset(
                center.x - textResult.size.width / 2,
                center.y - textResult.size.height / 2
            )
        )
    }
}
