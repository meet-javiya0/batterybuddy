package com.batterybuddy.notification

import android.app.Notification
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.batterybuddy.MainActivity
import com.batterybuddy.R
import com.batterybuddy.data.model.BatteryState
import com.batterybuddy.service.BatteryMonitorService
import com.batterybuddy.ui.alert.AlertActivity

class NotificationHelper(private val context: Context) {

    private val notificationManager = NotificationManagerCompat.from(context)

    fun buildMonitoringNotification(batteryState: BatteryState, threshold: Int): Notification {
        val intent = Intent(context, MainActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(
            context,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(context, NotificationChannels.MONITORING_CHANNEL_ID)
            .setContentTitle(context.getString(R.string.monitoring_notification_title))
            .setContentText(
                context.getString(R.string.monitoring_notification_text, batteryState.level, threshold)
            )
            .setSmallIcon(android.R.drawable.ic_lock_idle_charging)
            .setOngoing(true)
            .setSilent(true)
            .setContentIntent(pendingIntent)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .build()
    }

    private fun buildAlertNotification(batteryState: BatteryState): Notification {
        val alertIntent = Intent(context, AlertActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_BATTERY_LEVEL, batteryState.level)
        }

        val alertPendingIntent = PendingIntent.getActivity(
            context,
            REQUEST_CODE_ALERT,
            alertIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopPendingIntent = PendingIntent.getService(
            context,
            REQUEST_CODE_STOP_ALERT,
            Intent(context, BatteryMonitorService::class.java)
                .setAction(BatteryMonitorService.ACTION_STOP_ALERT),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(context, NotificationChannels.ALERT_CHANNEL_ID)
            .setContentTitle(context.getString(R.string.alert_notification_title, batteryState.level))
            .setContentText(context.getString(R.string.alert_notification_text))
            .setSmallIcon(android.R.drawable.ic_lock_idle_charging)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setOngoing(true)
            .setDeleteIntent(stopPendingIntent) // Android 14+ lets ongoing notifications be swiped
            .addAction(0, context.getString(R.string.stop_alarm), stopPendingIntent)
            .setFullScreenIntent(alertPendingIntent, true)
            .setContentIntent(alertPendingIntent)
            .build()
    }

    fun updateMonitoringNotification(batteryState: BatteryState, threshold: Int) {
        post(NOTIFICATION_ID_MONITORING, buildMonitoringNotification(batteryState, threshold))
    }

    /** Returns false if notifications are turned off, in which case nothing was shown. */
    fun showAlertNotification(batteryState: BatteryState): Boolean =
        post(NOTIFICATION_ID_ALERT, buildAlertNotification(batteryState))

    fun cancelAlertNotification() {
        notificationManager.cancel(NOTIFICATION_ID_ALERT)
    }

    private fun post(id: Int, notification: Notification): Boolean {
        if (!notificationManager.areNotificationsEnabled()) return false
        return try {
            notificationManager.notify(id, notification)
            true
        } catch (_: SecurityException) {
            false // Permission revoked between the check and the call
        }
    }

    companion object {
        const val NOTIFICATION_ID_MONITORING = 1
        const val NOTIFICATION_ID_ALERT = 2
        private const val REQUEST_CODE_ALERT = 200
        private const val REQUEST_CODE_STOP_ALERT = 201
        const val EXTRA_BATTERY_LEVEL = "extra_battery_level"
    }
}
