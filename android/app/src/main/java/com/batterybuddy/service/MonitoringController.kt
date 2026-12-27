package com.batterybuddy.service

import android.content.Context
import android.util.Log
import com.batterybuddy.alarm.AlarmScheduler
import com.batterybuddy.data.repository.BatteryRepository
import com.batterybuddy.permission.PermissionManager

/**
 * Runs the monitoring service only while the charger is connected, and [ChargingJobService] waits
 * for the charger in between.
 *
 * Android 12+ may forbid starting the service from the background. If so, it is left running all
 * the time, because once stopped it could not come back when the charger is connected.
 */
class MonitoringController(
    private val context: Context,
    private val batteryRepository: BatteryRepository,
    private val permissionManager: PermissionManager,
    private val alarmScheduler: AlarmScheduler
) {

    fun setEnabled(enabled: Boolean) {
        // Saved first: the service reads it when it starts.
        batteryRepository.isMonitoringEnabled = enabled
        if (enabled) {
            refresh()
        } else {
            ChargingJobService.cancel(context)
            alarmScheduler.cancelAll()
            if (BatteryMonitorService.isRunning) BatteryMonitorService.stop(context)
        }
    }

    /** Whether the service can stop now and be started again by the charger. */
    fun shouldWaitForCharger(isPluggedIn: Boolean): Boolean =
        !isPluggedIn && permissionManager.canStartFromBackground()

    /** Brings the service in line with the user's choice and the charger. */
    fun refresh() {
        if (!batteryRepository.isMonitoringEnabled) return
        val isPluggedIn = batteryRepository.getCurrentBatteryState().isPluggedIn
        val shouldWait = shouldWaitForCharger(isPluggedIn)
        when {
            BatteryMonitorService.isRunning ->
                // Waiting may have just been allowed; the service then stops itself
                if (shouldWait) BatteryMonitorService.resume(context)
            shouldWait -> ChargingJobService.schedule(context)
            else -> startSession()
        }
    }

    /** Starts monitoring a new charging session, from the foreground or the background. */
    fun startSession() {
        try {
            BatteryMonitorService.start(context)
        } catch (e: IllegalStateException) {
            // ForegroundServiceStartNotAllowedException; an exact alarm is allowed to start it
            Log.i("MonitoringController", "Starting through an alarm instead", e)
            alarmScheduler.scheduleStart()
        }
    }
}
