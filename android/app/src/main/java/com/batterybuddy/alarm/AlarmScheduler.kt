package com.batterybuddy.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.SystemClock
import com.batterybuddy.service.BatteryMonitorService

/**
 * Brings the monitoring service back if the system killed it. Alarms fire once, so the service
 * schedules the next one each time it is started.
 */
class AlarmScheduler(private val context: Context) {

    private val alarmManager = context.getSystemService(AlarmManager::class.java)

    fun scheduleHeartbeat() = schedule(HEARTBEAT_INTERVAL_MS, heartbeatIntent())

    /** Starts monitoring almost at once, for when a direct start is refused in the background. */
    fun scheduleStart() = schedule(START_DELAY_MS, startIntent())

    fun cancelHeartbeat() = alarmManager.cancel(heartbeatIntent())

    fun cancelAll() {
        cancelHeartbeat()
        alarmManager.cancel(startIntent())
    }

    fun canScheduleExactAlarms(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager.canScheduleExactAlarms()

    private fun schedule(intervalMs: Long, intent: PendingIntent) {
        val triggerAt = SystemClock.elapsedRealtime() + intervalMs
        val type = AlarmManager.ELAPSED_REALTIME_WAKEUP
        if (canScheduleExactAlarms()) {
            alarmManager.setExactAndAllowWhileIdle(type, triggerAt, intent)
        } else {
            // On Android 12+ an inexact alarm may not be allowed to start the service from the
            // background. START_STICKY and BootReceiver still apply in that case.
            alarmManager.setAndAllowWhileIdle(type, triggerAt, intent)
        }
    }

    // getForegroundService, because a plain service start is refused while in the background.
    private fun serviceIntent(action: String): PendingIntent = PendingIntent.getForegroundService(
        context,
        REQUEST_CODE_ALARM,
        Intent(context, BatteryMonitorService::class.java).setAction(action),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    private fun heartbeatIntent() = serviceIntent(BatteryMonitorService.ACTION_ALARM_HEARTBEAT)

    private fun startIntent() = serviceIntent(BatteryMonitorService.ACTION_START_MONITORING)

    private companion object {
        const val REQUEST_CODE_ALARM = 1001
        const val HEARTBEAT_INTERVAL_MS = 15 * 60 * 1000L
        const val START_DELAY_MS = 1000L
    }
}
