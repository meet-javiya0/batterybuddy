package com.batterybuddy

import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import com.batterybuddy.notification.NotificationHelper
import com.batterybuddy.service.BatteryMonitorService
import com.batterybuddy.service.BootReceiver
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf

@RunWith(RobolectricTestRunner::class)
class BatteryMonitorServiceTest {

    private val controller = Robolectric.buildService(BatteryMonitorService::class.java).create()
    private val service get() = controller.get()
    private val alarms get() = shadowOf(app.getSystemService(AlarmManager::class.java))
    private val repository get() = app.appModule.batteryRepository

    private fun send(action: String?): Int =
        service.onStartCommand(action?.let { Intent(it) }, 0, 1)

    @After
    fun tearDown() {
        controller.destroy()
    }

    @Test
    fun `start monitors in the foreground and alerts at the threshold`() {
        repository.isMonitoringEnabled = true
        assertEquals(Service.START_STICKY, send(BatteryMonitorService.ACTION_START_MONITORING))

        assertTrue(BatteryMonitorService.isRunning)
        assertEquals(
            NotificationHelper.NOTIFICATION_ID_MONITORING,
            shadowOf(service).lastForegroundNotificationId
        )
        waitUntil("the alert is posted") {
            app.sendBroadcast(batteryIntent(80, true))
            isAlertPosted()
        }
    }

    @Test
    fun `lowering the level below the current charge alerts at once`() {
        repository.isMonitoringEnabled = true
        send(BatteryMonitorService.ACTION_START_MONITORING)
        val seen = { shadowOf(app.getSystemService(NotificationManager::class.java))
            .getNotification(NotificationHelper.NOTIFICATION_ID_MONITORING)
            ?.extras?.getCharSequence(Notification.EXTRA_TEXT)?.toString() }
        waitUntil("the level is read") {
            app.sendBroadcast(batteryIntent(70, true))
            seen() == "Battery 70%, alert at 80%"
        }
        assertFalse(isAlertPosted())

        repository.setAlertThreshold(65)
        waitUntil("the alert is posted") { isAlertPosted() }
    }

    @Test
    fun `stop in the notification silences the alarm but keeps monitoring`() {
        repository.isMonitoringEnabled = true
        send(BatteryMonitorService.ACTION_START_MONITORING)
        app.appModule.chargeAlertController.onBatteryUpdate(battery(80, true))
        assertTrue(isRinging())

        assertEquals(Service.START_STICKY, send(BatteryMonitorService.ACTION_STOP_ALERT))
        assertFalse(isRinging())
        assertFalse(isAlertPosted())
        assertTrue(BatteryMonitorService.isRunning)

        app.appModule.chargeAlertController.onBatteryUpdate(battery(81, true))
        assertFalse(isRinging())
    }

    @Test
    fun `each heartbeat schedules the next one`() {
        repository.isMonitoringEnabled = true
        send(BatteryMonitorService.ACTION_START_MONITORING)
        assertEquals(1, alarms.scheduledAlarms.size)

        val pending = shadowOf(alarms.scheduledAlarms.single().operation!!)
        assertTrue(pending.isForegroundService)
        app.getSystemService(AlarmManager::class.java)
            .cancel(alarms.scheduledAlarms.single().operation!!) // as if it fired
        assertEquals(0, alarms.scheduledAlarms.size)

        send(BatteryMonitorService.ACTION_ALARM_HEARTBEAT)
        assertEquals(1, alarms.scheduledAlarms.size)
    }

    @Test
    fun `a system restart keeps the user's choice to stop alerts`() {
        repository.isMonitoringEnabled = true
        repository.cancelAlertSession()
        send(null)

        app.appModule.chargeAlertController.onBatteryUpdate(battery(85, true))
        assertFalse(isAlertPosted())
    }

    @Test
    fun `stop removes everything`() {
        repository.isMonitoringEnabled = true
        send(BatteryMonitorService.ACTION_START_MONITORING)
        assertEquals(Service.START_NOT_STICKY, send(BatteryMonitorService.ACTION_STOP_MONITORING))

        assertFalse(BatteryMonitorService.isRunning)
        assertEquals(0, alarms.scheduledAlarms.size)
        assertTrue(shadowOf(service).isStoppedBySelf)
        assertTrue(shadowOf(service).isForegroundStopped)
    }

    @Test
    fun `a stray restart does not monitor when turned off`() {
        assertEquals(Service.START_NOT_STICKY, send(null))
        assertFalse(BatteryMonitorService.isRunning)
    }

    @Test
    fun `boot resumes monitoring only if it was on`() {
        val boot = Intent(Intent.ACTION_BOOT_COMPLETED)

        setBattery(50, plugged = true)
        BootReceiver().onReceive(app, boot)
        assertNull(shadowOf(app).nextStartedService)

        repository.isMonitoringEnabled = true
        BootReceiver().onReceive(app, boot)
        assertNotNull(shadowOf(app).nextStartedService)
    }
}
