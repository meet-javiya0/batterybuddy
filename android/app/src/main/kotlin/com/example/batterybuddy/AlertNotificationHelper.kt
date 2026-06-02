package com.example.batterybuddy

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat

/**
 * Manages all notification-related operations for the battery monitoring feature.
 *
 * Creates two notification channels:
 * 1. [CHANNEL_ID] — "Battery Monitoring" (LOW importance, persistent)
 *    Shows the ongoing foreground service notification in the status bar.
 * 2. [ALERT_CHANNEL_ID] — "Battery Alerts" (HIGH importance, full-screen)
 *    Used for the threshold-alert notification that wakes the screen.
 */
class AlertNotificationHelper(private val context: Context) {

    companion object {
        const val CHANNEL_ID = "batterybuddy_foreground"
        const val ALERT_CHANNEL_ID = "batterybuddy_alerts"
        const val ALERT_NOTIFICATION_ID = 1002
    }

    // ── Notification Channels ────────────────────────────────────────────────

    /**
     * Create both notification channels (idempotent — safe to call multiple times).
     * Must be called before posting any notifications on API 26+.
     */
    fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return

        val manager = context.getSystemService(NotificationManager::class.java)

        // Persistent monitoring channel — LOW importance (no sound)
        val monitoringChannel = NotificationChannel(
            CHANNEL_ID,
            "Battery Monitoring",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Shows when BatteryBuddy is monitoring your battery"
            setShowBadge(false)
        }
        manager.createNotificationChannel(monitoringChannel)

        // Alert channel — HIGH importance (needed for full-screen intent to work)
        val alertChannel = NotificationChannel(
            ALERT_CHANNEL_ID,
            "Battery Alerts",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Alerts when charging threshold is reached"
            enableVibration(true)
        }
        manager.createNotificationChannel(alertChannel)
    }

    // ── Persistent Notification (Foreground Service) ─────────────────────────

    /**
     * Build the persistent notification shown while the foreground service is
     * running. This is mandatory for API 26+ foreground services.
     */
    fun buildPersistentNotification(): Notification {
        return NotificationCompat.Builder(context, CHANNEL_ID)
            .setContentTitle("BatteryBuddy")
            .setContentText("Monitoring battery level...")
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }

    // ── Full-Screen Alert Notification ───────────────────────────────────────

    /**
     * Post a high-priority notification that:
     *  - Wakes the screen (via [setFullScreenIntent] with highPriority=true)
     *  - Shows content on the lock screen (VISIBILITY_PUBLIC)
     *  - Auto-cancels when user taps it
     *  - Uses CATEGORY_ALARM for proper system handling
     *
     * The full-screen intent launches [MainActivity] with extras that tell
     * Flutter to navigate to the alert screen.
     */
    fun showFullScreenAlert(batteryPercent: Int) {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("navigate_to", "alert")
            putExtra("thresholdReached", batteryPercent)
        }

        val pendingIntent = PendingIntent.getActivity(
            context, 0, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val alertNotification = NotificationCompat.Builder(context, ALERT_CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_alert)
            .setContentTitle("Threshold Reached!")
            .setContentText("Battery at $batteryPercent% — unplug to protect battery health")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setFullScreenIntent(pendingIntent, true)  // true = high priority, auto-show
            .setAutoCancel(true)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)  // Show on lock screen
            .build()

        val manager = context.getSystemService(NotificationManager::class.java)
        manager.notify(ALERT_NOTIFICATION_ID, alertNotification)
    }

    // ── Dismiss ──────────────────────────────────────────────────────────────

    /** Cancel the alert notification only. */
    fun cancelAlert() {
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.cancel(ALERT_NOTIFICATION_ID)
    }

    /** Cancel all notifications from this helper. */
    fun cancelAll() {
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.cancelAll()
    }
}
