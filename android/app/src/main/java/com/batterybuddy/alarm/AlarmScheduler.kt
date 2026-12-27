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

    fun scheduleHeartbeat(intervalMs: Long = DEFAULT_INTERVAL_MS) {
        val triggerAt = SystemClock.elapsedRealtime() + intervalMs
        val type = AlarmManager.ELAPSED_REALTIME_WAKEUP
        if (canScheduleExactAlarms()) {
            alarmManager.setExactAndAllowWhileIdle(type, triggerAt, heartbeatIntent())
        } else {
            // On Android 12+ an inexact alarm may not be allowed to start the service from the
            // background. START_STICKY and BootReceiver still apply in that case.
            alarmManager.setAndAllowWhileIdle(type, triggerAt, heartbeatIntent())
        }
    }

    fun cancelHeartbeat() {
        alarmManager.cancel(heartbeatIntent())
    }

    private fun canScheduleExactAlarms(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager.canScheduleExactAlarms()

    // getForegroundService, because a plain service start is refused while in the background.
    private fun heartbeatIntent(): PendingIntent = PendingIntent.getForegroundService(
        context,
        REQUEST_CODE_ALARM,
        Intent(context, BatteryMonitorService::class.java)
            .setAction(BatteryMonitorService.ACTION_ALARM_HEARTBEAT),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    companion object {
        private const val REQUEST_CODE_ALARM = 1001
        private const val DEFAULT_INTERVAL_MS = 15 * 60 * 1000L
    }
}
