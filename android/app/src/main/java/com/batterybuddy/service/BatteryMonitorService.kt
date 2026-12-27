package com.batterybuddy.service

import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.util.Log
import androidx.core.app.ServiceCompat
import com.batterybuddy.di.AppModule
import com.batterybuddy.notification.NotificationHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

class BatteryMonitorService : Service() {

    private val appModule by lazy { AppModule.getInstance(this) }

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var monitoringJob: Job? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP_MONITORING) {
            stopMonitoring()
            return START_NOT_STICKY
        }

        if (intent?.action == ACTION_STOP_ALERT) {
            appModule.batteryRepository.cancelAlertSession()
            appModule.alertManager.dismissAlert()
            if (monitoringJob?.isActive == true) return START_STICKY
            stopSelf() // Started only by a notification that outlived the process
            return START_NOT_STICKY
        }

        // Every startForegroundService() call must be answered with startForeground(), even if
        // monitoring is already running.
        if (!enterForeground()) {
            stopSelf()
            return START_NOT_STICKY
        }

        if (!appModule.batteryRepository.isMonitoringEnabled) {
            stopMonitoring()
            return START_NOT_STICKY
        }

        // A null intent is a START_STICKY restart. That and the heartbeat resume the current
        // charging session; only an explicit start begins a new one.
        if (intent?.action == ACTION_START_MONITORING) {
            appModule.batteryRepository.resetAlertSession()
        }

        startMonitoring()
        return START_STICKY
    }

    override fun onDestroy() {
        // The heartbeat alarm stays scheduled: if this was not a user stop, it restarts us.
        serviceScope.cancel()
        isRunning = false
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun enterForeground(): Boolean {
        val repository = appModule.batteryRepository
        val notification = appModule.notificationHelper.buildMonitoringNotification(
            repository.getCurrentBatteryState(),
            repository.alertThreshold.value
        )
        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
        } else {
            0
        }
        return try {
            ServiceCompat.startForeground(
                this,
                NotificationHelper.NOTIFICATION_ID_MONITORING,
                notification,
                type
            )
            true
        } catch (e: IllegalStateException) {
            // ForegroundServiceStartNotAllowedException: restarted while in the background
            Log.w(TAG, "Could not enter the foreground", e)
            false
        }
    }

    private fun startMonitoring() {
        isRunning = true
        appModule.alarmScheduler.scheduleHeartbeat()

        // Replaced even if active, so the current state is checked again
        monitoringJob?.cancel()
        monitoringJob = serviceScope.launch {
            val repository = appModule.batteryRepository
            // Also runs when the user changes the level, so a new setting applies at once
            combine(repository.batteryState, repository.alertThreshold, ::Pair)
                .collect { (state, threshold) ->
                    appModule.notificationHelper.updateMonitoringNotification(state, threshold)
                    appModule.chargeAlertController.onBatteryUpdate(state)
                    if (appModule.monitoringController.shouldWaitForCharger(state.isPluggedIn)) {
                        ChargingJobService.schedule(this@BatteryMonitorService)
                        stopMonitoring()
                    }
                }
        }
    }

    private fun stopMonitoring() {
        monitoringJob?.cancel()
        monitoringJob = null
        isRunning = false
        appModule.alertManager.dismissAlert()
        appModule.alarmScheduler.cancelHeartbeat()
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    companion object {
        private const val TAG = "BatteryMonitorService"

        const val ACTION_START_MONITORING = "com.batterybuddy.action.START_MONITORING"
        const val ACTION_STOP_MONITORING = "com.batterybuddy.action.STOP_MONITORING"
        const val ACTION_STOP_ALERT = "com.batterybuddy.action.STOP_ALERT"
        const val ACTION_RESUME = "com.batterybuddy.action.RESUME"
        const val ACTION_ALARM_HEARTBEAT = "com.batterybuddy.action.ALARM_HEARTBEAT"

        /** Whether the service is monitoring in this process. */
        @Volatile
        var isRunning = false
            private set

        fun start(context: Context) {
            context.startForegroundService(
                Intent(context, BatteryMonitorService::class.java)
                    .setAction(ACTION_START_MONITORING)
            )
        }

        /** Re-checks the current state without starting a new charging session. */
        fun resume(context: Context) {
            context.startService(
                Intent(context, BatteryMonitorService::class.java).setAction(ACTION_RESUME)
            )
        }

        fun stop(context: Context) {
            context.startService(
                Intent(context, BatteryMonitorService::class.java)
                    .setAction(ACTION_STOP_MONITORING)
            )
        }
    }
}
