package com.batterybuddy

import android.app.NotificationManager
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
    fun `does not alert on battery power`() {
        assertFalse(alertsAt(95, plugged = false))
    }

    @Test
    fun `unplugging clears the alert and starts a new session`() {
        controller.onBatteryUpdate(battery(80, true))
        assertTrue(isAlertPosted())

        controller.onBatteryUpdate(battery(80, false))
        assertFalse(isAlertPosted())
        assertFalse(alerts.isAlertActive.value)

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
        assertEquals(false, alerts.isAlertActive.value)

        manager.setNotificationsEnabled(true)
        assertTrue(alertsAt(81))
    }
}
