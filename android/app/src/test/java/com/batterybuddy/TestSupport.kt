package com.batterybuddy

import android.app.NotificationManager
import android.app.job.JobScheduler
import android.content.Intent
import android.os.BatteryManager
import android.os.Looper
import android.os.Vibrator
import androidx.test.core.app.ApplicationProvider
import com.batterybuddy.data.model.BatteryState
import com.batterybuddy.notification.NotificationHelper
import com.batterybuddy.service.ChargingJobService
import com.batterybuddy.util.toBatteryState
import org.robolectric.Shadows.shadowOf

val app: BatteryBuddyApp get() = ApplicationProvider.getApplicationContext()

fun batteryIntent(
    level: Int,
    plugged: Boolean,
    status: Int = if (plugged) {
        BatteryManager.BATTERY_STATUS_CHARGING
    } else {
        BatteryManager.BATTERY_STATUS_DISCHARGING
    },
    scale: Int = 100
): Intent = Intent(Intent.ACTION_BATTERY_CHANGED)
    .putExtra(BatteryManager.EXTRA_LEVEL, level)
    .putExtra(BatteryManager.EXTRA_SCALE, scale)
    .putExtra(BatteryManager.EXTRA_STATUS, status)
    .putExtra(BatteryManager.EXTRA_PLUGGED, if (plugged) BatteryManager.BATTERY_PLUGGED_AC else 0)

fun battery(level: Int, plugged: Boolean): BatteryState =
    batteryIntent(level, plugged).toBatteryState()

/** Sets the state that anything asking for the current battery level sees. */
@Suppress("DEPRECATION")
fun setBattery(level: Int, plugged: Boolean) = app.sendStickyBroadcast(batteryIntent(level, plugged))

fun isWaitingForCharger(): Boolean =
    app.getSystemService(JobScheduler::class.java).getPendingJob(ChargingJobService.JOB_ID) != null

fun isAlertPosted(): Boolean =
    shadowOf(app.getSystemService(NotificationManager::class.java))
        .getNotification(NotificationHelper.NOTIFICATION_ID_ALERT) != null

/** The vibration repeats for as long as the alarm rings, so it stands in for the sound. */
fun isRinging(): Boolean = shadowOf(app.getSystemService(Vibrator::class.java)).isVibrating

/** Polls while running main-thread work, for results that also cross a background dispatcher. */
fun waitUntil(what: String, condition: () -> Boolean) {
    val deadline = System.nanoTime() + 5_000_000_000
    while (true) {
        shadowOf(Looper.getMainLooper()).idle()
        if (condition()) return
        check(System.nanoTime() < deadline) { "Timed out waiting until $what" }
        Thread.sleep(10)
    }
}
