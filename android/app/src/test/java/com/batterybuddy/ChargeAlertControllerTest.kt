package com.batterybuddy

import android.app.NotificationManager
import android.os.BatteryManager
import com.batterybuddy.data.source.PreferenceManager
import com.batterybuddy.util.toBatteryState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf

@RunWith(RobolectricTestRunner::class)
class ChargeAlertControllerTest {

    private val controller get() = app.appModule.chargeAlertController
    private val alerts get() = app.appModule.alertManager

    /** Feeds one update and reports whether it raised an alert. */
    private fun alertsAt(level: Int, plugged: Boolean = true): Boolean {
        alerts.dismissAlert()
        controller.onBatteryUpdate(battery(level, plugged))
        return isAlertPosted()
    }

    @Test
    fun `alerts once on reaching the threshold`() {
        assertFalse(alertsAt(79))
        assertTrue(alertsAt(80))
        assertFalse(alertsAt(81))
        assertFalse(alertsAt(100))
    }

    @Test
    fun `alerts at the level the user chose`() {
        app.appModule.batteryRepository.setAlertThreshold(90)
        assertFalse(alertsAt(80))
        assertFalse(alertsAt(89))
        assertTrue(alertsAt(90))
    }

    @Test
    fun `raising the level after an alert alerts again at the new level`() {
        assertTrue(alertsAt(80))
        app.appModule.batteryRepository.setAlertThreshold(95)
        assertFalse(alertsAt(81))
        assertTrue(alertsAt(95))
    }

    @Test
    fun `a battery that is full at 99 percent satisfies a 100 percent setting`() {
        app.appModule.batteryRepository.setAlertThreshold(100)
        assertFalse(alertsAt(99))
        controller.onBatteryUpdate(
            batteryIntent(99, true, BatteryManager.BATTERY_STATUS_FULL).toBatteryState()
        )
        assertTrue(isAlertPosted())
    }

    @Test
    fun `the level is saved and kept in range`() {
        app.appModule.batteryRepository.setAlertThreshold(65)
        assertEquals(65, PreferenceManager(app).alertThreshold)
        app.appModule.batteryRepository.setAlertThreshold(500)
        assertEquals(100, app.appModule.batteryRepository.alertThreshold.value)
    }

    @Test
    fun `does not alert on battery power`() {
        assertFalse(alertsAt(95, plugged = false))
    }

    @Test
    fun `unplugging clears the alert and starts a new session`() {
        controller.onBatteryUpdate(battery(80, true))
        assertTrue(isAlertPosted())

        controller.onBatteryUpdate(battery(80, false))
        assertFalse(isAlertPosted())
        assertFalse(alerts.isRinging.value)

        assertTrue(alertsAt(80))
    }

    @Test
    fun `hovering around the threshold does not alert again`() {
        assertTrue(alertsAt(80))
        assertFalse(alertsAt(79))
        assertFalse(alertsAt(80))
    }

    @Test
    fun `a real drop while plugged in re-arms the alert`() {
        assertTrue(alertsAt(80))
        assertFalse(alertsAt(75))
        assertTrue(alertsAt(80))
    }

    @Test
    fun `stopping alerts lasts until the charger is unplugged`() {
        assertTrue(alertsAt(80))
        app.appModule.batteryRepository.cancelAlertSession()

        assertFalse(alertsAt(75))
        assertFalse(alertsAt(80))

        assertFalse(alertsAt(80, plugged = false))
        assertTrue(alertsAt(80))
    }

    @Test
    fun `an alert blocked by disabled notifications is retried`() {
        val manager = shadowOf(app.getSystemService(NotificationManager::class.java))
        manager.setNotificationsEnabled(false)
        assertFalse(alertsAt(80))
        assertEquals(false, alerts.isRinging.value)
        assertFalse(isRinging())

        manager.setNotificationsEnabled(true)
        assertTrue(alertsAt(81))
    }
}
