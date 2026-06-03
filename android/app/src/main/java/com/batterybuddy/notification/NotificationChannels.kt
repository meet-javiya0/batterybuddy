package com.batterybuddy.notification

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context

object NotificationChannels {
    const val MONITORING_CHANNEL_ID = "battery_monitoring"
    const val ALERT_CHANNEL_ID = "battery_alert"
    const val MONITORING_CHANNEL_NAME = "Battery Monitoring"
    const val ALERT_CHANNEL_NAME = "Battery Alerts"

    fun createChannels(context: Context) {
        val channels = listOf(
            NotificationChannel(
                MONITORING_CHANNEL_ID,
                MONITORING_CHANNEL_NAME,
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Shows current battery percentage while monitoring is active"
                setShowBadge(false)
                lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
            },
            NotificationChannel(
                ALERT_CHANNEL_ID,
                ALERT_CHANNEL_NAME,
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Alerts when battery reaches 80% while charging"
                enableVibration(true)
                setShowBadge(true)
                lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
            }
        )
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannels(channels)
    }
}
