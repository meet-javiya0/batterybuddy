package com.batterybuddy.service

import android.app.Notification
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.IBinder
import com.batterybuddy.data.model.BatteryState
import com.batterybuddy.data.repository.BatteryRepository
import com.batterybuddy.di.AppModule
import com.batterybuddy.notification.AlertManager
import com.batterybuddy.notification.NotificationHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class BatteryMonitorService : Service() {

    private val appModule: AppModule by lazy { AppModule.getInstance(this) }
    private val batteryRepository: BatteryRepository by lazy { appModule.provideBatteryRepository() }
    private val notificationHelper: NotificationHelper by lazy { appModule.provideNotificationHelper() }
    private val alertManager: AlertManager by lazy { appModule.provideAlertManager() }

    private val serviceScope = CoroutineScope(Dispatchers.Default + Job())
    private var monitoringJob: Job? = null
    private var batteryReceiver: BatteryReceiver? = null

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START_MONITORING -> startMonitoring()
            ACTION_STOP_MONITORING -> stopMonitoring()
            ACTION_ALARM_HEARTBEAT -> restartMonitoring()
            else -> startMonitoring() // Default: start (for START_STICKY restart)
        }
        return START_STICKY
    }

    override fun onDestroy() {
        stopMonitoring()
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun startMonitoring() {
        // Start as foreground service with initial notification
        val currentState = batteryRepository.getCurrentBatteryState()
        val notification = notificationHelper.buildMonitoringNotification(currentState)
        startForeground(NotificationHelper.NOTIFICATION_ID_MONITORING, notification)

        // Register battery receiver
        batteryReceiver = BatteryReceiver(
            onBatteryChanged = { state -> handleBatteryUpdate(state) },
            onPowerConnected = {
                serviceScope.launch { batteryRepository.setChargingStatus(true) }
            },
            onPowerDisconnected = {
                serviceScope.launch {
                    batteryRepository.setChargingStatus(false)
                    batteryRepository.resetAlertSession()
                    alertManager.cancelSession()
                }
            }
        )
        batteryReceiver?.register(this)

        // Also register the data source receiver for flow updates
        batteryRepository.registerBatteryReceiver()

        // Collect battery state flow
        monitoringJob = serviceScope.launch {
            batteryRepository.batteryState
                .collect { state ->
                    handleBatteryUpdate(state)
                }
        }

        // Schedule alarm heartbeat
        appModule.provideAlarmScheduler().scheduleHeartbeat()
    }

    private fun stopMonitoring() {
        monitoringJob?.cancel()
        monitoringJob = null
        batteryReceiver?.unregister(this)
        batteryReceiver = null
        batteryRepository.unregisterBatteryReceiver()
        alertManager.dismissAlert()
        appModule.provideAlarmScheduler().cancelHeartbeat()
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun restartMonitoring() {
        // Called when AlarmManager heartbeat fires and service was killed
        // Re-register receivers and continue monitoring
        if (monitoringJob?.isActive != true) {
            startMonitoring()
        }
    }

    private fun handleBatteryUpdate(state: BatteryState) {
        updateOngoingNotification(state)
        checkThresholdAndAlert(state)
    }

    private fun checkThresholdAndAlert(state: BatteryState) {
        if (state.isCharging && state.level >= ALERT_THRESHOLD) {
            serviceScope.launch {
                val alertShown = batteryRepository.isAlertShownThisSession()
                val alertCancelled = appModule.providePreferenceManager().alertCancelledForSession
                if (!alertShown && !alertCancelled) {
                    alertManager.triggerAlert(state)
                    batteryRepository.markAlertShown()
                }
            }
        } else if (!state.isCharging || state.level < ALERT_THRESHOLD) {
            // Reset alert session when battery drops below threshold or disconnected
            serviceScope.launch {
                batteryRepository.resetAlertSession()
            }
        }
    }

    private fun updateOngoingNotification(state: BatteryState) {
        val notification = notificationHelper.buildMonitoringNotification(state)
        try {
            startForeground(NotificationHelper.NOTIFICATION_ID_MONITORING, notification)
        } catch (_: Exception) {
            // Service may not be in foreground state
        }
    }

    private fun createNotificationChannel() {
        appModule.createNotificationChannels()
    }

    companion object {
        const val ACTION_START_MONITORING = "com.batterybuddy.action.START_MONITORING"
        const val ACTION_STOP_MONITORING = "com.batterybuddy.action.STOP_MONITORING"
        const val ACTION_ALARM_HEARTBEAT = "com.batterybuddy.action.ALARM_HEARTBEAT"
        private const val ALERT_THRESHOLD = 80

        fun start(context: Context) {
            val intent = Intent(context, BatteryMonitorService::class.java).apply {
                action = ACTION_START_MONITORING
            }
            context.startForegroundService(intent)
        }

        fun stop(context: Context) {
            val intent = Intent(context, BatteryMonitorService::class.java).apply {
                action = ACTION_STOP_MONITORING
            }
            context.startService(intent)
        }
    }
}
