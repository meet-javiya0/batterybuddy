package com.batterybuddy

import android.content.Intent
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.lifecycle.Lifecycle
import androidx.test.core.app.ActivityScenario
import com.batterybuddy.notification.NotificationHelper
import com.batterybuddy.ui.alert.AlertActivity
import java.util.concurrent.TimeUnit
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.shadows.ShadowLooper

@RunWith(RobolectricTestRunner::class)
class AlertActivityTest {

    @get:Rule
    val compose = createEmptyComposeRule()

    private fun launchAlert(): ActivityScenario<AlertActivity> {
        app.appModule.chargeAlertController.onBatteryUpdate(battery(82, true))
        return ActivityScenario.launch(
            Intent(app, AlertActivity::class.java)
                .putExtra(NotificationHelper.EXTRA_BATTERY_LEVEL, 82)
        )
    }

    // Robolectric marks a finished activity but does not destroy it by itself
    private fun ActivityScenario<AlertActivity>.isClosed(): Boolean {
        var finishing = false
        onActivity { finishing = it.isFinishing }
        return finishing
    }

    @Test
    fun `rings until answered`() {
        val scenario = launchAlert()
        compose.onNodeWithText("82%").assertIsDisplayed()

        ShadowLooper.idleMainLooper(5, TimeUnit.MINUTES)
        assertFalse(scenario.isClosed())
        assertTrue(isRinging())
    }

    @Test
    fun `gives up after ten minutes but leaves the notification`() {
        val scenario = launchAlert()
        ShadowLooper.idleMainLooper(11, TimeUnit.MINUTES)

        waitUntil("the alert closes") { scenario.isClosed() }
        assertFalse(isRinging())
        assertTrue(isAlertPosted())
    }

    @Test
    fun `leaving the screen does not silence the alarm`() {
        val scenario = launchAlert()
        scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        ShadowLooper.idleMainLooper()

        assertTrue(isRinging())
        assertTrue(isAlertPosted())
    }

    @Test
    fun `stop button closes it and silences the session`() {
        val scenario = launchAlert()
        compose.onNodeWithText("STOP ALARM").performClick()

        waitUntil("the alert closes") { scenario.isClosed() }
        assertFalse(isRinging())
        app.appModule.chargeAlertController.onBatteryUpdate(battery(90, true))
        assertFalse(isAlertPosted())
    }

    @Test
    fun `unplugging closes it`() {
        val scenario = launchAlert()
        waitUntil("the alert is showing") { scenario.state == Lifecycle.State.RESUMED }
        app.appModule.chargeAlertController.onBatteryUpdate(battery(82, false))

        waitUntil("the alert closes") { scenario.isClosed() }
        assertFalse(isRinging())
    }

    @Test
    fun `rotation keeps the alert`() {
        val scenario = launchAlert()
        scenario.recreate()

        assertFalse(scenario.isClosed())
        assertTrue(isAlertPosted())
    }
}
