package com.batterybuddy

import android.app.NotificationManager
import android.content.Intent
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.lifecycle.Lifecycle
import androidx.test.core.app.ActivityScenario
import com.batterybuddy.service.BatteryMonitorService
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
class MainActivityTest {

    @get:Rule
    val compose = createEmptyComposeRule()

    @Before
    fun plugIn() = setBattery(50, plugged = true)

    private val notifications get() = shadowOf(app.getSystemService(NotificationManager::class.java))

    @Test
    fun `toggle starts and stops the service and remembers the choice`() {
        ActivityScenario.launch(MainActivity::class.java)

        compose.onNodeWithText("Monitoring Off").performScrollTo().assertIsOff().performClick()
        compose.onNodeWithText("Battery Monitoring").assertIsOn()
        assertTrue(app.appModule.batteryRepository.isMonitoringEnabled)
        assertEquals(
            BatteryMonitorService.ACTION_START_MONITORING,
            shadowOf(app).nextStartedService.action
        )

        // Stop is only sent to a service that is running
        val service = Robolectric.buildService(
            BatteryMonitorService::class.java,
            Intent(BatteryMonitorService.ACTION_START_MONITORING)
        ).create().startCommand(0, 1)
        compose.onNodeWithText("Battery Monitoring").performClick()
        compose.onNodeWithText("Monitoring Off").assertIsOff()
        assertFalse(app.appModule.batteryRepository.isMonitoringEnabled)
        assertEquals(
            BatteryMonitorService.ACTION_STOP_MONITORING,
            shadowOf(app).nextStartedService.action
        )
        service.destroy()
    }

    @Test
    fun `slider changes the alert level`() {
        ActivityScenario.launch(MainActivity::class.java)
        compose.onNodeWithText("80%").performScrollTo().assertIsDisplayed()

        compose.onNodeWithContentDescription("Alert me at")
            .performSemanticsAction(SemanticsActions.SetProgress) { it(90f) }

        compose.onNodeWithText("90%").assertIsDisplayed()
        assertEquals(90, app.appModule.batteryRepository.alertThreshold.value)
    }

    @Test
    fun `opening the app restarts monitoring the system had stopped`() {
        app.appModule.batteryRepository.isMonitoringEnabled = true
        ActivityScenario.launch(MainActivity::class.java)

        assertEquals(
            BatteryMonitorService.ACTION_START_MONITORING,
            shadowOf(app).nextStartedService.action
        )
    }

    @Test
    fun `missing notification permission is shown until it is granted`() {
        notifications.setNotificationsEnabled(false)
        val scenario = ActivityScenario.launch(MainActivity::class.java)
        compose.onNodeWithText("Notifications are off").performScrollTo().assertIsDisplayed()

        scenario.moveToState(Lifecycle.State.STARTED)
        notifications.setNotificationsEnabled(true)
        scenario.moveToState(Lifecycle.State.RESUMED)
        compose.onNodeWithText("Notifications are off").assertDoesNotExist()
    }

    @Test
    @Config(sdk = [34], qualifiers = "w640dp-h320dp-land")
    fun `everything is reachable in landscape`() {
        ActivityScenario.launch(MainActivity::class.java)
        compose.onNodeWithText("v${BuildConfig.VERSION_NAME}").performScrollTo().assertIsDisplayed()
    }
}
