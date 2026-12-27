package com.batterybuddy

import android.content.Intent
import android.os.BatteryManager
import com.batterybuddy.data.model.BatteryState
import com.batterybuddy.data.model.BatteryStatus
import com.batterybuddy.util.toBatteryState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class BatteryDataTest {

    @Test
    fun `level is scaled to a percentage`() {
        assertEquals(50, batteryIntent(level = 100, plugged = false, scale = 200).toBatteryState().level)
        assertEquals(0, batteryIntent(level = 50, plugged = false, scale = 0).toBatteryState().level)
        assertEquals(0, batteryIntent(level = -1, plugged = false).toBatteryState().level)
    }

    @Test
    fun `charge limiting is plugged in but not charging`() {
        val state = batteryIntent(80, true, BatteryManager.BATTERY_STATUS_NOT_CHARGING).toBatteryState()

        assertEquals(BatteryStatus.NOT_CHARGING, state.status)
        assertFalse(state.isCharging)
        assertTrue(state.isPluggedIn)
    }

    @Test
    fun `updates flow without the service and power broadcasts never read as zero`() {
        val seen = mutableListOf<BatteryState>()
        val scope = CoroutineScope(Dispatchers.Main)
        scope.launch { app.appModule.batteryRepository.batteryState.collect { seen += it } }

        waitUntil("the first level arrives") {
            app.sendBroadcast(batteryIntent(60, false))
            seen.any { it.level == 60 }
        }
        app.sendBroadcast(Intent(Intent.ACTION_POWER_CONNECTED))
        waitUntil("the next level arrives") {
            app.sendBroadcast(batteryIntent(61, true))
            seen.any { it.level == 61 }
        }

        scope.cancel()
        assertTrue("saw $seen", seen.none { it.level == 0 && it.status == BatteryStatus.UNKNOWN })
    }
}
