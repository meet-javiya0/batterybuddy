package com.batterybuddy.notification

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import com.batterybuddy.R

object NotificationChannels {
    const val MONITORING_CHANNEL_ID = "battery_monitoring"
    const val ALERT_CHANNEL_ID = "battery_alert"

    fun createChannels(context: Context) {
        val channels = listOf(
            NotificationChannel(
                MONITORING_CHANNEL_ID,
                context.getString(R.string.monitoring_channel_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = context.getString(R.string.monitoring_channel_description)
                setShowBadge(false)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            },
            NotificationChannel(
                ALERT_CHANNEL_ID,
                context.getString(R.string.alert_channel_name),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = context.getString(
                    R.string.alert_channel_description,
                    ChargeAlertController.THRESHOLD_PERCENT
                )
                enableVibration(true)
                setShowBadge(true)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            }
        )
        context.getSystemService(NotificationManager::class.java).createNotificationChannels(channels)
    }
}
