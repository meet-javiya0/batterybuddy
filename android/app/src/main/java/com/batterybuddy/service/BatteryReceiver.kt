package com.batterybuddy.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import com.batterybuddy.data.model.BatteryState
import com.batterybuddy.data.model.BatteryStatus

class BatteryReceiver(
    private val onBatteryChanged: (BatteryState) -> Unit,
    private val onPowerConnected: () -> Unit,
    private val onPowerDisconnected: () -> Unit
) : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            Intent.ACTION_BATTERY_CHANGED -> {
                val state = intent.toBatteryState()
                onBatteryChanged(state)
            }
            Intent.ACTION_POWER_CONNECTED -> {
                onPowerConnected()
            }
            Intent.ACTION_POWER_DISCONNECTED -> {
                onPowerDisconnected()
            }
        }
    }

    fun register(context: Context) {
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_BATTERY_CHANGED)
            addAction(Intent.ACTION_POWER_CONNECTED)
            addAction(Intent.ACTION_POWER_DISCONNECTED)
        }
        context.registerReceiver(this, filter)
    }

    fun unregister(context: Context) {
        try {
            context.unregisterReceiver(this)
        } catch (_: IllegalArgumentException) {
            // Receiver not registered
        }
    }

    private fun Intent.toBatteryState(): BatteryState {
        val level = getIntExtra(BatteryManager.EXTRA_LEVEL, 0)
        val scale = getIntExtra(BatteryManager.EXTRA_SCALE, 100)
        val status = getIntExtra(BatteryManager.EXTRA_STATUS, BatteryManager.BATTERY_STATUS_UNKNOWN)

        val percentage = if (scale != 0) (level * 100) / scale else 0
        val batteryStatus = BatteryStatus.fromBatteryStatus(status)
        val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
                status == BatteryManager.BATTERY_STATUS_FULL
        val isFull = status == BatteryManager.BATTERY_STATUS_FULL

        return BatteryState(
            level = percentage,
            status = batteryStatus,
            isCharging = isCharging,
            isFull = isFull
        )
    }
}
