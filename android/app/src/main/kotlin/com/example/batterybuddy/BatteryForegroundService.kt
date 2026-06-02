package com.example.batterybuddy

import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import androidx.core.app.NotificationCompat

/**
 * Android foreground service that monitors battery level even when the app
 * is backgrounded or swiped away.
 *
 * Lifecycle:
 *  - Created by [MainActivity] via MethodChannel
 *  - Runs foreground with persistent notification (required for API 26+)
 *  - Polls battery level every 15s via Handler
 *  - Fires full-screen notification intent when threshold reached
 *  - Starts/stops on power connect/disconnect
 *  - Uses START_STICKY to auto-restart if OS kills it
 */
class BatteryForegroundService : Service() {

    companion object {
        const val ACTION_STOP = "com.batterybuddy.action.STOP"
        const val ACTION_DISMISS_ALERT = "com.batterybuddy.action.DISMISS_ALERT"
        const val NOTIFICATION_ID = 1001
    }

    // ── State ────────────────────────────────────────────────────────────────
    private var isCharging = false
    private var alertFiredThisSession = false
    private var currentBatteryPercent = 0

    // ── Components ───────────────────────────────────────────────────────────
    private lateinit var notificationHelper: AlertNotificationHelper
    private var pollHandler: Handler? = null
    private var powerReceiver: BroadcastReceiver? = null

    // SharedPreferences shared with Flutter side
    private val prefs by lazy {
        getSharedPreferences("batterybuddy_prefs", MODE_PRIVATE)
    }

    // ── Lifecycle ────────────────────────────────────────────────────────────

    override fun onCreate() {
        super.onCreate()
        notificationHelper = AlertNotificationHelper(this)
        notificationHelper.createNotificationChannels()
        registerPowerReceiver()
        pollHandler = Handler(Looper.getMainLooper())
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopSelf()
            }
            ACTION_DISMISS_ALERT -> {
                dismissAlert()
            }
            else -> {
                // Start as foreground service with persistent notification
                val notification = notificationHelper.buildPersistentNotification()
                startForeground(NOTIFICATION_ID, notification)
                startPolling()
            }
        }
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        // Unregister power receiver
        try {
            powerReceiver?.let { unregisterReceiver(it) }
        } catch (_: Exception) {}

        // Stop polling
        pollHandler?.removeCallbacksAndMessages(null)

        // Cancel all notifications
        notificationHelper.cancelAll()

        super.onDestroy()
    }

    // ── Polling ──────────────────────────────────────────────────────────────

    private fun startPolling() {
        pollHandler?.post(object : Runnable {
            override fun run() {
                checkBattery()
                pollHandler?.postDelayed(this, 15000L)
            }
        })
    }

    private fun checkBattery() {
        val batteryStatus = registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            ?: return

        val level = batteryStatus.getIntExtra(BatteryManager.EXTRA_LEVEL, 0)
        val scale = batteryStatus.getIntExtra(BatteryManager.EXTRA_SCALE, 100)
        val percent = level * 100 / scale

        val plugged = batteryStatus.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0)
        val charging = plugged != 0

        currentBatteryPercent = percent
        isCharging = charging

        // Read threshold from SharedPreferences (set by Flutter settings)
        val threshold = prefs.getInt("alertThreshold", 80)

        // Fire alert if threshold reached, charging, and not already fired this session
        if (charging && percent >= threshold && !alertFiredThisSession) {
            fireAlert()
        }

        // Reset session state when unplugged
        if (!charging && alertFiredThisSession) {
            alertFiredThisSession = false
            saveSessionState(false)
        }
    }

    // ── Alert ────────────────────────────────────────────────────────────────

    private fun fireAlert() {
        alertFiredThisSession = true
        saveSessionState(true)

        // Show full-screen notification intent
        notificationHelper.showFullScreenAlert(currentBatteryPercent)
    }

    private fun dismissAlert() {
        notificationHelper.cancelAlert()
    }

    // ── Session State (persisted in SharedPreferences) ───────────────────────

    private fun saveSessionState(fired: Boolean) {
        prefs.edit().putBoolean("alertFiredThisSession", fired).apply()
    }

    // ── Power Receiver ───────────────────────────────────────────────────────

    private fun registerPowerReceiver() {
        powerReceiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                when (intent.action) {
                    Intent.ACTION_POWER_CONNECTED -> {
                        // Reset alert flag so it can fire again this session
                        alertFiredThisSession = false
                        saveSessionState(false)
                    }
                    Intent.ACTION_POWER_DISCONNECTED -> {
                        // Reset state and stop service (no need to monitor when not charging)
                        alertFiredThisSession = false
                        saveSessionState(false)
                        stopSelf()
                    }
                }
            }
        }

        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_POWER_CONNECTED)
            addAction(Intent.ACTION_POWER_DISCONNECTED)
        }
        registerReceiver(powerReceiver, filter)
    }
}
