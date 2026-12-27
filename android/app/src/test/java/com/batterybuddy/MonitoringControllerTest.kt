package com.batterybuddy

import android.app.AlarmManager
import android.app.job.JobParameters
import android.content.Intent
import com.batterybuddy.service.BatteryMonitorService
import com.batterybuddy.service.BootReceiver
import com.batterybuddy.service.ChargingJobService
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.android.controller.ServiceController
import org.robolectric.shadows.ShadowAlarmManager
import org.robolectric.util.ReflectionHelpers

@RunWith(RobolectricTestRunner::class)
class MonitoringControllerTest {

    private val monitoring get() = app.appModule.monitoringController
    private var service: ServiceController<BatteryMonitorService>? = null

    @Before
    fun setUp() = ShadowAlarmManager.setCanScheduleExactAlarms(true)

    @After
    fun tearDown() {
        service?.destroy()
        ShadowAlarmManager.setCanScheduleExactAlarms(true)
    }

    private fun startedAction(): String? = shadowOf(app).nextStartedService?.action

    /** Runs the service as Android would after a start request. */
    private fun runService() {
        service = Robolectric.buildService(
            BatteryMonitorService::class.java,
            Intent(BatteryMonitorService.ACTION_START_MONITORING)
        ).create().startCommand(0, 1)
    }

    @Test
    fun `turning on while unplugged only waits for the charger`() {
        setBattery(50, plugged = false)
        monitoring.setEnabled(true)

        assertNull(startedAction())
        assertTrue(isWaitingForCharger())
    }

    @Test
    fun `the charging job starts monitoring`() {
        setBattery(50, plugged = false)
        monitoring.setEnabled(true)
        setBattery(50, plugged = true)
        val job = Robolectric.buildService(ChargingJobService::class.java).create().get()

        val params = ReflectionHelpers.newInstance(JobParameters::class.java)
        assertTrue(job.onStartJob(params))
        assertEquals(BatteryMonitorService.ACTION_START_MONITORING, startedAction())
    }

    @Test
    fun `unplugging stops the service and waits for the next charge`() {
        setBattery(85, plugged = true)
        monitoring.setEnabled(true)
        runService()
        waitUntil("the alarm rings") { isRinging() }

        setBattery(85, plugged = false)
        waitUntil("the service stops") { !BatteryMonitorService.isRunning }

        assertFalse(isRinging())
        assertTrue(shadowOf(service!!.get()).isForegroundStopped)
        assertTrue(shadowOf(service!!.get()).isStoppedBySelf)
        assertTrue(isWaitingForCharger())
        assertEquals(0, shadowOf(app.getSystemService(AlarmManager::class.java)).scheduledAlarms.size)
        assertTrue(app.appModule.batteryRepository.isMonitoringEnabled)
    }

    @Test
    fun `keeps running if Android would not let the charger start it`() {
        ShadowAlarmManager.setCanScheduleExactAlarms(false)
        setBattery(50, plugged = false)
        monitoring.setEnabled(true)
        assertEquals(BatteryMonitorService.ACTION_START_MONITORING, startedAction())

        runService()
        waitUntil("the state is read") { true }
        assertTrue(BatteryMonitorService.isRunning)

        // The user then allows it and returns to the app
        ShadowAlarmManager.setCanScheduleExactAlarms(true)
        monitoring.refresh()
        assertEquals(BatteryMonitorService.ACTION_RESUME, startedAction())
    }

    @Test
    fun `turning off cancels the wait`() {
        setBattery(50, plugged = false)
        monitoring.setEnabled(true)
        monitoring.setEnabled(false)

        assertFalse(isWaitingForCharger())
    }

    @Test
    fun `after a reboot on battery it waits for the charger`() {
        app.appModule.batteryRepository.isMonitoringEnabled = true
        setBattery(50, plugged = false)
        BootReceiver().onReceive(app, Intent(Intent.ACTION_BOOT_COMPLETED))

        assertNull(startedAction())
        assertTrue(isWaitingForCharger())
    }
}
