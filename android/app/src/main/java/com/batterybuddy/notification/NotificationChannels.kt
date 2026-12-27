package com.batterybuddy.notification

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import com.batterybuddy.R

object NotificationChannels {
    const val MONITORING_CHANNEL_ID = "battery_monitoring"
    const val ALERT_CHANNEL_ID = "battery_alarm"

    // Had its own sound. A channel's sound cannot be changed once created, hence the new ID.
    private const val OLD_ALERT_CHANNEL_ID = "battery_alert"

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
                description = context.getString(R.string.alert_channel_description)
                // AlarmPlayer rings and vibrates; a channel sound would play over it
                setSound(null, null)
                enableVibration(false)
                setShowBadge(true)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            }
        )
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannels(channels)
        manager.deleteNotificationChannel(OLD_ALERT_CHANNEL_ID)
    }
}
